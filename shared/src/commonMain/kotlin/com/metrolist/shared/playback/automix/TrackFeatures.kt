/*
 * Ported from Natune's shared-domain/automix. Based on BitChord and Orchard.
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package com.metrolist.shared.playback.automix

internal object TrackFeatures {
    val sampleRate: Double = 11_025.0

    fun analyze(
        samples: FloatArray,
        durationSeconds: Double,
        performanceMode: AutomixPerformanceMode = AutomixPerformanceMode.BALANCED,
        checkActive: () -> Unit,
    ): Features? = CompactAutomixAnalyzer.analyze(samples, durationSeconds, performanceMode, checkActive)

    fun resample(
        samples: FloatArray,
        inputRate: Double,
        outputRate: Double = sampleRate,
        checkActive: () -> Unit,
    ): FloatArray? = CompactAutomixAnalyzer.resample(samples, inputRate, outputRate, checkActive)

    /** The subset of the analyzer's output the transition policy reads. */
    data class Features(
        val duration: Double,
        val bpm: Double,
        val beatInterval: Double,
        val firstBeat: Double,
        val beatConfidence: Double,
        val key: String,
        val keyConfidence: Double,
        val audibleStartTime: Double,
        val pickupTime: Double,
        val introEndTime: Double,
        val outroStartTime: Double,
        val contentEndTime: Double,
        val mixInTime: Double,
        val mixOutTime: Double,
        val vocalProbability: Double,
        val downbeats: List<Double>,
        val phraseBoundaries: List<Double>,
        val vocalActivityMask: List<Double>,
        val energyCurve: List<EnergySample>,
        val lowEnergyCurve: List<EnergySample>,
        val mixInCandidates: List<MixCandidate>,
        val mixOutCandidates: List<MixCandidate>,
        val finalFadeOnsetTime: Double? = null,
    )
}
