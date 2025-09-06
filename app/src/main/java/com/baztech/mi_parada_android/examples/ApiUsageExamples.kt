package com.baztech.mi_parada_android.examples

import android.location.Location
import com.baztech.mi_parada_android.managers.MiParadaApiManager
import com.baztech.mi_parada_android.utils.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Comprehensive examples of how to use the Mi Parada API.
 * This file demonstrates all available API operations with proper error handling.
 */
class ApiUsageExamples {
    
    private val apiManager = MiParadaApiManager()
    private val scope = CoroutineScope(Dispatchers.IO)
    
    // ============================================================================
    // SERVER INFO EXAMPLES
    // ============================================================================
    
    fun exampleGetServerInfo() {
        scope.launch {
            when (val result = apiManager.getServerInfo()) {
                is MiParadaApiManager.ApiResult.Success -> {
                    val serverInfo = result.data
                    Logger.info("Server: ${serverInfo.message}", Logger.CATEGORY_NETWORK)
                    Logger.info("Available endpoints: ${serverInfo.endpoints.size}", Logger.CATEGORY_NETWORK)
                }
                is MiParadaApiManager.ApiResult.Error -> {
                    Logger.error("Failed to get server info: ${result.message}", Logger.CATEGORY_NETWORK, result.exception)
                }
            }
        }
    }
    
    fun exampleCheckHealth() {
        scope.launch {
            when (val result = apiManager.checkHealth()) {
                is MiParadaApiManager.ApiResult.Success -> {
                    val health = result.data
                    Logger.info("Health check: ${health.message}", Logger.CATEGORY_NETWORK)
                    Logger.info("Server timestamp: ${health.timestamp}", Logger.CATEGORY_NETWORK)
                }
                is MiParadaApiManager.ApiResult.Error -> {
                    Logger.error("Health check failed: ${result.message}", Logger.CATEGORY_NETWORK, result.exception)
                }
            }
        }
    }
    
    // ============================================================================
    // BUS LINES EXAMPLES
    // ============================================================================
    
    fun exampleGetAvailableLines() {
        scope.launch {
            when (val result = apiManager.getAvailableLines()) {
                is MiParadaApiManager.ApiResult.Success -> {
                    val lines = result.data
                    Logger.info("Available lines for date: ${lines.date}", Logger.CATEGORY_NETWORK)
                    Logger.info("Found ${lines.data.size} bus lines", Logger.CATEGORY_NETWORK)
                    
                    // Log first few lines as examples
                    lines.data.take(3).forEach { line ->
                        Logger.info("Line ${line.label}: ${line.nameFrom} → ${line.nameTo}", Logger.CATEGORY_NETWORK)
                    }
                }
                is MiParadaApiManager.ApiResult.Error -> {
                    Logger.error("Failed to get available lines: ${result.message}", Logger.CATEGORY_NETWORK, result.exception)
                }
            }
        }
    }
    
    fun exampleGetLinesList() {
        scope.launch {
            when (val result = apiManager.getLinesList()) {
                is MiParadaApiManager.ApiResult.Success -> {
                    val linesList = result.data
                    Logger.info("Lines list: ${linesList.count} unique lines", Logger.CATEGORY_NETWORK)
                    
                    // Log first few lines with colors
                    linesList.lines.take(3).forEach { line ->
                        Logger.info("Line ${line.label}: ${line.externalFrom} → ${line.externalTo}", Logger.CATEGORY_NETWORK)
                        Logger.info("  Colors: BG=${line.colorBackground}, FG=${line.colorForeground}", Logger.CATEGORY_NETWORK)
                    }
                }
                is MiParadaApiManager.ApiResult.Error -> {
                    Logger.error("Failed to get lines list: ${result.message}", Logger.CATEGORY_NETWORK, result.exception)
                }
            }
        }
    }
    
    // ============================================================================
    // ITINERARY EXAMPLES
    // ============================================================================
    
    fun exampleGetItinerary(lineLabel: String) {
        scope.launch {
            when (val result = apiManager.getItinerary(lineLabel)) {
                is MiParadaApiManager.ApiResult.Success -> {
                    val itinerary = result.data
                    Logger.info("Itinerary for line ${itinerary.label} retrieved", Logger.CATEGORY_NETWORK)
                    Logger.info("Itinerary data: ${itinerary.data}", Logger.CATEGORY_NETWORK)
                }
                is MiParadaApiManager.ApiResult.Error -> {
                    Logger.error("Failed to get itinerary for line $lineLabel: ${result.message}", Logger.CATEGORY_NETWORK, result.exception)
                }
            }
        }
    }
    
    // ============================================================================
    // BUS ARRIVALS EXAMPLES
    // ============================================================================
    
