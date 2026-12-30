/*
 * Legacy format from Natune's EqualizerModels.kt and EqualizerRepository.kt, GPL-3.0.
 */

package com.metrolist.shared.settings

import com.metrolist.shared.constants.EqualizerActiveProfileIdKey
import com.metrolist.shared.constants.EqualizerProfilesJsonKey
import com.metrolist.shared.equalizer.EqualizerProfile
import com.metrolist.shared.equalizer.MAX_AUDIO_BOOST_DB
import com.metrolist.shared.equalizer.MAX_EQUALIZER_BANDS
import com.metrolist.shared.equalizer.MAX_EQUALIZER_BAND_GAIN_DB
import com.metrolist.shared.equalizer.MAX_EQUALIZER_FREQUENCY
import com.metrolist.shared.equalizer.MIN_AUDIO_PREAMP_DB
import com.metrolist.shared.equalizer.MIN_EQUALIZER_BAND_GAIN_DB
import com.metrolist.shared.equalizer.MIN_EQUALIZER_FREQUENCY
import com.metrolist.shared.equalizer.ParametricEqBand
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement

private val legacyProfileJson = Json { ignoreUnknownKeys = true }
private const val LEGACY_NATUNE_PROFILE_PREFIX = "profile:"

@Serializable
private data class LegacyNatuneProfile(
    val id: String,
    val name: String,
    val bandCenterFreqHz: List<Int> = emptyList(),
    val bandLevelsMb: List<Int> = emptyList(),
    val outputGainMb: Int = 0,
    val outputGainEnabled: Boolean? = null,
) {
    fun toEqualizerProfile(): EqualizerProfile? {
        if (name.isBlank() || id.isBlank() || bandCenterFreqHz.size != bandLevelsMb.size) return null
        val bands =
            bandCenterFreqHz
                .zip(bandLevelsMb)
                .mapNotNull { (frequencyHz, levelMb) ->
                    val frequency = frequencyHz.toDouble()
                    if (frequency !in MIN_EQUALIZER_FREQUENCY..MAX_EQUALIZER_FREQUENCY) return@mapNotNull null
                    val gain = (levelMb / 100.0).coerceIn(MIN_EQUALIZER_BAND_GAIN_DB, MAX_EQUALIZER_BAND_GAIN_DB)
                    ParametricEqBand(frequency = frequency, gain = gain)
                }.take(MAX_EQUALIZER_BANDS)
        if (bands.isEmpty()) return null
        val outputGain = if (outputGainEnabled != false) (outputGainMb / 100.0).coerceIn(MIN_AUDIO_PREAMP_DB, MAX_AUDIO_BOOST_DB) else 0.0
        return EqualizerProfile(id = id, name = name.trim(), bands = bands, outputGainDb = outputGain)
    }
}

internal fun mappedNatuneEqualizerProfiles(read: (String) -> Any?): Map<String, String> {
    if (read(EqualizerProfilesJsonKey) != null) return emptyMap()
    val raw = read("equalizerCustomProfilesJson") as? String ?: return emptyMap()
    val records =
        when (val root = runCatching { legacyProfileJson.parseToJsonElement(raw) }.getOrNull()) {
            is JsonArray -> root
            is JsonObject -> root["profiles"] as? JsonArray
            else -> null
        } ?: return emptyMap()
    val profiles =
        records
            .mapNotNull { record ->
                runCatching { legacyProfileJson.decodeFromJsonElement<LegacyNatuneProfile>(record).toEqualizerProfile() }.getOrNull()
            }.distinctBy(EqualizerProfile::id)
    if (profiles.isEmpty()) return emptyMap()
    return buildMap {
        put(EqualizerProfilesJsonKey, legacyProfileJson.encodeToString(profiles))
        if (read(EqualizerActiveProfileIdKey) == null) {
            val selected = read("equalizerSelectedProfileId") as? String
            if (selected != null && selected.startsWith(LEGACY_NATUNE_PROFILE_PREFIX)) {
                val id = selected.removePrefix(LEGACY_NATUNE_PROFILE_PREFIX)
                if (profiles.any { it.id == id }) put(EqualizerActiveProfileIdKey, id)
            }
        }
    }
}
