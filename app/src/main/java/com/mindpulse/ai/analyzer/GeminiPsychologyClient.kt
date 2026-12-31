package com.mindpulse.ai.analyzer

import com.mindpulse.ai.model.AnalysisEngine
import com.mindpulse.ai.model.AppLanguage
import com.mindpulse.ai.model.CommunicationMetrics
import com.mindpulse.ai.model.PsychologyReport
import com.mindpulse.ai.model.SignalScore
import com.mindpulse.ai.model.SpeakerInsight
import com.mindpulse.ai.model.ThinkingProfile
import com.mindpulse.ai.model.VoiceToneAnalysis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64

/**
 * Calls the Gemini Interactions API (`v1beta/interactions`) with `gemini-helium`
 * for structured Hindi psychology analysis — supporting BOTH text transcripts AND
 * direct audio emotion / vocal tone / multi-speaker diarization analysis.
 */
object GeminiPsychologyClient {

    private const val ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/interactions"
    const val MODEL_NAME = "gemini-helium"
    private const val MAX_INLINE_AUDIO_BYTES = 14L * 1024L * 1024L

    private const val TEXT_SYSTEM_INSTRUCTION = """
आप एक संवेदनशील, निष्पक्ष और विशेषज्ञ भाषा-मनोविज्ञान विश्लेषक (Psycholinguistic Analyst) हैं।
आपका काम किसी व्यक्ति द्वारा कही गई बातों (हिंदी, Hinglish या अंग्रेज़ी) का विश्लेषण करके सरल, साफ़ और व्यावहारिक हिंदी में बताना है:
1. संभावित मानसिकता (Mentality Archetype & Summary)
2. अभी क्या सोच रहा है (Current Mindset)
3. क्या करना चाहता है (Wants / Positive Intents)
4. क्या नहीं करना चाहता / हिचकिचाहट (Avoids / Resistance / Boundaries)
5. बात करने का तरीका (Communication Style) और सोचने का तरीका (Thinking Style)
6. यदि बातचीत में 2 या अधिक वक्ता दिखें (जैसे वक्ता A/B, Speaker A/B, अलग-अलग संवाद), तो हर वक्ता का अलग-अलग विश्लेषण (speakers array में)।
7. अनकहे संकेत (Subtext), जवाब देने के सुझाव और पूछने लायक स्मार्ट सवाल।

महत्वपूर्ण नियम:
- 100% निश्चित मन-पठन का दावा न करें; भाषाई संकेतों व अनुमान के रूप में संतुलित भाषा लिखें।
- सारा टेक्स्ट साफ़ और प्राकृतिक हिंदी में दें।
"""

    private const val AUDIO_SYSTEM_INSTRUCTION = """
आप एक विशेषज्ञ आवाज़, स्वर-विज्ञान और मनोविज्ञान विश्लेषक (Vocal Emotion & Psycholinguistic Analyst) हैं।
आपको एक ऑडियो रिकॉर्डिंग दी जा रही है। इसे ध्यान से सुनकर:
1. पहले पूरी बातचीत का सटीक हिंदी/Hinglish ट्रांसक्रिप्ट (transcript) तैयार करें। यदि 1 से अधिक व्यक्ति बोल रहे हों तो 'वक्ता A:', 'वक्ता B:' लेबल लगाएँ।
2. आवाज़ के वास्तविक स्वर, पिच, ऊर्जा, बोलने की गति, विराम (pauses/hesitation), गर्मजोशी, तनाव या व्यंग्य (sarcasm) का विश्लेषण करें (voice_tone object में)।
3. यदि शब्द सकारात्मक हों लेकिन आवाज़ में हिचकिचाहट या तनाव हो, तो इसे साफ़ तौर पर emotional_match में लिखें।
4. यदि 2 या अधिक वक्ता सुनाई दें, तो speakers array में हर वक्ता का अलग-अलग मानसिकता, टोन, % बोलने का हिस्सा, इच्छा और बचाव विश्लेषण दें।
5. बाकी सभी मनोविज्ञान फ़ील्ड्स (mentality, wants, avoids, emotional_signals, communication, thinking, unspoken_cues, suggested_responses, follow_up_questions) सरल और प्राकृतिक हिंदी में भरें।
6. 100% निश्चित मन-पठन का दावा न करें; ध्वनि व भाषाई संकेतों पर आधारित अनुमान के रूप में प्रस्तुत करें।
"""

