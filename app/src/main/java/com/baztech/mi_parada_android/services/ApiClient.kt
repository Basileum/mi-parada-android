package com.baztech.mi_parada_android.services

import com.baztech.mi_parada_android.BuildConfig
import com.baztech.mi_parada_android.utils.Logger
import com.baztech.mi_parada_android.utils.RequestSigner
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import okio.Buffer
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * API client configuration for communicating with the MiParada backend.
 */
object ApiClient {
    
    // API base URL is configured in local.properties and injected via BuildConfig
    private val BASE_URL = BuildConfig.MI_PARADA_API_BASE_URL
    
    init {
        // Debug logging to see what URL is being used
        Logger.debug("ApiClient initialized with BASE_URL: $BASE_URL", Logger.CATEGORY_SYSTEM)
    }
    private const val CONNECT_TIMEOUT = 30L
    private const val READ_TIMEOUT = 30L
    private const val WRITE_TIMEOUT = 30L
    
    /**
     * Interceptor to add signature headers to requests.
     */
    private val signatureInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()
        
        // Skip signing for public endpoints (registration, health, test, websocket)
        val publicPaths = listOf("/register-device-key", "/health", "/test", "/websocket", "/ws")
        val isPublicPath = publicPaths.any { originalRequest.url.encodedPath.contains(it) }
        
        if (isPublicPath) {
            Logger.debug("Skipping signature for public endpoint: ${originalRequest.url.encodedPath}", Logger.CATEGORY_NETWORK)
            return@Interceptor chain.proceed(originalRequest)
        }
        
        try {
            // Get path and normalize it (remove trailing slash like backend does)
            // Also remove the base path /mi-parada if present
            val path = originalRequest.url.encodedPath.let { p ->
                val normalizedPath = if (p == "/") "/" else p.removeSuffix("/")
                // Remove /mi-parada prefix if present (nginx routing)
                if (normalizedPath.startsWith("/mi-parada")) {
                    normalizedPath.removePrefix("/mi-parada")
                } else {
                    normalizedPath
                }
            }
            
            // Get query parameters - decode them properly
            val queryParams = originalRequest.url.queryParameterNames.associateWith { paramName ->
                originalRequest.url.queryParameter(paramName) ?: ""
            }
            
            // Get request body for POST requests
            val body = originalRequest.body?.let { requestBody ->
                val buffer = Buffer()
                requestBody.writeTo(buffer)
                buffer.readUtf8()
            }
            
            Logger.debug("Signing request: ${originalRequest.method} $path with params: $queryParams", Logger.CATEGORY_NETWORK)
            
            // Sign the request
            val signatureHeaders = RequestSigner.signRequest(
                method = originalRequest.method,
                path = path,
                queryParams = queryParams,
                body = body
            )
            
            // Add signature headers to the request
            val signedRequest = originalRequest.newBuilder().apply {
                signatureHeaders.forEach { (key, value) ->
                    addHeader(key, value)
                }
            }.build()
            
            chain.proceed(signedRequest)
            
        } catch (e: Exception) {
            Logger.error("Failed to sign request: ${e.message}", Logger.CATEGORY_NETWORK, e)
            // Proceed with original request if signing fails
            chain.proceed(originalRequest)
        }
    }
    
    /**
     * Creates and configures the OkHttp client with logging and timeouts.
     */
    private fun createOkHttpClient(): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT, TimeUnit.SECONDS)
            .writeTimeout(WRITE_TIMEOUT, TimeUnit.SECONDS)
            .addInterceptor(signatureInterceptor) // Add signature interceptor
        
        // Add logging interceptor in debug builds
        if (BuildConfig.DEBUG) {
            val loggingInterceptor = HttpLoggingInterceptor { message ->
                Logger.debug("HTTP: $message", Logger.CATEGORY_NETWORK)
            }
            loggingInterceptor.level = HttpLoggingInterceptor.Level.BODY
            builder.addInterceptor(loggingInterceptor)
        }
        
        return builder.build()
    }
    
    /**
     * Creates and configures the Retrofit instance.
     */
    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(createOkHttpClient())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
    
    /**
     * Creates a service instance for the given service class.
     */
    fun <T> createService(serviceClass: Class<T>): T {
        return retrofit.create(serviceClass)
    }
    
    /**
     * Creates the Mi Parada API service.
     */
    val miParadaApiService: MiParadaApiService by lazy {
        retrofit.create(MiParadaApiService::class.java)
    }
}
