package com.example.audio

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow

/**
 * Soft-knee dynamics compressor/limiter matching the DD-3T HTML engine:
 * threshold = -2 dBFS, knee = 8 dB, ratio = 6:1, attack = 3 ms, release = 200 ms.
 */
class SoftLimiter(sampleRate: Float) {
    private val thresholdDb = -2.0f
    private val kneeDb = 8.0f
    private val ratio = 6.0f

    private val attackCoeff = exp(-1.0 / (0.003 * sampleRate)).toFloat()
    private val releaseCoeff = exp(-1.0 / (0.200 * sampleRate)).toFloat()

    private var envelopeDb = 0f

    fun process(sample: Float): Float {
        val level = abs(sample).coerceAtLeast(1e-6f)
        val inputDb = 20f * log10(level)

        val gainReductionDb = computeGainReductionDb(inputDb)
        val coeff = if (gainReductionDb > envelopeDb) attackCoeff else releaseCoeff
        envelopeDb = coeff * envelopeDb + (1f - coeff) * gainReductionDb

        val gain = 10f.pow(-envelopeDb / 20f)
        return (sample * gain).coerceIn(-0.999f, 0.999f)
    }

    private fun computeGainReductionDb(inputDb: Float): Float {
        val halfKnee = kneeDb * 0.5f
        val slope = 1f - 1f / ratio
        return when {
            inputDb < thresholdDb - halfKnee -> 0f
            inputDb > thresholdDb + halfKnee -> (inputDb - thresholdDb) * slope
            else -> {
                val x = inputDb - thresholdDb + halfKnee
                (slope * x * x) / (2f * kneeDb)
            }
        }
    }

    fun reset() {
        envelopeDb = 0f
    }
}
