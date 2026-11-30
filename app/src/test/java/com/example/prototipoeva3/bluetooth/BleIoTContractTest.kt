package com.example.prototipoeva3.bluetooth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BleIoTContractTest {
    @Test
    fun contractDoesNotWriteBeforeGattIsReady() {
        val ble = FakeBleIoT()
        val listener = RecordingListener()

        ble.connect("AA:BB:CC:DD:EE:FF", listener)

        assertFalse(ble.sendBytes(byteArrayOf(0x01)))
        assertEquals(0, ble.writeCount)
        assertEquals(BleGattState.Connecting, ble.state)
    }

    @Test
    fun contractPropagatesReadyAndWriteCallbacks() {
        val ble = FakeBleIoT()
        val listener = RecordingListener()
        ble.connect("AA:BB:CC:DD:EE:FF", listener)
        ble.completeDiscovery()

        assertEquals(BleGattState.Ready, ble.state)
        assertTrue(ble.sendBytes(byteArrayOf(0xA5.toByte(), 0x10, 0x01, 0x11)))
        assertEquals(1, ble.writeCount)
        assertEquals(listOf(true), listener.writeResults)
        assertEquals(CONTROL_WRITE_CHARACTERISTIC_UUID, ARDUINO_COMMAND_CHARACTERISTIC_UUID)
    }

    @Test
    fun closeReturnsContractToDisconnectedAndReleasesWriteCapability() {
        val ble = FakeBleIoT()
        ble.connect("AA:BB:CC:DD:EE:FF", RecordingListener())
        ble.completeDiscovery()
        ble.close()

        assertEquals(BleGattState.Disconnected, ble.state)
        assertFalse(ble.sendBytes(byteArrayOf(0x01)))
        assertEquals(0, ble.writeCount)
    }

    private class RecordingListener : BleIoTListener {
        val writeResults = mutableListOf<Boolean>()

        override fun onStateChanged(state: BleGattState) = Unit

        override fun onCharacteristicWrite(success: Boolean, status: Int) {
            writeResults += success
        }

        override fun onError(message: String) = Unit
    }

    private class FakeBleIoT : BleIoT {
        override var state: BleGattState = BleGattState.Disconnected
            private set
        private var listener: BleIoTListener? = null
        var writeCount: Int = 0
            private set

        override fun connect(deviceAddress: String, listener: BleIoTListener): Boolean {
            this.listener = listener
            state = BleGattState.Connecting
            listener.onStateChanged(state)
            return true
        }

        fun completeDiscovery() {
            state = BleGattState.Ready
            listener?.onStateChanged(state)
        }

        override fun sendBytes(data: ByteArray): Boolean {
            if (state != BleGattState.Ready || data.isEmpty()) return false
            writeCount++
            listener?.onCharacteristicWrite(true, 0)
            return true
        }

        override fun close() {
            state = BleGattState.Disconnected
            listener?.onStateChanged(state)
        }
    }
}
