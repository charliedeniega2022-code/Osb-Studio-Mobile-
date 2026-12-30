package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AudioChannelEntity
import com.example.data.AudioMeterReading
import com.example.data.CameraLens
import com.example.data.ObsDatabase
import com.example.data.OverlayDraft
import com.example.data.OverlayPosition
import com.example.data.OverlayStyle
import com.example.data.RecordingEntity
import com.example.data.RecordingStatus
import com.example.data.SceneBackdrop
import com.example.data.SceneEntity
import com.example.data.SourceEntity
import com.example.data.SourceType
import com.example.data.StudioPreferences
import com.example.data.StudioPreferencesRepository
import com.example.data.StudioRepository
import com.example.data.StudioTab
import com.example.data.TransitionType
import com.example.data.VideoQualityPreset
import com.example.hardware.AudioMeterEngine
import com.example.hardware.CameraCaptureManager
import com.example.hardware.MediaStoreHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StudioUiState(
    val currentTab: StudioTab = StudioTab.STUDIO,
    val scenes: List<SceneEntity> = emptyList(),
    val allSources: List<SourceEntity> = emptyList(),
    val audioChannels: List<AudioChannelEntity> = emptyList(),
    val recordings: List<RecordingEntity> = emptyList(),
    val preferences: StudioPreferences = StudioPreferences(),
    val recordingStatus: RecordingStatus = RecordingStatus.Idle,
    val hasCameraPermission: Boolean = false,
    val hasAudioPermission: Boolean = false,
    val cameraEnabled: Boolean = false,
    val hasFlashUnit: Boolean = false,
    val cameraError: String? = null,
    val micMeter: AudioMeterReading = AudioMeterReading(),
    val transitionCounter: Int = 0,
    val lastTransitionType: TransitionType = TransitionType.FADE,
    val activeOverlayDraft: OverlayDraft? = null,
    val showClipsSheet: Boolean = false,
    val selectedClipForPlayback: RecordingEntity? = null
) {
    val programScene: SceneEntity?
        get() = scenes.firstOrNull { it.id == preferences.programSceneId } ?: scenes.firstOrNull()

    val previewScene: SceneEntity?
        get() = scenes.firstOrNull { it.id == preferences.previewSceneId }
            ?: scenes.firstOrNull { it.id != programScene?.id }
            ?: programScene

    val programSources: List<SourceEntity>
        get() = programScene?.let { scene -> allSources.filter { it.sceneId == scene.id } } ?: emptyList()

    val isRecording: Boolean
        get() = recordingStatus is RecordingStatus.Recording

    val isProgramCameraSourceVisible: Boolean
        get() {
            val scene = programScene ?: return false
            val backdrop = SceneBackdrop.fromKey(scene.backdropType)
            if (!backdrop.usesCamera) return false
            val cameraSources = programSources.filter { it.type == SourceType.CAMERA.name }
            return cameraSources.isEmpty() || cameraSources.any { it.isVisible }
        }

    val isProgramOverlayVisible: Boolean
        get() {
            val scene = programScene ?: return false
            if (!scene.overlayVisible || scene.overlayText.isBlank()) return false
            val textSources = programSources.filter { it.type == SourceType.TEXT_OVERLAY.name }
            return textSources.isEmpty() || textSources.any { it.isVisible }
        }

    val totalClipsSizeBytes: Long
        get() = recordings.sumOf { it.sizeBytes }
}

