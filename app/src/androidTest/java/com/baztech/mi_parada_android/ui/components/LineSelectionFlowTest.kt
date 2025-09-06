package com.baztech.mi_parada_android.ui.components

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.baztech.mi_parada_android.models.BusLine
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.*

@RunWith(AndroidJUnit4::class)
class LineSelectionFlowTest {
    
    @get:Rule
    val composeTestRule = createComposeRule()
    
    private val testBusLines = listOf(
        BusLine("1", "1", "Atocha", "Plaza de Castilla", "#FF0000", "#FFFFFF"),
        BusLine("2", "2", "Moncloa", "Cuatro Caminos", "#00FF00", "#FFFFFF"),
        BusLine("3", "3", "Príncipe Pío", "Villaverde", "#0000FF", "#FFFFFF")
    )
    
    @Test
    fun testLineSelectionDialog_ShowsCorrectLines() {
        // Given
        val lines = listOf("1", "2", "3")
        var selectedLines: List<String>? = null
        
        // When
        composeTestRule.setContent {
            LineSelectionDialog(
                lines = lines,
                busLines = testBusLines,
                busStopName = "Test Bus Stop",
                onDismiss = { },
                onLinesSelected = { selectedLines = it }
            )
        }
        
        // Then
        composeTestRule.onNodeWithText("Select Bus Lines").assertIsDisplayed()
        composeTestRule.onNodeWithText("Select the bus line(s) you want to save as favorite(s) for the bus stop \"Test Bus Stop\"").assertIsDisplayed()
        
        // Check that all lines are displayed
        composeTestRule.onNodeWithText("1").assertIsDisplayed()
        composeTestRule.onNodeWithText("2").assertIsDisplayed()
        composeTestRule.onNodeWithText("3").assertIsDisplayed()
        
        // Check that confirm button is disabled (no lines selected by default)
        composeTestRule.onNodeWithText("Confirm").assertIsNotEnabled()
    }
    
    @Test
    fun testLineSelectionDialog_UserCanSelectSpecificLines() {
        // Given
        val lines = listOf("1", "2", "3")
        var selectedLines: List<String>? = null
        
        // When
        composeTestRule.setContent {
            LineSelectionDialog(
                lines = lines,
                busLines = testBusLines,
                busStopName = "Test Bus Stop",
                onDismiss = { },
                onLinesSelected = { selectedLines = it }
            )
        }
        
        // Select lines 1 and 3
        composeTestRule.onNodeWithText("1").performClick()
        composeTestRule.onNodeWithText("3").performClick()
        
        // Confirm selection
        composeTestRule.onNodeWithText("Confirm").performClick()
        
        // Then
        assertNotNull(selectedLines)
        assertEquals(2, selectedLines!!.size)
        assertTrue(selectedLines!!.contains("1"))
        assertFalse(selectedLines!!.contains("2"))
        assertTrue(selectedLines!!.contains("3"))
    }
    
    @Test
    fun testLineSelectionDialog_UserCannotDeselectAllLines() {
        // Given
        val lines = listOf("1", "2")
        var selectedLines: List<String>? = null
        
        // When
        composeTestRule.setContent {
            LineSelectionDialog(
                lines = lines,
                busLines = testBusLines,
                busStopName = "Test Bus Stop",
                onDismiss = { },
                onLinesSelected = { selectedLines = it }
            )
        }
        
        // Select line 1 first, then try to deselect it (should not work as it's the last selected line)
        composeTestRule.onNodeWithText("1").performClick()
        composeTestRule.onNodeWithText("1").performClick()
        
        // Confirm selection
        composeTestRule.onNodeWithText("Confirm").performClick()
        
        // Then - line 1 should still be selected
        assertNotNull(selectedLines)
        assertEquals(1, selectedLines!!.size)
        assertTrue(selectedLines!!.contains("1"))
    }
    
    @Test
    fun testLineSelectionDialog_CancelDismissesDialog() {
        // Given
        val lines = listOf("1", "2", "3")
        var dismissed = false
        
        // When
        composeTestRule.setContent {
            LineSelectionDialog(
                lines = lines,
                busLines = testBusLines,
                busStopName = "Test Bus Stop",
                onDismiss = { dismissed = true },
                onLinesSelected = { }
            )
        }
        
        // Click cancel
        composeTestRule.onNodeWithText("Cancel").performClick()
        
        // Then
        assertTrue(dismissed)
    }
    
    @Test
    fun testLineSelectionDialog_MaximumTwoLines() {
        // Given
        val lines = listOf("1", "2", "3", "4")
        var selectedLines: List<String>? = null
        
        // When
        composeTestRule.setContent {
            LineSelectionDialog(
                lines = lines,
                busLines = testBusLines,
                busStopName = "Test Bus Stop",
                onDismiss = { },
                onLinesSelected = { selectedLines = it }
            )
        }
        
        // Select first two lines
        composeTestRule.onNodeWithText("1").performClick()
        composeTestRule.onNodeWithText("2").performClick()
        
        // Try to select a third line (should show toast and not add)
        composeTestRule.onNodeWithText("3").performClick()
        
        // Confirm selection
        composeTestRule.onNodeWithText("Confirm").performClick()
        
        // Then - only 2 lines should be selected
        assertNotNull(selectedLines)
        assertEquals(2, selectedLines!!.size)
        assertTrue(selectedLines!!.contains("1"))
        assertTrue(selectedLines!!.contains("2"))
        assertFalse(selectedLines!!.contains("3"))
        assertFalse(selectedLines!!.contains("4"))
    }
}
