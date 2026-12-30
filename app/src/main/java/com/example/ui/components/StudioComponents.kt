package com.example.ui.components

import androidx.camera.view.PreviewView
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AudioMeterReading
import com.example.data.CameraLens
import com.example.data.OverlayPosition
import com.example.data.OverlayStyle
import com.example.data.SceneBackdrop
import com.example.data.SceneEntity
import com.example.data.VideoQualityPreset
import com.example.hardware.CameraCaptureManager
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.MonoTimecodeStyle
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioMonitorBlack
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.TallyAmber
import com.example.ui.theme.TallyCrimson
import com.example.ui.theme.TallyCrimsonContainer
import java.util.Locale

@Composable
fun TallyPill(
    label: String,
    isLive: Boolean,
    color: Color = if (isLive) TallyCrimson else EmeraldBright,
    containerColor: Color = if (isLive) TallyCrimsonContainer else EmeraldContainer,
    timecode: String? = null,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "tally_pulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = if (isLive) 1f else 0.9f,
        targetValue = if (isLive) 0.25f else 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tally_dot_alpha"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(if (isLive) dotAlpha else 1f)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1
            )
            if (!timecode.isNullOrBlank()) {
                Text(
                    text = timecode,
                    style = MonoTimecodeStyle,
                    color = StudioTextPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun SceneBackdropImage(
    backdrop: SceneBackdrop,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val resId = backdrop.drawableRes
    if (resId != null) {
        val previewPainter = if (LocalInspectionMode.current) {
            painterResource(resId)
        } else {
            null
        }
        AsyncImage(
            model = resId,
            contentDescription = contentDescription,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0B1312), StudioMonitorBlack, Color(0xFF0D1916))
                )
            )
        )
    }
}

