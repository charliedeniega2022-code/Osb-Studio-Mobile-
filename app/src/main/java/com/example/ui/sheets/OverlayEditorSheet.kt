package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OverlayDraft
import com.example.data.OverlayPosition
import com.example.data.OverlayStyle
import com.example.data.SceneBackdrop
import com.example.ui.components.OverlayBadge
import com.example.ui.components.SceneBackdropImage
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioMonitorBlack
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OverlayEditorSheet(
    draft: OverlayDraft,
    sceneName: String,
    sceneBackdrop: SceneBackdrop,
    onUpdateDraft: ((OverlayDraft) -> OverlayDraft) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface,
        contentColor = StudioTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.overlay_editor_title),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = sceneName,
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldBright
                )
            }

            // Live miniature 16:9 preview
            Surface(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StudioBorder),
                color = StudioMonitorBlack
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    SceneBackdropImage(
                        backdrop = sceneBackdrop,
                        contentDescription = "Overlay preview backdrop",
                        modifier = Modifier.matchParentSize()
                    )
                    if (draft.visible && draft.text.isNotBlank()) {
                        OverlayBadge(
                            text = draft.text,
                            position = draft.position,
                            style = draft.style,
                            fontScale = draft.fontScale
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(StudioMonitorBlack.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Overlay hidden",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTextSecondary
                            )
                        }
                    }
                }
            }

            // Visibility switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.overlay_visible_label),
                    style = MaterialTheme.typography.bodyLarge
                )
                Switch(
                    checked = draft.visible,
                    onCheckedChange = { checked -> onUpdateDraft { it.copy(visible = checked) } },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = StudioObsidian,
                        checkedTrackColor = EmeraldPrimary
                    ),
                    modifier = Modifier.testTag("overlay_visible_switch")
                )
            }

            OutlinedTextField(
                value = draft.text,
                onValueChange = { value -> onUpdateDraft { it.copy(text = value.take(64)) } },
                label = { Text(stringResource(R.string.overlay_text_label)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = StudioBorder,
                    focusedLabelColor = EmeraldBright,
                    cursorColor = EmeraldBright
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("overlay_text_input")
            )

            // Position anchors
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.overlay_position_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = StudioTextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OverlayPosition.entries.forEach { pos ->
                        FilterChip(
                            selected = draft.position == pos,
                            onClick = { onUpdateDraft { it.copy(position = pos) } },
                            label = { Text(pos.label, style = MaterialTheme.typography.labelMedium) },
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

            // Style selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.overlay_style_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = StudioTextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OverlayStyle.entries.forEach { style ->
                        FilterChip(
                            selected = draft.style == style,
                            onClick = { onUpdateDraft { it.copy(style = style) } },
                            label = { Text(style.label, style = MaterialTheme.typography.labelMedium) },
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

            // Text scale slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.overlay_scale_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = StudioTextSecondary
                    )
                    Text(
                        text = "${(draft.fontScale * 100).toInt()}%",
                        style = MonoMetricStyle,
                        color = EmeraldBright
                    )
                }
                Slider(
                    value = draft.fontScale,
                    onValueChange = { scale -> onUpdateDraft { it.copy(fontScale = scale) } },
                    valueRange = 0.75f..1.8f,
                    colors = SliderDefaults.colors(
                        thumbColor = EmeraldBright,
                        activeTrackColor = EmeraldPrimary,
                        inactiveTrackColor = StudioSurfaceHigh
                    ),
                    modifier = Modifier.testTag("overlay_scale_slider")
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onUpdateDraft {
                            it.copy(
                                text = "LIVE • Studio Session",
                                visible = true,
                                position = OverlayPosition.BOTTOM_LEFT,
                                style = OverlayStyle.SOLID,
                                fontScale = 1.0f
                            )
                        }
                    },
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("overlay_reset_button")
                ) {
                    Text(stringResource(R.string.action_reset), color = StudioTextSecondary)
                }
                Button(
                    onClick = onSave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = StudioObsidian
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("overlay_apply_button")
                ) {
                    Text(stringResource(R.string.action_apply))
                }
            }
        }
    }
}
