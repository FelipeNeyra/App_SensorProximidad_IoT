package com.example.prototipoeva3.bluetooth

enum class ControlConnectionState {
    Disconnected,
    Connecting,
    Ready,
}

enum class ControlSendStatus {
    NotConnected,
    Ready,
    InvalidFrame,
    Sending,
    Sent,
    Failed,
}

enum class ControlSendMessageKey {
    NotConnected,
    Ready,
    InvalidFrame,
    Sending,
    Sent,
    Failed,
    Busy,
}

sealed interface ControlSendValidation {
    data object Allowed : ControlSendValidation
    data object NotConnected : ControlSendValidation
    data object InvalidFrame : ControlSendValidation
    data object Busy : ControlSendValidation
}

data class ControlSendState(
    val status: ControlSendStatus = ControlSendStatus.NotConnected,
    val frame: ByteArray? = null,
    val operation: ControlOperation? = null,
    val error: String? = null,
)

sealed interface ControlSendEvent {
    data class ConnectionChanged(val state: ControlConnectionState) : ControlSendEvent
    data class FrameInvalid(val error: String) : ControlSendEvent
    data class SendStarted(
        val frame: ByteArray,
        val operation: ControlOperation,
    ) : ControlSendEvent
    data object SendSucceeded : ControlSendEvent
    data class SendFailed(val error: String) : ControlSendEvent
}

fun canSend(
    connectionState: ControlConnectionState,
    frameValidation: Result<ByteArray>,
    sending: Boolean,
): ControlSendValidation = when {
    sending -> ControlSendValidation.Busy
    connectionState != ControlConnectionState.Ready -> ControlSendValidation.NotConnected
    frameValidation.isFailure -> ControlSendValidation.InvalidFrame
    else -> ControlSendValidation.Allowed
}

fun reduceSendState(
    state: ControlSendState,
    event: ControlSendEvent,
): ControlSendState = when (event) {
    is ControlSendEvent.ConnectionChanged -> when (event.state) {
        ControlConnectionState.Disconnected -> state.copy(
            status = ControlSendStatus.NotConnected,
            error = null,
        )
        ControlConnectionState.Connecting -> state.copy(status = ControlSendStatus.NotConnected)
        ControlConnectionState.Ready -> state.copy(
            status = ControlSendStatus.Ready,
            error = null,
        )
    }
    is ControlSendEvent.FrameInvalid -> state.copy(
        status = ControlSendStatus.InvalidFrame,
        frame = null,
        operation = null,
        error = event.error,
    )
    is ControlSendEvent.SendStarted -> state.copy(
        status = ControlSendStatus.Sending,
        frame = event.frame,
        operation = event.operation,
        error = null,
    )
    ControlSendEvent.SendSucceeded -> state.copy(
        status = ControlSendStatus.Sent,
        error = null,
    )
    is ControlSendEvent.SendFailed -> state.copy(
        status = ControlSendStatus.Failed,
        error = event.error,
    )
}

fun visibleSendMessage(state: ControlSendState): ControlSendMessageKey = when (state.status) {
    ControlSendStatus.NotConnected -> ControlSendMessageKey.NotConnected
    ControlSendStatus.Ready -> ControlSendMessageKey.Ready
    ControlSendStatus.InvalidFrame -> ControlSendMessageKey.InvalidFrame
    ControlSendStatus.Sending -> ControlSendMessageKey.Sending
    ControlSendStatus.Sent -> ControlSendMessageKey.Sent
    ControlSendStatus.Failed -> ControlSendMessageKey.Failed
}
