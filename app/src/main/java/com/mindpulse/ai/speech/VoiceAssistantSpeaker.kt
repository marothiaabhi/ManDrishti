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
 * Crash-safe, lazily-initialized Android TextToSpeech wrapper.
 * - Never blocks or crashes MainActivity.onCreate() if the phone's TTS engine is absent or slow.
 * - Always checks tts.speak() return code so hands-free auto-loop never hangs indefinitely.
 * - Exposes live readiness & human-readable Hindi status for PhoneDiagnostics.
 */
class VoiceAssistantSpeaker(
    private val context: Context,
    private val onSpeakingStateChanged: (isSpeaking: Boolean) -> Unit,
    private val onUtteranceFinished: () -> Unit
) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var isInitializing = false
    var isReady: Boolean = false
        private set
    var statusText: String = "उपयोग के समय तैयार होगा"
        private set
    private var initFailed = false
    private var pendingSpeak: Triple<String, SpeechLanguage, Boolean>? = null

    fun ensureInitialized() {
        if (isReady || isInitializing || initFailed) return
        isInitializing = true
        statusText = "तैयार हो रहा है…"
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                isInitializing = false
                if (status == TextToSpeech.SUCCESS) {
                    isReady = true
                    runCatching {
                        tts?.setSpeechRate(0.98f)
                        tts?.setPitch(1.0f)
                        val hiCheck = tts?.isLanguageAvailable(Locale("hi", "IN")) ?: TextToSpeech.LANG_MISSING_DATA
                        statusText = when {
                            hiCheck >= TextToSpeech.LANG_AVAILABLE -> "तैयार (हिंदी आवाज़ उपलब्ध)"
                            else -> "तैयार (इंग्लिश/डिफ़ॉल्ट आवाज़)"
                        }
                    }.onFailure {
                        statusText = "तैयार (डिफ़ॉल्ट आवाज़)"
                    }
                    pendingSpeak?.let { (text, lang, autoCallback) ->
                        pendingSpeak = null
                        speakInternal(text, lang, autoCallback)
                    }
                } else {
                    initFailed = true
                    statusText = "TTS इंजन उपलब्ध नहीं (केवल टेक्स्ट जवाब मिलेगा)"
                    val hadAuto = pendingSpeak?.third == true
                    pendingSpeak = null
                    mainHandler.post {
                        onSpeakingStateChanged(false)
                        if (hadAuto) onUtteranceFinished()
                    }
                }
            }
        }.onFailure {
            isInitializing = false
            initFailed = true
            statusText = "TTS शुरू नहीं हो सका"
            val hadAuto = pendingSpeak?.third == true
            pendingSpeak = null
            mainHandler.post {
                onSpeakingStateChanged(false)
                if (hadAuto) onUtteranceFinished()
            }
        }
    }

    fun speak(text: String, language: SpeechLanguage, triggerAutoListenAfter: Boolean = true) {
        val clean = sanitizeForSpeech(text)
        if (clean.isBlank()) {
            if (triggerAutoListenAfter) mainHandler.post { onUtteranceFinished() }
            return
        }
        if (initFailed) {
            if (triggerAutoListenAfter) mainHandler.postDelayed({ onUtteranceFinished() }, 600L)
            return
        }
        if (!isReady) {
            pendingSpeak = Triple(clean, language, triggerAutoListenAfter)
            ensureInitialized()
            return
        }
        speakInternal(clean, language, triggerAutoListenAfter)
    }

    private fun speakInternal(cleanText: String, language: SpeechLanguage, triggerAutoListenAfter: Boolean) {
        val instance = tts
        if (instance == null) {
            mainHandler.post {
                onSpeakingStateChanged(false)
                if (triggerAutoListenAfter) onUtteranceFinished()
            }
            return
        }

        runCatching {
            val targetLocale = when (language) {
                SpeechLanguage.HINDI, SpeechLanguage.HINGLISH -> Locale("hi", "IN")
                SpeechLanguage.ENGLISH -> Locale("en", "US")
            }
            val langResult = instance.setLanguage(targetLocale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                val fallbackRes = instance.setLanguage(Locale("en", "IN"))
                if (fallbackRes == TextToSpeech.LANG_MISSING_DATA || fallbackRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                    instance.setLanguage(Locale.getDefault())
                }
            }

            val utteranceId = if (triggerAutoListenAfter) {
                "auto_${UUID.randomUUID()}"
            } else {
                "manual_${UUID.randomUUID()}"
            }

            instance.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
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

            val speakStatus = instance.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            if (speakStatus == TextToSpeech.ERROR) {
                mainHandler.post {
                    onSpeakingStateChanged(false)
                    if (triggerAutoListenAfter) onUtteranceFinished()
                }
            }
        }.onFailure {
            mainHandler.post {
                onSpeakingStateChanged(false)
                if (triggerAutoListenAfter) onUtteranceFinished()
            }
        }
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
        isInitializing = false
    }

    private fun sanitizeForSpeech(raw: String): String =
        raw
            .replace(Regex("[*_`#~>]+"), " ")
            .replace(Regex("[\\uD83C-\\uDBFF\\uDC00-\\uDFFF]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(1_200)
}
