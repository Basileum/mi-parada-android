package com.baztech.mi_parada_android.services

import com.baztech.mi_parada_android.BuildConfig
import com.baztech.mi_parada_android.models.*
import com.baztech.mi_parada_android.utils.Logger
import com.baztech.mi_parada_android.utils.NetworkConfigValidator
import com.baztech.mi_parada_android.utils.ReconnectionManager
import com.baztech.mi_parada_android.utils.RequestSigner
import com.baztech.mi_parada_android.utils.WebSocketErrorHandler
import com.google.gson.Gson
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.*
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * WebSocket service for real-time bus arrival updates
 */
class WebSocketService {
    
    private val gson = Gson()
    private var webSocket: WebSocket? = null
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
    
    private val _connectionStatus = MutableStateFlow(WebSocketConnectionStatus(connected = false))
    val connectionStatus: StateFlow<WebSocketConnectionStatus> = _connectionStatus.asStateFlow()
    
    private val _arrivalUpdates = MutableStateFlow<Map<String, List<EMTBusArrival>>>(emptyMap())
    val arrivalUpdates: StateFlow<Map<String, List<EMTBusArrival>>> = _arrivalUpdates.asStateFlow()
    
    private val isConnected = AtomicBoolean(false)
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    // Track active subscriptions
    private val activeSubscriptions = mutableSetOf<String>()
    
    
    // Authentication state
    private var isAuthenticated = false
    private var sessionId: String? = null
    private var clientId: String? = null
    private var handshakeNonce: String? = null
    private var handshakeTimestamp: Long = 0
    
    // Reconnection management
    private var reconnectionManager: ReconnectionManager? = null
    
    init {
        // Initialize reconnection manager
        reconnectionManager = ReconnectionManager(scope) {
            connect()
        }
    }
    
    /**
     * Connect to the WebSocket server
     */
    fun connect() {
        if (isConnected.get()) {
            Logger.info("WebSocket already connected", Logger.CATEGORY_NETWORK)
            return
        }
        
        val baseUrl = BuildConfig.MI_PARADA_API_BASE_URL
        
        // Validate network configuration
        val configValidation = NetworkConfigValidator.validateNetworkConfig(baseUrl)
        if (configValidation is NetworkConfigValidator.ValidationResult.Error) {
            Logger.error("Invalid network configuration: ${configValidation.message}", Logger.CATEGORY_NETWORK)
            _connectionStatus.value = WebSocketConnectionStatus(
                connected = false, 
                message = "Configuration error: ${configValidation.message}"
            )
            return
        }
        
        // Build WebSocket URL using the validator
        val wsUrl = NetworkConfigValidator.buildWebSocketUrl(baseUrl)
        
        Logger.info("Connecting to WebSocket: $wsUrl", Logger.CATEGORY_NETWORK)
        Logger.debug("Base URL: $baseUrl", Logger.CATEGORY_NETWORK)
        
        // Enhanced DNS debugging (moved to background thread)
        val uri = java.net.URI(wsUrl)
        Logger.debug("WebSocket URI - Host: ${uri.host}, Port: ${uri.port}, Scheme: ${uri.scheme}", Logger.CATEGORY_NETWORK)
        val request = Request.Builder()
            .url(wsUrl)
            .addHeader("Upgrade", "websocket")
            .addHeader("Connection", "Upgrade")
            .build()
        
        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Logger.info("WebSocket connected successfully", Logger.CATEGORY_NETWORK)
                isConnected.set(true)
                reconnectionManager?.resetRetryCount() // Reset retry count on successful connection
                _connectionStatus.value = WebSocketConnectionStatus(connected = true, message = "Connected")
                
                // Wait for authentication challenge
                Logger.info("WebSocket connected, waiting for authentication challenge", Logger.CATEGORY_NETWORK)
            }
            
