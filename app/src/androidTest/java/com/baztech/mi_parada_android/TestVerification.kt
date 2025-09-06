package com.baztech.mi_parada_android

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Simple test verification to help debug test issues
 */
@RunWith(AndroidJUnit4::class)
class TestVerification {
    
    @get:Rule
    val composeTestRule = createComposeRule()
    
    @Test
    fun testBasicComposeFunctionality() {
        // Test 1: Basic Compose functionality
        composeTestRule.setContent {
            androidx.compose.material3.Text("Test Text")
        }
        
        composeTestRule.onNodeWithText("Test Text").assertIsDisplayed()
    }
    
    @Test
    fun testTextVariations() {
        // Test 2: Different text variations to see what's actually displayed
        composeTestRule.setContent {
            androidx.compose.material3.Text("🚌 5 stops")
        }
        
        // Try different text matching approaches
        composeTestRule.onNodeWithText("🚌 5 stops").assertIsDisplayed()
    }
    
    @Test
    fun testComponentStructure() {
        // Test 3: Check if components are actually being rendered
        composeTestRule.setContent {
            androidx.compose.material3.Surface {
                androidx.compose.material3.Text("Surface Text")
            }
        }
        
        composeTestRule.onNodeWithText("Surface Text").assertIsDisplayed()
    }
}
