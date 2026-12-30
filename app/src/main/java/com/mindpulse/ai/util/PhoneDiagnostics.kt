package com.mindpulse.ai.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.mindpulse.ai.MindPulseApplication

data class DiagnosticItem(
    val title: String,
    val status: String,
    val ok: Boolean,
    val hint: String? = null
)

/**
 * Inspects real runtime capabilities on the user's phone so Settings can show
 * clear, actionable guidance if mic permission, speech recognition, network, or TTS is unavailable.
 */
object PhoneDiagnostics {

    fun checkAll(
        context: Context,
        ttsStatus: String,
        ttsReady: Boolean,
        hasGeminiKey: Boolean
    ): List<DiagnosticItem> {
        val micGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        val liveRecognizerAvailable = runCatching {
            SpeechRecognizer.isRecognitionAvailable(context)
        }.getOrDefault(false)

        val voiceDialogAvailable = runCatching {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            intent.resolveActivity(context.packageManager) != null
        }.getOrDefault(false)

        val internetConnected = isNetworkAvailable(context)
        val lastCrash = MindPulseApplication.readLastCrash(context)

        return buildList {
            add(
                DiagnosticItem(
                    title = "माइक्रोफ़ोन अनुमति",
                    status = if (micGranted) "चालू है" else "बंद है",
                    ok = micGranted,
                    hint = if (!micGranted) "माइक बटन दबाकर अनुमति दें" else null
                )
            )
            add(
                DiagnosticItem(
                    title = "लाइव स्पीच पहचान",
                    status = if (liveRecognizerAvailable) "उपलब्ध" else "उपलब्ध नहीं",
                    ok = liveRecognizerAvailable,
                    hint = if (!liveRecognizerAvailable) "Google ऐप अपडेट करें या वॉइस पॉपअप बैकअप इस्तेमाल करें" else null
                )
            )
            add(
                DiagnosticItem(
                    title = "Google वॉइस पॉपअप बैकअप",
                    status = if (voiceDialogAvailable) "उपलब्ध" else "उपलब्ध नहीं",
                    ok = voiceDialogAvailable,
                    hint = if (!voiceDialogAvailable) "Google app / Speech Services install करें" else null
                )
            )
            add(
                DiagnosticItem(
                    title = "आवाज़ में बोलना (TTS)",
                    status = ttsStatus,
                    ok = ttsReady,
                    hint = if (!ttsReady) "Settings > Text-to-speech में Google Speech Services चुनें" else null
                )
            )
            add(
                DiagnosticItem(
                    title = "इंटरनेट कनेक्शन",
                    status = if (internetConnected) "जुड़ा है" else "ऑफ़लाइन",
                    ok = internetConnected,
                    hint = if (!internetConnected) "ऑफ़लाइन एनालाइज़र फिर भी काम करेगा" else null
                )
            )
            add(
                DiagnosticItem(
                    title = "Gemini AI Key",
                    status = if (hasGeminiKey) "सेट है" else "सेट नहीं",
                    ok = hasGeminiKey,
                    hint = if (!hasGeminiKey) "Google AI Studio से फ़्री Key लेकर ऊपर सेव करें" else null
                )
            )
            if (!lastCrash.isNullOrBlank()) {
                add(
                    DiagnosticItem(
                        title = "पिछला क्रैश लॉग",
                        status = "मिला",
                        ok = false,
                        hint = lastCrash.lines().take(5).joinToString(" | ")
                    )
                )
            }
        }
    }

    private fun isNetworkAvailable(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)
}
