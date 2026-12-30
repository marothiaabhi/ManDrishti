package com.mindpulse.ai.speech

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.mindpulse.ai.model.SpeechLanguage
import java.util.Locale
import java.util.UUID

/**
 * Wraps Android TextToSpeech so MindPulse AI can speak answers aloud in Hindi, Hinglish,
 * or English and notify the ViewModel when speaking finishes (enabling hands-free loops).
 */
class VoiceAssistantSpeaker(
    context: Context,
    private val onSpeakingStateChanged: (isSpeaking: Boolean) -> Unit,
    private val onUtteranceFinished: () -> Unit
) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var pendingSpeak: Triple<String, SpeechLanguage, Boolean>? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            isReady = status == TextToSpeech.SUCCESS
            if (isReady) {
                tts?.setSpeechRate(0.98f)
                tts?.setPitch(1.0f)
                pendingSpeak?.let { (text, lang, autoCallback) ->
                    pendingSpeak = null
                    speakInternal(text, lang, autoCallback)
                }
            }
        }
    }

    fun speak(text: String, language: SpeechLanguage, triggerAutoListenAfter: Boolean = true) {
        val clean = sanitizeForSpeech(text)
        if (clean.isBlank()) {
            if (triggerAutoListenAfter) mainHandler.post { onUtteranceFinished() }
            return
        }
        if (!isReady) {
            pendingSpeak = Triple(clean, language, triggerAutoListenAfter)
            return
        }
        speakInternal(clean, language, triggerAutoListenAfter)
    }

    private fun speakInternal(cleanText: String, language: SpeechLanguage, triggerAutoListenAfter: Boolean) {
        val locale = when (language) {
            SpeechLanguage.HINDI -> Locale("hi", "IN")
            SpeechLanguage.HINGLISH -> Locale("hi", "IN")
            SpeechLanguage.ENGLISH -> Locale("en", "US")
        }
        val langResult = tts?.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale("en", "IN"))
        }

        val utteranceId = if (triggerAutoListenAfter) {
            "auto_${UUID.randomUUID()}"
        } else {
            "manual_${UUID.randomUUID()}"
        }

        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {
                mainHandler.post { onSpeakingStateChanged(true) }
            }

            override fun onDone(id: String?) {
                mainHandler.post {
                    onSpeakingStateChanged(false)
                    if (id?.startsWith("auto_") == true) {
                        onUtteranceFinished()
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) {
                mainHandler.post {
                    onSpeakingStateChanged(false)
                    if (id?.startsWith("auto_") == true) {
                        onUtteranceFinished()
                    }
                }
            }

            override fun onError(id: String?, errorCode: Int) {
                mainHandler.post {
                    onSpeakingStateChanged(false)
                    if (id?.startsWith("auto_") == true) {
                        onUtteranceFinished()
                    }
                }
            }
        })

        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        pendingSpeak = null
        runCatching { tts?.stop() }
        mainHandler.post { onSpeakingStateChanged(false) }
    }

    fun shutdown() {
        pendingSpeak = null
        mainHandler.removeCallbacksAndMessages(null)
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isReady = false
    }

    private fun sanitizeForSpeech(raw: String): String =
        raw
            .replace(Regex("[*_`#~>]+"), " ")
            .replace(Regex("[\\uD83C-\\uDBFF\\uDC00-\\uDFFF]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(1_200)
}
