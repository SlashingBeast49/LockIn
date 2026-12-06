package com.lockin.nobrainrot

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LockInAppTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun onboardingCanNavigateToDashboardAndRenderControls() {
        composeRule.waitForIdle()

        // First launch shows onboarding or dashboard depending on persistent state.
        val skipNodes = composeRule.onAllNodes(
            androidx.compose.ui.test.hasText("Skip to Setup")
        ).fetchSemanticsNodes()

        if (skipNodes.isNotEmpty()) {
            composeRule.onNodeWithText("Skip to Setup").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Continue to Dashboard").performClick()
            composeRule.waitForIdle()
        }

        composeRule.onNodeWithText("Master Focus Shield").assertIsDisplayed()
        composeRule.onNodeWithText("YouTube").assertIsDisplayed()
        composeRule.onNodeWithText("Instagram").assertIsDisplayed()
        composeRule.onNodeWithText("Facebook").assertIsDisplayed()
    }
}
