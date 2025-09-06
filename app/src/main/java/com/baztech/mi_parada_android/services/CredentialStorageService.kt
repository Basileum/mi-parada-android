package com.baztech.mi_parada_android.services

import android.content.Context
import android.content.SharedPreferences
import com.baztech.mi_parada_android.utils.Logger
import java.security.KeyFactory
import java.security.PrivateKey
import java.security.PublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import android.util.Base64

/**
 * Service responsible for secure storage and retrieval of device credentials,
 * including device registration state and cryptographic keys.
 */
class CredentialStorageService(context: Context) {
    
    companion object {
        private const val PREFS_NAME = "mi_parada_prefs"
        private const val KEY_DEVICE_ID = "device_id"
        private const val KEY_PUBLIC_KEY = "public_key"
        private const val KEY_PRIVATE_KEY = "private_key"
        private const val KEY_IS_REGISTERED = "is_registered"
        private const val KEY_REGISTRATION_TIMESTAMP = "registration_timestamp"
        private const val KEY_LOCATION_PERMISSION_GRANTED = "location_permission_granted"
        private const val KEY_LAST_KNOWN_LATITUDE = "last_known_latitude"
        private const val KEY_LAST_KNOWN_LONGITUDE = "last_known_longitude"
        private const val KEY_LAST_KNOWN_ACCURACY = "last_known_accuracy"
        private const val KEY_LAST_KNOWN_TIMESTAMP = "last_known_timestamp"
        private const val ALGORITHM = "RSA"
    }
    
