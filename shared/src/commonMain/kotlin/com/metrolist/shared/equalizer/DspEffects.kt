/*
 * Studio Master Clarity and float DSP adapted from Natune's shared-domain/dsp
 * (ClarityPreset.kt, ClarityStage.kt, DcBlocker.kt, SoftKneeLimiter.kt and TpdfDither.kt).
 * Licensed under GPL-3.0 | See Natune git history for contributors
 */

package com.metrolist.shared.equalizer

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sqrt

enum class ClarityPreset(
    internal val bassTrimDb: Double = 0.0,
    internal val presenceTrimDb: Double = 0.0,
    internal val airTrimDb: Double = 0.0,
    internal val exciterTrimDb: Double = 0.0,
) {
    OFF,
    REFERENCE,
    SPEAKER(bassTrimDb = -1.5, airTrimDb = -0.5),
    HEADPHONE(bassTrimDb = -0.5, presenceTrimDb = -1.0),
    DAC(airTrimDb = -1.5, exciterTrimDb = -1.0),
}

const val DEFAULT_DSP_LIMITER_CEILING_DB = -0.5f
const val MIN_DSP_LIMITER_CEILING_DB = -24f
const val DEFAULT_DSP_DITHER_BITS = 16
const val DEFAULT_DSP_DITHER_SEED = -1640531527

data class DspEffects(
    val clarity: ClarityPreset = ClarityPreset.OFF,
    val dcBlocker: Boolean = false,
    val limiter: Boolean = false,
    val limiterCeilingDb: Float = DEFAULT_DSP_LIMITER_CEILING_DB,
    val dither: Boolean = false,
    val ditherBits: Int = DEFAULT_DSP_DITHER_BITS,
    val ditherSeed: Int = DEFAULT_DSP_DITHER_SEED,
) {
    val isIdentity: Boolean
        get() = clarity == ClarityPreset.OFF && !dcBlocker && !limiter && !dither
}

internal class ClarityStage(
    private val sampleRate: Int,
    private val channels: Int,
) {
    private var preset = ClarityPreset.OFF
    private var exciterAmount = EXCITER_AMOUNT
    private val filters = List(6) { Section(channels) }
    private val exciter = Section(channels).apply { tune(highPass(6_000.0)) }
    private val side = Section(1).apply { tune(highPass(130.0)) }

    fun setPreset(value: ClarityPreset) {
        if (value == preset) return
        preset = value
        if (value == ClarityPreset.OFF) {
            reset()
            return
        }
        val shelfGain = 4.8 + value.airTrimDb
        val shelfAmplitude = 10.0.pow(shelfGain / 40.0)
        val shelfQ = 1.0 / sqrt((shelfAmplitude + 1.0 / shelfAmplitude) * (1.0 / 0.85 - 1.0) + 2.0)
        filters[0].tune(highPass(24.0))
        filters[1].tune(design(ParametricEqBand(72.0, 3.2 + value.bassTrimDb, 0.80)))
        filters[2].tune(design(ParametricEqBand(280.0, -3.0, 0.90)))
        filters[3].tune(design(ParametricEqBand(750.0, -1.4, 0.85)))
        filters[4].tune(design(ParametricEqBand(3_400.0, 3.8 + value.presenceTrimDb, 0.85)))
        filters[5].tune(design(ParametricEqBand(10_500.0, shelfGain, shelfQ, FilterType.HSC)))
        exciterAmount = EXCITER_AMOUNT * 10.0.pow(value.exciterTrimDb / 20.0)
    }

    fun process(
        samples: DoubleArray,
        count: Int,
    ) {
        if (preset == ClarityPreset.OFF) return
        for (index in 0 until count) {
            val channel = index % channels
            val dry = samples[index]
            var sample = dry
            for (section in filters) sample = section.tick(sample, channel)
            val high = exciter.tick(dry, channel)
            samples[index] = sample + (high - high * high * high * 0.25) * exciterAmount
        }
        if (channels == 2) {
            for (index in 0 until count - 1 step 2) {
                val mid = (samples[index] + samples[index + 1]) * 0.5
                val width = side.tick((samples[index] - samples[index + 1]) * 0.5, 0) * 1.22
                samples[index] = mid + width
                samples[index + 1] = mid - width
            }
        }
        for (index in 0 until count) samples[index] *= 1.04
    }

    fun reset() {
        filters.forEach(Section::reset)
        exciter.reset()
        side.reset()
    }

    private fun highPass(frequency: Double): DoubleArray = design(ParametricEqBand(frequency, 0.0, BUTTERWORTH_Q, FilterType.HPQ))

    private fun design(band: ParametricEqBand): DoubleArray =
        equalizerCoefficients(sampleRate, band.copy(frequency = minOf(band.frequency, sampleRate * 0.499)))

    private class Section(
        channels: Int,
    ) {
        private lateinit var coefficients: DoubleArray
        private val z1 = DoubleArray(channels)
        private val z2 = DoubleArray(channels)

        fun tune(design: DoubleArray) {
            coefficients = design
        }

        fun tick(
            sample: Double,
            channel: Int,
        ): Double {
            val output = coefficients[0] * sample + z1[channel]
            z1[channel] = coefficients[1] * sample - coefficients[3] * output + z2[channel]
            z2[channel] = coefficients[2] * sample - coefficients[4] * output
            return output
        }

        fun reset() {
            z1.fill(0.0)
            z2.fill(0.0)
        }
    }

    private companion object {
        const val BUTTERWORTH_Q = 0.7071067811865476
        const val EXCITER_AMOUNT = 0.18
    }
}

