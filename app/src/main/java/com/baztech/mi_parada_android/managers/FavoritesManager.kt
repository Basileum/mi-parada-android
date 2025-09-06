package com.baztech.mi_parada_android.managers

import android.content.Context
import android.content.SharedPreferences
import com.baztech.mi_parada_android.models.FavoriteBusStop
import com.baztech.mi_parada_android.models.FavoriteCategory
import com.baztech.mi_parada_android.ui.components.BusStopData
import com.baztech.mi_parada_android.utils.Logger
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manager class to handle favorite bus stops with categories
 */
class FavoritesManager private constructor(context: Context) {
    
    companion object {
        private const val PREFS_NAME = "favorites_prefs"
        private const val KEY_FAVORITES = "favorites"
        
        @Volatile
        private var INSTANCE: FavoritesManager? = null
        
        fun getInstance(context: Context): FavoritesManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: FavoritesManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
    
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()
    private val _favorites = MutableStateFlow<List<FavoriteBusStop>>(emptyList())
    val favorites: StateFlow<List<FavoriteBusStop>> = _favorites.asStateFlow()
    
    init {
        loadFavorites()
    }
    
    /**
     * Add a bus stop to favorites with category and selected lines
     */
    fun addToFavorites(
        busStop: BusStopData,
        category: FavoriteCategory,
        selectedLines: List<String>
    ): Boolean {
        return try {
            val favorite = FavoriteBusStop(
                stopId = busStop.stopId,
                stopName = busStop.stopName,
                latitude = busStop.latitude,
                longitude = busStop.longitude,
                address = busStop.address,
                category = category,
                selectedLines = selectedLines
            )
            
            val currentFavorites = _favorites.value.toMutableList()
            
            // Remove existing favorite for this stop if it exists
            currentFavorites.removeAll { it.stopId == busStop.stopId }
            
            // Add new favorite
            currentFavorites.add(favorite)
            
            _favorites.value = currentFavorites
            saveFavorites()
            
            Logger.info("Added to favorites: ${busStop.stopName} (${category.name})", Logger.CATEGORY_USER_ACTION)
            true
        } catch (e: Exception) {
            Logger.error("Error adding to favorites: ${e.message}", Logger.CATEGORY_ERROR)
            false
        }
    }
    
    /**
     * Remove a bus stop from favorites
     */
    fun removeFromFavorites(stopId: String): Boolean {
        return try {
            val currentFavorites = _favorites.value.toMutableList()
            val removed = currentFavorites.removeAll { it.stopId == stopId }
            
            if (removed) {
                _favorites.value = currentFavorites
                saveFavorites()
                Logger.info("Removed from favorites: $stopId", Logger.CATEGORY_USER_ACTION)
            }
            
            removed
        } catch (e: Exception) {
            Logger.error("Error removing from favorites: ${e.message}", Logger.CATEGORY_ERROR)
            false
        }
    }
    
    /**
     * Check if a bus stop is in favorites
     */
    fun isFavorite(stopId: String): Boolean {
        return _favorites.value.any { it.stopId == stopId }
    }
    
    /**
     * Get favorite by stop ID
     */
    fun getFavorite(stopId: String): FavoriteBusStop? {
        return _favorites.value.find { it.stopId == stopId }
    }
    
    /**
     * Get favorites by category
     */
    fun getFavoritesByCategory(category: FavoriteCategory): List<FavoriteBusStop> {
        return _favorites.value.filter { it.category == category }
    }
    
    private fun loadFavorites() {
        try {
            val favoritesJson = prefs.getString(KEY_FAVORITES, "[]")
            val type = object : TypeToken<List<FavoriteBusStop>>() {}.type
            val favoritesList: List<FavoriteBusStop> = gson.fromJson(favoritesJson, type) ?: emptyList()
            _favorites.value = favoritesList
            Logger.info("Loaded ${favoritesList.size} favorites", Logger.CATEGORY_SYSTEM)
        } catch (e: Exception) {
            Logger.error("Error loading favorites: ${e.message}", Logger.CATEGORY_ERROR)
            _favorites.value = emptyList()
        }
    }
    
    private fun saveFavorites() {
        try {
            val favoritesJson = gson.toJson(_favorites.value)
            prefs.edit().putString(KEY_FAVORITES, favoritesJson).apply()
            Logger.info("Saved ${_favorites.value.size} favorites", Logger.CATEGORY_SYSTEM)
        } catch (e: Exception) {
            Logger.error("Error saving favorites: ${e.message}", Logger.CATEGORY_ERROR)
        }
    }
}
