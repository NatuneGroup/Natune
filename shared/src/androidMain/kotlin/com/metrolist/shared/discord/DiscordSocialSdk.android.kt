package com.metrolist.shared.discord

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

fun configureDiscordSocialSdk(
    applicationId: Long,
    enabled: Boolean,
) {
    DiscordNativeSdkBridge.configure(applicationId, enabled)
}

internal actual val discordSocialSdkAvailable: Boolean
    get() = DiscordNativeSdkBridge.available

internal actual val discordSocialSdkReady: StateFlow<Boolean> = DiscordNativeSdkBridge.ready

internal actual suspend fun authorizeDiscordSocialSdk(): DiscordAuthResult = DiscordNativeSdkBridge.authorize().toDiscordAuthResult()

internal actual suspend fun refreshDiscordSocialSdk(refreshToken: String): DiscordAuthResult =
    DiscordNativeSdkBridge.refresh(refreshToken).toDiscordAuthResult(refreshToken)

internal actual suspend fun connectDiscordSocialSdk(accessToken: String) {
    DiscordNativeSdkBridge.updateToken(accessToken)
    DiscordNativeSdkBridge.awaitReady()
}

internal actual suspend fun updateDiscordSocialSdkPresence(activity: ActivityPayload?) {
    if (activity == null) {
        DiscordNativeSdkBridge.clearPresence()
    } else {
        DiscordNativeSdkBridge.updatePresence(activity)
    }
}

internal actual suspend fun closeDiscordSocialSdk() = DiscordNativeSdkBridge.close()

private fun DiscordSdkTokenGrant.toDiscordAuthResult(fallbackRefreshToken: String = ""): DiscordAuthResult =
    DiscordAuthResult(
        accessToken = accessToken,
        refreshToken = refreshToken ?: fallbackRefreshToken,
        expiresInSec = expiresInSeconds,
        scope = "sdk.social_layer_presence identify",
    )

/** Native calls and callback pumping are serialized on Android's main thread. */
internal object DiscordNativeSdkBridge {
    val available: Boolean
        get() = enabled && applicationId > 0L && nativeLibraryLoaded

    val ready = MutableStateFlow(false)

    private val nativeLibraryLoaded by lazy {
        runCatching { System.loadLibrary("natune_discord_social") }.isSuccess
    }

