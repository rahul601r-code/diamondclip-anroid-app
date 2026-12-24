package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AnimationStyle
import com.example.data.ExportState
import com.example.data.VideoDuration
import com.example.data.toBengaliDigits
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavyNight
import com.example.ui.theme.NavyOutline
import com.example.ui.theme.NavyPill
import com.example.ui.theme.OnAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun StudioHeader(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(NavyNight)
                .border(2.5.dp, AmberGold, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.diamondclip_logo_1798088344732),
                contentDescription = stringResource(R.string.logo_cd),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(60.dp)
                    .scale(1.16f)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    maxLines = 1
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = AmberContainer
                ) {
                    Text(
                        text = "MP4",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun StoryEditorCard(
    storyText: String,
    sceneCount: Int,
    copiedFeedback: Boolean,
    enabled: Boolean,
    onStoryChanged: (String) -> Unit,
    onResetSample: () -> Unit,
    onCopyStory: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, NavyOutline.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.story_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = AmberContainer
                ) {
                    Text(
                        text = stringResource(R.string.story_scene_count, sceneCount.toBengaliDigits()),
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberGlow,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = storyText,
                onValueChange = onStoryChanged,
                enabled = enabled,
                placeholder = {
                    Text(
                        text = stringResource(R.string.story_placeholder),
                        color = TextMuted
                    )
                },
                minLines = 4,
                maxLines = 8,
                shape = RoundedCornerShape(14.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = NavyNight,
                    unfocusedContainerColor = NavyNight,
                    disabledContainerColor = NavyNight.copy(alpha = 0.6f),
                    focusedBorderColor = AmberGold,
                    unfocusedBorderColor = NavyOutline,
                    cursorColor = AmberGold
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("story_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onResetSample,
                    enabled = enabled,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("reset_story_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.story_reset_button),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }

                TextButton(
                    onClick = onCopyStory,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("copy_story_button")
                ) {
                    Icon(
                        imageVector = if (copiedFeedback) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = if (copiedFeedback) EmeraldReady else AmberGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (copiedFeedback) R.string.story_copied else R.string.story_copy_button
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (copiedFeedback) EmeraldReady else AmberGold
                    )
                }
            }
        }
    }
}

@Composable
fun StyleSelectorSection(
    selectedStyle: AnimationStyle,
    enabled: Boolean,
    onStyleSelected: (AnimationStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.style_label),
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            modifier = Modifier.padding(bottom = 8.dp, start = 2.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimationStyle.entries.forEach { style ->
                val isSelected = style == selectedStyle
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) AmberContainer else NavyCard,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "style_bg"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (isSelected) AmberGold else NavyOutline.copy(alpha = 0.6f),
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "style_border"
                )

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 66.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(enabled = enabled) { onStyleSelected(style) }
                        .testTag("style_option_${style.id}"),
                    shape = RoundedCornerShape(18.dp),
                    color = bgColor,
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) AmberGold else NavyPill),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (style.is3D) Icons.Rounded.ViewInAr else Icons.Rounded.Layers,
                                contentDescription = null,
                                tint = if (isSelected) OnAmber else TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(style.labelRes),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) AmberGlow else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(style.descRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DurationSelectorSection(
    selectedDuration: VideoDuration,
    enabled: Boolean,
    onDurationSelected: (VideoDuration) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.duration_label),
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            modifier = Modifier.padding(bottom = 8.dp, start = 2.dp)
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VideoDuration.entries.forEach { duration ->
                val isSelected = duration == selectedDuration
                val chipBg by animateColorAsState(
                    targetValue = if (isSelected) AmberGold else NavyPill,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dur_bg"
                )
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(enabled = enabled) { onDurationSelected(duration) }
                        .testTag("duration_chip_${duration.minutes}m"),
                    shape = RoundedCornerShape(999.dp),
                    color = chipBg,
                    border = if (isSelected) {
                        BorderStroke(1.5.dp, AmberGlow)
                    } else {
                        BorderStroke(1.dp, NavyOutline.copy(alpha = 0.45f))
                    }
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(duration.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) OnAmber else Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MediaAttachmentSection(
    backgroundBitmap: Bitmap?,
    audioDisplayName: String?,
    enabled: Boolean,
    onPickBackground: () -> Unit,
    onClearBackground: () -> Unit,
    onPickAudio: () -> Unit,
    onClearAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.media_section_title),
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            modifier = Modifier.padding(start = 2.dp)
        )

        // Background Photo Picker Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(enabled = enabled, onClick = onPickBackground)
                .testTag("pick_background_card"),
            shape = RoundedCornerShape(18.dp),
            color = NavyCard,
            border = BorderStroke(
                1.dp,
                if (backgroundBitmap != null) AmberGold.copy(alpha = 0.7f) else NavyOutline.copy(alpha = 0.6f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (backgroundBitmap != null) {
                    Image(
                        bitmap = backgroundBitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.bg_thumb_cd),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.5.dp, AmberGold, RoundedCornerShape(12.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(NavyElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            tint = AmberGold,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.bg_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            if (backgroundBitmap != null) R.string.bg_selected else R.string.bg_pick
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (backgroundBitmap != null) EmeraldReady else TextSecondary
                    )
                }

                if (backgroundBitmap != null) {
                    IconButton(
                        onClick = onClearBackground,
                        enabled = enabled,
                        modifier = Modifier.testTag("clear_background_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.bg_clear),
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Audio Picker Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(enabled = enabled, onClick = onPickAudio)
                .testTag("pick_audio_card"),
            shape = RoundedCornerShape(18.dp),
            color = NavyCard,
            border = BorderStroke(
                1.dp,
                if (audioDisplayName != null) AmberGold.copy(alpha = 0.7f) else NavyOutline.copy(alpha = 0.6f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (audioDisplayName != null) AmberContainer else NavyElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (audioDisplayName != null) {
                            Icons.Rounded.GraphicEq
                        } else {
                            Icons.Rounded.MusicNote
                        },
                        contentDescription = null,
                        tint = AmberGold,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.audio_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = audioDisplayName ?: stringResource(R.string.audio_default_active),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (audioDisplayName != null) EmeraldReady else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (audioDisplayName != null) {
                    IconButton(
                        onClick = onClearAudio,
                        enabled = enabled,
                        modifier = Modifier.testTag("clear_audio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.audio_clear),
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExportControlSection(
    exportState: ExportState,
    mediaErrorMessage: String?,
    onCreateVideo: () -> Unit,
    onCancel: () -> Unit,
    onSaveToGallery: () -> Unit,
    onPlayVideo: () -> Unit,
    onShareVideo: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEncoding = exportState is ExportState.Preparing ||
        exportState is ExportState.Encoding ||
        exportState is ExportState.Finalizing

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Inline error banner
        AnimatedVisibility(
            visible = mediaErrorMessage != null,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            mediaErrorMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ErrorContainer,
                    border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = ErrorCoral,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissError) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.close_cd),
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Primary CTA Button ("ভিডিও তৈরি করুন")
        Button(
            onClick = onCreateVideo,
            enabled = !isEncoding,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CrimsonPrimary,
                contentColor = Color.White,
                disabledContainerColor = CrimsonPrimary.copy(alpha = 0.45f),
                disabledContentColor = Color.White.copy(alpha = 0.7f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("create_video_button")
        ) {
            Icon(
                imageVector = if (isEncoding) Icons.Rounded.AutoAwesome else Icons.Rounded.MovieCreation,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.create_video_button),
                style = MaterialTheme.typography.titleMedium
            )
        }

        // Progress Card while encoding
        AnimatedVisibility(
            visible = isEncoding,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = NavyCard,
                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    when (exportState) {
                        is ExportState.Preparing -> {
                            Text(
                                text = stringResource(R.string.status_preparing),
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberGlow
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = AmberGold,
                                trackColor = NavyNight
                            )
                        }
                        is ExportState.Encoding -> {
                            val pct = (exportState.progress * 100f).toInt().coerceIn(0, 100)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.status_progress,
                                        pct.toBengaliDigits()
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AmberGlow
                                )
                                Text(
                                    text = stringResource(
                                        R.string.status_frame_detail,
                                        exportState.currentFrame.toBengaliDigits(),
                                        exportState.totalFrames.toBengaliDigits()
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { exportState.progress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = AmberGold,
                                trackColor = NavyNight,
                                strokeCap = StrokeCap.Round
                            )
                        }
                        is ExportState.Finalizing -> {
                            Text(
                                text = stringResource(R.string.status_finalizing),
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberGlow
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = EmeraldReady,
                                trackColor = NavyNight
                            )
                        }
                        else -> Unit
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NavyOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("cancel_video_button")
                    ) {
                        Text(
                            text = stringResource(R.string.cancel_button),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Cancelled status
        AnimatedVisibility(visible = exportState is ExportState.Cancelled) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavyElevated
            ) {
                Text(
                    text = stringResource(R.string.status_cancelled),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                )
            }
        }

        // Error status
        AnimatedVisibility(visible = exportState is ExportState.Error) {
            if (exportState is ExportState.Error) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ErrorContainer,
                    border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = ErrorCoral,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.status_error, exportState.message),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Generated Video Ready Card
        AnimatedVisibility(
            visible = exportState is ExportState.Success,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            if (exportState is ExportState.Success) {
                GeneratedVideoCard(
                    state = exportState,
                    onSaveToGallery = onSaveToGallery,
                    onPlayVideo = onPlayVideo,
                    onShareVideo = onShareVideo
                )
            }
        }
    }
}

@Composable
private fun GeneratedVideoCard(
    state: ExportState.Success,
    onSaveToGallery: () -> Unit,
    onPlayVideo: () -> Unit,
    onShareVideo: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("generated_video_card"),
        shape = RoundedCornerShape(22.dp),
        color = EmeraldContainer,
        border = BorderStroke(1.5.dp, EmeraldReady.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(EmeraldContainer, Color(0xFF0D281D))
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = EmeraldReady,
                    modifier = Modifier.size(26.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.output_ready_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(
                            R.string.video_meta,
                            stringResource(state.durationLabelRes),
                            stringResource(state.styleLabelRes)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Golden Download / Save to Gallery button
            Button(
                onClick = onSaveToGallery,
                enabled = !state.savedToGallery,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberGold,
                    contentColor = OnAmber,
                    disabledContainerColor = EmeraldReady.copy(alpha = 0.25f),
                    disabledContentColor = EmeraldReady
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("download_video_button")
            ) {
                Icon(
                    imageVector = if (state.savedToGallery) {
                        Icons.Rounded.Check
                    } else {
                        Icons.Rounded.Download
                    },
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (state.savedToGallery) R.string.saved_button else R.string.download_button
                    ),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPlayVideo,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldReady.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("play_video_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.play_video_button),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }

                OutlinedButton(
                    onClick = onShareVideo,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_video_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = AmberGlow,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.share_button),
                        style = MaterialTheme.typography.labelLarge,
                        color = AmberGlow
                    )
                }
            }
        }
    }
}
