package com.example.data

import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.StringRes
import com.example.R
import java.io.File

enum class AnimationStyle(
    val id: String,
    @StringRes val labelRes: Int,
    @StringRes val descRes: Int,
    val is3D: Boolean
) {
    STYLE_2D("2", R.string.style_2d, R.string.style_2d_desc, false),
    STYLE_3D("3", R.string.style_3d, R.string.style_3d_desc, true)
}

enum class VideoDuration(
    val minutes: Int,
    @StringRes val labelRes: Int
) {
    ONE_MIN(1, R.string.duration_1m),
    TWO_MIN(2, R.string.duration_2m),
    FIVE_MIN(5, R.string.duration_5m),
    TEN_MIN(10, R.string.duration_10m),
    THIRTY_MIN(30, R.string.duration_30m)
}

sealed interface ExportState {
    data object Idle : ExportState
    data object Preparing : ExportState
    data class Encoding(
        val progress: Float,
        val currentFrame: Int,
        val totalFrames: Int
    ) : ExportState
    data object Finalizing : ExportState
    data class Success(
        val outputFile: File,
        val durationLabelRes: Int,
        val styleLabelRes: Int,
        val savedToGallery: Boolean = false,
        val savedUri: Uri? = null
    ) : ExportState
    data object Cancelled : ExportState
    data class Error(val message: String) : ExportState
}

data class StudioUiState(
    val storyText: String = "",
    val style: AnimationStyle = AnimationStyle.STYLE_2D,
    val duration: VideoDuration = VideoDuration.ONE_MIN,
    val backgroundUri: Uri? = null,
    val backgroundBitmap: Bitmap? = null,
    val audioUri: Uri? = null,
    val audioDisplayName: String? = null,
    val previewTimeSec: Float = 0f,
    val isPreviewPlaying: Boolean = false,
    val previewTick: Int = 0,
    val exportState: ExportState = ExportState.Idle,
    val mediaErrorMessage: String? = null,
    val showVideoPlayerDialog: Boolean = false,
    val copiedFeedback: Boolean = false
) {
    val scenes: List<String>
        get() = storyText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

    val isEncoding: Boolean
        get() = exportState is ExportState.Preparing ||
            exportState is ExportState.Encoding ||
            exportState is ExportState.Finalizing

    val currentSceneIndex: Int
        get() {
            val count = scenes.size
            if (count == 0) return 0
            return (kotlin.math.floor(previewTimeSec / 8f).toInt().coerceAtLeast(0)) % count
        }
}

fun Int.toBengaliDigits(): String {
    val map = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    return toString().map { ch ->
        if (ch in '0'..'9') map[ch - '0'] else ch
    }.joinToString("")
}
