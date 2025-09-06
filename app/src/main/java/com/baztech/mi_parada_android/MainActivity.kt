package com.baztech.mi_parada_android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.baztech.mi_parada_android.ui.theme.NavigationSelected
import com.baztech.mi_parada_android.ui.theme.NavigationUnselected
import com.baztech.mi_parada_android.ui.theme.NavigationSelectedBackground
import com.baztech.mi_parada_android.ui.theme.NavigationSelectedDark
import com.baztech.mi_parada_android.ui.theme.NavigationUnselectedDark
import com.baztech.mi_parada_android.ui.theme.NavigationSelectedBackgroundDark
import com.baztech.mi_parada_android.ui.theme.NavigationBarBackgroundDark
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.view.WindowManager
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.baztech.mi_parada_android.ui.screens.BusLinesScreen
import com.baztech.mi_parada_android.ui.screens.FavoritesScreen
import com.baztech.mi_parada_android.ui.screens.ExploreScreen
import com.baztech.mi_parada_android.utils.Logger
import com.baztech.mi_parada_android.utils.MapRecoveryManager
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import androidx.appcompat.app.AppCompatActivity
import android.view.LayoutInflater
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import com.baztech.mi_parada_android.R


class MainActivity : ComponentActivity() {
    // Declare a variable for MapView
    private lateinit var mapView: MapView
    
    // Permission launcher for location permissions
    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                Logger.info("Location permission granted in MainActivity", Logger.CATEGORY_PERMISSIONS)
                // Permission granted ✅ - trigger map centering
                triggerMapCentering()
            } else {
                Logger.warning("Location permission denied in MainActivity", Logger.CATEGORY_PERMISSIONS)
            }
        }
    
    // Callback to trigger map centering when permission is granted
    private var onLocationPermissionGranted: (() -> Unit)? = null
    
    fun setLocationPermissionCallback(callback: () -> Unit) {
        onLocationPermissionGranted = callback
    }
    
    private fun triggerMapCentering() {
        onLocationPermissionGranted?.invoke()
    }
    
    /**
     * Determines if status bar icons should be light based on current theme
     * @return true for dark icons (light theme), false for light icons (dark theme)
     */
    private fun shouldUseLightStatusBarIcons(): Boolean {
        val currentNightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return currentNightMode == Configuration.UI_MODE_NIGHT_NO // Light theme = dark icons
    }
    
    /**
     * Applies the correct status bar appearance based on current theme
     */
    private fun applyStatusBarAppearance() {
        val useLightIcons = shouldUseLightStatusBarIcons()
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = useLightIcons
            isAppearanceLightNavigationBars = useLightIcons
        }
        Logger.debug(
            "Applied status bar appearance - Light icons: $useLightIcons", 
            Logger.CATEGORY_SYSTEM
        )
    }
    
    /**
     * Sets up a global exception handler to catch MapLibre-specific errors
     * and prevent app crashes while logging the issues
     */
    private fun setupMapLibreErrorHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            when {
                // Handle MapLibre style loading errors with recovery
                MapRecoveryManager.shouldTriggerRecovery(throwable) -> {
                    Logger.warning(
                        "MapLibre error caught and handled gracefully. Triggering map recovery.",
                        Logger.CATEGORY_MAP,
                        throwable
                    )
                    
                    // Trigger map recovery to get the app back to working state
                    MapRecoveryManager.triggerRecovery("MapLibre style/annotation error")
                    
                    // Don't crash the app, recovery mechanism will handle it
                }
                
                // For all other exceptions, use the default handler
                else -> {
                    defaultHandler?.uncaughtException(thread, throwable)
                }
            }
        }
        
        Logger.info("MapLibre error handler configured", Logger.CATEGORY_SYSTEM)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Logger.info("MainActivity created")

        // Check if permission is already granted
        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            Logger.info("Location permission already granted", Logger.CATEGORY_PERMISSIONS)
            // Permission already granted, we'll trigger centering when ExploreScreen is ready
        } else {
            Logger.info("Requesting location permission", Logger.CATEGORY_PERMISSIONS)
            // Request permission
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }

        // Set up global exception handler for MapLibre errors
        setupMapLibreErrorHandler()

        // Configure edge-to-edge display with full transparency
        WindowCompat.setDecorFitsSystemWindows(window, false)
        
        // Force status bar and navigation bar to transparent - multiple approaches
        window.statusBarColor = 0x00000000 // Fully transparent
        window.navigationBarColor = 0x00000000 // Fully transparent
        
        // Additional status bar transparency settings
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        
        // Configure status bar appearance based on current theme
        applyStatusBarAppearance()

        // Init MapLibre AFTER setting up transparency
        MapLibre.getInstance(this)
        
        setContent {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Transparent
            ) {
                MiParadaApp(this)
            }
        }
        
        // Force status bar transparency after content is set
        window.statusBarColor = 0x00000000 // Fully transparent
        
        // Schedule additional transparency enforcement after a short delay
        // This handles cases where MapLibre or other components override our settings
        window.decorView.post {
            window.statusBarColor = 0x00000000
            window.navigationBarColor = 0x00000000
        }
        
        // Also schedule a delayed enforcement
        window.decorView.postDelayed({
            window.statusBarColor = 0x00000000
            window.navigationBarColor = 0x00000000
            Logger.info("Applied delayed status bar transparency", Logger.CATEGORY_SYSTEM)
        }, 500)
    }
    
    override fun onResume() {
        super.onResume()
        // Ensure status bar stays transparent when returning to activity
        window.statusBarColor = 0x00000000 // Fully transparent
        window.navigationBarColor = 0x00000000 // Fully transparent
        // Reapply status bar appearance in case theme changed
        applyStatusBarAppearance()
    }
    
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            // Ensure transparency when window gains focus
            window.statusBarColor = 0x00000000 // Fully transparent
            window.navigationBarColor = 0x00000000 // Fully transparent
            // Reapply status bar appearance
            applyStatusBarAppearance()
            Logger.debug("Applied status bar transparency on window focus", Logger.CATEGORY_SYSTEM)
        }
    }
}





