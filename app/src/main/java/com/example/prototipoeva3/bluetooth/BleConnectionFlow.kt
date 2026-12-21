package com.example.prototipoeva3.bluetooth

import java.util.UUID

private const val DEFAULT_SCAN_DURATION_MILLIS = 60_000L

const val DEFAULT_RETRYING_SCAN_DURATION_MILLIS = 5_000L

const val ARDUINO_SERVICE_UUID = "19b10000-e8f2-537e-4f6c-d104768a1214"
const val ARDUINO_COMMAND_CHARACTERISTIC_UUID = "19b10001-e8f2-537e-4f6c-d104768a1214"
const val ARDUINO_NOTIFY_CHARACTERISTIC_UUID = "19b10002-e8f2-537e-4f6c-d104768a1214"
const val MAX_AUTOMATIC_SCAN_ATTEMPTS = 3

const val ARDUINO_NAME_SYSTEM = "ALARMA_DISTANCIA"

/** Datos independientes de Android para un periférico BLE encontrado. */
data class FoundBleDevice(
    val address: String,
    val name: String?,
)

// Estados de condición previos a realizar un Escaneo
sealed interface BleScanValidation {
    data object Ready : BleScanValidation
    data object InvalidUuid : BleScanValidation
    data object MissingPermissions : BleScanValidation
    data object BluetoothUnavailable : BleScanValidation
}

// Estados de búsqueda de dispositivo (Arduino)
enum class BleScanStatus {
    Idle,
    Scanning,
    DeviceFound,
    NoResults,
    Expired,
    Cancelled,
    PermissionDenied,
    BluetoothUnavailable,
    InvalidUuid,
    Error,
}

// Mensajes de Estados resultantes de búsqueda de dispositivo (Arduino)
enum class BleMessageKey {
    Idle,
    Searching,
    DeviceFound,
    NoResults,
    Expired,
    Cancelled,
    PermissionDenied,
    BluetoothUnavailable,
    InvalidUuid,
    Error,
}

data class BleScanState(
    val status: BleScanStatus = BleScanStatus.Idle,
    val serviceUuid: String? = null,
    val devices: List<FoundBleDevice> = emptyList(),
    val deadlineMillis: Long? = null,
)

sealed interface BleScanEvent {
    data class Started(val serviceUuid: String, val deadlineMillis: Long) : BleScanEvent
    data class DeviceReported(val device: FoundBleDevice) : BleScanEvent
    data object SearchCompleted : BleScanEvent
    data object SearchExpired : BleScanEvent
    data object SearchCancelled : BleScanEvent
    data object PermissionDenied : BleScanEvent
    data object BluetoothUnavailable : BleScanEvent
    data object SearchError : BleScanEvent
}

/** Normaliza un UUID de servicio sin acceder a Android ni a la interfaz. */
fun normalizeServiceUuid(input: String): Result<String> = runCatching {
    UUID.fromString(input.trim()).toString().lowercase()
}

/** Valida todas las condiciones necesarias antes de iniciar el escaneo BLE. */
fun canStartBleScan(
    permissionsGranted: Boolean,
    bluetoothAvailable: Boolean,
    serviceUuid: Result<String>,
): BleScanValidation = when {
    !permissionsGranted -> BleScanValidation.MissingPermissions
    !bluetoothAvailable -> BleScanValidation.BluetoothUnavailable
    serviceUuid.isFailure -> BleScanValidation.InvalidUuid
    else -> BleScanValidation.Ready
}

/** Devuelve el límite de una búsqueda, que por defecto es de un minuto. */
fun scanDeadline(
    startMillis: Long,
    durationMillis: Long = DEFAULT_SCAN_DURATION_MILLIS,
): Long = startMillis + durationMillis

fun hasScanExpired(nowMillis: Long, deadlineMillis: Long): Boolean =
    nowMillis >= deadlineMillis

/** Conserva un solo resultado por dirección BLE. */
fun addUniqueDevice(
    devices: List<FoundBleDevice>,
    device: FoundBleDevice,
): List<FoundBleDevice> = if (devices.any { it.address == device.address }) {
    devices
} else {
    devices + device
}

/** Reduce eventos del scanner a estados que la interfaz puede representar. */
fun reduceScanState(
    state: BleScanState,
    event: BleScanEvent,
): BleScanState = when (event) {
    is BleScanEvent.Started -> BleScanState(
        status = BleScanStatus.Scanning,
        serviceUuid = event.serviceUuid,
        deadlineMillis = event.deadlineMillis,
    )
    is BleScanEvent.DeviceReported -> state.copy(
        status = BleScanStatus.DeviceFound,
        devices = addUniqueDevice(state.devices, event.device),
    )
    BleScanEvent.SearchCompleted -> state.copy(
        status = if (state.devices.isEmpty()) BleScanStatus.NoResults else BleScanStatus.DeviceFound,
    )
    BleScanEvent.SearchExpired -> state.copy(status = BleScanStatus.Expired)
    BleScanEvent.SearchCancelled -> state.copy(status = BleScanStatus.Cancelled)
    BleScanEvent.PermissionDenied -> state.copy(status = BleScanStatus.PermissionDenied)
    BleScanEvent.BluetoothUnavailable -> state.copy(status = BleScanStatus.BluetoothUnavailable)
    BleScanEvent.SearchError -> state.copy(status = BleScanStatus.Error)
}

/** Envía mensajes de representación para cada estado de Escaneo. */
fun visibleConnectionMessage(state: BleScanState): BleMessageKey = when (state.status) {
    BleScanStatus.Idle -> BleMessageKey.Idle
    BleScanStatus.Scanning -> BleMessageKey.Searching
    BleScanStatus.DeviceFound -> BleMessageKey.DeviceFound
    BleScanStatus.NoResults -> BleMessageKey.NoResults
    BleScanStatus.Expired -> BleMessageKey.Expired
    BleScanStatus.Cancelled -> BleMessageKey.Cancelled
    BleScanStatus.PermissionDenied -> BleMessageKey.PermissionDenied
    BleScanStatus.BluetoothUnavailable -> BleMessageKey.BluetoothUnavailable
    BleScanStatus.InvalidUuid -> BleMessageKey.InvalidUuid
    BleScanStatus.Error -> BleMessageKey.Error
}

/** Determina si la búsqueda automática del Arduino puede iniciar otro intento. */
fun shouldStartAutomaticScan(
    gattState: BleGattState,
    scanStatus: BleScanStatus,
    attempts: Int,
    arduinoFound: Boolean,
    knownDeviceAvailable: Boolean = false,
    reconnectAttempts: Int = 0,
): Boolean {
    if (gattState != BleGattState.Disconnected && gattState != BleGattState.Error) return false
    if (attempts >= MAX_AUTOMATIC_SCAN_ATTEMPTS || scanStatus == BleScanStatus.Scanning) return false
    if (knownDeviceAvailable && reconnectAttempts < MAX_RECONNECT_ATTEMPTS) return false
    return !arduinoFound
}

/** Una conexión GATT terminada o con fallo reinicia el ciclo de búsqueda automática. */
fun shouldResetAutomaticScanAttempts(gattState: BleGattState): Boolean =
    gattState == BleGattState.Disconnected || gattState == BleGattState.Error
