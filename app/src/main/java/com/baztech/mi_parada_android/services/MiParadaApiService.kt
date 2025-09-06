package com.baztech.mi_parada_android.services

import com.baztech.mi_parada_android.models.*
import retrofit2.Response
import retrofit2.http.*

/**
 * Comprehensive Mi Parada API service interface
 * Generated from OpenAPI specification
 */
interface MiParadaApiService {

    // ============================================================================
    // SERVER INFO ENDPOINTS
    // ============================================================================

    @GET("")
    suspend fun getServerInfo(): Response<ServerInfoResponse>

    // ============================================================================
    // HEALTH ENDPOINTS
    // ============================================================================

    @GET("health")
    suspend fun getHealth(): Response<HealthResponse>

    // ============================================================================
    // BUS LINES ENDPOINTS
    // ============================================================================

    @GET("available-lines")
    suspend fun getAvailableLines(): Response<AvailableLinesResponse>

    @GET("lines-list")
    suspend fun getLinesList(): Response<LinesListResponse>

    // ============================================================================
    // ITINERARY ENDPOINTS
    // ============================================================================

    @GET("itinerary/{label}")
    suspend fun getItinerary(
        @Path("label") label: String
    ): Response<ItineraryResponse>

    // ============================================================================
    // BUS ARRIVALS ENDPOINTS
    // ============================================================================

    @GET("next-bus/{stop}")
    suspend fun getNextBusForStop(
        @Path("stop") stop: String
    ): Response<NextBusResponse>

    @GET("next-bus/{stop}/{line}")
    suspend fun getNextBusForStopAndLine(
        @Path("stop") stop: String,
        @Path("line") line: String
    ): Response<NextBusResponse>

    // ============================================================================
    // STOPS ENDPOINTS
    // ============================================================================

    @GET("near-stop")
    suspend fun getNearbyStops(
        @Query("longitude") longitude: Double,
        @Query("latitude") latitude: Double,
        @Query("radius") radius: Int = 500
    ): Response<NearStopResponse>

    // ============================================================================
    // ARRIVAL WATCH ENDPOINTS
    // ============================================================================

    @POST("arrival-watch")
    suspend fun startArrivalWatch(
        @Body request: ArrivalWatchRequest
    ): Response<ArrivalWatchResponse>

    @POST("arrival-watch/liveactivity")
    suspend fun startArrivalWatchLiveActivity(
        @Body request: ArrivalWatchRequest
    ): Response<ArrivalWatchLiveActivityResponse>

    @POST("arrival-watch/liveactivity/stop")
    suspend fun stopArrivalWatchLiveActivity(
        @Body request: ArrivalWatchStopRequest
    ): Response<ArrivalWatchStopResponse>

    @GET("arrival-watch/liveactivity/user/{userId}")
    suspend fun getUserWatches(
        @Path("userId") userId: String
    ): Response<UserWatchesResponse>

    // ============================================================================
    // DEVICE MANAGEMENT ENDPOINTS
    // ============================================================================

    @POST("register-device-key")
    suspend fun registerDeviceKey(
        @Body request: RegisterDeviceKeyRequest
    ): Response<RegisterDeviceKeyResponse>

    // ============================================================================
    // WEBSOCKET ENDPOINTS
    // ============================================================================

    @GET("websocket")
    suspend fun getWebSocket(): Response<Unit>
}
