package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "obs_studio_preferences"
)

class StudioPreferencesRepository(private val context: Context) {

    private object Keys {
        val PROGRAM_SCENE_ID = longPreferencesKey("program_scene_id")
        val PREVIEW_SCENE_ID = longPreferencesKey("preview_scene_id")
        val STUDIO_MODE_ENABLED = booleanPreferencesKey("studio_mode_enabled")
        val TRANSITION_TYPE = stringPreferencesKey("transition_type")
        val TRANSITION_DURATION_MS = intPreferencesKey("transition_duration_ms")
        val CAMERA_LENS = stringPreferencesKey("camera_lens")
        val TORCH_ENABLED = booleanPreferencesKey("torch_enabled")
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val TARGET_FPS = intPreferencesKey("target_fps")
        val RTMP_URL = stringPreferencesKey("rtmp_url")
        val STREAM_KEY = stringPreferencesKey("stream_key")
    }

    val preferencesFlow: Flow<StudioPreferences> = context.studioDataStore.data.map { prefs ->
        StudioPreferences(
            programSceneId = prefs[Keys.PROGRAM_SCENE_ID] ?: 1L,
            previewSceneId = prefs[Keys.PREVIEW_SCENE_ID] ?: 2L,
            studioModeEnabled = prefs[Keys.STUDIO_MODE_ENABLED] ?: false,
            transitionType = TransitionType.fromKey(prefs[Keys.TRANSITION_TYPE] ?: TransitionType.FADE.name),
            transitionDurationMs = prefs[Keys.TRANSITION_DURATION_MS] ?: 350,
            cameraLens = CameraLens.fromKey(prefs[Keys.CAMERA_LENS] ?: CameraLens.BACK.name),
            torchEnabled = prefs[Keys.TORCH_ENABLED] ?: false,
            videoQuality = VideoQualityPreset.fromKey(prefs[Keys.VIDEO_QUALITY] ?: VideoQualityPreset.HD.name),
            targetFps = prefs[Keys.TARGET_FPS] ?: 30,
            rtmpUrl = prefs[Keys.RTMP_URL] ?: "",
            streamKey = prefs[Keys.STREAM_KEY] ?: ""
        )
    }

    suspend fun setProgramSceneId(sceneId: Long) {
        context.studioDataStore.edit { it[Keys.PROGRAM_SCENE_ID] = sceneId }
    }

    suspend fun setPreviewSceneId(sceneId: Long) {
        context.studioDataStore.edit { it[Keys.PREVIEW_SCENE_ID] = sceneId }
    }

    suspend fun swapProgramAndPreview(newProgramId: Long, newPreviewId: Long) {
        context.studioDataStore.edit {
            it[Keys.PROGRAM_SCENE_ID] = newProgramId
            it[Keys.PREVIEW_SCENE_ID] = newPreviewId
        }
    }

    suspend fun setStudioModeEnabled(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.STUDIO_MODE_ENABLED] = enabled }
    }

    suspend fun setTransitionType(type: TransitionType) {
        context.studioDataStore.edit { it[Keys.TRANSITION_TYPE] = type.name }
    }

    suspend fun setTransitionDurationMs(durationMs: Int) {
        context.studioDataStore.edit { it[Keys.TRANSITION_DURATION_MS] = durationMs.coerceIn(100, 1500) }
    }

    suspend fun setCameraLens(lens: CameraLens) {
        context.studioDataStore.edit {
            it[Keys.CAMERA_LENS] = lens.name
            if (lens == CameraLens.FRONT) {
                it[Keys.TORCH_ENABLED] = false
            }
        }
    }

    suspend fun setTorchEnabled(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.TORCH_ENABLED] = enabled }
    }

    suspend fun setVideoQuality(quality: VideoQualityPreset) {
        context.studioDataStore.edit { it[Keys.VIDEO_QUALITY] = quality.name }
    }

    suspend fun setTargetFps(fps: Int) {
        context.studioDataStore.edit { it[Keys.TARGET_FPS] = if (fps >= 60) 60 else 30 }
    }

    suspend fun setRtmpUrl(url: String) {
        context.studioDataStore.edit { it[Keys.RTMP_URL] = url.trim() }
    }

    suspend fun setStreamKey(key: String) {
        context.studioDataStore.edit { it[Keys.STREAM_KEY] = key }
    }
}
