package com.example.prototipoeva3.bluetooth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BleReconnectFlowTest {
    @Test
    fun usesIncreasingDelaysWithAnUpperBound() {
        assertEquals(5_000L, nextReconnectDelay(1))
        assertEquals(10_000L, nextReconnectDelay(2))
        assertEquals(20_000L, nextReconnectDelay(3))
        assertEquals(20_000L, nextReconnectDelay(99))
    }

    @Test
    fun retriesOnlyForKnownDeviceBeforeMaximumAttempts() {
        assertTrue(shouldRetryConnection(BleGattState.Disconnected, 0, true))
        assertTrue(shouldRetryConnection(BleGattState.Error, 2, true))
        assertFalse(shouldRetryConnection(BleGattState.Disconnected, 3, true))
        assertFalse(shouldRetryConnection(BleGattState.Ready, 0, true))
        assertFalse(shouldRetryConnection(BleGattState.Disconnected, 0, false))
    }

    @Test
    fun reducerExposesConnectionAndWaitingStates() {
        val waiting = reduceReconnectState(
            ReconnectState(attempt = 1),
            BleGattState.Disconnected,
            "Arduino desconectado",
        )
        val connected = reduceReconnectState(waiting, BleGattState.Ready)

        assertEquals(ReconnectStatus.Waiting, waiting.status)
        assertEquals("Arduino desconectado", waiting.reason)
        assertEquals(ReconnectStatus.Connected, connected.status)
        assertEquals(0, connected.attempt)
    }
}
