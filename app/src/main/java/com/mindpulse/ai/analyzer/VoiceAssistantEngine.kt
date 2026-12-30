package com.mindpulse.ai.analyzer

import com.mindpulse.ai.model.PsychologyReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AssistantReply(
    val text: String,
    val interactionId: String? = null,
    val fromGemini: Boolean = false
)

/**
 * Conversational Voice AI engine for MindPulse AI.
 * - With Gemini API key: uses multi-turn Interactions API (`v1beta/interactions`, `gemini-helium`,
 *   `previous_interaction_id`) to answer ANY question the user speaks — AND automatically knows
 *   the latest analyzed conversation report for instant psychology coaching.
 * - Without API key (or offline): answers questions about the latest analyzed conversation,
 *   greetings, time/date, and app guidance seamlessly without internet.
 */
object VoiceAssistantEngine {

    private const val ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/interactions"
    const val MODEL_NAME = "gemini-helium"

    private const val SYSTEM_INSTRUCTION = """
आप 'MindPulse AI' हैं — एक स्मार्ट, दोस्ताना, समझदार और भरोसेमंद हिंदी/Hinglish वॉइस असिस्टेंट।
यूज़र आपसे बोलकर कोई भी सवाल पूछ सकता है: सामान्य ज्ञान, रोज़मर्रा के काम, सलाह, करियर, रिश्ते, बिज़नेस, या फिर अभी-अभी विश्लेषित की गई बातचीत/व्यक्ति की साइकोलॉजी।

बोलने के नियम (Voice-first rules):
- जवाब हमेशा प्राकृतिक, सरल और बोलचाल की हिंदी में दें (अगर यूज़र अंग्रेज़ी में पूछे तो अंग्रेज़ी में दें)।
- जवाब छोटा, स्पष्ट और सीधे काम का रखें (लगभग 2 से 5 वाक्य), ताकि TTS आवाज़ में सुनने में अच्छा लगे।
- Markdown चिह्न (*, **, #, `) बिल्कुल न लिखें — साफ़ सामान्य वाक्य लिखें।
- यदि सवाल किसी व्यक्ति की मानसिकता से जुड़ा हो, तो उपलब्ध बातचीत के संकेतों को संतुलित और व्यावहारिक तरीके से समझाएँ (100% निश्चित मन-पठन का दावा न करें)।
"""

