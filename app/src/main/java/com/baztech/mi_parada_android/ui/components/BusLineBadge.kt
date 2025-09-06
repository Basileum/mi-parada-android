package com.baztech.mi_parada_android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.baztech.mi_parada_android.models.BusLine

/**
 * Composable function to display a bus line number with its specific colors
 * from the bus lines API data
 */
@Composable
fun BusLineBadge(
    lineNumber: String,
    busLines: List<BusLine>? = null,
    modifier: Modifier = Modifier
) {
    // Safety check - ensure lineNumber is a valid string
    if (lineNumber.isBlank()) {
        return
    }
    // Find the bus line data for this line number
    val busLine = remember(lineNumber, busLines) {
        busLines?.find { it.label == lineNumber }
    }
    
    // Parse colors from the bus line data
    val backgroundColor = remember(busLine) {
        busLine?.colorBackground?.let { colorString ->
            try {
                Color(android.graphics.Color.parseColor(colorString))
            } catch (e: Exception) {
                // Fallback to primary color if parsing fails
                Color(0xFF6200EE) // Purple color as fallback
            }
        } ?: Color(0xFF6200EE) // Purple color as fallback
    }
    
    val foregroundColor = remember(busLine) {
        busLine?.colorForeground?.let { colorString ->
            try {
                Color(android.graphics.Color.parseColor(colorString))
            } catch (e: Exception) {
                // Fallback to onPrimary color if parsing fails
                Color.White
            }
        } ?: Color.White
    }
    
    Box(
        modifier = modifier
            .background(
                color = backgroundColor,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = lineNumber,
            color = foregroundColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Composable function to display a bus line number with fallback styling
 * when bus lines data is not available
 */
@Composable
fun BusLineBadgeFallback(
    lineNumber: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = lineNumber,
            color = MaterialTheme.colorScheme.onPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