@Composable
fun MiParadaApp(mainActivity: MainActivity) {
    var selectedTab by remember { mutableStateOf(0) }
    val isDarkTheme = isSystemInDarkTheme()
    
    // Dynamic colors based on theme
    val selectedColor = if (isDarkTheme) NavigationSelectedDark else NavigationSelected
    val unselectedColor = if (isDarkTheme) NavigationUnselectedDark else NavigationUnselected
    val selectedBackgroundColor = if (isDarkTheme) NavigationSelectedBackgroundDark else NavigationSelectedBackground
    val navigationBarBackgroundColor = if (isDarkTheme) NavigationBarBackgroundDark else MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
    

    
    
    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        // Main content with proper state preservation
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = androidx.compose.ui.Alignment.TopStart
        ) {
            // Always render ExploreScreen to preserve map state
            ExploreScreen(mainActivity)
            
            // Overlay other screens when selected
            AnimatedVisibility(
                visible = selectedTab != 0,
                enter = androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.fadeOut()
            ) {
                when (selectedTab) {
                    1 -> BusLinesScreen(PaddingValues(0.dp))
                    2 -> FavoritesScreen(PaddingValues(0.dp))
                }
            }
        }
        
        // Bottom navigation bar with proper insets
        Box(
            modifier = Modifier
                .align(androidx.compose.ui.Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            NavigationBar(
                modifier = Modifier.fillMaxWidth(),
                containerColor = navigationBarBackgroundColor,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    icon = { 
                        Icon(
                            Icons.Filled.LocationOn, 
                            contentDescription = stringResource(R.string.nav_explore),
                            tint = if (selectedTab == 0) selectedColor else unselectedColor
                        ) 
                    },
                    label = { 
                        Text(
                            stringResource(R.string.nav_explore),
                            color = if (selectedTab == 0) selectedColor else unselectedColor
                        ) 
                    },
                    selected = selectedTab == 0,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = selectedColor,
                        selectedTextColor = selectedColor,
                        indicatorColor = selectedBackgroundColor
                    ),
                    onClick = { 
                        selectedTab = 0
                        Logger.userAction("TAB_SELECTED", mapOf("tab" to "Explore", "tabIndex" to 0))
                    }
                )
                
                /**NavigationBarItem(
                    icon = { Icon(Icons.Filled.List, contentDescription = stringResource(R.string.nav_bus_lines)) },
                    label = { Text(stringResource(R.string.nav_bus_lines)) },
                    selected = selectedTab == 1,
                    onClick = { 
                        selectedTab = 1
                        Logger.userAction("TAB_SELECTED", mapOf("tab" to "BusLines", "tabIndex" to 1))
                    }
                )*/
                NavigationBarItem(
                    icon = { 
                        Icon(
                            painter = painterResource(id = R.drawable.star_24px), 
                            contentDescription = stringResource(R.string.nav_favorites),
                            tint = if (selectedTab == 2) selectedColor else unselectedColor
                        ) 
                    },
                    label = { 
                        Text(
                            stringResource(R.string.nav_favorites),
                            color = if (selectedTab == 2) selectedColor else unselectedColor
                        ) 
                    },
                    selected = selectedTab == 2,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = selectedColor,
                        selectedTextColor = selectedColor,
                        indicatorColor = selectedBackgroundColor
                    ),
                    onClick = { 
                        selectedTab = 2
                        Logger.userAction("TAB_SELECTED", mapOf("tab" to "Favorites", "tabIndex" to 2))
                    }
                )
            }
        }
    }
}
