package com.baztech.mi_parada_android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.baztech.mi_parada_android.R
import com.baztech.mi_parada_android.models.EMTBusArrival
import com.baztech.mi_parada_android.models.WebSocketConnectionStatus
import com.baztech.mi_parada_android.models.BusLine
import com.baztech.mi_parada_android.utils.TimeFormat
import com.baztech.mi_parada_android.utils.Logger
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

/**
 * Composable function to display real-time bus arrival updates
 */
@Composable
fun RealTimeArrivalsSection(
    busStop: BusStopData,
    connectionStatus: WebSocketConnectionStatus,
    arrivalUpdates: Map<String, List<EMTBusArrival>>,
    busLines: List<BusLine>? = null,
    selectedLines: List<String>? = null,
    simplifiedMode: Boolean = false
) {
    // Track last update time
    val lastUpdateTime = remember { mutableStateOf(Date()) }
    
    // Update timestamp when arrival updates change
    LaunchedEffect(arrivalUpdates[busStop.stopId]) {
        lastUpdateTime.value = Date()
    }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            if (simplifiedMode) {
                // Simplified header - only timestamp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.last_update, TimeFormat.formatTimeAgo(lastUpdateTime.value)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                Spacer(modifier = Modifier.size(8.dp))
            } else {
                // Full header with connection status and last update
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = if (connectionStatus.connected) 
                                MaterialTheme.colorScheme.primary 
                            else 
                                MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.real_time_arrivals),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    
                    // Connection status indicator and last update time
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Last update timestamp
                        Text(
                            text = stringResource(R.string.last_update, TimeFormat.formatTimeAgo(lastUpdateTime.value)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        
                        // Connection status indicator
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    color = if (connectionStatus.connected) 
                                        Color.Green 
                                    else 
                                        Color.Red,
                                    shape = CircleShape
                                )
                        )
                    }
                }
                
                Spacer(modifier = Modifier.size(8.dp))
                
                // Connection status message
                if (!connectionStatus.connected) {
                    Text(
                        text = stringResource(R.string.websocket_disconnected),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                }
            }
            
            // Arrival updates - group by line and filter by selected lines if provided
            val allArrivals = arrivalUpdates[busStop.stopId] ?: emptyList()
            val filteredArrivals = if (selectedLines != null && selectedLines.isNotEmpty()) {
                allArrivals.filter { arrival -> 
                    arrival.line != null && selectedLines.contains(arrival.line)
                }
            } else {
                allArrivals
            }
            val groupedArrivals = filteredArrivals.groupBy { it.line }
            

            
            if (filteredArrivals.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_arrivals_available),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 200.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(groupedArrivals.toList()) { (line, lineArrivals) ->
                        GroupedArrivalItem(line = line, arrivals = lineArrivals, busLines = busLines)
                    }
                }
            }
        }
    }
}

/**
 * Composable function to display a grouped arrival item (multiple arrivals for the same line)
 */
@Composable
private fun GroupedArrivalItem(line: String?, arrivals: List<EMTBusArrival>, busLines: List<BusLine>? = null) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Line badge and destination
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BusLineBadge(
                    lineNumber = line ?: "?",
                    busLines = busLines
                )
                Text(
                    text = arrivals.firstOrNull()?.destination ?: "Unknown destination",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            
            // Arrival times
            val arrivalTimes = arrivals.mapNotNull { arrival ->
                val estimateArrive = arrival.estimateArrive ?: 0
                TimeFormat.formatArrivalTime(estimateArrive)
            }
            
            Text(
                text = arrivalTimes.joinToString(", "),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Composable function to display a single arrival item (kept for backward compatibility)
 */
@Composable
private fun ArrivalItem(arrival: EMTBusArrival, busLines: List<BusLine>? = null) {
    GroupedArrivalItem(line = arrival.line, arrivals = listOf(arrival), busLines = busLines)
}
