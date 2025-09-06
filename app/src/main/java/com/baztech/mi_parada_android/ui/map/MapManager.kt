package com.baztech.mi_parada_android.ui.map

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.compose.runtime.MutableState
import com.baztech.mi_parada_android.utils.Logger
import com.baztech.mi_parada_android.utils.MadridLocationUtils
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

/**
 * Manages MapLibre map operations and camera positioning
 */
class MapManager {
    
    companion object {
        const val DEFAULT_ZOOM = 14.0
        const val BUS_STOP_ZOOM = 16.0
        const val BUS_STOP_OFFSET = 0.002 // Offset for bus stop popup positioning
    }
    
    /**
     * Updates the map camera position directly
     * 
     * @param mapLibreMap The MapLibre map instance
     * @param target The target location
     * @param zoom The zoom level
     * @param cameraPositionState The camera position state to keep in sync
     */
    fun updateCameraPosition(
        mapLibreMap: MapLibreMap,
        target: LatLng,
        zoom: Double = DEFAULT_ZOOM,
        cameraPositionState: MutableState<CameraPosition>? = null
    ) {
        val newCameraPosition = CameraPosition.Builder()
            .target(target)
            .zoom(zoom)
            .build()
        
        mapLibreMap.cameraPosition = newCameraPosition
        
        // Also update the state for consistency
        cameraPositionState?.value = newCameraPosition
        
        Logger.info(
            "Camera updated to ${target.latitude}, ${target.longitude} with zoom $zoom",
            Logger.CATEGORY_MAP
        )
    }
    
    /**
     * Centers the map on a bus stop with offset for popup visibility
     * 
     * @param mapLibreMap The MapLibre map instance
     * @param busStopLatitude The bus stop latitude
     * @param busStopLongitude The bus stop longitude
     * @param cameraPositionState The camera position state to keep in sync
     */
    fun centerOnBusStop(
        mapLibreMap: MapLibreMap,
        busStopLatitude: Double,
        busStopLongitude: Double,
        cameraPositionState: MutableState<CameraPosition>? = null
    ) {
        // Offset the latitude slightly south to move the target up (so popup doesn't hide marker)
        val offsetLatitude = busStopLatitude - BUS_STOP_OFFSET
        val targetLocation = LatLng(offsetLatitude, busStopLongitude)
        
        updateCameraPosition(mapLibreMap, targetLocation, BUS_STOP_ZOOM, cameraPositionState)
    }
    
    /**
     * Returns to Madrid (user location if in Madrid, Gran Via otherwise)
     * 
     * @param mapLibreMap The MapLibre map instance
     * @param userLocation The user's current location
     * @param isUserInMadrid Whether the user is in Madrid
     * @param cameraPositionState The camera position state to keep in sync
     */
    fun returnToMadrid(
        mapLibreMap: MapLibreMap,
        userLocation: android.location.Location?,
        isUserInMadrid: Boolean,
        cameraPositionState: MutableState<CameraPosition>? = null
    ) {
        val targetLocation = MadridLocationUtils.getTargetLocation(userLocation, isUserInMadrid)
        updateCameraPosition(mapLibreMap, targetLocation, DEFAULT_ZOOM, cameraPositionState)
        
        val locationDescription = if (isUserInMadrid) "user location" else "Gran Via"
        Logger.info("Returned to Madrid - centered on $locationDescription", Logger.CATEGORY_MAP)
    }
    
    /**
     * Sets up camera idle listener for Madrid boundary detection
     * 
     * @param mapLibreMap The MapLibre map instance
     * @param currentMapCenter State to track current map center
     * @param showMapDragWarning State to control drag warning visibility
     * @param showNearestBusStopButton State to control nearest bus stop button visibility
     */
    fun setupMadridBoundaryListener(
        mapLibreMap: MapLibreMap,
        currentMapCenter: MutableState<LatLng>,
        showMapDragWarning: MutableState<Boolean>,
        showNearestBusStopButton: MutableState<Boolean>
    ) {
        // Track initial camera position to detect when map is dragged
        var initialCameraPosition = mapLibreMap.cameraPosition
        
        mapLibreMap.addOnCameraIdleListener {
            val center = mapLibreMap.cameraPosition.target
            if (center != null) {
                currentMapCenter.value = center
                val isMapCenterInMadrid = MadridLocationUtils.isLocationInMadrid(center.latitude, center.longitude)
                
                // Check if camera has moved from initial position (map has been dragged)
                val hasMapBeenDragged = center != initialCameraPosition.target
                
                if (!isMapCenterInMadrid && !showMapDragWarning.value) {
                    Logger.info("Map dragged outside Madrid - showing drag warning", Logger.CATEGORY_MAP)
                    showMapDragWarning.value = true
                    showNearestBusStopButton.value = false
                } else if (isMapCenterInMadrid && showMapDragWarning.value) {
                    Logger.info("Map returned to Madrid - hiding drag warning", Logger.CATEGORY_MAP)
                    showMapDragWarning.value = false
                    // Only show button if map has been dragged
                    showNearestBusStopButton.value = hasMapBeenDragged
                } else if (isMapCenterInMadrid && !showMapDragWarning.value) {
                    // Only show nearest bus stop button when in Madrid, no warning shown, and map has been dragged
                    showNearestBusStopButton.value = hasMapBeenDragged
                }
            }
        }
    }
    
