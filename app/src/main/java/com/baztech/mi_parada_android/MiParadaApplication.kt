package com.baztech.mi_parada_android

import android.app.Application
import com.baztech.mi_parada_android.managers.DeviceManager
import com.baztech.mi_parada_android.managers.MiParadaApiManager
import com.baztech.mi_parada_android.managers.WebSocketManager
import com.baztech.mi_parada_android.managers.BusLinesCacheManager
import com.baztech.mi_parada_android.managers.BusLinesManager
import com.baztech.mi_parada_android.utils.Logger
import com.baztech.mi_parada_android.utils.NetworkConfigValidator
import com.baztech.mi_parada_android.utils.NetworkDiagnostics
import com.baztech.mi_parada_android.utils.RequestSigner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

class MiParadaApplication : Application() {
    
    // Application-wide coroutine scope
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    
    init {
        // This will be called when the class is instantiated
        android.util.Log.d("MiParada", "MiParadaApplication constructor called")
    }
    
    override fun onCreate() {
        super.onCreate()
        
        // Force log to confirm onCreate is called
        android.util.Log.d("MiParada", "MiParadaApplication onCreate() called")
        
        // Initialize logging system
        Logger.init(this, debugMode = BuildConfig.DEBUG)
        
        // Log app startup
        Logger.info("MiParada app started", Logger.CATEGORY_NAVIGATION)
        Logger.userAction("APP_LAUNCH", mapOf(
            "version" to "1.0.2",
            "buildType" to if (BuildConfig.DEBUG) "debug" else "release"
        ))
        
        // Add immediate debug log to confirm Application class is called
        Logger.debug("Application.onCreate() called - starting initialization", Logger.CATEGORY_SYSTEM)
        
        // Validate network configuration
        validateNetworkConfiguration()
        
        // Run network diagnostics
        runNetworkDiagnostics()
        
        // Initialize request signing
        initializeRequestSigning()
        
        // Initialize device registration and WebSocket service in proper sequence
        initializeDeviceRegistrationAndWebSocket()
        
        // Initialize bus lines cache
        initializeBusLinesCache()
    }
    
    /**
     * Validates network configuration at startup
     */
    private fun validateNetworkConfiguration() {
        Logger.debug("validateNetworkConfiguration() called", Logger.CATEGORY_SYSTEM)
        
        try {
            val baseUrl = BuildConfig.MI_PARADA_API_BASE_URL
            Logger.info("Validating network configuration - Base URL: $baseUrl", Logger.CATEGORY_SYSTEM)
            
            val validation = NetworkConfigValidator.validateNetworkConfig(baseUrl)
            when (validation) {
                is NetworkConfigValidator.ValidationResult.Success -> {
                    Logger.info("Network configuration validation successful", Logger.CATEGORY_SYSTEM)
                    
                    // Log the derived WebSocket URL for debugging
                    val wsUrl = NetworkConfigValidator.buildWebSocketUrl(baseUrl)
                    Logger.debug("WebSocket URL will be: $wsUrl", Logger.CATEGORY_SYSTEM)
                }
                is NetworkConfigValidator.ValidationResult.Error -> {
                    Logger.error("Network configuration validation failed: ${validation.message}", Logger.CATEGORY_SYSTEM)
                    Logger.userAction("CONFIG_ERROR", mapOf(
                        "error" to validation.message,
                        "baseUrl" to baseUrl
                    ))
                }
            }
        } catch (e: Exception) {
            Logger.error("Unexpected error during network configuration validation", Logger.CATEGORY_SYSTEM, e)
        }
    }
    
