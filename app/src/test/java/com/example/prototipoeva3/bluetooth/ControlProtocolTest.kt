package com.example.prototipoeva3.bluetooth

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ControlProtocolTest {
    @Test
    fun acceptsOnlyValidFourByteDistanceFrames() {
        val frame = byteArrayOf(
            CONTROL_FRAME_HEADER.toByte(),
            0x20,
            42,
            calculateChecksum(0x20, 42).toByte(),
        )

        assertEquals(42, parseIncomingSensorFrame(frame).getOrThrow())
        assertTrue(parseIncomingSensorFrame(frame.copyOfRange(0, 3)).isFailure)
        assertTrue(parseIncomingSensorFrame(frame.copyOf().also { it[3] = 0 }).isFailure)
    }

    @Test
    fun supportedCommandsAndValuesMatchProjectProtocol() {
        assertTrue(isSupportedCommand(CONTROL_COMMAND_POWER))
        assertTrue(isSupportedCommand(CONTROL_COMMAND_EFFECT))
        assertFalse(isSupportedCommand(0x01))
        assertTrue(isSupportedValue(CONTROL_COMMAND_POWER, CONTROL_VALUE_FIRST))
        assertTrue(isSupportedValue(CONTROL_COMMAND_EFFECT, CONTROL_VALUE_SECOND))
        assertFalse(isSupportedValue(CONTROL_COMMAND_POWER, 0x00))
    }

    @Test
    fun checksumUsesCommandXorValue() {
        assertEquals(0x11, calculateChecksum(0x10, 0x01))
        assertEquals(0x13, calculateChecksum(0x11, 0x02))
    }

    @Test
    fun buildControlFrameCreatesFourBytesWithHeaderAndChecksum() {
        val frame = buildControlFrame(0x10, 0x01).getOrThrow()

        assertArrayEquals(byteArrayOf(0xA5.toByte(), 0x10, 0x01, 0x11), frame)
        assertEquals(CONTROL_FRAME_SIZE, frame.size)
        assertEquals("A5 10 01 11", frameToHex(frame))
    }

    @Test
    fun allFourOperationsProduceExpectedOperations() {
        assertEquals(ControlOperation.PowerOn, operationFor(0x10, 0x01))
        assertEquals(ControlOperation.PowerOff, operationFor(0x10, 0x02))
        assertEquals(ControlOperation.BlinkLeds, operationFor(0x11, 0x01))
        assertEquals(ControlOperation.Buzzer, operationFor(0x11, 0x02))
    }

    @Test
    fun invalidCommandsAndValuesCannotBuildFrames() {
        assertTrue(buildControlFrame(0x01, 0x01).isFailure)
        assertTrue(buildControlFrame(0x10, 0x00).isFailure)
        assertTrue(buildControlFrame(0x10, 0x100).isFailure)
        assertNull(operationFor(0x10, 0x00))
    }

    @Test
    fun parseHexByteAcceptsOneOrTwoHexDigits() {
        assertEquals(0x0A, parseHexByte("0a").getOrThrow())
        assertEquals(0xFF, parseHexByte(" FF ").getOrThrow())
    }

    @Test
    fun parseHexByteRejectsInvalidInput() {
        listOf("", "0x01", "100", "-1", "GG").forEach { input ->
            assertTrue("Expected invalid input: $input", parseHexByte(input).isFailure)
        }
    }

    @Test
    fun protocolFailuresExposeTypedReasons() {
        val failure = buildControlFrame(0x01, 0x01).exceptionOrNull()
        assertNotNull(failure)
        assertEquals(
            ControlProtocolError.UnsupportedCommand,
            (failure as ControlProtocolException).error,
        )
    }

    @Test
    fun parseIncomingSensorFrameParsesValidFrame() {
        val validFrame = byteArrayOf(0xA5.toByte(), 0x10, 0x19, (0x10 xor 0x19).toByte())
        val distance = parseIncomingSensorFrame(validFrame).getOrThrow()
        assertEquals(25, distance)
    }

    @Test
    fun parseIncomingSensorFrameRejectsCorruptedFrames() {
        val badHeader = byteArrayOf(0xB5.toByte(), 0x10, 0x19, (0x10 xor 0x19).toByte())
        val badChecksum = byteArrayOf(0xA5.toByte(), 0x10, 0x19, 0x99.toByte())
        val shortFrame = byteArrayOf(0xA5.toByte(), 0x10, 0x19)

        assertTrue(parseIncomingSensorFrame(badHeader).isFailure)
        assertTrue(parseIncomingSensorFrame(badChecksum).isFailure)
        assertTrue(parseIncomingSensorFrame(shortFrame).isFailure)
    }

    @Test
    fun buildSecureControlFrameCreatesFiveBytesWithSequenceAndPairingKey() {
        val frame = buildSecureControlFrame(0x10, 0x01, 1).getOrThrow()
        assertEquals(5, frame.size)
        assertEquals(0xA5.toByte(), frame[0])
        assertEquals(0x10.toByte(), frame[1])
        assertEquals(0x01.toByte(), frame[2])
        assertEquals(1.toByte(), frame[3])
        val expectedChecksum = (0x10 xor 0x01 xor 1 xor CONTROL_PAIRING_KEY).toByte()
        assertEquals(expectedChecksum, frame[4])
    }

    @Test
    fun parseIncomingSensorFrameParsesValidFiveByteSecureFrame() {
        val checksum = calculateSecureChecksum(0x10, 20, 5)
        val secureFrame = byteArrayOf(0xA5.toByte(), 0x10, 20, 5, checksum.toByte())
        val distance = parseIncomingSensorFrame(secureFrame).getOrThrow()
        assertEquals(20, distance)
    }
}
