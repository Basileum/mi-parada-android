package com.baztech.mi_parada_android.utils

import android.util.Base64
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.text.SimpleDateFormat
import java.util.*

/**
 * Utility class for signing HTTP requests according to the backend's signature verification.
 * 
 * The backend expects:
 * - X-Device-Id: Device identifier
 * - X-Signature: Base64 encoded signature of the canonical payload
 * - X-Timestamp: ISO 8601 timestamp
 */
object RequestSigner {
    
    private var deviceKeyPair: KeyPair? = null
    private var deviceId: String? = null
    
    /**
     * Initialize the request signer with a device ID and generate a key pair.
     * 
     * @param deviceId Unique device identifier
     */
    fun initialize(deviceId: String) {
        this.deviceId = deviceId
        
        if (deviceKeyPair == null) {
            try {
                val keyPairGenerator = KeyPairGenerator.getInstance("RSA")
                keyPairGenerator.initialize(2048)
                deviceKeyPair = keyPairGenerator.generateKeyPair()
                
                Logger.info("Generated new RSA key pair for device: $deviceId", Logger.CATEGORY_SYSTEM)
            } catch (e: Exception) {
                Logger.error("Failed to generate key pair", Logger.CATEGORY_SYSTEM, e)
                throw e
            }
        }
    }
    
    /**
     * Get the device ID.
     */
    fun getDeviceId(): String? = deviceId
    
    /**
     * Get the public key in PEM format for registration with the backend.
     */
    fun getPublicKeyPem(): String? {
        val publicKey = deviceKeyPair?.public ?: return null
        
        val encoded = Base64.encodeToString(publicKey.encoded, Base64.NO_WRAP)
        return "-----BEGIN PUBLIC KEY-----\n$encoded\n-----END PUBLIC KEY-----"
    }
    
    /**
     * Sign a request with the required headers.
     * 
     * @param method HTTP method (GET, POST, etc.)
     * @param path Request path (e.g., "/near-stop")
     * @param queryParams Query parameters (optional)
     * @param body Request body (optional, for POST requests)
     * @return Map of headers to include in the request
     */
    fun signRequest(
        method: String,
        path: String,
        queryParams: Map<String, String> = emptyMap(),
        body: String? = null
    ): Map<String, String> {
        val deviceId = this.deviceId
        val keyPair = this.deviceKeyPair
        
        if (deviceId == null || keyPair == null) {
            throw IllegalStateException("RequestSigner not initialized. Call initialize() first.")
        }
        
        try {
            // Generate timestamp
            val timestamp = generateTimestamp()
            
            // Build canonical payload
            val canonicalPayload = buildCanonicalPayload(method, path, queryParams, timestamp, body)
            
            // Debug logging to compare with backend
            Logger.debug("Canonical payload: $canonicalPayload", Logger.CATEGORY_NETWORK)
            Logger.debug("Payload hex: ${canonicalPayload.toByteArray(Charsets.UTF_8).joinToString("") { "%02x".format(it) }}", Logger.CATEGORY_NETWORK)
            
            // Sign the payload
            val signature = signPayload(canonicalPayload)
            
            Logger.debug("Request signed successfully", Logger.CATEGORY_NETWORK)
            Logger.debug("Method: $method, Path: $path, Timestamp: $timestamp", Logger.CATEGORY_NETWORK)
            
            return mapOf(
                "X-Device-Id" to deviceId,
                "X-Signature" to signature,
                "X-Timestamp" to timestamp
            )
            
        } catch (e: Exception) {
            Logger.error("Failed to sign request", Logger.CATEGORY_NETWORK, e)
            throw e
        }
    }
    
    /**
     * Build the canonical payload string according to the backend's specification.
     */
    private fun buildCanonicalPayload(
        method: String,
        path: String,
        queryParams: Map<String, String>,
        timestamp: String,
        body: String?
    ): String {
        val upperMethod = method.uppercase()
        
        // Sort query parameters
        val sortedParams = queryParams.entries
            .sortedBy { it.key }
            .joinToString("&") { "${it.key}=${it.value}" }
        
        return when (upperMethod) {
            "GET" -> {
                // For GET: no body appended
                "$upperMethod\n$path\n$sortedParams\n$timestamp\n"
            }
            "POST" -> {
                // For POST: append body after timestamp
                val bodyContent = body ?: ""
                "$upperMethod\n$path\n$sortedParams\n$timestamp\n$bodyContent"
            }
            else -> {
                // For other HTTP methods
                val bodyContent = body ?: ""
                "$upperMethod\n$path\n$sortedParams\n$timestamp\n$bodyContent"
            }
        }
    }
    
    /**
     * Sign the canonical payload using RSA-SHA256.
     */
    private fun signPayload(payload: String): String {
        val signature = Signature.getInstance("SHA256withRSA")
        signature.initSign(deviceKeyPair?.private)
        signature.update(payload.toByteArray(Charsets.UTF_8))
        
        val signatureBytes = signature.sign()
        return Base64.encodeToString(signatureBytes, Base64.NO_WRAP)
    }
    
    /**
     * Generate ISO 8601 timestamp.
     */
    private fun generateTimestamp(): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        dateFormat.timeZone = TimeZone.getTimeZone("UTC")
        return dateFormat.format(Date())
    }
    
    /**
     * Sign WebSocket handshake payload
     */
    fun signWebSocketHandshake(payload: String): String {
        val keyPair = this.deviceKeyPair
        if (keyPair == null) {
            throw IllegalStateException("RequestSigner not initialized. Call initialize() first.")
        }
        
        try {
            val signature = Signature.getInstance("SHA256withRSA")
            signature.initSign(keyPair.private)
            signature.update(payload.toByteArray(Charsets.UTF_8))
            
            val signatureBytes = signature.sign()
            return Base64.encodeToString(signatureBytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            Logger.error("Failed to sign WebSocket handshake", Logger.CATEGORY_NETWORK, e)
            throw e
        }
    }
}
