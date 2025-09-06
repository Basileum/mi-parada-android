package com.baztech.mi_parada_android.managers

import android.content.Context
import android.provider.Settings
import com.baztech.mi_parada_android.utils.Logger
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PublicKey
import java.util.*
import android.util.Base64

/**
 * Manager responsible for device-related operations including device ID generation
 * and cryptographic key pair management.
 */
class DeviceManager(private val context: Context) {
    
    companion object {
        private const val KEY_SIZE = 2048
        private const val ALGORITHM = "RSA"
        private const val TAG = "DeviceManager"
    }
    
    /**
     * Generates a unique device ID for this app installation.
     * Uses a combination of UUID and Android ID for uniqueness while respecting privacy.
     * 
     * @return A unique device identifier
     */
    fun generateDeviceId(): String {
        return try {
            // Get Android ID as a base (can be null on some devices)
            val androidId = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ANDROID_ID
            )
            
            // Create a unique ID combining UUID and Android ID
            val uniqueId = if (androidId != null && androidId != "9774d56d682e549c") {
                // Use Android ID if available and not the default/emulator value
                "android_${androidId}_${UUID.randomUUID()}"
            } else {
                // Fallback to pure UUID
                "uuid_${UUID.randomUUID()}"
            }
            
            Logger.info("Generated device ID", Logger.CATEGORY_SYSTEM)
            uniqueId
            
        } catch (e: Exception) {
            Logger.error("Failed to generate device ID", Logger.CATEGORY_SYSTEM, e)
            // Fallback to pure UUID
            "uuid_${UUID.randomUUID()}"
        }
    }
    
    /**
     * Generates a new RSA key pair for secure communication with the backend.
     * 
     * @return KeyPair containing public and private keys
     * @throws Exception if key generation fails
     */
    fun generateKeyPair(): KeyPair {
        return try {
            val keyPairGenerator = KeyPairGenerator.getInstance(ALGORITHM)
            keyPairGenerator.initialize(KEY_SIZE)
            val keyPair = keyPairGenerator.generateKeyPair()
            
            Logger.info("Generated RSA key pair", Logger.CATEGORY_SYSTEM)
            keyPair
            
        } catch (e: Exception) {
            Logger.error("Failed to generate key pair", Logger.CATEGORY_SYSTEM, e)
            throw e
        }
    }
    
    /**
     * Converts a public key to PEM format string for transmission.
     * 
     * @param publicKey The public key to encode
     * @return PEM formatted public key string
     */
    fun publicKeyToString(publicKey: PublicKey): String {
        return try {
            val encoded = publicKey.encoded
            val base64Key = Base64.encodeToString(encoded, Base64.NO_WRAP)
            
            // Format as PEM with proper headers and footers
            val pemKey = StringBuilder()
            pemKey.append("-----BEGIN PUBLIC KEY-----\n")
            pemKey.append(base64Key)
            pemKey.append("\n-----END PUBLIC KEY-----")
            
            pemKey.toString()
        } catch (e: Exception) {
            Logger.error("Failed to encode public key", Logger.CATEGORY_SYSTEM, e)
            throw e
        }
    }
    
    /**
     * Gets device information for debugging purposes.
     * 
     * @return Map containing device information
     */
    fun getDeviceInfo(): Map<String, String> {
        return mapOf(
            "brand" to android.os.Build.BRAND,
            "model" to android.os.Build.MODEL,
            "version" to android.os.Build.VERSION.RELEASE,
            "sdk" to android.os.Build.VERSION.SDK_INT.toString()
        )
    }
}
