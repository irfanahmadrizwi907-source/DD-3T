package com.example.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.OpenableColumns
import java.nio.ByteOrder
import kotlin.math.min

data class DecodedAudioBuffer(
    val samples: FloatArray,
    val sampleRate: Int,
    val displayName: String,
)

/**
 * Decodes user-selected audio files (SAF zero-permission URI) into a looping mono FloatArray
 * resampled to the target DSP sample rate (capped at 60 seconds to keep memory bounded).
 */
object AudioFileDecoder {
    private const val MAX_DURATION_SECONDS = 60
    private const val DEQUEUE_TIMEOUT_US = 10_000L

    fun decodeToMonoFloat(
        context: Context,
        uri: Uri,
        targetSampleRate: Int,
    ): DecodedAudioBuffer {
        val displayName = resolveDisplayName(context, uri)
        val extractor = MediaExtractor()
        extractor.setDataSource(context, uri, null)

        var audioTrackIndex = -1
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val trackFormat = extractor.getTrackFormat(i)
            val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith("audio/")) {
                audioTrackIndex = i
                format = trackFormat
                break
            }
        }
        require(audioTrackIndex >= 0 && format != null) { "No audio track found" }

        extractor.selectTrack(audioTrackIndex)
        val mime = format.getString(MediaFormat.KEY_MIME)!!
        val srcSampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        val channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
            format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
        } else {
            1
        }
        val maxSourceSamples = srcSampleRate * MAX_DURATION_SECONDS

        val codec = MediaCodec.createDecoderByType(mime)
        val monoList = FloatArray(min(maxSourceSamples, srcSampleRate * 10))
        var storage = monoList
        var sampleCount = 0

        try {
            codec.configure(format, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false

            while (!outputDone && sampleCount < maxSourceSamples) {
                if (!inputDone) {
                    val inputIndex = codec.dequeueInputBuffer(DEQUEUE_TIMEOUT_US)
                    if (inputIndex >= 0) {
                        val inputBuffer = codec.getInputBuffer(inputIndex)
                        if (inputBuffer != null) {
                            val readSize = extractor.readSampleData(inputBuffer, 0)
                            if (readSize < 0) {
                                codec.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    0,
                                    0,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                                )
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    readSize,
                                    extractor.sampleTime,
                                    0,
                                )
                                extractor.advance()
                            }
                        }
                    }
                }

                val outputIndex = codec.dequeueOutputBuffer(bufferInfo, DEQUEUE_TIMEOUT_US)
                if (outputIndex >= 0) {
                    val outputBuffer = codec.getOutputBuffer(outputIndex)
                    if (outputBuffer != null && bufferInfo.size > 0) {
                        outputBuffer.order(ByteOrder.LITTLE_ENDIAN)
                        outputBuffer.position(bufferInfo.offset)
                        outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                        val shortBuffer = outputBuffer.asShortBuffer()
                        val frameCount = shortBuffer.remaining() / channelCount

                        val required = sampleCount + frameCount
                        if (required > storage.size && storage.size < maxSourceSamples) {
                            val nextSize = min(
                                maxSourceSamples,
                                maxOf(required, storage.size * 2),
                            )
                            storage = storage.copyOf(nextSize)
                        }

                        var frame = 0
                        while (frame < frameCount && sampleCount < maxSourceSamples) {
                            var sum = 0f
                            for (ch in 0 until channelCount) {
                                sum += shortBuffer.get() / 32768f
                            }
                            storage[sampleCount++] = sum / channelCount
                            frame++
                        }
                    }
                    codec.releaseOutputBuffer(outputIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                } else if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    // Format changed dynamically; continue decoding PCM 16-bit frames.
                }
            }
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            runCatching { extractor.release() }
        }

        require(sampleCount > 0) { "Audio file is empty" }
        val trimmed = storage.copyOf(sampleCount)
        val resampled = if (srcSampleRate == targetSampleRate) {
            trimmed
        } else {
            resampleLinear(trimmed, srcSampleRate, targetSampleRate)
        }
        return DecodedAudioBuffer(
            samples = resampled,
            sampleRate = targetSampleRate,
            displayName = displayName,
        )
    }

    private fun resampleLinear(
        input: FloatArray,
        srcRate: Int,
        dstRate: Int,
    ): FloatArray {
        val ratio = srcRate.toDouble() / dstRate.toDouble()
        val outLen = ((input.size / ratio).toInt()).coerceAtLeast(1)
        val out = FloatArray(outLen)
        for (i in 0 until outLen) {
            val pos = i * ratio
            val idx = pos.toInt().coerceAtMost(input.lastIndex)
            val nextIdx = (idx + 1).coerceAtMost(input.lastIndex)
            val frac = (pos - idx).toFloat()
            out[i] = input[idx] + (input[nextIdx] - input[idx]) * frac
        }
        return out
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "audio_clip"
    }
}
