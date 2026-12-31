package com.mindpulse.ai.data

import android.content.Context
import com.mindpulse.ai.model.AnalysisEngine
import com.mindpulse.ai.model.AppLanguage
import com.mindpulse.ai.model.AppSettings
import com.mindpulse.ai.model.CommunicationMetrics
import com.mindpulse.ai.model.PsychologyReport
import com.mindpulse.ai.model.SignalScore
import com.mindpulse.ai.model.SpeakerInsight
import com.mindpulse.ai.model.SpeechLanguage
import com.mindpulse.ai.model.ThinkingProfile
import com.mindpulse.ai.model.VoiceToneAnalysis
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Persists user settings and analyzed conversation history strictly on-device.
 */
class SessionRepository(context: Context) {

    private val prefs = context.getSharedPreferences("mindpulse_prefs", Context.MODE_PRIVATE)
    private val historyFile = File(context.filesDir, "analysis_history.json")

    fun loadSettings(): AppSettings {
        val apiKey = prefs.getString(KEY_GEMINI_API, "").orEmpty()
        val model = prefs.getString(KEY_GEMINI_MODEL, "gemini-helium").orEmpty().ifBlank { "gemini-helium" }
        val autoAi = prefs.getBoolean(KEY_AUTO_GEMINI, false)
        val appLangCode = prefs.getString(KEY_APP_LANG, AppLanguage.HINDI.code)
        val appLang = AppLanguage.entries.firstOrNull { it.code == appLangCode } ?: AppLanguage.HINDI
        val langCode = prefs.getString(KEY_DEFAULT_LANG, SpeechLanguage.HINDI.bcp47)
        val showConsent = prefs.getBoolean(KEY_SHOW_CONSENT, true)
        val lang = SpeechLanguage.entries.firstOrNull { it.bcp47 == langCode } ?: SpeechLanguage.HINDI
        return AppSettings(
            geminiApiKey = apiKey,
            geminiModel = model,
            autoAnalyzeWithGemini = autoAi,
            appLanguage = appLang,
            defaultLanguage = lang,
            showConsentBanner = showConsent
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_GEMINI_API, settings.geminiApiKey.trim())
            .putString(KEY_GEMINI_MODEL, settings.geminiModel.trim().ifBlank { "gemini-helium" })
            .putBoolean(KEY_AUTO_GEMINI, settings.autoAnalyzeWithGemini)
            .putString(KEY_APP_LANG, settings.appLanguage.code)
            .putString(KEY_DEFAULT_LANG, settings.defaultLanguage.bcp47)
            .putBoolean(KEY_SHOW_CONSENT, settings.showConsentBanner)
            .apply()
    }

