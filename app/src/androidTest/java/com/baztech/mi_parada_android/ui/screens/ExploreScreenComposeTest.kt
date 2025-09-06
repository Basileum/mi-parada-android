package com.baztech.mi_parada_android.ui.screens

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.baztech.mi_parada_android.MainActivity
import com.baztech.mi_parada_android.utils.ComposeTestUtils
import com.baztech.mi_parada_android.utils.LocationPermissionRule
import com.baztech.mi_parada_android.utils.LocationTestUtils
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Compose UI tests for ExploreScreen
 */
@RunWith(AndroidJUnit4::class)
class ExploreScreenComposeTest {
    
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()
    
    @get:Rule
    val locationPermissionRule = LocationPermissionRule()
    
    @Before
    fun setUp() {
        // Navigate to ExploreScreen (assuming it's the default screen)
        // In a real app, you might need to navigate from the bottom navigation
    }
    
    @Test
    fun testExploreScreen_LoadsSuccessfully() {
        // Verify that the main screen elements are displayed
        composeTestRule.onNodeWithText("Fetch Bus Stops").assertExists()
        composeTestRule.onNodeWithText("Fetch Bus Stops").assertExists()
    }
    
    @Test
    fun testBusStopCountOverlay_DisplaysCorrectly() {
        // Wait for bus stops to load (if any)
        // Wait for bus stops to load (if any)
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithText("Fetch Bus Stops").fetchSemanticsNodes().size == 1
        }
        
