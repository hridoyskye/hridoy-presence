package com.hridoy.presence

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LaunchSmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun dashboardLoadsWithProductTitleAndNavigation() {
        composeRule.onNodeWithText("Your presence, your way").assertIsDisplayed()
        composeRule.onNodeWithText("Custom activity").assertIsDisplayed()
        composeRule.onNodeWithText("More").assertIsDisplayed()
    }
}
