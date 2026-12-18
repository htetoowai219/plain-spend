package com.plainsuite.plainspend.data.scanner

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class VoiceAudioRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMillis: Long = 0L

    @Synchronized
    fun startRecording() {
        cleanupLocked()

        val voiceDir = File(context.cacheDir, "voice").apply { mkdirs() }
        val targetFile = File(voiceDir, "voice_${System.currentTimeMillis()}.m4a")

        val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        try {
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioChannels(1)
                setAudioSamplingRate(16_000)
                setAudioEncodingBitRate(64_000)
                setOutputFile(targetFile.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            outputFile = targetFile
            startedAtMillis = System.currentTimeMillis()
        } catch (t: Throwable) {
            runCatching { mediaRecorder.reset() }
            runCatching { mediaRecorder.release() }
            targetFile.delete()
            throw t
        }
    }

    suspend fun stopAndEncodeBase64(): String = withContext(Dispatchers.IO) {
        val activeRecorder: MediaRecorder?
        val file: File?
        val durationMillis: Long

        synchronized(this@VoiceAudioRecorder) {
            activeRecorder = recorder
            file = outputFile
            durationMillis = System.currentTimeMillis() - startedAtMillis
            recorder = null
            outputFile = null
            startedAtMillis = 0L
        }

        try {
            if (activeRecorder == null || file == null) {
                error("No active recording.")
            }

            runCatching {
                activeRecorder.stop()
            }.onFailure {
                error("Recording too short. Speak an expense and tap stop.")
            }

            if (durationMillis < MIN_DURATION_MS || !file.exists() || file.length() < MIN_AUDIO_BYTES) {
                error("Recording too short. Speak an expense and tap stop.")
            }

            val bytes = file.readBytes()
            if (bytes.isEmpty()) {
                error("Recorded audio is empty.")
            }
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } finally {
            runCatching { activeRecorder?.reset() }
            runCatching { activeRecorder?.release() }
            file?.delete()
        }
    }

    @Synchronized
    fun cancelAndDelete() {
        cleanupLocked()
    }

    private fun cleanupLocked() {
        val active = recorder
        val file = outputFile
        recorder = null
        outputFile = null
        startedAtMillis = 0L

        if (active != null) {
            runCatching { active.stop() }
            runCatching { active.reset() }
            runCatching { active.release() }
        }
        file?.delete()
    }

    companion object {
        const val MAX_RECORDING_SECONDS = 30
        private const val MIN_DURATION_MS = 450L
        private const val MIN_AUDIO_BYTES = 512L

        fun formatElapsed(seconds: Int): String {
            val clamped = seconds.coerceAtLeast(0)
            val mins = clamped / 60
            val secs = clamped % 60
            return String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
        }
    }
}