internal class DcBlocker(
    sampleRate: Int,
    channels: Int,
) {
    private val lastInput = DoubleArray(channels)
    private val lastOutput = DoubleArray(channels)
    private val pole = (1.0 - 2.0 * PI * 5.0 / sampleRate).coerceIn(0.0, 0.999)

    fun process(
        samples: DoubleArray,
        count: Int,
    ) {
        for (index in 0 until count) {
            val channel = index % lastInput.size
            val input = samples[index]
            val output = input - lastInput[channel] + pole * lastOutput[channel]
            lastInput[channel] = input
            lastOutput[channel] = output
            samples[index] = output
        }
    }

    fun reset() {
        lastInput.fill(0.0)
        lastOutput.fill(0.0)
    }
}

internal class SoftKneeLimiter(
    sampleRate: Int,
    private val channels: Int,
) {
    private val attack = exp(-1.0 / (sampleRate * 0.005).coerceAtLeast(1.0))
    private val release = exp(-1.0 / (sampleRate * 0.150).coerceAtLeast(1.0))
    private var envelope = 0.0
    private var ceilingDb = DEFAULT_DSP_LIMITER_CEILING_DB.toDouble()
    private var ceiling = 10.0.pow(ceilingDb / 20.0)
    private var kneeStart = 10.0.pow((ceilingDb - KNEE_DB) / 20.0)

    fun setCeiling(value: Float) {
        ceilingDb = value.takeIf(Float::isFinite)?.coerceIn(MIN_DSP_LIMITER_CEILING_DB, 0f)?.toDouble()
            ?: DEFAULT_DSP_LIMITER_CEILING_DB.toDouble()
        ceiling = 10.0.pow(ceilingDb / 20.0)
        kneeStart = 10.0.pow((ceilingDb - KNEE_DB) / 20.0)
    }

    fun process(
        samples: DoubleArray,
        count: Int,
    ): Double {
        var lastGain = 1.0
        for (start in 0 until count step channels) {
            val end = minOf(start + channels, count)
            var peak = 0.0
            for (index in start until end) peak = maxOf(peak, abs(samples[index]))
            val decay = if (peak > envelope) attack else release
            envelope = peak + decay * (envelope - peak)
            val gain =
                if (envelope <= kneeStart) {
                    1.0
                } else {
                    val over = 20.0 * log10(envelope) - ceilingDb + KNEE_DB
                    val reductionDb = if (over < KNEE_DB) over * over / (2.0 * KNEE_DB) else over - KNEE_DB / 2.0
                    10.0.pow(-reductionDb / 20.0)
                }
            lastGain = if (peak > ceiling) minOf(gain, ceiling / peak) else gain
            for (index in start until end) samples[index] = (samples[index] * gain).coerceIn(-ceiling, ceiling)
        }
        return -20.0 * log10(lastGain)
    }

    fun reset() {
        envelope = 0.0
    }

    private companion object {
        const val KNEE_DB = 6.0
    }
}

internal class TpdfDither {
    private var state = DEFAULT_DSP_DITHER_SEED

    fun reset(seed: Int) {
        state = if (seed == 0) DEFAULT_DSP_DITHER_SEED else seed
    }

    fun process(
        samples: DoubleArray,
        count: Int,
        bits: Int,
    ) {
        val steps = (1L shl (bits - 1)).toDouble()
        for (index in 0 until count) {
            val noise = nextUniform() - nextUniform()
            samples[index] = round(samples[index].coerceIn(-1.0, 1.0) * steps + noise) / steps
        }
    }

    private fun nextUniform(): Double {
        state = state xor (state shl 13)
        state = state xor (state ushr 17)
        state = state xor (state shl 5)
        return (state ushr 8) / 16_777_216.0
    }
}
