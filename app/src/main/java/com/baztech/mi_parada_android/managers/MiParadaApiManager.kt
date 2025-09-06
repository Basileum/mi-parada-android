package com.baztech.mi_parada_android.managers

import android.location.Location
import com.baztech.mi_parada_android.models.*
import com.baztech.mi_parada_android.services.ApiClient
import com.baztech.mi_parada_android.utils.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Comprehensive business logic manager for Mi Parada API operations.
 * Provides high-level methods for all API endpoints with proper error handling.
 */
class MiParadaApiManager {
    
    private val apiService = ApiClient.miParadaApiService
    
    // ============================================================================
    // SERVER INFO OPERATIONS
    // ============================================================================
    
    /**
     * Get server information and available endpoints
     */
    suspend fun getServerInfo(): ApiResult<ServerInfoResponse> = withContext(Dispatchers.IO) {
        try {
            Logger.info("Fetching server information", Logger.CATEGORY_NETWORK)
            val response = apiService.getServerInfo()
            
            if (response.isSuccessful) {
                val serverInfo = response.body()
                Logger.info("Server info retrieved successfully", Logger.CATEGORY_NETWORK)
                ApiResult.Success(serverInfo!!)
            } else {
                val errorMessage = "Failed to get server info: HTTP ${response.code()}"
                Logger.error(errorMessage, Logger.CATEGORY_NETWORK)
                ApiResult.Error(errorMessage)
            }
        } catch (e: Exception) {
            val errorMessage = "Exception getting server info: ${e.message}"
            Logger.error(errorMessage, Logger.CATEGORY_NETWORK, e)
            ApiResult.Error(errorMessage, e)
        }
    }
    
    // ============================================================================
    // HEALTH OPERATIONS
    // ============================================================================
    
    /**
     * Check server health status
     */
    suspend fun checkHealth(): ApiResult<HealthResponse> = withContext(Dispatchers.IO) {
        try {
            Logger.info("Checking server health", Logger.CATEGORY_NETWORK)
            val response = apiService.getHealth()
            
            if (response.isSuccessful) {
                val health = response.body()
                Logger.info("Health check successful: ${health?.message}", Logger.CATEGORY_NETWORK)
                ApiResult.Success(health!!)
            } else {
                val errorMessage = "Health check failed: HTTP ${response.code()}"
                Logger.error(errorMessage, Logger.CATEGORY_NETWORK)
                ApiResult.Error(errorMessage)
            }
        } catch (e: Exception) {
            val errorMessage = "Exception during health check: ${e.message}"
            Logger.error(errorMessage, Logger.CATEGORY_NETWORK, e)
            ApiResult.Error(errorMessage, e)
        }
    }
    
    // ============================================================================
    // BUS LINES OPERATIONS
    // ============================================================================
    
    /**
     * Get available bus lines for today's date
     */
    suspend fun getAvailableLines(): ApiResult<AvailableLinesResponse> = withContext(Dispatchers.IO) {
        try {
            Logger.info("Fetching available bus lines", Logger.CATEGORY_NETWORK)
            val response = apiService.getAvailableLines()
            
            if (response.isSuccessful) {
                val lines = response.body()
                Logger.info("Available lines retrieved: ${lines?.data?.size ?: 0} lines", Logger.CATEGORY_NETWORK)
                ApiResult.Success(lines!!)
            } else {
                val errorMessage = "Failed to get available lines: HTTP ${response.code()}"
                Logger.error(errorMessage, Logger.CATEGORY_NETWORK)
                ApiResult.Error(errorMessage)
            }
        } catch (e: Exception) {
            val errorMessage = "Exception getting available lines: ${e.message}"
            Logger.error(errorMessage, Logger.CATEGORY_NETWORK, e)
            ApiResult.Error(errorMessage, e)
        }
    }
    