private data class TransientControls(
    val currentTab: StudioTab = StudioTab.STUDIO,
    val recordingStatus: RecordingStatus = RecordingStatus.Idle,
    val hasCameraPermission: Boolean = false,
    val hasAudioPermission: Boolean = false,
    val cameraEnabled: Boolean = false,
    val hasFlashUnit: Boolean = false,
    val cameraError: String? = null,
    val transitionCounter: Int = 0,
    val lastTransitionType: TransitionType = TransitionType.FADE,
    val activeOverlayDraft: OverlayDraft? = null,
    val showClipsSheet: Boolean = false,
    val selectedClipForPlayback: RecordingEntity? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val database = ObsDatabase.getInstance(application)
    private val repository = StudioRepository(database)
    private val prefsRepo = StudioPreferencesRepository(application)
    val cameraManager = CameraCaptureManager()

    private val _transient = MutableStateFlow(TransientControls())
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _isAppInForeground = MutableStateFlow(true)

    private val micMeterFlow: StateFlow<AudioMeterReading> = combine(
        repository.audioChannels,
        _transient,
        _isAppInForeground
    ) { channels, transient, inForeground ->
        val mic = channels.firstOrNull { it.channelKey == "mic" }
        val shouldSample = inForeground &&
            transient.hasAudioPermission &&
            transient.recordingStatus !is RecordingStatus.Recording &&
            mic != null &&
            mic.monitorEnabled &&
            !mic.isMuted &&
            (transient.currentTab == StudioTab.AUDIO || transient.currentTab == StudioTab.STUDIO)
        Triple(shouldSample, mic?.gainPercent ?: 100, mic?.noiseGateEnabled ?: false)
    }.flatMapLatest { (shouldSample, gain, noiseGate) ->
        if (!shouldSample) {
            flowOf(AudioMeterReading(isActive = false))
        } else {
            AudioMeterEngine.observeMicLevels(
                hasPermission = true,
                isEnabled = true,
                isMuted = false,
                gainPercent = gain,
                noiseGateEnabled = noiseGate
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AudioMeterReading()
    )

    private val dbSnapshot = combine(
        repository.scenes,
        repository.sources,
        repository.audioChannels,
        repository.recordings
    ) { scenes, sources, audio, recordings ->
        DbSnapshot(scenes, sources, audio, recordings)
    }

    val uiState: StateFlow<StudioUiState> = combine(
        dbSnapshot,
        prefsRepo.preferencesFlow,
        _transient,
        micMeterFlow
    ) { db, prefs, transient, meter ->
        StudioUiState(
            currentTab = transient.currentTab,
            scenes = db.scenes,
            allSources = db.sources,
            audioChannels = db.audioChannels,
            recordings = db.recordings,
            preferences = prefs,
            recordingStatus = transient.recordingStatus,
            hasCameraPermission = transient.hasCameraPermission,
            hasAudioPermission = transient.hasAudioPermission,
            cameraEnabled = transient.cameraEnabled,
            hasFlashUnit = transient.hasFlashUnit,
            cameraError = transient.cameraError,
            micMeter = meter,
            transitionCounter = transient.transitionCounter,
            lastTransitionType = transient.lastTransitionType,
            activeOverlayDraft = transient.activeOverlayDraft,
            showClipsSheet = transient.showClipsSheet,
            selectedClipForPlayback = transient.selectedClipForPlayback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudioUiState()
    )

    private data class DbSnapshot(
        val scenes: List<SceneEntity>,
        val sources: List<SourceEntity>,
        val audioChannels: List<AudioChannelEntity>,
        val recordings: List<RecordingEntity>
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun onAppForegroundChanged(inForeground: Boolean) {
        _isAppInForeground.value = inForeground
    }

    fun selectTab(tab: StudioTab) {
        _transient.value = _transient.value.copy(currentTab = tab)
    }

    fun updatePermissions(cameraGranted: Boolean, audioGranted: Boolean) {
        val current = _transient.value
        val autoEnable = cameraGranted && !current.hasCameraPermission
        _transient.value = current.copy(
            hasCameraPermission = cameraGranted,
            hasAudioPermission = audioGranted,
            cameraEnabled = if (autoEnable) true else current.cameraEnabled,
            cameraError = if (cameraGranted) null else current.cameraError
        )
    }

    fun setCameraEnabled(enabled: Boolean) {
        if (enabled && !_transient.value.hasCameraPermission) {
            _events.tryEmit("Camera permission is required to start the preview.")
            return
        }
        _transient.value = _transient.value.copy(
            cameraEnabled = enabled,
            cameraError = if (!enabled) null else _transient.value.cameraError
        )
    }

    fun onCameraBound(hasFlashUnit: Boolean, errorMessage: String?) {
        _transient.value = _transient.value.copy(
            hasFlashUnit = hasFlashUnit,
            cameraError = errorMessage
        )
    }

    fun toggleCameraLens() {
        viewModelScope.launch {
            val next = uiState.value.preferences.cameraLens.toggled()
            prefsRepo.setCameraLens(next)
            _transient.value = _transient.value.copy(hasFlashUnit = false)
        }
    }

    fun toggleTorch() {
        val state = uiState.value
        if (!state.hasFlashUnit || state.preferences.cameraLens == CameraLens.FRONT) {
            _events.tryEmit("Flash torch is only available on rear cameras with flash.")
            return
        }
        val next = !state.preferences.torchEnabled
        cameraManager.setTorchEnabled(next)
        viewModelScope.launch {
            prefsRepo.setTorchEnabled(next)
        }
    }

    fun toggleStudioMode() {
        viewModelScope.launch {
            val current = uiState.value.preferences
            val nextEnabled = !current.studioModeEnabled
            prefsRepo.setStudioModeEnabled(nextEnabled)
            if (nextEnabled) {
                val alternate = uiState.value.scenes.firstOrNull { it.id != current.programSceneId }
                if (alternate != null && current.previewSceneId == current.programSceneId) {
                    prefsRepo.setPreviewSceneId(alternate.id)
                }
            }
        }
    }

    fun selectSceneFromList(sceneId: Long) {
        viewModelScope.launch {
            val prefs = uiState.value.preferences
            if (prefs.studioModeEnabled) {
                prefsRepo.setPreviewSceneId(sceneId)
            } else {
                prefsRepo.setProgramSceneId(sceneId)
            }
        }
    }

    fun sendSceneToProgram(sceneId: Long) {
        viewModelScope.launch {
            prefsRepo.setProgramSceneId(sceneId)
            _transient.value = _transient.value.copy(
                transitionCounter = _transient.value.transitionCounter + 1,
                lastTransitionType = uiState.value.preferences.transitionType
            )
        }
    }

    fun stageSceneToPreview(sceneId: Long) {
        viewModelScope.launch {
            prefsRepo.setPreviewSceneId(sceneId)
        }
    }

    fun executeTransition(type: TransitionType) {
        viewModelScope.launch {
            val state = uiState.value
            val programId = state.programScene?.id ?: return@launch
            val previewId = state.previewScene?.id ?: return@launch
            prefsRepo.swapProgramAndPreview(newProgramId = previewId, newPreviewId = programId)
            _transient.value = _transient.value.copy(
                transitionCounter = _transient.value.transitionCounter + 1,
                lastTransitionType = type
            )
        }
    }

    fun createScene(name: String, backdrop: SceneBackdrop) {
        viewModelScope.launch {
            val newId = repository.createScene(name, backdrop)
            if (uiState.value.preferences.studioModeEnabled) {
                prefsRepo.setPreviewSceneId(newId)
            } else {
                prefsRepo.setProgramSceneId(newId)
            }
            _events.tryEmit("Created scene \"$name\"")
        }
    }

    fun duplicateScene(scene: SceneEntity) {
        viewModelScope.launch {
            val copyId = repository.duplicateScene(scene)
            prefsRepo.setPreviewSceneId(copyId)
            _events.tryEmit("Duplicated \"${scene.name}\"")
        }
    }

    fun renameScene(scene: SceneEntity, newName: String) {
        viewModelScope.launch {
            repository.renameScene(scene, newName)
        }
    }

    fun updateSceneBackdrop(scene: SceneEntity, backdrop: SceneBackdrop) {
        viewModelScope.launch {
            repository.updateSceneBackdrop(scene, backdrop)
        }
    }

    fun deleteScene(scene: SceneEntity) {
        viewModelScope.launch {
            val deleted = repository.deleteScene(scene.id)
            if (!deleted) {
                _events.tryEmit("At least one scene must remain in the studio.")
                return@launch
            }
            val remaining = uiState.value.scenes.filter { it.id != scene.id }
            val fallback = remaining.firstOrNull()
            if (fallback != null) {
                if (uiState.value.preferences.programSceneId == scene.id) {
                    prefsRepo.setProgramSceneId(fallback.id)
                }
                if (uiState.value.preferences.previewSceneId == scene.id) {
                    prefsRepo.setPreviewSceneId(fallback.id)
                }
            }
            _events.tryEmit("Deleted \"${scene.name}\"")
        }
    }

    fun addSource(sceneId: Long, name: String, type: SourceType) {
        viewModelScope.launch {
            repository.addSource(sceneId, name, type)
        }
    }

    fun toggleSourceVisibility(source: SourceEntity) {
        viewModelScope.launch {
            repository.toggleSourceVisibility(source)
        }
    }

    fun deleteSource(source: SourceEntity) {
        viewModelScope.launch {
            repository.deleteSource(source.id)
        }
    }

    fun setChannelGain(channelId: Long, gainPercent: Int) {
        viewModelScope.launch {
            repository.updateAudioGain(channelId, gainPercent)
        }
    }

    fun toggleChannelMute(channel: AudioChannelEntity) {
        viewModelScope.launch {
            repository.updateAudioMuted(channel.id, !channel.isMuted)
        }
    }

    fun toggleChannelNoiseGate(channel: AudioChannelEntity) {
        viewModelScope.launch {
            repository.updateAudioNoiseGate(channel.id, !channel.noiseGateEnabled)
        }
    }

    fun toggleChannelMonitor(channel: AudioChannelEntity) {
        viewModelScope.launch {
            repository.updateAudioMonitor(channel.id, !channel.monitorEnabled)
        }
    }

    fun openOverlayEditor(scene: SceneEntity) {
        _transient.value = _transient.value.copy(
            activeOverlayDraft = OverlayDraft(
                sceneId = scene.id,
                text = scene.overlayText,
                visible = scene.overlayVisible,
                position = OverlayPosition.fromKey(scene.overlayPosition),
                style = OverlayStyle.fromKey(scene.overlayStyle),
                fontScale = scene.overlayFontScale
            )
        )
    }

    fun updateOverlayDraft(transform: (OverlayDraft) -> OverlayDraft) {
        val current = _transient.value.activeOverlayDraft ?: return
        _transient.value = _transient.value.copy(activeOverlayDraft = transform(current))
    }

    fun saveOverlayDraft() {
        val draft = _transient.value.activeOverlayDraft ?: return
        viewModelScope.launch {
            repository.updateOverlay(draft)
            _transient.value = _transient.value.copy(activeOverlayDraft = null)
            _events.tryEmit("Overlay updated")
        }
    }

    fun dismissOverlayEditor() {
        _transient.value = _transient.value.copy(activeOverlayDraft = null)
    }

    fun setShowClipsSheet(show: Boolean) {
        _transient.value = _transient.value.copy(
            showClipsSheet = show,
            selectedClipForPlayback = if (!show) null else _transient.value.selectedClipForPlayback
        )
    }

    fun selectClipForPlayback(clip: RecordingEntity?) {
        _transient.value = _transient.value.copy(selectedClipForPlayback = clip)
    }

    fun deleteClip(context: Context, clip: RecordingEntity) {
        viewModelScope.launch {
            MediaStoreHelper.deleteClipFromMediaStore(context.contentResolver, clip.contentUri)
            repository.deleteRecording(clip)
            if (_transient.value.selectedClipForPlayback?.id == clip.id) {
                _transient.value = _transient.value.copy(selectedClipForPlayback = null)
            }
            _events.tryEmit("Deleted ${clip.displayName}")
        }
    }

    fun startRecording(context: Context) {
        val state = uiState.value
        if (!state.hasCameraPermission || !state.cameraEnabled) {
            _events.tryEmit("Enable the camera preview before recording.")
            return
        }
        if (!state.isProgramCameraSourceVisible) {
            _events.tryEmit("Switch to a Camera scene or show the Camera source to record.")
            return
        }
        if (!cameraManager.isReadyToRecord()) {
            _events.tryEmit("Camera feed is still warming up. Try again in a moment.")
            return
        }

        val micChannel = state.audioChannels.firstOrNull { it.channelKey == "mic" }
        val recordWithAudio = state.hasAudioPermission && (micChannel?.isMuted != true)
        val sceneName = state.programScene?.name ?: "Main Scene"
        val fallbackQuality = state.preferences.videoQuality.shortLabel

        val started = cameraManager.startRecording(
            context = context,
            withAudio = recordWithAudio,
            onStarted = {
                _transient.value = _transient.value.copy(
                    recordingStatus = RecordingStatus.Recording(
                        elapsedMs = 0L,
                        bytesWritten = 0L,
                        sceneName = sceneName
                    )
                )
            },
            onStatus = { elapsedNanos, bytesWritten ->
                _transient.value = _transient.value.copy(
                    recordingStatus = RecordingStatus.Recording(
                        elapsedMs = elapsedNanos / 1_000_000L,
                        bytesWritten = bytesWritten,
                        sceneName = sceneName
                    )
                )
            },
            onFinalized = { outputUri: Uri?, displayName: String, errorCode: Int? ->
                _transient.value = _transient.value.copy(recordingStatus = RecordingStatus.Idle)
                if (errorCode != null || outputUri == null) {
                    _events.tryEmit("Recording stopped with error ($errorCode)")
                    return@startRecording
                }
                viewModelScope.launch {
                    val metadata = MediaStoreHelper.inspectClipMetadata(
                        context = context,
                        uri = outputUri,
                        fallbackQuality = fallbackQuality
                    )
                    repository.addRecording(
                        RecordingEntity(
                            displayName = displayName,
                            contentUri = outputUri.toString(),
                            sceneName = sceneName,
                            resolutionLabel = metadata.resolutionLabel,
                            durationMs = metadata.durationMs,
                            sizeBytes = metadata.sizeBytes,
                            createdAtMs = System.currentTimeMillis()
                        )
                    )
                    _events.tryEmit("Saved $displayName to Movies/OBSStudioMobile")
                }
            }
        )

        if (started) {
            _transient.value = _transient.value.copy(
                recordingStatus = RecordingStatus.Recording(
                    elapsedMs = 0L,
                    bytesWritten = 0L,
                    sceneName = sceneName
                )
            )
        } else {
            _events.tryEmit("Unable to start recording right now.")
        }
    }

    fun stopRecording() {
        _transient.value = _transient.value.copy(recordingStatus = RecordingStatus.Finalizing)
        cameraManager.stopRecording()
    }

    fun setVideoQuality(quality: VideoQualityPreset) {
        viewModelScope.launch { prefsRepo.setVideoQuality(quality) }
    }

    fun setTargetFps(fps: Int) {
        viewModelScope.launch { prefsRepo.setTargetFps(fps) }
    }

    fun setTransitionType(type: TransitionType) {
        viewModelScope.launch { prefsRepo.setTransitionType(type) }
    }

    fun setTransitionDurationMs(durationMs: Int) {
        viewModelScope.launch { prefsRepo.setTransitionDurationMs(durationMs) }
    }

    fun setRtmpUrl(url: String) {
        viewModelScope.launch { prefsRepo.setRtmpUrl(url) }
    }

    fun setStreamKey(key: String) {
        viewModelScope.launch { prefsRepo.setStreamKey(key) }
    }

    override fun onCleared() {
        super.onCleared()
        cameraManager.release()
    }
}
