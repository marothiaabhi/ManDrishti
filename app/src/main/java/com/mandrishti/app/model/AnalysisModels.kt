package com.mandrishti.app.model

import java.util.UUID

enum class AnalysisEngine(val labelHi: String, val badgeText: String) {
    ON_DEVICE("ऑन-डिवाइस इंजन", "ऑफ़लाइन"),
    GEMINI_AI("Gemini AI विश्लेषण", "AI डीप")
}

enum class SpeechLanguage(val bcp47: String, val label: String) {
    HINDI("hi-IN", "हिंदी"),
    HINGLISH("en-IN", "Hinglish"),
    ENGLISH("en-US", "English")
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
    val focusOrientation: String, // e.g., भविष्य-केंद्रित / वर्तमान-केंद्रित / अतीत-केंद्रित
    val selfVsOtherFocus: String, // e.g., आत्म-केंद्रित (मैं) / सहयोगी (हम) / सामने-केंद्रित (आप)
    val riskAppetite: String,     // e.g., सतर्क (Risk-Averse) / संतुलित / जोखिम लेने वाला
    val summary: String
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
    val followUpQuestions: List<String> = emptyList()
)

data class SampleConversation(
    val id: String,
    val title: String,
    val category: String,
    val language: SpeechLanguage,
    val transcript: String
)

data class AppSettings(
    val geminiApiKey: String = "",
    val autoAnalyzeWithGemini: Boolean = false,
    val defaultLanguage: SpeechLanguage = SpeechLanguage.HINDI,
    val showConsentBanner: Boolean = true
)
