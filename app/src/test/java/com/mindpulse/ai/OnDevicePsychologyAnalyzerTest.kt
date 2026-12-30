package com.mindpulse.ai

import com.mindpulse.ai.analyzer.OnDevicePsychologyAnalyzer
import com.mindpulse.ai.analyzer.SampleConversations
import com.mindpulse.ai.model.AnalysisEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OnDevicePsychologyAnalyzerTest {

    @Test
    fun emptyTranscriptReturnsSafePlaceholder() {
        val report = OnDevicePsychologyAnalyzer.analyze("   ")
        assertEquals(0, report.wordCount)
        assertEquals(AnalysisEngine.ON_DEVICE, report.engine)
        assertTrue(report.wantsToDo.isEmpty())
        assertTrue(report.doesNotWantToDo.isEmpty())
    }

    @Test
    fun hindiBusinessDealSeparatesWantsAndAvoids() {
        val sample = SampleConversations.items.first { it.id == "business_deal" }
        val report = OnDevicePsychologyAnalyzer.analyze(sample.transcript, sample.language.bcp47)

        assertTrue("Expected positive intent clause", report.wantsToDo.any { it.contains("चाहता हूँ") || it.contains("आगे") })
        assertTrue("Expected avoid/resistance clause", report.doesNotWantToDo.any { it.contains("मुश्किल") || it.contains("डर") })
        assertTrue("Expected 6 emotional signals", report.emotionalSignals.size == 6)
        assertTrue("Expected unspoken cues", report.unspokenCues.isNotEmpty())
        assertTrue("Expected follow-up questions", report.followUpQuestions.isNotEmpty())
    }

    @Test
    fun hinglishNegatedWantRoutesToDoesNotWant() {
        val text = "Main naya project shuru karna chahta hoon lekin roz late night kaam karna nahi chahta, mujhe tension ho rahi hai."
        val report = OnDevicePsychologyAnalyzer.analyze(text, "en-IN")

        assertTrue("Wants should include starting new project", report.wantsToDo.any { it.contains("shuru karna chahta") })
        assertTrue("Avoids should include not wanting late night work", report.doesNotWantToDo.any { it.contains("nahi chahta") })
    }

    @Test
    fun frustratedEnglishConversationDetectsFrustration() {
        val text = "I am honestly tired of this useless argument and I am really angry that you never listen. I won't accept this unfair blame anymore."
        val report = OnDevicePsychologyAnalyzer.analyze(text, "en-US")

        val frustration = report.emotionalSignals.first { it.labelEn == "Frustration" }.score
        assertTrue("Expected elevated frustration score, got $frustration", frustration >= 45)
        assertTrue("Expected refusal in doesNotWantToDo", report.doesNotWantToDo.any { it.contains("won't") })
    }

    @Test
    fun collaborativeWeLanguageDetected() {
        val text = "Hum sab milkar plan banayenge aur humara team zaroor jeetega, let's grow together!"
        val report = OnDevicePsychologyAnalyzer.analyze(text, "en-IN")

        assertTrue(
            "Expected collaborative focus, got ${report.thinking.selfVsOtherFocus}",
            report.thinking.selfVsOtherFocus.contains("सहयोगी") || report.thinking.selfVsOtherFocus.contains("Collaborative")
        )
    }

    @Test
    fun wordsPerMinuteIncludedWhenProvided() {
        val text = "मैं बिल्कुल तैयार हूँ और पक्का आपके साथ यह काम शुरू करूंगा।"
        val report = OnDevicePsychologyAnalyzer.analyze(text, "hi-IN", wordsPerMinute = 180)

        assertEquals(180, report.communication.wordsPerMinute)
        assertTrue(report.communication.speakingStyleNote.contains("180"))
    }

    @Test
    fun multiSpeakerSampleParsesTwoDistinctSpeakers() {
        val sample = SampleConversations.items.first { it.id == "two_speaker_negotiation" }
        val report = OnDevicePsychologyAnalyzer.analyze(sample.transcript, sample.language.bcp47)

        assertEquals("Expected 2 parsed speakers", 2, report.speakers.size)
        assertEquals("वक्ता A", report.speakers[0].speakerLabel)
        assertEquals("वक्ता B", report.speakers[1].speakerLabel)
        assertTrue(
            "Expected speaker A share + speaker B share around 100%",
            (report.speakers[0].speakingSharePct + report.speakers[1].speakingSharePct) in 95..105
        )
    }

    @Test
    fun sarcasmAndDoDontActionsGeneratedCorrectly() {
        val text = "ठीक है जो मर्ज़ी करो, कोई बात नहीं रहने दो, देखा जाएगा बाद में बात करेंगे।"
        val report = OnDevicePsychologyAnalyzer.analyze(text, "hi-IN")

        assertTrue("Expected non-empty doActions", report.doActions.isNotEmpty())
        assertTrue("Expected non-empty dontActions", report.dontActions.isNotEmpty())
        assertTrue("Expected sarcasm/deflection unspoken cue", report.unspokenCues.any { it.contains("व्यंग्य") || it.contains("टालमटोल") })
        assertTrue("Expected low commitment score for evasive speech, got ${report.commitmentScore}", report.commitmentScore < 55)
    }
}
