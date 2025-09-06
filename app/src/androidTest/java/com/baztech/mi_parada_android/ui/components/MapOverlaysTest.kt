package com.baztech.mi_parada_android.ui.components

import android.location.Location
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Tests for map overlay components
 */
@RunWith(AndroidJUnit4::class)
class MapOverlaysTest {
    
    @get:Rule
    val composeTestRule = createComposeRule()
    
    @Test
    fun testBusStopCountOverlay_WithBusStops() {
        composeTestRule.setContent {
            BusStopCountOverlay(
                busStopCount = 5,
                isVisible = true
            )
        }
        
        // Verify overlay is displayed with correct count
        composeTestRule.onNodeWithText("🚌 5 stops").assertIsDisplayed()
    }
    
    @Test
    fun testBusStopCountOverlay_NotVisible() {
        composeTestRule.setContent {
            BusStopCountOverlay(
                busStopCount = 5,
                isVisible = false
            )
        }
        
        // Verify overlay is not displayed
        composeTestRule.onNodeWithText("🚌 5 stops").assertDoesNotExist()
    }
    
    @Test
    fun testBusStopCountOverlay_ZeroBusStops() {
        composeTestRule.setContent {
            BusStopCountOverlay(
                busStopCount = 0,
                isVisible = true
            )
        }
        
        // Verify overlay is not displayed when count is 0
        composeTestRule.onNodeWithText("🚌 0 stops").assertDoesNotExist()
    }
    
    @Test
    fun testBusStopCountOverlay_SingleCount() {
        composeTestRule.setContent {
            BusStopCountOverlay(
                busStopCount = 1,
                isVisible = true
            )
        }
        
        composeTestRule.onNodeWithText("🚌 1 stops").assertIsDisplayed()
    }
    
    @Test
    fun testBusStopCountOverlay_TenCount() {
        composeTestRule.setContent {
            BusStopCountOverlay(
                busStopCount = 10,
                isVisible = true
            )
        }
        
        composeTestRule.onNodeWithText("🚌 10 stops").assertIsDisplayed()
    }
}
