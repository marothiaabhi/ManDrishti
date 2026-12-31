package com.mindpulse.ai.analyzer

import com.mindpulse.ai.model.AppLanguage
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
 * - Fully respects the user's selected AppLanguage (Hindi, Hinglish, or English).
 * - With Gemini API key: uses multi-turn Interactions API (`v1beta/interactions`) with
 *   automatic retry without `previous_interaction_id` if a prior session expires.
 * - Offline mode: smart Q&A over the latest analyzed conversation + greetings, time/date & guidance.
 */
object VoiceAssistantEngine {

    private const val ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/interactions"
    const val MODEL_NAME = "gemini-helium"
    private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"

    private fun systemInstruction(appLanguage: AppLanguage): String = """
You are 'MindPulse AI' — a smart, warm, practical voice assistant.
The user can ask anything aloud: general knowledge, daily questions, advice, career, business, relationships, or questions about the latest analyzed conversation/person.

Voice-first rules:
- Always answer strictly in ${appLanguage.aiInstructionName}.
- Keep replies natural, concise, and easy to listen to (2 to 5 crisp sentences).
- Do NOT use markdown symbols (*, **, #, `).
- For psychology questions, present insights as balanced linguistic/vocal cues rather than 100% mind-reading.
""".trimIndent()

    suspend fun askGemini(
        apiKey: String,
        question: String,
        latestReport: PsychologyReport?,
        previousInteractionId: String?,
        appLanguage: AppLanguage = AppLanguage.HINDI,
        model: String = MODEL_NAME
    ): Result<AssistantReply> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiKey.isNotBlank()) { "Gemini API Key missing." }
            require(question.isNotBlank()) { "Empty question." }

            val sys = systemInstruction(appLanguage)
            val chosenModel = model.ifBlank { MODEL_NAME }

            fun buildPrompt(includeContext: Boolean): String {
                return if (includeContext && latestReport != null) {
                    buildString {
                        append("Context — latest analyzed conversation:\n")
                        append("Mentality: ${latestReport.mentalityArchetype} (${latestReport.mentalitySummary})\n")
                        append("Current mindset: ${latestReport.currentMindset}\n")
                        append("Wants: ${latestReport.wantsToDo.joinToString("; ")}\n")
                        append("Avoids/fears: ${latestReport.doesNotWantToDo.joinToString("; ")}\n")
                        append("Do's: ${latestReport.doActions.joinToString("; ")}\n")
                        append("Don'ts: ${latestReport.dontActions.joinToString("; ")}\n")
                        append("Tone: ${latestReport.communication.primaryTone}\n")
                        append("Transcript: \"${latestReport.transcript.take(600)}\"\n\n")
                        append("User question: $question")
                    }
                } else question
            }

            fun execute(useModel: String, prevId: String?): JSONObject {
                val payload = JSONObject().apply {
                    put("model", useModel)
                    put("system_instruction", sys)
                    put("store", true)
                    put("input", buildPrompt(includeContext = prevId.isNullOrBlank()))
                    if (!prevId.isNullOrBlank()) put("previous_interaction_id", prevId)
                }
                return postJson(apiKey.trim(), payload.toString())
            }

            val responseJson = try {
                execute(chosenModel, previousInteractionId)
            } catch (err: Exception) {
                val msg = err.message.orEmpty()
                when {
                    !previousInteractionId.isNullOrBlank() && (msg.contains("400") || msg.contains("404")) -> {
                        // Retry cleanly without expired previous_interaction_id
                        execute(chosenModel, null)
                    }
                    chosenModel != FALLBACK_MODEL && (msg.contains("404") || msg.contains("not found", true)) -> {
                        execute(FALLBACK_MODEL, null)
                    }
                    else -> throw err
                }
            }

            val replyText = extractOutputText(responseJson)?.trim()
                ?: error("Empty reply from AI.")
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
        appLanguage: AppLanguage = AppLanguage.HINDI,
        nowMs: Long = System.currentTimeMillis()
    ): AssistantReply {
        val q = rawQuestion.trim().lowercase()
        val hiLocale = Locale("hi", "IN")
        val enLocale = Locale.US

        fun reply(hi: String, hinglish: String, en: String): AssistantReply = AssistantReply(
            text = when (appLanguage) {
                AppLanguage.HINDI -> hi
                AppLanguage.HINGLISH -> hinglish
                AppLanguage.ENGLISH -> en
            },
            fromGemini = false
        )

        if (matchesAny(q, listOf("नमस्ते", "नमस्कार", "हेलो", "हाय", "hello", "hi", "hey", "सुप्रभात", "good morning"))) {
            return if (latestReport != null) {
                reply(
                    "नमस्ते! मैं MindPulse AI हूँ। आपकी पिछली रिपोर्ट '${latestReport.mentalityArchetype}' मेरे पास है — उसके बारे में कुछ भी पूछ सकते हैं।",
                    "Hello! Main MindPulse AI hoon. Aapki latest report '${latestReport.mentalityArchetype}' ready hai — uske baare mein kuch bhi poochho.",
                    "Hello! I'm MindPulse AI. Your latest report '${latestReport.mentalityArchetype}' is linked — feel free to ask anything about it."
                )
            } else {
                reply(
                    "नमस्ते! मैं MindPulse AI हूँ। मुझसे कुछ भी पूछें या 'सुनें' टैब में किसी की बातचीत रिकॉर्ड करें।",
                    "Hello! Main MindPulse AI hoon. Mujhse kuch bhi poochho ya 'Suno' tab mein koi baat record karo.",
                    "Hello! I'm MindPulse AI. Ask me anything or record a conversation in the Listen tab."
                )
            }
        }

        if (matchesAny(q, listOf("तुम कौन", "क्या कर सकते", "who are you", "what can you do", "help", "मदद", "feature"))) {
            return reply(
                "मैं MindPulse AI हूँ। मैं आपकी आवाज़ सुनकर बातचीत की मानसिकता, क्या करना चाहिए और क्या नहीं, यह समझा सकता हूँ — और Settings में Gemini API Key जोड़ने पर दुनिया के किसी भी सवाल का लाइव जवाब बोलकर दे सकता हूँ।",
                "Main MindPulse AI hoon. Main aapki awaaz sun kar mentality, Do's aur Don'ts samjha sakta hoon — aur Settings mein Gemini API Key daalne par kisi bhi sawal ka live jawab bolkar de sakta hoon.",
                "I'm MindPulse AI. I analyze speech for mindset, Do's & Don'ts, and with your Gemini API Key in Settings I can answer any question aloud."
            )
        }

        if (matchesAny(q, listOf("समय", "कितने बजे", "टाइम", "what time", "time is it", "time"))) {
            val t = SimpleDateFormat("hh:mm a", if (appLanguage == AppLanguage.HINDI) hiLocale else enLocale).format(Date(nowMs))
            return reply("अभी समय हुआ है $t।", "Abhi time hua hai $t.", "The current time is $t.")
        }

        if (matchesAny(q, listOf("तारीख", "आज कौन", "डेट", "date", "today"))) {
            val d = SimpleDateFormat("EEEE, dd MMMM yyyy", if (appLanguage == AppLanguage.HINDI) hiLocale else enLocale).format(Date(nowMs))
            return reply("आज है $d।", "Aaj hai $d.", "Today is $d.")
        }

        if (matchesAny(q, listOf("धन्यवाद", "शुक्रिया", "थैंक", "thank"))) {
            return reply(
                "आपका स्वागत है! जब भी कोई और सवाल हो, बस बोलकर पूछ लीजिए।",
                "Welcome! Jab bhi koi aur sawal ho, bas bolkar poochh lena.",
                "You're welcome! Ask me aloud anytime you need help."
            )
        }

        if (latestReport != null) {
            if (matchesAny(q, listOf("नहीं चाहता", "बच", "डर", "रिस्क", "मना", "avoid", "fear", "refuse", "hesitat", "don't want"))) {
                val t = latestReport.doesNotWantToDo.take(2).joinToString(" / ")
                return reply(
                    "बातचीत के संकेतों के हिसाब से यह व्यक्ति इससे बचना चाहता है: $t।",
                    "Clues ke hisaab se yeh person isse bachna chahta hai: $t.",
                    "Based on speech cues, this person seems to avoid or resist: $t."
                )
            }
            if (matchesAny(q, listOf("चाहता", "चाहती", "इरादा", "मकसद", "प्लान", "want", "goal", "intent"))) {
                val t = latestReport.wantsToDo.take(2).joinToString(" / ")
                return reply(
                    "कही गई बातों के मुताबिक यह व्यक्ति यह करना चाहता है: $t।",
                    "Baat ke hisaab se yeh person yeh karna chahta hai: $t.",
                    "Based on what was said, this person appears to want: $t."
                )
            }
            if (matchesAny(q, listOf("जवाब", "रिप्लाई", "क्या बोलूँ", "कैसे बात", "सलाह", "tip", "reply", "respond", "advice", "do"))) {
                val dos = latestReport.doActions.take(2).joinToString(" • ").ifBlank {
                    latestReport.suggestedResponses.take(2).joinToString(" ")
                }
                return reply(
                    "मेरा सुझाव है: $dos",
                    "Mera suggestion hai: $dos",
                    "Here is what I recommend: $dos"
                )
            }
            if (matchesAny(q, listOf("सवाल", "पूछूँ", "पूछना", "question", "ask"))) {
                val qs = latestReport.followUpQuestions.take(2).joinToString(" / ")
                return reply(
                    "आप ये स्मार्ट सवाल पूछ सकते हैं: $qs",
                    "Aap yeh smart questions poochh sakte ho: $qs",
                    "You can ask these smart follow-up questions: $qs"
                )
            }
            if (matchesAny(q, listOf("अनकह", "छुप", "subtext", "सच", "झूठ", "अंदर", "hidden", "truth", "clue"))) {
                val cue = latestReport.unspokenCues.firstOrNull() ?: "No major hidden cue detected yet."
                return reply("मुख्य अनकहा संकेत: $cue", "Main unspoken clue: $cue", "Key unspoken cue: $cue")
            }
            if (matchesAny(q, listOf("टोन", "तरीका", "कैसे बोल", "tone", "style", "voice", "आवाज़"))) {
                return reply(
                    "उनके बात करने का मुख्य टोन है: ${latestReport.communication.primaryTone}। ${latestReport.communication.speakingStyleNote}",
                    "Unka primary tone hai: ${latestReport.communication.primaryTone}. ${latestReport.communication.speakingStyleNote}",
                    "Their primary tone is: ${latestReport.communication.primaryTone}. ${latestReport.communication.speakingStyleNote}"
                )
            }
            if (matchesAny(q, listOf("मानसिकता", "मेंटालिटी", "सोच", "कैसा", "कैसी", "व्यक्ति", "बंदा", "mentality", "mindset", "think"))) {
                return reply(
                    "संभावित मानसिकता '${latestReport.mentalityArchetype}' लग रही है। ${latestReport.mentalitySummary} अभी का मूड: ${latestReport.currentMindset}",
                    "Possible mentality '${latestReport.mentalityArchetype}' lag rahi hai. ${latestReport.mentalitySummary}",
                    "Estimated mentality: '${latestReport.mentalityArchetype}'. ${latestReport.mentalitySummary}"
                )
            }
            if (matchesAny(q, listOf("स्कोर", "तनाव", "गुस्सा", "विश्वास", "उत्साह", "emotion", "stress", "angry", "confidence"))) {
                val scores = latestReport.emotionalSignals.take(4).joinToString(", ") { "${it.labelHi} ${it.score}%" }
                return reply("भावनात्मक संकेत: $scores।", "Emotional signals: $scores.", "Emotional signals: $scores.")
            }
        }

        return if (latestReport != null) {
            reply(
                "ऑफ़लाइन मोड में आप अपनी रिपोर्ट पर पूछ सकते हैं — जैसे 'ये क्या चाहता है?', 'इसकी मानसिकता कैसी है?', या 'मैं क्या जवाब दूँ?'। किसी भी सामान्य सवाल के लिए सेटिंग्स में Gemini API Key जोड़ें।",
                "Offline mode mein apni report ke baare mein poocho — jaise 'Yeh kya chahta hai?' ya 'Main kya reply doon?'. Kisi bhi general sawal ke liye Settings mein Gemini Key add karo.",
                "In offline mode, ask about your report — like 'What does this person want?' or 'How should I reply?'. Add a Gemini API Key in Settings for open-world Q&A."
            )
        } else {
            reply(
                "अभी कोई विश्लेषित बातचीत नहीं है और Gemini API Key भी सेट नहीं है। सेटिंग्स में Key जोड़ें या पहले 'सुनें' टैब में कोई बातचीत रिकॉर्ड करें।",
                "Abhi koi report nahi hai aur Gemini Key bhi set nahi hai. Settings mein Key add karo ya pehle 'Suno' tab mein baat record karo.",
                "No analyzed report yet and no Gemini API Key configured. Add your key in Settings or record a conversation in the Listen tab first."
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
                    code == 401 || code == 403 -> "API key invalid or unauthorized ($code)."
                    code == 429 -> "Rate limit reached (429). Please wait and retry."
                    errMsg.isNotBlank() -> "Gemini error ($code): $errMsg"
                    else -> "Gemini API error: HTTP $code"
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
