/*
 * Natune (2026)
 * ArchivePool refresh cadence: at most one full refresh per 24h with deterministic jitter derived from the
 * last attempt, with the snapshot cached in Settings between refreshes and dead-account report deduplication.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.archivepool

import com.metrolist.shared.deviceconnect.DeviceCrypto
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlin.time.Clock

object ArchivePoolRefresh {
    private const val FULL_REFRESH_INTERVAL_MS = 24L * 60L * 60L * 1000L
    private const val DEAD_REPORT_DEDUP_MS = 30L * 60L * 1000L

    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    private val refreshLock = Mutex()
    private val reportScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val reportedDeadAccounts = MutableStateFlow<Map<Triple<String, PoolService, Long>, Long>>(emptyMap())
    private val decodedCache = MutableStateFlow<Pair<String, PoolSnapshot>?>(null)
    private var connection: Connection? = null

    suspend fun refreshIfDue() {
        if (!Settings.shared.archivePoolEnabled) return
        refreshLock.withLock {
            val active = configuredConnection() ?: return@withLock
            val settings = Settings.shared
            val lastAttempt = settings.archivePoolLastAttemptMs
            val age = now() - lastAttempt
            if (settings.archivePoolAttemptConfiguration != active.id ||
                lastAttempt <= 0L || age !in 0 until fullRefreshIntervalMs(lastAttempt)
            ) {
                runRefresh(active)
            }
        }
    }

    suspend fun refreshNow(): Boolean =
        refreshLock.withLock {
            val active = configuredConnection() ?: return@withLock false
            runRefresh(active)
        }

    private suspend fun runRefresh(active: Connection): Boolean {
        val settings = Settings.shared
        if (!settings.archivePoolEnabled) return false
        val snapshot = active.client.refresh(cached(active.id))?.copy(configurationId = active.id)
        if (!settings.archivePoolEnabled || active.id != configurationId()) return false
        val completedAt = now()
        if (snapshot != null) {
            val encoded = json.encodeToString(PoolSnapshot.serializer(), snapshot)
            settings.archivePoolCacheJson = encoded
            decodedCache.value = encoded to snapshot
            settings.archivePoolLastSuccessMs = completedAt
        }
        settings.archivePoolAttemptConfiguration = active.id
        settings.archivePoolLastAttemptMs = completedAt
        settings.flush()
        return snapshot != null
    }

    private fun cached(configurationId: String): PoolSnapshot? {
        val raw = Settings.shared.archivePoolCacheJson
        if (raw.isBlank()) return null
        decodedCache.value?.let { (cachedRaw, snapshot) ->
            if (cachedRaw == raw) return snapshot.takeIf { it.configurationId == configurationId }
        }
        val parsed = runCatching { json.decodeFromString(PoolSnapshot.serializer(), raw) }.getOrNull() ?: return null
        decodedCache.value = raw to parsed
        return parsed.takeIf { it.configurationId == configurationId }
    }

    fun accountsFor(
        service: PoolService,
        nowEpochMs: Long = now(),
    ): List<PoolAccount> {
        if (!Settings.shared.archivePoolEnabled) return emptyList()
        val configurationId = configurationId()
        val snapshot = cached(configurationId) ?: return emptyList()
        val refused = reportedDeadAccounts.value
        val combined =
            buildList {
                addAll(snapshot.accounts.filter { service.matches(it.service) })
                snapshot.sources.forEach { (key, list) ->
                    if (service.matches(key)) addAll(list)
                }
            }
        return combined
            .filter { account ->
                val exp = account.expiresAtEpochMs
                val report = account.id?.let { refused[Triple(configurationId, service, it)] }
                (exp == null || exp <= 0L || exp > nowEpochMs) &&
                    (report == null || nowEpochMs - report !in 0 until DEAD_REPORT_DEDUP_MS)
            }.distinct()
    }

    fun instancesFor(service: PoolService): List<String> {
        if (!Settings.shared.archivePoolEnabled) return emptyList()
        val snapshot = cached(configurationId()) ?: return emptyList()
        return snapshot.instances
            .filter { service.matches(it.service) }
            .filter { it.status.isBlank() || !it.status.equals("dead", ignoreCase = true) }
            .sortedBy { it.latencyMs ?: Long.MAX_VALUE }
            .map { it.baseUrl }
            .distinct()
    }

    fun reportDeadAccount(
        account: PoolAccount,
        service: PoolService,
        reason: String? = null,
    ) {
        val id = account.id ?: return
        reportScope.launch {
            val client =
                refreshLock.withLock {
                    val active = configuredConnection() ?: return@withLock null
                    val timestamp = now()
                    if (account !in accountsFor(service, timestamp)) return@withLock null
                    val reports = reportedDeadAccounts.value.filterValues { timestamp - it in 0 until DEAD_REPORT_DEDUP_MS }
                    reportedDeadAccounts.value = reports + (Triple(active.id, service, id) to timestamp)
                    active.client
                } ?: return@launch
            try {
                client.report(id = id, service = service, reason = reason)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Playback can continue even if the report could not be sent.
            }
        }
    }

    private fun configuredConnection(): Connection? {
        val base = ArchivePoolClient.resolveConfiguredBaseUrl()
        if (base.isEmpty()) return null
        val key = ArchivePoolClient.resolveConfiguredReadKey()
        val id = configurationId(base, key)
        return connection?.takeIf { it.id == id } ?: Connection(id, ArchivePoolClient(primaryBaseUrl = base, readKey = key))
            .also { connection = it }
    }

    private fun configurationId(
        base: String = ArchivePoolClient.resolveConfiguredBaseUrl(),
        key: String = ArchivePoolClient.resolveConfiguredReadKey(),
    ): String = DeviceCrypto.sha256("$base\n$key".encodeToByteArray()).toHexString()

    private fun now(): Long = Clock.System.now().toEpochMilliseconds()

    private class Connection(
        val id: String,
        val client: ArchivePoolClient,
    )

    private fun fullRefreshIntervalMs(lastAttemptEpochMs: Long): Long {
        val jitter = ((lastAttemptEpochMs % 1000L) / 1000f - 0.5f) * 0.2f
        return (FULL_REFRESH_INTERVAL_MS * (1f + jitter)).toLong()
    }
}
