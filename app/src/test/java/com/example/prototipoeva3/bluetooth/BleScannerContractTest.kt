package com.example.prototipoeva3.bluetooth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BleScannerContractTest {
    @Test
    fun scannerContractPropagatesStartEventsAndStopsActiveSearch() {
        val scanner = FakeBleScanner()
        val events = mutableListOf<BleScanEvent>()

        assertTrue(scanner.startScan(ARDUINO_SERVICE_UUID, events::add))
        scanner.stopScan()

        assertEquals(
            listOf(BleScanStatus.Scanning),
            events.map { reduceScanState(BleScanState(), it).status },
        )
        assertEquals(1, scanner.stopCalls)
        assertEquals(ARDUINO_SERVICE_UUID, scanner.lastServiceUuid)
    }

    @Test
    fun scannerContractRejectsSecondActiveSearch() {
        val scanner = FakeBleScanner()
        val events = mutableListOf<BleScanEvent>()

        assertTrue(scanner.startScan(ARDUINO_SERVICE_UUID, events::add))
        assertTrue(!scanner.startScan(ARDUINO_SERVICE_UUID, events::add))
        assertEquals(1, events.size)
    }

    private class FakeBleScanner : BleScanner {
        private var active = false
        var stopCalls = 0
        var lastServiceUuid: String? = null

        override fun isBleSupported(): Boolean = true

        override fun isBluetoothAvailable(): Boolean = true

        override fun hasRequiredPermissions(): Boolean = true

        override fun startScan(
            serviceUuid: String,
            onEvent: (BleScanEvent) -> Unit,
        ): Boolean {
            if (active) return false
            active = true
            lastServiceUuid = serviceUuid
            onEvent(BleScanEvent.Started(serviceUuid, scanDeadline(0L)))
            return true
        }

        override fun stopScan() {
            if (active) {
                stopCalls++
                active = false
            }
        }
    }
}
