package com.baztech.mi_parada_android.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.baztech.mi_parada_android.R
import java.util.*

/**
 * Utility functions for formatting time values in a human-readable format
 */
object TimeFormat {
    
    /**
     * Format arrival time in seconds to a readable format
     * 
     * @param seconds The arrival time in seconds
     * @return Formatted string for display (e.g., "Arriving now", "5 min", "2 h")
     */
    @Composable
    fun formatArrivalTime(seconds: Int): String {
        return when {
            seconds < 60 -> stringResource(R.string.arriving_now)
            seconds < 3600 -> stringResource(R.string.arrival_minutes, seconds / 60)
            else -> stringResource(R.string.arrival_hours, seconds / 3600)
        }
    }

    /**
     * Format time ago in a human-readable format
     * 
     * @param date The past date to compare with current time
     * @return Formatted string showing time elapsed (e.g., "5 seconds", "2 minutes", "1 hours", "3 days")
     */
    fun formatTimeAgo(date: Date): String {
        val now = Date()
        val diffInSeconds = (now.time - date.time) / 1000
        
        return when {
            diffInSeconds < 60 -> "${diffInSeconds.toInt()} seconds"
            diffInSeconds < 3600 -> "${(diffInSeconds / 60).toInt()} minutes"
            diffInSeconds < 86400 -> "${(diffInSeconds / 3600).toInt()} hours"
            else -> "${(diffInSeconds / 86400).toInt()} days"
        }
    }
}
