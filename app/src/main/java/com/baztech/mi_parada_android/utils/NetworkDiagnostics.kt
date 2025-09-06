package com.baztech.mi_parada_android.utils

import java.net.InetAddress
import java.net.URL

/**
 * Network diagnostics utilities for troubleshooting connectivity issues
 */
object NetworkDiagnostics {
    
    /**
     * Test DNS resolution for a hostname
     * Note: This must be called from a background thread to avoid NetworkOnMainThreadException
     */
    fun testDnsResolution(hostname: String): DnsTestResult {
        return try {
            val startTime = System.currentTimeMillis()
            val addresses = InetAddress.getAllByName(hostname)
            val endTime = System.currentTimeMillis()
            
            val ipAddresses = addresses.map { it.hostAddress ?: "unknown" }
            
            DnsTestResult.Success(
                hostname = hostname,
                ipAddresses = ipAddresses,
                responseTime = endTime - startTime
            )
        } catch (e: Exception) {
            DnsTestResult.Failure(
                hostname = hostname,
                error = e.message ?: "Unknown error",
                exception = e
            )
        }
    }
    
    /**
     * Test HTTP connectivity to a URL
     * Note: This must be called from a background thread to avoid NetworkOnMainThreadException
     */
    fun testHttpConnectivity(url: String): HttpTestResult {
        return try {
            val startTime = System.currentTimeMillis()
            val connection = URL(url).openConnection()
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            connection.connect()
            val endTime = System.currentTimeMillis()
            
            HttpTestResult.Success(
                url = url,
                responseTime = endTime - startTime,
                responseCode = (connection as? java.net.HttpURLConnection)?.responseCode ?: -1
            )
        } catch (e: Exception) {
            HttpTestResult.Failure(
                url = url,
                error = e.message ?: "Unknown error",
                exception = e
            )
        }
    }
    
    /**
     * Run comprehensive network diagnostics
     */
    fun runNetworkDiagnostics(baseUrl: String): NetworkDiagnosticsReport {
        val dnsTest = testDnsResolution("baztech.eu")
        val httpTest = testHttpConnectivity(baseUrl)
        val wsUrl = NetworkConfigValidator.buildWebSocketUrl(baseUrl)
        
        return NetworkDiagnosticsReport(
            baseUrl = baseUrl,
            webSocketUrl = wsUrl,
            dnsTest = dnsTest,
            httpTest = httpTest,
            timestamp = System.currentTimeMillis()
        )
    }
    
    /**
     * DNS test result
     */
    sealed class DnsTestResult {
        data class Success(
            val hostname: String,
            val ipAddresses: List<String>,
            val responseTime: Long
        ) : DnsTestResult()
        
        data class Failure(
            val hostname: String,
            val error: String,
            val exception: Exception
        ) : DnsTestResult()
    }
    
    /**
     * HTTP test result
     */
    sealed class HttpTestResult {
        data class Success(
            val url: String,
            val responseTime: Long,
            val responseCode: Int
        ) : HttpTestResult()
        
        data class Failure(
            val url: String,
            val error: String,
            val exception: Exception
        ) : HttpTestResult()
    }
    
    /**
     * Complete network diagnostics report
     */
    data class NetworkDiagnosticsReport(
        val baseUrl: String,
        val webSocketUrl: String,
        val dnsTest: DnsTestResult,
        val httpTest: HttpTestResult,
        val timestamp: Long
    ) {
        fun logResults() {
            Logger.info("=== Network Diagnostics Report ===", Logger.CATEGORY_NETWORK)
            Logger.info("Base URL: $baseUrl", Logger.CATEGORY_NETWORK)
            Logger.info("WebSocket URL: $webSocketUrl", Logger.CATEGORY_NETWORK)
            
            when (dnsTest) {
                is DnsTestResult.Success -> {
                    Logger.info("DNS Test: SUCCESS - ${dnsTest.hostname} -> ${dnsTest.ipAddresses.joinToString(", ")} (${dnsTest.responseTime}ms)", Logger.CATEGORY_NETWORK)
                }
                is DnsTestResult.Failure -> {
                    Logger.error("DNS Test: FAILED - ${dnsTest.hostname}: ${dnsTest.error}", Logger.CATEGORY_NETWORK, dnsTest.exception)
                }
            }
            
            when (httpTest) {
                is HttpTestResult.Success -> {
                    Logger.info("HTTP Test: SUCCESS - ${httpTest.url} (${httpTest.responseCode}) in ${httpTest.responseTime}ms", Logger.CATEGORY_NETWORK)
                }
                is HttpTestResult.Failure -> {
                    Logger.error("HTTP Test: FAILED - ${httpTest.url}: ${httpTest.error}", Logger.CATEGORY_NETWORK, httpTest.exception)
                }
            }
            
            Logger.info("=== End Diagnostics Report ===", Logger.CATEGORY_NETWORK)
        }
    }
}