package com.baztech.mi_parada_android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.baztech.mi_parada_android.ui.theme.CategoryWork
import com.baztech.mi_parada_android.ui.theme.CategoryHome
import com.baztech.mi_parada_android.ui.theme.CategorySchool
import com.baztech.mi_parada_android.ui.theme.CategoryCustom
import com.baztech.mi_parada_android.ui.theme.CardBackgroundLight
import com.baztech.mi_parada_android.ui.theme.CardBackgroundDark
import com.baztech.mi_parada_android.ui.theme.CardBackgroundDarkElevated
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import com.baztech.mi_parada_android.R
import kotlinx.coroutines.delay
import com.baztech.mi_parada_android.managers.FavoritesManager
import com.baztech.mi_parada_android.managers.WebSocketManager
import com.baztech.mi_parada_android.managers.BusLinesCacheManager
import com.baztech.mi_parada_android.models.FavoriteBusStop
import com.baztech.mi_parada_android.models.FavoriteCategory
import com.baztech.mi_parada_android.models.WebSocketConnectionStatus
import com.baztech.mi_parada_android.ui.components.BusLineBadge
import com.baztech.mi_parada_android.ui.components.RealTimeArrivalsSection
import com.baztech.mi_parada_android.utils.Logger

@Composable
fun FavoritesScreen(paddingValues: PaddingValues) {
    val context = LocalContext.current
    val favoritesManager = FavoritesManager.getInstance(context)
    val favorites by favoritesManager.favorites.collectAsState()
    val cachedBusLines = BusLinesCacheManager.getInstance(context).getBusLines()
    val isDarkTheme = isSystemInDarkTheme()
    
    // Dynamic colors based on theme
    val screenBackgroundColor = if (isDarkTheme) Color(0xFF000000) else Color(0xFFFAFAFA)
    val cardBackgroundColor = if (isDarkTheme) CardBackgroundDarkElevated else CardBackgroundLight
    
    // WebSocket connection status and arrival updates
    val connectionStatus by WebSocketManager.getConnectionStatus().collectAsState()
    val arrivalUpdates by WebSocketManager.getArrivalUpdates().collectAsState()
    
    // Subscribe to real-time updates for all favorite stops
    LaunchedEffect(favorites) {
        favorites.forEach { favorite ->
            Logger.info("FavoritesScreen: Subscribing to real-time updates for stop ${favorite.stopId}", Logger.CATEGORY_SYSTEM)
            WebSocketManager.subscribeToStop(favorite.stopId)
        }
    }
    
    // Unsubscribe when leaving screen
    DisposableEffect(Unit) {
        onDispose {
            favorites.forEach { favorite ->
                Logger.info("FavoritesScreen: Unsubscribing from real-time updates for stop ${favorite.stopId}", Logger.CATEGORY_SYSTEM)
                WebSocketManager.unsubscribeFromStop(favorite.stopId)
            }
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBackgroundColor)
            .padding(paddingValues)
    ) {
        // Header
        Text(
            text = stringResource(R.string.screen_favorites),
            style = MaterialTheme.typography.headlineMedium,
            color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top=42.dp, start=16.dp, end=16.dp, bottom=16.dp)
        )
        
        if (favorites.isEmpty()) {
            // Empty state
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = stringResource(R.string.screen_favorites),
                        modifier = Modifier.size(120.dp),
                        tint = if (isDarkTheme) Color(0xFF7BB8F7) else CategoryWork // Use lighter blue for dark mode
                    )
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Text(
                        text = stringResource(R.string.no_favorites_yet),
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onBackground
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(
                        text = stringResource(R.string.favorites_description),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = if (isDarkTheme) Color(0xFFB0B0B0) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            // Favorites list
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(favorites) { favorite ->
                    FavoriteBusStopCard(
                        favorite = favorite,
                        busLines = cachedBusLines,
                        connectionStatus = connectionStatus,
                        arrivalUpdates = arrivalUpdates,
                        cardBackgroundColor = cardBackgroundColor,
                        isDarkTheme = isDarkTheme,
                        onRemove = {
                            favoritesManager.removeFromFavorites(favorite.stopId)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteBusStopCard(
    favorite: FavoriteBusStop,
    busLines: List<com.baztech.mi_parada_android.models.BusLine>?,
    connectionStatus: WebSocketConnectionStatus,
    arrivalUpdates: Map<String, List<com.baztech.mi_parada_android.models.EMTBusArrival>>,
    cardBackgroundColor: Color,
    isDarkTheme: Boolean,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isDarkTheme) 2.dp else 1.dp
        ),
        colors = CardDefaults.cardColors(containerColor = cardBackgroundColor)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            // Clean header with stop name and remove button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Stop name - clean and prominent
                Text(
                    text = favorite.stopName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                
                // Remove button - subtle
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.remove_favorite),
                        tint = if (isDarkTheme) Color(0xFF666666) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Clean arrival information
            CleanArrivalSection(
                favorite = favorite,
                busLines = busLines,
                connectionStatus = connectionStatus,
                arrivalUpdates = arrivalUpdates,
                isDarkTheme = isDarkTheme
            )
        }
    }
}

@Composable
private fun CleanArrivalSection(
    favorite: FavoriteBusStop,
    busLines: List<com.baztech.mi_parada_android.models.BusLine>?,
    connectionStatus: WebSocketConnectionStatus,
    arrivalUpdates: Map<String, List<com.baztech.mi_parada_android.models.EMTBusArrival>>,
    isDarkTheme: Boolean
) {
    val allArrivals = arrivalUpdates[favorite.stopId] ?: emptyList()
    val filteredArrivals = if (favorite.selectedLines.isNotEmpty()) {
        allArrivals.filter { arrival -> 
            arrival.line != null && favorite.selectedLines.contains(arrival.line)
        }
    } else {
        allArrivals
    }
    
    if (filteredArrivals.isEmpty()) {
        // Clean empty state
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.no_arrivals_available),
                style = MaterialTheme.typography.bodyMedium,
                color = if (isDarkTheme) Color(0xFF999999) else MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            // Connection status indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(
                            color = if (connectionStatus.connected) Color(0xFF4CAF50) else Color(0xFF666666),
                            shape = CircleShape
                        )
                )
                Text(
                    text = if (connectionStatus.connected) stringResource(R.string.just_updated) else stringResource(R.string.offline),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDarkTheme) Color(0xFF999999) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        // Clean arrival display
        val groupedArrivals = filteredArrivals.groupBy { it.line }
        
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            groupedArrivals.forEach { (line, lineArrivals) ->
                CleanArrivalItem(
                    line = line,
                    arrivals = lineArrivals,
                    busLines = busLines,
                    isDarkTheme = isDarkTheme
                )
            }
            
            // Connection status at bottom
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(
                                color = if (connectionStatus.connected) Color(0xFF4CAF50) else Color(0xFF666666),
                                shape = CircleShape
                            )
                    )
                    Text(
                        text = if (connectionStatus.connected) stringResource(R.string.just_updated) else stringResource(R.string.offline),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDarkTheme) Color(0xFF999999) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CleanArrivalItem(
    line: String?,
    arrivals: List<com.baztech.mi_parada_android.models.EMTBusArrival>,
    busLines: List<com.baztech.mi_parada_android.models.BusLine>?,
    isDarkTheme: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Line badge and destination
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Clean line badge
            Box(
                modifier = Modifier
                    .background(
                        color = if (isDarkTheme) Color(0xFF4A90E2) else Color(0xFF4A90E2),
                        shape = RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = line ?: "?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            
            // Destination
            Text(
                text = arrivals.firstOrNull()?.destination ?: "Unknown destination",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
        
        // Arrival times - clean and prominent
        val arrivalTimes = arrivals.mapNotNull { arrival ->
            val estimateArrive = arrival.estimateArrive ?: 0
            com.baztech.mi_parada_android.utils.TimeFormat.formatArrivalTime(estimateArrive)
        }
        
        Text(
            text = arrivalTimes.joinToString(", "),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
        )
    }
}
