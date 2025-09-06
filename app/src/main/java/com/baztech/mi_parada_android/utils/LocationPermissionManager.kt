package com.baztech.mi_parada_android.utils

import android.Manifest
import android.content.Context
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.baztech.mi_parada_android.R
import com.baztech.mi_parada_android.services.CredentialStorageService

/**
 * Manages location permissions for the application
 */
class LocationPermissionManager(
    private val context: Context,
    private val credentialStorage: CredentialStorageService
) {
    
    /**
     * Creates and returns a permission request launcher
     */
    @Composable
    fun createPermissionLauncher(): ManagedActivityResultLauncher<Array<String>, Map<String, Boolean>> {
        return rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->
            handlePermissionResult(permissions)
        }
    }
    
    /**
     * Handles the result of permission requests
     */
    private fun handlePermissionResult(permissions: Map<String, Boolean>) {
        Logger.debug("Location permission result received", Logger.CATEGORY_PERMISSIONS)

        val fineLocationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseLocationGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        Logger.permission(Manifest.permission.ACCESS_FINE_LOCATION, fineLocationGranted)
        Logger.permission(Manifest.permission.ACCESS_COARSE_LOCATION, coarseLocationGranted)

        if (fineLocationGranted || coarseLocationGranted) {
            Logger.info(
                "Location permissions granted, enabling location services",
                Logger.CATEGORY_LOCATION
            )
            credentialStorage.setLocationPermissionGranted(true)
        } else {
            Logger.warning(
                context.getString(R.string.location_permission_denied),
                Logger.CATEGORY_LOCATION
            )
            credentialStorage.setLocationPermissionGranted(false)
        }
    }
    
    /**
     * Checks and requests location permissions if needed
     */
    @Composable
    fun CheckAndRequestPermissions(
        permissionLauncher: ManagedActivityResultLauncher<Array<String>, Map<String, Boolean>>
    ) {
        LaunchedEffect(Unit) {
            Logger.debug(context.getString(R.string.checking_location_permissions), Logger.CATEGORY_PERMISSIONS)

            // Check if we already have location permission
            if (credentialStorage.isLocationPermissionGranted()) {
                Logger.info(
                    context.getString(R.string.location_permission_granted),
                    Logger.CATEGORY_PERMISSIONS
                )
            } else {
                Logger.debug(context.getString(R.string.requesting_location_permissions), Logger.CATEGORY_PERMISSIONS)
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }
    
    companion object {
        /**
         * Required location permissions
         */
        val REQUIRED_PERMISSIONS = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    }
}