            override fun onMessage(webSocket: WebSocket, text: String) {
                Logger.debug("WebSocket message received: $text", Logger.CATEGORY_NETWORK)
                handleMessage(text)
            }
            
            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                Logger.info("WebSocket closing: $code - $reason", Logger.CATEGORY_NETWORK)
                isConnected.set(false)
                _connectionStatus.value = WebSocketConnectionStatus(connected = false, message = "Closing: $reason")
            }
            
            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                Logger.info("WebSocket closed: $code - $reason", Logger.CATEGORY_NETWORK)
                isConnected.set(false)
                
                // Reset authentication state when connection is closed
                isAuthenticated = false
                sessionId = null
                
                _connectionStatus.value = WebSocketConnectionStatus(connected = false, message = "Closed: $reason")
            }
            
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                isConnected.set(false)
                
                // Reset authentication state when connection fails
                isAuthenticated = false
                sessionId = null
                
                // Handle and classify the error
                val wsError = WebSocketErrorHandler.handleError(t)
                WebSocketErrorHandler.logError(wsError, t)
                
                val userMessage = WebSocketErrorHandler.getUserFriendlyMessage(wsError)
                _connectionStatus.value = WebSocketConnectionStatus(connected = false, message = userMessage)
                
                // Attempt to reconnect if error is recoverable
                if (WebSocketErrorHandler.isRecoverableError(wsError)) {
                    Logger.info("Attempting to reconnect due to recoverable error", Logger.CATEGORY_NETWORK)
                    reconnectionManager?.scheduleReconnect()
                } else {
                    Logger.error("Non-recoverable error, not attempting reconnection", Logger.CATEGORY_NETWORK)
                }
            }
        })
    }
    
    /**
     * Disconnect from the WebSocket server
     */
    fun disconnect() {
        Logger.info("Disconnecting WebSocket", Logger.CATEGORY_NETWORK)
        reconnectionManager?.cancelReconnection()
        webSocket?.close(1000, "Client disconnect")
        webSocket = null
        isConnected.set(false)
        
        // Reset authentication state
        isAuthenticated = false
        sessionId = null
        clientId = null
        handshakeNonce = null
        handshakeTimestamp = 0L
        
        _connectionStatus.value = WebSocketConnectionStatus(connected = false, message = "Disconnected")
    }
    
    /**
     * Check if the current session is still valid
     */
    private fun isSessionValid(): Boolean {
        Logger.debug("=== SESSION VALIDATION ===", Logger.CATEGORY_NETWORK)
        Logger.debug("isAuthenticated: $isAuthenticated", Logger.CATEGORY_NETWORK)
        Logger.debug("sessionId: $sessionId", Logger.CATEGORY_NETWORK)
        
        if (!isAuthenticated) {
            Logger.debug("Session invalid: not authenticated or no expiration time", Logger.CATEGORY_NETWORK)
            Logger.debug("=== SESSION VALIDATION END (INVALID) ===", Logger.CATEGORY_NETWORK)
            return false
        }
        
        val currentTime = System.currentTimeMillis()
        val isValid = true // Session is valid if authenticated
        
        Logger.debug("Current time: $currentTime", Logger.CATEGORY_NETWORK)
        Logger.debug("Session valid: $isValid", Logger.CATEGORY_NETWORK)
        
        // Session is always valid if authenticated (no expiration check)
        
        Logger.debug("=== SESSION VALIDATION END ===", Logger.CATEGORY_NETWORK)
        return isValid
    }
    
    /**
     * Subscribe to real-time updates for a specific bus stop
     */
    fun subscribeToStop(stopId: String, line: String? = null) {
        if (!isConnected.get()) {
            Logger.warning("Cannot subscribe: WebSocket not connected", Logger.CATEGORY_NETWORK)
            return
        }
        
        if (!isAuthenticated) {
            Logger.warning("Cannot subscribe: WebSocket not authenticated", Logger.CATEGORY_NETWORK)
            return
        }
        
        // Validate stop ID
        if (stopId.isBlank() || stopId == "Unknown" || stopId == "null") {
            Logger.warning("Cannot subscribe: Invalid stop ID: '$stopId'", Logger.CATEGORY_NETWORK)
            return
        }
        
        val subscriptionKey = if (line != null) "$stopId:$line" else stopId
        
        // Check if already subscribed
        if (activeSubscriptions.contains(subscriptionKey)) {
            Logger.info("Already subscribed to stop: $stopId${line?.let { " line: $it" } ?: ""}", Logger.CATEGORY_NETWORK)
            return
        }
        
        val subscribeMessage = SubscribeMessage(
            stop = stopId,
            line = line
        )
        
        val message = gson.toJson(subscribeMessage)
        Logger.info("Subscribing to stop: $stopId${line?.let { " line: $it" } ?: ""}", Logger.CATEGORY_NETWORK)
        
        val sendResult = webSocket?.send(message)
        if (sendResult == true) {
            activeSubscriptions.add(subscriptionKey)
        }
    }
    
    /**
     * Unsubscribe from real-time updates for a specific bus stop
     */
    fun unsubscribeFromStop(stopId: String, line: String? = null) {
        val subscriptionKey = if (line != null) "$stopId:$line" else stopId
        activeSubscriptions.remove(subscriptionKey)
        
        val unsubscribeMessage = UnsubscribeMessage(
            stop = stopId,
            line = line
        )
        
        val message = gson.toJson(unsubscribeMessage)
        Logger.info("Unsubscribing from stop: $stopId${line?.let { " line: $it" } ?: ""}", Logger.CATEGORY_NETWORK)
        
        webSocket?.send(message)
    }
    
    /**
     * Handle incoming WebSocket messages
     */
    private fun handleMessage(text: String) {
        Logger.debug("=== WEBSOCKET MESSAGE RECEIVED ===", Logger.CATEGORY_NETWORK)
        Logger.debug("Raw message: $text", Logger.CATEGORY_NETWORK)
        Logger.debug("Message length: ${text.length}", Logger.CATEGORY_NETWORK)
        Logger.debug("Current time: ${System.currentTimeMillis()}", Logger.CATEGORY_NETWORK)
        Logger.debug("Session valid: ${isSessionValid()}", Logger.CATEGORY_NETWORK)
        Logger.debug("Session ID: $sessionId", Logger.CATEGORY_NETWORK)
        Logger.debug("Active subscriptions: $activeSubscriptions", Logger.CATEGORY_NETWORK)
        
        try {
            val message = gson.fromJson(text, WebSocketMessage::class.java)
            Logger.debug("Parsed message type: ${message.type}", Logger.CATEGORY_NETWORK)
            
            when (message.type) {
                "handshake_challenge" -> {
                    handleHandshakeChallenge(text)
                }
                "handshake_success" -> {
                    handleHandshakeSuccess(text)
                }
                "bus_update" -> {
                    if (isSessionValid()) {
                        val busUpdate = gson.fromJson(text, BusUpdateMessage::class.java)
                        handleBusUpdate(busUpdate)
                    } else {
                        Logger.warning("Received bus update but session not valid or expired", Logger.CATEGORY_NETWORK)
                    }
                }
                "subscription_success" -> {
                    Logger.debug("=== SUBSCRIPTION SUCCESS MESSAGE ===", Logger.CATEGORY_NETWORK)
                    val subscriptionSuccess = gson.fromJson(text, SubscriptionSuccess::class.java)
                    Logger.info("Subscription successful for stop ${subscriptionSuccess.stop}${subscriptionSuccess.line?.let { " line $it" } ?: ""}", Logger.CATEGORY_NETWORK)
                    Logger.debug("Success stop: ${subscriptionSuccess.stop}", Logger.CATEGORY_NETWORK)
                    Logger.debug("Success line: ${subscriptionSuccess.line}", Logger.CATEGORY_NETWORK)
                    Logger.debug("Success timestamp: ${subscriptionSuccess.timestamp}", Logger.CATEGORY_NETWORK)
                    Logger.debug("Session valid at success time: ${isSessionValid()}", Logger.CATEGORY_NETWORK)
                    Logger.debug("Active subscriptions after success: $activeSubscriptions", Logger.CATEGORY_NETWORK)
                    Logger.debug("=== SUBSCRIPTION SUCCESS MESSAGE END ===", Logger.CATEGORY_NETWORK)
                }
                "error" -> {
                    Logger.debug("=== ERROR MESSAGE HANDLING ===", Logger.CATEGORY_NETWORK)
                    val errorMessage = gson.fromJson(text, ErrorMessage::class.java)
                    Logger.error("WebSocket error: ${errorMessage.code} - ${errorMessage.message}", Logger.CATEGORY_NETWORK)
                    Logger.debug("Error code: ${errorMessage.code}", Logger.CATEGORY_NETWORK)
                    Logger.debug("Error message: ${errorMessage.message}", Logger.CATEGORY_NETWORK)
                    Logger.debug("Session valid at error time: ${isSessionValid()}", Logger.CATEGORY_NETWORK)
                    Logger.debug("Session ID at error time: $sessionId", Logger.CATEGORY_NETWORK)
                    Logger.debug("Current time: ${System.currentTimeMillis()}", Logger.CATEGORY_NETWORK)
                    Logger.debug("Active subscriptions at error time: $activeSubscriptions", Logger.CATEGORY_NETWORK)
                    
                    // Handle UNAUTHORIZED errors for subscriptions
                    if (errorMessage.code == "UNAUTHORIZED") {
                        Logger.warning("Subscription failed due to authentication issue", Logger.CATEGORY_NETWORK)
                        Logger.debug("UNAUTHORIZED error - investigating session state", Logger.CATEGORY_NETWORK)
                        // Don't disconnect on UNAUTHORIZED, just log the error
                    } else {
                        _connectionStatus.value = WebSocketConnectionStatus(connected = false, message = errorMessage.message)
                    }
                    Logger.debug("=== ERROR MESSAGE HANDLING END ===", Logger.CATEGORY_NETWORK)
                }
                else -> {
                    Logger.debug("Unknown WebSocket message type: ${message.type}", Logger.CATEGORY_NETWORK)
                }
            }
        } catch (e: Exception) {
            Logger.error("Failed to parse WebSocket message: ${e.message}", Logger.CATEGORY_NETWORK, e)
        }
    }
    
    /**
     * Handle handshake challenge from server
     */
    private fun handleHandshakeChallenge(text: String) {
        try {
            val challenge = gson.fromJson(text, HandshakeChallenge::class.java)
            
            clientId = challenge.clientId
            handshakeNonce = challenge.nonce
            handshakeTimestamp = challenge.timestamp
            
            Logger.info("Received handshake challenge for client ${challenge.clientId}", Logger.CATEGORY_NETWORK)
            
            // Generate signature and send authentication
            sendAuthentication()
            
        } catch (e: Exception) {
            Logger.error("Failed to handle handshake challenge: ${e.message}", Logger.CATEGORY_NETWORK, e)
        }
    }
    
    /**
     * Handle handshake success from server
     */
    private fun handleHandshakeSuccess(text: String) {
        Logger.debug("=== HANDSHAKE SUCCESS HANDLING ===", Logger.CATEGORY_NETWORK)
        try {
            val success = gson.fromJson(text, HandshakeSuccess::class.java)
            Logger.debug("Raw handshake success: $text", Logger.CATEGORY_NETWORK)
            Logger.debug("Session ID: ${success.sessionId}", Logger.CATEGORY_NETWORK)
            Logger.debug("Expires at: ${success.expiresAt}", Logger.CATEGORY_NETWORK)
            
            sessionId = success.sessionId
            isAuthenticated = true
            
            val currentTime = System.currentTimeMillis()
            Logger.info("Authentication successful, session: ${success.sessionId}", Logger.CATEGORY_NETWORK)
            Logger.debug("Current time: $currentTime", Logger.CATEGORY_NETWORK)
            Logger.debug("Authentication state set to: $isAuthenticated", Logger.CATEGORY_NETWORK)
            _connectionStatus.value = WebSocketConnectionStatus(connected = true, message = "Authenticated")
            
            // Resubscribe to active subscriptions
            scope.launch {
                activeSubscriptions.forEach { subscriptionKey ->
                    val parts = subscriptionKey.split(":")
                    val stop = parts[0]
                    val line = if (parts.size > 1) parts[1] else null
                    subscribeToStop(stop, line)
                }
            }
            
        } catch (e: Exception) {
            Logger.error("Failed to handle handshake success: ${e.message}", Logger.CATEGORY_NETWORK, e)
        }
    }
    
    /**
     * Send authentication message to server
     */
    private fun sendAuthentication() {
        try {
            val deviceId = RequestSigner.getDeviceId()
            if (deviceId == null) {
                Logger.error("Device ID not available for authentication", Logger.CATEGORY_NETWORK)
                return
            }
            
            Logger.info("Attempting WebSocket authentication for device: $deviceId", Logger.CATEGORY_NETWORK)
            
            // Build canonical payload for WebSocket handshake
            val payloadString = "WEBSOCKET_HANDSHAKE\n${clientId}\n${handshakeNonce}\n${handshakeTimestamp}\n"
            Logger.debug("WebSocket handshake payload: $payloadString", Logger.CATEGORY_NETWORK)
            
            // Sign the payload
            val signature = RequestSigner.signWebSocketHandshake(payloadString)
            Logger.debug("WebSocket handshake signature generated: ${signature.take(20)}...", Logger.CATEGORY_NETWORK)
            
            val authMessage = AuthenticateMessage(
                deviceId = deviceId,
                signature = signature
            )
            
            val message = gson.toJson(authMessage)
            Logger.debug("Sending authentication message: $message", Logger.CATEGORY_NETWORK)
            webSocket?.send(message)
            
            Logger.info("Sent authentication message for device $deviceId", Logger.CATEGORY_NETWORK)
            
        } catch (e: Exception) {
            Logger.error("Failed to send authentication: ${e.message}", Logger.CATEGORY_NETWORK, e)
        }
    }
    
    /**
     * Handle bus update messages
     */
    private fun handleBusUpdate(update: BusUpdateMessage) {
        val key = if (update.line != null) "${update.stop}:${update.line}" else update.stop
        
        // Convert the data to EMTBusArrival list
        val arrivals = try {
            val emtResponse = gson.fromJson(gson.toJson(update.data), EMTApiResponse::class.java)
            emtResponse.data.flatMap { it.Arrive }
        } catch (e: Exception) {
            Logger.error("Failed to parse bus update data: ${e.message}", Logger.CATEGORY_NETWORK, e)
            emptyList()
        }
        
        _arrivalUpdates.value = _arrivalUpdates.value.toMutableMap().apply {
            put(key, arrivals)
        }
        
        Logger.info("Received bus update for stop ${update.stop}${update.line?.let { " line $it" } ?: ""}: ${arrivals.size} arrivals", Logger.CATEGORY_NETWORK)
    }
    
    
    /**
     * Get arrival updates for a specific stop and line
     */
    fun getArrivalsForStop(stopId: String, line: String? = null): List<EMTBusArrival> {
        val key = if (line != null) "$stopId:$line" else stopId
        return _arrivalUpdates.value[key] ?: emptyList()
    }
    
    /**
     * Clear all arrival updates
     */
    fun clearArrivalUpdates() {
        _arrivalUpdates.value = emptyMap()
    }
    
    
    /**
     * Cleanup resources
     */
    fun cleanup() {
        disconnect()
        reconnectionManager?.cancelReconnection()
        scope.cancel()
    }
}
