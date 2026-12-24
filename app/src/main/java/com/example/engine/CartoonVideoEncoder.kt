package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.view.Surface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Hardware-accelerated native MP4 encoder combining H.264 video (720x1280 @ 10 fps)
 * rendered via [CartoonRenderer] onto a MediaCodec input Surface and AAC audio
 * from [AudioPcmProvider] into an MPEG-4 file via [MediaMuxer].
 */
class CartoonVideoEncoder(
    private val context: Context,
    private val renderer: CartoonRenderer
) {
    data class EncodeProgress(
        val currentFrame: Int,
        val totalFrames: Int,
        val progress: Float
    )

    private class PendingSample(
        val isVideo: Boolean,
        val data: ByteBuffer,
        val info: MediaCodec.BufferInfo
    )

    companion object {
        const val VIDEO_MIME = MediaFormat.MIMETYPE_VIDEO_AVC
        const val AUDIO_MIME = MediaFormat.MIMETYPE_AUDIO_AAC
        const val FPS = 10
        const val FRAME_DURATION_US = 1_000_000L / FPS
        const val VIDEO_BITRATE = 850_000
        const val AUDIO_BITRATE = 64_000
        private const val AUDIO_CHUNK_SAMPLES = 1024
        private const val DRAIN_TIMEOUT_US = 5_000L
    }

    suspend fun encode(
        lines: List<String>,
        durationMinutes: Int,
        is3D: Boolean,
        backgroundBitmap: Bitmap?,
        audioUri: Uri?,
        onProgress: (EncodeProgress) -> Unit,
        onFinalizing: () -> Unit
    ): File = withContext(Dispatchers.Default) {
        val safeMinutes = durationMinutes.coerceIn(1, 30)
        val totalFrames = safeMinutes * 60 * FPS
        val totalAudioSamples = safeMinutes * 60L * AudioPcmProvider.SAMPLE_RATE

        // Optionally decode custom audio clip before starting codecs
        val customPcm: ShortArray? = if (audioUri != null) {
            AudioPcmProvider.decodeAudioUriToMonoPcm(context, audioUri)
        } else {
            null
        }

        val videosDir = File(context.cacheDir, "videos").apply { mkdirs() }
        val outputFile = File(videosDir, "diamondclip_${System.currentTimeMillis()}.mp4")

        var videoCodec: MediaCodec? = null
        var audioCodec: MediaCodec? = null
        var inputSurface: Surface? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var videoTrackIndex = -1
        var audioTrackIndex = -1
        var videoFrameOutCount = 0L
        var completed = false

        val pendingSamples = mutableListOf<PendingSample>()
        val videoInfo = MediaCodec.BufferInfo()
        val audioInfo = MediaCodec.BufferInfo()

        fun flushPendingIfReady() {
            if (!muxerStarted && videoTrackIndex >= 0 && audioTrackIndex >= 0) {
                muxer?.start()
                muxerStarted = true
                for (sample in pendingSamples) {
                    val track = if (sample.isVideo) videoTrackIndex else audioTrackIndex
                    muxer?.writeSampleData(track, sample.data, sample.info)
                }
                pendingSamples.clear()
            }
        }

        fun drainVideo(endOfStream: Boolean) {
            val codec = videoCodec ?: return
            var seenEos = false
            while (true) {
                val outIndex = codec.dequeueOutputBuffer(
                    videoInfo,
                    if (endOfStream) 10_000L else 0L
                )
                when {
                    outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (!endOfStream || seenEos) break
                    }
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (videoTrackIndex < 0) {
                            videoTrackIndex = muxer!!.addTrack(codec.outputFormat)
                            flushPendingIfReady()
                        }
                    }
                    outIndex >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIndex)
                        val isConfig = (videoInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                        val isEos = (videoInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                        if (outBuf != null && videoInfo.size > 0 && !isConfig) {
                            // Stamp exact monotonic presentation time so video length matches durationMinutes
                            val ptsUs = videoFrameOutCount * FRAME_DURATION_US
                            videoFrameOutCount++
                            val fixedInfo = MediaCodec.BufferInfo().apply {
                                set(videoInfo.offset, videoInfo.size, ptsUs, videoInfo.flags)
                            }
                            outBuf.position(videoInfo.offset)
                            outBuf.limit(videoInfo.offset + videoInfo.size)
                            if (muxerStarted && videoTrackIndex >= 0) {
                                muxer!!.writeSampleData(videoTrackIndex, outBuf, fixedInfo)
                            } else {
                                val copy = ByteBuffer.allocateDirect(videoInfo.size)
                                copy.put(outBuf)
                                copy.flip()
                                fixedInfo.offset = 0
                                pendingSamples.add(PendingSample(true, copy, fixedInfo))
                            }
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                        if (isEos) {
                            seenEos = true
                            break
                        }
                    }
                    else -> break
                }
            }
        }

        fun drainAudio(endOfStream: Boolean) {
            val codec = audioCodec ?: return
            var seenEos = false
            while (true) {
                val outIndex = codec.dequeueOutputBuffer(
                    audioInfo,
                    if (endOfStream) 10_000L else 0L
                )
                when {
                    outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (!endOfStream || seenEos) break
                    }
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (audioTrackIndex < 0) {
                            audioTrackIndex = muxer!!.addTrack(codec.outputFormat)
                            flushPendingIfReady()
                        }
                    }
                    outIndex >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIndex)
                        val isConfig = (audioInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                        val isEos = (audioInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                        if (outBuf != null && audioInfo.size > 0 && !isConfig) {
                            val fixedInfo = MediaCodec.BufferInfo().apply {
                                set(
                                    audioInfo.offset,
                                    audioInfo.size,
                                    audioInfo.presentationTimeUs.coerceAtLeast(0L),
                                    audioInfo.flags
                                )
                            }
                            outBuf.position(audioInfo.offset)
                            outBuf.limit(audioInfo.offset + audioInfo.size)
                            if (muxerStarted && audioTrackIndex >= 0) {
                                muxer!!.writeSampleData(audioTrackIndex, outBuf, fixedInfo)
                            } else {
                                val copy = ByteBuffer.allocateDirect(audioInfo.size)
                                copy.put(outBuf)
                                copy.flip()
                                fixedInfo.offset = 0
                                pendingSamples.add(PendingSample(false, copy, fixedInfo))
                            }
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                        if (isEos) {
                            seenEos = true
                            break
                        }
                    }
                    else -> break
                }
            }
        }

        try {
            // Configure Video Encoder (H.264 / Surface input)
            val videoFormat = MediaFormat.createVideoFormat(
                VIDEO_MIME,
                CartoonRenderer.WIDTH_INT,
                CartoonRenderer.HEIGHT_INT
            ).apply {
                setInteger(
                    MediaFormat.KEY_COLOR_FORMAT,
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
                )
                setInteger(MediaFormat.KEY_BIT_RATE, VIDEO_BITRATE)
                setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 5)
            }
            videoCodec = MediaCodec.createEncoderByType(VIDEO_MIME)
            videoCodec.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = videoCodec.createInputSurface()
            videoCodec.start()

            // Configure Audio Encoder (AAC-LC / Mono)
            val audioFormat = MediaFormat.createAudioFormat(
                AUDIO_MIME,
                AudioPcmProvider.SAMPLE_RATE,
                1
            ).apply {
                setInteger(
                    MediaFormat.KEY_AAC_PROFILE,
                    MediaCodecInfo.CodecProfileLevel.AACObjectLC
                )
                setInteger(MediaFormat.KEY_BIT_RATE, AUDIO_BITRATE)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, AUDIO_CHUNK_SAMPLES * 4)
            }
            audioCodec = MediaCodec.createEncoderByType(AUDIO_MIME)
            audioCodec.configure(audioFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            audioCodec.start()

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            var audioSamplesQueued = 0L
            val pcmChunk = ShortArray(AUDIO_CHUNK_SAMPLES)

            fun feedAudioUpTo(targetSamples: Long) {
                val codec = audioCodec ?: return
                while (audioSamplesQueued < targetSamples) {
                    val inIndex = codec.dequeueInputBuffer(DRAIN_TIMEOUT_US)
                    if (inIndex < 0) {
                        drainAudio(false)
                        continue
                    }
                    val inBuf = codec.getInputBuffer(inIndex) ?: break
                    inBuf.clear()
                    inBuf.order(ByteOrder.LITTLE_ENDIAN)

                    val remaining = (targetSamples - audioSamplesQueued).toInt()
                    val count = remaining.coerceAtMost(AUDIO_CHUNK_SAMPLES)
                    val chunk = if (count == AUDIO_CHUNK_SAMPLES) pcmChunk else ShortArray(count)
                    AudioPcmProvider.fillChunk(chunk, audioSamplesQueued, customPcm)
                    for (s in chunk) {
                        inBuf.putShort(s)
                    }
                    val ptsUs = (audioSamplesQueued * 1_000_000L) / AudioPcmProvider.SAMPLE_RATE
                    codec.queueInputBuffer(inIndex, 0, count * 2, ptsUs, 0)
                    audioSamplesQueued += count
                    drainAudio(false)
                }
            }

            // Main encoding loop
            for (frame in 0 until totalFrames) {
                if (!currentCoroutineContext().isActive) {
                    throw CancellationException("Encoding cancelled")
                }

                // Keep audio slightly ahead of video so muxer interleaves smoothly
                val targetAudioSamples = (((frame + 1L) * AudioPcmProvider.SAMPLE_RATE) / FPS)
                    .coerceAtMost(totalAudioSamples)
                feedAudioUpTo(targetAudioSamples)

                val canvas = inputSurface.lockCanvas(null)
                try {
                    renderer.drawFrame(
                        canvas = canvas,
                        timeSec = frame.toFloat() / FPS.toFloat(),
                        lines = lines,
                        is3D = is3D,
                        backgroundBitmap = backgroundBitmap,
                        targetWidth = canvas.width.toFloat(),
                        targetHeight = canvas.height.toFloat()
                    )
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drainVideo(false)

                if (frame % 10 == 0 || frame == totalFrames - 1) {
                    onProgress(
                        EncodeProgress(
                            currentFrame = frame + 1,
                            totalFrames = totalFrames,
                            progress = (frame + 1).toFloat() / totalFrames.toFloat()
                        )
                    )
                }
            }

            if (!currentCoroutineContext().isActive) {
                throw CancellationException("Encoding cancelled")
            }

            onFinalizing()

            // Feed any trailing audio samples and signal EOS for both codecs
            feedAudioUpTo(totalAudioSamples)
            val eosInIndex = audioCodec.dequeueInputBuffer(10_000L)
            if (eosInIndex >= 0) {
                val endPtsUs = (audioSamplesQueued * 1_000_000L) / AudioPcmProvider.SAMPLE_RATE
                audioCodec.queueInputBuffer(
                    eosInIndex, 0, 0, endPtsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                )
            }
            videoCodec.signalEndOfInputStream()

            drainAudio(true)
            drainVideo(true)
            flushPendingIfReady()

            if (!muxerStarted) {
                throw IllegalStateException("MP4 ফাইল তৈরি সম্পন্ন হয়নি")
            }
            completed = true
            outputFile
        } finally {
            try {
                videoCodec?.stop()
            } catch (_: Throwable) {
            }
            try {
                videoCodec?.release()
            } catch (_: Throwable) {
            }
            try {
                audioCodec?.stop()
            } catch (_: Throwable) {
            }
            try {
                audioCodec?.release()
            } catch (_: Throwable) {
            }
            try {
                inputSurface?.release()
            } catch (_: Throwable) {
            }
            try {
                if (muxerStarted) {
                    muxer?.stop()
                }
            } catch (_: Throwable) {
            }
            try {
                muxer?.release()
            } catch (_: Throwable) {
            }
            if (!completed && outputFile.exists()) {
                outputFile.delete()
            }
        }
    }
}
