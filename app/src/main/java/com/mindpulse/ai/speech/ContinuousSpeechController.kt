package com.mindpulse.ai.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.mindpulse.ai.model.SpeechLanguage

enum class SpeechOwner {
    LISTEN,
    ASSISTANT
}

/**
 * Race-free continuous SpeechRecognizer controller.
 * - Uses monotonic session tokens so delayed stop() or error callbacks NEVER corrupt a new session.
 * - Wraps createSpeechRecognizer() and startListening() in runCatching for OEM safety.
 * - Fires onUnavailableFallback when live SpeechRecognizer is missing or blocked so the app
 *   can automatically open Android's universal Google Voice Popup dialog instead.
 */
class ContinuousSpeechController(
    private val context: Context,
    private val onPartialResult: (owner: SpeechOwner, text: String) -> Unit,
    private val onFinalSegment: (owner: SpeechOwner, text: String) -> Unit,
    private val onRmsChanged: (Float) -> Unit,
    private val onStateChanged: (owner: SpeechOwner, isListening: Boolean, statusMessage: String) -> Unit,
    private val onUnavailableFallback: (owner: SpeechOwner, reason: String) -> Unit
) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var activeLanguage: SpeechLanguage = SpeechLanguage.HINDI
    private var activeOwner: SpeechOwner = SpeechOwner.LISTEN
    private var shouldKeepListening = false
    private var restartScheduled = false
    private var sessionToken = 0
    private var consecutiveClientErrors = 0

    val isAvailable: Boolean
        get() = runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)

    fun start(language: SpeechLanguage, owner: SpeechOwner) {
        activeLanguage = language
        activeOwner = owner
        consecutiveClientErrors = 0
        val token = ++sessionToken

        if (!isAvailable) {
            shouldKeepListening = false
            onStateChanged(
                owner,
                false,
                "लाइव माइक सेवा उपलब्ध नहीं — Google वॉइस पॉपअप खुल रहा है…"
            )
            onUnavailableFallback(owner, "SpeechRecognizer unavailable")
            return
        }

        shouldKeepListening = true
        mainHandler.post {
            if (token != sessionToken || !shouldKeepListening) return@post
            val created = ensureRecognizer()
            if (!created) {
                shouldKeepListening = false
                onStateChanged(owner, false, "वॉइस पॉपअप बैकअप से बोलें…")
                onUnavailableFallback(owner, "createSpeechRecognizer failed")
                return@post
            }
            beginListeningSession(token)
        }
    }

    fun updateLanguage(language: SpeechLanguage) {
        activeLanguage = language
        if (shouldKeepListening) {
            val token = ++sessionToken
            mainHandler.post {
                if (token != sessionToken || !shouldKeepListening) return@post
                runCatching { recognizer?.cancel() }
                scheduleRestart(250L, token)
            }
        }
    }

    fun stop() {
        val ownerToNotify = activeOwner
        shouldKeepListening = false
        restartScheduled = false
        sessionToken++ // invalidate all pending callbacks from prior session
        mainHandler.post {
            runCatching { recognizer?.stopListening() }
            runCatching { recognizer?.cancel() }
            onRmsChanged(0f)
            onStateChanged(ownerToNotify, false, "सुनना बंद है • शुरू करने के लिए माइक दबाएँ")
        }
    }

    fun destroy() {
        shouldKeepListening = false
        restartScheduled = false
        sessionToken++
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.post {
            runCatching { recognizer?.destroy() }
            recognizer = null
        }
    }

    private fun ensureRecognizer(): Boolean {
        if (recognizer != null) return true
        return runCatching {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext).apply {
                setRecognitionListener(listener)
            }
            true
        }.getOrDefault(false)
    }

    private fun beginListeningSession(token: Int) {
        if (token != sessionToken || !shouldKeepListening) return
        val owner = activeOwner
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, activeLanguage.bcp47)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, activeLanguage.bcp47)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1600L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 3500L)
        }
        runCatching {
            recognizer?.startListening(intent)
            onStateChanged(owner, true, "सुन रहे हैं (${activeLanguage.label})… बोलें")
        }.onFailure { err ->
            shouldKeepListening = false
            onStateChanged(owner, false, "लाइव माइक विफल — वॉइस पॉपअप का उपयोग करें")
            onUnavailableFallback(owner, err.localizedMessage ?: "startListening error")
        }
    }

    private fun scheduleRestart(delayMs: Long, token: Int) {
        if (!shouldKeepListening || restartScheduled || token != sessionToken) return
        restartScheduled = true
        mainHandler.postDelayed({
            restartScheduled = false
            if (shouldKeepListening && token == sessionToken) {
                beginListeningSession(token)
            }
        }, delayMs)
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            if (!shouldKeepListening) return
            consecutiveClientErrors = 0
            onStateChanged(activeOwner, true, "सुन रहे हैं (${activeLanguage.label})… बोलें")
        }

        override fun onBeginningOfSpeech() {
            if (!shouldKeepListening) return
            onStateChanged(activeOwner, true, "आवाज़ पकड़ी जा रही है…")
        }

        override fun onRmsChanged(rmsdB: Float) {
            if (!shouldKeepListening) return
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            onRmsChanged(normalized)
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            onRmsChanged(0f)
        }

        override fun onError(error: Int) {
            onRmsChanged(0f)
            if (!shouldKeepListening) return
            val token = sessionToken
            val owner = activeOwner

            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    scheduleRestart(350L, token)
                }
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    scheduleRestart(750L, token)
                }
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    shouldKeepListening = false
                    onStateChanged(owner, false, "माइक्रोफ़ोन की अनुमति आवश्यक है।")
                }
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                    onStateChanged(owner, true, "नेटवर्क धीमा है, दोबारा प्रयास… / Slow network, retrying…")
                    scheduleRestart(1200L, token)
                }
                12, 13 -> { // ERROR_LANGUAGE_NOT_SUPPORTED / ERROR_LANGUAGE_UNAVAILABLE
                    if (activeLanguage != SpeechLanguage.HINGLISH) {
                        activeLanguage = SpeechLanguage.HINGLISH
                        onStateChanged(owner, true, "Language pack missing — switching to en-IN…")
                        scheduleRestart(400L, token)
                    } else {
                        shouldKeepListening = false
                        onStateChanged(owner, false, "Speech language unavailable — opening Voice Popup")
                        onUnavailableFallback(owner, "Speech language error $error")
                    }
                }
                10, 11, // ERROR_TOO_MANY_REQUESTS / ERROR_SERVER_DISCONNECTED
                SpeechRecognizer.ERROR_CLIENT,
                SpeechRecognizer.ERROR_SERVER,
                SpeechRecognizer.ERROR_AUDIO -> {
                    consecutiveClientErrors++
                    if (consecutiveClientErrors >= 2) {
                        shouldKeepListening = false
                        runCatching { recognizer?.destroy() }
                        recognizer = null
                        onStateChanged(owner, false, "Live mic paused — opening Voice Popup")
                        onUnavailableFallback(owner, "Speech error $error")
                    } else {
                        scheduleRestart(750L, token)
                    }
                }
                else -> {
                    scheduleRestart(700L, token)
                }
            }
        }

        override fun onResults(results: Bundle?) {
            if (!shouldKeepListening) return
            val owner = activeOwner
            val token = sessionToken
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull()?.trim().orEmpty()
            if (text.isNotEmpty()) {
                onPartialResult(owner, "")
                onFinalSegment(owner, text)
            }
            if (shouldKeepListening && token == sessionToken) {
                scheduleRestart(280L, token)
            } else {
                onStateChanged(owner, false, "सुनना बंद है")
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (!shouldKeepListening) return
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val partial = matches?.firstOrNull()?.trim().orEmpty()
            onPartialResult(activeOwner, partial)
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
