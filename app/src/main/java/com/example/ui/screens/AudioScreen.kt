package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AudioChannelEntity
import com.example.data.AudioMeterReading
import com.example.ui.StudioUiState
import com.example.ui.components.SegmentedVuMeter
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
import kotlin.math.log10
import java.util.Locale

@Composable
fun AudioScreen(
    uiState: StudioUiState,
    onRequestMicPermission: () -> Unit,
    onGainChange: (Long, Int) -> Unit,
    onToggleMute: (AudioChannelEntity) -> Unit,
    onToggleNoiseGate: (AudioChannelEntity) -> Unit,
    onToggleMonitor: (AudioChannelEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.audio_title),
            style = MaterialTheme.typography.headlineSmall
        )

        if (!uiState.hasAudioPermission) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TallyAmberContainer,
                border = BorderStroke(1.dp, TallyAmber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = null,
                        tint = TallyAmber
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.audio_permission_needed),
                            style = MaterialTheme.typography.bodyMedium,
                            color = StudioTextPrimary
                        )
                    }
                    Button(
                        onClick = onRequestMicPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TallyAmber,
                            contentColor = StudioObsidian
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("grant_mic_button")
                    ) {
                        Text("Allow")
                    }
                }
            }
        }

        if (uiState.isRecording) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = TallyCrimsonContainer,
                border = BorderStroke(1.dp, TallyCrimson.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = TallyCrimson
                    )
                    Text(
                        text = stringResource(R.string.audio_recording_shared_mic),
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextPrimary
                    )
                }
            }
        }

        uiState.audioChannels.forEach { channel ->
            val isMic = channel.channelKey == "mic"
            AudioChannelMixerCard(
                channel = channel,
                isMic = isMic,
                meterReading = if (isMic && !uiState.isRecording) uiState.micMeter else AudioMeterReading(),
                subtitle = if (isMic) {
                    if (uiState.micMeter.isActive) "AudioRecord live RMS + peak hold" else "Primary voice input bus"
                } else {
                    "System audio requires MediaProjection capture"
                },
                onGainChange = { percent -> onGainChange(channel.id, percent) },
                onToggleMute = { onToggleMute(channel) },
                onToggleNoiseGate = { onToggleNoiseGate(channel) },
                onToggleMonitor = { onToggleMonitor(channel) }
            )
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "MIXING TIP",
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldBright
                )
                Text(
                    text = "Aim for voice peaks inside the bright emerald-to-amber zone (-18 dB to -6 dB). Enable Noise Gate to suppress quiet room hiss during pauses.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextSecondary
                )
            }
        }
    }
}

@Composable
private fun AudioChannelMixerCard(
    channel: AudioChannelEntity,
    isMic: Boolean,
    meterReading: AudioMeterReading,
    subtitle: String,
    onGainChange: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onToggleNoiseGate: () -> Unit,
    onToggleMonitor: () -> Unit
) {
    val gainDbText = when {
        channel.isMuted || channel.gainPercent <= 0 -> "-∞ dB"
        else -> String.format(Locale.US, "%+.1f dB", 20f * log10(channel.gainPercent / 100f))
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioSurface,
        border = BorderStroke(
            1.dp,
            if (channel.isMuted) StudioBorder else EmeraldPrimary.copy(alpha = 0.4f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (channel.isMuted) TallyCrimsonContainer else EmeraldContainer
                ) {
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier.testTag("mute_channel_${channel.channelKey}")
                    ) {
                        Icon(
                            imageVector = when {
                                isMic && channel.isMuted -> Icons.Default.MicOff
                                isMic -> Icons.Default.Mic
                                channel.isMuted -> Icons.Default.VolumeOff
                                else -> Icons.Default.VolumeUp
                            },
                            contentDescription = stringResource(R.string.cd_mute_channel),
                            tint = if (channel.isMuted) TallyCrimson else EmeraldBright
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${channel.gainPercent}%",
                        style = MonoMetricStyle,
                        color = if (channel.isMuted) StudioTextMuted else EmeraldBright
                    )
                    Text(
                        text = gainDbText,
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextMuted
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SegmentedVuMeter(
                    reading = meterReading,
                    isMuted = channel.isMuted || !isMic,
                    segmentCount = 32
                )
                VuScaleHeader(
                    rmsDb = if (isMic) meterReading.rmsDb else -60f,
                    isMuted = channel.isMuted,
                    isClipping = isMic && meterReading.isClipping
                )
            }

            Slider(
                value = channel.gainPercent.toFloat(),
                onValueChange = { onGainChange(it.toInt()) },
                valueRange = 0f..200f,
                colors = SliderDefaults.colors(
                    thumbColor = if (channel.isMuted) StudioTextMuted else EmeraldBright,
                    activeTrackColor = if (channel.isMuted) StudioTextMuted else EmeraldPrimary,
                    inactiveTrackColor = StudioSurfaceHigh
                ),
                modifier = Modifier.testTag("gain_slider_${channel.channelKey}")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.audio_noise_gate),
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary
                    )
                    Switch(
                        checked = channel.noiseGateEnabled,
                        onCheckedChange = { onToggleNoiseGate() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StudioObsidian,
                            checkedTrackColor = EmeraldPrimary
                        )
                    )
                }

                if (isMic) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.audio_mic_monitoring),
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextSecondary
                        )
                        Switch(
                            checked = channel.monitorEnabled,
                            onCheckedChange = { onToggleMonitor() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = StudioObsidian,
                                checkedTrackColor = EmeraldPrimary
                            )
                        )
                    }
                }
            }
        }
    }
}
