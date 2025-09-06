package com.baztech.mi_parada_android

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.baztech.mi_parada_android.ui.components.BusStopCountOverlay
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Simple test runner to demonstrate Compose testing
 */
@RunWith(AndroidJUnit4::class)
class ComposeTestRunner {
    
    @get:Rule
    val composeTestRule = createComposeRule()
    
    @Test
    fun testSimpleCompose_BasicFunctionality() {
        // Test basic Compose functionality with a simple Text component
        composeTestRule.setContent {
            androidx.compose.material3.Text("Hello, Compose Testing!")
        }
        
        // Verify the text displays correctly
        composeTestRule.onNodeWithText("Hello, Compose Testing!").assertIsDisplayed()
    }
    
    @Test
    fun testBusStopCountOverlay_BasicFunctionality() {
        // Test basic functionality of BusStopCountOverlay
        composeTestRule.setContent {
            BusStopCountOverlay(
                busStopCount = 5,
                isVisible = true
            )
        }
        
        // Verify the overlay displays correctly
        composeTestRule.onNodeWithText("🚌 5 stops").assertIsDisplayed()
    }
}