    /**
     * Runs comprehensive network diagnostics
     */
    private fun runNetworkDiagnostics() {
        Logger.debug("runNetworkDiagnostics() called", Logger.CATEGORY_SYSTEM)
        
        applicationScope.launch(Dispatchers.IO) {
            try {
                val baseUrl = BuildConfig.MI_PARADA_API_BASE_URL
                Logger.info("Running network diagnostics for: $baseUrl", Logger.CATEGORY_SYSTEM)
                
                val diagnostics = NetworkDiagnostics.runNetworkDiagnostics(baseUrl)
                diagnostics.logResults()
                
                // Log user action for analytics
                Logger.userAction("NETWORK_DIAGNOSTICS", mapOf(
                    "baseUrl" to baseUrl,
                    "dnsSuccess" to (diagnostics.dnsTest is NetworkDiagnostics.DnsTestResult.Success),
                    "httpSuccess" to (diagnostics.httpTest is NetworkDiagnostics.HttpTestResult.Success)
                ))
                
            } catch (e: Exception) {
                Logger.error("Failed to run network diagnostics", Logger.CATEGORY_SYSTEM, e)
            }
        }
    }
    
    /**
     * Initializes request signing with a unique device ID.
     */
    private fun initializeRequestSigning() {
        Logger.debug("initializeRequestSigning() called", Logger.CATEGORY_SYSTEM)
        
        try {
            // Use DeviceManager to generate a proper device ID
            val deviceManager = DeviceManager(this)
            val deviceId = deviceManager.generateDeviceId()
            
            // Initialize the request signer
            RequestSigner.initialize(deviceId)
            
            Logger.info("Request signing initialized with device ID: $deviceId", Logger.CATEGORY_SYSTEM)
        } catch (e: Exception) {
            Logger.error("Failed to initialize request signing", Logger.CATEGORY_SYSTEM, e)
        }
    }
    
    /**
     * Initializes device registration with the backend.
     * This happens asynchronously to not block app startup.
     * Returns a boolean indicating if registration was successful.
     */
    private suspend fun initializeDeviceRegistration(): Boolean {
        Logger.debug("initializeDeviceRegistration() called", Logger.CATEGORY_SYSTEM)
        
        return try {
            Logger.debug("Starting device registration in coroutine", Logger.CATEGORY_SYSTEM)
            
            // Get device ID and public key from RequestSigner
            val deviceId = RequestSigner.getDeviceId()
            val publicKey = RequestSigner.getPublicKeyPem()
            
            if (deviceId == null || publicKey == null) {
                Logger.error("RequestSigner not properly initialized", Logger.CATEGORY_SYSTEM)
                return false
            }
            
            Logger.info("Registering device with backend - Device ID: $deviceId", Logger.CATEGORY_SYSTEM)
            
                            // Use the new API manager for device registration
                val apiManager = MiParadaApiManager()
                Logger.info("Attempting device registration with device ID: $deviceId", Logger.CATEGORY_SYSTEM)
                when (val result = apiManager.registerDeviceKey(deviceId, publicKey, "android-app")) {
                    is MiParadaApiManager.ApiResult.Success -> {
                        Logger.info("Device registration successful: ${result.data.message}", Logger.CATEGORY_SYSTEM)
                        Logger.info("Device is now registered and ready for WebSocket authentication", Logger.CATEGORY_SYSTEM)
                        true
                    }
                    is MiParadaApiManager.ApiResult.Error -> {
                        Logger.error("Device registration failed: ${result.message}", Logger.CATEGORY_SYSTEM, result.exception)
                        Logger.error("WebSocket authentication will likely fail due to unregistered device", Logger.CATEGORY_SYSTEM)
                        false
                    }
                }
            
        } catch (e: Exception) {
            Logger.error("Unexpected error during device registration", Logger.CATEGORY_SYSTEM, e)
            false
        }
    }
    
