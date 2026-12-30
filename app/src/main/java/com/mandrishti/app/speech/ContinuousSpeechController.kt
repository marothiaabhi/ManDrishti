package com.mandrishti.app.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.mandrishti.app.model.SpeechLanguage

/**
 * Manages continuous live speech recognition using Android's SpeechRecognizer.
 * Automatically restarts listening after brief silences so multi-sentence conversations
 * are captured smoothly, while streaming partial text and RMS audio levels for UI animations.
 */
class ContinuousSpeechController(
    private val context: Context,
    private val onPartialResult: (String) -> Unit,
    private val onFinalSegment: (String) -> Unit,
    private val onRmsChanged: (Float) -> Unit,
    private val onStateChanged: (isListening: Boolean, statusMessage: String) -> Unit
) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var activeLanguage: SpeechLanguage = SpeechLanguage.HINDI
    private var shouldKeepListening = false
    private var restartScheduled = false

    val isAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(context)

    fun start(language: SpeechLanguage) {
        if (!isAvailable) {
            onStateChanged(
                false,
                "इस फ़ोन पर Speech Recognition उपलब्ध नहीं है। कृपया Google ऐप अपडेट करें या नीचे टेक्स्ट पेस्ट करें।"
            )
            return
        }
        activeLanguage = language
        shouldKeepListening = true
        mainHandler.post {
            ensureRecognizer()
            beginListeningSession()
        }
    }

    fun updateLanguage(language: SpeechLanguage) {
        activeLanguage = language
        if (shouldKeepListening) {
            mainHandler.post {
                runCatching { recognizer?.cancel() }
                scheduleRestart(250L)
            }
        }
    }

    fun stop() {
        shouldKeepListening = false
        restartScheduled = false
        mainHandler.post {
            runCatching { recognizer?.stopListening() }
            runCatching { recognizer?.cancel() }
            onRmsChanged(0f)
            onStateChanged(false, "सुनना बंद है • शुरू करने के लिए माइक दबाएँ")
        }
    }

    fun destroy() {
        shouldKeepListening = false
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.post {
            runCatching { recognizer?.destroy() }
            recognizer = null
        }
    }

    private fun ensureRecognizer() {
        if (recognizer != null) return
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(listener)
        }
    }

    private fun beginListeningSession() {
        if (!shouldKeepListening) return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, activeLanguage.bcp47)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, activeLanguage.bcp47)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1600L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 4000L)
        }
        runCatching {
            recognizer?.startListening(intent)
            onStateChanged(true, "सुन रहे हैं (${activeLanguage.label})… बोलते रहें")
        }.onFailure { err ->
            onStateChanged(false, "माइक शुरू नहीं हो सका: ${err.localizedMessage ?: "त्रुटि"}")
            shouldKeepListening = false
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        if (!shouldKeepListening || restartScheduled) return
        restartScheduled = true
        mainHandler.postDelayed({
            restartScheduled = false
            if (shouldKeepListening) {
                beginListeningSession()
            }
        }, delayMs)
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            onStateChanged(true, "सुन रहे हैं (${activeLanguage.label})… बोलें")
        }

        override fun onBeginningOfSpeech() {
            onStateChanged(true, "आवाज़ पकड़ी जा रही है…")
        }

        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            onRmsChanged(normalized)
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            onRmsChanged(0f)
        }

        override fun onError(error: Int) {
            onRmsChanged(0f)
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    if (shouldKeepListening) {
                        scheduleRestart(350L)
                    }
                }
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    if (shouldKeepListening) {
                        scheduleRestart(700L)
                    }
                }
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    shouldKeepListening = false
                    onStateChanged(false, "माइक्रोफ़ोन की अनुमति आवश्यक है।")
                }
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                    if (shouldKeepListening) {
                        onStateChanged(true, "नेटवर्क धीमा है, दोबारा सुनने का प्रयास…")
                        scheduleRestart(1200L)
                    }
                }
                else -> {
                    if (shouldKeepListening) {
                        scheduleRestart(600L)
                    }
                }
            }
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull()?.trim().orEmpty()
            if (text.isNotEmpty()) {
                onPartialResult("")
                onFinalSegment(text)
            }
            if (shouldKeepListening) {
                scheduleRestart(250L)
            } else {
                onStateChanged(false, "सुनना बंद है")
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val partial = matches?.firstOrNull()?.trim().orEmpty()
            onPartialResult(partial)
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
