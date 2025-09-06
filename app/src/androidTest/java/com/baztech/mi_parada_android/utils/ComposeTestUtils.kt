package com.baztech.mi_parada_android.utils

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import kotlinx.coroutines.delay

/**
 * Utility functions for Compose UI testing
 */
object ComposeTestUtils {
    
    /**
     * Wait for a condition to be true with timeout
     */
    suspend fun ComposeContentTestRule.waitForCondition(
        timeoutMillis: Long = 5000L,
        condition: () -> Boolean
    ) {
        val startTime = System.currentTimeMillis()
        while (!condition() && (System.currentTimeMillis() - startTime) < timeoutMillis) {
            delay(100)
        }
        if (!condition()) {
            throw AssertionError("Condition not met within $timeoutMillis milliseconds")
        }
    }
    
    /**
     * Wait for text to appear on screen
     */
    fun ComposeContentTestRule.waitForText(
        text: String,
        timeoutMillis: Long = 5000L
    ) {
        waitUntil(timeoutMillis = timeoutMillis) {
            onAllNodesWithText(text).fetchSemanticsNodes().size == 1
        }
    }
    
    /**
     * Wait for node with tag to appear
     */
    fun ComposeContentTestRule.waitForNodeWithTag(
        tag: String,
        timeoutMillis: Long = 5000L
    ) {
        waitUntil(timeoutMillis = timeoutMillis) {
            onAllNodesWithTag(tag).fetchSemanticsNodes().size == 1
        }
    }
    
    /**
     * Check if text is displayed
     */
    fun ComposeContentTestRule.assertTextDisplayed(text: String) {
        onNodeWithText(text).assertIsDisplayed()
    }
    
    /**
     * Check if text is not displayed
     */
    fun ComposeContentTestRule.assertTextNotDisplayed(text: String) {
        onNodeWithText(text).assertDoesNotExist()
    }
    
    /**
     * Click on text
     */
    fun ComposeContentTestRule.clickOnText(text: String) {
        onNodeWithText(text).performClick()
    }
    
    /**
     * Click on node with tag
     */
    fun ComposeContentTestRule.clickOnTag(tag: String) {
        onNodeWithTag(tag).performClick()
    }
    
    /**
     * Assert bus stop count
     */
    fun ComposeContentTestRule.assertBusStopCount(count: Int) {
        onNodeWithTag("bus_stop_count").assertTextEquals("🚌 $count stops")
    }
    
    /**
     * Assert bus stop count contains text
     */
    fun ComposeContentTestRule.assertBusStopCountContains(text: String) {
        onNodeWithTag("bus_stop_count").assertTextContains(text)
    }
}
