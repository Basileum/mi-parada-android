package com.baztech.mi_parada_android.managers

import android.content.Context
import com.baztech.mi_parada_android.models.BusLine
import com.baztech.mi_parada_android.models.LinesListResponse
import com.baztech.mi_parada_android.services.ApiClient
import com.baztech.mi_parada_android.services.MiParadaApiService
import com.baztech.mi_parada_android.utils.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Manager class for handling bus lines data operations
 */
class BusLinesManager(private val context: Context) {
    
    private val apiService: MiParadaApiService = ApiClient.miParadaApiService
    
    /**
     * Result class for bus lines operations
     */
    sealed class BusLinesResult {
        data class Success(val busLines: List<BusLine>) : BusLinesResult()
        data class Error(val message: String, val exception: Exception? = null) : BusLinesResult()
    }
    
    /**
     * Fetches all available bus lines from the API
     * 
     * @return BusLinesResult containing the list of bus lines or error information
     */
    suspend fun getBusLines(): BusLinesResult = withContext(Dispatchers.IO) {
        try {
            Logger.info("BusLinesManager: Fetching bus lines from API", Logger.CATEGORY_NETWORK)
            
            val response = apiService.getLinesList()
            
            if (response.isSuccessful) {
                val linesResponse = response.body()
                if (linesResponse != null && linesResponse.success) {
                    Logger.info(
                        "BusLinesManager: Successfully fetched ${linesResponse.lines.size} bus lines",
                        Logger.CATEGORY_NETWORK
                    )
                    
                    // Log some bus lines for debugging
                    linesResponse.lines.take(5).forEach { busLine ->
                        Logger.debug(
                            "BusLinesManager: Line ${busLine.label} - " +
                            "Background: ${busLine.colorBackground}, " +
                            "Foreground: ${busLine.colorForeground}",
                            Logger.CATEGORY_NETWORK
                        )
                    }
                    
                    BusLinesResult.Success(linesResponse.lines)
                } else {
                    val errorMessage = "API returned success=false"
                    Logger.error(
                        "BusLinesManager: API returned error: $errorMessage",
                        Logger.CATEGORY_NETWORK
                    )
                    BusLinesResult.Error(errorMessage)
                }
            } else {
                val errorMessage = "HTTP ${response.code()}: ${response.message()}"
                Logger.error(
                    "BusLinesManager: HTTP error: $errorMessage",
                    Logger.CATEGORY_NETWORK
                )
                BusLinesResult.Error(errorMessage)
            }
        } catch (e: Exception) {
            Logger.error(
                "BusLinesManager: Exception while fetching bus lines",
                Logger.CATEGORY_NETWORK,
                e
            )
            BusLinesResult.Error("Failed to fetch bus lines: ${e.message}", e)
        }
    }
    
    /**
     * Finds a specific bus line by its label
     * 
     * @param label The bus line label to search for
     * @param busLines The list of bus lines to search in
     * @return The matching BusLine or null if not found
     */
    fun findBusLineByLabel(label: String, busLines: List<BusLine>): BusLine? {
        return busLines.find { it.label == label }
    }
}
