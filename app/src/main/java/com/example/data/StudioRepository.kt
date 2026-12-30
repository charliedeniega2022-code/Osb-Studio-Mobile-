package com.example.data

import kotlinx.coroutines.flow.Flow

class StudioRepository(private val database: ObsDatabase) {

    private val sceneDao = database.sceneDao()
    private val sourceDao = database.sourceDao()
    private val audioDao = database.audioChannelDao()
    private val recordingDao = database.recordingDao()

    val scenes: Flow<List<SceneEntity>> = sceneDao.observeAllScenes()
    val sources: Flow<List<SourceEntity>> = sourceDao.observeAllSources()
    val audioChannels: Flow<List<AudioChannelEntity>> = audioDao.observeAllChannels()
    val recordings: Flow<List<RecordingEntity>> = recordingDao.observeAllRecordings()

    suspend fun ensureSeeded() {
        ObsDatabase.seedDefaultsIfEmpty(database)
    }

    suspend fun createScene(name: String, backdrop: SceneBackdrop): Long {
        val existing = sceneDao.getAllScenesOnce()
        val sortOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val newId = sceneDao.insertScene(
            SceneEntity(
                name = name.trim().ifBlank { "Scene ${existing.size + 1}" },
                sortOrder = sortOrder,
                backdropType = backdrop.name,
                overlayText = name.trim().uppercase().ifBlank { "LIVE SCENE" },
                overlayVisible = true,
                overlayPosition = if (backdrop.usesCamera) {
                    OverlayPosition.BOTTOM_LEFT.name
                } else {
                    OverlayPosition.CENTER.name
                },
                overlayStyle = if (backdrop.usesCamera) {
                    OverlayStyle.SOLID.name
                } else {
                    OverlayStyle.EMERALD.name
                },
                overlayFontScale = if (backdrop.usesCamera) 1.0f else 1.25f
            )
        )

        val defaultSources = if (backdrop.usesCamera) {
            listOf(
                SourceEntity(
                    sceneId = newId,
                    name = "Camera Feed",
                    type = SourceType.CAMERA.name,
                    isVisible = true,
                    sortOrder = 0,
                    subtitle = "CameraX live feed"
                ),
                SourceEntity(
                    sceneId = newId,
                    name = "Microphone",
                    type = SourceType.MICROPHONE.name,
                    isVisible = true,
                    sortOrder = 1,
                    subtitle = "Primary audio input"
                ),
                SourceEntity(
                    sceneId = newId,
                    name = "Text Overlay",
                    type = SourceType.TEXT_OVERLAY.name,
                    isVisible = true,
                    sortOrder = 2,
                    subtitle = "Editable live badge"
                )
            )
        } else {
            listOf(
                SourceEntity(
                    sceneId = newId,
                    name = "${backdrop.displayName} Plate",
                    type = SourceType.BACKDROP_IMAGE.name,
                    isVisible = true,
                    sortOrder = 0,
                    subtitle = "16:9 studio background"
                ),
                SourceEntity(
                    sceneId = newId,
                    name = "Text Overlay",
                    type = SourceType.TEXT_OVERLAY.name,
                    isVisible = true,
                    sortOrder = 1,
                    subtitle = "Editable title layer"
                )
            )
        }
        sourceDao.insertSources(defaultSources)
        return newId
    }

    suspend fun duplicateScene(scene: SceneEntity): Long {
        val existing = sceneDao.getAllScenesOnce()
        val sortOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val copyId = sceneDao.insertScene(
            scene.copy(
                id = 0L,
                name = "${scene.name} Copy",
                sortOrder = sortOrder
            )
        )
        val originalSources = sourceDao.getSourcesForScene(scene.id)
        if (originalSources.isNotEmpty()) {
            sourceDao.insertSources(
                originalSources.map { it.copy(id = 0L, sceneId = copyId) }
            )
        }
        return copyId
    }

    suspend fun renameScene(scene: SceneEntity, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            sceneDao.updateScene(scene.copy(name = trimmed))
        }
    }

    suspend fun updateSceneBackdrop(scene: SceneEntity, backdrop: SceneBackdrop) {
        sceneDao.updateScene(scene.copy(backdropType = backdrop.name))
    }

    suspend fun deleteScene(sceneId: Long): Boolean {
        val all = sceneDao.getAllScenesOnce()
        if (all.size <= 1) return false
        sceneDao.deleteSceneById(sceneId)
        return true
    }

    suspend fun updateOverlay(draft: OverlayDraft) {
        sceneDao.updateOverlay(
            sceneId = draft.sceneId,
            text = draft.text,
            visible = draft.visible,
            position = draft.position.name,
            style = draft.style.name,
            fontScale = draft.fontScale.coerceIn(0.75f, 1.8f)
        )
    }

    suspend fun addSource(sceneId: Long, name: String, type: SourceType) {
        val existing = sourceDao.getSourcesForScene(sceneId)
        val sortOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        sourceDao.insertSource(
            SourceEntity(
                sceneId = sceneId,
                name = name.trim().ifBlank { type.displayName },
                type = type.name,
                isVisible = true,
                sortOrder = sortOrder,
                subtitle = type.defaultSubtitle
            )
        )
    }

    suspend fun toggleSourceVisibility(source: SourceEntity) {
        sourceDao.updateVisibility(source.id, !source.isVisible)
    }

    suspend fun deleteSource(sourceId: Long) {
        sourceDao.deleteSourceById(sourceId)
    }

    suspend fun updateAudioGain(channelId: Long, gainPercent: Int) {
        audioDao.updateGain(channelId, gainPercent.coerceIn(0, 200))
    }

    suspend fun updateAudioMuted(channelId: Long, isMuted: Boolean) {
        audioDao.updateMuted(channelId, isMuted)
    }

    suspend fun updateAudioNoiseGate(channelId: Long, enabled: Boolean) {
        audioDao.updateNoiseGate(channelId, enabled)
    }

    suspend fun updateAudioMonitor(channelId: Long, enabled: Boolean) {
        audioDao.updateMonitorEnabled(channelId, enabled)
    }

    suspend fun addRecording(recording: RecordingEntity): Long =
        recordingDao.insertRecording(recording)

    suspend fun deleteRecording(recording: RecordingEntity) {
        recordingDao.deleteRecording(recording)
    }

    suspend fun deleteRecordingById(id: Long) {
        recordingDao.deleteRecordingById(id)
    }
}