    suspend fun analyze(
        apiKey: String,
        transcript: String,
        language: String,
        appLanguage: AppLanguage = AppLanguage.HINDI,
        model: String = MODEL_NAME,
        wordsPerMinute: Int? = null,
        multiSpeakerHint: Boolean = false
    ): Result<PsychologyReport> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiKey.isNotBlank()) { "Gemini API key is missing." }
            require(transcript.isNotBlank()) { "No conversation text to analyze." }

            val paceContext = if (wordsPerMinute != null && wordsPerMinute > 0) {
                "\nAverage speaking pace: ~$wordsPerMinute words/min."
            } else ""

            val speakerNote = if (multiSpeakerHint) {
                "\nMultiple speakers present — populate the speakers array for each distinct speaker."
            } else ""

            val langRule = "\nIMPORTANT: Write ALL output text fields strictly in ${appLanguage.aiInstructionName}."

            val payload = JSONObject().apply {
                put("model", model.ifBlank { MODEL_NAME })
                put("system_instruction", TEXT_SYSTEM_INSTRUCTION + langRule)
                put("store", false)
                put(
                    "input",
                    "Analyze this conversation (speech language: $language):$paceContext$speakerNote\n\n\"\"\"\n$transcript\n\"\"\""
                )
                put("response_format", buildResponseFormatSchema(includeAudioFields = false))
            }

            val responseJson = postJsonWithFallback(apiKey.trim(), payload, readTimeoutMs = 45_000)
            val jsonText = extractOutputText(responseJson)
                ?: error("Gemini returned an empty analysis.")

            parseReport(
                jsonText = jsonText,
                fallbackTranscript = transcript,
                language = language,
                engine = AnalysisEngine.GEMINI_AI,
                wordsPerMinute = wordsPerMinute
            )
        }
    }

    suspend fun analyzeAudio(
        apiKey: String,
        audioFile: File,
        mimeType: String = "audio/mp4",
        language: String,
        appLanguage: AppLanguage = AppLanguage.HINDI,
        model: String = MODEL_NAME,
        multiSpeakerHint: Boolean = false
    ): Result<PsychologyReport> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiKey.isNotBlank()) { "Add your Gemini API Key in Settings for Audio Tone AI." }
            require(audioFile.exists() && audioFile.length() > 1_000L) {
                "Recording is too short — please speak for at least 2–3 seconds."
            }
            require(audioFile.length() <= MAX_INLINE_AUDIO_BYTES) {
                "Audio file exceeds 14 MB inline limit."
            }

            val base64Audio = Base64.getEncoder().encodeToString(audioFile.readBytes())
            val speakerNote = if (multiSpeakerHint) {
                "There may be 2+ speakers — label each distinct voice (Speaker A, Speaker B, etc.) and populate the speakers array."
            } else {
                "Separate speakers if more than one voice is audible; otherwise analyze the main speaker."
            }
            val langRule = "\nIMPORTANT: Write ALL analysis text fields strictly in ${appLanguage.aiInstructionName} (keep transcript in original spoken language)."

            val inputArray = JSONArray().apply {
                put(JSONObject().apply {
                    put("type", "audio")
                    put("mime_type", mimeType)
                    put("data", base64Audio)
                })
                put(JSONObject().apply {
                    put("type", "text")
                    put(
                        "text",
                        "Transcribe this audio and provide full vocal emotion (pitch, energy, pauses, tension) and psychological analysis. Speech language hint: $language. $speakerNote"
                    )
                })
            }

            val payload = JSONObject().apply {
                put("model", model.ifBlank { MODEL_NAME })
                put("system_instruction", AUDIO_SYSTEM_INSTRUCTION + langRule)
                put("store", false)
                put("input", inputArray)
                put("response_format", buildResponseFormatSchema(includeAudioFields = true))
            }

            val responseJson = postJsonWithFallback(apiKey.trim(), payload, readTimeoutMs = 90_000)
            val jsonText = extractOutputText(responseJson)
                ?: error("Gemini audio analysis returned an empty response.")

            parseReport(
                jsonText = jsonText,
                fallbackTranscript = "(Audio recording analysis)",
                language = language,
                engine = AnalysisEngine.GEMINI_AUDIO,
                wordsPerMinute = null
            )
        }
    }

    suspend fun verifyApiKey(apiKey: String, model: String = MODEL_NAME): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiKey.isNotBlank()) { "Please enter your API key first." }
            val chosen = model.ifBlank { MODEL_NAME }
            val payload = JSONObject().apply {
                put("model", chosen)
                put("store", false)
                put("input", "Reply with only the single word: OK")
            }
            val responseJson = postJsonWithFallback(apiKey.trim(), payload, readTimeoutMs = 25_000)
            val text = extractOutputText(responseJson).orEmpty().trim()
            if (text.isBlank()) error("Received empty response.")
            val usedModel = responseJson.optString("model").ifBlank { chosen }
            "Connected ($usedModel)"
        }
    }

    private fun postJsonWithFallback(apiKey: String, payload: JSONObject, readTimeoutMs: Int): JSONObject {
        return try {
            postJson(apiKey, payload.toString(), readTimeoutMs)
        } catch (err: Exception) {
            val msg = err.message.orEmpty()
            val primary = payload.optString("model")
            val shouldFallback = primary != FALLBACK_MODEL && (
                msg.contains("404") ||
                    msg.contains("not found", ignoreCase = true) ||
                    msg.contains("not supported", ignoreCase = true)
                )
            if (shouldFallback) {
                val retry = JSONObject(payload.toString()).put("model", FALLBACK_MODEL)
                postJson(apiKey, retry.toString(), readTimeoutMs)
            } else {
                throw err
            }
        }
    }

    private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"

    private fun postJson(apiKey: String, body: String, readTimeoutMs: Int = 45_000): JSONObject {
        val url = URL(ENDPOINT)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = readTimeoutMs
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
            } else ""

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
        fallbackTranscript: String,
        language: String,
        engine: AnalysisEngine,
        wordsPerMinute: Int?
    ): PsychologyReport {
        val cleaned = jsonText
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val obj = JSONObject(cleaned)
        val transcript = obj.optString("transcript").trim().ifBlank { fallbackTranscript.trim() }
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

        val voiceTone = obj.optJSONObject("voice_tone")?.let { vt ->
            val summary = vt.optString("voice_summary").trim()
            if (summary.isNotEmpty() || vt.optString("vocal_energy").isNotBlank()) {
                VoiceToneAnalysis(
                    vocalEnergy = vt.optString("vocal_energy", "मध्यम"),
                    speechPace = vt.optString("speech_pace", "सामान्य"),
                    pausePattern = vt.optString("pause_pattern", "सामान्य विराम"),
                    emotionalMatch = vt.optString("emotional_match", "शब्द और स्वर सामान्य रूप से मेल खाते हैं"),
                    voiceSummary = summary
                )
            } else null
        }

        val spArr = obj.optJSONArray("speakers") ?: JSONArray()
        val speakers = buildList {
            for (i in 0 until spArr.length()) {
                val sp = spArr.optJSONObject(i) ?: continue
                val label = sp.optString("speaker_label").trim()
                if (label.isNotEmpty()) {
                    add(
                        SpeakerInsight(
                            speakerLabel = label,
                            roleGuess = sp.optString("role_guess", "वक्ता"),
                            speakingSharePct = sp.optInt("speaking_share_pct", 50).coerceIn(0, 100),
                            primaryTone = sp.optString("primary_tone", "सामान्य"),
                            mentalitySummary = sp.optString("mentality_summary", ""),
                            wantsToDo = sp.optStringList("wants_to_do"),
                            doesNotWantToDo = sp.optStringList("does_not_want_to_do")
                        )
                    )
                }
            }
        }

        val words = transcript.trim().split(Regex("\\s+")).count { it.isNotBlank() }

        return PsychologyReport(
            transcript = transcript,
            language = language,
            engine = engine,
            wordCount = words,
            confidenceNote = obj.optString(
                "confidence_note",
                if (engine == AnalysisEngine.GEMINI_AUDIO)
                    "उच्च (आवाज़ के स्वर + शब्दों दोनों के विश्लेषण पर आधारित)"
                else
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
            followUpQuestions = obj.optStringList("follow_up_questions"),
            voiceTone = voiceTone,
            speakers = speakers,
            doActions = obj.optStringList("do_actions"),
            dontActions = obj.optStringList("dont_actions"),
            commitmentScore = obj.optInt("commitment_score", 55).coerceIn(0, 100)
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

    private fun buildResponseFormatSchema(includeAudioFields: Boolean): JSONObject {
        fun strProp(desc: String) = JSONObject().put("type", "string").put("description", desc)
        fun intProp(desc: String) = JSONObject().put("type", "integer").put("description", desc)
        fun arrStrProp(desc: String) = JSONObject()
            .put("type", "array")
            .put("items", JSONObject().put("type", "string"))
            .put("description", desc)

        val signalItem = JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("label_hi", strProp("Hindi label"))
                put("label_en", strProp("Short English label"))
                put("score", intProp("Estimated intensity 0..100"))
            })
            put("required", JSONArray(listOf("label_hi", "label_en", "score")))
        }

        val speakerItem = JSONObject().apply {
            put("type", "object")
            put("properties", JSONObject().apply {
                put("speaker_label", strProp("Speaker name/label like वक्ता A or वक्ता B"))
                put("role_guess", strProp("Apparent conversational role in Hindi"))
                put("speaking_share_pct", intProp("Estimated percentage of talk time 0..100"))
                put("primary_tone", strProp("Speaker's tone in Hindi"))
                put("mentality_summary", strProp("1-2 sentences in Hindi on this speaker's mindset"))
                put("wants_to_do", arrStrProp("What this speaker wants"))
                put("does_not_want_to_do", arrStrProp("What this speaker resists/avoids"))
            })
            put(
                "required",
                JSONArray(listOf("speaker_label", "role_guess", "speaking_share_pct", "primary_tone", "mentality_summary", "wants_to_do", "does_not_want_to_do"))
            )
        }

        val props = JSONObject().apply {
            if (includeAudioFields) {
                put("transcript", strProp("Full transcript of the audio in original spoken language/script"))
                put("voice_tone", JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("vocal_energy", strProp("Vocal energy description in Hindi"))
                        put("speech_pace", strProp("Speech pace description in Hindi"))
                        put("pause_pattern", strProp("Observed pauses or hesitation markers in Hindi"))
                        put("emotional_match", strProp("Whether words match vocal emotion in Hindi"))
                        put("voice_summary", strProp("1-2 Hindi sentences on overall voice tone"))
                    })
                    put("required", JSONArray(listOf("vocal_energy", "speech_pace", "pause_pattern", "emotional_match", "voice_summary")))
                })
            }
            put("confidence_note", strProp("Honest confidence estimate in Hindi"))
            put("mentality_archetype", strProp("Short 2-5 word Hindi title for apparent mentality"))
            put("mentality_summary", strProp("2-3 sentences in Hindi"))
            put("current_mindset", strProp("1-2 sentences in Hindi"))
            put("wants_to_do", arrStrProp("2-5 specific positive intents"))
            put("does_not_want_to_do", arrStrProp("1-5 specific refusals/avoidances"))
            put("emotional_signals", JSONObject().apply {
                put("type", "array")
                put("items", signalItem)
                put("description", "6 scores: Confidence, Positivity, Excitement, Hesitation, Anxiety, Frustration")
            })
            put("communication", JSONObject().apply {
                put("type", "object")
                put("properties", JSONObject().apply {
                    put("primary_tone", strProp("Tone in Hindi with English label"))
                    put("directness", intProp("0..100"))
                    put("politeness", intProp("0..100"))
                    put("certainty", intProp("0..100"))
                    put("speaking_style_note", strProp("1-2 Hindi sentences"))
                })
                put("required", JSONArray(listOf("primary_tone", "directness", "politeness", "certainty", "speaking_style_note")))
            })
            put("thinking", JSONObject().apply {
                put("type", "object")
                put("properties", JSONObject().apply {
                    put("logical_vs_emotional", strProp("In Hindi"))
                    put("focus_orientation", strProp("In Hindi"))
                    put("self_vs_other_focus", strProp("In Hindi"))
                    put("risk_appetite", strProp("In Hindi"))
                    put("summary", strProp("1-2 Hindi sentences"))
                })
                put("required", JSONArray(listOf("logical_vs_emotional", "focus_orientation", "self_vs_other_focus", "risk_appetite", "summary")))
            })
            put("speakers", JSONObject().apply {
                put("type", "array")
                put("items", speakerItem)
                put("description", "Per-speaker breakdown if multiple speakers appear; empty array if single speaker")
            })
            put("unspoken_cues", arrStrProp("2-4 subtle subtext cues in Hindi"))
            put("suggested_responses", arrStrProp("2-3 practical Hindi tips"))
            put("follow_up_questions", arrStrProp("2-3 smart Hindi follow-up questions"))
            put("do_actions", arrStrProp("2-4 clear things the user SHOULD DO next in Hindi"))
            put("dont_actions", arrStrProp("2-4 clear things the user should NOT DO in Hindi"))
            put("commitment_score", intProp("Estimated commitment vs evasiveness from 0 to 100"))
        }

        val requiredList = mutableListOf(
            "confidence_note", "mentality_archetype", "mentality_summary", "current_mindset",
            "wants_to_do", "does_not_want_to_do", "emotional_signals", "communication",
            "thinking", "speakers", "unspoken_cues", "suggested_responses", "follow_up_questions",
            "do_actions", "dont_actions", "commitment_score"
        )
        if (includeAudioFields) {
            requiredList.add("transcript")
            requiredList.add("voice_tone")
        }

        return JSONObject().apply {
            put("type", "text")
            put("mime_type", "application/json")
            put("schema", JSONObject().apply {
                put("type", "object")
                put("properties", props)
                put("required", JSONArray(requiredList))
            })
        }
    }
}
