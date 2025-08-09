package com.baztech.mi_parada_android.ui.screens

import android.Manifest
import android.graphics.Color
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.baztech.mi_parada_android.R
import com.baztech.mi_parada_android.ui.theme.LocationTheme
import com.baztech.mi_parada_android.utils.Logger
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.Style
import org.ramani.compose.CameraPosition
import org.ramani.compose.LocationRequestProperties
import org.ramani.compose.LocationStyling
import org.ramani.compose.MapLibre

@Composable
fun MapLibreWithLocationComponent() {
    Logger.debug("MapLibreWithLocationComponent: Composable started", Logger.CATEGORY_MAP)

    val context = LocalContext.current
    val locationPropertiesState = rememberSaveable { mutableStateOf(LocationRequestProperties()) }

    val locationPermissionRequest = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        Logger.debug("Location permission result received", Logger.CATEGORY_PERMISSIONS)

        val fineLocationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseLocationGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        Logger.permission(Manifest.permission.ACCESS_FINE_LOCATION, fineLocationGranted)
        Logger.permission(Manifest.permission.ACCESS_COARSE_LOCATION, coarseLocationGranted)

        if (fineLocationGranted || coarseLocationGranted) {
            Logger.info("Location permissions granted, enabling location services", Logger.CATEGORY_LOCATION)
            locationPropertiesState.value = LocationRequestProperties()
            Logger.info("Location properties state: ${locationPropertiesState.value}", Logger.CATEGORY_LOCATION)
        } else {
            Logger.warning("Location permissions denied, location services disabled", Logger.CATEGORY_LOCATION)
        }
    }

    LaunchedEffect(Unit) {
        Logger.debug("Requesting location permissions", Logger.CATEGORY_PERMISSIONS)
        locationPermissionRequest.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    val cameraPosition = rememberSaveable { mutableStateOf(CameraPosition(zoom = 14.0)) }
    val userLocation = rememberSaveable { mutableStateOf(Location(null)) }
    val cameraMode = rememberSaveable { mutableIntStateOf(CameraMode.NONE) } // Allow free exploration by default
    val renderMode = rememberSaveable { mutableIntStateOf(RenderMode.COMPASS) }
    val isInitialLocationSet = remember { mutableStateOf(false) } // Track if we've set initial location

    Logger.debug(
        "Initializing map state - Camera mode: ${cameraMode.intValue}, Render mode: ${renderMode.intValue}",
        Logger.CATEGORY_MAP
    )
    Logger.debug(
        "User location: ${userLocation.value.latitude}, ${userLocation.value.longitude}",
        Logger.CATEGORY_LOCATION
    )
    val styleUrl = "https://tiles.versatiles.org/assets/styles/colorful/style.json"
    Logger.info("Loading map style from URL: $styleUrl", Logger.CATEGORY_MAP)
    val styleBuilder = Style.Builder().fromUri(styleUrl)

    // Use throttled location logging to prevent spam and handle initial positioning
    SideEffect {
        val currentLocation = userLocation.value
        if (currentLocation.latitude != 0.0 && currentLocation.longitude != 0.0) {
            Logger.locationThrottled(
                currentLocation.latitude,
                currentLocation.longitude,
                if (currentLocation.hasAccuracy()) currentLocation.accuracy else null
            )
            
            // Set initial camera position to user location only once
            if (!isInitialLocationSet.value) {
                Logger.info("Setting initial camera position to user location", Logger.CATEGORY_MAP)
                cameraPosition.value = CameraPosition(cameraPosition.value).apply {
                    this.target = LatLng(currentLocation.latitude, currentLocation.longitude)
                    this.zoom = 14.0
                }
                isInitialLocationSet.value = true
            }
        }
    }

    LocationTheme {
        Logger.debug("Rendering MapLibre UI", Logger.CATEGORY_MAP)

        Box {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                MapLibre(
                    modifier = Modifier.fillMaxSize(),
                    styleBuilder = styleBuilder,
                    cameraPosition = cameraPosition.value,
                    locationRequestProperties = locationPropertiesState.value,
                    locationStyling = LocationStyling(
                        enablePulse = true,
                        pulseColor = Color.YELLOW,
                    ),
                    userLocation = userLocation,
                    cameraMode = cameraMode,
                    renderMode = renderMode.intValue,
                )
            }
            
            // My Location FAB positioned in top-right corner
            FloatingActionButton(
                onClick = {
                    val currentLat = userLocation.value.latitude
                    val currentLng = userLocation.value.longitude
                    
                    Logger.userAction("My Location FAB clicked", mapOf(
                        "user_lat" to currentLat,
                        "user_lng" to currentLng
                    ))
                    
                    if (currentLat != 0.0 && currentLng != 0.0) {
                        Logger.mapEvent("Map centered on user location via FAB", mapOf(
                            "latitude" to currentLat,
                            "longitude" to currentLng,
                            "previous_tracking_mode" to cameraMode.intValue
                        ))
                        cameraPosition.value = CameraPosition(cameraPosition.value).apply {
                            this.target = LatLng(currentLat, currentLng)
                            this.zoom = 16.0 // Zoom in a bit when centering
                        }
                        // Keep tracking disabled to allow user to explore after centering
                        if (cameraMode.intValue != CameraMode.NONE) {
                            Logger.info("Disabling location tracking after manual center", Logger.CATEGORY_MAP)
                            cameraMode.intValue = CameraMode.NONE
                        }
                    } else {
                        Logger.warning(
                            "My Location FAB pressed but user location is not available", 
                            Logger.CATEGORY_LOCATION
                        )
                    }
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(56.dp),
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "My Location",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
            
            Column(
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Button(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    onClick = {
                        val newMode = if (renderMode.value == RenderMode.COMPASS) RenderMode.NORMAL else RenderMode.COMPASS
                        Logger.userAction(
                            "Render mode changed",
                            mapOf(
                                "from" to renderMode.value,
                                "to" to newMode
                            )
                        )
                        Logger.mapEvent("Render mode toggle", mapOf("new_mode" to newMode))
                        renderMode.value = newMode
                    }
                ) {
                    if (renderMode.value == RenderMode.COMPASS) {
                        Text("RenderMode.NORMAL")
                    } else {
                        Text("RenderMode.COMPASS")
                    }
                }
                Button(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    onClick = {
                        val newCameraMode = if (cameraMode.intValue == CameraMode.NONE) {
                            CameraMode.TRACKING_GPS
                        } else {
                            CameraMode.NONE
                        }
                        Logger.userAction(
                            "Camera tracking mode changed",
                            mapOf(
                                "from" to cameraMode.intValue,
                                "to" to newCameraMode
                            )
                        )
                        Logger.mapEvent(
                            "Camera tracking toggle",
                            mapOf(
                                "tracking_enabled" to (newCameraMode != CameraMode.NONE)
                            )
                        )
                        cameraMode.intValue = newCameraMode
                    },
                ) {
                    if (cameraMode.intValue == CameraMode.NONE) {
                        Text(text = "Enable Location Tracking")
                    } else {
                        Text(text = "Disable Location Tracking")
                    }
                }
                Button(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    onClick = {
                        val currentLat = userLocation.value.latitude
                        val currentLng = userLocation.value.longitude

                        Logger.userAction(
                            "Center camera on user location",
                            mapOf(
                                "user_lat" to currentLat,
                                "user_lng" to currentLng
                            )
                        )

                        if (currentLat != 0.0 && currentLng != 0.0) {
                            Logger.mapEvent(
                                "Camera centered on location",
                                mapOf(
                                    "latitude" to currentLat,
                                    "longitude" to currentLng
                                )
                            )
                            cameraPosition.value = CameraPosition(cameraPosition.value).apply {
                                this.target = LatLng(currentLat, currentLng)
                            }
                        } else {
                            Logger.warning(
                                "Attempted to center camera but user location is not available",
                                Logger.CATEGORY_LOCATION
                            )
                        }
                    },
                ) {
                    Text(text = "Center on device location")
                }
            }
        }
    }
}