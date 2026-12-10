package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivityLaunchTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainActivity_launchesAndInteractsWithoutCrash() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("status_banner_card").assertIsDisplayed()
        composeRule.onNodeWithTag("companion_lazy_list")
            .performScrollToNode(hasTestTag("toggle_settings_card"))
        composeRule.onNodeWithTag("toggle_settings_card").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("companion_lazy_list")
            .performScrollToNode(hasTestTag("toggle_reduce_animations"))
        composeRule.onNodeWithTag("toggle_reduce_animations").assertIsDisplayed()
        composeRule.onNodeWithTag("companion_lazy_list")
            .performScrollToNode(hasTestTag("search_apps_input"))
        composeRule.onNodeWithTag("search_apps_input").performTextInput("glass")
        composeRule.waitForIdle()
    }

    @Test
    fun mainActivity_launchesWithOverlayPermissionGrantedWithoutCrash() {
        ShadowSettings.setCanDrawOverlays(true)
        try {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("status_banner_card").assertIsDisplayed()
            composeRule.onNodeWithTag("toggle_service_button").assertIsDisplayed()
        } finally {
            ShadowSettings.setCanDrawOverlays(false)
        }
    }
}
