package com.baztech.mi_parada_android.models

import okhttp3.WebSocket

/**
 * Represents a single WebSocket connection for a specific stop/line combination
 */
data class WebSocketConnection(
    val connectionKey: String,
    val stopId: String,
    val lineId: String?,
    var state: ConnectionState,
    var webSocket: WebSocket?,
    var lastMessageTime: Long,
    var sessionId: String?,
    var isAuthenticated: Boolean,
    var clientId: String?,
    var handshakeNonce: String?,
    var handshakeTimestamp: Long
) {
    /**
     * Check if connection is ready for use
     */
    fun isReadyForUse(): Boolean {
        return state == ConnectionState.SUBSCRIBED && webSocket != null
    }
    
    /**
     * Check if connection is stale (no messages for 60 seconds)
     */
    fun isStale(): Boolean {
        val now = System.currentTimeMillis()
        return (now - lastMessageTime) > 60000 // 60 seconds
    }
    
    /**
     * Check if connection is healthy (ready for use and not stale)
     */
    fun isHealthy(): Boolean {
        return isReadyForUse() && !isStale()
    }
    
    /**
     * Update last message time
     */
    fun updateLastMessageTime() {
        lastMessageTime = System.currentTimeMillis()
    }
    
    /**
     * Reset connection state
     */
    fun reset() {
        state = ConnectionState.DISCONNECTED
        webSocket = null
        sessionId = null
        isAuthenticated = false
        clientId = null
        handshakeNonce = null
        handshakeTimestamp = 0L
    }
}

/**
 * Connection states for WebSocket connections
 */
enum class ConnectionState {
    CONNECTING,
    SUBSCRIBED,
    DISCONNECTED,
    ERROR
}

