package com.baztech.mi_parada_android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.maplibre.android.geometry.LatLng
import kotlin.math.cos
import kotlin.math.sin

/**
 * Composable function to display a 300m radius circle legend
 * This will be used as an overlay on the map to show the search radius
 */
@Composable
fun RadiusCircleLegend(
    modifier: Modifier = Modifier
) {
    val radiusMeters = 300
    val walkingTimeMinutes = 4 // ~4 minutes walking time for 300m
    
    Box(
        modifier = modifier
            .size(120.dp)
            .background(
                color = Color.White.copy(alpha = 0.9f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Circle indicator
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = Color.Transparent,
                        shape = CircleShape
                    )
                    .border(
                        width = 2.dp,
                        color = Color(0xFF2196F3), // Blue color
                        shape = CircleShape
                    )
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            // Legend text
            Text(
                text = "${radiusMeters}m",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2196F3), // Blue color
                fontSize = 12.sp
            )
            
            Text(
                text = "(~${walkingTimeMinutes} min)",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF666666), // Gray color
                fontSize = 10.sp
            )
        }
    }
}

/**
 * Data class to represent a radius circle for MapLibre
 */
data class RadiusCircleData(
    val center: LatLng,
    val radiusMeters: Double = 300.0,
    val color: String = "#2196F3",
    val strokeWidth: Double = 2.0,
    val fillColor: String = "#2196F380" // Semi-transparent blue
)

/**
 * Utility function to calculate points on a circle for drawing on MapLibre
 */
fun calculateCirclePoints(
    centerLatLng: LatLng,
    radiusMeters: Double,
    numPoints: Int = 64
): List<LatLng> {
    val points = mutableListOf<LatLng>()
    val earthRadius = 6371000.0 // Earth's radius in meters
    
    for (i in 0 until numPoints) {
        val angle = 2 * Math.PI * i / numPoints
        val lat1 = Math.toRadians(centerLatLng.latitude)
        val lon1 = Math.toRadians(centerLatLng.longitude)
        
        val lat2 = Math.asin(
            sin(lat1) * cos(radiusMeters / earthRadius) +
            cos(lat1) * sin(radiusMeters / earthRadius) * cos(angle)
        )
        
        val lon2 = lon1 + Math.atan2(
            sin(angle) * sin(radiusMeters / earthRadius) * cos(lat1),
            cos(radiusMeters / earthRadius) - sin(lat1) * sin(lat2)
        )
        
        points.add(LatLng(Math.toDegrees(lat2), Math.toDegrees(lon2)))
    }
    
    return points
}
