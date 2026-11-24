package com.example.util

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import com.example.data.model.RecordedAudioClip
import java.io.File

private const val TAG = "MicrophoneAudioRecorder"

/**
 * Manages microphone audio capture (AAC M4A -> "audio/mp4") via MediaRecorder
 * and local review playback via MediaPlayer for AI mock interview practice.
 */
class MicrophoneAudioRecorder(private val context: Context) {

    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var currentOutputFile: File? = null
    private var recordingStartTimeMs: Long = 0L

    var isRecording: Boolean = false
        private set

    fun startRecording(): Result<File> {
        return try {
            stopPlayback()
            releaseRecorderOnly()

            val outputFile = File(
                context.cacheDir,
                "interview_audio_${System.currentTimeMillis()}.m4a"
            )
            currentOutputFile = outputFile

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44_100)
                setAudioEncodingBitRate(96_000)
                setMaxDuration(180_000) // 3 min safety cap (< 20 MB Gemini inline limit)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }

            mediaRecorder = recorder
            recordingStartTimeMs = System.currentTimeMillis()
            isRecording = true
            Result.success(outputFile)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start microphone recording: ${e.message}", e)
            isRecording = false
            releaseRecorderOnly()
            Result.failure(e)
        }
    }

    fun stopRecording(): RecordedAudioClip? {
        if (!isRecording) return null
        val elapsedSec = (((System.currentTimeMillis() - recordingStartTimeMs) / 1000L).toInt())
            .coerceAtLeast(1)
        return try {
            mediaRecorder?.stop()
            releaseRecorderOnly()
            isRecording = false

            val file = currentOutputFile
            if (file != null && file.exists() && file.length() > 0L) {
                RecordedAudioClip(
                    filePath = file.absolutePath,
                    bytes = file.readBytes(),
                    mimeType = "audio/mp4",
                    durationSeconds = elapsedSec
                )
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping microphone recording: ${e.message}", e)
            isRecording = false
            releaseRecorderOnly()
            null
        }
    }

    /**
     * Samples live normalized microphone amplitude (0.08f..1.0f) for waveform rendering.
     */
    fun sampleNormalizedAmplitude(): Float {
        if (!isRecording) return 0.08f
        return try {
            val raw = mediaRecorder?.maxAmplitude ?: 0
            (raw / 24_000f).coerceIn(0.08f, 1.0f)
        } catch (_: Exception) {
            0.08f
        }
    }

    fun playClip(filePath: String, onCompletion: () -> Unit): Result<Unit> {
        return try {
            stopPlayback()
            val file = File(filePath)
            if (!file.exists() || file.length() == 0L) {
                return Result.failure(IllegalStateException("Recorded audio file is unavailable."))
            }
            val player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stopPlayback()
                    onCompletion()
                }
                prepare()
                start()
            }
            mediaPlayer = player
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Playback error: ${e.message}", e)
            stopPlayback()
            Result.failure(e)
        }
    }

    fun stopPlayback() {
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
    }

    private fun releaseRecorderOnly() {
        try {
            mediaRecorder?.reset()
            mediaRecorder?.release()
        } catch (_: Exception) {
        } finally {
            mediaRecorder = null
        }
    }

    fun release() {
        isRecording = false
        releaseRecorderOnly()
        stopPlayback()
    }
}
