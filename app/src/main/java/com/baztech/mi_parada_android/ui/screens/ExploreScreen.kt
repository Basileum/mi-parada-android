package com.baztech.mi_parada_android.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.baztech.mi_parada_android.utils.Logger
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*

// Madrid coordinates (Plaza de Sol)
private val MADRID_CENTER = LatLng(40.4168, -3.7038)

// Madrid boundaries (approximate)
private val MADRID_BOUNDS = object {
    val north = 40.5
    val south = 40.3
    val east = -3.6
    val west = -3.8
}

@Composable
fun ExploreScreen(paddingValues: PaddingValues) {
    val context = LocalContext.current
    var userLocation by remember { mutableStateOf<LatLng?>(null) }
    var isInMadrid by remember { mutableStateOf(true) }
    var showLocationWarning by remember { mutableStateOf(false) }
    var hasLocationPermission by remember { mutableStateOf(false) }
    
    // Log screen navigation
    LaunchedEffect(Unit) {
        Logger.navigation("ExploreScreen")
    }
    
    // Check location permission
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasLocationPermission = isGranted
        Logger.permission(Manifest.permission.ACCESS_FINE_LOCATION, isGranted)
        
        if (isGranted) {
            Logger.info("Location permission granted, getting user location")
            getUserLocation(context) { location ->
                userLocation = location
                isInMadrid = isLocationInMadrid(location)
                showLocationWarning = !isInMadrid
                
                Logger.location(location.latitude, location.longitude)
                Logger.mapEvent("USER_LOCATION_DETECTED", mapOf(
                    "isInMadrid" to isInMadrid,
                    "latitude" to location.latitude,
                    "longitude" to location.longitude
                ))
                
                if (!isInMadrid) {
                    Logger.warning("User detected outside Madrid", Logger.CATEGORY_LOCATION)
                }
            }
        } else {
            Logger.warning("Location permission denied", Logger.CATEGORY_PERMISSIONS)
        }
    }
    
    // Request permission on first load
    LaunchedEffect(Unit) {
        Logger.info("Checking location permission on ExploreScreen load")
        when (PackageManager.PERMISSION_GRANTED) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) -> {
                hasLocationPermission = true
                Logger.info("Location permission already granted")
                getUserLocation(context) { location ->
                    userLocation = location
                    isInMadrid = isLocationInMadrid(location)
                    showLocationWarning = !isInMadrid
                    
                    Logger.location(location.latitude, location.longitude)
                    Logger.mapEvent("USER_LOCATION_DETECTED", mapOf(
                        "isInMadrid" to isInMadrid,
                        "latitude" to location.latitude,
                        "longitude" to location.longitude
                    ))
                }
            }
            else -> {
                Logger.info("Requesting location permission")
                permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
    ) {
        // Location warning banner
        if (showLocationWarning) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = "Warning",
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "We detected you're outside Madrid. Showing Madrid center.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
        
        // Map
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            // Fallback text if map fails to load
            if (userLocation == null && !hasLocationPermission) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = "Location",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Location permission required",
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Please grant location permission to see the map",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val cameraPositionState = rememberCameraPositionState {
                    position = CameraPosition.fromLatLngZoom(
                        if (isInMadrid && userLocation != null) userLocation!! else MADRID_CENTER,
                        18f  // Zoom level for ~100m view
                    )
                }
                
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    properties = MapProperties(
                        isMyLocationEnabled = hasLocationPermission && isInMadrid
                    ),
                    onMapLoaded = {
                        Logger.info("Google Map loaded successfully")
                    },
                    onMapClick = { latLng ->
                        Logger.debug("Map clicked at: ${latLng.latitude}, ${latLng.longitude}")
                    }
                ) {
                    // Add user location marker
                    userLocation?.let { location ->
                        Marker(
                            state = MarkerState(position = location),
                            title = "Your Location",
                            snippet = "Lat: ${location.latitude}, Lng: ${location.longitude}"
                        )
                    }
                    
                    // Add a marker for Madrid center if user is outside Madrid
                    if (!isInMadrid) {
                        Marker(
                            state = MarkerState(position = MADRID_CENTER),
                            title = "Madrid Center",
                            snippet = "Plaza de Sol"
                        )
                    }
                }
            }
        }
    }
}

private fun getUserLocation(context: Context, onLocationReceived: (LatLng) -> Unit) {
    val startTime = System.currentTimeMillis()
    Logger.info("Getting user location")
    
    val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
    
    if (ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    ) {
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            location?.let {
                val duration = System.currentTimeMillis() - startTime
                Logger.performance("getUserLocation", duration)
                Logger.location(it.latitude, it.longitude, it.accuracy)
                onLocationReceived(LatLng(it.latitude, it.longitude))
            } ?: run {
                Logger.warning("Location is null, using default location")
                onLocationReceived(MADRID_CENTER)
            }
        }.addOnFailureListener { exception ->
            Logger.logError("Failed to get user location", exception, Logger.CATEGORY_LOCATION)
            onLocationReceived(MADRID_CENTER)
        }
    } else {
        Logger.warning("Location permission not granted, using default location")
        onLocationReceived(MADRID_CENTER)
    }
}

private fun isLocationInMadrid(location: LatLng): Boolean {
    val isInMadrid = location.latitude in MADRID_BOUNDS.south..MADRID_BOUNDS.north &&
                     location.longitude in MADRID_BOUNDS.west..MADRID_BOUNDS.east
    Logger.debug("isInMadrid: $isInMadrid")
    Logger.debug("Location Madrid check: $isInMadrid (lat: ${location.latitude}, lng: ${location.longitude})", Logger.CATEGORY_LOCATION)
    
    return isInMadrid
}