@Composable
fun OverlayBadge(
    text: String,
    position: OverlayPosition,
    style: OverlayStyle,
    fontScale: Float,
    modifier: Modifier = Modifier
) {
    if (text.isBlank()) return

    val alignment = when (position) {
        OverlayPosition.TOP_LEFT -> Alignment.TopStart
        OverlayPosition.TOP_RIGHT -> Alignment.TopEnd
        OverlayPosition.CENTER -> Alignment.Center
        OverlayPosition.BOTTOM_LEFT -> Alignment.BottomStart
        OverlayPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
    }

    val bgColor = when (style) {
        OverlayStyle.SOLID -> StudioObsidian.copy(alpha = 0.84f)
        OverlayStyle.EMERALD -> EmeraldPrimary.copy(alpha = 0.9f)
        OverlayStyle.OUTLINE -> StudioMonitorBlack.copy(alpha = 0.45f)
    }
    val borderColor = when (style) {
        OverlayStyle.SOLID -> StudioBorder.copy(alpha = 0.9f)
        OverlayStyle.EMERALD -> EmeraldBright.copy(alpha = 0.65f)
        OverlayStyle.OUTLINE -> EmeraldBright
    }
    val textColor = when (style) {
        OverlayStyle.SOLID -> StudioTextPrimary
        OverlayStyle.EMERALD -> StudioObsidian
        OverlayStyle.OUTLINE -> StudioTextPrimary
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp),
        contentAlignment = alignment
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = bgColor,
            border = BorderStroke(if (style == OverlayStyle.OUTLINE) 1.5.dp else 1.dp, borderColor)
        ) {
            Text(
                text = text,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (13f * fontScale.coerceIn(0.75f, 1.8f)).sp,
                letterSpacing = 0.6.sp,
                color = textColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun BroadcastMonitorCard(
    monitorLabel: String,
    tallyColor: Color,
    scene: SceneEntity?,
    showLiveCamera: Boolean,
    hasCameraPermission: Boolean,
    cameraEnabled: Boolean,
    cameraError: String?,
    overlayVisible: Boolean,
    cameraLens: CameraLens,
    videoQuality: VideoQualityPreset,
    torchEnabled: Boolean,
    cameraManager: CameraCaptureManager?,
    onRequestCameraPermission: () -> Unit,
    onEnableCamera: () -> Unit,
    onCameraBound: (Boolean, String?) -> Unit,
    isProgram: Boolean,
    compactMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val backdrop = scene?.let { SceneBackdrop.fromKey(it.backdropType) } ?: SceneBackdrop.CAMERA

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, tallyColor.copy(alpha = 0.65f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(tallyColor)
                    )
                    Text(
                        text = monitorLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = tallyColor
                    )
                    if (scene != null) {
                        Text(
                            text = scene.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (backdrop.usesCamera) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = StudioSurfaceHigh
                        ) {
                            Text(
                                text = "${cameraLens.label.uppercase()} • ${videoQuality.shortLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldBright,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = StudioSurfaceHigh
                        ) {
                            Text(
                                text = "PLATE",
                                style = MaterialTheme.typography.labelSmall,
                                color = TallyAmber,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioMonitorBlack)
            ) {
                when {
                    backdrop.usesCamera && showLiveCamera && hasCameraPermission && cameraEnabled && cameraManager != null -> {
                        CameraPreviewSurface(
                            cameraManager = cameraManager,
                            cameraLens = cameraLens,
                            videoQuality = videoQuality,
                            torchEnabled = torchEnabled,
                            onCameraBound = onCameraBound,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    backdrop.usesCamera -> {
                        SceneBackdropImage(
                            backdrop = SceneBackdrop.CAMERA,
                            contentDescription = "Camera standby backdrop",
                            modifier = Modifier.fillMaxSize()
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = if (cameraError != null) Icons.Default.VideocamOff else Icons.Default.Videocam,
                                contentDescription = null,
                                tint = if (cameraError != null) TallyCrimson else StudioTextMuted,
                                modifier = Modifier.size(if (compactMode) 28.dp else 36.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when {
                                    !isProgram -> "Live camera routed to Program"
                                    cameraError != null -> cameraError
                                    !hasCameraPermission -> stringResource(R.string.camera_permission_rationale)
                                    else -> stringResource(R.string.camera_preview_off)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isProgram && !compactMode) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        if (!hasCameraPermission) onRequestCameraPermission()
                                        else onEnableCamera()
                                    },
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldPrimary,
                                        contentColor = StudioObsidian
                                    ),
                                    modifier = Modifier.testTag("enable_camera_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Videocam,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (!hasCameraPermission) {
                                            "Allow & Start Camera"
                                        } else {
                                            stringResource(R.string.action_enable_camera)
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        SceneBackdropImage(
                            backdrop = backdrop,
                            contentDescription = "${backdrop.displayName} scene backdrop",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Subtle broadcast viewfinder corner reticles
                BroadcastCornerGuides(
                    color = tallyColor.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxSize()
                )

                // Render live editable text overlay
                if (scene != null && overlayVisible) {
                    OverlayBadge(
                        text = scene.overlayText,
                        position = OverlayPosition.fromKey(scene.overlayPosition),
                        style = OverlayStyle.fromKey(scene.overlayStyle),
                        fontScale = if (compactMode) scene.overlayFontScale * 0.78f else scene.overlayFontScale
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraPreviewSurface(
    cameraManager: CameraCaptureManager,
    cameraLens: CameraLens,
    videoQuality: VideoQualityPreset,
    torchEnabled: Boolean,
    onCameraBound: (Boolean, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(lifecycleOwner, cameraLens, videoQuality) {
        cameraManager.bind(
            context = context,
            lifecycleOwner = lifecycleOwner,
            previewView = previewView,
            lens = cameraLens,
            qualityPreset = videoQuality,
            torchEnabled = torchEnabled,
            onResult = { result ->
                onCameraBound(result.hasFlashUnit, result.errorMessage)
            }
        )
        onDispose { }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

@Composable
private fun BroadcastCornerGuides(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.padding(8.dp)) {
        val len = 14.dp.toPx()
        val stroke = 1.5.dp.toPx()
        val w = size.width
        val h = size.height

        // Top-left
        drawLine(color, Offset(0f, 0f), Offset(len, 0f), stroke)
        drawLine(color, Offset(0f, 0f), Offset(0f, len), stroke)
        // Top-right
        drawLine(color, Offset(w, 0f), Offset(w - len, 0f), stroke)
        drawLine(color, Offset(w, 0f), Offset(w, len), stroke)
        // Bottom-left
        drawLine(color, Offset(0f, h), Offset(len, h), stroke)
        drawLine(color, Offset(0f, h), Offset(0f, h - len), stroke)
        // Bottom-right
        drawLine(color, Offset(w, h), Offset(w - len, h), stroke)
        drawLine(color, Offset(w, h), Offset(w, h - len), stroke)
    }
}

@Composable
fun SegmentedVuMeter(
    reading: AudioMeterReading,
    isMuted: Boolean,
    segmentCount: Int = 32,
    modifier: Modifier = Modifier
) {
    val activeRms = if (isMuted) 0f else reading.rmsNormalized.coerceIn(0f, 1f)
    val activePeak = if (isMuted) 0f else reading.peakNormalized.coerceIn(0f, 1f)
    val offColor = StudioSurfaceHigh
    val green = EmeraldPrimary
    val brightGreen = EmeraldBright
    val amber = TallyAmber
    val red = TallyCrimson

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(RoundedCornerShape(4.dp))
    ) {
        val gap = 2.5.dp.toPx()
        val totalGap = gap * (segmentCount - 1)
        val segWidth = ((size.width - totalGap) / segmentCount).coerceAtLeast(2f)
        val activeSegments = (activeRms * segmentCount).toInt()
        val peakIndex = ((activePeak * (segmentCount - 1)).toInt()).coerceIn(0, segmentCount - 1)

        for (i in 0 until segmentCount) {
            val fraction = i.toFloat() / (segmentCount - 1).coerceAtLeast(1)
            val zoneColor = when {
                fraction >= 0.86f -> red
                fraction >= 0.66f -> amber
                fraction >= 0.45f -> brightGreen
                else -> green
            }
            val isLit = i < activeSegments
            val isPeakTick = activePeak > 0.04f && i == peakIndex
            val drawColor = when {
                isPeakTick -> zoneColor
                isLit -> zoneColor
                else -> offColor
            }

            drawRoundRect(
                color = drawColor,
                topLeft = Offset(x = i * (segWidth + gap), y = 0f),
                size = Size(width = segWidth, height = size.height),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
    }
}

@Composable
fun VuScaleHeader(
    rmsDb: Float,
    isMuted: Boolean,
    isClipping: Boolean,
    modifier: Modifier = Modifier
) {
    val dbLabel = when {
        isMuted -> "MUTED"
        rmsDb <= -59.5f -> "-∞ dB"
        else -> String.format(Locale.US, "%+.1f dB", rmsDb)
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("-60", "-36", "-18", "-6", "0").forEach { tick ->
                Text(
                    text = tick,
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioTextMuted
                )
            }
        }
        Text(
            text = if (isClipping && !isMuted) "CLIP $dbLabel" else dbLabel,
            style = MonoMetricStyle,
            color = when {
                isMuted -> StudioTextMuted
                isClipping -> TallyCrimson
                rmsDb >= -12f -> TallyAmber
                else -> EmeraldBright
            }
        )
    }
}
