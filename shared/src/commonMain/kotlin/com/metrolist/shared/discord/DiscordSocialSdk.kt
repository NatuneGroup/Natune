package com.metrolist.shared.discord

import kotlinx.coroutines.flow.StateFlow

internal expect val discordSocialSdkAvailable: Boolean

internal expect val discordSocialSdkReady: StateFlow<Boolean>

internal expect suspend fun authorizeDiscordSocialSdk(): DiscordAuthResult

internal expect suspend fun refreshDiscordSocialSdk(refreshToken: String): DiscordAuthResult

internal expect suspend fun connectDiscordSocialSdk(accessToken: String)

internal expect suspend fun updateDiscordSocialSdkPresence(activity: ActivityPayload?)

internal expect suspend fun closeDiscordSocialSdk()
