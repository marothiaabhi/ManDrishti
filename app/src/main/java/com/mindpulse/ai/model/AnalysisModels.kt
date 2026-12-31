package com.mindpulse.ai.model

import java.util.UUID

enum class AnalysisEngine(val labelHi: String, val badgeText: String) {
    ON_DEVICE("ऑन-डिवाइस इंजन", "ऑफ़लाइन"),
    GEMINI_AI("Gemini AI विश्लेषण", "AI डीप"),
    GEMINI_AUDIO("Gemini ऑडियो AI", "ऑडियो AI")
}

enum class SpeechLanguage(val bcp47: String, val label: String) {
    HINDI("hi-IN", "हिंदी"),
    HINGLISH("en-IN", "Hinglish"),
    ENGLISH("en-US", "English")
}

enum class AppLanguage(val code: String, val displayLabel: String, val shortBadge: String, val aiInstructionName: String) {
    HINDI("hi", "हिंदी (Hindi)", "हिं", "natural Devanagari Hindi"),
    HINGLISH("hinglish", "Hinglish (Roman)", "Hin", "natural Hinglish written in English/Roman letters (like 'Yeh banda kya chahta hai')"),
    ENGLISH("en", "English", "EN", "clear, natural English");

    fun toSpeechLanguage(): SpeechLanguage = when (this) {
        HINDI -> SpeechLanguage.HINDI
        HINGLISH -> SpeechLanguage.HINGLISH
        ENGLISH -> SpeechLanguage.ENGLISH
    }
}

enum class CaptureMode(val labelHi: String) {
    LIVE_TEXT("लाइव सुनें"),
    AUDIO_TONE("ऑडियो टोन AI")
}

data class SignalScore(
    val labelHi: String,
    val labelEn: String,
    val score: Int // 0..100
)

data class CommunicationMetrics(
    val primaryTone: String,
    val directness: Int,   // 0..100
    val politeness: Int,   // 0..100
    val certainty: Int,    // 0..100
    val speakingStyleNote: String,
    val wordsPerMinute: Int? = null
)

data class ThinkingProfile(
    val logicalVsEmotional: String,
    val focusOrientation: String,
    val selfVsOtherFocus: String,
    val riskAppetite: String,
    val summary: String
)

data class VoiceToneAnalysis(
    val vocalEnergy: String,      // e.g. उच्च / मध्यम / धीमी व थकी हुई
    val speechPace: String,       // e.g. तेज़ / सामान्य / रुक-रुककर
    val pausePattern: String,     // e.g. निर्णय से पहले झिझक के विराम
    val emotionalMatch: String,   // e.g. शब्द सकारात्मक पर स्वर में तनाव दिख रहा है
    val voiceSummary: String
)

data class SpeakerInsight(
    val speakerLabel: String,     // e.g. वक्ता A
    val roleGuess: String,        // e.g. पहल करने वाला / निर्णयकर्ता
    val speakingSharePct: Int,    // 0..100
    val primaryTone: String,
    val mentalitySummary: String,
    val wantsToDo: List<String>,
    val doesNotWantToDo: List<String>
)

data class PsychologyReport(
    val id: String = UUID.randomUUID().toString(),
    val timestampMs: Long = System.currentTimeMillis(),
    val transcript: String,
    val language: String = SpeechLanguage.HINDI.bcp47,
    val engine: AnalysisEngine = AnalysisEngine.ON_DEVICE,
    val wordCount: Int = 0,
    val confidenceNote: String = "मध्यम (भाषाई संकेतों पर आधारित)",
    val mentalityArchetype: String,
    val mentalitySummary: String,
    val currentMindset: String,
    val wantsToDo: List<String>,
    val doesNotWantToDo: List<String>,
    val emotionalSignals: List<SignalScore>,
    val communication: CommunicationMetrics,
    val thinking: ThinkingProfile,
    val unspokenCues: List<String>,
    val suggestedResponses: List<String>,
    val followUpQuestions: List<String> = emptyList(),
    val voiceTone: VoiceToneAnalysis? = null,
    val speakers: List<SpeakerInsight> = emptyList(),
    val doActions: List<String> = emptyList(),
    val dontActions: List<String> = emptyList(),
    val commitmentScore: Int = 50
)

data class SampleConversation(
    val id: String,
    val title: String,
    val category: String,
    val language: SpeechLanguage,
    val transcript: String,
    val isMultiSpeaker: Boolean = false
)

data class AppSettings(
    val geminiApiKey: String = "",
    val geminiModel: String = "gemini-helium",
    val autoAnalyzeWithGemini: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.HINDI,
    val defaultLanguage: SpeechLanguage = SpeechLanguage.HINDI,
    val showConsentBanner: Boolean = true
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val badge: String? = null
)
