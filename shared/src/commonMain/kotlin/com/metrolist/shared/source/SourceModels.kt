/*
 * Natune (2026)
 * Playback source models, ported from Natune's shared-domain source package.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.source

/**
 * Every playback source. YouTube is the terminal fallback. The names are what Natune stores in its source order and
 * per-song pins, so a Natune backup restores them; names this app does not carry are dropped when read.
 */
enum class AudioSourceType {
    TIDAL,
    QOBUZ,
    QOBUZ_BACKUP,
    DEEZER,
    APPLE,
    AMAZON,
    JIOSAAVN,
    QQ,
    SPOTIFY,
    MONOCHROME,
    MODULES,
    YOUTUBE,
}

/** Parses a stored source name, trimming and ignoring case. Unknown names return null. */
fun parseAudioSourceType(name: String): AudioSourceType? =
    AudioSourceType.entries.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }

/** A stream a source resolved for one song, with what the source says it matched so playback can check it. */
data class DirectStream(
    val uri: String,
    val mimeType: String,
    val codecs: String,
    val contentLength: Long?,
    /** For logs and the player's source label, for example "JioSaavn 320kbps". */
    val label: String,
    val source: AudioSourceType,
    val matchedTitle: String? = null,
    val matchedArtist: String? = null,
    val matchedAlbum: String? = null,
    val matchedDurationMs: Long? = null,
    /** True only when the source resolved a catalog id that is already authoritative, such as a pinned track. */
    val trustedDirectId: Boolean = false,
    val sampleRate: Int? = null,
    val bitDepth: Int? = null,
    /** Headers every fetch of [uri] must carry. */
    val headers: Map<String, String> = emptyMap(),
    /** Absolute expiry in epoch milliseconds, when the source reports one. */
    val expiresAtEpochMs: Long? = null,
)

/** The song a source is asked to find. */
data class SourceTrackRequest(
    val songId: String,
    val title: String,
    val artists: List<String>,
    val album: String?,
    val durationMs: Long?,
    /** The source's own track id the user picked for this song in "Play from", if any. */
    val pinnedTrackId: String? = null,
)

/** One row of a cross-source search in the player menu. */
data class SourceSearchResult(
    val source: AudioSourceType,
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String?,
    val thumbnailUrl: String?,
    val durationMs: Long?,
    /** What the source declares it will serve, for example "320kbps". Null when it says nothing. */
    val qualityLabel: String?,
)

/**
 * One playback source. Adding a source means implementing this and registering it with [PlaybackSources].
 * A source returns null when it has no confident match, so playback moves on to the next one.
 */
interface PlaybackSourceProvider {
    val type: AudioSourceType
    val supportsSearch: Boolean get() = true

    /** False until the source can serve, for example before its account is signed in. */
    fun isReady(): Boolean

    suspend fun resolve(request: SourceTrackRequest): DirectStream?

    suspend fun search(
        query: String,
        limit: Int,
    ): List<SourceSearchResult>
}
