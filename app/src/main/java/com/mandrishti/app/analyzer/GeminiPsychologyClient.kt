package com.mandrishti.app.analyzer

import com.mandrishti.app.model.AnalysisEngine
import com.mandrishti.app.model.CommunicationMetrics
import com.mandrishti.app.model.PsychologyReport
import com.mandrishti.app.model.SignalScore
import com.mandrishti.app.model.ThinkingProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Calls the Gemini Interactions API (`v1beta/interactions`) with `gemini-helium`
 * and structured JSON output to perform deep conversational psychology analysis in Hindi.
 */
object GeminiPsychologyClient {

    private const val ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/interactions"
    const val MODEL_NAME = "gemini-helium"

    private const val SYSTEM_INSTRUCTION = """
आप एक संवेदनशील, निष्पक्ष और विशेषज्ञ भाषा-मनोविज्ञान विश्लेषक (Psycholinguistic Analyst) हैं।
आपका काम किसी व्यक्ति द्वारा कही गई बातों (हिंदी, Hinglish या अंग्रेज़ी) का विश्लेषण करके सरल, साफ़ और व्यावहारिक हिंदी में बताना है:
1. व्यक्ति की संभावित मानसिकता (Mentality Archetype & Summary)
2. वह अभी क्या सोच रहा है (Current Mindset)
3. उसकी बातों के हिसाब से वह क्या करना चाहता है (Wants / Positive Intents)
4. वह क्या नहीं करना चाहता या किस चीज़ से बच रहा है (Avoids / Resistance / Boundaries)
5. उसका बात करने का तरीका (Communication Style: tone, directness, politeness, certainty)
6. उसका सोचने का तरीका (Thinking Style: logical vs emotional, time focus, self vs other focus, risk appetite)
7. अनकहे संकेत / Subtext जो शब्दों के बीच दिख रहे हों
8. सामने वाले को प्रभावी ढंग से जवाब देने के व्यावहारिक सुझाव और पूछने लायक स्मार्ट सवाल।

महत्वपूर्ण नियम:
- किसी के मन की 100% निश्चित भविष्यवाणी का दावा न करें; हमेशा भाषाई संकेतों व अनुमान के रूप में संतुलित भाषा लिखें।
- केवल वास्तविक कही गई बातों के आधार पर निष्कर्ष निकालें।
- सारा टेक्स्ट साफ़ और प्राकृतिक हिंदी में दें (जहाँ उपयोगी हो वहाँ कोष्ठक में अंग्रेज़ी शब्द रख सकते हैं)।
"""

