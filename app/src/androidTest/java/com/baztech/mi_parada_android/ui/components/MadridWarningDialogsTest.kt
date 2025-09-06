package com.baztech.mi_parada_android.ui.components

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Tests for Madrid warning dialogs
 */
@RunWith(AndroidJUnit4::class)
class MadridWarningDialogsTest {
    
    @get:Rule
    val composeTestRule = createComposeRule()
    
    @Test
    fun testMadridLocationWarningDialog_DisplaysCorrectly() {
        var dismissClicked = false
        var viewMadridMapClicked = false
        
        composeTestRule.setContent {
            MadridLocationWarningDialog(
                onDismiss = { dismissClicked = true },
                onViewMadridMap = { viewMadridMapClicked = true }
            )
        }
        
        // Verify dialog elements are displayed
        composeTestRule.onNodeWithText("Madrid Bus Service Only").assertIsDisplayed()
        composeTestRule.onNodeWithText("Madrid Bus Service Only").assertIsDisplayed()
        composeTestRule.onNodeWithText("This application is only available for bus lines of Madrid").assertIsDisplayed()
        
        // Verify buttons are displayed
        composeTestRule.onNodeWithText("Dismiss").assertIsDisplayed()
        composeTestRule.onNodeWithText("View Madrid Map").assertIsDisplayed()
        
        // Test dismiss button
        composeTestRule.onNodeWithText("Dismiss").performClick()
        assert(dismissClicked) { "Dismiss button should trigger onDismiss callback" }
    }
    
    @Test
    fun testMadridLocationWarningDialog_ViewMadridMapButton() {
        var viewMadridMapClicked = false
        
        composeTestRule.setContent {
            MadridLocationWarningDialog(
                onDismiss = { },
                onViewMadridMap = { viewMadridMapClicked = true }
            )
        }
        
        // Test "View Madrid Map" button
        composeTestRule.onNodeWithText("View Madrid Map").performClick()
        assert(viewMadridMapClicked) { "View Madrid Map button should trigger onViewMadridMap callback" }
    }
    
    @Test
    fun testMapDragWarningBanner_DisplaysCorrectly() {
        var goBackToMadridClicked = false
        
        composeTestRule.setContent {
            MapDragWarningBanner(
                onGoBackToMadrid = { goBackToMadridClicked = true }
            )
        }
        
        // Verify banner elements are displayed
        composeTestRule.onNodeWithText("Outside Madrid Area").assertIsDisplayed()
        composeTestRule.onNodeWithText("Outside Madrid Area").assertIsDisplayed()
        composeTestRule.onNodeWithText("This area is outside Madrid").assertIsDisplayed()
        
        // Verify button is displayed
        composeTestRule.onNodeWithText("Go Back to Madrid").assertIsDisplayed()
        
        // Test "Go Back to Madrid" button
        composeTestRule.onNodeWithText("Go Back to Madrid").performClick()
        assert(goBackToMadridClicked) { "Go Back to Madrid button should trigger onGoBackToMadrid callback" }
    }
    
    @Test
    fun testMapDragWarningBanner_ButtonText() {
        composeTestRule.setContent {
            MapDragWarningBanner(
                onGoBackToMadrid = { }
            )
        }
        
        // Verify button text
        composeTestRule.onNodeWithText("Go Back to Madrid").assertIsDisplayed()
    }
    
    @Test
    fun testMadridLocationWarningDialog_ButtonText() {
        composeTestRule.setContent {
            MadridLocationWarningDialog(
                onDismiss = { },
                onViewMadridMap = { }
            )
        }
        
        // Verify button texts
        composeTestRule.onNodeWithText("Dismiss").assertIsDisplayed()
        composeTestRule.onNodeWithText("View Madrid Map").assertIsDisplayed()
    }
}
