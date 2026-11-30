package com.example

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MainActivityLaunchTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainActivity_loadsAndSwitchesAllTabsAndUrduWithoutCrash() {
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Awan Editor").onFirst().assertIsDisplayed()

        // Switch to Flowchart tab
        composeRule.onNodeWithText("Flowchart").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Reset View").assertExists()

        // Switch to Conditional Flowchart tab
        composeRule.onNodeWithText("Conditional Flowchart").performClick()
        composeRule.waitForIdle()

        // Switch to APK Info tab
        composeRule.onNodeWithText("APK Info").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ShopSphere_v2.4.apk").assertExists()

        // Back to File Manager tab
        composeRule.onNodeWithText("File Manager").performClick()
        composeRule.waitForIdle()

        // Open Settings and toggle Urdu language
        composeRule.onNodeWithContentDescription("Settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("اردو (Urdu)").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("اوان ایڈیٹر").onFirst().assertExists()
    }

    @Test
    fun clickingApkFile_opensApkSummaryDialogWithAllFieldsAndActions() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(".2030").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodes(hasContentDescription("Search")).onFirst().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("ShopSphere")
        composeRule.waitForIdle()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("ShopSphere_v2.4.apk").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("ShopSphere_v2.4.apk").onFirst().performClick()
        composeRule.waitForIdle()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Package name").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Package name").assertExists()
        composeRule.onNodeWithText("Version code").assertExists()
        composeRule.onNodeWithText("File size").assertExists()
        composeRule.onNodeWithText("Signature").assertExists()
        composeRule.onNodeWithText("Protection").assertExists()
        composeRule.onNodeWithText("Installed").assertExists()
        composeRule.onNodeWithText("Data directory").assertExists()
        composeRule.onNodeWithText("APK path").assertExists()
        composeRule.onNodeWithText("UID").assertExists()

        composeRule.onNodeWithText("FUNCTION").assertExists()
        composeRule.onNodeWithText("VIEW").assertExists()
        composeRule.onNodeWithText("INSTALL").assertExists()

        // Tapping VIEW opens full APK Info screen
        composeRule.onNodeWithText("VIEW").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("com.shopsphere.app").assertExists()
    }
}
