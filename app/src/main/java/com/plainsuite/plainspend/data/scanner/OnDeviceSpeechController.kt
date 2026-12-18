package com.plainsuite.plainspend.data.scanner

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class OnDeviceSpeechController(private val context: Context) {

    private var recognizer: SpeechRecognizer? = null
    private var isActiveSession: Boolean = false

    fun isSupported(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context) ||
                SpeechRecognizer.isRecognitionAvailable(context)
        } else {
            SpeechRecognizer.isRecognitionAvailable(context)
        }
    }

    fun startListening(
        onReady: () -> Unit,
        onPartialTranscript: (String) -> Unit,
        onFinalTranscript: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        destroy()

        val created = createRecognizer()
        if (created == null) {
            onError("On-device voice not supported on this phone")
            return
        }

        recognizer = created
        isActiveSession = true

        created.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (isActiveSession) onReady()
            }

            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit

            override fun onError(error: Int) {
                if (!isActiveSession) return
                isActiveSession = false
                destroy()
                onError(mapSpeechError(error))
            }

            override fun onResults(results: Bundle?) {
                if (!isActiveSession) return
                isActiveSession = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val best = matches?.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                destroy()
                if (best.isEmpty()) {
                    onError("No speech detected. Try again.")
                } else {
                    onFinalTranscript(best)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (!isActiveSession) return
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull { it.isNotBlank() }
                    ?.trim()
                if (!partial.isNullOrEmpty()) {
                    onPartialTranscript(partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }

        runCatching {
            created.startListening(intent)
        }.onFailure {
            isActiveSession = false
            destroy()
            onError("On-device voice not supported on this phone")
        }
    }

    fun stopListening() {
        runCatching { recognizer?.stopListening() }
    }

    fun destroy() {
        isActiveSession = false
        val current = recognizer
        recognizer = null
        if (current != null) {
            runCatching { current.cancel() }
            runCatching { current.destroy() }
        }
    }

    private fun createRecognizer(): SpeechRecognizer? {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(context) -> {
                runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(context) }
                    .getOrNull()
                    ?: if (SpeechRecognizer.isRecognitionAvailable(context)) {
                        runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
                    } else null
            }
            SpeechRecognizer.isRecognitionAvailable(context) -> {
                runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
            }
            else -> null
        }
    }

    private fun mapSpeechError(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
            "Microphone permission is required for voice entry."
        SpeechRecognizer.ERROR_NO_MATCH,
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
            "No speech detected. Try again."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
            "Speech recognizer busy. Try again."
        SpeechRecognizer.ERROR_AUDIO ->
            "Microphone audio error. Try again."
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Offline voice pack unavailable on this phone."
        else -> "On-device voice failed (code $error)."
    }
}
