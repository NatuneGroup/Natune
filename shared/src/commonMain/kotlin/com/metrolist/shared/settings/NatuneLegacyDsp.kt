/*
 * Settings migration from Natune's DspSettingsCodec.kt and DspSettingsMapper.kt, GPL-3.0.
 */

package com.metrolist.shared.settings

import com.metrolist.shared.constants.DspClarityPresetKey
import com.metrolist.shared.constants.DspDcBlockerKey
import com.metrolist.shared.constants.DspDitherBitsKey
import com.metrolist.shared.constants.DspDitherKey
import com.metrolist.shared.constants.DspDitherSeedKey
import com.metrolist.shared.constants.DspLimiterCeilingDbKey
import com.metrolist.shared.constants.DspLimiterKey
import com.metrolist.shared.equalizer.ClarityPreset
import com.metrolist.shared.equalizer.MIN_DSP_LIMITER_CEILING_DB
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull

internal fun mappedNatuneDspEffects(read: (String) -> Any?): Map<String, Any> =
    buildMap {
        fun setIfMissing(
            key: String,
            value: Any?,
        ) {
            if (value != null && read(key) == null) put(key, value)
        }

        val document =
            (read("dspSettingsJson") as? String)?.let {
                runCatching { Json.parseToJsonElement(it) as? JsonObject }.getOrNull()
            }
        if (document != null) {
            val clarity =
                ClarityPreset.entries.firstOrNull {
                    it.name.equals(document.field("clarity")?.content, ignoreCase = true)
                } ?: ClarityPreset.OFF
            setIfMissing(DspClarityPresetKey, clarity.ordinal)
            setIfMissing(DspDcBlockerKey, document.field("dcBlocker")?.booleanOrNull)
            setIfMissing(DspLimiterKey, document.field("limiter")?.booleanOrNull)
            val ceiling = document.field("limiterCeilingDb")?.floatOrNull?.takeIf(Float::isFinite)
            setIfMissing(DspLimiterCeilingDbKey, ceiling?.coerceIn(MIN_DSP_LIMITER_CEILING_DB, 0f))
            val dither = document["dither"] as? JsonObject
            setIfMissing(DspDitherKey, dither?.field("enabled")?.booleanOrNull)
            setIfMissing(DspDitherBitsKey, dither?.field("bitDepth")?.intOrNull?.coerceIn(8, 32))
            setIfMissing(DspDitherSeedKey, dither?.field("seed")?.intOrNull)
        } else {
            if (read("lastwaveAudioProcessing") == true && read("lw_music_enhancer") == true) {
                val index = read("lw_clarity_preset") as? Int
                val presets = ClarityPreset.entries.drop(1)
                setIfMissing(DspClarityPresetKey, (index?.let(presets::getOrNull) ?: ClarityPreset.REFERENCE).ordinal)
            }
            if (read("floatDspEnabled") == true) {
                setIfMissing(DspDcBlockerKey, true)
                setIfMissing(DspLimiterKey, true)
                setIfMissing(DspDitherKey, true)
            }
        }
    }

private fun JsonObject.field(key: String): JsonPrimitive? = this[key] as? JsonPrimitive