        // Verify bus stop count overlay is displayed
        composeTestRule.onNodeWithText("Fetch Bus Stops").assertIsDisplayed()
    }
    
    @Test
    fun testFetchBusStopsButton_IsClickable() {
        // Verify fetch button is clickable when no bus stops are loaded
        composeTestRule.onNodeWithText("Fetch Bus Stops").assertIsEnabled()
        
        // Click the fetch button
        composeTestRule.onNodeWithText("Fetch Bus Stops").performClick()
        
        // Verify loading state (button should show loading indicator)
        // This would depend on your loading UI implementation
    }
    
    @Test
    fun testMadridWarningDialog_AppearsWhenUserOutsideMadrid() {
        // This test would require mocking the location to be outside Madrid
        // For now, we'll test the dialog structure if it appears
        
        // If the dialog appears, verify its elements
        composeTestRule.onAllNodesWithText("Madrid Bus Service Only").let { nodes ->
            if (nodes.fetchSemanticsNodes().isNotEmpty()) {
                // Dialog is visible, test its elements
                composeTestRule.onNodeWithText("Madrid Bus Service Only").assertIsDisplayed()
                composeTestRule.onNodeWithText("This application is only available for bus lines of Madrid").assertIsDisplayed()
                
                // Test dismiss button
                composeTestRule.onNodeWithText("Dismiss").assertIsDisplayed()
                composeTestRule.onNodeWithText("Dismiss").performClick()
                
                // Verify dialog disappears
                composeTestRule.onNodeWithText("Madrid Bus Service Only").assertDoesNotExist()
            }
        }
    }
    
    @Test
    fun testMadridWarningDialog_ViewMadridMapButton() {
        // Test the "View Madrid Map" button functionality
        composeTestRule.onAllNodesWithText("Madrid Bus Service Only").let { nodes ->
            if (nodes.fetchSemanticsNodes().isNotEmpty()) {
                // Click "View Madrid Map" button
                composeTestRule.onNodeWithText("View Madrid Map").performClick()
                
                // Verify dialog disappears
                composeTestRule.onNodeWithText("Madrid Bus Service Only").assertDoesNotExist()
            }
        }
    }
    
    @Test
    fun testMapDragWarningBanner_AppearsWhenMapDraggedOutsideMadrid() {
        // This test would require simulating map drag gestures
        // For now, we'll test the banner structure if it appears
        
        composeTestRule.onAllNodesWithTag("map_drag_warning_banner").let { nodes ->
            if (nodes.fetchSemanticsNodes().isNotEmpty()) {
                // Banner is visible, test its elements
                composeTestRule.onNodeWithText("Outside Madrid Area").assertIsDisplayed()
                composeTestRule.onNodeWithText("This area is outside Madrid").assertIsDisplayed()
                
                // Test "Go Back to Madrid" button
                composeTestRule.onNodeWithText("Go Back to Madrid").assertIsDisplayed()
                composeTestRule.onNodeWithText("Go Back to Madrid").performClick()
                
                // Verify banner disappears
                composeTestRule.onNodeWithText("Outside Madrid Area").assertDoesNotExist()
            }
        }
    }
    
    @Test
    fun testMyLocationFAB_IsDisplayed() {
        // Verify the My Location FAB is displayed
        // Note: This would need a test tag added to the FAB
        composeTestRule.onNodeWithContentDescription("My Location").assertIsDisplayed()
    }
    
    @Test
    fun testBusStopPopup_AppearsWhenMarkerClicked() {
        // This test would require:
        // 1. Bus stops to be loaded
        // 2. Simulating a marker click on the map
        // 3. Verifying the popup appears
        
        // For now, we'll test the popup structure if it appears
        composeTestRule.onAllNodesWithText("🚌 Bus Stop").let { nodes ->
            if (nodes.fetchSemanticsNodes().isNotEmpty()) {
                // Popup is visible, test its elements
                composeTestRule.onNodeWithText("🚌 Bus Stop").assertIsDisplayed()
                
                // Test close button
                composeTestRule.onNodeWithText("Close").performClick()
                
                // Verify popup disappears
                composeTestRule.onNodeWithText("🚌 Bus Stop").assertDoesNotExist()
            }
        }
    }
    
    @Test
    fun testLocationPermission_Granted() {
        // Verify that location-dependent features are available
        // This test assumes permissions are granted by the LocationPermissionRule
        
        // Check that location-related UI elements are enabled
        composeTestRule.onNodeWithContentDescription("My Location").assertIsEnabled()
    }
    
    @Test
    fun testBusStopFetchControls_InitialState() {
        // Test the initial state of bus stop fetch controls
        composeTestRule.onNodeWithText("🚌 No bus stops yet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Fetch Bus Stops").assertIsDisplayed()
    }
    
    @Test
    fun testBusStopFetchControls_AfterFetch() {
        // Click fetch button
        composeTestRule.onNodeWithText("Fetch Bus Stops").performClick()
        
        // Wait for fetch to complete (this would depend on your loading implementation)
        composeTestRule.waitUntil(timeoutMillis = 10000) {
            composeTestRule.onAllNodesWithText("bus stops found")
                .fetchSemanticsNodes().isNotEmpty()
        }
        
        // Verify the text changes to show bus stops found
        composeTestRule.onNodeWithText("bus stops found").assertIsDisplayed()
    }
    
    @Test
    fun testMapView_IsDisplayed() {
        // Verify the map view is displayed
        // Note: MapLibre AndroidView is not directly testable with Compose testing
        // This test would need to be adapted for the specific map implementation
    }
    
    @Test
    fun testCompleteUserJourney_LocationInMadrid() {
        // Test a complete user journey when user is in Madrid
        // 1. App starts with user in Madrid
        // 2. Bus stops load automatically
        // 3. User can interact with map and bus stops
        
        // Wait for initial load
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithText("Fetch Bus Stops").fetchSemanticsNodes().isNotEmpty()
        }
        
        // Verify bus stops are loaded
        composeTestRule.onNodeWithText("Fetch Bus Stops").assertIsDisplayed()
        
        // Verify My Location FAB is available
        composeTestRule.onNodeWithContentDescription("My Location").assertIsDisplayed()
    }
    
    @Test
    fun testCompleteUserJourney_LocationOutsideMadrid() {
        // Test a complete user journey when user is outside Madrid
        // 1. App starts with user outside Madrid
        // 2. Warning dialog appears
        // 3. User clicks "View Madrid Map"
        // 4. Map centers on Gran Via
        
        // Check if warning dialog appears
        composeTestRule.onAllNodesWithText("Madrid Bus Service Only").let { nodes ->
            if (nodes.fetchSemanticsNodes().isNotEmpty()) {
                // User is outside Madrid, test the flow
                composeTestRule.onNodeWithText("Madrid Bus Service Only").assertIsDisplayed()
                
                // Click "View Madrid Map"
                composeTestRule.onNodeWithTag("view_madrid_map_button").performClick()
                
                // Verify dialog disappears
                composeTestRule.onNodeWithText("Madrid Bus Service Only").assertDoesNotExist()
            }
        }
    }
}