    /**
     * Get deduplicated lines list with color information
     */
    suspend fun getLinesList(): ApiResult<LinesListResponse> = withContext(Dispatchers.IO) {
        try {
            Logger.info("Fetching lines list", Logger.CATEGORY_NETWORK)
            val response = apiService.getLinesList()
            
            if (response.isSuccessful) {
                val lines = response.body()
                Logger.info("Lines list retrieved: ${lines?.count ?: 0} lines", Logger.CATEGORY_NETWORK)
                ApiResult.Success(lines!!)
            } else {
                val errorMessage = "Failed to get lines list: HTTP ${response.code()}"
                Logger.error(errorMessage, Logger.CATEGORY_NETWORK)
                ApiResult.Error(errorMessage)
            }
        } catch (e: Exception) {
            val errorMessage = "Exception getting lines list: ${e.message}"
            Logger.error(errorMessage, Logger.CATEGORY_NETWORK, e)
            ApiResult.Error(errorMessage, e)
        }
    }
    
    // ============================================================================
    // ITINERARY OPERATIONS
    // ============================================================================
    
    /**
     * Get itinerary data for a specific bus line
     */
    suspend fun getItinerary(lineLabel: String): ApiResult<ItineraryResponse> = withContext(Dispatchers.IO) {
        try {
            Logger.info("Fetching itinerary for line: $lineLabel", Logger.CATEGORY_NETWORK)
            val response = apiService.getItinerary(lineLabel)
            
            if (response.isSuccessful) {
                val itinerary = response.body()
                Logger.info("Itinerary retrieved for line: $lineLabel", Logger.CATEGORY_NETWORK)
                ApiResult.Success(itinerary!!)
            } else {
                val errorMessage = "Failed to get itinerary for line $lineLabel: HTTP ${response.code()}"
                Logger.error(errorMessage, Logger.CATEGORY_NETWORK)
                ApiResult.Error(errorMessage)
            }
        } catch (e: Exception) {
            val errorMessage = "Exception getting itinerary for line $lineLabel: ${e.message}"
            Logger.error(errorMessage, Logger.CATEGORY_NETWORK, e)
            ApiResult.Error(errorMessage, e)
        }
    }
    
    // ============================================================================
    // BUS ARRIVALS OPERATIONS
    // ============================================================================
    
    /**
     * Get next bus arrivals for a specific stop (all lines)
     */
    suspend fun getNextBusForStop(stopId: String): ApiResult<NextBusResponse> = withContext(Dispatchers.IO) {
        try {
            Logger.info("Fetching next bus arrivals for stop: $stopId", Logger.CATEGORY_NETWORK)
            val response = apiService.getNextBusForStop(stopId)
            
            if (response.isSuccessful) {
                val arrivals = response.body()
                Logger.info("Next bus arrivals retrieved for stop: $stopId", Logger.CATEGORY_NETWORK)
                ApiResult.Success(arrivals!!)
            } else {
                val errorMessage = "Failed to get next bus for stop $stopId: HTTP ${response.code()}"
                Logger.error(errorMessage, Logger.CATEGORY_NETWORK)
                ApiResult.Error(errorMessage)
            }
        } catch (e: Exception) {
            val errorMessage = "Exception getting next bus for stop $stopId: ${e.message}"
            Logger.error(errorMessage, Logger.CATEGORY_NETWORK, e)
            ApiResult.Error(errorMessage, e)
        }
    }
    
    /**
     * Get next bus arrivals for a specific stop and line
     */
    suspend fun getNextBusForStopAndLine(stopId: String, line: String): ApiResult<NextBusResponse> = withContext(Dispatchers.IO) {
        try {
            Logger.info("Fetching next bus arrivals for stop: $stopId, line: $line", Logger.CATEGORY_NETWORK)
            val response = apiService.getNextBusForStopAndLine(stopId, line)
            
            if (response.isSuccessful) {
                val arrivals = response.body()
                Logger.info("Next bus arrivals retrieved for stop: $stopId, line: $line", Logger.CATEGORY_NETWORK)
                ApiResult.Success(arrivals!!)
            } else {
                val errorMessage = "Failed to get next bus for stop $stopId, line $line: HTTP ${response.code()}"
                Logger.error(errorMessage, Logger.CATEGORY_NETWORK)
                ApiResult.Error(errorMessage)
            }
        } catch (e: Exception) {
            val errorMessage = "Exception getting next bus for stop $stopId, line $line: ${e.message}"
            Logger.error(errorMessage, Logger.CATEGORY_NETWORK, e)
            ApiResult.Error(errorMessage, e)
        }
    }
    
