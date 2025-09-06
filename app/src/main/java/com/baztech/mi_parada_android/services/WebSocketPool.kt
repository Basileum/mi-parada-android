package com.baztech.mi_parada_android.services

import com.baztech.mi_parada_android.models.ConnectionState
import com.baztech.mi_parada_android.models.WebSocketConnection
import com.baztech.mi_parada_android.utils.Logger
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Manages a pool of WebSocket connections for different stop/line combinations
 */
class WebSocketPool {
    
    // Service reference for message handling
    private var service: WebSocketPoolService? = null
    
    private val connections = ConcurrentHashMap<String, WebSocketConnection>()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val client = OkHttpClient()
    private val maxConnections = 10
    private val connectionCounter = AtomicInteger(0)
    
    // Cleanup job
    private var cleanupJob: Job? = null
    
    init {
        startCleanupTask()
    }
    
    /**
     * Set the service reference for message handling
     */
    fun setService(service: WebSocketPoolService) {
        this.service = service
    }
    
    /**
     * Connect to a specific stop/line combination
     */
    suspend fun connect(stopId: String, lineId: String? = null): WebSocketConnection {
        val connectionKey = generateConnectionKey(stopId, lineId)
        
        // Check if connection already exists
        connections[connectionKey]?.let { existingConnection ->
            if (existingConnection.isHealthy()) {
                Logger.info("Reusing existing healthy connection: $connectionKey", Logger.CATEGORY_NETWORK)
                return existingConnection
            } else {
                Logger.info("Removing unhealthy connection: $connectionKey", Logger.CATEGORY_NETWORK)
                disconnect(connectionKey)
            }
        }
        
        // Check connection limit
        if (connections.size >= maxConnections) {
            cleanupOldestConnection()
        }
        
        // Create new connection
        Logger.info("Creating new WebSocket connection: $connectionKey", Logger.CATEGORY_NETWORK)
        val connection = createNewConnection(stopId, lineId, connectionKey)
        connections[connectionKey] = connection
        
        return connection
    }
    
    /**
     * Disconnect a specific connection
     */
    fun disconnect(connectionKey: String) {
        connections[connectionKey]?.let { connection ->
            Logger.info("Disconnecting WebSocket: $connectionKey", Logger.CATEGORY_NETWORK)
            connection.webSocket?.close(1000, "Client disconnect")
            connection.reset()
            connections.remove(connectionKey)
        }
    }
    
    /**
     * Get a specific connection
     */
    fun getConnection(connectionKey: String): WebSocketConnection? {
        return connections[connectionKey]
    }
    
    /**
     * Get connection by stop and line
     */
    fun getConnection(stopId: String, lineId: String? = null): WebSocketConnection? {
        val connectionKey = generateConnectionKey(stopId, lineId)
        return connections[connectionKey]
    }
    
    /**
     * Get all active connections
     */
    fun getAllConnections(): Map<String, WebSocketConnection> {
        return connections.toMap()
    }
    
    /**
     * Cleanup stale connections
     */
    fun cleanupStaleConnections() {
        val staleConnections = connections.values.filter { it.isStale() }
        staleConnections.forEach { connection ->
            Logger.info("Cleaning up stale connection: ${connection.connectionKey}", Logger.CATEGORY_NETWORK)
            disconnect(connection.connectionKey)
        }
    }
    
    /**
     * Disconnect all connections
     */
    fun disconnectAll() {
        Logger.info("Disconnecting all WebSocket connections", Logger.CATEGORY_NETWORK)
        connections.keys.toList().forEach { connectionKey ->
            disconnect(connectionKey)
        }
    }
    
    /**
     * Generate connection key
     */
    private fun generateConnectionKey(stopId: String, lineId: String?): String {
        return if (lineId != null) "$stopId:$lineId" else "$stopId:all"
    }
    
    /**
     * Create a new WebSocket connection
     */
    private suspend fun createNewConnection(
        stopId: String, 
        lineId: String?, 
        connectionKey: String
    ): WebSocketConnection {
        val connection = WebSocketConnection(
            connectionKey = connectionKey,
            stopId = stopId,
            lineId = lineId,
            state = ConnectionState.CONNECTING,
            webSocket = null,
            lastMessageTime = System.currentTimeMillis(),
            sessionId = null,
            isAuthenticated = false,
            clientId = null,
            handshakeNonce = null,
            handshakeTimestamp = 0L
        )
        
        // Build WebSocket URL
        val baseUrl = com.baztech.mi_parada_android.BuildConfig.MI_PARADA_API_BASE_URL
        val wsUrl = baseUrl.replace("http://", "ws://").replace("https://", "wss://") + "/ws"
        
        val request = Request.Builder()
            .url(wsUrl)
            .addHeader("Upgrade", "websocket")
            .addHeader("Connection", "Upgrade")
            .build()
        
        val webSocket = client.newWebSocket(request, createWebSocketListener(connection))
        connection.webSocket = webSocket
        
        return connection
    }
    
    /**
     * Create WebSocket listener for a specific connection
     */
    private fun createWebSocketListener(connection: WebSocketConnection): WebSocketListener {
        return object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Logger.info("WebSocket connected: ${connection.connectionKey}", Logger.CATEGORY_NETWORK)
                connection.state = ConnectionState.CONNECTING
                connection.updateLastMessageTime()
            }
            
            override fun onMessage(webSocket: WebSocket, text: String) {
                connection.updateLastMessageTime()
                // Delegate message handling to the service
                service?.handleMessage(connection, text)
            }
            
            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                Logger.info("WebSocket closed: ${connection.connectionKey} - $code: $reason", Logger.CATEGORY_NETWORK)
                connection.state = ConnectionState.DISCONNECTED
                connection.reset()
                // Notify service to update connection status
                service?.updateConnectionStatus()
            }
            
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Logger.error("WebSocket failure: ${connection.connectionKey}", Logger.CATEGORY_NETWORK, t)
                connection.state = ConnectionState.ERROR
                // Notify service to update connection status
                service?.updateConnectionStatus()
            }
        }
    }
    
    /**
     * Cleanup oldest connection when limit is reached
     */
    private fun cleanupOldestConnection() {
        val oldestConnection = connections.values.minByOrNull { it.lastMessageTime }
        oldestConnection?.let { connection ->
            Logger.info("Connection limit reached, removing oldest: ${connection.connectionKey}", Logger.CATEGORY_NETWORK)
            disconnect(connection.connectionKey)
        }
    }
    
    /**
     * Start background cleanup task
     */
    private fun startCleanupTask() {
        cleanupJob = scope.launch {
            while (isActive) {
                delay(30000) // Run every 30 seconds
                cleanupStaleConnections()
            }
        }
    }
    
    /**
     * Cleanup resources
     */
    fun cleanup() {
        cleanupJob?.cancel()
        disconnectAll()
        scope.cancel()
    }
}
