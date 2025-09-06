package com.baztech.mi_parada_android.ui.screens

import android.location.Location
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.isSystemInDarkTheme
import com.baztech.mi_parada_android.managers.BusStopsManager
import com.baztech.mi_parada_android.services.CredentialStorageService
import com.baztech.mi_parada_android.ui.components.*
import com.baztech.mi_parada_android.ui.components.BusStopData
import com.baztech.mi_parada_android.ui.map.BusStopMapManager
import com.baztech.mi_parada_android.ui.map.MapManager
import com.baztech.mi_parada_android.ui.theme.LocationTheme
import com.baztech.mi_parada_android.utils.LocationPermissionManager
import com.baztech.mi_parada_android.utils.Logger
import com.baztech.mi_parada_android.utils.MadridLocationUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.maplibre.android.annotations.Marker
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

@Composable
fun ExploreScreen(mainActivity: com.baztech.mi_parada_android.MainActivity) {
    Logger.debug("ExploreScreen: Composable started", Logger.CATEGORY_MAP)

    val context = LocalContext.current
    val busStopsManager = remember { BusStopsManager(context) }
    val credentialStorage = remember { CredentialStorageService(context) }
    val locationPermissionManager = remember { LocationPermissionManager(context, credentialStorage) }
    val mapManager = remember { MapManager() }
    val busStopMapManager = remember { BusStopMapManager(context) }
    
    // Check permission state directly - must be declared before LaunchedEffect that uses it
    val isLocationPermissionGranted = remember { mutableStateOf(credentialStorage.isLocationPermissionGranted()) }
    
    // Register callback with MainActivity for permission granted events
    LaunchedEffect(Unit) {
        mainActivity.setLocationPermissionCallback {
            Logger.info("Permission granted callback received - triggering map centering", Logger.CATEGORY_LOCATION)
            // Update the permission state to trigger the LaunchedEffect that handles map centering
            isLocationPermissionGranted.value = true
        }
    }

    // State management
    val selectedBusStop = remember { mutableStateOf<BusStopData?>(null) }
    val cameraPosition = rememberSaveable {
        mutableStateOf(
            CameraPosition.Builder()
                .target(MadridLocationUtils.MADRID_CENTER)
                .zoom(16.0)
                .build()
        )
    }
    val userLocation = rememberSaveable {
        mutableStateOf(credentialStorage.getLastKnownLocation() ?: Location(null))
    }
    val isInitialLocationSet = remember { mutableStateOf(false) }
    val lastBusStopsFetchLocation = remember { mutableStateOf<Location?>(null) }
    
    // Debug: Log initial state
    Logger.info("ExploreScreen initialized - Permission granted: ${isLocationPermissionGranted.value}, Initial location set: ${isInitialLocationSet.value}", Logger.CATEGORY_MAP)
    
    // Helper function to calculate distance between two locations
    fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val results = FloatArray(1)
        android.location.Location.distanceBetween(lat1, lon1, lat2, lon2, results)
        return results[0]
    }
    
    // Helper function to check if we should fetch bus stops based on distance
    fun shouldFetchBusStops(currentLocation: Location): Boolean {
        val lastFetchLocation = lastBusStopsFetchLocation.value
        return if (lastFetchLocation == null) {
            true // First time, always fetch
        } else {
            val distance = calculateDistance(
                currentLocation.latitude, currentLocation.longitude,
                lastFetchLocation.latitude, lastFetchLocation.longitude
            )
            distance > 50.0f // Only fetch if moved more than 50 meters
        }
    }
    

    // Bus stops state
    val busStops = remember { mutableStateListOf<Map<String, Any>>() }
    val isLoadingBusStops = remember { mutableStateOf(false) }
    val isMapStyleLoaded = remember { mutableStateOf(false) }
    
    // MapLibre state
    val mapLibreMapRef = remember { mutableStateOf<MapLibreMap?>(null) }
    val busStopMarkers = remember { mutableStateListOf<Marker>() }
    
    // Madrid location state
    val showMadridWarning = remember { mutableStateOf(false) }
    val isUserInMadrid = remember { mutableStateOf(true) }
    val showMapDragWarning = remember { mutableStateOf(false) }
    val currentMapCenter = remember { mutableStateOf(MadridLocationUtils.MADRID_CENTER) }
    val showNearestBusStopButton = remember { mutableStateOf(false) }
    val isSearchingNearestBusStop = remember { mutableStateOf(false) }

    // Helper function to set up location listener for initial centering
    fun setupLocationListenerForInitialCentering(mapLibreMap: MapLibreMap) {
        Logger.info("Setting up location listener for initial centering", Logger.CATEGORY_LOCATION)
        
        // Try to get location immediately
        CoroutineScope(Dispatchers.Main).launch {
            // Wait a bit for location component to be ready
            delay(1000)
            
            var attempts = 0
            val maxAttempts = 10 // Try for 10 seconds
            
            while (attempts < maxAttempts && !isInitialLocationSet.value) {
                val currentLocation = mapManager.getCurrentLocation(mapLibreMap)
                Logger.info("Location listener attempt ${attempts + 1}: ${currentLocation?.latitude}, ${currentLocation?.longitude}", Logger.CATEGORY_LOCATION)
                
                if (currentLocation != null) {
                    val inMadrid = MadridLocationUtils.isLocationInMadrid(currentLocation.latitude, currentLocation.longitude)
                    val targetLocation = if (inMadrid) {
                        LatLng(currentLocation.latitude, currentLocation.longitude)
                    } else {
                        showMadridWarning.value = true
                        MadridLocationUtils.GRAN_VIA_MADRID
                    }
                    
                    Logger.info("Location listener - centering map on GPS location: ${targetLocation.latitude}, ${targetLocation.longitude}", Logger.CATEGORY_MAP)
                    
                    val newCameraPosition = CameraPosition.Builder()
                        .target(targetLocation)
                        .zoom(14.0)
                        .build()
                    
                    cameraPosition.value = newCameraPosition
                    mapLibreMap.cameraPosition = newCameraPosition
                    isInitialLocationSet.value = true
                    
                    // Update user location state
                    userLocation.value = currentLocation
                    
                    Logger.info("Successfully centered map on user location via location listener", Logger.CATEGORY_MAP)
                    break
                }
                
                attempts++
                delay(1000) // Wait 1 second between attempts
            }
            
            if (attempts >= maxAttempts) {
                Logger.warning("Location listener timeout - could not get GPS location after ${maxAttempts} attempts", Logger.CATEGORY_LOCATION)
            }
        }
    }

    // Determine map style based on dark mode
    val isDarkTheme = isSystemInDarkTheme()
    val styleUrl = if (isDarkTheme) {
        "https://tiles.versatiles.org/assets/styles/eclipse/style.json"
    } else {
        "https://tiles.versatiles.org/assets/styles/colorful/style.json"
    }
    Logger.info("Loading map style from URL: $styleUrl (dark mode: $isDarkTheme)", Logger.CATEGORY_MAP)
    
    // React to theme changes and reload map style
    LaunchedEffect(isDarkTheme) {
        if (mapLibreMapRef.value != null && isMapStyleLoaded.value) {
            Logger.info("Theme changed, reloading map style (dark mode: $isDarkTheme)", Logger.CATEGORY_MAP)
            val newStyleUrl = if (isDarkTheme) {
                "https://tiles.versatiles.org/assets/styles/eclipse/style.json"
            } else {
                "https://tiles.versatiles.org/assets/styles/colorful/style.json"
            }
            
            mapLibreMapRef.value?.setStyle(Style.Builder().fromUri(newStyleUrl)) { style ->
                Logger.info("Map style reloaded successfully for theme change", Logger.CATEGORY_MAP)
                
                // Re-enable location component if permission granted
                if (credentialStorage.isLocationPermissionGranted()) {
                    mapManager.activateLocationComponent(context, mapLibreMapRef.value!!, style)
                    mapManager.setupMadridBoundaryListener(mapLibreMapRef.value!!, currentMapCenter, showMapDragWarning, showNearestBusStopButton)
                }
                
                // Re-add bus stop markers if they exist
                if (busStops.isNotEmpty()) {
                    Logger.info("Re-adding ${busStops.size} bus stop markers after style change", Logger.CATEGORY_MAP)
                    busStopMapManager.addBusStopMarkers(
                        mapLibreMapRef.value!!,
                        busStops,
                        busStopMarkers
                    ) { clickedBusStop ->
                        selectedBusStop.value = clickedBusStop
                        mapManager.centerOnBusStop(
                            mapLibreMapRef.value!!,
                            clickedBusStop.latitude,
                            clickedBusStop.longitude,
                            cameraPosition
                        )
                    }
                }
            }
        }
    }
    
    // Location component activation when permissions are granted and map is ready
    LaunchedEffect(isMapStyleLoaded.value, isLocationPermissionGranted.value) {
        Logger.info("Location activation LaunchedEffect triggered - isMapStyleLoaded: ${isMapStyleLoaded.value}, isLocationPermissionGranted: ${isLocationPermissionGranted.value}, mapLibreMapRef: ${mapLibreMapRef.value != null}", Logger.CATEGORY_LOCATION)
        if (isMapStyleLoaded.value && isLocationPermissionGranted.value && mapLibreMapRef.value != null) {
            Logger.info("Permission granted and map ready - activating location component", Logger.CATEGORY_LOCATION)
            val mapLibreMap = mapLibreMapRef.value!!
            
            try {
                // Check if location component is enabled safely
                val isEnabled = try {
                    mapLibreMap.locationComponent.isLocationComponentEnabled
                } catch (e: Exception) {
                    false // If not initialized, assume it's not enabled
                }
                
                if (!isEnabled) {
                    Logger.info("Activating location component after permission granted", Logger.CATEGORY_LOCATION)
                    
                    mapManager.activateLocationComponent(context, mapLibreMap, mapLibreMap.style!!)
                    mapManager.setupMadridBoundaryListener(mapLibreMap, currentMapCenter, showMapDragWarning, showNearestBusStopButton)
                    
                    // Set up location listener for immediate centering when GPS location becomes available
                    setupLocationListenerForInitialCentering(mapLibreMap)
                } else {
                    Logger.info("Location component already enabled, setting up centering", Logger.CATEGORY_LOCATION)
                    // Even if already enabled, set up centering if we haven't done it yet
                    if (!isInitialLocationSet.value) {
                        setupLocationListenerForInitialCentering(mapLibreMap)
                    }
                }
            } catch (e: Exception) {
                Logger.error("Error activating location component", Logger.CATEGORY_LOCATION, e)
            }
        }
    }
    
    // Add bus stop markers when style is loaded and bus stops are available
    LaunchedEffect(isMapStyleLoaded.value, busStops.size) {
        Logger.info("LaunchedEffect triggered - isMapStyleLoaded: ${isMapStyleLoaded.value}, busStops.size: ${busStops.size}, mapLibreMapRef: ${mapLibreMapRef.value != null}", Logger.CATEGORY_MAP)
        
        if (isMapStyleLoaded.value && busStops.isNotEmpty() && mapLibreMapRef.value != null) {
            Logger.info("Adding ${busStops.size} bus stop markers to map", Logger.CATEGORY_MAP)
            busStopMapManager.addBusStopMarkers(
                mapLibreMapRef.value!!,
                busStops,
                busStopMarkers
            ) { clickedBusStop ->
                selectedBusStop.value = clickedBusStop
                mapManager.centerOnBusStop(
                    mapLibreMapRef.value!!,
                    clickedBusStop.latitude,
                    clickedBusStop.longitude,
                    cameraPosition
                )
            }
        } else {
            Logger.info("Not adding bus stop markers - isMapStyleLoaded: ${isMapStyleLoaded.value}, busStops.isEmpty: ${busStops.isEmpty()}, mapLibreMapRef: ${mapLibreMapRef.value != null}", Logger.CATEGORY_MAP)
        }
    }
    
    // Automatic bus stops fetch when map is ready
    LaunchedEffect(isMapStyleLoaded.value) {
        if (isMapStyleLoaded.value && busStops.isEmpty() && !isLoadingBusStops.value) {
            Logger.info("Auto-fetch: Map ready, fetching bus stops", Logger.CATEGORY_MAP)
            isLoadingBusStops.value = true
            
            // Use stored location if available, otherwise use Madrid center
            val fetchLocation = credentialStorage.getLastKnownLocation() ?: Location("default").apply {
                latitude = MadridLocationUtils.MADRID_CENTER.latitude
                longitude = MadridLocationUtils.MADRID_CENTER.longitude
            }
            
            Logger.info("Auto-fetch: Using location ${fetchLocation.latitude}, ${fetchLocation.longitude}", Logger.CATEGORY_MAP)
            
            CoroutineScope(Dispatchers.IO).launch {
                when (val result = busStopsManager.getNearbyBusStops(fetchLocation, 500)) {
                    is BusStopsManager.BusStopsResult.Success -> {
                        Logger.info("Auto-fetch: Found ${result.busStops.size} bus stops", Logger.CATEGORY_MAP)
                        busStops.clear()
                        busStops.addAll(result.busStops)
                    }
                    is BusStopsManager.BusStopsResult.Error -> {
                        Logger.error("Auto-fetch: Failed to fetch bus stops: ${result.message}", Logger.CATEGORY_MAP, result.exception)
                    }
                }
                isLoadingBusStops.value = false
            }
        }
    }
    
    // Timeout fallback: Fetch bus stops after 5 seconds if still empty
    LaunchedEffect(isMapStyleLoaded.value) {
        if (isMapStyleLoaded.value) {
            delay(5000) // Wait 5 seconds
            if (busStops.isEmpty() && !isLoadingBusStops.value) {
                Logger.info("Timeout fallback: No bus stops after 5 seconds, fetching with Madrid center", Logger.CATEGORY_MAP)
                isLoadingBusStops.value = true
                
                val timeoutLocation = Location("timeout").apply {
                    latitude = MadridLocationUtils.MADRID_CENTER.latitude
                    longitude = MadridLocationUtils.MADRID_CENTER.longitude
                }
                
                CoroutineScope(Dispatchers.IO).launch {
                    when (val result = busStopsManager.getNearbyBusStops(timeoutLocation, 500)) {
                        is BusStopsManager.BusStopsResult.Success -> {
                            Logger.info("Timeout fallback: Found ${result.busStops.size} bus stops", Logger.CATEGORY_MAP)
                            busStops.clear()
                            busStops.addAll(result.busStops)
                        }
                        is BusStopsManager.BusStopsResult.Error -> {
                            Logger.error("Timeout fallback: Failed to fetch bus stops: ${result.message}", Logger.CATEGORY_MAP, result.exception)
                        }
                    }
                    isLoadingBusStops.value = false
                }
            }
        }
    }

    // Periodically update user location from GPS (but don't center map after initial setup)
    LaunchedEffect(isMapStyleLoaded.value, isLocationPermissionGranted.value) {
        if (isMapStyleLoaded.value && isLocationPermissionGranted.value) {
            // Wait a bit for location component to get initial location
            delay(3000) // Wait longer to let initial centering complete
            
            while (true) {
                mapLibreMapRef.value?.let { mapLibreMap ->
                    val currentLocation = mapManager.getCurrentLocation(mapLibreMap)
                    if (currentLocation != null && 
                        (currentLocation.latitude != userLocation.value.latitude || 
                         currentLocation.longitude != userLocation.value.longitude)) {
                        
                        Logger.info("Updating userLocation state with GPS location: ${currentLocation.latitude}, ${currentLocation.longitude}", Logger.CATEGORY_LOCATION)
                        userLocation.value = currentLocation
                        
                        // Only center map if initial location hasn't been set yet (fallback)
                        if (!isInitialLocationSet.value) {
                            val inMadrid = MadridLocationUtils.isLocationInMadrid(currentLocation.latitude, currentLocation.longitude)
                            val targetLocation = if (inMadrid) {
                                LatLng(currentLocation.latitude, currentLocation.longitude)
                            } else {
                                showMadridWarning.value = true
                                MadridLocationUtils.GRAN_VIA_MADRID
                            }
                            
                            Logger.info("Fallback GPS location received - centering map on: ${targetLocation.latitude}, ${targetLocation.longitude}", Logger.CATEGORY_MAP)
                            
                            // Update camera position both in state and directly on the map
                            val newCameraPosition = CameraPosition.Builder()
                                .target(targetLocation)
                                .zoom(14.0)
                                .build()
                            
                            cameraPosition.value = newCameraPosition
                            mapLibreMap.cameraPosition = newCameraPosition
                            isInitialLocationSet.value = true
                        }
                    }
                }
                
                // Check every 10 seconds (less frequent to avoid conflicts)
                delay(10000)
            }
        }
    }

    // Cleanup effect
    DisposableEffect(Unit) {
        onDispose {
            Logger.info("ExploreScreen disposing, cleaning up resources", Logger.CATEGORY_MAP)
            busStopMapManager.cleanup()
        }
    }

    // Handle user location changes and Madrid boundary checking
    SideEffect {
        val currentLocation = userLocation.value
        Logger.info("SideEffect triggered - Location: ${currentLocation.latitude}, ${currentLocation.longitude}, isInitialLocationSet: ${isInitialLocationSet.value}", Logger.CATEGORY_MAP)
        
        if (currentLocation.latitude != 0.0 && currentLocation.longitude != 0.0) {
            Logger.locationThrottled(
                currentLocation.latitude,
                currentLocation.longitude,
                if (currentLocation.hasAccuracy()) currentLocation.accuracy else null
            )

            // Store the location for persistence
            credentialStorage.setLastKnownLocation(
                currentLocation.latitude,
                currentLocation.longitude,
                if (currentLocation.hasAccuracy()) currentLocation.accuracy else null
            )

            // Check if user is in Madrid
            val inMadrid = MadridLocationUtils.isLocationInMadrid(currentLocation.latitude, currentLocation.longitude)
            isUserInMadrid.value = inMadrid
            
            Logger.info(
                "User location check: ${if (inMadrid) "IN MADRID" else "OUTSIDE MADRID"} at ${currentLocation.latitude}, ${currentLocation.longitude}",
                Logger.CATEGORY_LOCATION
            )

            // Set initial camera position only once (if not already set by GPS location)
            if (!isInitialLocationSet.value) {
                val targetLocation = if (inMadrid) {
                    LatLng(currentLocation.latitude, currentLocation.longitude)
                } else {
                    showMadridWarning.value = true
                    MadridLocationUtils.GRAN_VIA_MADRID
                }
                
                Logger.info("Setting initial camera position from stored location", Logger.CATEGORY_MAP)
                cameraPosition.value = CameraPosition.Builder()
                    .target(targetLocation)
                    .zoom(14.0)
                    .build()
                isInitialLocationSet.value = true
            }

            // Fetch nearby bus stops only if user has moved significantly (50m threshold)
            if (shouldFetchBusStops(currentLocation)) {
                Logger.info("User moved significantly, fetching nearby bus stops for current location", Logger.CATEGORY_MAP)
                isLoadingBusStops.value = true
                CoroutineScope(Dispatchers.IO).launch {
                    val fetchLocation = if (inMadrid) {
                        currentLocation
                    } else {
                        // If user is outside Madrid, fetch bus stops for Gran Via as fallback
                        Location("fallback").apply {
                            setLatitude(MadridLocationUtils.GRAN_VIA_MADRID.latitude)
                            setLongitude(MadridLocationUtils.GRAN_VIA_MADRID.longitude)
                        }
                    }
                    
                    when (val result = busStopsManager.getNearbyBusStops(fetchLocation, 300)) {
                        is BusStopsManager.BusStopsResult.Success -> {
                            Logger.info("Found ${result.busStops.size} bus stops within 300m", Logger.CATEGORY_MAP)
                            busStops.clear()
                            busStops.addAll(result.busStops)
                            // Update the last fetch location
                            lastBusStopsFetchLocation.value = fetchLocation
                        }
                        is BusStopsManager.BusStopsResult.Error -> {
                            Logger.error(
                                "Failed to fetch nearby bus stops: ${result.message}",
                                Logger.CATEGORY_MAP,
                                result.exception
                            )
                        }
                    }
                    isLoadingBusStops.value = false
                }
            } else {
                val lastFetchLocation = lastBusStopsFetchLocation.value
                val distance = if (lastFetchLocation != null) {
                    calculateDistance(
                        currentLocation.latitude, currentLocation.longitude,
                        lastFetchLocation.latitude, lastFetchLocation.longitude
                    )
                } else 0f
                Logger.info("User location updated but not moved significantly (${String.format("%.1f", distance)}m), skipping bus stops fetch", Logger.CATEGORY_MAP)
            }
        } else {
            Logger.warning("No valid location available yet - lat: ${currentLocation.latitude}, lng: ${currentLocation.longitude}", Logger.CATEGORY_LOCATION)
        }
    }

    LocationTheme {
        Logger.debug("Rendering MapLibre UI", Logger.CATEGORY_MAP)

        Box {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                AndroidView(
                    factory = { context ->
                        MapView(context).apply {
                            getMapAsync { mapLibreMap ->
                                mapLibreMapRef.value = mapLibreMap
                                
                                mapLibreMap.setStyle(Style.Builder().fromUri(styleUrl)) { style ->
                                    Logger.info("MapLibre style loaded successfully", Logger.CATEGORY_MAP)
                                    isMapStyleLoaded.value = true
                                    
                                    // Set initial camera position
                                    val target = cameraPosition.value.target
                                    Logger.info("Setting initial camera position to: ${target?.latitude}, ${target?.longitude} (zoom: ${cameraPosition.value.zoom})", Logger.CATEGORY_MAP)
                                    if (target != null) {
                                        mapLibreMap.cameraPosition = CameraPosition.Builder()
                                            .target(LatLng(target.latitude, target.longitude))
                                            .zoom(cameraPosition.value.zoom)
                                            .build()
                                    }
                                    
                                    // Always check current permission state when map is ready
                                    val currentPermissionState = credentialStorage.isLocationPermissionGranted()
                                    Logger.info("Map ready - checking permission state: $currentPermissionState, stored state: ${isLocationPermissionGranted.value}", Logger.CATEGORY_LOCATION)
                                    
                                    if (currentPermissionState) {
                                        Logger.info("Map ready - permission granted, activating location component", Logger.CATEGORY_LOCATION)
                                        isLocationPermissionGranted.value = true
                                        mapManager.activateLocationComponent(context, mapLibreMap, style)
                                        mapManager.setupMadridBoundaryListener(mapLibreMap, currentMapCenter, showMapDragWarning, showNearestBusStopButton)
                                        
                                        // Set up location listener for initial centering
                                        setupLocationListenerForInitialCentering(mapLibreMap)
                                    } else {
                                        Logger.info("Map ready - no location permission yet", Logger.CATEGORY_LOCATION)
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    update = { mapView ->
                        // Update map when camera position changes
                        mapView.getMapAsync { mapLibreMap ->
                            val target = cameraPosition.value.target
                            if (target != null) {
                                mapLibreMap.cameraPosition = CameraPosition.Builder()
                                    .target(LatLng(target.latitude, target.longitude))
                                    .zoom(cameraPosition.value.zoom)
                                    .build()
                            }
                        }
                    }
                )
            }

            // Map drag warning banner
            if (showMapDragWarning.value) {
                MapDragWarningBanner {
                    mapLibreMapRef.value?.let { mapLibreMap ->
                        mapManager.returnToMadrid(
                            mapLibreMap,
                            userLocation.value,
                            isUserInMadrid.value,
                            cameraPosition
                        )
                    }
                    showMapDragWarning.value = false
                }
            }
                


            // Madrid warning dialog
            if (showMadridWarning.value) {
                MadridLocationWarningDialog(
                    onDismiss = { showMadridWarning.value = false },
                    onViewMadridMap = {
                        mapLibreMapRef.value?.let { mapLibreMap ->
                            mapManager.updateCameraPosition(
                                mapLibreMap,
                                MadridLocationUtils.GRAN_VIA_MADRID,
                                cameraPositionState = cameraPosition
                            )
                        }
                        showMadridWarning.value = false
                        Logger.info("User clicked 'View Madrid Map' - centered on Gran Via", Logger.CATEGORY_MAP)
                    }
                )
            }
            
            // Bus stop popup dialog
            selectedBusStop.value?.let { busStop ->
                Logger.info("Creating BusStopPopup for: ${busStop.stopName}", Logger.CATEGORY_MAP)
                
                BusStopPopup(
                    busStop = busStop,
                    onClose = {
                        Logger.info("BusStopPopup onClose called, clearing selectedBusStop", Logger.CATEGORY_MAP)
                        selectedBusStop.value = null
                    }
                )
            }


            // My Location FAB
            MyLocationFAB(
                userLocation = credentialStorage.getLastKnownLocation() ?: userLocation.value
            ) { latitude, longitude ->
                mapLibreMapRef.value?.let { mapLibreMap ->
                    // Try to get current location from location component first
                    val currentLocation = mapManager.getCurrentLocation(mapLibreMap)
                    val targetLocation = if (currentLocation != null) {
                        Logger.info("Using current location from GPS: ${currentLocation.latitude}, ${currentLocation.longitude}", Logger.CATEGORY_LOCATION)
                        LatLng(currentLocation.latitude, currentLocation.longitude)
                    } else {
                        Logger.info("No GPS location available, using provided coordinates: $latitude, $longitude", Logger.CATEGORY_LOCATION)
                        LatLng(latitude, longitude)
                    }
                    
                    mapManager.updateCameraPosition(
                        mapLibreMap,
                        targetLocation,
                        zoom = 16.0,
                        cameraPositionState = cameraPosition
                    )
                    
                    // Fetch bus stops for the new location when FAB is clicked
                    val fetchLocation = Location("fab").apply {
                        setLatitude(targetLocation.latitude)
                        setLongitude(targetLocation.longitude)
                    }
                    
                    // Always fetch bus stops when FAB is clicked (user explicitly requested)
                    Logger.info("FAB clicked - fetching bus stops for location: ${targetLocation.latitude}, ${targetLocation.longitude}", Logger.CATEGORY_MAP)
                    isLoadingBusStops.value = true
                    CoroutineScope(Dispatchers.IO).launch {
                        when (val result = busStopsManager.getNearbyBusStops(fetchLocation, 300)) {
                            is BusStopsManager.BusStopsResult.Success -> {
                                Logger.info("FAB: Found ${result.busStops.size} bus stops within 300m", Logger.CATEGORY_MAP)
                                busStops.clear()
                                busStops.addAll(result.busStops)
                                // Update the last fetch location
                                lastBusStopsFetchLocation.value = fetchLocation
                            }
                            is BusStopsManager.BusStopsResult.Error -> {
                                Logger.error(
                                    "FAB: Failed to fetch nearby bus stops: ${result.message}",
                                    Logger.CATEGORY_MAP,
                                    result.exception
                                )
                            }
                        }
                        isLoadingBusStops.value = false
                    }
                }
            }
            
            // Nearest Bus Stop Button
            NearestBusStopButton(
                isVisible = showNearestBusStopButton.value,
                isLoading = isSearchingNearestBusStop.value
            ) {
                // Find nearest bus stop at current map center
                val center = currentMapCenter.value
                Logger.info("Finding nearest bus stop at map center: ${center.latitude}, ${center.longitude}", Logger.CATEGORY_MAP)
                
                // Set loading state
                isSearchingNearestBusStop.value = true
                
                // Show immediate feedback by clearing existing markers first
                busStopMarkers.clear()
                
                CoroutineScope(Dispatchers.IO).launch {
                    Logger.info("Starting coroutine for nearby bus stops search", Logger.CATEGORY_MAP)
                    when (val result = busStopsManager.findNearbyBusStops(center.latitude, center.longitude)) {
                        is BusStopsManager.BusStopsResult.Success -> {
                            Logger.info("Success result received with ${result.busStops.size} bus stops", Logger.CATEGORY_MAP)
                            if (result.busStops.isNotEmpty()) {
                                Logger.info("Found ${result.busStops.size} nearby bus stops", Logger.CATEGORY_MAP)
                                
                                // Switch to Main thread for UI updates
                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                    Logger.info("Switched to Main thread for UI updates", Logger.CATEGORY_MAP)
                                    
                                    // Add all nearby bus stops to the busStops list so they get displayed on the map
                                    busStops.clear()
                                    busStops.addAll(result.busStops)
                                
                                    Logger.info("Bus stops list now contains ${busStops.size} items", Logger.CATEGORY_MAP)
                                    
                                    // Manually trigger marker creation since we're in a coroutine
                                    mapLibreMapRef.value?.let { mapLibreMap ->
                                        if (isMapStyleLoaded.value) {
                                            Logger.info("Manually adding ${busStops.size} bus stop markers to map", Logger.CATEGORY_MAP)
                                            busStopMapManager.addBusStopMarkers(
                                                mapLibreMap,
                                                busStops,
                                                busStopMarkers
                                            ) { clickedBusStop ->
                                                selectedBusStop.value = clickedBusStop
                                                mapManager.centerOnBusStop(
                                                    mapLibreMap,
                                                    clickedBusStop.latitude,
                                                    clickedBusStop.longitude,
                                                    cameraPosition
                                                )
                                            }
                                        } else {
                                            Logger.warning("Map style not loaded yet, cannot add markers", Logger.CATEGORY_MAP)
                                        }
                                    }
                                    
                                    Logger.info("Successfully added ${result.busStops.size} nearby bus stops to map", Logger.CATEGORY_MAP)
                                    
                                    // Clear loading state
                                    isSearchingNearestBusStop.value = false
                                }
                            } else {
                                // Clear loading state if no results
                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                    isSearchingNearestBusStop.value = false
                                }
                            }
                        }
                        is BusStopsManager.BusStopsResult.Error -> {
                            Logger.error("Failed to find nearest bus stop: ${result.message}", Logger.CATEGORY_MAP, result.exception)
                            // Clear loading state on error
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                isSearchingNearestBusStop.value = false
                            }
                        }
                    }
                }
            }
        }
    }
}
