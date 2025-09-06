package com.baztech.mi_parada_android.managers

import com.baztech.mi_parada_android.services.WebSocketPoolService
import com.baztech.mi_parada_android.utils.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Manager for WebSocket connections and real-time bus arrival updates
 * Uses connection pool for multiple simultaneous subscriptions
 */
object WebSocketManager {
    
    private var webSocketService: WebSocketPoolService? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    /**
     * Get the WebSocket service instance
     */
    fun getService(): WebSocketPoolService {
        if (webSocketService == null) {
            webSocketService = WebSocketPoolService()
            Logger.info("WebSocket pool service created", Logger.CATEGORY_SYSTEM)
        }
        return webSocketService!!
    }
    
    /**
     * Initialize the WebSocket service
     * Note: Connections are created on-demand when subscribing to stops
     */
    fun initialize() {
        getService() // Initialize the service
        Logger.info("WebSocket pool service initialized", Logger.CATEGORY_SYSTEM)
    }
    
    /**
     * Cleanup and disconnect the WebSocket service
     */
    fun cleanup() {
        webSocketService?.disconnectAll()
        webSocketService?.cleanup()
        webSocketService = null
        Logger.info("WebSocket pool service cleaned up", Logger.CATEGORY_SYSTEM)
    }
    
    /**
     * Subscribe to real-time updates for a bus stop
     */
    fun subscribeToStop(stopId: String, line: String? = null) {
        scope.launch {
            getService().subscribeToStop(stopId, line)
        }
    }
    
    /**
     * Unsubscribe from real-time updates for a bus stop
     */
    fun unsubscribeFromStop(stopId: String, line: String? = null) {
        getService().unsubscribeFromStop(stopId, line)
    }
    
    /**
     * Get arrival updates for a specific stop
     */
    fun getArrivalsForStop(stopId: String) = 
        getService().getArrivalsForStop(stopId)
    
    /**
     * Get connection status
     */
    fun getConnectionStatus() = getService().connectionStatus
    
    /**
     * Get arrival updates flow
     */
    fun getArrivalUpdates() = getService().arrivalUpdates
    
}
