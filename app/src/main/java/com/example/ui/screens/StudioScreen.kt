package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CameraLens
import com.example.data.RecordingStatus
import com.example.data.SceneBackdrop
import com.example.data.SceneEntity
import com.example.data.StudioTab
import com.example.data.TransitionType
import com.example.hardware.CameraCaptureManager
import com.example.hardware.MediaStoreHelper
import com.example.ui.StudioUiState
import com.example.ui.components.BroadcastMonitorCard
import com.example.ui.components.SegmentedVuMeter
import com.example.ui.components.TallyPill
import com.example.ui.components.VuScaleHeader
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.TallyAmber
import com.example.ui.theme.TallyAmberContainer
import com.example.ui.theme.TallyCrimson
import com.example.ui.theme.TallyCrimsonContainer

@Composable
fun StudioScreen(
    uiState: StudioUiState,
    cameraManager: CameraCaptureManager,
    onRequestPermissions: () -> Unit,
    onEnableCamera: () -> Unit,
    onDisableCamera: () -> Unit,
    onCameraBound: (Boolean, String?) -> Unit,
    onFlipCamera: () -> Unit,
    onToggleTorch: () -> Unit,
    onToggleStudioMode: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onTransition: (TransitionType) -> Unit,
    onQuickSelectScene: (Long) -> Unit,
    onOpenOverlayEditor: (SceneEntity) -> Unit,
    onOpenClipsGallery: () -> Unit,
    onNavigateTab: (StudioTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = uiState.preferences
    val programScene = uiState.programScene
    val previewScene = uiState.previewScene
    val micChannel = uiState.audioChannels.firstOrNull { it.channelKey == "mic" }
    val micMuted = micChannel?.isMuted == true

    val isRecording = uiState.isRecording
    val recordingElapsedMs = (uiState.recordingStatus as? RecordingStatus.Recording)?.elapsedMs ?: 0L
    val recordingBytes = (uiState.recordingStatus as? RecordingStatus.Recording)?.bytesWritten ?: 0L

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick status & Studio Mode row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TallyPill(
                label = if (isRecording) stringResource(R.string.label_live_rec) else stringResource(R.string.label_standby),
                isLive = isRecording,
                color = if (isRecording) TallyCrimson else EmeraldBright,
                containerColor = if (isRecording) TallyCrimsonContainer else EmeraldContainer,
                timecode = if (isRecording) MediaStoreHelper.formatDuration(recordingElapsedMs) else null
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = prefs.studioModeEnabled,
                    onClick = onToggleStudioMode,
                    label = {
                        Text(
                            text = stringResource(R.string.label_studio_mode),
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                            contentDescription = stringResource(R.string.cd_toggle_studio_mode),
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TallyAmberContainer,
                        selectedLabelColor = TallyAmber,
                        selectedLeadingIconColor = TallyAmber,
                        containerColor = StudioSurface,
                        labelColor = StudioTextSecondary,
                        iconColor = StudioTextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = prefs.studioModeEnabled,
                        borderColor = StudioBorder,
                        selectedBorderColor = TallyAmber.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.testTag("studio_mode_toggle")
                )
            }
        }

        // Monitors: Single Program or Dual Preview / Program Studio Mode
        if (prefs.studioModeEnabled) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val sideBySide = maxWidth >= 660.dp
                if (sideBySide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            BroadcastMonitorCard(
                                monitorLabel = stringResource(R.string.label_preview),
                                tallyColor = TallyAmber,
                                scene = previewScene,
                                showLiveCamera = false,
                                hasCameraPermission = uiState.hasCameraPermission,
                                cameraEnabled = uiState.cameraEnabled,
                                cameraError = uiState.cameraError,
                                overlayVisible = previewScene?.overlayVisible == true,
                                cameraLens = prefs.cameraLens,
                                videoQuality = prefs.videoQuality,
                                torchEnabled = prefs.torchEnabled,
                                cameraManager = null,
                                onRequestCameraPermission = onRequestPermissions,
                                onEnableCamera = onEnableCamera,
                                onCameraBound = onCameraBound,
                                isProgram = false,
                                compactMode = true
                            )
                        }
                        TransitionDeck(
                            transitionDurationMs = prefs.transitionDurationMs,
                            vertical = true,
                            onCut = { onTransition(TransitionType.CUT) },
                            onFade = { onTransition(TransitionType.FADE) }
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            AnimatedProgramMonitor(
                                uiState = uiState,
                                cameraManager = cameraManager,
                                compactMode = true,
                                onRequestPermissions = onRequestPermissions,
                                onEnableCamera = onEnableCamera,
                                onCameraBound = onCameraBound
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BroadcastMonitorCard(
                            monitorLabel = stringResource(R.string.label_preview),
                            tallyColor = TallyAmber,
                            scene = previewScene,
                            showLiveCamera = false,
                            hasCameraPermission = uiState.hasCameraPermission,
                            cameraEnabled = uiState.cameraEnabled,
                            cameraError = uiState.cameraError,
                            overlayVisible = previewScene?.overlayVisible == true,
                            cameraLens = prefs.cameraLens,
                            videoQuality = prefs.videoQuality,
                            torchEnabled = prefs.torchEnabled,
                            cameraManager = null,
                            onRequestCameraPermission = onRequestPermissions,
                            onEnableCamera = onEnableCamera,
                            onCameraBound = onCameraBound,
                            isProgram = false,
                            compactMode = true
                        )
                        TransitionDeck(
                            transitionDurationMs = prefs.transitionDurationMs,
                            vertical = false,
                            onCut = { onTransition(TransitionType.CUT) },
                            onFade = { onTransition(TransitionType.FADE) }
                        )
                        AnimatedProgramMonitor(
                            uiState = uiState,
                            cameraManager = cameraManager,
                            compactMode = true,
                            onRequestPermissions = onRequestPermissions,
                            onEnableCamera = onEnableCamera,
                            onCameraBound = onCameraBound
                        )
                    }
                }
            }
        } else {
            AnimatedProgramMonitor(
                uiState = uiState,
                cameraManager = cameraManager,
                compactMode = false,
                onRequestPermissions = onRequestPermissions,
                onEnableCamera = onEnableCamera,
                onCameraBound = onCameraBound
            )
        }

        // Camera & Monitor Tool Strip
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToolActionButton(
                    icon = Icons.Default.Cameraswitch,
                    label = if (prefs.cameraLens == CameraLens.BACK) "Rear" else "Front",
                    contentDescription = stringResource(R.string.cd_flip_camera),
                    active = true,
                    onClick = onFlipCamera,
                    testTag = "flip_camera_button"
                )
                ToolActionButton(
                    icon = if (prefs.torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    label = "Flash",
                    contentDescription = stringResource(R.string.cd_toggle_flash),
                    active = prefs.torchEnabled,
                    tintOverride = if (prefs.torchEnabled) TallyAmber else null,
                    onClick = onToggleTorch,
                    testTag = "toggle_flash_button"
                )
                ToolActionButton(
                    icon = Icons.Default.Subtitles,
                    label = stringResource(R.string.action_overlay),
                    contentDescription = stringResource(R.string.cd_edit_overlay),
                    active = programScene?.overlayVisible == true,
                    onClick = { programScene?.let(onOpenOverlayEditor) },
                    testTag = "open_overlay_button"
                )
                ToolActionButton(
                    icon = Icons.Default.VideoLibrary,
                    label = if (uiState.recordings.isEmpty()) "Clips" else "Clips (${uiState.recordings.size})",
                    contentDescription = stringResource(R.string.cd_open_clips),
                    active = uiState.recordings.isNotEmpty(),
                    onClick = onOpenClipsGallery,
                    testTag = "open_clips_button"
                )
                if (uiState.cameraEnabled) {
                    ToolActionButton(
                        icon = Icons.Default.VideocamOff,
                        label = "Pause",
                        contentDescription = "Pause camera preview",
                        active = false,
                        onClick = onDisableCamera,
                        testTag = "pause_camera_button"
                    )
                }
            }
        }

        // Primary Live Control Deck
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "LIVE CONTROL",
                        style = MaterialTheme.typography.titleSmall,
                        color = StudioTextPrimary
                    )
                    if (isRecording && recordingBytes > 0L) {
                        Text(
                            text = MediaStoreHelper.formatBytes(recordingBytes),
                            style = MonoMetricStyle,
                            color = TallyCrimson
                        )
                    } else {
                        Text(
                            text = "${prefs.videoQuality.shortLabel} • ${prefs.targetFps} fps",
                            style = MonoMetricStyle,
                            color = StudioTextSecondary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (isRecording) onStopRecording() else onStartRecording()
                        },
                        enabled = uiState.recordingStatus !is RecordingStatus.Finalizing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecording) TallyCrimson else EmeraldPrimary,
                            contentColor = if (isRecording) StudioTextPrimary else StudioObsidian
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .height(50.dp)
                            .testTag("record_button")
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (uiState.recordingStatus) {
                                is RecordingStatus.Recording -> stringResource(R.string.action_stop)
                                is RecordingStatus.Finalizing -> "Saving…"
                                RecordingStatus.Idle -> stringResource(R.string.action_record)
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = { onNavigateTab(StudioTab.SETTINGS) },
                        border = BorderStroke(1.dp, StudioBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("stream_setup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Podcasts,
                            contentDescription = null,
                            tint = EmeraldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_stream_setup),
                            color = StudioTextPrimary,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Compact Live Mic Meter Strip
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateTab(StudioTab.AUDIO) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (micMuted) Icons.Default.MicOff else Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = if (micMuted) TallyCrimson else EmeraldBright,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Microphone",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTextSecondary
                            )
                        }
                        Text(
                            text = when {
                                isRecording -> "RECORDING"
                                !uiState.hasAudioPermission -> "TAP TO ALLOW"
                                micMuted -> "MUTED"
                                else -> "${micChannel?.gainPercent ?: 100}% GAIN"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isRecording -> TallyCrimson
                                micMuted -> TallyCrimson
                                else -> EmeraldBright
                            }
                        )
                    }
                    SegmentedVuMeter(
                        reading = uiState.micMeter,
                        isMuted = micMuted || isRecording,
                        segmentCount = 28
                    )
                    if (!isRecording) {
                        VuScaleHeader(
                            rmsDb = uiState.micMeter.rmsDb,
                            isMuted = micMuted,
                            isClipping = uiState.micMeter.isClipping
                        )
                    }
                }

                Text(
                    text = if (prefs.isRtmpConfigured) {
                        stringResource(R.string.streaming_status_configured)
                    } else {
                        stringResource(R.string.streaming_status_disconnected)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (prefs.isRtmpConfigured) TallyAmber else StudioTextMuted
                )
            }
        }

        // Quick Scene Switcher Strip
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (prefs.studioModeEnabled) "STAGE TO PREVIEW" else "QUICK SCENES",
                    style = MaterialTheme.typography.titleSmall,
                    color = StudioTextSecondary
                )
                Text(
                    text = "${uiState.scenes.size} scenes",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioTextMuted
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.scenes.forEach { scene ->
                    val isProgram = scene.id == programScene?.id
                    val isPreview = prefs.studioModeEnabled && scene.id == previewScene?.id
                    val borderColor = when {
                        isProgram -> if (isRecording) TallyCrimson else EmeraldPrimary
                        isPreview -> TallyAmber
                        else -> StudioBorder
                    }
                    val bgColor = when {
                        isProgram -> if (isRecording) TallyCrimsonContainer else EmeraldContainer
                        isPreview -> TallyAmberContainer
                        else -> StudioSurface
                    }
                    val backdrop = SceneBackdrop.fromKey(scene.backdropType)

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = bgColor,
                        border = BorderStroke(1.2.dp, borderColor),
                        modifier = Modifier
                            .clickable { onQuickSelectScene(scene.id) }
                            .testTag("quick_scene_${scene.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isProgram -> if (isRecording) TallyCrimson else EmeraldBright
                                                isPreview -> TallyAmber
                                                else -> StudioTextMuted
                                            }
                                        )
                                )
                                Text(
                                    text = scene.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StudioTextPrimary,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = when {
                                    isProgram -> "PROGRAM"
                                    isPreview -> "PREVIEW"
                                    else -> backdrop.displayName
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isProgram -> if (isRecording) TallyCrimson else EmeraldBright
                                    isPreview -> TallyAmber
                                    else -> StudioTextMuted
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun AnimatedProgramMonitor(
    uiState: StudioUiState,
    cameraManager: CameraCaptureManager,
    compactMode: Boolean,
    onRequestPermissions: () -> Unit,
    onEnableCamera: () -> Unit,
    onCameraBound: (Boolean, String?) -> Unit
) {
    val prefs = uiState.preferences
    val programScene = uiState.programScene
    val duration = if (uiState.lastTransitionType == TransitionType.CUT) 0 else prefs.transitionDurationMs

    AnimatedContent(
        targetState = programScene,
        transitionSpec = {
            fadeIn(animationSpec = tween(duration)) togetherWith fadeOut(animationSpec = tween(duration))
        },
        contentKey = { "${it?.id}_${uiState.transitionCounter}" },
        label = "program_transition"
    ) { targetScene ->
        val showLive = targetScene?.id == programScene?.id && uiState.isProgramCameraSourceVisible
        BroadcastMonitorCard(
            monitorLabel = stringResource(R.string.label_program),
            tallyColor = if (uiState.isRecording) TallyCrimson else EmeraldPrimary,
            scene = targetScene,
            showLiveCamera = showLive,
            hasCameraPermission = uiState.hasCameraPermission,
            cameraEnabled = uiState.cameraEnabled,
            cameraError = uiState.cameraError,
            overlayVisible = uiState.isProgramOverlayVisible,
            cameraLens = prefs.cameraLens,
            videoQuality = prefs.videoQuality,
            torchEnabled = prefs.torchEnabled,
            cameraManager = cameraManager,
            onRequestCameraPermission = onRequestPermissions,
            onEnableCamera = onEnableCamera,
            onCameraBound = onCameraBound,
            isProgram = true,
            compactMode = compactMode
        )
    }
}

@Composable
private fun TransitionDeck(
    transitionDurationMs: Int,
    vertical: Boolean,
    onCut: () -> Unit,
    onFade: () -> Unit
) {
    if (vertical) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(86.dp)
        ) {
            Button(
                onClick = onCut,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioSurfaceHigh,
                    contentColor = StudioTextPrimary
                ),
                border = BorderStroke(1.dp, StudioBorder),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("transition_cut_button")
            ) {
                Text(stringResource(R.string.action_cut), style = MaterialTheme.typography.labelLarge)
            }
            Button(
                onClick = onFade,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = StudioObsidian
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("transition_fade_button")
            ) {
                Text(stringResource(R.string.action_fade), style = MaterialTheme.typography.labelLarge)
            }
            Text(
                text = "${transitionDurationMs}ms",
                style = MaterialTheme.typography.labelSmall,
                color = StudioTextMuted
            )
        }
    } else {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onCut,
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("transition_cut_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_cut),
                        color = StudioTextPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Button(
                    onClick = onFade,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = StudioObsidian
                    ),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(48.dp)
                        .testTag("transition_fade_button")
                ) {
                    Text(
                        text = "${stringResource(R.string.action_fade)}  •  ${transitionDurationMs}ms",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    contentDescription: String,
    active: Boolean,
    tintOverride: androidx.compose.ui.graphics.Color? = null,
    onClick: () -> Unit,
    testTag: String
) {
    val tint = tintOverride ?: if (active) EmeraldBright else StudioTextSecondary
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = tint,
                maxLines = 1
            )
        }
    }
}
