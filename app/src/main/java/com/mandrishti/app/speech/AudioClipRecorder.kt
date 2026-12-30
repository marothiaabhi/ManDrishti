package com.mandrishti.app.speech

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

data class RecordedAudioClip(
    val file: File,
    val durationSec: Int,
    val mimeType: String = "audio/mp4"
)

/**
 * Records compact mono AAC (.m4a) audio clips for direct Gemini Audio emotion,
 * vocal tone, hesitation pause, and multi-speaker diarization analysis.
 */
class AudioClipRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMs: Long = 0L

    var isRecording: Boolean = false
        private set

    fun start(): Result<File> = runCatching {
        stopAndReleaseOnly()
        val clipsDir = File(context.cacheDir, "clips").apply { mkdirs() }
        // Clean old clips so cache stays tiny
        clipsDir.listFiles()?.forEach { runCatching { it.delete() } }

        val file = File(clipsDir, "clip_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        mr.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioChannels(1)
            setAudioSamplingRate(16_000)
            setAudioEncodingBitRate(48_000)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }

        recorder = mr
        outputFile = file
        startTimeMs = System.currentTimeMillis()
        isRecording = true
        file
    }

    fun stop(): RecordedAudioClip? {
        val file = outputFile
        val duration = ((System.currentTimeMillis() - startTimeMs) / 1000L).toInt().coerceAtLeast(1)
        val wasRecording = isRecording
        runCatching {
            if (wasRecording) {
                recorder?.stop()
            }
        }
        stopAndReleaseOnly()
        return if (file != null && file.exists() && file.length() > 1_000L) {
            RecordedAudioClip(file = file, durationSec = duration)
        } else {
            null
        }
    }

    fun getAmplitudeNormalized(): Float {
        if (!isRecording) return 0f
        return runCatching {
            val amp = recorder?.maxAmplitude ?: 0
            (amp / 14_000f).coerceIn(0f, 1f)
        }.getOrDefault(0f)
    }

    fun getElapsedSeconds(): Int {
        if (!isRecording || startTimeMs == 0L) return 0
        return ((System.currentTimeMillis() - startTimeMs) / 1000L).toInt().coerceAtLeast(0)
    }

    fun release() {
        stopAndReleaseOnly()
    }

    private fun stopAndReleaseOnly() {
        isRecording = false
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null
    }
}
