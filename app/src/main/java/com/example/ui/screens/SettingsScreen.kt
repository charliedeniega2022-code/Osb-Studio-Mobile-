package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TransitionType
import com.example.data.VideoQualityPreset
import com.example.hardware.MediaStoreHelper
import com.example.ui.StudioUiState
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.TallyAmber
import com.example.ui.theme.TallyCrimson

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: StudioUiState,
    onRtmpUrlChange: (String) -> Unit,
    onStreamKeyChange: (String) -> Unit,
    onVideoQualityChange: (VideoQualityPreset) -> Unit,
    onTargetFpsChange: (Int) -> Unit,
    onTransitionTypeChange: (TransitionType) -> Unit,
    onTransitionDurationChange: (Int) -> Unit,
    onOpenClipsGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = uiState.preferences
    var showStreamKey by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineSmall
        )

        // RTMP Output Section
        SettingsSectionCard(
            icon = Icons.Default.Podcasts,
            title = stringResource(R.string.settings_rtmp_section)
        ) {
            OutlinedTextField(
                value = prefs.rtmpUrl,
                onValueChange = onRtmpUrlChange,
                label = { Text(stringResource(R.string.settings_rtmp_url)) },
                placeholder = { Text("rtmps://live.example.com/app") },
                singleLine = true,
                isError = !prefs.isRtmpUrlValid,
                supportingText = if (!prefs.isRtmpUrlValid) {
                    { Text(stringResource(R.string.settings_rtmp_invalid_url), color = TallyCrimson) }
                } else null,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = StudioBorder,
                    focusedLabelColor = EmeraldBright,
                    errorBorderColor = TallyCrimson
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rtmp_url_input")
            )

            OutlinedTextField(
                value = prefs.streamKey,
                onValueChange = onStreamKeyChange,
                label = { Text(stringResource(R.string.settings_stream_key)) },
                singleLine = true,
                visualTransformation = if (showStreamKey) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(onClick = { showStreamKey = !showStreamKey }) {
                        Icon(
                            imageVector = if (showStreamKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = stringResource(R.string.cd_toggle_key_visibility)
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = StudioBorder,
                    focusedLabelColor = EmeraldBright
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stream_key_input")
            )

            Text(
                text = stringResource(R.string.settings_rtmp_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = TallyAmber
            )
        }

        // Video Capture Section
        SettingsSectionCard(
            icon = Icons.Default.Videocam,
            title = stringResource(R.string.settings_video_section)
        ) {
            Text(
                text = stringResource(R.string.settings_quality_label),
                style = MaterialTheme.typography.labelLarge,
                color = StudioTextSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VideoQualityPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = prefs.videoQuality == preset,
                        onClick = { onVideoQualityChange(preset) },
                        label = { Text(preset.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldContainer,
                            selectedLabelColor = EmeraldBright,
                            containerColor = StudioSurfaceHigh,
                            labelColor = StudioTextSecondary
                        )
                    )
                }
            }

            Text(
                text = stringResource(R.string.settings_fps_label),
                style = MaterialTheme.typography.labelLarge,
                color = StudioTextSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30, 60).forEach { fps ->
                    FilterChip(
                        selected = prefs.targetFps == fps,
                        onClick = { onTargetFpsChange(fps) },
                        label = { Text("$fps fps") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldContainer,
                            selectedLabelColor = EmeraldBright,
                            containerColor = StudioSurfaceHigh,
                            labelColor = StudioTextSecondary
                        )
                    )
                }
            }
        }

        // Studio Transitions Section
        SettingsSectionCard(
            icon = Icons.Default.SwapHoriz,
            title = stringResource(R.string.settings_transition_section)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TransitionType.entries.forEach { type ->
                    FilterChip(
                        selected = prefs.transitionType == type,
                        onClick = { onTransitionTypeChange(type) },
                        label = { Text(type.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldContainer,
                            selectedLabelColor = EmeraldBright,
                            containerColor = StudioSurfaceHigh,
                            labelColor = StudioTextSecondary
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Fade Duration",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextSecondary
                )
                Text(
                    text = "${prefs.transitionDurationMs} ms",
                    style = MonoMetricStyle,
                    color = EmeraldBright
                )
            }
            Slider(
                value = prefs.transitionDurationMs.toFloat(),
                onValueChange = { onTransitionDurationChange(it.toInt()) },
                valueRange = 100f..1500f,
                colors = SliderDefaults.colors(
                    thumbColor = EmeraldBright,
                    activeTrackColor = EmeraldPrimary,
                    inactiveTrackColor = StudioSurfaceHigh
                )
            )
        }

        // Local Storage Summary
        SettingsSectionCard(
            icon = Icons.Default.FolderOpen,
            title = stringResource(R.string.settings_storage_section)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = MediaStoreHelper.RECORDINGS_RELATIVE_PATH,
                        style = MonoMetricStyle,
                        color = StudioTextPrimary
                    )
                    Text(
                        text = "${uiState.recordings.size} recorded clips • ${MediaStoreHelper.formatBytes(uiState.totalClipsSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary
                    )
                }
            }
            OutlinedButton(
                onClick = onOpenClipsGallery,
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_open_clips_button")
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = null,
                    tint = EmeraldBright,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open Recorded Clips", color = EmeraldBright)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun SettingsSectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = EmeraldBright,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    color = StudioTextPrimary
                )
            }
            content()
        }
    }
}
