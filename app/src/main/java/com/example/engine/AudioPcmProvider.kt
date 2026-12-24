package com.example.engine

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * Provides mono 16-bit PCM audio samples at [SAMPLE_RATE] Hz for AAC encoding:
 * either decoded from a user-selected audio URI (looped smoothly) or synthesized
 * with DiamondClip's gentle 8-note melody matching the HTML reference.
 */
object AudioPcmProvider {
    const val SAMPLE_RATE = 44100
    private const val MAX_DECODED_SECONDS = 90
    private val MELODY_NOTES_HZ = doubleArrayOf(
        262.0, 294.0, 330.0, 392.0, 440.0, 392.0, 330.0, 294.0
    )

    fun decodeAudioUriToMonoPcm(context: Context, uri: Uri): ShortArray {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var inputFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    inputFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || inputFormat == null) {
                throw IllegalArgumentException("অডিও ট্র্যাক পাওয়া যায়নি")
            }

            extractor.selectTrack(audioTrackIndex)
            val mime = inputFormat.getString(MediaFormat.KEY_MIME)!!
            val srcSampleRate = if (inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
            } else {
                SAMPLE_RATE
            }
            var srcChannels = if (inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else {
                1
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(inputFormat, null, null, 0)
            codec.start()

            val maxSrcSamples = srcSampleRate * MAX_DECODED_SECONDS
            val monoAccumulator = ShortArrayBuilder(min(maxSrcSamples, srcSampleRate * 15))
            val info = MediaCodec.BufferInfo()
            var sawInputEos = false
            var sawOutputEos = false
            var actualSampleRate = srcSampleRate

            while (!sawOutputEos && monoAccumulator.size < maxSrcSamples) {
                if (!sawInputEos) {
                    val inIndex = codec.dequeueInputBuffer(10_000)
                    if (inIndex >= 0) {
                        val inBuffer = codec.getInputBuffer(inIndex)!!
                        val sampleSize = extractor.readSampleData(inBuffer, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(
                                inIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            )
                            sawInputEos = true
                        } else {
                            codec.queueInputBuffer(
                                inIndex, 0, sampleSize, extractor.sampleTime, 0
                            )
                            extractor.advance()
                        }
                    }
                }

                val outIndex = codec.dequeueOutputBuffer(info, 10_000)
                when {
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            actualSampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                                .coerceAtLeast(8000)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            srcChannels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                                .coerceAtLeast(1)
                        }
                    }
                    outIndex >= 0 -> {
                        val outBuffer = codec.getOutputBuffer(outIndex)
                        if (outBuffer != null && info.size > 0) {
                            outBuffer.position(info.offset)
                            outBuffer.limit(info.offset + info.size)
                            outBuffer.order(ByteOrder.LITTLE_ENDIAN)

                            val isFloat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                val fmt = codec.outputFormat
                                fmt.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                                    fmt.getInteger(MediaFormat.KEY_PCM_ENCODING) ==
                                    android.media.AudioFormat.ENCODING_PCM_FLOAT
                            } else {
                                false
                            }

                            if (isFloat) {
                                val floatBuf = outBuffer.asFloatBuffer()
                                val frameCount = floatBuf.remaining() / srcChannels
                                for (f in 0 until frameCount) {
                                    var sum = 0f
                                    for (c in 0 until srcChannels) {
                                        sum += floatBuf.get()
                                    }
                                    val s = (sum / srcChannels * 32767f)
                                        .coerceIn(-32768f, 32767f).toInt().toShort()
                                    monoAccumulator.add(s)
                                    if (monoAccumulator.size >= maxSrcSamples) break
                                }
                            } else {
                                val shortBuf = outBuffer.asShortBuffer()
                                val frameCount = shortBuf.remaining() / srcChannels
                                for (f in 0 until frameCount) {
                                    var sum = 0
                                    for (c in 0 until srcChannels) {
                                        sum += shortBuf.get().toInt()
                                    }
                                    monoAccumulator.add((sum / srcChannels).toShort())
                                    if (monoAccumulator.size >= maxSrcSamples) break
                                }
                            }
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutputEos = true
                        }
                    }
                }
            }

            val raw = monoAccumulator.toArray()
            if (raw.isEmpty()) {
                throw IllegalArgumentException("অডিও ফাইল থেকে সাউন্ড পড়া যায়নি")
            }
            return resampleLinear(raw, actualSampleRate, SAMPLE_RATE)
        } finally {
            try {
                codec?.stop()
            } catch (_: Throwable) {
            }
            try {
                codec?.release()
            } catch (_: Throwable) {
            }
            try {
                extractor.release()
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Fills [dest] with mono 16-bit PCM starting at global sample index [startSampleIndex].
     * Loops [customPcm] seamlessly when provided, otherwise synthesizes the 8-note melody.
     */
    fun fillChunk(dest: ShortArray, startSampleIndex: Long, customPcm: ShortArray?) {
        val halfSecond = SAMPLE_RATE / 2
        val melodyLen = MELODY_NOTES_HZ.size
        for (i in dest.indices) {
            val n = startSampleIndex + i
            if (customPcm != null && customPcm.isNotEmpty()) {
                val idx = (n % customPcm.size).toInt()
                dest[i] = customPcm[idx]
            } else {
                val u = (n % halfSecond).toDouble() / SAMPLE_RATE.toDouble()
                val noteIdx = ((n / halfSecond) % melodyLen).toInt()
                val env = min(1.0, u * 50.0) * exp(-4.0 * u)
                val sample = 0.22 * sin(2.0 * PI * MELODY_NOTES_HZ[noteIdx] * u) * env
                dest[i] = (sample * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
            }
        }
    }

    private fun resampleLinear(src: ShortArray, fromRate: Int, toRate: Int): ShortArray {
        if (fromRate == toRate || src.size < 2) return src
        val ratio = fromRate.toDouble() / toRate.toDouble()
        val outLen = (src.size / ratio).toInt().coerceAtLeast(1)
        val out = ShortArray(outLen)
        for (i in 0 until outLen) {
            val srcPos = i * ratio
            val idx0 = srcPos.toInt().coerceIn(0, src.lastIndex)
            val idx1 = (idx0 + 1).coerceIn(0, src.lastIndex)
            val frac = srcPos - idx0
            val v = src[idx0] * (1.0 - frac) + src[idx1] * frac
            out[i] = v.toInt().coerceIn(-32768, 32767).toShort()
        }
        return out
    }

    private class ShortArrayBuilder(initialCapacity: Int) {
        private var data = ShortArray(initialCapacity.coerceAtLeast(1024))
        var size = 0
            private set

        fun add(value: Short) {
            if (size >= data.size) {
                data = data.copyOf(data.size * 2)
            }
            data[size++] = value
        }

        fun toArray(): ShortArray = data.copyOf(size)
    }
}
