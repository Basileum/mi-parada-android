package com.baztech.mi_parada_android.managers

import android.content.Context
import android.content.SharedPreferences
import com.baztech.mi_parada_android.models.BusLine
import com.baztech.mi_parada_android.utils.Logger
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.*

/**
 * Manager class for caching bus lines data with daily refresh functionality
 */
class BusLinesCacheManager private constructor(context: Context) {
    
    companion object {
        private const val PREFS_NAME = "bus_lines_cache"
        private const val KEY_BUS_LINES = "bus_lines_data"
        private const val KEY_LAST_FETCH = "last_fetch_timestamp"
        private const val REFRESH_INTERVAL_HOURS = 24L // Refresh every 24 hours
        
        @Volatile
        private var INSTANCE: BusLinesCacheManager? = null
        
        fun getInstance(context: Context): BusLinesCacheManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: BusLinesCacheManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
    
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()
    
    // State flow for reactive updates
    private val _busLinesState = MutableStateFlow<List<BusLine>>(emptyList())
    val busLinesState: StateFlow<List<BusLine>> = _busLinesState.asStateFlow()
    
    // Loading state
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    init {
        // Load cached data on initialization
        loadCachedData()
    }
    
    /**
     * Checks if the cached data needs to be refreshed
     */
    private fun needsRefresh(): Boolean {
        val lastFetch = prefs.getLong(KEY_LAST_FETCH, 0L)
        val currentTime = System.currentTimeMillis()
        val timeDifference = currentTime - lastFetch
        val refreshIntervalMs = REFRESH_INTERVAL_HOURS * 60 * 60 * 1000 // Convert hours to milliseconds
        
        return timeDifference >= refreshIntervalMs
    }
    
    /**
     * Loads cached data from SharedPreferences
     */
    private fun loadCachedData() {
        try {
            val cachedData = prefs.getString(KEY_BUS_LINES, null)
            if (cachedData != null) {
                val type = object : TypeToken<List<BusLine>>() {}.type
                val busLines: List<BusLine> = gson.fromJson(cachedData, type)
                _busLinesState.value = busLines
                
                Logger.info(
                    "BusLinesCacheManager: Loaded ${busLines.size} bus lines from cache",
                    Logger.CATEGORY_NETWORK
                )
            } else {
                Logger.info(
                    "BusLinesCacheManager: No cached data available",
                    Logger.CATEGORY_NETWORK
                )
            }
        } catch (e: Exception) {
            Logger.error(
                "BusLinesCacheManager: Error loading cached data",
                Logger.CATEGORY_NETWORK,
                e
            )
            _busLinesState.value = emptyList()
        }
    }
    
    /**
     * Saves bus lines data to cache
     */
    private fun saveToCache(busLines: List<BusLine>) {
        try {
            val jsonData = gson.toJson(busLines)
            prefs.edit()
                .putString(KEY_BUS_LINES, jsonData)
                .putLong(KEY_LAST_FETCH, System.currentTimeMillis())
                .apply()
            
            Logger.info(
                "BusLinesCacheManager: Saved ${busLines.size} bus lines to cache",
                Logger.CATEGORY_NETWORK
            )
        } catch (e: Exception) {
            Logger.error(
                "BusLinesCacheManager: Error saving to cache",
                Logger.CATEGORY_NETWORK,
                e
            )
        }
    }
    
    /**
     * Fetches bus lines data if needed and updates cache
     * This should be called once at app startup
     */
    suspend fun refreshIfNeeded(busLinesManager: BusLinesManager) {
        if (!needsRefresh() && _busLinesState.value.isNotEmpty()) {
            Logger.info(
                "BusLinesCacheManager: Cache is fresh, no refresh needed",
                Logger.CATEGORY_NETWORK
            )
            return
        }
        
        Logger.info(
            "BusLinesCacheManager: Refreshing bus lines data",
            Logger.CATEGORY_NETWORK
        )
        
        _isLoading.value = true
        
        try {
            when (val result = busLinesManager.getBusLines()) {
                is BusLinesManager.BusLinesResult.Success -> {
                    _busLinesState.value = result.busLines
                    saveToCache(result.busLines)
                    
                    Logger.info(
                        "BusLinesCacheManager: Successfully refreshed ${result.busLines.size} bus lines",
                        Logger.CATEGORY_NETWORK
                    )
                }
                is BusLinesManager.BusLinesResult.Error -> {
                    Logger.error(
                        "BusLinesCacheManager: Failed to refresh bus lines: ${result.message}",
                        Logger.CATEGORY_NETWORK,
                        result.exception
                    )
                    
                    // If we have cached data, keep using it
                    if (_busLinesState.value.isEmpty()) {
                        Logger.warning(
                            "BusLinesCacheManager: No cached data available, using empty list",
                            Logger.CATEGORY_NETWORK
                        )
                    }
                }
            }
        } finally {
            _isLoading.value = false
        }
    }
    
    /**
     * Forces a refresh of the bus lines data regardless of cache status
     */
    suspend fun forceRefresh(busLinesManager: BusLinesManager) {
        Logger.info(
            "BusLinesCacheManager: Force refreshing bus lines data",
            Logger.CATEGORY_NETWORK
        )
        
        _isLoading.value = true
        
        try {
            when (val result = busLinesManager.getBusLines()) {
                is BusLinesManager.BusLinesResult.Success -> {
                    _busLinesState.value = result.busLines
                    saveToCache(result.busLines)
                    
                    Logger.info(
                        "BusLinesCacheManager: Successfully force refreshed ${result.busLines.size} bus lines",
                        Logger.CATEGORY_NETWORK
                    )
                }
                is BusLinesManager.BusLinesResult.Error -> {
                    Logger.error(
                        "BusLinesCacheManager: Failed to force refresh bus lines: ${result.message}",
                        Logger.CATEGORY_NETWORK,
                        result.exception
                    )
                }
            }
        } finally {
            _isLoading.value = false
        }
    }
    
    /**
     * Gets the current bus lines data
     */
    fun getBusLines(): List<BusLine> = _busLinesState.value
    
    /**
     * Clears the cache
     */
    fun clearCache() {
        prefs.edit().clear().apply()
        _busLinesState.value = emptyList()
        Logger.info(
            "BusLinesCacheManager: Cache cleared",
            Logger.CATEGORY_NETWORK
        )
    }
    
    /**
     * Gets cache information for debugging
     */
    fun getCacheInfo(): String {
        val lastFetch = prefs.getLong(KEY_LAST_FETCH, 0L)
        val lastFetchDate = if (lastFetch > 0) Date(lastFetch) else "Never"
        val needsRefresh = needsRefresh()
        val cachedCount = _busLinesState.value.size
        
        return "Cache Info: " +
               "Last fetch: $lastFetchDate, " +
               "Cached lines: $cachedCount, " +
               "Needs refresh: $needsRefresh"
    }
}
