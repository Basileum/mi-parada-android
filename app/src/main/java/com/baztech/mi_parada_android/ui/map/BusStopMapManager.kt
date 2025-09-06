package com.baztech.mi_parada_android.ui.map

import android.content.Context
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.baztech.mi_parada_android.ui.components.BusStopData
import com.baztech.mi_parada_android.ui.components.createCustomBusStopMarkerBitmap
import com.baztech.mi_parada_android.ui.components.toBusStopData
import com.baztech.mi_parada_android.utils.Logger
import org.maplibre.android.annotations.Marker
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import kotlinx.coroutines.*
import kotlin.math.abs

/**
 * Manages bus stop markers on the map
 */
class BusStopMapManager(private val context: Context) {
    
    companion object {
        private const val MAX_MARKERS = 20 // Limit markers for performance
        private const val COORDINATE_TOLERANCE = 0.0001 // Tolerance for coordinate comparison
        private const val BATCH_SIZE = 5 // Process markers in batches
    }
    
    private var markerCreationJob: Job? = null
    
    /**
     * Adds bus stop markers to the map with improved performance
     * 
     * @param mapLibreMap The MapLibre map instance
     * @param busStops List of bus stop data
     * @param busStopMarkers List to store marker references
     * @param onBusStopClick Callback when a bus stop marker is clicked
     */
    fun addBusStopMarkers(
        mapLibreMap: MapLibreMap,
        busStops: List<Map<String, Any>>,
        busStopMarkers: SnapshotStateList<Marker>,
        onBusStopClick: (BusStopData) -> Unit
    ) {
        Logger.info("Adding ${busStops.size} bus stop markers to map", Logger.CATEGORY_MAP)
        
        // Cancel any ongoing marker creation
        markerCreationJob?.cancel()
        
        // Clear existing markers immediately
        clearMarkers(mapLibreMap, busStopMarkers)
        
        // Process markers in background with batching
        markerCreationJob = CoroutineScope(Dispatchers.IO).launch {
            try {
                val limitedBusStops = busStops.take(MAX_MARKERS)
                val markerDataList = mutableListOf<Pair<BusStopData, android.graphics.Bitmap>>()
                
                // Pre-create all bitmaps in background
                Logger.info("Pre-creating ${limitedBusStops.size} marker bitmaps in background", Logger.CATEGORY_MAP)
                limitedBusStops.forEach { busStopMap ->
                    val busStopData = busStopMap.toBusStopData()
                    if (busStopData != null) {
                        try {
                            val markerBitmap = createCustomBusStopMarkerBitmap(context, markerSize = 80, cornerRadius = 12f)
                            markerDataList.add(busStopData to markerBitmap)
                        } catch (e: Exception) {
                            Logger.error("Failed to create bitmap for ${busStopData.stopName}", Logger.CATEGORY_MAP, e)
                        }
                    }
                }
                
                // Add markers to map in batches on main thread
                withContext(Dispatchers.Main) {
                    Logger.info("Adding ${markerDataList.size} markers to map in batches", Logger.CATEGORY_MAP)
                    
                    markerDataList.chunked(BATCH_SIZE).forEachIndexed { batchIndex, batch ->
                        // Add batch of markers
                        batch.forEach { (busStopData, markerBitmap) ->
                            try {
                                val customIcon = org.maplibre.android.annotations.IconFactory.getInstance(context)
                                    .fromBitmap(markerBitmap)
                                
                                val customMarker = mapLibreMap.addMarker(
                                    MarkerOptions()
                                        .position(LatLng(busStopData.latitude, busStopData.longitude))
                                        .title(busStopData.stopName)
                                        .snippet("Tap to view details")
                                        .icon(customIcon)
                                )
                                
                                if (customMarker != null) {
                                    busStopMarkers.add(customMarker)
                                }
                            } catch (e: Exception) {
                                Logger.error("Failed to add marker for ${busStopData.stopName}", Logger.CATEGORY_MAP, e)
                            }
                        }
                        
                        // Small delay between batches to prevent UI blocking
                        if (batchIndex < markerDataList.chunked(BATCH_SIZE).size - 1) {
                            delay(16) // ~60fps
                        }
                    }
                    
                    Logger.info("Successfully added ${busStopMarkers.size} bus stop markers", Logger.CATEGORY_MAP)
                }
                
                // Set up marker click listener
                setupMarkerClickListener(mapLibreMap, busStops, onBusStopClick)
                
            } catch (e: Exception) {
                Logger.error("Error in marker creation process", Logger.CATEGORY_MAP, e)
            }
        }
    }
    
    /**
     * Clears all bus stop markers from the map
     */
    private fun clearMarkers(mapLibreMap: MapLibreMap, busStopMarkers: SnapshotStateList<Marker>) {
        busStopMarkers.forEach { marker ->
            try {
                mapLibreMap.removeAnnotation(marker)
            } catch (e: Exception) {
                Logger.error("Error removing marker", Logger.CATEGORY_MAP, e)
            }
        }
        busStopMarkers.clear()
    }
    
    /**
     * Sets up the marker click listener
     */
    private fun setupMarkerClickListener(
        mapLibreMap: MapLibreMap,
        busStops: List<Map<String, Any>>,
        onBusStopClick: (BusStopData) -> Unit
    ) {
        mapLibreMap.setOnMarkerClickListener { marker ->
            Logger.info("Marker clicked directly: ${marker.title}", Logger.CATEGORY_MAP)
            
            // Find the corresponding bus stop data
            val clickedBusStop = findBusStopByMarker(busStops, marker)
            
            if (clickedBusStop != null) {
                Logger.info("Found bus stop data: ${clickedBusStop.stopName}", Logger.CATEGORY_MAP)
                onBusStopClick(clickedBusStop)
            } else {
                Logger.warning("Could not find bus stop data for marker: ${marker.title}", Logger.CATEGORY_MAP)
            }
            
            true // Consume the click
        }
    }
    
    /**
     * Finds the bus stop data corresponding to a clicked marker
     */
    private fun findBusStopByMarker(
        busStops: List<Map<String, Any>>,
        marker: Marker
    ): BusStopData? {
        return busStops.find { busStopMap ->
            val busStopData = busStopMap.toBusStopData()
            busStopData?.let { data ->
                abs(data.latitude - marker.position.latitude) < COORDINATE_TOLERANCE && 
                abs(data.longitude - marker.position.longitude) < COORDINATE_TOLERANCE
            } ?: false
        }?.toBusStopData()
    }
    
    /**
     * Cleanup method to cancel ongoing operations
     */
    fun cleanup() {
        markerCreationJob?.cancel()
    }
}
