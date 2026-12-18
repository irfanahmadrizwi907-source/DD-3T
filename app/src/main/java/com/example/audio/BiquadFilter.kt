package com.example.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Direct Form II Transposed biquad filter matching Web Audio API BiquadFilterNode formulas.
 */
class BiquadFilter {
    private var b0 = 1.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var a1 = 0.0
    private var a2 = 0.0

    private var z1 = 0.0
    private var z2 = 0.0

    private var currentSampleRate = 48000f
    private var currentFreq = 1000f
    private var currentQ = 0.707f
    private var isHighPass = false

    fun configureLowPass(sampleRate: Float, frequencyHz: Float, q: Float) {
        isHighPass = false
        currentSampleRate = sampleRate
        currentFreq = frequencyHz
        currentQ = q
        val w0 = 2.0 * PI * frequencyHz.coerceIn(20f, sampleRate * 0.45f) / sampleRate
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q.coerceAtLeast(0.05f))

        val a0 = 1.0 + alpha
        b0 = ((1.0 - cosW0) * 0.5) / a0
        b1 = (1.0 - cosW0) / a0
        b2 = ((1.0 - cosW0) * 0.5) / a0
        a1 = (-2.0 * cosW0) / a0
        a2 = (1.0 - alpha) / a0
    }

    fun configureHighPass(sampleRate: Float, frequencyHz: Float, q: Float) {
        isHighPass = true
        currentSampleRate = sampleRate
        currentFreq = frequencyHz
        currentQ = q
        val w0 = 2.0 * PI * frequencyHz.coerceIn(10f, sampleRate * 0.45f) / sampleRate
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q.coerceAtLeast(0.05f))

        val a0 = 1.0 + alpha
        b0 = ((1.0 + cosW0) * 0.5) / a0
        b1 = -(1.0 + cosW0) / a0
        b2 = ((1.0 + cosW0) * 0.5) / a0
        a1 = (-2.0 * cosW0) / a0
        a2 = (1.0 - alpha) / a0
    }

    fun retuneIfChanged(frequencyHz: Float) {
        if (kotlin.math.abs(frequencyHz - currentFreq) > 1f) {
            if (isHighPass) {
                configureHighPass(currentSampleRate, frequencyHz, currentQ)
            } else {
                configureLowPass(currentSampleRate, frequencyHz, currentQ)
            }
        }
    }

    fun process(input: Float): Float {
        val x = input.toDouble()
        val y = b0 * x + z1
        z1 = b1 * x - a1 * y + z2
        z2 = b2 * x - a2 * y
        return y.toFloat()
    }

    fun reset() {
        z1 = 0.0
        z2 = 0.0
    }
}