    /**
     * Initializes device registration and WebSocket service in proper sequence.
     * WebSocket will only connect after device registration is successful.
     * Includes retry mechanism for device registration.
     */
    private fun initializeDeviceRegistrationAndWebSocket() {
        Logger.debug("initializeDeviceRegistrationAndWebSocket() called", Logger.CATEGORY_SYSTEM)
        
        applicationScope.launch {
            try {
                // First, register the device with the backend (with retry)
                Logger.info("Starting device registration process", Logger.CATEGORY_SYSTEM)
                val registrationSuccess = initializeDeviceRegistrationWithRetry()
                
                if (registrationSuccess) {
                    Logger.info("Device registration successful, initializing WebSocket service", Logger.CATEGORY_SYSTEM)
                    
                    // Only initialize WebSocket after successful device registration
                    try {
                        WebSocketManager.initialize()
                        Logger.info("WebSocket service initialized after device registration", Logger.CATEGORY_SYSTEM)
                    } catch (e: Exception) {
                        Logger.error("Failed to initialize WebSocket service after device registration", Logger.CATEGORY_SYSTEM, e)
                    }
                } else {
                    Logger.error("Device registration failed after retries, skipping WebSocket initialization", Logger.CATEGORY_SYSTEM)
                }
                
            } catch (e: Exception) {
                Logger.error("Unexpected error during device registration and WebSocket initialization", Logger.CATEGORY_SYSTEM, e)
            }
        }
    }
    
    /**
     * Attempts device registration with retry mechanism.
     * Retries up to 3 times with exponential backoff.
     */
    private suspend fun initializeDeviceRegistrationWithRetry(): Boolean {
        val maxRetries = 3
        var retryCount = 0
        
        while (retryCount < maxRetries) {
            try {
                Logger.info("Device registration attempt ${retryCount + 1}/$maxRetries", Logger.CATEGORY_SYSTEM)
                
                val success = initializeDeviceRegistration()
                if (success) {
                    return true
                }
                
                retryCount++
                if (retryCount < maxRetries) {
                    val delayMs = 1000L * (1 shl retryCount) // Exponential backoff: 2s, 4s, 8s
                    Logger.info("Device registration failed, retrying in ${delayMs}ms", Logger.CATEGORY_SYSTEM)
                    delay(delayMs)
                }
                
            } catch (e: Exception) {
                Logger.error("Exception during device registration attempt ${retryCount + 1}", Logger.CATEGORY_SYSTEM, e)
                retryCount++
                if (retryCount < maxRetries) {
                    val delayMs = 1000L * (1 shl retryCount)
                    Logger.info("Retrying device registration in ${delayMs}ms", Logger.CATEGORY_SYSTEM)
                    delay(delayMs)
                }
            }
        }
        
        Logger.error("Device registration failed after $maxRetries attempts", Logger.CATEGORY_SYSTEM)
        return false
    }
    
    /**
     * Initializes bus lines cache with data from API.
     * This happens asynchronously to not block app startup.
     */
    private fun initializeBusLinesCache() {
        Logger.debug("initializeBusLinesCache() called", Logger.CATEGORY_SYSTEM)
        
        applicationScope.launch {
            try {
                Logger.debug("Starting bus lines cache initialization in coroutine", Logger.CATEGORY_SYSTEM)
                
                // Get the cache manager instance
                val cacheManager = BusLinesCacheManager.getInstance(this@MiParadaApplication)
                val busLinesManager = BusLinesManager(this@MiParadaApplication)
                
                Logger.info("Initializing bus lines cache", Logger.CATEGORY_SYSTEM)
                
                // Refresh cache if needed (this will load from cache if fresh, or fetch from API if needed)
                cacheManager.refreshIfNeeded(busLinesManager)
                
                // Log cache information
                Logger.info("Bus lines cache initialized: ${cacheManager.getCacheInfo()}", Logger.CATEGORY_SYSTEM)
                
            } catch (e: Exception) {
                Logger.error("Unexpected error during bus lines cache initialization", Logger.CATEGORY_SYSTEM, e)
            }
        }
    }
    
    override fun onTerminate() {
        super.onTerminate()
        
        // Cleanup WebSocket service
        WebSocketManager.cleanup()
        Logger.info("WebSocket service cleaned up", Logger.CATEGORY_SYSTEM)
    }
}
