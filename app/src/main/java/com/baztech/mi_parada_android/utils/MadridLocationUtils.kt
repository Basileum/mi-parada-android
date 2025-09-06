package com.baztech.mi_parada_android.utils

import org.maplibre.android.geometry.LatLng

/**
 * Utility class for Madrid location-related operations
 */
object MadridLocationUtils {
    
    // Madrid boundary constants (approximate Madrid city boundaries)
    private object MADRID_BOUNDS {
        const val NORTH = 40.4889
        const val SOUTH = 40.3449
        const val EAST = -3.5679
        const val WEST = -3.8319
    }
    
    // Gran Via, Madrid coordinates
    val GRAN_VIA_MADRID = LatLng(40.4195, -3.7054)
    
    // Madrid center coordinates (fallback)
    val MADRID_CENTER = LatLng(40.4168, -3.7038)
    
    /**
     * Check if the given location is within Madrid city boundaries
     * 
     * @param latitude The latitude coordinate
     * @param longitude The longitude coordinate
     * @return true if the location is within Madrid boundaries, false otherwise
     */
    fun isLocationInMadrid(latitude: Double, longitude: Double): Boolean {
        return latitude >= MADRID_BOUNDS.SOUTH && 
               latitude <= MADRID_BOUNDS.NORTH && 
               longitude >= MADRID_BOUNDS.WEST && 
               longitude <= MADRID_BOUNDS.EAST
    }
    
    /**
     * Check if a LatLng location is within Madrid city boundaries
     * 
     * @param location The LatLng location
     * @return true if the location is within Madrid boundaries, false otherwise
     */
    fun isLocationInMadrid(location: LatLng): Boolean {
        return isLocationInMadrid(location.latitude, location.longitude)
    }
    
    /**
     * Get the appropriate target location for centering the map
     * 
     * @param userLocation The user's current location
     * @param isUserInMadrid Whether the user is currently in Madrid
     * @return The target location (user location if in Madrid, Gran Via otherwise)
     */
    fun getTargetLocation(userLocation: android.location.Location?, isUserInMadrid: Boolean): LatLng {
        return if (isUserInMadrid && userLocation != null && 
                   userLocation.latitude != 0.0 && userLocation.longitude != 0.0) {
            LatLng(userLocation.latitude, userLocation.longitude)
        } else {
            GRAN_VIA_MADRID
        }
    }
}
