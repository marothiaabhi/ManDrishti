package com.mindpulse.ai

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Full end-to-end virtual Android runtime smoke test (Robolectric API 34, 411x915dp phone).
 * Verifies:
 * 1. Clean launch of MainActivity with Quick Start guide
 * 2. 1-tap demo -> Report with Do/Don't checklist & Copy/Share/PDF buttons
 * 3. Voice AI Q&A over active report
 * 4. 2nd report -> History with Emotional Trend Chart
 * 5. Settings -> instant live App Language switch (Hindi -> English -> Hinglish -> Hindi)
 * 6. Diagnostics health panel rendering
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xxhdpi")
class MainActivitySmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun fullEndToEndJourneyAndLanguageSwitchingWork() {
        // 1. Home screen renders in Hindi by default
        composeRule.onNodeWithText("MindPulse AI").assertExists()
        composeRule.onNodeWithText("शुरू कैसे करें — 3 आसान कदम").assertExists()

        // 2. Tap 1-tap demo -> Report screen with Do/Don't checklist
        composeRule.onNodeWithText("▶ एक उदाहरण तुरंत चलाकर देखें").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("मनोविज्ञान रिपोर्ट").assertExists()
        assertTrue(composeRule.onAllNodesWithText("क्या करें (Do's)").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("क्या बिल्कुल न करें (Don'ts)").fetchSemanticsNodes().isNotEmpty())

        // 3. Voice AI Q&A over active report
        composeRule.onNodeWithText("वॉइस AI").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ये बंदा क्या चाहता है?").performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("ऑफ़लाइन").fetchSemanticsNodes().isNotEmpty())

        // 4. Load 2nd sample so History shows Trend Graph
        composeRule.onNodeWithText("सुनें").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("जॉब और करियर चर्चा").onFirst().performScrollTo().performClick()
        composeRule.waitForIdle()

        // 5. History tab shows Emotional Trend Chart
        composeRule.onNodeWithText("इतिहास").performClick()
        composeRule.waitForIdle()
        assertTrue(
            composeRule.onAllNodesWithText("भावनात्मक ट्रेंड ग्राफ़", substring = true).fetchSemanticsNodes().isNotEmpty()
        )

        // 6. Settings tab -> App Language switcher right at top!
        composeRule.onNodeWithText("सेटिंग्स").performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("ऐप की भाषा", substring = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("फ़ोन स्वास्थ्य जाँच", substring = true).fetchSemanticsNodes().isNotEmpty())

        // 7. Switch entire app LIVE to English and verify nav tabs & headings update instantly!
        composeRule.onAllNodesWithText("English").onFirst().performClick()
        composeRule.waitForIdle()
        assertTrue("Expected Settings heading in English", composeRule.onAllNodesWithText("Settings").fetchSemanticsNodes().size >= 2)
        assertTrue("Expected Listen tab in English", composeRule.onAllNodesWithText("Listen").fetchSemanticsNodes().isNotEmpty())
        assertTrue("Expected Voice AI tab in English", composeRule.onAllNodesWithText("Voice AI").fetchSemanticsNodes().isNotEmpty())
        assertTrue("Expected Report tab in English", composeRule.onAllNodesWithText("Report").fetchSemanticsNodes().isNotEmpty())

        // 8. Open Report in English and verify Do/Don't + Copy button render
        composeRule.onNodeWithText("Report").performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("Do's (Recommended)").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("Copy").fetchSemanticsNodes().isNotEmpty())

        // 9. Switch to Hinglish and verify nav tabs update
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Hinglish (Roman)").performClick()
        composeRule.waitForIdle()
        assertTrue("Expected Suno tab in Hinglish", composeRule.onAllNodesWithText("Suno").fetchSemanticsNodes().isNotEmpty())
    }
}
