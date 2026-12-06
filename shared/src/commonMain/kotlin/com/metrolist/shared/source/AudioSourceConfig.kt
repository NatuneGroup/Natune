/*
 * Natune (2026)
 * Source order, the playback chain and per-song pins, ported from Natune's shared-domain source package.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.source

/**
 * The built-in source priority and the enabled defaults. YouTube stays last as the terminal fallback. Whether a source
 * can resolve is the enabled flags' business, so the order only ranks sources and never switches one on.
 */
object AudioSourceConfig {
    val DEFAULT_ORDER: List<AudioSourceType> =
        listOf(
            AudioSourceType.TIDAL,
            AudioSourceType.QOBUZ,
            AudioSourceType.QOBUZ_BACKUP,
            AudioSourceType.DEEZER,
            AudioSourceType.APPLE,
            AudioSourceType.AMAZON,
            AudioSourceType.JIOSAAVN,
            AudioSourceType.QQ,
            AudioSourceType.SPOTIFY,
            AudioSourceType.MONOCHROME,
            AudioSourceType.MODULES,
            AudioSourceType.YOUTUBE,
        )

    /**
     * The effective order of every source from a stored CSV. The user's order is kept, including where YouTube sits.
     * Sources the CSV does not know yet go directly above YouTube. Unknown names and repeats are dropped. A blank CSV
     * means the built-in order.
     */
    fun parseOrder(rawOrder: String?): List<AudioSourceType> {
        val stored =
            rawOrder
                ?.split(',')
                ?.mapNotNull { parseAudioSourceType(it) }
                ?.distinct()
                .orEmpty()
        if (stored.isEmpty()) return DEFAULT_ORDER
        val missing = DEFAULT_ORDER.filterNot { it in stored }
        if (missing.isEmpty()) return stored
        val merged = mutableListOf<AudioSourceType>()
        var inserted = false
        for (source in stored) {
            if (!inserted && source == AudioSourceType.YOUTUBE) {
                merged.addAll(missing)
                inserted = true
            }
            merged.add(source)
        }
        // With no YouTube in the stored order, the missing block goes last; YouTube is last in DEFAULT_ORDER.
        if (!inserted) merged.addAll(missing)
        return merged
    }

    fun serializeOrder(order: List<AudioSourceType>): String = order.distinct().joinToString(",") { it.name }
}

/** One read of the source settings, so the order and the toggles cannot disagree within a single decision. */
data class PlaybackSourceSnapshot(
    val order: List<AudioSourceType>,
    val enabled: Set<AudioSourceType>,
)

object PlaybackSourceChain {
    /** The enabled sources in priority order, cut at YouTube. Empty when only YouTube is enabled. */
    fun baseChain(snapshot: PlaybackSourceSnapshot): List<AudioSourceType> =
        snapshot.order.filter { it in snapshot.enabled }.takeWhile { it != AudioSourceType.YOUTUBE }

    /**
     * The chain one resolution attempts: the per-song pin when it applies, otherwise [baseChain]. A pin whose source has
     * been turned off yields to the base chain. An enabled YouTube pin empties the chain so YouTube serves the song,
     * unless YouTube was already rejected for it.
     */
    fun configuredChain(
        snapshot: PlaybackSourceSnapshot,
        override: AudioSourceType?,
        rejected: Set<AudioSourceType>,
    ): List<AudioSourceType> {
        val base = baseChain(snapshot)
        if (override == null || override !in snapshot.enabled) return base
        if (override == AudioSourceType.YOUTUBE) return if (override in rejected) base else emptyList()
        return listOf(override)
    }

    /** Whether YouTube may serve as the terminal fallback: it must be enabled and not rejected for this song. */
    fun youTubeTerminalAllowed(
        snapshot: PlaybackSourceSnapshot,
        rejected: Set<AudioSourceType>,
    ): Boolean = AudioSourceType.YOUTUBE in snapshot.enabled && AudioSourceType.YOUTUBE !in rejected
}

/**
 * Codec for the per-song "Play from" pins, stored as `songId=SOURCE` entries joined by `;` in one preference string so
 * backups carry it. A YOUTUBE pin means "always use YouTube for this song". Malformed entries are skipped and the last
 * valid pin for a song wins.
 */
object SongSourceOverride {
    fun parse(raw: String?): Map<String, AudioSourceType> {
        if (raw.isNullOrBlank()) return emptyMap()
        val out = LinkedHashMap<String, AudioSourceType>()
        raw.split(';').forEach { entry ->
            val idx = entry.indexOf('=')
            if (idx <= 0) return@forEach
            val id = entry.substring(0, idx).trim()
            val source = parseAudioSourceType(entry.substring(idx + 1))
            if (id.isNotEmpty() && source != null) out[id] = source
        }
        return out
    }

    fun serialize(map: Map<String, AudioSourceType>): String = map.entries.joinToString(";") { "${it.key}=${it.value.name}" }

    fun get(
        raw: String?,
        songId: String,
    ): AudioSourceType? = parse(raw)[songId]

    fun withOverride(
        raw: String?,
        songId: String,
        source: AudioSourceType?,
    ): String {
        val map = LinkedHashMap(parse(raw))
        if (source == null) map.remove(songId) else map[songId] = source
        return serialize(map)
    }
}

/** Per-song source track-id pins, in the same `songId=value;` shape, so "Play from" can name the exact row tapped. */
object SongSourceTrackId {
    fun parse(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        val out = LinkedHashMap<String, String>()
        raw.split(';').forEach { entry ->
            val idx = entry.indexOf('=')
            if (idx <= 0) return@forEach
            val id = entry.substring(0, idx).trim()
            val trackId = entry.substring(idx + 1).trim()
            if (id.isNotEmpty() && trackId.isNotEmpty()) out[id] = trackId
        }
        return out
    }

    fun get(
        raw: String?,
        songId: String,
    ): String? = parse(raw)[songId]

    fun withOverride(
        raw: String?,
        songId: String,
        trackId: String?,
    ): String {
        val map = LinkedHashMap(parse(raw))
        if (trackId == null) map.remove(songId) else map[songId] = trackId
        return map.entries.joinToString(";") { "${it.key}=${it.value}" }
    }
}

/** JioSaavn's quality choice, stored by name as Natune does. The web player serves 96 and 320; 160 plays at 96. */
enum class SaavnAudioQuality {
    QUALITY_320,
    QUALITY_160,
    QUALITY_96,
}