    // ============================================================================
    // STOPS OPERATIONS
    // ============================================================================
    
    /**
     * Get nearby bus stops using coordinates
     */
    suspend fun getNearbyStops(longitude: Double, latitude: Double, radius: Int = 500): ApiResult<NearStopResponse> = withContext(Dispatchers.IO) {
        try {
            Logger.info("Fetching nearby stops at ($latitude, $longitude) with radius ${radius}m", Logger.CATEGORY_NETWORK)
            val response = apiService.getNearbyStops(longitude, latitude, radius)
            
            if (response.isSuccessful) {
                val stops = response.body()
                Logger.info("Nearby stops retrieved successfully", Logger.CATEGORY_NETWORK)
                ApiResult.Success(stops!!)
            } else {
                val errorMessage = "Failed to get nearby stops: HTTP ${response.code()}"
                Logger.error(errorMessage, Logger.CATEGORY_NETWORK)
                ApiResult.Error(errorMessage)
            }
        } catch (e: Exception) {
            val errorMessage = "Exception getting nearby stops: ${e.message}"
            Logger.error(errorMessage, Logger.CATEGORY_NETWORK, e)
            ApiResult.Error(errorMessage, e)
        }
    }
    
    /**
     * Get nearby bus stops using Location object
     */
    suspend fun getNearbyStops(location: Location, radius: Int = 500): ApiResult<NearStopResponse> {
        return getNearbyStops(location.longitude, location.latitude, radius)
    }
    
    // ============================================================================
    // ARRIVAL WATCH OPERATIONS
    // ============================================================================
    
    /**
     * Start arrival watch (legacy endpoint)
     */
    suspend fun startArrivalWatch(deviceToken: String, stopId: String, line: String): ApiResult<ArrivalWatchResponse> = withContext(Dispatchers.IO) {
        try {
            Logger.info("Starting arrival watch for stop: $stopId, line: $line", Logger.CATEGORY_NETWORK)
            val request = ArrivalWatchRequest(deviceToken, stopId, line, "android-user")
            val response = apiService.startArrivalWatch(request)
            
            if (response.isSuccessful) {
                val result = response.body()
                Logger.info("Arrival watch started successfully", Logger.CATEGORY_NETWORK)
                ApiResult.Success(result!!)
            } else {
                val errorMessage = "Failed to start arrival watch: HTTP ${response.code()}"
                Logger.error(errorMessage, Logger.CATEGORY_NETWORK)
                ApiResult.Error(errorMessage)
            }
        } catch (e: Exception) {
            val errorMessage = "Exception starting arrival watch: ${e.message}"
            Logger.error(errorMessage, Logger.CATEGORY_NETWORK, e)
            ApiResult.Error(errorMessage, e)
        }
    }
    
    /**
     * Start arrival watch for live activity
     */
    suspend fun startArrivalWatchLiveActivity(deviceToken: String, stopId: String, line: String, userId: String): ApiResult<ArrivalWatchLiveActivityResponse> = withContext(Dispatchers.IO) {
        try {
            Logger.info("Starting live activity arrival watch for stop: $stopId, line: $line, user: $userId", Logger.CATEGORY_NETWORK)
            val request = ArrivalWatchRequest(deviceToken, stopId, line, userId)
            val response = apiService.startArrivalWatchLiveActivity(request)
            
            if (response.isSuccessful) {
                val result = response.body()
                Logger.info("Live activity arrival watch started successfully", Logger.CATEGORY_NETWORK)
                ApiResult.Success(result!!)
            } else {
                val errorMessage = "Failed to start live activity arrival watch: HTTP ${response.code()}"
                Logger.error(errorMessage, Logger.CATEGORY_NETWORK)
                ApiResult.Error(errorMessage)
            }
        } catch (e: Exception) {
            val errorMessage = "Exception starting live activity arrival watch: ${e.message}"
            Logger.error(errorMessage, Logger.CATEGORY_NETWORK, e)
            ApiResult.Error(errorMessage, e)
        }
    }
    