    suspend fun askGemini(
        apiKey: String,
        question: String,
        latestReport: PsychologyReport?,
        previousInteractionId: String?
    ): Result<AssistantReply> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiKey.isNotBlank()) { "Gemini API Key सेट नहीं है।" }
            require(question.isNotBlank()) { "खाली सवाल।" }

            // Attach the latest analyzed report context on the first turn so follow-up questions feel effortless.
            val promptInput = if (previousInteractionId.isNullOrBlank() && latestReport != null) {
                buildString {
                    append("संदर्भ — यूज़र की नवीनतम विश्लेषित बातचीत:\n")
                    append("मानसिकता: ${latestReport.mentalityArchetype} (${latestReport.mentalitySummary})\n")
                    append("अभी की सोच: ${latestReport.currentMindset}\n")
                    append("चाहता है: ${latestReport.wantsToDo.joinToString("; ")}\n")
                    append("नहीं चाहता/डर: ${latestReport.doesNotWantToDo.joinToString("; ")}\n")
                    append("टोन: ${latestReport.communication.primaryTone}\n")
                    append("बातचीत: \"${latestReport.transcript.take(600)}\"\n\n")
                    append("यूज़र का सवाल: $question")
                }
            } else {
                question
            }

            val payload = JSONObject().apply {
                put("model", MODEL_NAME)
                put("system_instruction", SYSTEM_INSTRUCTION)
                put("store", true)
                put("input", promptInput)
                if (!previousInteractionId.isNullOrBlank()) {
                    put("previous_interaction_id", previousInteractionId)
                }
            }

            val responseJson = postJson(apiKey.trim(), payload.toString())
            val replyText = extractOutputText(responseJson)?.trim()
                ?: error("AI से उत्तर नहीं मिल सका।")
            val newId = responseJson.optString("id").takeIf { it.isNotBlank() }

            AssistantReply(
                text = cleanForDisplayAndSpeech(replyText),
                interactionId = newId,
                fromGemini = true
            )
        }
    }

    fun answerOffline(
        rawQuestion: String,
        latestReport: PsychologyReport?,
        nowMs: Long = System.currentTimeMillis()
    ): AssistantReply {
        val q = rawQuestion.trim().lowercase()

        // Greetings
        if (matchesAny(q, listOf("नमस्ते", "नमस्कार", "हेलो", "हाय", "hello", "hi ", "hey", "सुप्रभात", "गुड मॉर्निंग"))) {
            val extra = if (latestReport != null) {
                " आपकी पिछली बातचीत '${latestReport.mentalityArchetype}' मेरे पास है — उसके बारे में कुछ भी पूछ सकते हैं।"
            } else {
                " मुझसे कुछ भी पूछें या 'सुनें' टैब में किसी की बातचीत रिकॉर्ड करें।"
            }
            return AssistantReply("नमस्ते! मैं MindPulse AI हूँ।$extra", fromGemini = false)
        }

        // Identity / Help
        if (matchesAny(q, listOf("तुम कौन", "क्या कर सकते", "who are you", "help", "मदद", "फीचर"))) {
            return AssistantReply(
                "मैं MindPulse AI हूँ, आपका वॉइस असिस्टेंट। मैं आपकी आवाज़ सुनकर बातचीत का विश्लेषण समझा सकता हूँ, जवाब देने के सुझाव दे सकता हूँ, और Settings में Gemini API Key जोड़ने पर दुनिया के किसी भी सवाल का लाइव जवाब बोलकर दे सकता हूँ।",
                fromGemini = false
            )
        }

        // Time / Date
        if (matchesAny(q, listOf("समय", "कितने बजे", "टाइम", "what time", "time is it"))) {
            val timeStr = SimpleDateFormat("hh:mm a", Locale("hi", "IN")).format(Date(nowMs))
            return AssistantReply("अभी समय हुआ है $timeStr।", fromGemini = false)
        }
        if (matchesAny(q, listOf("तारीख", "आज कौन", "डेट", "date", "today"))) {
            val dateStr = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("hi", "IN")).format(Date(nowMs))
            return AssistantReply("आज है $dateStr।", fromGemini = false)
        }

        // Thanks
        if (matchesAny(q, listOf("धन्यवाद", "शुक्रिया", "थैंक", "thank"))) {
            return AssistantReply("आपका स्वागत है! जब भी कोई और सवाल हो, बस बोलकर पूछ लीजिए।", fromGemini = false)
        }

        // Report-specific questions
        if (latestReport != null) {
            if (matchesAny(q, listOf("नहीं चाहता", "बच", "डर", "रिस्क", "मना", "avoid", "fear", "refuse", "hesitat"))) {
                val listText = latestReport.doesNotWantToDo.take(2).joinToString(" और ")
                return AssistantReply("बातचीत के संकेतों के हिसाब से यह व्यक्ति इससे बचना चाहता है: $listText।", fromGemini = false)
            }
            if (matchesAny(q, listOf("चाहता", "चाहती", "इरादा", "मकसद", "प्लान", "want", "goal", "intent"))) {
                val listText = latestReport.wantsToDo.take(2).joinToString(" और ")
                return AssistantReply("कही गई बातों के मुताबिक यह व्यक्ति यह करना चाहता है: $listText।", fromGemini = false)
            }
            if (matchesAny(q, listOf("जवाब", "रिप्लाई", "क्या बोलूँ", "कैसे बात", "सलाह", "tip", "reply", "respond", "advice"))) {
                val tips = latestReport.suggestedResponses.take(2).joinToString(" ")
                return AssistantReply("मेरा सुझाव है: $tips", fromGemini = false)
            }
            if (matchesAny(q, listOf("सवाल", "पूछूँ", "पूछना", "question", "ask"))) {
                val qs = latestReport.followUpQuestions.take(2).joinToString(" या ")
                return AssistantReply("आप ये स्मार्ट सवाल पूछ सकते हैं: $qs", fromGemini = false)
            }
            if (matchesAny(q, listOf("अनकह", "छुप", "subtext", "सच", "झूठ", "अंदर", "hidden", "truth"))) {
                val cue = latestReport.unspokenCues.firstOrNull()
                    ?: "अभी कोई बड़ा छुपा संकेत नहीं मिला है।"
                return AssistantReply("यह मुख्य अनकहा संकेत दिखा: $cue", fromGemini = false)
            }
            if (matchesAny(q, listOf("टोन", "तरीका", "कैसे बोल", "tone", "style", "voice", "आवाज़"))) {
                return AssistantReply(
                    "उनके बात करने का मुख्य टोन है: ${latestReport.communication.primaryTone}। ${latestReport.communication.speakingStyleNote}",
                    fromGemini = false
                )
            }
            if (matchesAny(q, listOf("मानसिकता", "मेंटालिटी", "सोच", "कैसा", "कैसी", "व्यक्ति", "बंदा", "mentality", "mindset", "think"))) {
                return AssistantReply(
                    "इस व्यक्ति की संभावित मानसिकता '${latestReport.mentalityArchetype}' लग रही है। ${latestReport.mentalitySummary} अभी का मूड: ${latestReport.currentMindset}",
                    fromGemini = false
                )
            }
            if (matchesAny(q, listOf("स्कोर", "तनाव", "गुस्सा", "विश्वास", "उत्साह", "emotion", "stress", "angry", "confidence"))) {
                val scores = latestReport.emotionalSignals.take(4).joinToString(", ") { "${it.labelHi} ${it.score} प्रतिशत" }
                return AssistantReply("भावनात्मक संकेत इस प्रकार हैं: $scores।", fromGemini = false)
            }
        }

        // General offline guidance when Gemini API key is not configured
        return if (latestReport != null) {
            AssistantReply(
                "ऑफ़लाइन मोड में मैं आपकी पिछली रिपोर्ट पर सवालों के जवाब दे सकता हूँ — जैसे पूछें 'ये क्या चाहता है?', 'इसकी मानसिकता कैसी है?', या 'मैं क्या जवाब दूँ?'। किसी भी सामान्य सवाल का जवाब पाने के लिए सेटिंग्स में Gemini API Key जोड़ें।",
                fromGemini = false
            )
        } else {
            AssistantReply(
                "अभी मेरे पास कोई विश्लेषित बातचीत नहीं है और Gemini API Key भी सेट नहीं है। हर सवाल का स्मार्ट जवाब सुनने के लिए सेटिंग्स में Gemini API Key जोड़ें, या पहले 'सुनें' टैब में कोई बातचीत रिकॉर्ड करें।",
                fromGemini = false
            )
        }
    }

    private fun matchesAny(text: String, keywords: List<String>): Boolean {
        return keywords.any { text.contains(it) }
    }

    private fun cleanForDisplayAndSpeech(raw: String): String =
        raw.replace(Regex("[*`#]+"), "").trim()

    private fun postJson(apiKey: String, body: String): JSONObject {
        val url = URL(ENDPOINT)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 45_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("x-goog-api-key", apiKey)
        }
        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body)
                writer.flush()
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val rawResponse = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } }.orEmpty()
            if (code !in 200..299) {
                val errMsg = runCatching { JSONObject(rawResponse).optJSONObject("error")?.optString("message") }.getOrNull().orEmpty()
                val readable = when {
                    code == 401 || code == 403 -> "API key अमान्य है या अनुमति नहीं है।"
                    code == 429 -> "API सीमा (Rate Limit) पूरी हो गई है।"
                    errMsg.isNotBlank() -> "Gemini त्रुटि ($code): $errMsg"
                    else -> "Gemini API त्रुटि: HTTP $code"
                }
                error(readable)
            }
            return JSONObject(rawResponse)
        } finally {
            conn.disconnect()
        }
    }

    private fun extractOutputText(response: JSONObject): String? {
        val steps = response.optJSONArray("steps") ?: return null
        val collected = StringBuilder()
        for (i in steps.length() - 1 downTo 0) {
            val step = steps.optJSONObject(i) ?: continue
            if (step.optString("type") == "model_output") {
                val contents = step.optJSONArray("content") ?: continue
                for (j in 0 until contents.length()) {
                    val part = contents.optJSONObject(j) ?: continue
                    if (part.optString("type") == "text") {
                        collected.append(part.optString("text"))
                    }
                }
                if (collected.isNotEmpty()) break
            }
        }
        return collected.toString().takeIf { it.isNotBlank() }
    }
}
