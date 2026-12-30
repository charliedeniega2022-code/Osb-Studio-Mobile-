package com.example.hardware

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.data.CameraLens
import com.example.data.VideoQualityPreset
import java.text.SimpleDateFormat
import java.util.Locale

data class CameraBindResult(
    val hasFlashUnit: Boolean,
    val errorMessage: String? = null
)

/**
 * Manages CameraX [Preview] and [VideoCapture] lifecycle binding, lens flipping,
 * torch toggling, and MediaStore MP4 recording into Movies/OBSStudioMobile.
 */
class CameraCaptureManager {

    private var cameraProvider: ProcessCameraProvider? = null
    private var boundCamera: Camera? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var activeRecording: Recording? = null

    fun bind(
        context: Context,
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        lens: CameraLens,
        qualityPreset: VideoQualityPreset,
        torchEnabled: Boolean,
        onResult: (CameraBindResult) -> Unit
    ) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                cameraProvider = provider

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                val targetQuality = when (qualityPreset) {
                    VideoQualityPreset.HD -> Quality.HD
                    VideoQualityPreset.FHD -> Quality.FHD
                    VideoQualityPreset.UHD -> Quality.UHD
                }

                val qualitySelector = QualitySelector.fromOrderedList(
                    listOf(targetQuality, Quality.FHD, Quality.HD, Quality.SD),
                    FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                )

                val recorder = Recorder.Builder()
                    .setQualitySelector(qualitySelector)
                    .build()

                val capture = VideoCapture.withOutput(recorder)
                val selector = when (lens) {
                    CameraLens.BACK -> CameraSelector.DEFAULT_BACK_CAMERA
                    CameraLens.FRONT -> CameraSelector.DEFAULT_FRONT_CAMERA
                }

                provider.unbindAll()
                val camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                boundCamera = camera
                videoCapture = capture

                val hasFlash = camera.cameraInfo.hasFlashUnit()
                if (hasFlash && lens == CameraLens.BACK) {
                    camera.cameraControl.enableTorch(torchEnabled)
                }

                onResult(CameraBindResult(hasFlashUnit = hasFlash))
            } catch (t: Throwable) {
                onResult(
                    CameraBindResult(
                        hasFlashUnit = false,
                        errorMessage = t.localizedMessage ?: "Unable to initialize camera feed"
                    )
                )
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun setTorchEnabled(enabled: Boolean) {
        val camera = boundCamera ?: return
        if (camera.cameraInfo.hasFlashUnit()) {
            camera.cameraControl.enableTorch(enabled)
        }
    }

    fun isReadyToRecord(): Boolean = videoCapture != null

    @SuppressLint("MissingPermission")
    fun startRecording(
        context: Context,
        withAudio: Boolean,
        onStarted: () -> Unit,
        onStatus: (elapsedNanos: Long, bytesWritten: Long) -> Unit,
        onFinalized: (outputUri: Uri?, displayName: String, errorCode: Int?) -> Unit
    ): Boolean {
        val capture = videoCapture ?: return false
        if (activeRecording != null) return false

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(System.currentTimeMillis())
        val displayName = "OBS_$timestamp.mp4"

        val contentValues = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, MediaStoreHelper.RECORDINGS_RELATIVE_PATH)
            }
        }

        val outputOptions = MediaStoreOutputOptions.Builder(
            context.contentResolver,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        ).setContentValues(contentValues).build()

        var pending = capture.output.prepareRecording(context, outputOptions)
        if (withAudio) {
            pending = pending.withAudioEnabled()
        }

        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> onStarted()
                is VideoRecordEvent.Status -> {
                    onStatus(
                        event.recordingStats.recordedDurationNanos,
                        event.recordingStats.numBytesRecorded
                    )
                }
                is VideoRecordEvent.Finalize -> {
                    activeRecording = null
                    if (event.hasError()) {
                        onFinalized(
                            event.outputResults.outputUri.takeIf { it != Uri.EMPTY },
                            displayName,
                            event.error
                        )
                    } else {
                        onFinalized(event.outputResults.outputUri, displayName, null)
                    }
                }
            }
        }
        return true
    }

    fun stopRecording() {
        activeRecording?.stop()
        activeRecording = null
    }

    fun release() {
        try {
            activeRecording?.stop()
        } catch (_: Throwable) {
        }
        activeRecording = null
        boundCamera = null
        videoCapture = null
        try {
            cameraProvider?.unbindAll()
        } catch (_: Throwable) {
        }
    }
}