    suspend fun analyze(
        apiKey: String,
        transcript: String,
        language: String,
        wordsPerMinute: Int? = null
    ): Result<PsychologyReport> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiKey.isNotBlank()) { "Gemini API key सेट नहीं है।" }
            require(transcript.isNotBlank()) { "विश्लेषण के लिए कोई बातचीत उपलब्ध नहीं है।" }

            val paceContext = if (wordsPerMinute != null && wordsPerMinute > 0) {
                "\nबोलने की औसत गति: लगभग $wordsPerMinute शब्द प्रति मिनट।"
            } else {
                ""
            }

            val payload = JSONObject().apply {
                put("model", MODEL_NAME)
                put("system_instruction", SYSTEM_INSTRUCTION)
                put("store", false)
                put(
                    "input",
                    "नीचे दी गई बातचीत का गहन भाषाई और मनोवैज्ञानिक विश्लेषण करें (भाषा कोड: $language):$paceContext\n\n\"\"\"\n$transcript\n\"\"\""
                )
                put("response_format", buildResponseFormatSchema())
            }

            val responseJson = postJson(apiKey.trim(), payload.toString())
            val jsonText = extractOutputText(responseJson)
                ?: error("Gemini से वैध विश्लेषण टेक्स्ट नहीं मिला।")

            parseReport(
                jsonText = jsonText,
                transcript = transcript,
                language = language,
                wordsPerMinute = wordsPerMinute
            )
        }
    }

    suspend fun verifyApiKey(apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiKey.isNotBlank()) { "कृपया पहले API key दर्ज करें।" }
            val payload = JSONObject().apply {
                put("model", MODEL_NAME)
                put("store", false)
                put("input", "Reply with only the single word: OK")
            }
            val responseJson = postJson(apiKey.trim(), payload.toString())
            val text = extractOutputText(responseJson).orEmpty().trim()
            if (text.isBlank()) error("खाली उत्तर मिला।")
            "कनेक्शन सफल ($MODEL_NAME)"
        }
    }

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
            val rawResponse = if (stream != null) {
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            } else {
                ""
            }

            if (code !in 200..299) {
                val errMsg = runCatching {
                    JSONObject(rawResponse).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty()
                val readable = when {
                    code == 400 -> "अमान्य अनुरोध ($errMsg)"
                    code == 401 || code == 403 -> "API key अमान्य है या अनुमति नहीं है।"
                    code == 429 -> "API सीमा (Rate Limit) पूरी हो गई है; थोड़ी देर बाद प्रयास करें।"
                    errMsg.isNotBlank() -> "सर्वर त्रुटि ($code): $errMsg"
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

    private fun parseReport(
        jsonText: String,
        transcript: String,
        language: String,
        wordsPerMinute: Int?
    ): PsychologyReport {
        val cleaned = jsonText
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val obj = JSONObject(cleaned)
        val comm = obj.optJSONObject("communication") ?: JSONObject()
        val think = obj.optJSONObject("thinking") ?: JSONObject()
        val sigArr = obj.optJSONArray("emotional_signals") ?: JSONArray()

        val signals = buildList {
            for (i in 0 until sigArr.length()) {
                val s = sigArr.optJSONObject(i) ?: continue
                add(
                    SignalScore(
                        labelHi = s.optString("label_hi", "संकेत"),
                        labelEn = s.optString("label_en", "Signal"),
                        score = s.optInt("score", 50).coerceIn(0, 100)
                    )
                )
            }
        }

        val words = transcript.trim().split(Regex("\\s+")).count { it.isNotBlank() }

        return PsychologyReport(
            transcript = transcript.trim(),
            language = language,
            engine = AnalysisEngine.GEMINI_AI,
            wordCount = words,
            confidenceNote = obj.optString(
                "confidence_note",
                "उच्च (Gemini AI भाषा-मनोविज्ञान विश्लेषण पर आधारित अनुमान)"
            ),
            mentalityArchetype = obj.optString("mentality_archetype", "विश्लेषित मानसिकता"),
            mentalitySummary = obj.optString("mentality_summary", ""),
            currentMindset = obj.optString("current_mindset", ""),
            wantsToDo = obj.optStringList("wants_to_do"),
            doesNotWantToDo = obj.optStringList("does_not_want_to_do"),
            emotionalSignals = signals,
            communication = CommunicationMetrics(
                primaryTone = comm.optString("primary_tone", "सामान्य"),
                directness = comm.optInt("directness", 50).coerceIn(0, 100),
                politeness = comm.optInt("politeness", 50).coerceIn(0, 100),
                certainty = comm.optInt("certainty", 50).coerceIn(0, 100),
                speakingStyleNote = comm.optString("speaking_style_note", ""),
                wordsPerMinute = wordsPerMinute
            ),
            thinking = ThinkingProfile(
                logicalVsEmotional = think.optString("logical_vs_emotional", "संतुलित"),
                focusOrientation = think.optString("focus_orientation", "वर्तमान-केंद्रित"),
                selfVsOtherFocus = think.optString("self_vs_other_focus", "संतुलित"),
                riskAppetite = think.optString("risk_appetite", "संतुलित"),
                summary = think.optString("summary", "")
            ),
            unspokenCues = obj.optStringList("unspoken_cues"),
            suggestedResponses = obj.optStringList("suggested_responses"),
            followUpQuestions = obj.optStringList("follow_up_questions")
        )
    }

    private fun JSONObject.optStringList(key: String): List<String> {
        val arr = optJSONArray(key) ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }

    private fun buildResponseFormatSchema(): JSONObject {
        fun strProp(desc: String) = JSONObject().put("type", "string").put("description", desc)
        fun intProp(desc: String) = JSONObject().put("type", "integer").put("description", desc)
        fun arrStrProp(desc: String) = JSONObject()
            .put("type", "array")
            .put("items", JSONObject().put("type", "string"))
            .put("description", desc)

        val signalItem = JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("label_hi", strProp("Hindi label like विश्वास, उत्साह, हिचकिचाहट, चिंता, नाराज़गी, सकारात्मकता"))
                put("label_en", strProp("Short English label"))
                put("score", intProp("Estimated intensity from 0 to 100"))
            })
            put("required", JSONArray(listOf("label_hi", "label_en", "score")))
        }

        val schema = JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("confidence_note", strProp("Honest confidence estimate in Hindi based on transcript length and clarity"))
                put("mentality_archetype", strProp("Short 2-5 word Hindi title for the person's apparent mentality"))
                put("mentality_summary", strProp("2-3 sentences in Hindi explaining how they view the situation"))
                put("current_mindset", strProp("1-2 sentences in Hindi explaining what they appear to be thinking right now"))
                put("wants_to_do", arrStrProp("2-5 specific things the speaker seems to want to do"))
                put("does_not_want_to_do", arrStrProp("1-5 specific things the speaker wants to avoid, resists, or refuses"))
                put("emotional_signals", JSONObject().apply {
                    put("type", "array")
                    put("items", signalItem)
                    put("description", "6 emotional signal scores: Confidence, Positivity, Excitement, Hesitation, Anxiety, Frustration")
                })
                put("communication", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("primary_tone", strProp("Tone in Hindi with English label in parentheses"))
                        put("directness", intProp("0 to 100"))
                        put("politeness", intProp("0 to 100"))
                        put("certainty", intProp("0 to 100"))
                        put("speaking_style_note", strProp("1-2 Hindi sentences describing speaking style"))
                    })
                    put("required", JSONArray(listOf("primary_tone", "directness", "politeness", "certainty", "speaking_style_note")))
                })
                put("thinking", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("logical_vs_emotional", strProp("Thinking style balance in Hindi"))
                        put("focus_orientation", strProp("Past / Present / Future focus in Hindi"))
                        put("self_vs_other_focus", strProp("Self / We / Other focus in Hindi"))
                        put("risk_appetite", strProp("Risk attitude in Hindi"))
                        put("summary", strProp("1-2 Hindi sentences summarizing their thinking pattern"))
                    })
                    put("required", JSONArray(listOf("logical_vs_emotional", "focus_orientation", "self_vs_other_focus", "risk_appetite", "summary")))
                })
                put("unspoken_cues", arrStrProp("2-4 subtle subtext cues observed between the lines"))
                put("suggested_responses", arrStrProp("2-3 practical Hindi tips on how to respond effectively"))
                put("follow_up_questions", arrStrProp("2-3 smart Hindi follow-up questions to ask"))
            })
            put(
                "required",
                JSONArray(
                    listOf(
                        "confidence_note",
                        "mentality_archetype",
                        "mentality_summary",
                        "current_mindset",
                        "wants_to_do",
                        "does_not_want_to_do",
                        "emotional_signals",
                        "communication",
                        "thinking",
                        "unspoken_cues",
                        "suggested_responses",
                        "follow_up_questions"
                    )
                )
            )
        }

        return JSONObject().apply {
            put("type", "text")
            put("mime_type", "application/json")
            put("schema", schema)
        }
    }
}
