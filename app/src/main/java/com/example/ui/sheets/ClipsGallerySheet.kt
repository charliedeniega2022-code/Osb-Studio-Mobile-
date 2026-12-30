package com.example.ui.sheets

import android.graphics.Bitmap
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.RecordingEntity
import com.example.hardware.MediaStoreHelper
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.MonoTimecodeStyle
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioMonitorBlack
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.TallyCrimson
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClipsGallerySheet(
    recordings: List<RecordingEntity>,
    selectedClip: RecordingEntity?,
    onSelectClip: (RecordingEntity?) -> Unit,
    onDeleteClip: (RecordingEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pendingDelete by remember { mutableStateOf<RecordingEntity?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface,
        contentColor = StudioTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 320.dp, max = 640.dp)
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (selectedClip != null) {
                        IconButton(onClick = { onSelectClip(null) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to gallery"
                            )
                        }
                    }
                    Column {
                        Text(
                            text = selectedClip?.displayName ?: stringResource(R.string.clips_title),
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (selectedClip != null) {
                                "${selectedClip.sceneName} • ${selectedClip.resolutionLabel}"
                            } else {
                                "${recordings.size} clips • ${MediaStoreHelper.formatBytes(recordings.sumOf { it.sizeBytes })}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldBright
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_close)
                    )
                }
            }

            if (selectedClip != null) {
                ClipPlayerContent(
                    clip = selectedClip,
                    onShare = {
                        MediaStoreHelper.shareClip(
                            context = context,
                            uriString = selectedClip.contentUri,
                            displayName = selectedClip.displayName
                        )
                    },
                    onRequestDelete = { pendingDelete = selectedClip }
                )
            } else if (recordings.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideoLibrary,
                            contentDescription = null,
                            tint = StudioTextMuted,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = stringResource(R.string.clips_empty_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.clips_empty_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(recordings, key = { it.id }) { clip ->
                        ClipGalleryRow(
                            clip = clip,
                            onPlay = { onSelectClip(clip) },
                            onShare = {
                                MediaStoreHelper.shareClip(
                                    context = context,
                                    uriString = clip.contentUri,
                                    displayName = clip.displayName
                                )
                            },
                            onDelete = { pendingDelete = clip }
                        )
                    }
                }
            }
        }
    }

    pendingDelete?.let { clip ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = StudioSurfaceHigh,
            titleContentColor = StudioTextPrimary,
            textContentColor = StudioTextSecondary,
            title = { Text(stringResource(R.string.confirm_delete_clip_title)) },
            text = { Text(stringResource(R.string.confirm_delete_clip_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteClip(clip)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = TallyCrimson)
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel), color = StudioTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ClipGalleryRow(
    clip: RecordingEntity,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val thumbnail by produceState<Bitmap?>(initialValue = null, clip.contentUri) {
        value = MediaStoreHelper.loadVideoThumbnail(context, clip.contentUri)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .testTag("clip_item_${clip.id}"),
        shape = RoundedCornerShape(12.dp),
        color = StudioSurfaceHigh,
        border = BorderStroke(1.dp, StudioBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioMonitorBlack),
                contentAlignment = Alignment.Center
            ) {
                val bmp = thumbnail
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = clip.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = EmeraldBright,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = StudioObsidian.copy(alpha = 0.8f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                ) {
                    Text(
                        text = MediaStoreHelper.formatDuration(clip.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = clip.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${clip.sceneName} • ${clip.resolutionLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = MediaStoreHelper.formatBytes(clip.sizeBytes),
                    style = MonoMetricStyle,
                    color = StudioTextSecondary
                )
            }

            IconButton(onClick = onShare) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = stringResource(R.string.action_share),
                    tint = StudioTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = TallyCrimson,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ClipPlayerContent(
    clip: RecordingEntity,
    onShare: () -> Unit,
    onRequestDelete: () -> Unit
) {
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var isPlaying by remember { mutableStateOf(true) }
    var positionMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(clip.durationMs.toInt().coerceAtLeast(1000)) }
    var playbackError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isPlaying, videoViewRef) {
        while (true) {
            val view = videoViewRef
            if (view != null) {
                try {
                    if (view.duration > 0) durationMs = view.duration
                    positionMs = view.currentPosition.coerceAtLeast(0)
                    isPlaying = view.isPlaying
                } catch (_: Throwable) {
                }
            }
            delay(250L)
        }
    }

    DisposableEffect(clip.contentUri) {
        onDispose {
            try {
                videoViewRef?.stopPlayback()
            } catch (_: Throwable) {
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .background(StudioMonitorBlack),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setVideoURI(Uri.parse(clip.contentUri))
                        setOnPreparedListener { mp ->
                            durationMs = mp.duration.coerceAtLeast(1)
                            start()
                            isPlaying = true
                        }
                        setOnCompletionListener {
                            isPlaying = false
                            positionMs = durationMs
                        }
                        setOnErrorListener { _, _, _ ->
                            playbackError = "Unable to play this video file."
                            isPlaying = false
                            true
                        }
                        videoViewRef = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            playbackError?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = TallyCrimson,
                    modifier = Modifier
                        .background(StudioObsidian.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Slider(
                value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat().coerceAtLeast(1f)),
                onValueChange = { target ->
                    positionMs = target.toInt()
                    videoViewRef?.seekTo(positionMs)
                },
                valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                colors = SliderDefaults.colors(
                    thumbColor = EmeraldBright,
                    activeTrackColor = EmeraldPrimary,
                    inactiveTrackColor = StudioSurfaceHigh
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = MediaStoreHelper.formatDuration(positionMs.toLong()),
                    style = MonoTimecodeStyle,
                    color = StudioTextSecondary
                )
                Text(
                    text = MediaStoreHelper.formatDuration(durationMs.toLong()),
                    style = MonoTimecodeStyle,
                    color = StudioTextSecondary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = EmeraldContainer,
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clickable {
                        val view = videoViewRef ?: return@clickable
                        if (view.isPlaying) {
                            view.pause()
                            isPlaying = false
                        } else {
                            view.start()
                            isPlaying = true
                        }
                    }
                    .testTag("clip_play_pause_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = EmeraldBright
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPlaying) "Pause" else "Play",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldBright
                    )
                }
            }

            OutlinedButton(
                onClick = onShare,
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("clip_share_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_share))
            }

            OutlinedButton(
                onClick = onRequestDelete,
                border = BorderStroke(1.dp, TallyCrimson.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TallyCrimson),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("clip_delete_button")
            ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}
