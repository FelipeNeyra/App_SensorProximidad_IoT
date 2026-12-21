package com.example.prototipoeva3.bluetooth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BleConnectionFlowTest {
    private val validUuid = ARDUINO_SERVICE_UUID

    @Test
    fun normalizeServiceUuidTrimsAndNormalizesValidUuid() {
        assertEquals(validUuid, normalizeServiceUuid("  $validUuid  ").getOrThrow())
    }

    @Test
    fun normalizeServiceUuidRejectsInvalidInput() {
        assertTrue(normalizeServiceUuid("no-es-un-uuid").isFailure)
        assertTrue(normalizeServiceUuid("").isFailure)
    }

    @Test
    fun scanCanStartOnlyWhenPermissionsBluetoothAndUuidAreValid() {
        val uuid = normalizeServiceUuid(validUuid)
        assertEquals(
            BleScanValidation.Ready,
            canStartBleScan(true, true, uuid),
        )
        assertEquals(
            BleScanValidation.MissingPermissions,
            canStartBleScan(false, true, uuid),
        )
        assertEquals(
            BleScanValidation.BluetoothUnavailable,
            canStartBleScan(true, false, uuid),
        )
        assertEquals(
            BleScanValidation.InvalidUuid,
            canStartBleScan(true, true, normalizeServiceUuid("invalid")),
        )
    }

    @Test
    fun scanDeadlineExpiresAfterOneMinute() {
        val deadline = scanDeadline(1_000L)
        assertEquals(61_000L, deadline)
        assertTrue(!hasScanExpired(60_999L, deadline))
        assertTrue(hasScanExpired(61_000L, deadline))
    }

    @Test
    fun addUniqueDeviceUsesBleAddress() {
        val first = FoundBleDevice("AA:BB", "Arduino")
        val duplicate = FoundBleDevice("AA:BB", "Otro nombre")
        val second = FoundBleDevice("CC:DD", "Arduino 2")

        val result = addUniqueDevice(addUniqueDevice(emptyList(), first), duplicate)
        val complete = addUniqueDevice(result, second)

        assertEquals(listOf(first), result)
        assertEquals(listOf(first, second), complete)
    }

    @Test
    fun stateReducerReportsFoundAndDoesNotDuplicateDevices() {
        val device = FoundBleDevice("AA:BB", "Arduino")
        val started = reduceScanState(
            BleScanState(),
            BleScanEvent.Started(validUuid, 60_000L),
        )
        val found = reduceScanState(started, BleScanEvent.DeviceReported(device))
        val duplicate = reduceScanState(found, BleScanEvent.DeviceReported(device))

        assertEquals(BleScanStatus.Scanning, started.status)
        assertEquals(BleScanStatus.DeviceFound, found.status)
        assertEquals(1, duplicate.devices.size)
        assertEquals(BleMessageKey.DeviceFound, visibleConnectionMessage(found))
    }

    @Test
    fun completedSearchReportsNoResultsOrFoundDevices() {
        val started = BleScanState(
            status = BleScanStatus.Scanning,
            serviceUuid = validUuid,
            deadlineMillis = 60_000L,
        )
        val emptyResult = reduceScanState(started, BleScanEvent.SearchCompleted)
        val withDevice = started.copy(
            devices = listOf(FoundBleDevice("AA:BB", "Arduino")),
        )
        val foundResult = reduceScanState(withDevice, BleScanEvent.SearchCompleted)

        assertEquals(BleScanStatus.NoResults, emptyResult.status)
        assertEquals(BleScanStatus.DeviceFound, foundResult.status)
    }

    @Test
    fun reducerReportsPermissionBluetoothAndExpirationFailures() {
        val state = BleScanState(status = BleScanStatus.Scanning)

        assertEquals(
            BleScanStatus.PermissionDenied,
            reduceScanState(state, BleScanEvent.PermissionDenied).status,
        )
        assertEquals(
            BleScanStatus.BluetoothUnavailable,
            reduceScanState(state, BleScanEvent.BluetoothUnavailable).status,
        )
        assertEquals(
            BleScanStatus.Expired,
            reduceScanState(state, BleScanEvent.SearchExpired).status,
        )
    }

    @Test
    fun expirationKeepsFoundDevicesVisibleAfterScannerStops() {
        val device = FoundBleDevice("AA:BB", "Arduino")
        val state = BleScanState(
            status = BleScanStatus.Scanning,
            devices = listOf(device),
        )

        val expired = reduceScanState(state, BleScanEvent.SearchExpired)

        assertEquals(BleScanStatus.Expired, expired.status)
        assertEquals(listOf(device), expired.devices)
        assertEquals(BleMessageKey.Expired, visibleConnectionMessage(expired))
    }

    @Test
    fun cancellationAndErrorsBecomeVisibleStates() {
        val state = BleScanState(status = BleScanStatus.Scanning)

        assertEquals(
            BleScanStatus.Cancelled,
            reduceScanState(state, BleScanEvent.SearchCancelled).status,
        )
        assertEquals(
            BleScanStatus.Error,
            reduceScanState(state, BleScanEvent.SearchError).status,
        )
    }

    @Test
    fun automaticScanRequiresDisconnectedGattAndUnusedAttempt() {
        assertTrue(
            shouldStartAutomaticScan(
                gattState = BleGattState.Disconnected,
                scanStatus = BleScanStatus.Idle,
                attempts = 0,
                arduinoFound = false,
            ),
        )
        assertTrue(
            !shouldStartAutomaticScan(
                gattState = BleGattState.Connecting,
                scanStatus = BleScanStatus.Idle,
                attempts = 0,
                arduinoFound = false,
            ),
        )
        assertTrue(
            !shouldStartAutomaticScan(
                gattState = BleGattState.Disconnected,
                scanStatus = BleScanStatus.Scanning,
                attempts = 1,
                arduinoFound = false,
            ),
        )
        assertTrue(
            !shouldStartAutomaticScan(
                gattState = BleGattState.Disconnected,
                scanStatus = BleScanStatus.Expired,
                attempts = MAX_AUTOMATIC_SCAN_ATTEMPTS,
                arduinoFound = false,
            ),
        )
    }

    @Test
    fun automaticScanStopsWhenArduinoWasFound() {
        assertTrue(
            !shouldStartAutomaticScan(
                gattState = BleGattState.Disconnected,
                scanStatus = BleScanStatus.DeviceFound,
                attempts = 1,
                arduinoFound = true,
            ),
        )
    }

    @Test
    fun knownArduinoDelaysFallbackScanUntilReconnectAttemptsAreExhausted() {
        assertTrue(
            !shouldStartAutomaticScan(
                gattState = BleGattState.Disconnected,
                scanStatus = BleScanStatus.Idle,
                attempts = 0,
                arduinoFound = false,
                knownDeviceAvailable = true,
                reconnectAttempts = 1,
            ),
        )
        assertTrue(
            shouldStartAutomaticScan(
                gattState = BleGattState.Disconnected,
                scanStatus = BleScanStatus.Idle,
                attempts = 0,
                arduinoFound = false,
                knownDeviceAvailable = true,
                reconnectAttempts = MAX_RECONNECT_ATTEMPTS,
            ),
        )
    }

    @Test
    fun disconnectedAndErrorStatesResetAutomaticSearchCycle() {
        assertTrue(shouldResetAutomaticScanAttempts(BleGattState.Disconnected))
        assertTrue(shouldResetAutomaticScanAttempts(BleGattState.Error))
        assertTrue(!shouldResetAutomaticScanAttempts(BleGattState.Connecting))
        assertTrue(!shouldResetAutomaticScanAttempts(BleGattState.Ready))
    }
}
