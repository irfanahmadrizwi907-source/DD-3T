package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Process
import com.example.model.AudioSourceMode
import com.example.model.DelayMode
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.tanh

/**
 * Real-time native DSP engine implementing the BOSS DD-3T Digital Delay signal chain:
 * Input -> HP(40Hz) -> inGain -> [Clean Dry] + [AA LP(8kHz) -> delayIn -> Delay(1.2s) ->
 * fbLP(5.2kHz / 12kHz) -> fbHP(140Hz) -> softSat(tanh(0.7x)/0.7) -> fbGain/wetGain] ->
 * Master(0.92) -> SoftLimiter(-2dB, knee 8dB, ratio 6:1).
 */
class Dd3tAudioEngine(
    val sampleRate: Int = 48_000,
    private val onSignalLevel: (Float) -> Unit,
    private val onLoopRecordingChanged: (Boolean) -> Unit,
) {
    private val running = AtomicBoolean(false)
    private var workerThread: Thread? = null

    @Volatile private var targetLevel = 0.5f
    @Volatile private var targetFeedback = 0.4f
    @Volatile private var targetTime = 0.5f
    @Volatile private var targetMode = DelayMode.MEDIUM_200MS
    @Volatile private var targetEffectOn = false
    @Volatile private var targetInputEnabled = true
    @Volatile private var sourceMode = AudioSourceMode.MIC
    @Volatile private var preferredOutputDevice: AudioDeviceInfo? = null
    @Volatile private var activeAudioTrack: AudioTrack? = null

    private val fileBufferRef = AtomicReference<FloatArray?>(null)
    private val fileReadPos = AtomicInteger(0)

    // Flag to re-trigger Short Loop window capture or mode transition cleanly on audio thread
    private val engageRequested = AtomicBoolean(true)

    fun updateParameters(
        level: Float,
        feedback: Float,
        time: Float,
        mode: DelayMode,
        effectOn: Boolean,
        inputEnabled: Boolean,
        triggerEngage: Boolean = false,
    ) {
        targetLevel = level.coerceIn(0f, 1f)
        targetFeedback = feedback.coerceIn(0f, 1f)
        targetTime = time.coerceIn(0f, 1f)
        targetMode = mode
        targetEffectOn = effectOn
        targetInputEnabled = inputEnabled
        if (triggerEngage) {
            engageRequested.set(true)
        }
    }

    fun setPreferredOutputDevice(deviceInfo: AudioDeviceInfo?): Boolean {
        preferredOutputDevice = deviceInfo
        val track = activeAudioTrack ?: return true
        return track.setPreferredDevice(deviceInfo)
    }

    fun startMic(): Result<Unit> {
        stop()
        sourceMode = AudioSourceMode.MIC
        fileBufferRef.set(null)
        return startWorker()
    }

    fun startFileLoop(samples: FloatArray): Result<Unit> {
        stop()
        sourceMode = AudioSourceMode.FILE
        fileBufferRef.set(samples)
        fileReadPos.set(0)
        return startWorker()
    }

    fun stop() {
        running.set(false)
        workerThread?.let { thread ->
            runCatching { thread.join(600) }
        }
        workerThread = null
        activeAudioTrack = null
        onSignalLevel(0f)
        onLoopRecordingChanged(false)
    }

    private fun startWorker(): Result<Unit> {
        val frameSize = 256
        val minTrackBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(frameSize * 2 * 4)

        val audioTrack = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(minTrackBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                .build()
        } catch (t: Throwable) {
            return Result.failure(t)
        }

        preferredOutputDevice?.let { device ->
            runCatching { audioTrack.setPreferredDevice(device) }
        }

        val audioRecord: AudioRecord? = if (sourceMode == AudioSourceMode.MIC) {
            try {
                createAudioRecord(frameSize)
            } catch (t: Throwable) {
                runCatching { audioTrack.release() }
                return Result.failure(t)
            }
        } else {
            null
        }

        activeAudioTrack = audioTrack
        running.set(true)
        engageRequested.set(true)

        val thread = Thread(
            {
                runAudioLoop(audioTrack, audioRecord, frameSize)
            },
            "dd3t-dsp-audio",
        )
        workerThread = thread
        thread.start()
        return Result.success(Unit)
    }

    @SuppressLint("MissingPermission")
    private fun createAudioRecord(frameSize: Int): AudioRecord {
        val minRecBytes = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(frameSize * 2 * 4)

        // Prefer UNPROCESSED or VOICE_RECOGNITION for dry unprocessed voice echo; fallback to MIC
        val candidateSources = intArrayOf(
            MediaRecorder.AudioSource.UNPROCESSED,
            MediaRecorder.AudioSource.MIC,
        )
        var lastError: Throwable? = null
        for (src in candidateSources) {
            try {
                val rec = AudioRecord(
                    src,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minRecBytes,
                )
                if (rec.state == AudioRecord.STATE_INITIALIZED) {
                    return rec
                }
                rec.release()
            } catch (t: Throwable) {
                lastError = t
            }
        }
        throw IllegalStateException("Microphone unavailable", lastError)
    }

    private fun runAudioLoop(
        audioTrack: AudioTrack,
        audioRecord: AudioRecord?,
        frameSize: Int,
    ) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)

        val sr = sampleRate.toFloat()
        val maxDelaySamples = (sr * 1.2f).toInt() + 4
        val delayLine = FloatArray(maxDelaySamples)
        var writeIdx = 0

        val hp = BiquadFilter().apply { configureHighPass(sr, 40f, 0.5f) }
        val aa = BiquadFilter().apply { configureLowPass(sr, 8000f, 0.6f) }
        val fbLp = BiquadFilter().apply { configureLowPass(sr, 5200f, 0.55f) }
        val fbHp = BiquadFilter().apply { configureHighPass(sr, 140f, 0.5f) }
        val limiter = SoftLimiter(sr)

        // Exponential smoothing coefficients matching HTML setTargetAtTime time constants
        val wetAlpha = (1.0 - exp(-1.0 / (0.020 * sr))).toFloat()
        val delayInAlpha = (1.0 - exp(-1.0 / (0.006 * sr))).toFloat()
        val fbAlpha = (1.0 - exp(-1.0 / (0.030 * sr))).toFloat()
        val delayTimeAlpha = (1.0 - exp(-1.0 / (0.050 * sr))).toFloat()
        val inputAlpha = (1.0 - exp(-1.0 / (0.010 * sr))).toFloat()

        var wetSmooth = wetGainFor(targetLevel)
        var delayInSmooth = 0f
        var fbSmooth = 0f
        var delaySamplesSmooth = (targetMode.delaySecondsFor(targetTime) * sr).coerceIn(1f, (maxDelaySamples - 2).toFloat())
        var inputGainSmooth = if (targetInputEnabled) 1f else 0f

        var loopActive = false
        var loopSamplesRemaining = 0
        var lastReportedLoopRec = false

        val inShorts = ShortArray(frameSize)
        val outShorts = ShortArray(frameSize)

        var meterCounter = 0
        var meterPeak = 0f
        val meterInterval = (sampleRate / 24).coerceAtLeast(frameSize)

        try {
            audioRecord?.startRecording()
            audioTrack.play()

            while (running.get()) {
                val readCount = if (audioRecord != null) {
                    audioRecord.read(inShorts, 0, frameSize, AudioRecord.READ_BLOCKING)
                } else {
                    readFromFileBuffer(inShorts, frameSize)
                }
                if (readCount <= 0) continue

                val mode = targetMode
                val effectOn = targetEffectOn
                val isSl = mode.isShortLoop

                if (engageRequested.getAndSet(false)) {
                    if (!isSl) {
                        loopActive = false
                        loopSamplesRemaining = 0
                        fbLp.retuneIfChanged(5200f)
                    } else {
                        fbLp.retuneIfChanged(12000f)
                        if (effectOn) {
                            val dSec = mode.delaySecondsFor(targetTime)
                            delaySamplesSmooth = (dSec * sr).coerceIn(1f, (maxDelaySamples - 2).toFloat())
                            loopSamplesRemaining = delaySamplesSmooth.toInt().coerceAtLeast(1)
                            loopActive = true
                            delayInSmooth = 1f
                            fbSmooth = 0f
                        } else {
                            loopActive = false
                            loopSamplesRemaining = 0
                            delayInSmooth = 0f
                            fbSmooth = 0f
                        }
                    }
                }

                val targetWet = wetGainFor(targetLevel)
                val targetIn = if (targetInputEnabled) 1f else 0f
                val targetDelaySamples = (mode.delaySecondsFor(targetTime) * sr)
                    .coerceIn(1f, (maxDelaySamples - 2).toFloat())
                val normalFb = min(0.95f, targetFeedback * 0.97f)

                val currentlyRecordingLoop = isSl && loopActive && loopSamplesRemaining > 0
                if (currentlyRecordingLoop != lastReportedLoopRec) {
                    lastReportedLoopRec = currentlyRecordingLoop
                    onLoopRecordingChanged(currentlyRecordingLoop)
                }

                for (i in 0 until readCount) {
                    val raw = inShorts[i] / 32768f
                    inputGainSmooth += inputAlpha * (targetIn - inputGainSmooth)
                    val cleanIn = hp.process(raw) * inputGainSmooth

                    wetSmooth += wetAlpha * (targetWet - wetSmooth)

                    val delayInTarget: Float
                    val fbTarget: Float
                    if (!isSl) {
                        delaySamplesSmooth += delayTimeAlpha * (targetDelaySamples - delaySamplesSmooth)
                        delayInTarget = if (effectOn) 1f else 0f
                        fbTarget = normalFb
                        delayInSmooth += delayInAlpha * (delayInTarget - delayInSmooth)
                        fbSmooth += fbAlpha * (fbTarget - fbSmooth)
                    } else if (!effectOn || !loopActive) {
                        delayInTarget = 0f
                        fbTarget = 0f
                        delayInSmooth += delayInAlpha * (delayInTarget - delayInSmooth)
                        fbSmooth += fbAlpha * (fbTarget - fbSmooth)
                    } else if (loopSamplesRemaining > 0) {
                        delayInSmooth = 1f
                        fbSmooth = 0f
                        loopSamplesRemaining--
                    } else {
                        delayInSmooth = 0f
                        fbSmooth = 1f
                    }

                    // Read interpolated delayed sample from circular buffer
                    var readIdx = writeIdx - delaySamplesSmooth
                    while (readIdx < 0f) readIdx += maxDelaySamples
                    val idx0 = readIdx.toInt()
                    val idx1 = if (idx0 + 1 >= maxDelaySamples) 0 else idx0 + 1
                    val frac = readIdx - idx0
                    val delayed = delayLine[idx0] + (delayLine[idx1] - delayLine[idx0]) * frac

                    // Feedback tone path + soft waveshaper saturation: tanh(x * 0.7) / 0.7
                    val shaped = softSaturate(fbHp.process(fbLp.process(delayed)))
                    val toDelay = aa.process(cleanIn) * delayInSmooth + shaped * fbSmooth
                    delayLine[writeIdx] = toDelay.coerceIn(-2f, 2f)
                    writeIdx++
                    if (writeIdx >= maxDelaySamples) writeIdx = 0

                    // Clean analog dry path + wet delay return -> master 0.92 -> soft limiter
                    val mix = (cleanIn + shaped * wetSmooth) * 0.92f
                    val out = limiter.process(mix)

                    val absOut = abs(out)
                    if (absOut > meterPeak) meterPeak = absOut
                    meterCounter++

                    outShorts[i] = (out * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                }

                if (meterCounter >= meterInterval) {
                    onSignalLevel(meterPeak.coerceIn(0f, 1f))
                    meterPeak = 0f
                    meterCounter = 0
                }

                audioTrack.write(outShorts, 0, readCount, AudioTrack.WRITE_BLOCKING)
            }
        } finally {
            runCatching { audioRecord?.stop() }
            runCatching { audioRecord?.release() }
            runCatching { audioTrack.stop() }
            runCatching { audioTrack.release() }
            activeAudioTrack = null
        }
    }

    private fun readFromFileBuffer(dest: ShortArray, count: Int): Int {
        val buf = fileBufferRef.get() ?: return 0
        if (buf.isEmpty()) return 0
        var pos = fileReadPos.get()
        for (i in 0 until count) {
            dest[i] = (buf[pos] * 32767f).toInt().coerceIn(-32768, 32767).toShort()
            pos++
            if (pos >= buf.size) pos = 0
        }
        fileReadPos.set(pos)
        return count
    }

    private fun wetGainFor(level: Float): Float = level.coerceIn(0f, 1f).pow(1.15f) * 1.15f

    private fun softSaturate(x: Float): Float = (tanh(x * 0.7) / 0.7).toFloat()
}
