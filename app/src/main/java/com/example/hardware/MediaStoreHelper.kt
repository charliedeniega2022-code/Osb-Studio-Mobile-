package com.example.hardware

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class ClipMetadata(
    val durationMs: Long,
    val sizeBytes: Long,
    val resolutionLabel: String
)

object MediaStoreHelper {

    const val RECORDINGS_RELATIVE_PATH = "Movies/OBSStudioMobile"

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            else -> String.format(Locale.US, "%.0f KB", kb)
        }
    }

    suspend fun inspectClipMetadata(context: Context, uri: Uri, fallbackQuality: String): ClipMetadata =
        withContext(Dispatchers.IO) {
            var durationMs = 0L
            var sizeBytes = 0L
            var resolution = fallbackQuality

            val resolver = context.contentResolver
            try {
                resolver.query(
                    uri,
                    arrayOf(MediaStore.Video.Media.SIZE, MediaStore.Video.Media.DURATION),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val sizeIdx = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                        val durIdx = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                        if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                        if (durIdx >= 0) durationMs = cursor.getLong(durIdx)
                    }
                }
            } catch (_: Throwable) {
            }

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                if (durationMs <= 0L) {
                    durationMs = retriever
                        .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull() ?: 0L
                }
                val width = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull() ?: 0
                val height = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull() ?: 0
                if (width > 0 && height > 0) {
                    val shortSide = minOf(width, height)
                    resolution = when {
                        shortSide >= 2000 -> "4K"
                        shortSide >= 1000 -> "1080p"
                        shortSide >= 700 -> "720p"
                        else -> "${width}×${height}"
                    }
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    retriever.release()
                } catch (_: Throwable) {
                }
            }

            ClipMetadata(durationMs = durationMs, sizeBytes = sizeBytes, resolutionLabel = resolution)
        }

    suspend fun loadVideoThumbnail(context: Context, uriString: String): Bitmap? =
        withContext(Dispatchers.IO) {
            val uri = Uri.parse(uriString)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.loadThumbnail(uri, Size(320, 180), null)
                } else {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, uri)
                        retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    } finally {
                        try {
                            retriever.release()
                        } catch (_: Throwable) {
                        }
                    }
                }
            } catch (_: Throwable) {
                null
            }
        }

    suspend fun deleteClipFromMediaStore(resolver: ContentResolver, uriString: String): Boolean =
        withContext(Dispatchers.IO) {
            try {
                resolver.delete(Uri.parse(uriString), null, null) > 0
            } catch (_: Throwable) {
                false
            }
        }

    fun shareClip(context: Context, uriString: String, displayName: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, Uri.parse(uriString))
            putExtra(Intent.EXTRA_SUBJECT, displayName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Recording")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
