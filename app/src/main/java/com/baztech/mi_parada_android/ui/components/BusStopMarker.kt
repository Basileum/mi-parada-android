package com.baztech.mi_parada_android.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import com.baztech.mi_parada_android.R
import com.baztech.mi_parada_android.utils.Logger
import org.maplibre.android.geometry.LatLng
import org.ramani.compose.Circle
import org.ramani.compose.Symbol

/**
 * Bus stop marker data class to hold all the information needed for a bus stop
 */
data class BusStopData(
    val stopId: String,
    val stopName: String,
    val latitude: Double,
    val longitude: Double,
    val distance: Int?,
    val lines: List<String>?,
    val address: String?,
    val geometry: Map<String, Any>?
)

/**
 * Creates a custom blue square marker bitmap with rounded corners and white bus icon
 * 
 * @param context Android context for resource access
 * @param markerSize Size of the marker square in pixels (default: 80)
 * @param cornerRadius Radius for rounded corners in pixels (default: 12)
 * @return Custom marker bitmap
 */
fun createCustomBusStopMarkerBitmap(
    context: Context,
    markerSize: Int = 80,
    cornerRadius: Float = 12f
): android.graphics.Bitmap {
    val bitmap = android.graphics.Bitmap.createBitmap(markerSize, markerSize, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    
    // Draw blue rounded square background with white border
    val paint = android.graphics.Paint().apply {
        color = android.graphics.Color.parseColor("#2196F3") // Blue
        style = android.graphics.Paint.Style.FILL
        isAntiAlias = true
    }
    val borderPaint = android.graphics.Paint().apply {
        color = android.graphics.Color.WHITE
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 5f
        isAntiAlias = true
    }
    
    val rect = android.graphics.RectF(3f, 3f, (markerSize - 3).toFloat(), (markerSize - 3).toFloat())
    
    // Draw background rounded square
    canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paint)
    // Draw white border rounded square
    canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)
    
    // Load and draw the bus icon in white
    val busIcon = BitmapFactory.decodeResource(context.resources, R.drawable.bus_front_svgrepo_com)
    if (busIcon != null) {
        val iconSize = (markerSize * 0.6).toInt() // 60% of marker size
        val iconLeft = (markerSize - iconSize) / 2
        val iconTop = (markerSize - iconSize) / 2
        
        // Create a white tinted version of the bus icon
        val whitePaint = android.graphics.Paint().apply {
            colorFilter = android.graphics.ColorMatrixColorFilter(
                android.graphics.ColorMatrix().apply {
                    setSaturation(0f) // Make it grayscale first
                    // Then make it white by adjusting brightness
                    val whiteMatrix = android.graphics.ColorMatrix(
                        floatArrayOf(
                            0f, 0f, 0f, 0f, 255f, // Red channel -> white
                            0f, 0f, 0f, 0f, 255f, // Green channel -> white  
                            0f, 0f, 0f, 0f, 255f, // Blue channel -> white
                            0f, 0f, 0f, 1f, 0f    // Alpha channel -> preserve transparency
                        )
                    )
                    postConcat(whiteMatrix)
                }
            )
            isAntiAlias = true
        }
        
        canvas.drawBitmap(busIcon, null, 
            android.graphics.RectF(iconLeft.toFloat(), iconTop.toFloat(), 
                (iconLeft + iconSize).toFloat(), (iconTop + iconSize).toFloat()), 
            whitePaint)
    }
    
    return bitmap
}

/**
 * Composable function to render a bus stop marker on the map
 * 
 * @param busStop The bus stop data to display
 * @param onBusStopClick Callback function when the bus stop is clicked
 */
