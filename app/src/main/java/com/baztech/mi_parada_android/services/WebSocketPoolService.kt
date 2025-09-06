package com.baztech.mi_parada_android.services

import com.baztech.mi_parada_android.models.*
import com.baztech.mi_parada_android.utils.Logger
import com.baztech.mi_parada_android.utils.RequestSigner
import com.google.gson.Gson
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.Response

/**
 * WebSocket service that manages multiple connections through a connection pool
 */
class WebSocketPoolService {
    
    private val gson = Gson()
    private val pool = WebSocketPool()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    init {
        pool.setService(this)
    }
    
    // Global state for UI consumption
    private val _connectionStatus = MutableStateFlow(WebSocketConnectionStatus(connected = false))
    val connectionStatus: StateFlow<WebSocketConnectionStatus> = _connectionStatus.asStateFlow()
    
    private val _arrivalUpdates = MutableStateFlow<Map<String, List<EMTBusArrival>>>(emptyMap())
    val arrivalUpdates: StateFlow<Map<String, List<EMTBusArrival>>> = _arrivalUpdates.asStateFlow()
    
    // Track per-connection arrival updates
    private val connectionArrivals = mutableMapOf<String, List<EMTBusArrival>>()
    
    /**
     * Subscribe to real-time updates for a specific bus stop
     */
    suspend fun subscribeToStop(stopId: String, line: String? = null) {
        try {
            val connection = pool.connect(stopId, line)
            Logger.info("Subscribing to stop: $stopId${line?.let { " line: $it" } ?: ""}", Logger.CATEGORY_NETWORK)
            
            // Wait for authentication to complete
            waitForAuthentication(connection)
            
            // Send subscription message
            sendSubscriptionMessage(connection, stopId, line)
            
        } catch (e: Exception) {
            Logger.error("Failed to subscribe to stop: $stopId", Logger.CATEGORY_NETWORK, e)
        }
    }
    
    /**
     * Unsubscribe from real-time updates for a specific bus stop
     */
    fun unsubscribeFromStop(stopId: String, line: String? = null) {
        val connectionKey = if (line != null) "$stopId:$line" else "$stopId:all"
        Logger.info("Unsubscribing from stop: $stopId${line?.let { " line: $it" } ?: ""}", Logger.CATEGORY_NETWORK)
        
        // Remove arrival data
        connectionArrivals.remove(connectionKey)
        updateGlobalArrivals()
        
        // Disconnect from pool
        pool.disconnect(connectionKey)
        
        // Update connection status
        updateConnectionStatus()
    }
    
    /**
     * Get arrival updates for a specific stop
     */
    fun getArrivalsForStop(stopId: String): List<EMTBusArrival> {
        val connectionKey = "$stopId:all"
        return connectionArrivals[connectionKey] ?: emptyList()
    }
    
    /**
     * Get connection status for a specific stop
     */
    fun getConnectionStatus(stopId: String): WebSocketConnectionStatus {
        val connection = pool.getConnection(stopId)
        return if (connection != null && connection.isHealthy()) {
            WebSocketConnectionStatus(connected = true, message = "Connected")
        } else {
            WebSocketConnectionStatus(connected = false, message = "Disconnected")
        }
    }
    
    /**
     * Clear all arrival updates
     */
    fun clearArrivalUpdates() {
        connectionArrivals.clear()
        _arrivalUpdates.value = emptyMap()
    }
    
    /**
     * Disconnect all connections
     */
    fun disconnectAll() {
        Logger.info("Disconnecting all WebSocket connections", Logger.CATEGORY_NETWORK)
        pool.disconnectAll()
        connectionArrivals.clear()
        _arrivalUpdates.value = emptyMap()
        _connectionStatus.value = WebSocketConnectionStatus(connected = false, message = "Disconnected")
    }
    
    /**
     * Update connection status based on active connections
     */
    fun updateConnectionStatus() {
        val hasActiveConnections = pool.getAllConnections().values.any { it.isHealthy() && it.isAuthenticated }
        _connectionStatus.value = if (hasActiveConnections) {
            WebSocketConnectionStatus(connected = true, message = "Connected")
        } else {
            WebSocketConnectionStatus(connected = false, message = "Disconnected")
        }
    }
    
    /**
     * Wait for authentication to complete
     */
    private suspend fun waitForAuthentication(connection: WebSocketConnection, timeoutMs: Long = 10000) {
        val startTime = System.currentTimeMillis()
        
        while (System.currentTimeMillis() - startTime < timeoutMs) {
            if (connection.isAuthenticated) {
                return
            }
            delay(100)
        }
        
        throw Exception("Authentication timeout for ${connection.connectionKey}")
    }
    
    /**
     * Send subscription message to a connection
     */
    private fun sendSubscriptionMessage(connection: WebSocketConnection, stopId: String, line: String?) {
        val subscriptionMessage = SubscribeMessage(
            stop = stopId,
            line = line
        )
        
        val message = gson.toJson(subscriptionMessage)
        Logger.debug("Sending subscription message: $message", Logger.CATEGORY_NETWORK)
        
        connection.webSocket?.send(message)
    }
    
