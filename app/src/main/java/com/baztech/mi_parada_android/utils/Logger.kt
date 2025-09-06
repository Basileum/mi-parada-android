package com.baztech.mi_parada_android.utils

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

/**
 * Comprehensive logging system for MiParada app
 * Provides different log levels and categories for better debugging
 */
object Logger {
    
    private const val TAG = "MiParada"
    private const val MAX_LOG_SIZE = 1024 * 1024 // 1MB
    private const val MAX_LOG_FILES = 5
    private var appContext: android.content.Context? = null
    
    // Log categories
    const val CATEGORY_MAP = "MAP"
    const val CATEGORY_LOCATION = "LOCATION"
    const val CATEGORY_NAVIGATION = "NAVIGATION"
    const val CATEGORY_PERMISSIONS = "PERMISSIONS"
    const val CATEGORY_NETWORK = "NETWORK"
    const val CATEGORY_USER_ACTION = "USER_ACTION"
    const val CATEGORY_ERROR = "ERROR"
    const val CATEGORY_PERFORMANCE = "PERFORMANCE"
    const val CATEGORY_SYSTEM = "SYSTEM"
    
    /**
     * Initialize logging system
     * Should be called in Application.onCreate()
     */
    fun init(context: android.content.Context, debugMode: Boolean = true) {
        appContext = context.applicationContext
        Log.d(TAG, "Logger initialized - Debug mode: $debugMode")
    }
    
    /**
     * Log debug message
     */
    fun debug(message: String, category: String = "", throwable: Throwable? = null) {
        val tag = if (category.isNotEmpty()) "$TAG-$category" else TAG
        Log.d(tag, message, throwable)
        writeToFile("D", tag, message, throwable)
    }
    
    /**
     * Log info message
     */
    fun info(message: String, category: String = "", throwable: Throwable? = null) {
        val tag = if (category.isNotEmpty()) "$TAG-$category" else TAG
        Log.i(tag, message, throwable)
        writeToFile("I", tag, message, throwable)
    }
    
    /**
     * Log warning message
     */
    fun warning(message: String, category: String = "", throwable: Throwable? = null) {
        val tag = if (category.isNotEmpty()) "$TAG-$category" else TAG
        Log.w(tag, message, throwable)
        writeToFile("W", tag, message, throwable)
    }
    
    /**
     * Log error message
     */
    fun error(message: String, category: String = "", throwable: Throwable? = null) {
        val tag = if (category.isNotEmpty()) "$TAG-$category" else TAG
        Log.e(tag, message, throwable)
        writeToFile("E", tag, message, throwable)
    }
    
    /**
     * Log user action (for analytics)
     */
    fun userAction(action: String, details: Map<String, Any> = emptyMap()) {
        val detailsStr = if (details.isNotEmpty()) " - Details: $details" else ""
        info("User Action: $action$detailsStr", CATEGORY_USER_ACTION)
    }
    
    /**
     * Log performance metrics
     */
    fun performance(operation: String, durationMs: Long, details: Map<String, Any> = emptyMap()) {
        val detailsStr = if (details.isNotEmpty()) " - Details: $details" else ""
        info("Performance: $operation took ${durationMs}ms$detailsStr", CATEGORY_PERFORMANCE)
    }
    
    // Throttling state for location logging
    private var lastLocationLogTime = 0L
    private var lastLoggedLatitude = 0.0
    private var lastLoggedLongitude = 0.0
    private const val LOCATION_LOG_THROTTLE_MS = 5000L // 5 seconds
    private const val LOCATION_LOG_DISTANCE_THRESHOLD = 10.0 // 10 meters
    
    /**
     * Log location events
     */
    fun location(latitude: Double, longitude: Double, accuracy: Float? = null) {
        val accuracyStr = if (accuracy != null) " (accuracy: ${accuracy}m)" else ""
        debug("Location: $latitude, $longitude$accuracyStr", CATEGORY_LOCATION)
    }
    
    /**
     * Log location events with throttling to prevent spam
     * Only logs if enough time has passed OR user has moved significantly
     */
    fun locationThrottled(latitude: Double, longitude: Double, accuracy: Float? = null): Boolean {
        val currentTime = System.currentTimeMillis()
        val timeSinceLastLog = currentTime - lastLocationLogTime
        
        // Calculate distance from last logged location (simple approximation)
        val distance = if (lastLoggedLatitude != 0.0 && lastLoggedLongitude != 0.0) {
            calculateDistance(lastLoggedLatitude, lastLoggedLongitude, latitude, longitude)
        } else {
            Double.MAX_VALUE // Force logging if no previous location
        }
        
        val shouldLog = timeSinceLastLog > LOCATION_LOG_THROTTLE_MS || distance > LOCATION_LOG_DISTANCE_THRESHOLD
        
        if (shouldLog) {
            val accuracyStr = if (accuracy != null) " (accuracy: ${accuracy}m)" else ""
            val timeSinceStr = if (lastLocationLogTime > 0) " (${timeSinceLastLog}ms since last)" else " (first location)"
            val distanceStr = if (distance != Double.MAX_VALUE) " (${String.format("%.1f", distance)}m moved)" else ""
            
            debug("Location: $latitude, $longitude$accuracyStr$timeSinceStr$distanceStr", CATEGORY_LOCATION)
            
            // Update throttling state
            lastLocationLogTime = currentTime
            lastLoggedLatitude = latitude
            lastLoggedLongitude = longitude
            
            return true
        }
        
        return false
    }
    
