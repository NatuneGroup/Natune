package com.metrolist.shared.discord

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

internal actual val discordSocialSdkAvailable: Boolean = false

internal actual val discordSocialSdkReady: StateFlow<Boolean> = MutableStateFlow(false)

internal actual suspend fun authorizeDiscordSocialSdk(): DiscordAuthResult = discordSocialSdkUnsupported()

internal actual suspend fun refreshDiscordSocialSdk(refreshToken: String): DiscordAuthResult = discordSocialSdkUnsupported()

internal actual suspend fun connectDiscordSocialSdk(accessToken: String): Unit = discordSocialSdkUnsupported()

internal actual suspend fun updateDiscordSocialSdkPresence(activity: ActivityPayload?): Unit = discordSocialSdkUnsupported()

internal actual suspend fun closeDiscordSocialSdk() = Unit

private fun discordSocialSdkUnsupported(): Nothing =
    throw UnsupportedOperationException("Discord Social SDK is unavailable on this platform")