@Composable
fun BusStopMarker(
    busStop: BusStopData,
    onBusStopClick: (BusStopData) -> Unit
) {
    val symbolCenter = LatLng(busStop.latitude, busStop.longitude)
    
    Logger.info(
        "Creating bus stop marker for: ${busStop.stopName}",
        Logger.CATEGORY_MAP
    )

    // Interactive circle with click handler - render immediately when style is ready
    Circle(
        center = symbolCenter,
        radius = 12F, // Slightly larger for better touch target
        color = "#FF0000", // Red for debugging
        borderColor = "#FFFFFF",
        borderWidth = 2F,
        onClick = {
            Logger.userAction(
                "Bus stop circle clicked", mapOf(
                    "stopName" to busStop.stopName,
                    "stopId" to busStop.stopId,
                    "latitude" to busStop.latitude,
                    "longitude" to busStop.longitude
                )
            )
            
            Logger.info(
                "Bus stop marker clicked: ${busStop.stopName} - About to call onBusStopClick callback",
                Logger.CATEGORY_MAP
            )
            
            // Call the click callback
            onBusStopClick(busStop)
            
            Logger.info(
                "Bus stop marker clicked: ${busStop.stopName} - onBusStopClick callback completed",
                Logger.CATEGORY_MAP
            )
        }
    )
    
    Logger.info(
        "Bus stop circle created for: ${busStop.stopName}",
        Logger.CATEGORY_MAP
    )

    // Bus icon symbol - render immediately when style is ready
    Symbol(
        center = symbolCenter,
        imageId = R.drawable.bus_front_svgrepo_com,
        color = "#1f1f1f", // Dark color like the Google Fonts icon
        zIndex = 999999,
        isDraggable = false,
        size = 0.03f
    )
    
    Logger.info(
        "Bus stop symbol created for: ${busStop.stopName}",
        Logger.CATEGORY_MAP
    )
    
    Logger.info(
        "Bus stop marker created for: ${busStop.stopName}",
        Logger.CATEGORY_MAP
    )
}

/**
 * Extension function to convert Map<String, Any> to BusStopData
 */
fun Map<String, Any>.toBusStopData(): BusStopData? {
    // Debug logging to see the actual data structure
    Logger.debug("Converting bus stop data: $this", Logger.CATEGORY_MAP)
    
    // Try to get coordinates from different possible formats
    val (latitude, longitude) = when {
        // Format 1: Direct latitude/longitude fields
        this["latitude"] != null && this["longitude"] != null -> {
            val lat = (this["latitude"] as? Number)?.toDouble()
            val lng = (this["longitude"] as? Number)?.toDouble()
            lat to lng
        }
        // Format 2: Geometry with coordinates array
        else -> {
            val geometry = this["geometry"] as? Map<String, Any>
            val coordinates = geometry?.get("coordinates") as? List<Double>
            val lng = coordinates?.getOrNull(0) // First element is longitude
            val lat = coordinates?.getOrNull(1)  // Second element is latitude
            lat to lng
        }
    }
    
    if (latitude == null || longitude == null) {
        Logger.warning(
            "Invalid bus stop data: missing coordinates. Available fields: ${this.keys}",
            Logger.CATEGORY_MAP
        )
        return null
    }
    
    // Try to get stopId from different possible field names
    // Handle both String and Double types for stopId
    val stopId = when (val stopIdValue = this["stopId"]) {
        is String -> stopIdValue
        is Double -> stopIdValue.toInt().toString()
        is Int -> stopIdValue.toString()
        else -> this["id"] as? String 
            ?: this["stop_id"] as? String
            ?: this["stop"] as? String
    }
    
    Logger.debug("Extracted stopId: '$stopId' from fields: stopId=${this["stopId"]} (type: ${this["stopId"]?.javaClass?.simpleName}), id=${this["id"]}, stop_id=${this["stop_id"]}, stop=${this["stop"]}", Logger.CATEGORY_MAP)
    
    if (stopId == null || stopId == "Unknown" || stopId.isEmpty()) {
        Logger.warning(
            "Invalid bus stop data: missing or invalid stopId",
            Logger.CATEGORY_MAP
        )
        return null
    }
    
    val lines = (this["lines"] as? List<*>)?.mapNotNull { it as? String }
    Logger.info("BusStopMarker: Creating BusStopData for stopId: $stopId, lines: $lines", Logger.CATEGORY_MAP)
    
    return BusStopData(
        stopId = stopId,
        stopName = this["stopName"] as? String ?: "Bus Stop",
        latitude = latitude,
        longitude = longitude,
        distance = this["distance"] as? Int,
        lines = lines,
        address = this["address"] as? String,
        geometry = this["geometry"] as? Map<String, Any>
    )
}