    fun exampleGetNextBusForStop(stopId: String) {
        scope.launch {
            when (val result = apiManager.getNextBusForStop(stopId)) {
                is MiParadaApiManager.ApiResult.Success -> {
                    val arrivals = result.data
                    Logger.info("Next bus arrivals for stop ${arrivals.stop}", Logger.CATEGORY_NETWORK)
                    
                    // Log arrival details
                    arrivals.data.data.forEach { busData ->
                        busData.Arrive.forEach { arrival ->
                            Logger.info("Line ${arrival.line}: ${arrival.busTimeLeft}s away, ${arrival.busDistance}m distance", Logger.CATEGORY_NETWORK)
                        }
                    }
                }
                is MiParadaApiManager.ApiResult.Error -> {
                    Logger.error("Failed to get next bus for stop $stopId: ${result.message}", Logger.CATEGORY_NETWORK, result.exception)
                }
            }
        }
    }
    
    fun exampleGetNextBusForStopAndLine(stopId: String, line: String) {
        scope.launch {
            when (val result = apiManager.getNextBusForStopAndLine(stopId, line)) {
                is MiParadaApiManager.ApiResult.Success -> {
                    val arrivals = result.data
                    Logger.info("Next bus arrivals for stop ${arrivals.stop}, line $line", Logger.CATEGORY_NETWORK)
                    
                    // Log arrival details
                    arrivals.data.data.forEach { busData ->
                        busData.Arrive.forEach { arrival ->
                            Logger.info("Line ${arrival.line}: ${arrival.busTimeLeft}s away, ${arrival.busDistance}m distance", Logger.CATEGORY_NETWORK)
                            arrival.geometry?.let { geometry ->
                                if (geometry.coordinates.size >= 2) {
                                    Logger.info("  Bus location: ${geometry.coordinates[1]}, ${geometry.coordinates[0]}", Logger.CATEGORY_NETWORK)
                                }
                            }
                        }
                    }
                }
                is MiParadaApiManager.ApiResult.Error -> {
                    Logger.error("Failed to get next bus for stop $stopId, line $line: ${result.message}", Logger.CATEGORY_NETWORK, result.exception)
                }
            }
        }
    }
    
    // ============================================================================
    // STOPS EXAMPLES
    // ============================================================================
    
    fun exampleGetNearbyStops(location: Location) {
        scope.launch {
            when (val result = apiManager.getNearbyStops(location, 500)) {
                is MiParadaApiManager.ApiResult.Success -> {
                    val stops = result.data
                    Logger.info("Nearby stops retrieved successfully", Logger.CATEGORY_NETWORK)
                    Logger.info("Stops data: ${stops.data}", Logger.CATEGORY_NETWORK)
                }
                is MiParadaApiManager.ApiResult.Error -> {
                    Logger.error("Failed to get nearby stops: ${result.message}", Logger.CATEGORY_NETWORK, result.exception)
                }
            }
        }
    }
    
    fun exampleGetNearbyStopsByCoordinates(latitude: Double, longitude: Double) {
        scope.launch {
            when (val result = apiManager.getNearbyStops(longitude, latitude, 300)) {
                is MiParadaApiManager.ApiResult.Success -> {
                    val stops = result.data
                    Logger.info("Nearby stops within 300m retrieved", Logger.CATEGORY_NETWORK)
                    Logger.info("Stops data: ${stops.data}", Logger.CATEGORY_NETWORK)
                }
                is MiParadaApiManager.ApiResult.Error -> {
                    Logger.error("Failed to get nearby stops: ${result.message}", Logger.CATEGORY_NETWORK, result.exception)
                }
            }
        }
    }
    
    // ============================================================================
    // ARRIVAL WATCH EXAMPLES
    // ============================================================================
    
    fun exampleStartArrivalWatch(deviceToken: String, stopId: String, line: String) {
        scope.launch {
            when (val result = apiManager.startArrivalWatch(deviceToken, stopId, line)) {
                is MiParadaApiManager.ApiResult.Success -> {
                    val watch = result.data
                    Logger.info("Arrival watch started successfully", Logger.CATEGORY_NETWORK)
                    Logger.info("Watch data: ${watch.data}", Logger.CATEGORY_NETWORK)
                }
                is MiParadaApiManager.ApiResult.Error -> {
                    Logger.error("Failed to start arrival watch: ${result.message}", Logger.CATEGORY_NETWORK, result.exception)
                }
            }
        }
    }
    
    fun exampleStartLiveActivityWatch(deviceToken: String, stopId: String, line: String, userId: String) {
        scope.launch {
            when (val result = apiManager.startArrivalWatchLiveActivity(deviceToken, stopId, line, userId)) {
                is MiParadaApiManager.ApiResult.Success -> {
                    val watch = result.data
                    Logger.info("Live activity watch started: ${watch.message}", Logger.CATEGORY_NETWORK)
                    Logger.info("Watch record: ${watch.data.deviceToken} at ${watch.data.timestamp}", Logger.CATEGORY_NETWORK)
                }
                is MiParadaApiManager.ApiResult.Error -> {
                    Logger.error("Failed to start live activity watch: ${result.message}", Logger.CATEGORY_NETWORK, result.exception)
                }
            }
        }
    }
    
