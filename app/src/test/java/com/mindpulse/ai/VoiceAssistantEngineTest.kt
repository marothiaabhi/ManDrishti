package com.mindpulse.ai

import com.mindpulse.ai.analyzer.OnDevicePsychologyAnalyzer
import com.mindpulse.ai.analyzer.SampleConversations
import com.mindpulse.ai.analyzer.VoiceAssistantEngine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceAssistantEngineTest {

    @Test
    fun greetingReturnsHindiWelcome() {
        val reply = VoiceAssistantEngine.answerOffline("नमस्ते!", null)
        assertFalse(reply.fromGemini)
        assertTrue(reply.text.contains("MindPulse AI"))
    }

    @Test
    fun timeQueryReturnsCurrentTime() {
        val reply = VoiceAssistantEngine.answerOffline("अभी समय क्या हुआ है?", null)
        assertTrue(reply.text.contains("समय"))
    }

    @Test
    fun reportWantsQuestionUsesLatestReport() {
        val sample = SampleConversations.items.first { it.id == "business_deal" }
        val report = OnDevicePsychologyAnalyzer.analyze(sample.transcript, sample.language.bcp47)
        val reply = VoiceAssistantEngine.answerOffline("ये बंदा क्या चाहता है?", report)

        assertTrue("Expected positive intent in answer: ${reply.text}", reply.text.contains("चाहता") || reply.text.contains("आगे"))
    }

    @Test
    fun reportAvoidsQuestionUsesLatestReport() {
        val sample = SampleConversations.items.first { it.id == "business_deal" }
        val report = OnDevicePsychologyAnalyzer.analyze(sample.transcript, sample.language.bcp47)
        val reply = VoiceAssistantEngine.answerOffline("वो क्या नहीं चाहता या किससे डर रहा है?", report)

        assertTrue("Expected avoid/risk in answer: ${reply.text}", reply.text.contains("मुश्किल") || reply.text.contains("डर") || reply.text.contains("बचना"))
    }

    @Test
    fun reportMentalityAndReplyTipsWork() {
        val sample = SampleConversations.items.first { it.id == "trust_relationship" }
        val report = OnDevicePsychologyAnalyzer.analyze(sample.transcript, sample.language.bcp47)

        val mentalityReply = VoiceAssistantEngine.answerOffline("इसकी मानसिकता कैसी है?", report)
        assertTrue(mentalityReply.text.contains(report.mentalityArchetype))

        val tipReply = VoiceAssistantEngine.answerOffline("मैं क्या जवाब दूँ?", report)
        assertTrue(tipReply.text.contains("सुझाव"))
    }

    @Test
    fun englishAndHinglishOfflineRepliesWork() {
        val sample = SampleConversations.items.first { it.id == "business_deal" }
        val report = OnDevicePsychologyAnalyzer.analyze(sample.transcript, sample.language.bcp47)

        val enGreeting = VoiceAssistantEngine.answerOffline("hello", report, com.mindpulse.ai.model.AppLanguage.ENGLISH)
        assertTrue(enGreeting.text.contains("I'm MindPulse AI"))

        val hinWants = VoiceAssistantEngine.answerOffline("what does he want", report, com.mindpulse.ai.model.AppLanguage.HINGLISH)
        assertTrue(hinWants.text.contains("karna chahta hai"))
    }
}