    // Lazy: touching Dispatchers.Main.immediate in the initializer breaks SDK-free JVM unit tests.
    private val scope by lazy { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    private var pump: Job? = null
    private var initialized = false
    private var enabled = false
    private var applicationId = 0L
    private val sequence = AtomicLong()
    private val operations = ConcurrentHashMap<Long, CompletableDeferred<Unit>>()
    private val grants = ConcurrentHashMap<Long, CompletableDeferred<DiscordSdkTokenGrant>>()

    fun configure(
        applicationId: Long,
        enabled: Boolean,
    ) {
        this.applicationId = applicationId
        this.enabled = enabled
    }

    private fun initialize() {
        check(available) { "Discord Social SDK is unavailable" }
        if (!initialized) {
            check(nativeInit(applicationId)) { "Discord Social SDK initialization failed" }
            initialized = true
        }
        if (pump?.isActive != true) {
            pump =
                scope.launch {
                    while (isActive) {
                        nativeTick()
                        delay(200L)
                    }
                }
        }
    }

    suspend fun authorize(): DiscordSdkTokenGrant =
        withContext(Dispatchers.Main.immediate) {
            tokenOperation(5 * 60_000L) { nativeAuthorize(it) }
        }

    suspend fun refresh(refreshToken: String): DiscordSdkTokenGrant = tokenOperation { nativeRefresh(refreshToken, it) }

    suspend fun updateToken(accessToken: String) =
        withContext(Dispatchers.Main.immediate) {
            initialize()
            operation { nativeSetToken(accessToken, it) }
        }

    suspend fun awaitReady() {
        check(withTimeoutOrNull(20_000L) { ready.filter { it }.first() } == true) { "SDK_CONNECT_TIMED_OUT" }
    }

    suspend fun updatePresence(activity: ActivityPayload) =
        operation { id ->
            val buttons = DiscordPresence.validatedButtons(activity.buttons)
            nativeUpdatePresence(
                activity.type,
                activity.details.orEmpty(),
                activity.state.orEmpty(),
                activity.largeImage.orEmpty(),
                activity.largeText.orEmpty(),
                activity.smallImage.orEmpty(),
                activity.smallText.orEmpty(),
                activity.startMs ?: 0L,
                activity.endMs ?: 0L,
                buttons.map { it.first }.toTypedArray(),
                buttons.map { it.second }.toTypedArray(),
                id,
            )
        }

    suspend fun clearPresence() = operation { nativeClear(it) }

    suspend fun close() =
        withContext(Dispatchers.Main.immediate) {
            pump?.cancel()
            pump = null
            if (initialized) nativeClose()
            initialized = false
            ready.value = false
            operations.values.forEach { it.cancel() }
            operations.clear()
            grants.values.forEach { it.completeExceptionally(IllegalStateException("SDK_CLOSED")) }
            grants.clear()
        }

    private suspend fun operation(start: (Long) -> Unit) =
        withContext(Dispatchers.Main.immediate) {
            check(initialized) { "SDK_CLOSED" }
            val id = sequence.incrementAndGet()
            val result = CompletableDeferred<Unit>()
            operations[id] = result
            try {
                start(id)
                withTimeoutOrNull(20_000L) { result.await() } ?: error("SDK_OPERATION_TIMED_OUT")
            } finally {
                operations.remove(id)
            }
        }

    private suspend fun tokenOperation(
        timeoutMs: Long = 20_000L,
        start: (Long) -> Unit,
    ): DiscordSdkTokenGrant =
        withContext(Dispatchers.Main.immediate) {
            initialize()
            val id = sequence.incrementAndGet()
            val result = CompletableDeferred<DiscordSdkTokenGrant>()
            grants[id] = result
            // Mobile authorization waits for the user's browser/SDK activity, unlike a transport operation.
            try {
                start(id)
                withTimeoutOrNull(timeoutMs) { result.await() } ?: error("SDK_TOKEN_TIMED_OUT")
            } finally {
                grants.remove(id)
            }
        }

    @JvmStatic
    private fun onOperation(
        id: Long,
        success: Boolean,
        error: String,
    ) {
        val result = operations.remove(id) ?: return
        if (success) result.complete(Unit) else result.completeExceptionally(IllegalStateException(error))
    }

    @JvmStatic
    private fun onToken(
        id: Long,
        success: Boolean,
        access: String,
        refresh: String,
        expiresIn: Long,
        error: String,
    ) {
        val result = grants.remove(id) ?: return
        if (success && access.isNotBlank()) {
            result.complete(DiscordSdkTokenGrant(access, refresh.takeIf(String::isNotBlank), expiresIn))
        } else {
            result.completeExceptionally(IllegalStateException(error))
        }
    }

    @JvmStatic
    private fun onStatus(isReady: Boolean) {
        ready.value = isReady
    }

    @JvmStatic
    private external fun nativeInit(applicationId: Long): Boolean

    @JvmStatic
    private external fun nativeAuthorize(id: Long)

    @JvmStatic
    private external fun nativeRefresh(
        refreshToken: String,
        id: Long,
    )

    @JvmStatic
    private external fun nativeSetToken(
        accessToken: String,
        id: Long,
    )

    @JvmStatic
    private external fun nativeUpdatePresence(
        type: Int,
        details: String,
        state: String,
        largeImage: String,
        largeText: String,
        smallImage: String,
        smallText: String,
        start: Long,
        end: Long,
        labels: Array<String>,
        urls: Array<String>,
        id: Long,
    )

    @JvmStatic
    private external fun nativeClear(id: Long)

    @JvmStatic
    private external fun nativeTick()

    @JvmStatic
    private external fun nativeClose()
}

internal class DiscordSdkTokenGrant(
    val accessToken: String,
    val refreshToken: String?,
    val expiresInSeconds: Long,
) {
    override fun toString(): String = "DiscordSdkTokenGrant(redacted)"
}
