package com.baztech.mi_parada_android.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baztech.mi_parada_android.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import android.location.Location
import com.baztech.mi_parada_android.managers.BusStopsManager
import com.baztech.mi_parada_android.utils.Logger
import androidx.compose.material.icons.filled.Search

/**
 * Bus stop count overlay displayed in the top-right corner
 */
@Composable
fun BusStopCountOverlay(
    busStopCount: Int,
    isVisible: Boolean
) {
    if (isVisible && busStopCount > 0) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.TopEnd
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.small,
                shadowElevation = 4.dp
            ) {
                Text(
                    text = "🚌 $busStopCount stops",
                    modifier = Modifier.padding(8.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

/**
 * My Location floating action button
 */
@Composable
fun MyLocationFAB(
    userLocation: Location,
    onLocationClick: (Double, Double) -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopEnd
    ) {
        FloatingActionButton(
            onClick = {
                val currentLat = userLocation.latitude
                val currentLng = userLocation.longitude

                Logger.userAction(
                    "My Location FAB clicked", mapOf(
                        "user_lat" to currentLat,
                        "user_lng" to currentLng
                    )
                )

                if (currentLat != 0.0 && currentLng != 0.0) {
                    Logger.mapEvent(
                        "Map centered on user location via FAB", mapOf(
                            "latitude" to currentLat,
                            "longitude" to currentLng
                        )
                    )
                    onLocationClick(currentLat, currentLng)
                } else {
                    // If no user location available, center on Madrid center
                    Logger.info(
                        "User location not available, centering on Madrid center via FAB",
                        Logger.CATEGORY_LOCATION
                    )
                    onLocationClick(40.4168, -3.7038) // Madrid center coordinates
                }
            },
            modifier = Modifier
                .padding(16.dp)
                .statusBarsPadding()
                .size(56.dp),
            containerColor = MaterialTheme.colorScheme.primary
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = stringResource(R.string.my_location),
                tint = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

/**
 * Nearest Bus Stop button that appears when user drags the map within Madrid
 */
@Composable
fun NearestBusStopButton(
    isVisible: Boolean,
    isLoading: Boolean = false,
    onFindNearestBusStop: () -> Unit
) {
    if (isVisible) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopEnd
        ) {
            FloatingActionButton(
                onClick = {
                    if (!isLoading) {
                        Logger.userAction(
                            "Nearest Bus Stop button clicked",
                            mapOf("action" to "find_nearest_bus_stop")
                        )
                        onFindNearestBusStop()
                    }
                },
                modifier = Modifier
                    .padding(end = 80.dp) // Position to the left of location button
                    .padding(top = 16.dp)
                    .statusBarsPadding(),
                containerColor = if (isLoading) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = stringResource(R.string.find_nearest_bus_stop),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isLoading) stringResource(R.string.loading) else stringResource(R.string.find_nearest_bus_stop),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}
