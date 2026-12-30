package com.example.data

import androidx.annotation.DrawableRes
import com.example.R

enum class StudioTab(val label: String) {
    STUDIO("Studio"),
    SCENES("Scenes"),
    AUDIO("Audio"),
    SETTINGS("Settings")
}

enum class SceneBackdrop(
    val displayName: String,
    val usesCamera: Boolean,
    @param:DrawableRes val drawableRes: Int?
) {
    CAMERA("Live Camera", true, null),
    STARTING_SOON("Starting Soon", false, R.drawable.img_scene_starting_soon_1798611495121),
    BRB("Be Right Back", false, R.drawable.img_scene_brb_1798611494735),
    ENDING("Stream Ending", false, R.drawable.img_scene_ending_1798611495362);

    companion object {
        fun fromKey(key: String): SceneBackdrop =
            entries.firstOrNull { it.name == key } ?: CAMERA
    }
}

enum class SourceType(val displayName: String, val defaultSubtitle: String) {
    CAMERA("Camera Feed", "CameraX VideoCapture"),
    MICROPHONE("Microphone", "Primary voice input"),
    TEXT_OVERLAY("Text Overlay", "Editable live lower third"),
    BACKDROP_IMAGE("Backdrop Art", "16:9 studio scene plate"),
    DEVICE_AUDIO("Device Audio", "System mix bus");

    companion object {
        fun fromKey(key: String): SourceType =
            entries.firstOrNull { it.name == key } ?: TEXT_OVERLAY
    }
}

enum class OverlayPosition(val label: String) {
    TOP_LEFT("Top Left"),
    TOP_RIGHT("Top Right"),
    CENTER("Center"),
    BOTTOM_LEFT("Bottom Left"),
    BOTTOM_RIGHT("Bottom Right");

    companion object {
        fun fromKey(key: String): OverlayPosition =
            entries.firstOrNull { it.name == key } ?: BOTTOM_LEFT
    }
}

enum class OverlayStyle(val label: String) {
    SOLID("Solid"),
    EMERALD("Emerald"),
    OUTLINE("Outline");

    companion object {
        fun fromKey(key: String): OverlayStyle =
            entries.firstOrNull { it.name == key } ?: SOLID
    }
}

enum class TransitionType(val label: String) {
    CUT("CUT"),
    FADE("FADE");

    companion object {
        fun fromKey(key: String): TransitionType =
            entries.firstOrNull { it.name == key } ?: FADE
    }
}

enum class CameraLens(val label: String) {
    BACK("Back"),
    FRONT("Front");

    fun toggled(): CameraLens = if (this == BACK) FRONT else BACK

    companion object {
        fun fromKey(key: String): CameraLens =
            entries.firstOrNull { it.name == key } ?: BACK
    }
}

enum class VideoQualityPreset(val label: String, val shortLabel: String) {
    HD("720p HD", "720p"),
    FHD("1080p FHD", "1080p"),
    UHD("4K UHD", "4K");

    companion object {
        fun fromKey(key: String): VideoQualityPreset =
            entries.firstOrNull { it.name == key } ?: HD
    }
}

data class StudioPreferences(
    val programSceneId: Long = 1L,
    val previewSceneId: Long = 2L,
    val studioModeEnabled: Boolean = false,
    val transitionType: TransitionType = TransitionType.FADE,
    val transitionDurationMs: Int = 350,
    val cameraLens: CameraLens = CameraLens.BACK,
    val torchEnabled: Boolean = false,
    val videoQuality: VideoQualityPreset = VideoQualityPreset.HD,
    val targetFps: Int = 30,
    val rtmpUrl: String = "",
    val streamKey: String = ""
) {
    val isRtmpUrlValid: Boolean
        get() = rtmpUrl.isBlank() ||
            rtmpUrl.startsWith("rtmp://", ignoreCase = true) ||
            rtmpUrl.startsWith("rtmps://", ignoreCase = true)

    val isRtmpConfigured: Boolean
        get() = rtmpUrl.isNotBlank() && isRtmpUrlValid && streamKey.isNotBlank()
}

data class AudioMeterReading(
    val rmsNormalized: Float = 0f,
    val peakNormalized: Float = 0f,
    val rmsDb: Float = -60f,
    val peakDb: Float = -60f,
    val isClipping: Boolean = false,
    val isActive: Boolean = false
)

sealed interface RecordingStatus {
    data object Idle : RecordingStatus
    data class Recording(
        val elapsedMs: Long = 0L,
        val bytesWritten: Long = 0L,
        val sceneName: String = ""
    ) : RecordingStatus
    data object Finalizing : RecordingStatus
}

data class OverlayDraft(
    val sceneId: Long,
    val text: String,
    val visible: Boolean,
    val position: OverlayPosition,
    val style: OverlayStyle,
    val fontScale: Float
)
