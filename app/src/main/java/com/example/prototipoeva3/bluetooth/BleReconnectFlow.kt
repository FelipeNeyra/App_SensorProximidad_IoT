package com.example.prototipoeva3.bluetooth

const val MAX_RECONNECT_ATTEMPTS = 3

enum class ReconnectStatus {
    Idle,
    Waiting,
    Connecting,
    Connected,
    Exhausted,
}

data class ReconnectState(
    val status: ReconnectStatus = ReconnectStatus.Idle,
    val attempt: Int = 0,
    val reason: String? = null,
)

fun nextReconnectDelay(attempt: Int): Long = when (attempt.coerceAtLeast(1)) {
    1 -> 5_000L
    2 -> 10_000L
    else -> 20_000L
}

fun shouldRetryConnection(
    gattState: BleGattState,
    attempt: Int,
    hasKnownDevice: Boolean,
    maxAttempts: Int = MAX_RECONNECT_ATTEMPTS,
): Boolean = gattState != BleGattState.Ready &&
    hasKnownDevice &&
    attempt < maxAttempts

fun reduceReconnectState(
    state: ReconnectState,
    gattState: BleGattState,
    reason: String? = state.reason,
): ReconnectState = when (gattState) {
    BleGattState.Ready -> ReconnectState(ReconnectStatus.Connected, 0, null)
    BleGattState.Connecting,
    BleGattState.Discovering -> state.copy(status = ReconnectStatus.Connecting, reason = reason)
    BleGattState.Disconnected,
    BleGattState.Error -> state.copy(status = ReconnectStatus.Waiting, reason = reason)
}
