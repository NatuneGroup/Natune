package com.metrolist.shared.settings

import com.metrolist.shared.constants.AmazonOperatorTokenKey
import com.metrolist.shared.constants.AppleMusicDevTokenKey
import com.metrolist.shared.constants.AppleMusicMediaUserTokenKey
import com.metrolist.shared.constants.ArchivePoolAttemptConfigurationKey
import com.metrolist.shared.constants.ArchivePoolCacheJsonKey
import com.metrolist.shared.constants.ArchivePoolCustomBaseUrlKey
import com.metrolist.shared.constants.ArchivePoolCustomReadKeyKey
import com.metrolist.shared.constants.DeezerArlKey
import com.metrolist.shared.constants.DelegatedSessionDataSyncIdKey
import com.metrolist.shared.constants.DelegatedSessionIdKey
import com.metrolist.shared.constants.DiscordPendingAuthSessionKey
import com.metrolist.shared.constants.LyricsOpenRouterOAuthKey
import com.metrolist.shared.constants.LyricsOpenRouterOAuthSessionKey
import com.metrolist.shared.constants.QobuzTokensKey
import com.metrolist.shared.constants.QqMusicKeyKey
import com.metrolist.shared.constants.QqMusicUinKey
import com.metrolist.shared.constants.RemoteApiClientsKey
import com.metrolist.shared.constants.SendspinCredentialsKey
import com.metrolist.shared.constants.SonosphereTokenKey
import com.metrolist.shared.constants.TealAppPasswordKey
import com.metrolist.shared.constants.TidalAccessTokenKey

internal val sourceCredentialSettingsKeys =
    setOf(
        ArchivePoolAttemptConfigurationKey,
        ArchivePoolCacheJsonKey,
        ArchivePoolCustomBaseUrlKey,
        ArchivePoolCustomReadKeyKey,
        TidalAccessTokenKey,
        QobuzTokensKey,
        DeezerArlKey,
        AppleMusicDevTokenKey,
        AppleMusicMediaUserTokenKey,
        AmazonOperatorTokenKey,
        QqMusicUinKey,
        QqMusicKeyKey,
    )

internal val secureSettingsKeys =
    setOf(
        DiscordPendingAuthSessionKey,
        "innerTubeCookie",
        "visitorData",
        "dataSyncId",
        DelegatedSessionIdKey,
        DelegatedSessionDataSyncIdKey,
        "innerTubeAuthUser",
        "lastFmSession",
        "listenBrainzToken",
        SonosphereTokenKey,
        TealAppPasswordKey,
        "lyricsAiApiKey",
        "lyricsAiApiKeys",
        LyricsOpenRouterOAuthKey,
        LyricsOpenRouterOAuthSessionKey,
        "lyricsDeepLApiKey",
        "accountName",
        "accountEmail",
        "accountChannelHandle",
        "accountThumbnail",
        "discordAccessToken",
        "discordRefreshToken",
        "listenTogetherDesktopSession",
        "listenTogetherServerUrl",
        "listenTogetherCustomServers",
        "listenTogetherServerMetadata",
        "deviceConnectPairedDevices",
        RemoteApiClientsKey,
        "listenTogetherPairedRoomCode",
        "spotifySession",
        SendspinCredentialsKey,
    ) + sourceCredentialSettingsKeys