    /**
     * Handle incoming WebSocket messages for a specific connection
     */
    fun handleMessage(connection: WebSocketConnection, text: String) {
        connection.updateLastMessageTime()
        
        try {
            val message = gson.fromJson(text, WebSocketMessage::class.java)
            
            when (message.type) {
                "handshake_challenge" -> {
                    handleHandshakeChallenge(connection, text)
                }
                "handshake_success" -> {
                    handleHandshakeSuccess(connection, text)
                }
                "bus_update" -> {
                    if (connection.isAuthenticated) {
                        val busUpdate = gson.fromJson(text, BusUpdateMessage::class.java)
                        handleBusUpdate(connection, busUpdate)
                    } else {
                        Logger.warning("Received bus update but not authenticated for ${connection.connectionKey}", Logger.CATEGORY_NETWORK)
                    }
                }
                "subscription_success" -> {
                    Logger.info("Subscription successful for ${connection.connectionKey}", Logger.CATEGORY_NETWORK)
                    connection.state = ConnectionState.SUBSCRIBED
                }
                "error" -> {
                    val errorMessage = gson.fromJson(text, ErrorMessage::class.java)
                    Logger.error("WebSocket error for ${connection.connectionKey}: ${errorMessage.code} - ${errorMessage.message}", Logger.CATEGORY_NETWORK)
                    connection.state = ConnectionState.ERROR
                    updateConnectionStatus()
                }
            }
        } catch (e: Exception) {
            Logger.error("Error parsing WebSocket message for ${connection.connectionKey}", Logger.CATEGORY_NETWORK, e)
        }
    }
    
    /**
     * Handle handshake challenge for a specific connection
     */
    private fun handleHandshakeChallenge(connection: WebSocketConnection, text: String) {
        try {
            val challenge = gson.fromJson(text, HandshakeChallenge::class.java)
            
            connection.clientId = challenge.clientId
            connection.handshakeNonce = challenge.nonce
            connection.handshakeTimestamp = challenge.timestamp
            
            Logger.info("Handshake challenge received for ${connection.connectionKey}", Logger.CATEGORY_NETWORK)
            
            // Send authentication response
            sendAuthenticationResponse(connection)
            
        } catch (e: Exception) {
            Logger.error("Error handling handshake challenge for ${connection.connectionKey}", Logger.CATEGORY_NETWORK, e)
        }
    }
    
    /**
     * Handle handshake success for a specific connection
     */
    private fun handleHandshakeSuccess(connection: WebSocketConnection, text: String) {
        try {
            val success = gson.fromJson(text, HandshakeSuccess::class.java)
            
            connection.sessionId = success.sessionId
            connection.isAuthenticated = true
            
            Logger.info("Authentication successful for ${connection.connectionKey}, session: ${success.sessionId}", Logger.CATEGORY_NETWORK)
            
            // Update global connection status to connected
            _connectionStatus.value = WebSocketConnectionStatus(connected = true, message = "Connected")
            
        } catch (e: Exception) {
            Logger.error("Error handling handshake success for ${connection.connectionKey}", Logger.CATEGORY_NETWORK, e)
        }
    }
    
    /**
     * Handle bus update for a specific connection
     */
    private fun handleBusUpdate(connection: WebSocketConnection, busUpdate: BusUpdateMessage) {
        try {
            // Parse the data field as EMTApiResponse
            val emtResponse = gson.fromJson(gson.toJson(busUpdate.data), EMTApiResponse::class.java)
            val arrivals = emtResponse.data.flatMap { it.Arrive }
            val connectionKey = connection.connectionKey
            
            // Store arrivals for this connection
            connectionArrivals[connectionKey] = arrivals
            
            // Update global arrivals
            updateGlobalArrivals()
            
            Logger.info("Received bus update for ${connection.connectionKey}: ${arrivals.size} arrivals", Logger.CATEGORY_NETWORK)
            
        } catch (e: Exception) {
            Logger.error("Error handling bus update for ${connection.connectionKey}", Logger.CATEGORY_NETWORK, e)
        }
    }
    
    /**
     * Send authentication response for a specific connection
     */
    private fun sendAuthenticationResponse(connection: WebSocketConnection) {
        try {
            val deviceId = RequestSigner.getDeviceId() ?: throw IllegalStateException("Device ID not available")
            
            // Build canonical payload for WebSocket handshake (same format as original WebSocketService)
            val payloadString = "WEBSOCKET_HANDSHAKE\n${connection.clientId}\n${connection.handshakeNonce}\n${connection.handshakeTimestamp}\n"
            Logger.debug("WebSocket handshake payload for ${connection.connectionKey}: $payloadString", Logger.CATEGORY_NETWORK)
            
            // Sign the payload
            val signature = RequestSigner.signWebSocketHandshake(payloadString)
            Logger.debug("WebSocket handshake signature generated for ${connection.connectionKey}: ${signature.take(20)}...", Logger.CATEGORY_NETWORK)
            
            val authMessage = AuthenticateMessage(
                type = "authenticate",
                deviceId = deviceId,
                signature = signature
            )
            
            val message = gson.toJson(authMessage)
            Logger.debug("Sending authentication message for ${connection.connectionKey}: $message", Logger.CATEGORY_NETWORK)
            
            connection.webSocket?.send(message)
            
        } catch (e: Exception) {
            Logger.error("Error sending authentication response for ${connection.connectionKey}", Logger.CATEGORY_NETWORK, e)
        }
    }
    
    /**
     * Update global arrival updates from all connections
     */
    private fun updateGlobalArrivals() {
        val allArrivals = mutableMapOf<String, List<EMTBusArrival>>()
        
        connectionArrivals.forEach { (connectionKey, arrivals) ->
            val stopId = connectionKey.split(":")[0]
            allArrivals[stopId] = arrivals
        }
        
        _arrivalUpdates.value = allArrivals
    }
    
    /**
     * Cleanup resources
     */
    fun cleanup() {
        pool.cleanup()
        scope.cancel()
    }
}
