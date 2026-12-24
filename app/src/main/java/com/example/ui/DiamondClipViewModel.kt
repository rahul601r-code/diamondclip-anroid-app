package com.example.ui

import android.app.Application
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AnimationStyle
import com.example.data.ExportState
import com.example.data.StoryPreferences
import com.example.data.StudioUiState
import com.example.data.VideoDuration
import com.example.engine.CartoonRenderer
import com.example.engine.CartoonVideoEncoder
import com.example.engine.MediaStorageHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DiamondClipViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private val prefs = StoryPreferences(context)
    private val defaultStory = context.getString(R.string.story_default)

    private val captionTypeface: Typeface? = try {
        ResourcesCompat.getFont(context, R.font.hind_siliguri)
    } catch (_: Throwable) {
        null
    }

    val renderer = CartoonRenderer(captionTypeface)
    private val encoder = CartoonVideoEncoder(context, renderer)

    private val _uiState = MutableStateFlow(
        StudioUiState(
            storyText = prefs.loadStory(defaultStory),
            style = prefs.loadStyle(),
            duration = prefs.loadDuration()
        )
    )
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private var previewJob: Job? = null
    private var encodeJob: Job? = null
    private var feedbackJob: Job? = null

    fun onStoryChanged(newText: String) {
        prefs.saveStory(newText)
        _uiState.update { state ->
            state.copy(
                storyText = newText,
                mediaErrorMessage = null
            )
        }
    }

    fun resetToSampleStory() {
        prefs.saveStory(defaultStory)
        _uiState.update { state ->
            state.copy(
                storyText = defaultStory,
                previewTimeSec = 0f,
                mediaErrorMessage = null
            )
        }
    }

    fun onStyleSelected(style: AnimationStyle) {
        prefs.saveStyle(style)
        _uiState.update { it.copy(style = style) }
    }

    fun onDurationSelected(duration: VideoDuration) {
        prefs.saveDuration(duration)
        _uiState.update { it.copy(duration = duration) }
    }

    fun onBackgroundImagePicked(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            try {
                val bitmap = MediaStorageHelper.loadSampledBitmap(context, uri, 1280)
                if (bitmap == null) {
                    _uiState.update {
                        it.copy(
                            backgroundUri = null,
                            backgroundBitmap = null,
                            mediaErrorMessage = context.getString(R.string.bg_error)
                        )
                    }
                    return@launch
                }
                _uiState.update {
                    it.copy(
                        backgroundUri = uri,
                        backgroundBitmap = bitmap,
                        mediaErrorMessage = null
                    )
                }
                startPreview(restart = true)
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(
                        backgroundUri = null,
                        backgroundBitmap = null,
                        mediaErrorMessage = context.getString(R.string.bg_error)
                    )
                }
            }
        }
    }

    fun clearBackgroundImage() {
        _uiState.update {
            it.copy(
                backgroundUri = null,
                backgroundBitmap = null,
                mediaErrorMessage = null
            )
        }
    }

    fun onAudioPicked(uri: Uri?) {
        if (uri == null) return
        val name = MediaStorageHelper.getDisplayName(context, uri)
            ?: uri.lastPathSegment
            ?: context.getString(R.string.audio_label)
        _uiState.update {
            it.copy(
                audioUri = uri,
                audioDisplayName = name,
                mediaErrorMessage = null
            )
        }
    }

    fun clearAudio() {
        _uiState.update {
            it.copy(
                audioUri = null,
                audioDisplayName = null,
                mediaErrorMessage = null
            )
        }
    }

    fun togglePreview() {
        if (_uiState.value.isPreviewPlaying) {
            pausePreview()
        } else {
            startPreview(restart = false)
        }
    }

    fun startPreview(restart: Boolean = false) {
        val state = _uiState.value
        if (state.scenes.isEmpty()) {
            _uiState.update {
                it.copy(mediaErrorMessage = context.getString(R.string.story_error_empty))
            }
            return
        }
        val totalPreviewSec = state.scenes.size * CartoonRenderer.SCENE_DURATION_SEC
        val startTime = if (restart || state.previewTimeSec >= totalPreviewSec - 0.15f) {
            0f
        } else {
            state.previewTimeSec
        }

        previewJob?.cancel()
        _uiState.update {
            it.copy(
                previewTimeSec = startTime,
                isPreviewPlaying = true,
                mediaErrorMessage = null
            )
        }

        previewJob = viewModelScope.launch {
            var t = startTime
            while (true) {
                delay(100L) // 10 fps preview matching encoder & HTML
                t += 0.1f
                if (t >= totalPreviewSec) {
                    _uiState.update {
                        it.copy(previewTimeSec = 0f, isPreviewPlaying = false)
                    }
                    break
                } else {
                    _uiState.update { it.copy(previewTimeSec = t) }
                }
            }
        }
    }

    fun pausePreview() {
        previewJob?.cancel()
        previewJob = null
        _uiState.update { it.copy(isPreviewPlaying = false) }
    }

    fun replayPreview() {
        startPreview(restart = true)
    }

    fun startVideoGeneration() {
        val snapshot = _uiState.value
        val lines = snapshot.scenes
        if (lines.isEmpty()) {
            _uiState.update {
                it.copy(
                    mediaErrorMessage = context.getString(R.string.story_error_empty),
                    exportState = ExportState.Error(context.getString(R.string.story_error_empty))
                )
            }
            return
        }

        pausePreview()
        encodeJob?.cancel()

        _uiState.update {
            it.copy(
                exportState = ExportState.Preparing,
                mediaErrorMessage = null,
                showVideoPlayerDialog = false
            )
        }

        encodeJob = viewModelScope.launch {
            try {
                val outputFile = encoder.encode(
                    lines = lines,
                    durationMinutes = snapshot.duration.minutes,
                    is3D = snapshot.style.is3D,
                    backgroundBitmap = snapshot.backgroundBitmap,
                    audioUri = snapshot.audioUri,
                    onProgress = { progress ->
                        _uiState.update {
                            it.copy(
                                exportState = ExportState.Encoding(
                                    progress = progress.progress,
                                    currentFrame = progress.currentFrame,
                                    totalFrames = progress.totalFrames
                                )
                            )
                        }
                    },
                    onFinalizing = {
                        _uiState.update { it.copy(exportState = ExportState.Finalizing) }
                    }
                )
                _uiState.update {
                    it.copy(
                        exportState = ExportState.Success(
                            outputFile = outputFile,
                            durationLabelRes = snapshot.duration.labelRes,
                            styleLabelRes = snapshot.style.labelRes
                        )
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update { it.copy(exportState = ExportState.Cancelled) }
            } catch (t: Throwable) {
                val errMsg = t.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: context.getString(R.string.error_no_encoder)
                _uiState.update { it.copy(exportState = ExportState.Error(errMsg)) }
            }
        }
    }

    fun cancelVideoGeneration() {
        encodeJob?.cancel()
        encodeJob = null
    }

    fun saveVideoToGallery() {
        val current = _uiState.value.exportState
        if (current !is ExportState.Success || current.savedToGallery) return

        viewModelScope.launch {
            try {
                val savedUri = MediaStorageHelper.saveVideoToGallery(context, current.outputFile)
                _uiState.update {
                    val latest = it.exportState
                    if (latest is ExportState.Success && latest.outputFile == current.outputFile) {
                        it.copy(
                            exportState = latest.copy(
                                savedToGallery = true,
                                savedUri = savedUri
                            ),
                            mediaErrorMessage = null
                        )
                    } else {
                        it
                    }
                }
            } catch (t: Throwable) {
                val msg = context.getString(
                    R.string.save_error,
                    t.localizedMessage ?: "Unknown error"
                )
                _uiState.update { it.copy(mediaErrorMessage = msg) }
            }
        }
    }

    fun openVideoPlayer() {
        if (_uiState.value.exportState is ExportState.Success) {
            pausePreview()
            _uiState.update { it.copy(showVideoPlayerDialog = true) }
        }
    }

    fun closeVideoPlayer() {
        _uiState.update { it.copy(showVideoPlayerDialog = false) }
    }

    fun markStoryCopied() {
        feedbackJob?.cancel()
        _uiState.update { it.copy(copiedFeedback = true) }
        feedbackJob = viewModelScope.launch {
            delay(2000L)
            _uiState.update { it.copy(copiedFeedback = false) }
        }
    }

    fun clearMediaError() {
        _uiState.update { it.copy(mediaErrorMessage = null) }
    }

    override fun onCleared() {
        previewJob?.cancel()
        encodeJob?.cancel()
        feedbackJob?.cancel()
        super.onCleared()
    }
}