    private val sharedPreferences: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME, 
        Context.MODE_PRIVATE
    )
    
    /**
     * Stores the device ID.
     */
    fun setDeviceId(deviceId: String) {
        sharedPreferences.edit()
            .putString(KEY_DEVICE_ID, deviceId)
            .apply()
        Logger.info("Device ID stored", Logger.CATEGORY_SYSTEM)
    }
    
    /**
     * Retrieves the stored device ID.
     */
    fun getDeviceId(): String? {
        return sharedPreferences.getString(KEY_DEVICE_ID, null)
    }
    
    /**
     * Stores the public key as Base64 encoded string.
     */
    fun setPublicKey(publicKey: PublicKey) {
        try {
            val encoded = Base64.encodeToString(publicKey.encoded, Base64.NO_WRAP)
            sharedPreferences.edit()
                .putString(KEY_PUBLIC_KEY, encoded)
                .apply()
            Logger.info("Public key stored", Logger.CATEGORY_SYSTEM)
        } catch (e: Exception) {
            Logger.error("Failed to store public key", Logger.CATEGORY_SYSTEM, e)
        }
    }
    
    /**
     * Retrieves the stored public key.
     */
    fun getPublicKey(): PublicKey? {
        return try {
            val encodedKey = sharedPreferences.getString(KEY_PUBLIC_KEY, null)
            if (encodedKey != null) {
                val keyBytes = Base64.decode(encodedKey, Base64.NO_WRAP)
                val keySpec = X509EncodedKeySpec(keyBytes)
                val keyFactory = KeyFactory.getInstance(ALGORITHM)
                keyFactory.generatePublic(keySpec)
            } else {
                null
            }
        } catch (e: Exception) {
            Logger.error("Failed to retrieve public key", Logger.CATEGORY_SYSTEM, e)
            null
        }
    }
    
    /**
     * Stores the private key as Base64 encoded string.
     */
    fun setPrivateKey(privateKey: PrivateKey) {
        try {
            val encoded = Base64.encodeToString(privateKey.encoded, Base64.NO_WRAP)
            sharedPreferences.edit()
                .putString(KEY_PRIVATE_KEY, encoded)
                .apply()
            Logger.info("Private key stored", Logger.CATEGORY_SYSTEM)
        } catch (e: Exception) {
            Logger.error("Failed to store private key", Logger.CATEGORY_SYSTEM, e)
        }
    }
    
    /**
     * Retrieves the stored private key.
     */
    fun getPrivateKey(): PrivateKey? {
        return try {
            val encodedKey = sharedPreferences.getString(KEY_PRIVATE_KEY, null)
            if (encodedKey != null) {
                val keyBytes = Base64.decode(encodedKey, Base64.NO_WRAP)
                val keySpec = PKCS8EncodedKeySpec(keyBytes)
                val keyFactory = KeyFactory.getInstance(ALGORITHM)
                keyFactory.generatePrivate(keySpec)
            } else {
                null
            }
        } catch (e: Exception) {
            Logger.error("Failed to retrieve private key", Logger.CATEGORY_SYSTEM, e)
            null
        }
    }
    
    /**
     * Marks the device as registered with the backend.
     */
    fun setRegistered(isRegistered: Boolean) {
        sharedPreferences.edit()
            .putBoolean(KEY_IS_REGISTERED, isRegistered)
            .putLong(KEY_REGISTRATION_TIMESTAMP, System.currentTimeMillis())
            .apply()
        Logger.info("Registration status updated: $isRegistered", Logger.CATEGORY_SYSTEM)
    }
    
    /**
     * Checks if the device is registered with the backend.
     */
    fun isRegistered(): Boolean {
        return sharedPreferences.getBoolean(KEY_IS_REGISTERED, false)
    }
    
    /**
     * Gets the registration timestamp.
     */
    fun getRegistrationTimestamp(): Long {
        return sharedPreferences.getLong(KEY_REGISTRATION_TIMESTAMP, 0L)
    }
    
    /**
     * Clears all stored registration data.
     * Useful for re-registration or troubleshooting.
     */
    fun clearRegistrationData() {
        sharedPreferences.edit()
            .remove(KEY_DEVICE_ID)
            .remove(KEY_PUBLIC_KEY)
            .remove(KEY_PRIVATE_KEY)
            .remove(KEY_IS_REGISTERED)
            .remove(KEY_REGISTRATION_TIMESTAMP)
            .apply()
        Logger.info("Registration data cleared", Logger.CATEGORY_SYSTEM)
    }
    
    /**
     * Gets all stored keys for debugging (without sensitive data).
     */
    fun getStoredKeysInfo(): Map<String, Boolean> {
        return mapOf(
            "hasDeviceId" to (getDeviceId() != null),
            "hasPublicKey" to (getPublicKey() != null),
            "hasPrivateKey" to (getPrivateKey() != null),
            "isRegistered" to isRegistered(),
            "locationPermissionGranted" to isLocationPermissionGranted()
        )
    }
    
    // Location-related methods
    
    /**
     * Stores the location permission status.
     */
    fun setLocationPermissionGranted(granted: Boolean) {
        sharedPreferences.edit()
            .putBoolean(KEY_LOCATION_PERMISSION_GRANTED, granted)
            .apply()
        Logger.info("Location permission status stored: $granted", Logger.CATEGORY_PERMISSIONS)
    }
    
    /**
     * Checks if location permission was previously granted.
     */
    fun isLocationPermissionGranted(): Boolean {
        return sharedPreferences.getBoolean(KEY_LOCATION_PERMISSION_GRANTED, false)
    }
    
    /**
     * Stores the last known location.
     */
    fun setLastKnownLocation(latitude: Double, longitude: Double, accuracy: Float? = null) {
        sharedPreferences.edit()
            .putFloat(KEY_LAST_KNOWN_LATITUDE, latitude.toFloat())
            .putFloat(KEY_LAST_KNOWN_LONGITUDE, longitude.toFloat())
            .putFloat(KEY_LAST_KNOWN_ACCURACY, accuracy ?: 0f)
            .putLong(KEY_LAST_KNOWN_TIMESTAMP, System.currentTimeMillis())
            .apply()
        Logger.info("Last known location stored: $latitude, $longitude", Logger.CATEGORY_LOCATION)
    }
    
    /**
     * Gets the last known location as a Location object.
     */
    fun getLastKnownLocation(): android.location.Location? {
        val latitude = sharedPreferences.getFloat(KEY_LAST_KNOWN_LATITUDE, 0f)
        val longitude = sharedPreferences.getFloat(KEY_LAST_KNOWN_LONGITUDE, 0f)
        val accuracy = sharedPreferences.getFloat(KEY_LAST_KNOWN_ACCURACY, 0f)
        val timestamp = sharedPreferences.getLong(KEY_LAST_KNOWN_TIMESTAMP, 0L)
        
        return if (latitude != 0f && longitude != 0f) {
            android.location.Location("stored").apply {
                this.latitude = latitude.toDouble()
                this.longitude = longitude.toDouble()
                this.accuracy = accuracy
                this.time = timestamp
            }
        } else {
            null
        }
    }
    
    /**
     * Clears all stored location data.
     */
    fun clearLocationData() {
        sharedPreferences.edit()
            .remove(KEY_LOCATION_PERMISSION_GRANTED)
            .remove(KEY_LAST_KNOWN_LATITUDE)
            .remove(KEY_LAST_KNOWN_LONGITUDE)
            .remove(KEY_LAST_KNOWN_ACCURACY)
            .remove(KEY_LAST_KNOWN_TIMESTAMP)
            .apply()
        Logger.info("Location data cleared", Logger.CATEGORY_LOCATION)
    }
}