    /**
     * Stop arrival watch for live activity
     */
    suspend fun stopArrivalWatchLiveActivity(userId: String, deviceToken: String, stopId: String, line: String): ApiResult<ArrivalWatchStopResponse> = withContext(Dispatchers.IO) {
        try {
            Logger.info("Stopping live activity arrival watch for stop: $stopId, line: $line, user: $userId", Logger.CATEGORY_NETWORK)
            val request = ArrivalWatchStopRequest(userId, deviceToken, stopId, line)
            val response = apiService.stopArrivalWatchLiveActivity(request)
            
            if (response.isSuccessful) {
                val result = response.body()
                Logger.info("Live activity arrival watch stopped successfully", Logger.CATEGORY_NETWORK)
                ApiResult.Success(result!!)
            } else {
                val errorMessage = "Failed to stop live activity arrival watch: HTTP ${response.code()}"
                Logger.error(errorMessage, Logger.CATEGORY_NETWORK)
                ApiResult.Error(errorMessage)
            }
        } catch (e: Exception) {
            val errorMessage = "Exception stopping live activity arrival watch: ${e.message}"
            Logger.error(errorMessage, Logger.CATEGORY_NETWORK, e)
            ApiResult.Error(errorMessage, e)
        }
    }
    
    /**
     * Get user's active arrival watches
     */
    suspend fun getUserWatches(userId: String): ApiResult<UserWatchesResponse> = withContext(Dispatchers.IO) {
        try {
            Logger.info("Fetching active watches for user: $userId", Logger.CATEGORY_NETWORK)
            val response = apiService.getUserWatches(userId)
            
            if (response.isSuccessful) {
                val watches = response.body()
                Logger.info("User watches retrieved: ${watches?.count ?: 0} active watches", Logger.CATEGORY_NETWORK)
                ApiResult.Success(watches!!)
            } else {
                val errorMessage = "Failed to get user watches: HTTP ${response.code()}"
                Logger.error(errorMessage, Logger.CATEGORY_NETWORK)
                ApiResult.Error(errorMessage)
            }
        } catch (e: Exception) {
            val errorMessage = "Exception getting user watches: ${e.message}"
            Logger.error(errorMessage, Logger.CATEGORY_NETWORK, e)
            ApiResult.Error(errorMessage, e)
        }
    }
    
    // ============================================================================
    // DEVICE MANAGEMENT OPERATIONS
    // ============================================================================
    
    /**
     * Register device public key
     */
    suspend fun registerDeviceKey(deviceId: String, publicKey: String, appId: String): ApiResult<RegisterDeviceKeyResponse> = withContext(Dispatchers.IO) {
        try {
            Logger.info("Registering device key for device: $deviceId", Logger.CATEGORY_NETWORK)
            val request = RegisterDeviceKeyRequest(deviceId, publicKey, appId)
            val response = apiService.registerDeviceKey(request)
            
            if (response.isSuccessful) {
                val result = response.body()
                Logger.info("Device key registered successfully", Logger.CATEGORY_NETWORK)
                ApiResult.Success(result!!)
            } else {
                val errorMessage = "Failed to register device key: HTTP ${response.code()}"
                Logger.error(errorMessage, Logger.CATEGORY_NETWORK)
                ApiResult.Error(errorMessage)
            }
        } catch (e: Exception) {
            val errorMessage = "Exception registering device key: ${e.message}"
            Logger.error(errorMessage, Logger.CATEGORY_NETWORK, e)
            ApiResult.Error(errorMessage, e)
        }
    }
    
    // ============================================================================
    // RESULT WRAPPER
    // ============================================================================
    
    /**
     * Wrapper for API operation results
     */
    sealed class ApiResult<out T> {
        data class Success<out T>(val data: T) : ApiResult<T>()
        data class Error(val message: String, val exception: Exception? = null) : ApiResult<Nothing>()
    }
}
