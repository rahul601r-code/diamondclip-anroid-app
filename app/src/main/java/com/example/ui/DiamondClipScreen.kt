package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.ExportState
import com.example.engine.MediaStorageHelper
import com.example.ui.components.DurationSelectorSection
import com.example.ui.components.ExportControlSection
import com.example.ui.components.MediaAttachmentSection
import com.example.ui.components.PreviewStageCard
import com.example.ui.components.StoryEditorCard
import com.example.ui.components.StudioHeader
import com.example.ui.components.StyleSelectorSection
import com.example.ui.components.VideoPlayerDialog
import com.example.ui.theme.AmberGold
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyNight

@Composable
fun DiamondClipScreen(
    onKeepScreenOnChanged: (Boolean) -> Unit,
    viewModel: DiamondClipViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val savedToastText = stringResource(R.string.saved_toast)
    val shareChooserTitle = stringResource(R.string.share_button)

    // Keep screen awake while encoding (native equivalent of wakeLock)
    LaunchedEffect(state.isEncoding) {
        onKeepScreenOnChanged(state.isEncoding)
    }
    DisposableEffect(Unit) {
        onDispose { onKeepScreenOnChanged(false) }
    }

    // Notify once saved to MediaStore gallery
    val savedFlag = (state.exportState as? ExportState.Success)?.savedToGallery == true
    LaunchedEffect(savedFlag) {
        if (savedFlag) {
            Toast.makeText(context, savedToastText, Toast.LENGTH_SHORT).show()
        }
    }

    // Zero-permission Android Photo Picker for background image
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        viewModel.onBackgroundImagePicked(uri)
    }

    // Zero-permission SAF Document Picker for optional audio / voiceover
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Non-persistable URI is still readable for current session
            }
            viewModel.onAudioPicked(uri)
        }
    }

    val onCopyStory: () -> Unit = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("DiamondClip Story", state.storyText))
        viewModel.markStoryCopied()
    }

    val onShareVideo: () -> Unit = {
        val success = state.exportState as? ExportState.Success
        if (success != null) {
            val intent = MediaStorageHelper.createShareIntent(context, success.outputFile)
            context.startActivity(Intent.createChooser(intent, shareChooserTitle))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NavyNight, NavyDeep, Color(0xFF13254D))
                )
            )
    ) {
        // Subtle ambient golden radial glow at top-left behind mascot logo
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(AmberGold.copy(alpha = 0.14f), Color.Transparent),
                        radius = 480f
                    )
                )
        )

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding: PaddingValues ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                val isWide = maxWidth >= 720.dp

                if (isWide) {
                    // Two-pane canonical studio layout for tablets / unfolded foldables
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 1160.dp)
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1.1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            StudioHeader()
                            StoryEditorCard(
                                storyText = state.storyText,
                                sceneCount = state.scenes.size,
                                copiedFeedback = state.copiedFeedback,
                                enabled = !state.isEncoding,
                                onStoryChanged = viewModel::onStoryChanged,
                                onResetSample = viewModel::resetToSampleStory,
                                onCopyStory = onCopyStory
                            )
                            StyleSelectorSection(
                                selectedStyle = state.style,
                                enabled = !state.isEncoding,
                                onStyleSelected = viewModel::onStyleSelected
                            )
                            DurationSelectorSection(
                                selectedDuration = state.duration,
                                enabled = !state.isEncoding,
                                onDurationSelected = viewModel::onDurationSelected
                            )
                            MediaAttachmentSection(
                                backgroundBitmap = state.backgroundBitmap,
                                audioDisplayName = state.audioDisplayName,
                                enabled = !state.isEncoding,
                                onPickBackground = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onClearBackground = viewModel::clearBackgroundImage,
                                onPickAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                onClearAudio = viewModel::clearAudio
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.9f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            PreviewStageCard(
                                renderer = viewModel.renderer,
                                scenes = state.scenes,
                                style = state.style,
                                backgroundBitmap = state.backgroundBitmap,
                                previewTimeSec = state.previewTimeSec,
                                isPlaying = state.isPreviewPlaying,
                                currentSceneIndex = state.currentSceneIndex,
                                onTogglePlay = viewModel::togglePreview,
                                onReplay = viewModel::replayPreview
                            )
                            ExportControlSection(
                                exportState = state.exportState,
                                mediaErrorMessage = state.mediaErrorMessage,
                                onCreateVideo = viewModel::startVideoGeneration,
                                onCancel = viewModel::cancelVideoGeneration,
                                onSaveToGallery = viewModel::saveVideoToGallery,
                                onPlayVideo = viewModel::openVideoPlayer,
                                onShareVideo = onShareVideo,
                                onDismissError = viewModel::clearMediaError
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                } else {
                    // Single-column mobile-first studio layout
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 560.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        StudioHeader()

                        PreviewStageCard(
                            renderer = viewModel.renderer,
                            scenes = state.scenes,
                            style = state.style,
                            backgroundBitmap = state.backgroundBitmap,
                            previewTimeSec = state.previewTimeSec,
                            isPlaying = state.isPreviewPlaying,
                            currentSceneIndex = state.currentSceneIndex,
                            onTogglePlay = viewModel::togglePreview,
                            onReplay = viewModel::replayPreview
                        )

                        StoryEditorCard(
                            storyText = state.storyText,
                            sceneCount = state.scenes.size,
                            copiedFeedback = state.copiedFeedback,
                            enabled = !state.isEncoding,
                            onStoryChanged = viewModel::onStoryChanged,
                            onResetSample = viewModel::resetToSampleStory,
                            onCopyStory = onCopyStory
                        )

                        StyleSelectorSection(
                            selectedStyle = state.style,
                            enabled = !state.isEncoding,
                            onStyleSelected = viewModel::onStyleSelected
                        )

                        DurationSelectorSection(
                            selectedDuration = state.duration,
                            enabled = !state.isEncoding,
                            onDurationSelected = viewModel::onDurationSelected
                        )

                        MediaAttachmentSection(
                            backgroundBitmap = state.backgroundBitmap,
                            audioDisplayName = state.audioDisplayName,
                            enabled = !state.isEncoding,
                            onPickBackground = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onClearBackground = viewModel::clearBackgroundImage,
                            onPickAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                            onClearAudio = viewModel::clearAudio
                        )

                        ExportControlSection(
                            exportState = state.exportState,
                            mediaErrorMessage = state.mediaErrorMessage,
                            onCreateVideo = viewModel::startVideoGeneration,
                            onCancel = viewModel::cancelVideoGeneration,
                            onSaveToGallery = viewModel::saveVideoToGallery,
                            onPlayVideo = viewModel::openVideoPlayer,
                            onShareVideo = onShareVideo,
                            onDismissError = viewModel::clearMediaError
                        )

                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }
    }

    // In-app MP4 player dialog
    val successState = state.exportState as? ExportState.Success
    if (state.showVideoPlayerDialog && successState != null) {
        VideoPlayerDialog(
            videoFile = successState.outputFile,
            onDismiss = viewModel::closeVideoPlayer
        )
    }
}
