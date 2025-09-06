package com.baztech.mi_parada_android.ui.components

import org.junit.Assert.*
import org.junit.Test

class BusStopDataTest {
    
    @Test
    fun testBusStopData_CreationWithLines() {
        // Given
        val busStopData = BusStopData(
            stopId = "123",
            stopName = "Test Stop",
            latitude = 40.4168,
            longitude = -3.7038,
            distance = 100,
            lines = listOf("1", "2", "3"),
            address = "Test Address",
            geometry = null
        )
        
        // Then
        assertEquals("123", busStopData.stopId)
        assertEquals("Test Stop", busStopData.stopName)
        assertEquals(40.4168, busStopData.latitude, 0.001)
        assertEquals(-3.7038, busStopData.longitude, 0.001)
        assertEquals(100, busStopData.distance)
        assertEquals(listOf("1", "2", "3"), busStopData.lines)
        assertEquals("Test Address", busStopData.address)
    }
    
    @Test
    fun testBusStopData_CreationWithoutLines() {
        // Given
        val busStopData = BusStopData(
            stopId = "123",
            stopName = "Test Stop",
            latitude = 40.4168,
            longitude = -3.7038,
            distance = 100,
            lines = null,
            address = "Test Address",
            geometry = null
        )
        
        // Then
        assertNull(busStopData.lines)
    }
    
    @Test
    fun testBusStopData_CreationWithEmptyLines() {
        // Given
        val busStopData = BusStopData(
            stopId = "123",
            stopName = "Test Stop",
            latitude = 40.4168,
            longitude = -3.7038,
            distance = 100,
            lines = emptyList(),
            address = "Test Address",
            geometry = null
        )
        
        // Then
        assertNotNull(busStopData.lines)
        assertTrue(busStopData.lines!!.isEmpty())
    }
    
    @Test
    fun testBusStopData_LineCountCalculation() {
        // Test multiple lines
        val multiLineBusStop = BusStopData(
            stopId = "123",
            stopName = "Multi Line Stop",
            latitude = 40.4168,
            longitude = -3.7038,
            distance = 100,
            lines = listOf("1", "2", "3"),
            address = "Test Address",
            geometry = null
        )
        assertEquals(3, multiLineBusStop.lines?.size)
        assertTrue(multiLineBusStop.lines?.size ?: 0 > 1)
        
        // Test single line
        val singleLineBusStop = BusStopData(
            stopId = "456",
            stopName = "Single Line Stop",
            latitude = 40.4168,
            longitude = -3.7038,
            distance = 100,
            lines = listOf("1"),
            address = "Test Address",
            geometry = null
        )
        assertEquals(1, singleLineBusStop.lines?.size)
        assertFalse(singleLineBusStop.lines?.size ?: 0 > 1)
        
        // Test no lines
        val noLineBusStop = BusStopData(
            stopId = "789",
            stopName = "No Line Stop",
            latitude = 40.4168,
            longitude = -3.7038,
            distance = 100,
            lines = null,
            address = "Test Address",
            geometry = null
        )
        assertEquals(0, noLineBusStop.lines?.size ?: 0)
        assertFalse(noLineBusStop.lines?.size ?: 0 > 1)
    }
}
