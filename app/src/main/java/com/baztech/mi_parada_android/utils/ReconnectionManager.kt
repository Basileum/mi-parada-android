package com.baztech.mi_parada_android.utils

import kotlinx.coroutines.*
import kotlin.math.pow

/**
 * Manages WebSocket reconnection with exponential backoff
 */
class ReconnectionManager(
    private val scope: CoroutineScope,
    private val onReconnect: suspend () -> Unit
) {
    private var retryCount = 0
    private var reconnectJob: Job? = null
    
    companion object {
        private const val MAX_RETRIES = 5
        private const val BASE_DELAY_MS = 1000L // 1 second
        private const val MAX_DELAY_MS = 30000L // 30 seconds
    }
    
    /**
     * Schedule a reconnection attempt with exponential backoff
     */
    fun scheduleReconnect() {
        if (retryCount >= MAX_RETRIES) {
            Logger.warning("Max reconnection attempts ($MAX_RETRIES) reached. Stopping reconnection attempts.", Logger.CATEGORY_NETWORK)
            return
        }
        
        // Cancel any existing reconnect job
        reconnectJob?.cancel()
        
        reconnectJob = scope.launch {
            val delay = calculateDelay()
            retryCount++
            
            Logger.info("Scheduling reconnection attempt $retryCount/$MAX_RETRIES in ${delay}ms", Logger.CATEGORY_NETWORK)
            
            try {
                delay(delay)
                onReconnect()
            } catch (e: CancellationException) {
                Logger.debug("Reconnection cancelled", Logger.CATEGORY_NETWORK)
                throw e
            } catch (e: Exception) {
                Logger.error("Reconnection attempt $retryCount failed: ${e.message}", Logger.CATEGORY_NETWORK, e)
                // Schedule next attempt
                scheduleReconnect()
            }
        }
    }
    
    /**
     * Calculate delay with exponential backoff and jitter
     */
    private fun calculateDelay(): Long {
        val exponentialDelay = BASE_DELAY_MS * (2.0.pow(retryCount)).toLong()
        val cappedDelay = minOf(exponentialDelay, MAX_DELAY_MS)
        
        // Add jitter (±25%) to prevent thundering herd
        val jitter = (cappedDelay * 0.25 * (Math.random() - 0.5)).toLong()
        return maxOf(1000L, cappedDelay + jitter) // Minimum 1 second
    }
    
    /**
     * Reset retry count (call when connection is successful)
     */
    fun resetRetryCount() {
        retryCount = 0
        reconnectJob?.cancel()
        reconnectJob = null
        Logger.debug("Reconnection retry count reset", Logger.CATEGORY_NETWORK)
    }
    
    /**
     * Cancel any pending reconnection attempts
     */
    fun cancelReconnection() {
        reconnectJob?.cancel()
        reconnectJob = null
        Logger.debug("Reconnection attempts cancelled", Logger.CATEGORY_NETWORK)
    }
    
    /**
     * Get current retry count
     */
    fun getRetryCount(): Int = retryCount
    
    /**
     * Check if max retries reached
     */
    fun isMaxRetriesReached(): Boolean = retryCount >= MAX_RETRIES
}
