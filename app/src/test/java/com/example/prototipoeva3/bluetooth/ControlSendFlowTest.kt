package com.example.prototipoeva3.bluetooth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ControlSendFlowTest {
    private val validFrame = buildControlFrame(0x10, 0x01)

    @Test
    fun sendRequiresReadyConnection() {
        assertEquals(
            ControlSendValidation.NotConnected,
            canSend(ControlConnectionState.Disconnected, validFrame, sending = false),
        )
        assertEquals(
            ControlSendValidation.Allowed,
            canSend(ControlConnectionState.Ready, validFrame, sending = false),
        )
    }

    @Test
    fun invalidFrameAndBusyStateBlockSending() {
        assertEquals(
            ControlSendValidation.InvalidFrame,
            canSend(
                ControlConnectionState.Ready,
                buildControlFrame(0x10, 0x00),
                sending = false,
            ),
        )
        assertEquals(
            ControlSendValidation.Busy,
            canSend(ControlConnectionState.Ready, validFrame, sending = true),
        )
    }

    @Test
    fun stateTransitionsCoverConnectionSendingSuccessAndFailure() {
        val started = reduceSendState(
            ControlSendState(),
            ControlSendEvent.ConnectionChanged(ControlConnectionState.Ready),
        )
        val sending = reduceSendState(
            started,
            ControlSendEvent.SendStarted(
                frame = validFrame.getOrThrow(),
                operation = ControlOperation.PowerOn,
            ),
        )
        val sent = reduceSendState(sending, ControlSendEvent.SendSucceeded)
        val failed = reduceSendState(sending, ControlSendEvent.SendFailed("fallo"))

        assertEquals(ControlSendStatus.Ready, started.status)
        assertEquals(ControlSendStatus.Sending, sending.status)
        assertEquals(ControlOperation.PowerOn, sending.operation)
        assertEquals(ControlSendStatus.Sent, sent.status)
        assertEquals(ControlSendStatus.Failed, failed.status)
        assertEquals("fallo", failed.error)
    }

    @Test
    fun disconnectReturnsToNotConnectedAndInvalidFrameIsVisible() {
        val ready = reduceSendState(
            ControlSendState(),
            ControlSendEvent.ConnectionChanged(ControlConnectionState.Ready),
        )
        val disconnected = reduceSendState(
            ready,
            ControlSendEvent.ConnectionChanged(ControlConnectionState.Disconnected),
        )
        val invalid = reduceSendState(
            ready,
            ControlSendEvent.FrameInvalid("valor no permitido"),
        )

        assertEquals(ControlSendStatus.NotConnected, disconnected.status)
        assertEquals(ControlSendStatus.InvalidFrame, invalid.status)
        assertEquals(ControlSendMessageKey.InvalidFrame, visibleSendMessage(invalid))
        assertTrue(invalid.error!!.isNotBlank())
    }
}