    /**
     * Calculate approximate distance between two lat/lng points in meters
     * Uses simple Euclidean approximation for short distances
     */
    private fun calculateDistance(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val earthRadius = 6371000.0 // Earth radius in meters
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
                kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
                kotlin.math.sin(dLng / 2) * kotlin.math.sin(dLng / 2)
        val c = 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
        return earthRadius * c
    }
    
    /**
     * Log map events
     */
    fun mapEvent(event: String, details: Map<String, Any> = emptyMap()) {
        val detailsStr = if (details.isNotEmpty()) " - Details: $details" else ""
        debug("Map Event: $event$detailsStr", CATEGORY_MAP)
    }
    
    /**
     * Log permission events
     */
    fun permission(permission: String, granted: Boolean) {
        val status = if (granted) "GRANTED" else "DENIED"
        info("Permission: $permission - $status", CATEGORY_PERMISSIONS)
    }
    
    /**
     * Log navigation events
     */
    fun navigation(screen: String, action: String = "OPENED") {
        info("Navigation: $screen - $action", CATEGORY_NAVIGATION)
    }
    
    /**
     * Log network events
     */
    fun network(operation: String, success: Boolean, details: Map<String, Any> = emptyMap()) {
        val status = if (success) "SUCCESS" else "FAILED"
        val detailsStr = if (details.isNotEmpty()) " - Details: $details" else ""
        info("Network: $operation - $status$detailsStr", CATEGORY_NETWORK)
    }
    
    /**
     * Log errors with stack trace
     */
    fun logError(message: String, throwable: Throwable? = null, category: String = CATEGORY_ERROR) {
        error(message, category, throwable)
    }
    
    /**
     * Get log files for debugging
     */
    fun getLogFiles(): List<File> {
        return try {
            val logDir = getLogDirectory()
            if (logDir.exists()) {
                logDir.listFiles()?.filter { it.name.endsWith(".log") }?.sortedByDescending { it.lastModified() } ?: emptyList()
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            logError("Failed to get log files", e)
            emptyList()
        }
    }
    
    /**
     * Clear old log files
     */
    fun clearOldLogs() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val logDir = getLogDirectory()
                if (logDir.exists()) {
                    val logFiles = logDir.listFiles()?.filter { it.name.endsWith(".log") }?.sortedByDescending { it.lastModified() } ?: emptyList()
                    
                    // Keep only the most recent files
                    if (logFiles.size > MAX_LOG_FILES) {
                        logFiles.drop(MAX_LOG_FILES).forEach { it.delete() }
                        debug("Cleared ${logFiles.size - MAX_LOG_FILES} old log files")
                    }
                }
            } catch (e: Exception) {
                logError("Failed to clear old logs", e)
            }
        }
    }
    
    /**
     * Get the log directory (internal storage)
     */
    private fun getLogDirectory(): File {
        return try {
            // Try to use external storage first (if available and writable)
            val externalDir = android.os.Environment.getExternalStorageDirectory()
            val externalLogDir = File(externalDir, "MiParada/logs")
            
            if (externalLogDir.exists() || externalLogDir.mkdirs()) {
                externalLogDir
            } else {
                // Fallback to internal storage
                val context = appContext ?: throw IllegalStateException("Logger not initialized with context")
                val internalDir = File(context.filesDir, "logs")
                if (!internalDir.exists()) {
                    internalDir.mkdirs()
                }
                internalDir
            }
        } catch (e: Exception) {
            debug("External storage not available, using internal storage")
            // Fallback to internal storage
            val context = appContext ?: throw IllegalStateException("Logger not initialized with context")
            val internalDir = File(context.filesDir, "logs")
            if (!internalDir.exists()) {
                internalDir.mkdirs()
            }
            internalDir
        }
    }
    
    /**
     * Write log to file
     */
    private fun writeToFile(level: String, tag: String, message: String, throwable: Throwable?) {
        try {
            val logDir = getLogDirectory()
            if (!logDir.exists()) {
                logDir.mkdirs()
            }
            
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
            val timestamp = dateFormat.format(Date())
            val logFile = File(logDir, "miparada_${SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())}.log")
            
            val logMessage = "$timestamp $level/$tag: $message"
            val fullMessage = if (throwable != null) "$logMessage\n${Log.getStackTraceString(throwable)}" else logMessage
            
            // Check file size and rotate if necessary
            if (logFile.exists() && logFile.length() > MAX_LOG_SIZE) {
                rotateLogFile(logDir, logFile)
            }
            
            logFile.appendText("$fullMessage\n")
        } catch (e: Exception) {
            // Fallback to Android log if file logging fails
            Log.e("Logger", "Failed to write to log file", e)
        }
    }
    
    private fun rotateLogFile(logDir: File, logFile: File) {
        try {
            val timestamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.getDefault()).format(Date())
            val backupFile = File(logDir, "miparada_${timestamp}.log")
            logFile.renameTo(backupFile)
        } catch (e: Exception) {
            Log.e("Logger", "Failed to rotate log file", e)
        }
    }
}
