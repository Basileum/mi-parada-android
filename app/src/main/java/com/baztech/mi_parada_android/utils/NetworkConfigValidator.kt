package com.baztech.mi_parada_android.utils

import java.net.URI

/**
 * Validates network configuration and URLs
 */
object NetworkConfigValidator {
    
    /**
     * Result of URL validation
     */
    sealed class ValidationResult {
        object Success : ValidationResult()
        data class Error(val message: String) : ValidationResult()
    }
    
    /**
     * Validates a WebSocket URL
     */
    fun validateWebSocketUrl(url: String): ValidationResult {
        return try {
            val uri = URI(url)
            when {
                uri.scheme !in listOf("ws", "wss") -> 
                    ValidationResult.Error("Invalid WebSocket scheme: ${uri.scheme}. Expected 'ws' or 'wss'")
                uri.host.isNullOrBlank() -> 
                    ValidationResult.Error("Invalid host: ${uri.host}")
                uri.port < -1 || uri.port > 65535 -> 
                    ValidationResult.Error("Invalid port: ${uri.port}")
                else -> ValidationResult.Success
            }
        } catch (e: Exception) {
            ValidationResult.Error("Invalid URL format: ${e.message}")
        }
    }
    
    /**
     * Validates an HTTP/HTTPS URL
     */
    fun validateHttpUrl(url: String): ValidationResult {
        return try {
            val uri = URI(url)
            when {
                uri.scheme !in listOf("http", "https") -> 
                    ValidationResult.Error("Invalid HTTP scheme: ${uri.scheme}. Expected 'http' or 'https'")
                uri.host.isNullOrBlank() -> 
                    ValidationResult.Error("Invalid host: ${uri.host}")
                uri.port < -1 || uri.port > 65535 -> 
                    ValidationResult.Error("Invalid port: ${uri.port}")
                else -> ValidationResult.Success
            }
        } catch (e: Exception) {
            ValidationResult.Error("Invalid URL format: ${e.message}")
        }
    }
    
    /**
     * Builds a WebSocket URL from a base HTTP/HTTPS URL
     */
    fun buildWebSocketUrl(baseUrl: String): String {
        val cleanBaseUrl = baseUrl.trimEnd('/')
        return when {
            cleanBaseUrl.startsWith("https://") -> 
                cleanBaseUrl.replace("https://", "wss://") + "/ws"
            cleanBaseUrl.startsWith("http://") -> 
                cleanBaseUrl.replace("http://", "ws://") + "/ws"
            else -> "wss://$cleanBaseUrl/ws"
        }
    }
    
    /**
     * Validates the complete network configuration
     */
    fun validateNetworkConfig(baseUrl: String): ValidationResult {
        // First validate the base URL
        val baseUrlValidation = validateHttpUrl(baseUrl)
        if (baseUrlValidation is ValidationResult.Error) {
            return baseUrlValidation
        }
        
        // Then validate the derived WebSocket URL
        val wsUrl = buildWebSocketUrl(baseUrl)
        return validateWebSocketUrl(wsUrl)
    }
}
