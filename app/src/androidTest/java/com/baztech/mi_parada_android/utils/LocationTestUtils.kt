package com.baztech.mi_parada_android.utils

import android.Manifest
import android.content.Context
import android.location.Location
import android.location.LocationManager
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

/**
 * Utilities for location testing
 */
object LocationTestUtils {
    
    // Madrid coordinates
    const val MADRID_LAT = 40.4168
    const val MADRID_LNG = -3.7038
    
    // Outside Madrid coordinates
    const val OUTSIDE_MADRID_LAT = 40.0
    const val OUTSIDE_MADRID_LNG = -4.0
    
    // Gran Via coordinates
    const val GRAN_VIA_LAT = 40.4195
    const val GRAN_VIA_LNG = -3.7054
    
    /**
     * Create a test location
     */
    fun createTestLocation(latitude: Double, longitude: Double, provider: String = "test"): Location {
        return Location(provider).apply {
            this.latitude = latitude
            this.longitude = longitude
            this.accuracy = 10f
            this.time = System.currentTimeMillis()
        }
    }
    
    /**
     * Create Madrid location
     */
    fun createMadridLocation(): Location = createTestLocation(MADRID_LAT, MADRID_LNG)
    
    /**
     * Create location outside Madrid
     */
    fun createOutsideMadridLocation(): Location = createTestLocation(OUTSIDE_MADRID_LAT, OUTSIDE_MADRID_LNG)
    
    /**
     * Create Gran Via location
     */
    fun createGranViaLocation(): Location = createTestLocation(GRAN_VIA_LAT, GRAN_VIA_LNG)
}

/**
 * Test rule for location permissions
 */
class LocationPermissionRule : TestRule {
    
    private val permissionRule = GrantPermissionRule.grant(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )
    
    override fun apply(base: Statement, description: Description): Statement {
        return permissionRule.apply(base, description)
    }
}

/**
 * Test rule for mocking location
 */
class MockLocationRule : TestRule {
    
    private var originalLocationManager: LocationManager? = null
    
    override fun apply(base: Statement, description: Description): Statement {
        return object : Statement() {
            override fun evaluate() {
                try {
                    // Set up mock location
                    setupMockLocation()
                    base.evaluate()
                } finally {
                    // Clean up
                    cleanupMockLocation()
                }
            }
        }
    }
    
    private fun setupMockLocation() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        originalLocationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        
        // Note: In a real implementation, you would mock the LocationManager
        // This is a simplified version for demonstration
    }
    
    private fun cleanupMockLocation() {
        // Clean up mock location
        originalLocationManager = null
    }
    
    /**
     * Set mock location for testing
     */
    fun setMockLocation(location: Location) {
        // In a real implementation, you would set the mock location
        // This would involve mocking the LocationManager and its providers
    }
    
    /**
     * Set location in Madrid
     */
    fun setLocationInMadrid() {
        setMockLocation(LocationTestUtils.createMadridLocation())
    }
    
    /**
     * Set location outside Madrid
     */
    fun setLocationOutsideMadrid() {
        setMockLocation(LocationTestUtils.createOutsideMadridLocation())
    }
}
