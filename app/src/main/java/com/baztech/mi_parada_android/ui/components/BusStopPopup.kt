package com.baztech.mi_parada_android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.res.stringResource
import com.baztech.mi_parada_android.R
import com.baztech.mi_parada_android.managers.WebSocketManager
import com.baztech.mi_parada_android.managers.BusLinesCacheManager
import com.baztech.mi_parada_android.models.EMTBusArrival
import com.baztech.mi_parada_android.models.WebSocketConnectionStatus
import com.baztech.mi_parada_android.models.BusLine
import com.baztech.mi_parada_android.utils.Logger
import com.baztech.mi_parada_android.ui.components.RealTimeArrivalsSection
import androidx.compose.ui.platform.LocalContext
import com.baztech.mi_parada_android.managers.FavoritesManager
import com.baztech.mi_parada_android.models.FavoriteCategory
import android.widget.Toast


/**
 * Composable function to display a popup dialog for a bus stop
 * 
 * @param busStop The bus stop data to display in the popup
 * @param onClose Callback function when the popup is closed
 * @param onAddToFavorites Callback function to add the bus stop to favorites
 * @param busLines Optional list of bus lines data for color styling
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusStopPopup(
    busStop: BusStopData,
    onClose: () -> Unit,
    busLines: List<BusLine>? = null
) {
    var showLineSelectionDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var selectedLines by remember { mutableStateOf<List<String>>(emptyList()) }
    
    val favoritesManager = FavoritesManager.getInstance(LocalContext.current)
    val isFavorite = favoritesManager.isFavorite(busStop.stopId)
    val context = LocalContext.current
    
    // Get cached bus lines if not provided
    val cachedBusLines = busLines ?: BusLinesCacheManager.getInstance(context).getBusLines()
    // Material Design 3 bottom sheet state - skip collapsed state and go straight to expanded
    val bottomSheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )
    
    // WebSocket connection status and arrival updates
    val connectionStatus by WebSocketManager.getConnectionStatus().collectAsState()
    val arrivalUpdates by WebSocketManager.getArrivalUpdates().collectAsState()
    
    // Subscribe to real-time updates when popup is shown
    LaunchedEffect(busStop.stopId) {
        Logger.info("BusStopPopup: Subscribing to real-time updates for stop ${busStop.stopId}", Logger.CATEGORY_MAP)
        WebSocketManager.subscribeToStop(busStop.stopId)
    }
    
    // Unsubscribe when popup is closed
    DisposableEffect(busStop.stopId) {
        onDispose {
            Logger.info("BusStopPopup: Unsubscribing from real-time updates for stop ${busStop.stopId}", Logger.CATEGORY_MAP)
            WebSocketManager.unsubscribeFromStop(busStop.stopId)
        }
    }
    
    Logger.info("BusStopPopup: Creating bottom sheet for ${busStop.stopName}", Logger.CATEGORY_MAP)
    
    ModalBottomSheet(
        onDismissRequest = {
            Logger.info("BusStopPopup: onDismissRequest called", Logger.CATEGORY_MAP)
            onClose()
        },
        sheetState = bottomSheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        windowInsets = WindowInsets(0, 0, 0, 0)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Header with close button only
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterEnd
            ) {
                // Close button
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = CircleShape
                        )
                        .clickable {
                            Logger.info("BusStopPopup: Close button clicked", Logger.CATEGORY_MAP)
                            onClose()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.size(8.dp))
            
            // Stop name
            Text(
                text = busStop.stopName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            
            Spacer(modifier = Modifier.size(8.dp))
            
            // Stop ID
            Text(
                text = stringResource(R.string.bus_stop_id, busStop.stopId),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            // Distance
            if (busStop.distance != null) {
                Text(
                    text = stringResource(R.string.bus_stop_distance, busStop.distance),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            // Bus lines
            if (!busStop.lines.isNullOrEmpty()) {
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = stringResource(R.string.bus_stop_lines),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.size(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    busStop.lines.forEach { line ->
                        BusLineBadge(
                            lineNumber = line,
                            busLines = cachedBusLines
                        )
                    }
                }
            }
            
            // Address
            if (!busStop.address.isNullOrEmpty()) {
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = stringResource(R.string.bus_stop_address, busStop.address),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Spacer(modifier = Modifier.size(16.dp))
            
            // Real-time arrival updates section
            RealTimeArrivalsSection(
                busStop = busStop,
                connectionStatus = connectionStatus,
                arrivalUpdates = arrivalUpdates,
                busLines = cachedBusLines
            )
            
            Spacer(modifier = Modifier.size(16.dp))
            
            // Action button - Favorite
            Button(
                onClick = {
                    if (isFavorite) {
                        // Remove from favorites
                        val removed = favoritesManager.removeFromFavorites(busStop.stopId)
                        if (removed) {
                            Toast.makeText(context, "Removed \"${busStop.stopName}\" from favorites", Toast.LENGTH_SHORT).show()
                        }
                        onClose()
                    } else {
                        // Add to favorites - check if multiple lines
                        val linesCount = busStop.lines?.size ?: 0
                        Logger.info("BusStopPopup: Lines count for ${busStop.stopName}: $linesCount", Logger.CATEGORY_MAP)
                        Logger.info("BusStopPopup: Lines data: ${busStop.lines}", Logger.CATEGORY_MAP)
                        Logger.info("BusStopPopup: Full bus stop data: $busStop", Logger.CATEGORY_MAP)
                        
                        // Get lines from real-time arrival data
                        val arrivals = arrivalUpdates[busStop.stopId] ?: emptyList()
                        val arrivalLines = arrivals.mapNotNull { it.line }.distinct()
                        Logger.info("BusStopPopup: Arrival lines: $arrivalLines", Logger.CATEGORY_MAP)
                        
                        // Use arrival lines if available, otherwise fall back to static lines or stop ID
                        val effectiveLines = when {
                            arrivalLines.isNotEmpty() -> {
                                Logger.info("BusStopPopup: Using lines from arrival data", Logger.CATEGORY_MAP)
                                arrivalLines
                            }
                            linesCount > 0 -> {
                                Logger.info("BusStopPopup: Using static lines data", Logger.CATEGORY_MAP)
                                busStop.lines!!
                            }
                            else -> {
                                Logger.info("BusStopPopup: No lines data found, creating fallback line from stop ID", Logger.CATEGORY_MAP)
                                listOf(busStop.stopId)
                            }
                        }
                        
                        val effectiveLinesCount = effectiveLines.size
                        Logger.info("BusStopPopup: Effective lines count: $effectiveLinesCount", Logger.CATEGORY_MAP)
                        
                        if (effectiveLinesCount > 1) {
                            Logger.info("BusStopPopup: Multiple lines detected, showing line selection dialog", Logger.CATEGORY_MAP)
                            showLineSelectionDialog = true
                        } else {
                            // Single line - auto-select and show category dialog
                            Logger.info("BusStopPopup: Single line detected, auto-selecting and showing category dialog", Logger.CATEGORY_MAP)
                            selectedLines = effectiveLines
                            showCategoryDialog = true
                        }
                    }
                    
                    Logger.userAction(
                        if (isFavorite) "Remove from favorites" else "Add to favorites from popup", 
                        mapOf(
                            "stopName" to busStop.stopName,
                            "stopId" to busStop.stopId
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                )
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.Place,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text(if (isFavorite) stringResource(R.string.remove_favorite) else stringResource(R.string.favorite))
            }
            
            Spacer(modifier = Modifier.size(16.dp))
        }
    }
    
    // Line selection dialog
    if (showLineSelectionDialog) {
        // Get lines from real-time arrival data
        val arrivals = arrivalUpdates[busStop.stopId] ?: emptyList()
        val arrivalLines = arrivals.mapNotNull { it.line }.distinct()
        
        // Use arrival lines if available, otherwise fall back to static lines or stop ID
        val effectiveLines = when {
            arrivalLines.isNotEmpty() -> arrivalLines
                                        busStop.lines?.isNotEmpty() == true -> busStop.lines
            else -> listOf(busStop.stopId)
        }
        
        LineSelectionDialog(
            lines = effectiveLines,
            busLines = cachedBusLines,
            busStopName = busStop.stopName,
            onDismiss = { showLineSelectionDialog = false },
            onLinesSelected = { lines ->
                selectedLines = lines
                showLineSelectionDialog = false
                showCategoryDialog = true
            }
        )
    }
    
    // Category selection dialog
    if (showCategoryDialog) {
        FavoriteCategoryDialog(
            busStop = busStop,
            onDismiss = { showCategoryDialog = false },
            onCategorySelected = { category ->
                val added = favoritesManager.addToFavorites(busStop, category, selectedLines)
                if (added) {
                    val categoryName = when (category) {
                        FavoriteCategory.WORK -> "Work"
                        FavoriteCategory.HOME -> "Home"
                        FavoriteCategory.SCHOOL -> "School"
                        FavoriteCategory.CUSTOM -> "Custom"
                    }
                    val linesText = if (selectedLines.size == 1) {
                        "line ${selectedLines.first()}"
                    } else {
                        "lines ${selectedLines.joinToString(", ")}"
                    }
                    Toast.makeText(context, "Added \"${busStop.stopName}\" as $categoryName favorite with $linesText", Toast.LENGTH_LONG).show()
                }
                showCategoryDialog = false
                onClose()
            }
        )
    }
}


