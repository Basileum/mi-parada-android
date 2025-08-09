package com.baztech.mi_parada_android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.baztech.mi_parada_android.ui.screens.BusLinesScreen
import com.baztech.mi_parada_android.ui.screens.ExploreScreen
import com.baztech.mi_parada_android.ui.screens.FavoritesScreen
import com.baztech.mi_parada_android.ui.screens.MapLibreWithLocationComponent
import com.baztech.mi_parada_android.utils.Logger
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import androidx.appcompat.app.AppCompatActivity
import android.view.LayoutInflater
import androidx.compose.ui.viewinterop.AndroidView


class MainActivity : ComponentActivity() {
    // Declare a variable for MapView
    private lateinit var mapView: MapView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Logger.info("MainActivity created")

        // Init MapLibre
        MapLibre.getInstance(this)

        
        
        setContent {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MiParadaApp()
                }

            
        }

    }
    
}




@Composable
fun MiParadaApp() {
    var selectedTab by remember { mutableStateOf(0) }
    
    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.LocationOn, contentDescription = "Explore") },
                    label = { Text("Explore") },
                    selected = selectedTab == 0,
                    onClick = { 
                        selectedTab = 0
                        Logger.userAction("TAB_SELECTED", mapOf("tab" to "Explore", "tabIndex" to 0))
                    }
                )
                
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.List, contentDescription = "Bus Lines") },
                    label = { Text("Bus Lines") },
                    selected = selectedTab == 1,
                    onClick = { 
                        selectedTab = 1
                        Logger.userAction("TAB_SELECTED", mapOf("tab" to "BusLines", "tabIndex" to 1))
                    }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.Favorite, contentDescription = "Favorites") },
                    label = { Text("Favorites") },
                    selected = selectedTab == 2,
                    onClick = { 
                        selectedTab = 2
                        Logger.userAction("TAB_SELECTED", mapOf("tab" to "Favorites", "tabIndex" to 2))
                    }
                )
            }
        }
    ) { paddingValues ->
        when (selectedTab) {
            0 -> MapLibreWithLocationComponent()
            1 -> BusLinesScreen(paddingValues)
            2 -> FavoritesScreen(paddingValues)
        }
    }
}
