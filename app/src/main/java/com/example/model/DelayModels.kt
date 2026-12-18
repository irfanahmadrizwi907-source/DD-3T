package com.example.model

import kotlin.math.min

enum class DelayMode(
    val key: String,
    val label: String,
    val minMs: Float,
    val maxMs: Float,
    val knobAngleDeg: Float,
) {
    SHORT_50MS(key = "S", label = "S.50ms", minMs = 12.5f, maxMs = 50f, knobAngleDeg = -48f),
    MEDIUM_200MS(key = "M", label = "M.200ms", minMs = 50f, maxMs = 200f, knobAngleDeg = 0f),
    LONG_800MS(key = "L", label = "L.800ms", minMs = 200f, maxMs = 800f, knobAngleDeg = 30f),
    SHORT_LOOP(key = "SL", label = "SHORT LOOP", minMs = 50f, maxMs = 800f, knobAngleDeg = 62f);

    fun delayMsFor(normalizedTime: Float): Float {
        val clamped = normalizedTime.coerceIn(0f, 1f)
        return minMs + (maxMs - minMs) * clamped
    }

    fun delaySecondsFor(normalizedTime: Float): Float = delayMsFor(normalizedTime) / 1000f

    fun normalizedTimeFor(ms: Float): Float {
        val clamped = ms.coerceIn(minMs, maxMs)
        return (clamped - minMs) / (maxMs - minMs)
    }

    val isShortLoop: Boolean get() = this == SHORT_LOOP

    companion object {
        fun fromIndex(index: Int): DelayMode = entries[index.coerceIn(0, entries.lastIndex)]
    }
}

enum class AudioSourceMode {
    MIC,
    FILE,
    PREVIEW,
}

data class AudioOutputOption(
    val id: Int?, // null = Auto / Default system routing
    val label: String,
    val typeTag: String,
)

data class PedalUiState(
    val level: Float = 0.5f,
    val feedback: Float = 0.4f,
    val time: Float = 0.5f,
    val mode: DelayMode = DelayMode.MEDIUM_200MS,
    val effectOn: Boolean = false,
    val inputEnabled: Boolean = true,
    val tempoMode: Boolean = false,
    val tempoBlinkOn: Boolean = false,
    val sourceMode: AudioSourceMode = AudioSourceMode.MIC,
    val showStartOverlay: Boolean = true,
    val isLoadingFile: Boolean = false,
    val loadedFileName: String? = null,
    val audioRunning: Boolean = false,
    val startError: String? = null,
    val toastMessage: String? = null,
    val outputOptions: List<AudioOutputOption> = emptyList(),
    val selectedOutputId: Int? = null,
    val signalLevel: Float = 0f,
    val loopRecording: Boolean = false,
) {
    val delayMs: Float get() = mode.delayMsFor(time)
    val delaySeconds: Float get() = mode.delaySecondsFor(time)
    val feedbackAmount: Float get() = min(0.95f, feedback * 0.97f)
    val ledLit: Boolean get() = if (tempoMode) tempoBlinkOn else effectOn
    val selectedOutputLabel: String
        get() = outputOptions.firstOrNull { it.id == selectedOutputId }?.label ?: "Auto / Default"
}
