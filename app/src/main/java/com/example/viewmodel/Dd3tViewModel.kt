package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.audio.AudioFileDecoder
import com.example.audio.AudioOutputManager
import com.example.audio.Dd3tAudioEngine
import com.example.model.AudioOutputOption
import com.example.model.AudioSourceMode
import com.example.model.DelayMode
import com.example.model.PedalUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class Dd3tViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext

    private val _uiState = MutableStateFlow(PedalUiState())
    val uiState: StateFlow<PedalUiState> = _uiState.asStateFlow()

    private val engine = Dd3tAudioEngine(
        sampleRate = 48_000,
        onSignalLevel = { peak ->
            _uiState.update { it.copy(signalLevel = peak) }
        },
        onLoopRecordingChanged = { recording ->
            _uiState.update { it.copy(loopRecording = recording) }
        },
    )

    private val outputManager = AudioOutputManager(
        context = appContext,
        onDevicesChanged = { options ->
            _uiState.update { state ->
                val stillValid = options.any { it.id == state.selectedOutputId }
                state.copy(
                    outputOptions = options,
                    selectedOutputId = if (stillValid) state.selectedOutputId else null,
                )
            }
        },
    )

    private val tapTimestamps = ArrayDeque<Long>()
    private var toastJob: Job? = null
    private var tempoBlinkJob: Job? = null
    private var tempoIdleJob: Job? = null
    private var cachedFileSamples: FloatArray? = null

    init {
        outputManager.startListening()
        syncEngine(triggerEngage = false)
    }

    fun setLevel(value: Float) {
        _uiState.update { it.copy(level = value.coerceIn(0f, 1f)) }
        syncEngine(triggerEngage = false)
    }

    fun setFeedback(value: Float) {
        _uiState.update { it.copy(feedback = value.coerceIn(0f, 1f)) }
        syncEngine(triggerEngage = false)
    }

    fun setTime(value: Float) {
        _uiState.update { it.copy(time = value.coerceIn(0f, 1f)) }
        syncEngine(triggerEngage = false)
    }

    fun setMode(mode: DelayMode) {
        val current = _uiState.value
        if (current.mode == mode) return
        _uiState.update { it.copy(mode = mode) }
        syncEngine(triggerEngage = true)
        showToast(appContext.getString(R.string.flash_mode_changed, mode.label), 1200L)
    }

    fun cycleMode() {
        val nextIndex = (_uiState.value.mode.ordinal + 1) % DelayMode.entries.size
        setMode(DelayMode.fromIndex(nextIndex))
    }

    fun toggleEffect() {
        val next = !_uiState.value.effectOn
        _uiState.update { it.copy(effectOn = next) }
        syncEngine(triggerEngage = true)
    }

    fun onFootswitchTap() {
        if (_uiState.value.tempoMode) {
            tapTempo()
            bumpTempoIdle()
        } else {
            toggleEffect()
        }
    }

    fun onFootswitchLongPress() {
        if (_uiState.value.tempoMode) {
            exitTempoMode()
            return
        }
        tapTimestamps.clear()
        _uiState.update { it.copy(tempoMode = true, tempoBlinkOn = true) }
        showToast(appContext.getString(R.string.flash_enter_tempo), 2500L)

        tempoBlinkJob?.cancel()
        tempoBlinkJob = viewModelScope.launch {
            var lit = true
            while (true) {
                delay(180L)
                lit = !lit
                _uiState.update { it.copy(tempoBlinkOn = lit) }
            }
        }
        bumpTempoIdle()
    }

    private fun bumpTempoIdle() {
        tempoIdleJob?.cancel()
        tempoIdleJob = viewModelScope.launch {
            delay(3000L)
            exitTempoMode()
        }
    }

    private fun exitTempoMode() {
        tempoBlinkJob?.cancel()
        tempoBlinkJob = null
        tempoIdleJob?.cancel()
        tempoIdleJob = null
        _uiState.update { it.copy(tempoMode = false, tempoBlinkOn = false) }
        showToast(appContext.getString(R.string.flash_tempo_set), 1200L)
    }

    fun tapTempo() {
        val now = SystemClock.elapsedRealtime()
        if (tapTimestamps.isNotEmpty() && now - tapTimestamps.last() > 2000L) {
            tapTimestamps.clear()
        }
        tapTimestamps.addLast(now)
        while (tapTimestamps.size > 5) {
            tapTimestamps.removeFirst()
        }
        if (tapTimestamps.size < 2) {
            showToast(appContext.getString(R.string.flash_tap_again), 900L)
            return
        }
        val avgMs = (tapTimestamps.last() - tapTimestamps.first()).toFloat() / (tapTimestamps.size - 1)
        val mode = _uiState.value.mode
        val normalized = mode.normalizedTimeFor(avgMs)
        _uiState.update { it.copy(time = normalized) }
        syncEngine(triggerEngage = false)
        val rounded = mode.delayMsFor(normalized).roundToInt()
        showToast(appContext.getString(R.string.flash_delay_ms, rounded), 1200L)
    }

    fun toggleInputEnabled() {
        val next = !_uiState.value.inputEnabled
        _uiState.update { it.copy(inputEnabled = next) }
        syncEngine(triggerEngage = false)
    }

    fun selectOutputDevice(option: AudioOutputOption) {
        val deviceInfo = outputManager.findDeviceInfoById(option.id)
        val ok = engine.setPreferredOutputDevice(deviceInfo)
        if (ok) {
            _uiState.update { it.copy(selectedOutputId = option.id) }
            showToast(appContext.getString(R.string.flash_output_changed, option.label), 1600L)
        } else {
            showToast(appContext.getString(R.string.flash_output_failed), 2200L)
        }
    }

    fun onMicPermissionDenied() {
        _uiState.update {
            it.copy(
                startError = appContext.getString(R.string.mic_permission_denied),
                showStartOverlay = true,
            )
        }
    }

    fun startMicInput() {
        _uiState.update { it.copy(startError = null, isLoadingFile = false) }
        viewModelScope.launch(Dispatchers.IO) {
            val result = engine.startMic()
            withContext(Dispatchers.Main) {
                result.onSuccess {
                    val enableEffect = !_uiState.value.mode.isShortLoop
                    _uiState.update {
                        it.copy(
                            sourceMode = AudioSourceMode.MIC,
                            showStartOverlay = false,
                            audioRunning = true,
                            inputEnabled = true,
                            effectOn = enableEffect,
                            startError = null,
                        )
                    }
                    syncEngine(triggerEngage = true)
                    showToast(appContext.getString(R.string.source_mic_label), 1400L)
                }.onFailure { err ->
                    val reason = err.message ?: "Error"
                    _uiState.update {
                        it.copy(
                            startError = appContext.getString(R.string.mic_open_failed, reason),
                            audioRunning = false,
                            showStartOverlay = true,
                        )
                    }
                }
            }
        }
    }

    fun loadAndPlayAudioFile(uri: Uri) {
        _uiState.update {
            it.copy(
                isLoadingFile = true,
                startError = null,
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val decoded = runCatching {
                AudioFileDecoder.decodeToMonoFloat(
                    context = appContext,
                    uri = uri,
                    targetSampleRate = engine.sampleRate,
                )
            }
            withContext(Dispatchers.Main) {
                decoded.onSuccess { buffer ->
                    cachedFileSamples = buffer.samples
                    val startResult = withContext(Dispatchers.IO) {
                        engine.startFileLoop(buffer.samples)
                    }
                    startResult.onSuccess {
                        val enableEffect = !_uiState.value.mode.isShortLoop
                        _uiState.update {
                            it.copy(
                                isLoadingFile = false,
                                sourceMode = AudioSourceMode.FILE,
                                loadedFileName = buffer.displayName,
                                showStartOverlay = false,
                                audioRunning = true,
                                inputEnabled = true,
                                effectOn = enableEffect,
                                startError = null,
                            )
                        }
                        syncEngine(triggerEngage = true)
                        showToast(
                            appContext.getString(R.string.flash_file_ready, buffer.displayName),
                            2200L,
                        )
                    }.onFailure { err ->
                        _uiState.update {
                            it.copy(
                                isLoadingFile = false,
                                startError = appContext.getString(
                                    R.string.file_decode_failed,
                                    err.message ?: "Track error",
                                ),
                            )
                        }
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingFile = false,
                            startError = appContext.getString(
                                R.string.file_decode_failed,
                                err.message ?: "Unsupported format",
                            ),
                        )
                    }
                }
            }
        }
    }

    fun enterPreviewMode() {
        engine.stop()
        val enableEffect = !_uiState.value.mode.isShortLoop
        _uiState.update {
            it.copy(
                sourceMode = AudioSourceMode.PREVIEW,
                showStartOverlay = false,
                audioRunning = false,
                effectOn = enableEffect,
                startError = null,
                isLoadingFile = false,
            )
        }
        showToast(appContext.getString(R.string.flash_preview_mode), 1800L)
    }

    fun openSourceSheet() {
        _uiState.update { it.copy(showStartOverlay = true, startError = null) }
    }

    fun dismissStartOverlay() {
        _uiState.update { it.copy(showStartOverlay = false, startError = null) }
    }

    fun pauseAudioIfBackgrounded() {
        if (_uiState.value.audioRunning) {
            engine.stop()
            _uiState.update { it.copy(audioRunning = false, signalLevel = 0f) }
        }
    }

    fun refreshOutputDevices() {
        outputManager.refreshDevices()
    }

    private fun syncEngine(triggerEngage: Boolean) {
        val state = _uiState.value
        engine.updateParameters(
            level = state.level,
            feedback = state.feedback,
            time = state.time,
            mode = state.mode,
            effectOn = state.effectOn,
            inputEnabled = state.inputEnabled,
            triggerEngage = triggerEngage,
        )
    }

    private fun showToast(message: String, durationMs: Long) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(durationMs)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        tempoBlinkJob?.cancel()
        tempoIdleJob?.cancel()
        toastJob?.cancel()
        outputManager.stopListening()
        engine.stop()
        cachedFileSamples = null
    }
}
