package com.baztech.mi_parada_android.utils

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manager for handling MapLibre recovery operations
 * Provides a way to trigger map recovery from anywhere in the app
 */
object MapRecoveryManager {
    
    private val _recoveryTrigger = MutableStateFlow(0)
    val recoveryTrigger: StateFlow<Int> = _recoveryTrigger.asStateFlow()
    
    private var recoveryCount = 0
    private var lastRecoveryTime = 0L
    private const val MIN_RECOVERY_INTERVAL_MS = 5000L // 5 seconds between recoveries
    
    /**
     * Trigger a map recovery operation
     * This will cause the map to reload its style and recreate annotations
     */
    fun triggerRecovery(reason: String = "Unknown") {
        val currentTime = System.currentTimeMillis()
        
        // Prevent too frequent recovery attempts
        if (currentTime - lastRecoveryTime < MIN_RECOVERY_INTERVAL_MS) {
            Logger.warning("Map recovery throttled - too frequent attempts", Logger.CATEGORY_MAP)
            return
        }
        
        recoveryCount++
        lastRecoveryTime = currentTime
        
        Logger.info("Triggering map recovery #$recoveryCount - Reason: $reason", Logger.CATEGORY_MAP)
        _recoveryTrigger.value = recoveryCount
    }
    
    /**
     * Check if recovery is needed based on error type
     */
    fun shouldTriggerRecovery(throwable: Throwable): Boolean {
        return when {
            throwable is IllegalStateException && 
            throwable.message?.contains("Calling getImage when a newer style is loading/has loaded") == true -> true
            
            throwable.message?.contains("The style has to be non-null and fully loaded") == true -> true
            
            else -> false
        }
    }
    
    /**
     * Get the current recovery count
     */
    fun getRecoveryCount(): Int = recoveryCount
    
    /**
     * Reset recovery statistics (useful for testing)
     */
    fun reset() {
        recoveryCount = 0
        lastRecoveryTime = 0L
        _recoveryTrigger.value = 0
        Logger.info("Map recovery manager reset", Logger.CATEGORY_MAP)
    }
}
