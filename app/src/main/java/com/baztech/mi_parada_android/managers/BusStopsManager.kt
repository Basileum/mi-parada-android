package com.baztech.mi_parada_android.managers

import android.content.Context
import android.location.Location
import com.baztech.mi_parada_android.models.NearStopResponse
import com.baztech.mi_parada_android.utils.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Manager class for handling bus stops operations.
 * Provides methods to fetch nearby bus stops based on user location.
 * Updated to use the comprehensive MiParadaApiManager.
 */
class BusStopsManager(private val context: Context) {
    
    private val apiManager = MiParadaApiManager()
    
    /**
     * Result of bus stops operations.
     */
    sealed class BusStopsResult {
        data class Success(val busStops: List<Map<String, Any>>) : BusStopsResult()
        data class Error(val message: String, val exception: Exception? = null) : BusStopsResult()
    }
    
    /**
     * Gets nearby bus stops based on user location.
     * 
     * @param userLocation The user's current location
     * @param radius Search radius in meters (default 500)
     * @return BusStopsResult containing the result of the operation
     */
    suspend fun getNearbyBusStops(
        userLocation: Location,
        radius: Int = 500
    ): BusStopsResult = withContext(Dispatchers.IO) {
        try {
            Logger.info("Fetching nearby bus stops - lat: ${userLocation.latitude}, lng: ${userLocation.longitude}, radius: $radius", Logger.CATEGORY_NETWORK)
            
            when (val result = apiManager.getNearbyStops(userLocation, radius)) {
                is MiParadaApiManager.ApiResult.Success -> {
                    val response = result.data
                    if (response.success) {
                        // Data is now always a list of maps
                        val busStopsList = response.data
                        
                        Logger.info("Successfully fetched nearby bus stops - count: ${busStopsList.size}, lat: ${userLocation.latitude}, lng: ${userLocation.longitude}, radius: $radius", Logger.CATEGORY_NETWORK)
                        BusStopsResult.Success(busStopsList)
                    } else {
                        Logger.error("Server returned error for nearby bus stops - lat: ${userLocation.latitude}, lng: ${userLocation.longitude}, radius: $radius", Logger.CATEGORY_NETWORK)
                        BusStopsResult.Error("Server returned error")
                    }
                }
                is MiParadaApiManager.ApiResult.Error -> {
                    Logger.error("Failed to fetch nearby bus stops: ${result.message}", Logger.CATEGORY_NETWORK, result.exception)
                    BusStopsResult.Error(result.message, result.exception)
                }
            }
            
        } catch (e: Exception) {
            Logger.error("Exception fetching nearby bus stops: ${e.message}", Logger.CATEGORY_NETWORK, e)
            BusStopsResult.Error("Network error: ${e.message}", e)
        }
    }
    
    /**
     * Gets nearby bus stops using coordinates.
     * 
     * @param latitude The latitude coordinate
     * @param longitude The longitude coordinate
     * @param radius Search radius in meters (default 500)
     * @return BusStopsResult containing the result of the operation
     */
    suspend fun getNearbyBusStops(
        latitude: Double,
        longitude: Double,
        radius: Int = 500
    ): BusStopsResult = withContext(Dispatchers.IO) {
        try {
            Logger.info("Fetching nearby bus stops by coordinates - lat: $latitude, lng: $longitude, radius: $radius", Logger.CATEGORY_NETWORK)
            
            when (val result = apiManager.getNearbyStops(longitude, latitude, radius)) {
                is MiParadaApiManager.ApiResult.Success -> {
                    val response = result.data
                    if (response.success) {
                        // Data is now always a list of maps
                        val busStopsList = response.data
                        
                        Logger.info("Successfully fetched nearby bus stops by coordinates - count: ${busStopsList.size}, lat: $latitude, lng: $longitude, radius: $radius", Logger.CATEGORY_NETWORK)
                        BusStopsResult.Success(busStopsList)
                    } else {
                        Logger.error("Server returned error for nearby bus stops by coordinates - lat: $latitude, lng: $longitude, radius: $radius", Logger.CATEGORY_NETWORK)
                        BusStopsResult.Error("Server returned error")
                    }
                }
                is MiParadaApiManager.ApiResult.Error -> {
                    Logger.error("Failed to fetch nearby bus stops by coordinates: ${result.message}", Logger.CATEGORY_NETWORK, result.exception)
                    BusStopsResult.Error(result.message, result.exception)
                }
            }
            
        } catch (e: Exception) {
            Logger.error("Exception fetching nearby bus stops by coordinates: ${e.message}", Logger.CATEGORY_NETWORK, e)
            BusStopsResult.Error("Network error: ${e.message}", e)
        }
    }
    
    /**
     * Finds nearby bus stops to a given location.
     * 
     * @param latitude The latitude coordinate
     * @param longitude The longitude coordinate
     * @param radius Search radius in meters (default 1000)
     * @return BusStopsResult containing nearby bus stops or error
     */
    suspend fun findNearbyBusStops(
        latitude: Double,
        longitude: Double,
        radius: Int = 1000
    ): BusStopsResult = withContext(Dispatchers.IO) {
        try {
            Logger.info("Finding nearby bus stops - lat: $latitude, lng: $longitude, radius: $radius", Logger.CATEGORY_NETWORK)
            
            when (val result = apiManager.getNearbyStops(longitude, latitude, radius)) {
                is MiParadaApiManager.ApiResult.Success -> {
                    val response = result.data
                    if (response.success) {
                        val busStopsList = response.data
                        
                        if (busStopsList.isNotEmpty()) {
                            Logger.info("Found ${busStopsList.size} nearby bus stops", Logger.CATEGORY_NETWORK)
                            BusStopsResult.Success(busStopsList)
                        } else {
                            Logger.warning("No bus stops found in the area", Logger.CATEGORY_NETWORK)
                            BusStopsResult.Error("No bus stops found in the area")
                        }
                    } else {
                        Logger.error("Server returned error for nearby bus stops search", Logger.CATEGORY_NETWORK)
                        BusStopsResult.Error("Server returned error")
                    }
                }
                is MiParadaApiManager.ApiResult.Error -> {
                    Logger.error("Failed to find nearby bus stops: ${result.message}", Logger.CATEGORY_NETWORK, result.exception)
                    BusStopsResult.Error(result.message, result.exception)
                }
            }
            
        } catch (e: Exception) {
            Logger.error("Exception finding nearby bus stops: ${e.message}", Logger.CATEGORY_NETWORK, e)
            BusStopsResult.Error("Network error: ${e.message}", e)
        }
    }
}