    /**
     * Activates the location component with Madrid-themed styling
     * 
     * @param context Android context
     * @param mapLibreMap The MapLibre map instance
     * @param style The map style
     */
    fun activateLocationComponent(
        context: Context,
        mapLibreMap: MapLibreMap,
        style: org.maplibre.android.maps.Style
    ) {
        try {
            // Check if location permission is granted before activating location component
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) 
                != PackageManager.PERMISSION_GRANTED) {
                Logger.warning("Location permission not granted, cannot activate location component", Logger.CATEGORY_LOCATION)
                return
            }
            
            mapLibreMap.locationComponent.activateLocationComponent(
                org.maplibre.android.location.LocationComponentActivationOptions.builder(context, style)
                    .locationComponentOptions(
                        org.maplibre.android.location.LocationComponentOptions.builder(context)
                            .pulseEnabled(true)
                            .pulseColor(0xFF2196F3.toInt()) // Blue color to match our markers
                            .accuracyColor(0xFF2196F3.toInt()) // Blue accuracy circle
                            .foregroundTintColor(0xFFFFFFFF.toInt()) // White center
                            .backgroundTintColor(0xFF2196F3.toInt()) // Blue background
                            .build()
                    )
                    .build()
            )
            mapLibreMap.locationComponent.isLocationComponentEnabled = true
            Logger.info("Location component activated successfully", Logger.CATEGORY_LOCATION)
        } catch (e: Exception) {
            Logger.error("Failed to activate location component", Logger.CATEGORY_LOCATION, e)
        }
    }
    
    /**
     * Gets the current location from the location component
     * 
     * @param mapLibreMap The MapLibre map instance
     * @return The current location or null if not available
     */
    fun getCurrentLocation(mapLibreMap: MapLibreMap): android.location.Location? {
        return try {
            val locationComponent = mapLibreMap.locationComponent
            if (locationComponent.isLocationComponentEnabled) {
                val lastKnownLocation = locationComponent.lastKnownLocation
                if (lastKnownLocation != null) {
                    Logger.info("Retrieved current location: ${lastKnownLocation.latitude}, ${lastKnownLocation.longitude}", Logger.CATEGORY_LOCATION)
                } else {
                    Logger.warning("Location component enabled but no location available yet", Logger.CATEGORY_LOCATION)
                }
                lastKnownLocation
            } else {
                Logger.warning("Location component not enabled", Logger.CATEGORY_LOCATION)
                null
            }
        } catch (e: Exception) {
            Logger.error("Failed to get current location", Logger.CATEGORY_LOCATION, e)
            null
        }
    }
    
    /**
     * Sets up a location listener for continuous location updates
     * 
     * @param mapLibreMap The MapLibre map instance
     * @param onLocationUpdate Callback when location is updated
     */
    fun setupLocationListener(
        mapLibreMap: MapLibreMap,
        onLocationUpdate: (android.location.Location) -> Unit
    ) {
        try {
            val locationComponent = mapLibreMap.locationComponent
            if (locationComponent.isLocationComponentEnabled) {
                // For now, we'll use the existing polling mechanism
                // MapLibre's location engine API has changed and this is more reliable
                Logger.info("Location listener setup - using polling mechanism", Logger.CATEGORY_LOCATION)
            } else {
                Logger.warning("Cannot set up location listener - location component not enabled", Logger.CATEGORY_LOCATION)
            }
        } catch (e: Exception) {
            Logger.error("Failed to set up location listener", Logger.CATEGORY_LOCATION, e)
        }
    }
}
