package com.baztech.mi_parada_android.models

import com.google.gson.annotations.SerializedName

// ============================================================================
// SERVER INFO MODELS
// ============================================================================

data class ServerInfoResponse(
    val message: String,
    val endpoints: Map<String, String>
)

// ============================================================================
// HEALTH MODELS
// ============================================================================

data class HealthResponse(
    val success: Boolean,
    val message: String,
    val timestamp: String
)

// ============================================================================
// ERROR MODELS
// ============================================================================

data class ErrorResponse(
    val success: Boolean,
    val error: String? = null,
    val details: Map<String, Any>? = null,
    val requestDetails: Map<String, Any>? = null,
    val message: String? = null
)

// ============================================================================
// BUS LINES MODELS
// ============================================================================

data class AvailableLinesResponse(
    val success: Boolean,
    val date: String,
    val data: List<EMTLineInfo>
)

data class EMTLineInfo(
    val line: String,
    val grpLin: String,
    val dateIni: String,
    val dateEnd: String,
    val depo: String,
    val label: String,
    val nameTo: String,
    val nameFrom: String,
    val externalTo: String,
    val externalFrom: String
)

data class LinesListResponse(
    val success: Boolean,
    val count: Int,
    val lines: List<BusLine>
)

data class BusLine(
    val id: String,
    val label: String,
    val externalTo: String,
    val externalFrom: String,
    val colorBackground: String,
    val colorForeground: String
)

// ============================================================================
// ITINERARY MODELS
// ============================================================================

data class ItineraryResponse(
    val success: Boolean,
    val label: String,
    val data: Map<String, Any>
)

// ============================================================================
// BUS ARRIVALS MODELS
// ============================================================================

data class NextBusResponse(
    val success: Boolean,
    val stop: String,
    val data: EMTApiResponse
)

data class EMTApiResponse(
    val code: String,
    val description: String,
    val data: List<EMTBusData>
)

data class EMTBusData(
    val Arrive: List<EMTBusArrival>
)

data class EMTBusArrival(
    val line: String? = null,
    val direction: String? = null,
    val estimateArrive: Int? = null,
    val busTimeLeft: Int? = null,
    val busDistance: Int? = null,
    val geometry: BusGeometry? = null,
    val to: String? = null,
    val destination: String? = null
)

data class BusGeometry(
    val coordinates: List<Double> // [longitude, latitude]
)

// ============================================================================
// NEAR STOP MODELS
// ============================================================================

data class NearStopResponse(
    val success: Boolean,
    val data: List<Map<String, Any>>
)

// ============================================================================
// ARRIVAL WATCH MODELS
// ============================================================================

data class ArrivalWatchRequest(
    val deviceToken: String,
    val stopId: String,
    val line: String,
    val userId: String
)

data class ArrivalWatchLiveActivityResponse(
    val success: Boolean,
    val data: ArrivalWatchRecord,
    val message: String
)

data class ArrivalWatchStopRequest(
    val userId: String,
    val deviceToken: String,
    val stopId: String,
    val line: String
)

data class ArrivalWatchStopResponse(
    val success: Boolean,
    val data: ArrivalWatchRecord,
    val watchStopped: Boolean,
    val message: String
)

data class ArrivalWatchRecord(
    val deviceToken: String,
    val stopId: String,
    val line: String,
    val userId: String,
    val timestamp: String,
    val stoppedAt: String? = null
)

data class UserWatchesResponse(
    val success: Boolean,
    val data: List<ArrivalWatchRecord>,
    val count: Int
)

// Legacy arrival watch response
data class ArrivalWatchResponse(
    val success: Boolean,
    val data: Map<String, Any>
)

// ============================================================================
// DEVICE MANAGEMENT MODELS
// ============================================================================

data class RegisterDeviceKeyRequest(
    @SerializedName("device_id")
    val deviceId: String,
    @SerializedName("public_key")
    val publicKey: String,
    @SerializedName("app_id")
    val appId: String
)

data class RegisterDeviceKeyResponse(
    val message: String
)

// ============================================================================
// WEBSOCKET MODELS
// ============================================================================

// Base WebSocket message
data class WebSocketMessage(
    val type: String,
    val data: Any? = null,
    val timestamp: String? = null
)

// Handshake Challenge (from server)
data class HandshakeChallenge(
    val type: String = "handshake_challenge",
    val clientId: String,
    val nonce: String,
    val timestamp: Long,
    val expiresAt: Long
)

// Authentication Request (from client)
data class AuthenticateMessage(
    val type: String = "authenticate",
    val deviceId: String,
    val signature: String
)

// Handshake Success (from server)
data class HandshakeSuccess(
    val type: String = "handshake_success",
    val sessionId: String,
    val expiresAt: Long
)

// Subscription Request (from client)
data class SubscribeMessage(
    val type: String = "subscribe",
    val stop: String,
    val line: String? = null
)

// Unsubscribe Request (from client)
data class UnsubscribeMessage(
    val type: String = "unsubscribe",
    val stop: String,
    val line: String? = null
)

// Bus Update (from server)
data class BusUpdateMessage(
    val type: String = "bus_update",
    val stop: String,
    val line: String? = null,
    val data: Any?, // EMTApiResponse
    val timestamp: Long,
    val cached: Boolean? = null
)

// Error Message (from server)
data class ErrorMessage(
    val type: String = "error",
    val code: String,
    val message: String,
    val details: Any? = null
)

// Subscription Success (from server)
data class SubscriptionSuccess(
    val type: String = "subscription_success",
    val stop: String,
    val line: String? = null,
    val timestamp: Long
)

// Connection Status
data class WebSocketConnectionStatus(
    val type: String = "connection_status",
    val connected: Boolean,
    val message: String? = null
)

// ============================================================================
// FAVORITES MODELS
// ============================================================================

enum class FavoriteCategory {
    WORK,
    HOME,
    SCHOOL,
    CUSTOM
}

data class FavoriteBusStop(
    val stopId: String,
    val stopName: String,
    val latitude: Double,
    val longitude: Double,
    val address: String?,
    val category: FavoriteCategory,
    val selectedLines: List<String>,
    val addedAt: Long = System.currentTimeMillis()
)