    fun exampleStopLiveActivityWatch(userId: String, deviceToken: String, stopId: String, line: String) {
        scope.launch {
            when (val result = apiManager.stopArrivalWatchLiveActivity(userId, deviceToken, stopId, line)) {
                is MiParadaApiManager.ApiResult.Success -> {
                    val watch = result.data
                    Logger.info("Live activity watch stopped: ${watch.message}", Logger.CATEGORY_NETWORK)
                    Logger.info("Watch stopped at: ${watch.data.stoppedAt}", Logger.CATEGORY_NETWORK)
                }
                is MiParadaApiManager.ApiResult.Error -> {
                    Logger.error("Failed to stop live activity watch: ${result.message}", Logger.CATEGORY_NETWORK, result.exception)
                }
            }
        }
    }
    
    fun exampleGetUserWatches(userId: String) {
        scope.launch {
            when (val result = apiManager.getUserWatches(userId)) {
                is MiParadaApiManager.ApiResult.Success -> {
                    val watches = result.data
                    Logger.info("User has ${watches.count} active watches", Logger.CATEGORY_NETWORK)
                    
                    watches.data.forEach { watch ->
                        Logger.info("Watch: Line ${watch.line} at stop ${watch.stopId}", Logger.CATEGORY_NETWORK)
                        Logger.info("  Started: ${watch.timestamp}", Logger.CATEGORY_NETWORK)
                        if (watch.stoppedAt != null) {
                            Logger.info("  Stopped: ${watch.stoppedAt}", Logger.CATEGORY_NETWORK)
                        }
                    }
                }
                is MiParadaApiManager.ApiResult.Error -> {
                    Logger.error("Failed to get user watches: ${result.message}", Logger.CATEGORY_NETWORK, result.exception)
                }
            }
        }
    }
    
    // ============================================================================
    // DEVICE MANAGEMENT EXAMPLES
    // ============================================================================
    
    fun exampleRegisterDeviceKey(deviceId: String, publicKey: String) {
        scope.launch {
            when (val result = apiManager.registerDeviceKey(deviceId, publicKey, "android-app")) {
                is MiParadaApiManager.ApiResult.Success -> {
                    val response = result.data
                    Logger.info("Device key registered: ${response.message}", Logger.CATEGORY_NETWORK)
                }
                is MiParadaApiManager.ApiResult.Error -> {
                    Logger.error("Failed to register device key: ${result.message}", Logger.CATEGORY_NETWORK, result.exception)
                }
            }
        }
    }
    
    // ============================================================================
    // COMPREHENSIVE EXAMPLE
    // ============================================================================
    
    /**
     * Comprehensive example showing a typical app workflow
     */
    fun exampleCompleteWorkflow(location: Location) {
        scope.launch {
            Logger.info("Starting complete API workflow example", Logger.CATEGORY_NETWORK)
            
            // 1. Check server health
            when (val healthResult = apiManager.checkHealth()) {
                is MiParadaApiManager.ApiResult.Success -> {
                    Logger.info("Server is healthy: ${healthResult.data.message}", Logger.CATEGORY_NETWORK)
                    
                    // 2. Get nearby stops
                    when (val stopsResult = apiManager.getNearbyStops(location, 500)) {
                        is MiParadaApiManager.ApiResult.Success -> {
                            Logger.info("Found nearby stops", Logger.CATEGORY_NETWORK)
                            
                            // 3. Get available lines
                            when (val linesResult = apiManager.getAvailableLines()) {
                                is MiParadaApiManager.ApiResult.Success -> {
                                    Logger.info("Available lines: ${linesResult.data.data.size}", Logger.CATEGORY_NETWORK)
                                    
                                    // 4. Get next bus for first available line at first stop
                                    val firstLine = linesResult.data.data.firstOrNull()
                                    if (firstLine != null) {
                                        // This would need actual stop IDs from the stops data
                                        Logger.info("Would get next bus for line ${firstLine.label}", Logger.CATEGORY_NETWORK)
                                    }
                                }
                                is MiParadaApiManager.ApiResult.Error -> {
                                    Logger.error("Failed to get available lines: ${linesResult.message}", Logger.CATEGORY_NETWORK, linesResult.exception)
                                }
                            }
                        }
                        is MiParadaApiManager.ApiResult.Error -> {
                            Logger.error("Failed to get nearby stops: ${stopsResult.message}", Logger.CATEGORY_NETWORK, stopsResult.exception)
                        }
                    }
                }
                is MiParadaApiManager.ApiResult.Error -> {
                    Logger.error("Server health check failed: ${healthResult.message}", Logger.CATEGORY_NETWORK, healthResult.exception)
                }
            }
        }
    }
}
