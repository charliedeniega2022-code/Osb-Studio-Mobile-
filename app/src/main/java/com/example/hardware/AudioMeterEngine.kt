package com.example.hardware

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.example.data.AudioMeterReading
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Samples microphone PCM levels via [AudioRecord] and emits smoothed RMS & peak-hold
 * readings mapped onto a -60 dB .. 0 dB broadcast VU meter scale.
 */
object AudioMeterEngine {

    private const val SAMPLE_RATE = 44100
    private const val FLOOR_DB = -60f
    private const val NOISE_GATE_THRESHOLD_DB = -42f

    @SuppressLint("MissingPermission")
    fun observeMicLevels(
        hasPermission: Boolean,
        isEnabled: Boolean,
        isMuted: Boolean,
        gainPercent: Int,
        noiseGateEnabled: Boolean
    ): Flow<AudioMeterReading> = flow {
        if (!hasPermission || !isEnabled || isMuted) {
            emit(AudioMeterReading(isActive = false))
            return@flow
        }

        val minBuffer = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuffer <= 0) {
            emit(AudioMeterReading(isActive = false))
            return@flow
        }

        val bufferSize = max(minBuffer, 2048)
        var recorder: AudioRecord? = null

        try {
            recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                emit(AudioMeterReading(isActive = false))
                return@flow
            }

            recorder.startRecording()
            val buffer = ShortArray(bufferSize / 2)
            var peakHoldNorm = 0f
            var peakHoldDb = FLOOR_DB
            var holdCounter = 0

            while (coroutineContext.isActive) {
                val readCount = recorder.read(buffer, 0, buffer.size)
                if (readCount > 0) {
                    var sumSquares = 0.0
                    var maxSample = 0
                    val gainFactor = (gainPercent / 100f).coerceIn(0f, 2f)

                    for (i in 0 until readCount) {
                        val scaled = (buffer[i] * gainFactor).toInt().coerceIn(-32768, 32767)
                        val absSample = abs(scaled)
                        if (absSample > maxSample) maxSample = absSample
                        val norm = scaled / 32768.0
                        sumSquares += norm * norm
                    }

                    val rms = sqrt(sumSquares / readCount).toFloat().coerceIn(0f, 1f)
                    val peak = (maxSample / 32768f).coerceIn(0f, 1f)

                    var rmsDb = if (rms > 0.0001f) (20f * log10(rms)).coerceIn(FLOOR_DB, 0f) else FLOOR_DB
                    var peakDb = if (peak > 0.0001f) (20f * log10(peak)).coerceIn(FLOOR_DB, 0f) else FLOOR_DB

                    if (noiseGateEnabled && rmsDb < NOISE_GATE_THRESHOLD_DB) {
                        rmsDb = FLOOR_DB
                        peakDb = FLOOR_DB
                    }

                    val rmsNorm = ((rmsDb - FLOOR_DB) / -FLOOR_DB).coerceIn(0f, 1f)
                    val rawPeakNorm = ((peakDb - FLOOR_DB) / -FLOOR_DB).coerceIn(0f, 1f)

                    if (rawPeakNorm >= peakHoldNorm) {
                        peakHoldNorm = rawPeakNorm
                        peakHoldDb = peakDb
                        holdCounter = 12
                    } else if (holdCounter > 0) {
                        holdCounter--
                    } else {
                        peakHoldNorm = max(rawPeakNorm, peakHoldNorm - 0.035f)
                        peakHoldDb = FLOOR_DB + peakHoldNorm * -FLOOR_DB
                    }

                    emit(
                        AudioMeterReading(
                            rmsNormalized = rmsNorm,
                            peakNormalized = peakHoldNorm,
                            rmsDb = rmsDb,
                            peakDb = peakHoldDb,
                            isClipping = rawPeakNorm >= 0.96f,
                            isActive = true
                        )
                    )
                }
                delay(55L)
            }
        } catch (_: Throwable) {
            emit(AudioMeterReading(isActive = false))
        } finally {
            try {
                recorder?.stop()
            } catch (_: Throwable) {
            }
            try {
                recorder?.release()
            } catch (_: Throwable) {
            }
        }
    }.flowOn(Dispatchers.IO)
}
