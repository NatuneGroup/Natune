/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.settings

private val backupSecretFragments =
    listOf(
        "cookie",
        "token",
        "password",
        "secret",
        "apikey",
        "credential",
        "jwt",
        "session",
    )

private val backupSecretExactNormalizedNames =
    setOf(
        "spotifyspdc",
        "spotifyspkey",
        "deezerarl",
        "qqmusicmusickey",
        "bundledsigningkey",
    )

private val accountPreferenceExactNames =
    setOf(
        "innerTubeCookie",
        "innerTubeOAuthToken",
        "innerTubeOAuthRefreshToken",
        "innerTubeOAuthExpiresAt",
        "innerTubeAuthUser",
        "visitorData",
        "dataSyncId",
        "poToken",
        "poTokenGvs",
        "poTokenPlayer",
        "accountName",
        "accountEmail",
        "accountChannelHandle",
        "accountThumbnail",
        "accountImageUrl",
        "savedAccounts",
        "useLoginForBrowse",
        "lastFmSession",
        "lastFmUsername",
        "lastfmUsername",
        "listenBrainzToken",
        "discordAccessToken",
        "discordRefreshToken",
        "lyricsAiApiKey",
        "lyricsAiApiKeys",
        "lyricsDeepLApiKey",
        "lyricsOpenRouterOAuth",
        "lyricsOpenRouterOAuthSession",
        "spotifySession",
        "spotify_sp_dc",
        "spotify_sp_key",
        "spotify_access_token",
        "spotify_access_token_expires_at",
        "spotify_account_name",
        "spotify_account_avatar_url",
        "spotify_librespot_refresh_token",
        "spotify_librespot_access_token",
        "spotify_librespot_access_token_expires_at",
        "spotify_librespot_user_id",
        "spotify_librespot_account_name",
        "spotify_librespot_catalog_sp_dc",
        "tidalAccessToken",
        "tidalRefreshToken",
        "tidalTokenExpiry",
        "tidal_account_name",
        "tidalUserId",
        "deezerArl",
        "deezerAccountName",
        "qqMusicUin",
        "qqMusicMusickey",
        "qqMusicNickname",
        "qqMusicCredential",
        "telegramAccountName",
        "telegramAccountPhone",
        "listenTogetherDesktopSession",
        "listenTogetherServerUrl",
        "listenTogetherCustomServers",
        "listenTogetherServerMetadata",
        "listenTogetherPairedRoomCode",
    )

private val accountPreferencePrefixes =
    listOf(
        "account.",
        "spotify_stream_",
        "SpotifyStream",
    )

fun isBackupSecretKey(name: String): Boolean {
    if (name in secureSettingsKeys) return true
    val normalized = name.filter(Char::isLetterOrDigit).lowercase()
    return backupSecretFragments.any(normalized::contains) || normalized in backupSecretExactNormalizedNames
}

fun isAccountBackupKey(name: String): Boolean =
    name in accountPreferenceExactNames ||
        name in secureSettingsKeys ||
        accountPreferencePrefixes.any(name::startsWith)
