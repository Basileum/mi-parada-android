package com.baztech.mi_parada_android.utils

import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/**
 * Handles and classifies WebSocket errors
 */
object WebSocketErrorHandler {
    
    /**
     * WebSocket error types
     */
    sealed class WebSocketError {
        data class NetworkError(val message: String, val cause: Throwable?) : WebSocketError()
        data class AuthenticationError(val message: String) : WebSocketError()
        data class ConfigurationError(val message: String) : WebSocketError()
        data class ServerError(val code: Int, val message: String) : WebSocketError()
        data class UnknownError(val message: String, val cause: Throwable?) : WebSocketError()
    }
    
    /**
     * Classify and handle WebSocket errors
     */
    fun handleError(error: Throwable): WebSocketError {
        return when (error) {
            is UnknownHostException -> {
                WebSocketError.NetworkError(
                    "DNS resolution failed: ${error.message}. Check your internet connection and DNS settings.",
                    error
                )
            }
            is SocketTimeoutException -> {
                WebSocketError.NetworkError(
                    "Connection timeout: ${error.message}. The server may be slow or unreachable.",
                    error
                )
            }
            is SSLException -> {
                WebSocketError.NetworkError(
                    "SSL/TLS error: ${error.message}. There may be a certificate or security issue.",
                    error
                )
            }
            is java.net.ConnectException -> {
                WebSocketError.NetworkError(
                    "Connection refused: ${error.message}. The server may be down or unreachable.",
                    error
                )
            }
            is java.net.SocketException -> {
                when {
                    error.message?.contains("Software caused connection abort") == true -> {
                        WebSocketError.NetworkError(
                            "Connection aborted: ${error.message}. Network interruption or server closed connection.",
                            error
                        )
                    }
                    error.message?.contains("Network is unreachable") == true -> {
                        WebSocketError.NetworkError(
                            "Network unreachable: ${error.message}. Check your internet connection.",
                            error
                        )
                    }
                    else -> {
                        WebSocketError.NetworkError(
                            "Socket error: ${error.message}",
                            error
                        )
                    }
                }
            }
            is java.io.IOException -> {
                WebSocketError.NetworkError(
                    "I/O error: ${error.message}. Network or server communication issue.",
                    error
                )
            }
            else -> {
                WebSocketError.UnknownError(
                    "Unknown error: ${error.message}",
                    error
                )
            }
        }
    }
    
    /**
     * Get user-friendly error message
     */
    fun getUserFriendlyMessage(error: WebSocketError): String {
        return when (error) {
            is WebSocketError.NetworkError -> {
                when {
                    error.message.contains("DNS resolution failed") -> 
                        "Cannot connect to server. Please check your internet connection."
                    error.message.contains("timeout") -> 
                        "Connection timeout. The server may be slow to respond."
                    error.message.contains("SSL") -> 
                        "Security connection error. Please try again later."
                    error.message.contains("Connection refused") -> 
                        "Server is currently unavailable. Please try again later."
                    error.message.contains("Connection aborted") -> 
                        "Connection lost. Attempting to reconnect..."
                    error.message.contains("Network unreachable") -> 
                        "No internet connection. Please check your network settings."
                    else -> "Network error. Please check your connection and try again."
                }
            }
            is WebSocketError.AuthenticationError -> 
                "Authentication failed. Please restart the app."
            is WebSocketError.ConfigurationError -> 
                "Configuration error. Please contact support."
            is WebSocketError.ServerError -> 
                "Server error (${error.code}). Please try again later."
            is WebSocketError.UnknownError -> 
                "An unexpected error occurred. Please try again."
        }
    }
    
    /**
     * Check if error is recoverable (should attempt reconnection)
     */
    fun isRecoverableError(error: WebSocketError): Boolean {
        return when (error) {
            is WebSocketError.NetworkError -> {
                // Most network errors are recoverable
                !error.message.contains("DNS resolution failed") || 
                !error.message.contains("Network unreachable")
            }
            is WebSocketError.AuthenticationError -> false
            is WebSocketError.ConfigurationError -> false
            is WebSocketError.ServerError -> error.code in 500..599 // Server errors are recoverable
            is WebSocketError.UnknownError -> true
        }
    }
    
    /**
     * Log error with appropriate level
     */
    fun logError(error: WebSocketError, throwable: Throwable? = null) {
        when (error) {
            is WebSocketError.NetworkError -> {
                Logger.warning("WebSocket network error: ${error.message}", Logger.CATEGORY_NETWORK)
                if (throwable != null) {
                    Logger.debug("Network error details", Logger.CATEGORY_NETWORK, throwable)
                }
            }
            is WebSocketError.AuthenticationError -> {
                Logger.error("WebSocket authentication error: ${error.message}", Logger.CATEGORY_NETWORK)
            }
            is WebSocketError.ConfigurationError -> {
                Logger.error("WebSocket configuration error: ${error.message}", Logger.CATEGORY_NETWORK)
            }
            is WebSocketError.ServerError -> {
                Logger.warning("WebSocket server error: ${error.code} - ${error.message}", Logger.CATEGORY_NETWORK)
            }
            is WebSocketError.UnknownError -> {
                Logger.error("WebSocket unknown error: ${error.message}", Logger.CATEGORY_NETWORK, throwable)
            }
        }
    }
}
