package com.baztech.mi_parada_android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Build

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import com.baztech.mi_parada_android.R
import com.baztech.mi_parada_android.models.FavoriteCategory
import com.baztech.mi_parada_android.ui.components.BusStopData

/**
 * Dialog to select favorite category for a bus stop
 */
@Composable
fun FavoriteCategoryDialog(
    busStop: BusStopData,
    onDismiss: () -> Unit,
    onCategorySelected: (FavoriteCategory) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.select_favorite_category),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = busStop.stopName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Category selection grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CategoryButton(
                        category = FavoriteCategory.WORK,
                        icon = painterResource(id = R.drawable.business_center_24px),
                        label = stringResource(R.string.category_work),
                        onClick = { onCategorySelected(FavoriteCategory.WORK) }
                    )
                    
                    CategoryButton(
                        category = FavoriteCategory.HOME,
                        icon = painterResource(id = R.drawable.home_24px),
                        label = stringResource(R.string.category_home),
                        onClick = { onCategorySelected(FavoriteCategory.HOME) }
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CategoryButton(
                        category = FavoriteCategory.SCHOOL,
                        icon = painterResource(id = R.drawable.school_24px),
                        label = stringResource(R.string.category_school),
                        onClick = { onCategorySelected(FavoriteCategory.SCHOOL) }
                    )
                    
                    CategoryButton(
                        category = FavoriteCategory.CUSTOM,
                        icon = painterResource(id = R.drawable.star_24px),
                        label = stringResource(R.string.category_custom),
                        onClick = { onCategorySelected(FavoriteCategory.CUSTOM) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun CategoryButton(
    category: FavoriteCategory,
    icon: androidx.compose.ui.graphics.painter.Painter,
    label: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clickable { onClick() }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(
                    color = when (category) {
                        FavoriteCategory.WORK -> Color(0xFF2196F3) // Blue
                        FavoriteCategory.HOME -> Color(0xFF4CAF50) // Green
                        FavoriteCategory.SCHOOL -> Color(0xFFFF9800) // Orange
                        FavoriteCategory.CUSTOM -> Color(0xFF9C27B0) // Purple
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
