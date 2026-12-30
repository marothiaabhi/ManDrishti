package com.mindpulse.ai

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.mindpulse.ai.ui.AppTab
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Full end-to-end virtual Android runtime smoke test (Robolectric API 34, 411x915dp phone).
 * Launches the real MainActivity, exercises Quick Start demo, verifies Do/Don't Report,
 * tests Voice AI Q&A over the active report, loads a 2nd report to trigger the History
 * Emotional Trend Graph, and verifies the live Phone Diagnostics panel in Settings.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xxhdpi")
class MainActivitySmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun fullEndToEndUserJourneyRunsWithZeroCrashes() {
        // 1. Home screen renders with Quick Start guide and demo button
        composeRule.onNodeWithText("MindPulse AI").assertExists()
        composeRule.onNodeWithText("शुरू कैसे करें — 3 आसान कदम").assertExists()

        // 2. Tap 1-tap demo button -> navigates automatically to Report screen with Do/Don't checklist
        composeRule.onNodeWithText("▶ एक उदाहरण तुरंत चलाकर देखें").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("मनोविज्ञान रिपोर्ट").assertExists()
        assertTrue(
            "Expected Do's section on Report screen",
            composeRule.onAllNodesWithText("क्या करें (Do's)").fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            "Expected Don'ts section on Report screen",
            composeRule.onAllNodesWithText("क्या बिल्कुल न करें (Don'ts)").fetchSemanticsNodes().isNotEmpty()
        )

        // 3. Go to Voice AI tab and ask about the analyzed person
        composeRule.onNodeWithText(AppTab.ASSISTANT.labelHi).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ये बंदा क्या चाहता है?").performClick()
        composeRule.waitForIdle()
        assertTrue(
            "Expected offline assistant answer referencing report",
            composeRule.onAllNodesWithText("ऑफ़लाइन").fetchSemanticsNodes().isNotEmpty()
        )

        // 4. Go back to Listen and load a 2nd sample so History has 2 reports & renders Trend Chart
        composeRule.onNodeWithText(AppTab.LISTEN.labelHi).performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("जॉब और करियर चर्चा").onFirst().performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("मनोविज्ञान रिपोर्ट").assertExists()

        // 5. Open History tab and verify trend chart + search bar render
        composeRule.onNodeWithText(AppTab.HISTORY.labelHi).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("विश्लेषण इतिहास").assertExists()
        assertTrue(
            "Expected Emotional Trend Graph for 2+ reports",
            composeRule.onAllNodesWithText("भावनात्मक ट्रेंड ग्राफ़", substring = true).fetchSemanticsNodes().isNotEmpty()
        )

        // 6. Open Settings tab and verify Phone Diagnostics panel renders
        composeRule.onNodeWithText(AppTab.SETTINGS.labelHi).performClick()
        composeRule.waitForIdle()
        assertTrue(
            "Expected Settings heading",
            composeRule.onAllNodesWithText("सेटिंग्स").fetchSemanticsNodes().size >= 2
        )
        assertTrue(
            "Expected Phone Diagnostics section",
            composeRule.onAllNodesWithText("फ़ोन स्वास्थ्य जाँच", substring = true).fetchSemanticsNodes().isNotEmpty()
        )
    }
}
