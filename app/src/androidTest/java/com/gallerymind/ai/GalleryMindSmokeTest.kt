package com.gallerymind.ai

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Basic instrumentation smoke test verifying splash screen launches cleanly.
 * Full 18-step end-to-end instrumentation flow should be executed on an emulator or device.
 */
@RunWith(AndroidJUnit4::class)
class GalleryMindSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunchesAndDisplaysBranding() {
        composeRule.onNodeWithText("GalleryMind AI").assertIsDisplayed()
    }
}