    fun loadHistory(): List<PsychologyReport> {
        if (!historyFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(historyFile.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(fromJson(obj))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveHistory(reports: List<PsychologyReport>) {
        runCatching {
            val arr = JSONArray()
            reports.take(150).forEach { arr.put(toJson(it)) }
            historyFile.writeText(arr.toString(), Charsets.UTF_8)
        }
    }

    private fun toJson(r: PsychologyReport): JSONObject = JSONObject().apply {
        put("id", r.id)
        put("timestampMs", r.timestampMs)
        put("transcript", r.transcript)
        put("language", r.language)
        put("engine", r.engine.name)
        put("wordCount", r.wordCount)
        put("confidenceNote", r.confidenceNote)
        put("mentalityArchetype", r.mentalityArchetype)
        put("mentalitySummary", r.mentalitySummary)
        put("currentMindset", r.currentMindset)
        put("wantsToDo", JSONArray(r.wantsToDo))
        put("doesNotWantToDo", JSONArray(r.doesNotWantToDo))
        put("emotionalSignals", JSONArray().apply {
            r.emotionalSignals.forEach {
                put(JSONObject().apply {
                    put("labelHi", it.labelHi)
                    put("labelEn", it.labelEn)
                    put("score", it.score)
                })
            }
        })
        put("communication", JSONObject().apply {
            put("primaryTone", r.communication.primaryTone)
            put("directness", r.communication.directness)
            put("politeness", r.communication.politeness)
            put("certainty", r.communication.certainty)
            put("speakingStyleNote", r.communication.speakingStyleNote)
            put("wordsPerMinute", r.communication.wordsPerMinute ?: -1)
        })
        put("thinking", JSONObject().apply {
            put("logicalVsEmotional", r.thinking.logicalVsEmotional)
            put("focusOrientation", r.thinking.focusOrientation)
            put("selfVsOtherFocus", r.thinking.selfVsOtherFocus)
            put("riskAppetite", r.thinking.riskAppetite)
            put("summary", r.thinking.summary)
        })
        r.voiceTone?.let { vt ->
            put("voiceTone", JSONObject().apply {
                put("vocalEnergy", vt.vocalEnergy)
                put("speechPace", vt.speechPace)
                put("pausePattern", vt.pausePattern)
                put("emotionalMatch", vt.emotionalMatch)
                put("voiceSummary", vt.voiceSummary)
            })
        }
        put("speakers", JSONArray().apply {
            r.speakers.forEach { sp ->
                put(JSONObject().apply {
                    put("speakerLabel", sp.speakerLabel)
                    put("roleGuess", sp.roleGuess)
                    put("speakingSharePct", sp.speakingSharePct)
                    put("primaryTone", sp.primaryTone)
                    put("mentalitySummary", sp.mentalitySummary)
                    put("wantsToDo", JSONArray(sp.wantsToDo))
                    put("doesNotWantToDo", JSONArray(sp.doesNotWantToDo))
                })
            }
        })
        put("unspokenCues", JSONArray(r.unspokenCues))
        put("suggestedResponses", JSONArray(r.suggestedResponses))
        put("followUpQuestions", JSONArray(r.followUpQuestions))
        put("doActions", JSONArray(r.doActions))
        put("dontActions", JSONArray(r.dontActions))
        put("commitmentScore", r.commitmentScore)
    }

    private fun fromJson(obj: JSONObject): PsychologyReport {
        val engine = runCatching {
            AnalysisEngine.valueOf(obj.optString("engine", AnalysisEngine.ON_DEVICE.name))
        }.getOrDefault(AnalysisEngine.ON_DEVICE)

        val signalsArr = obj.optJSONArray("emotionalSignals") ?: JSONArray()
        val signals = buildList {
            for (i in 0 until signalsArr.length()) {
                val s = signalsArr.optJSONObject(i) ?: continue
                add(SignalScore(s.optString("labelHi"), s.optString("labelEn"), s.optInt("score")))
            }
        }

        val voiceTone = obj.optJSONObject("voiceTone")?.let { vt ->
            VoiceToneAnalysis(
                vocalEnergy = vt.optString("vocalEnergy"),
                speechPace = vt.optString("speechPace"),
                pausePattern = vt.optString("pausePattern"),
                emotionalMatch = vt.optString("emotionalMatch"),
                voiceSummary = vt.optString("voiceSummary")
            )
        }

        val spArr = obj.optJSONArray("speakers") ?: JSONArray()
        val speakers = buildList {
            for (i in 0 until spArr.length()) {
                val sp = spArr.optJSONObject(i) ?: continue
                add(
                    SpeakerInsight(
                        speakerLabel = sp.optString("speakerLabel"),
                        roleGuess = sp.optString("roleGuess"),
                        speakingSharePct = sp.optInt("speakingSharePct"),
                        primaryTone = sp.optString("primaryTone"),
                        mentalitySummary = sp.optString("mentalitySummary"),
                        wantsToDo = sp.optList("wantsToDo"),
                        doesNotWantToDo = sp.optList("doesNotWantToDo")
                    )
                )
            }
        }

        val comm = obj.optJSONObject("communication") ?: JSONObject()
        val rawWpm = comm.optInt("wordsPerMinute", -1)
        val think = obj.optJSONObject("thinking") ?: JSONObject()

        return PsychologyReport(
            id = obj.optString("id"),
            timestampMs = obj.optLong("timestampMs"),
            transcript = obj.optString("transcript"),
            language = obj.optString("language", SpeechLanguage.HINDI.bcp47),
            engine = engine,
            wordCount = obj.optInt("wordCount"),
            confidenceNote = obj.optString("confidenceNote"),
            mentalityArchetype = obj.optString("mentalityArchetype"),
            mentalitySummary = obj.optString("mentalitySummary"),
            currentMindset = obj.optString("currentMindset"),
            wantsToDo = obj.optList("wantsToDo"),
            doesNotWantToDo = obj.optList("doesNotWantToDo"),
            emotionalSignals = signals,
            communication = CommunicationMetrics(
                primaryTone = comm.optString("primaryTone"),
                directness = comm.optInt("directness"),
                politeness = comm.optInt("politeness"),
                certainty = comm.optInt("certainty"),
                speakingStyleNote = comm.optString("speakingStyleNote"),
                wordsPerMinute = if (rawWpm > 0) rawWpm else null
            ),
            thinking = ThinkingProfile(
                logicalVsEmotional = think.optString("logicalVsEmotional"),
                focusOrientation = think.optString("focusOrientation"),
                selfVsOtherFocus = think.optString("selfVsOtherFocus"),
                riskAppetite = think.optString("riskAppetite"),
                summary = think.optString("summary")
            ),
            unspokenCues = obj.optList("unspokenCues"),
            suggestedResponses = obj.optList("suggestedResponses"),
            followUpQuestions = obj.optList("followUpQuestions"),
            voiceTone = voiceTone,
            speakers = speakers,
            doActions = obj.optList("doActions"),
            dontActions = obj.optList("dontActions"),
            commitmentScore = obj.optInt("commitmentScore", 50).coerceIn(0, 100)
        )
    }

    private fun JSONObject.optList(key: String): List<String> {
        val arr = optJSONArray(key) ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val v = arr.optString(i).trim()
                if (v.isNotEmpty()) add(v)
            }
        }
    }

    private companion object {
        const val KEY_GEMINI_API = "gemini_api_key"
        const val KEY_GEMINI_MODEL = "gemini_model"
        const val KEY_AUTO_GEMINI = "auto_analyze_gemini"
        const val KEY_APP_LANG = "app_language"
        const val KEY_DEFAULT_LANG = "default_language"
        const val KEY_SHOW_CONSENT = "show_consent_banner"
    }
}
