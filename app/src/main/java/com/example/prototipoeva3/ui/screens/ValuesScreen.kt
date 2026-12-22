package com.example.prototipoeva3.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.prototipoeva3.R
import com.example.prototipoeva3.auth.ConnectivityState
import com.example.prototipoeva3.bluetooth.ARDUINO_SERVICE_UUID
import com.example.prototipoeva3.bluetooth.DEFAULT_RETRYING_SCAN_DURATION_MILLIS
import com.example.prototipoeva3.bluetooth.BleGattState
import com.example.prototipoeva3.bluetooth.BleIoT
import com.example.prototipoeva3.bluetooth.BleIoTListener
import com.example.prototipoeva3.bluetooth.BleScanner
import com.example.prototipoeva3.bluetooth.BleMessageKey
import com.example.prototipoeva3.bluetooth.BleScanState
import com.example.prototipoeva3.bluetooth.BleScanStatus
import com.example.prototipoeva3.bluetooth.ControlConnectionState
import com.example.prototipoeva3.bluetooth.ControlOperation
import com.example.prototipoeva3.bluetooth.ControlProtocolError
import com.example.prototipoeva3.bluetooth.ControlSendEvent
import com.example.prototipoeva3.bluetooth.ControlSendState
import com.example.prototipoeva3.bluetooth.ControlSendStatus
import com.example.prototipoeva3.bluetooth.canStartBleScan
import com.example.prototipoeva3.bluetooth.buildControlFrameFromHex
import com.example.prototipoeva3.bluetooth.buildSecureControlFrame
import com.example.prototipoeva3.bluetooth.parseHexByte
import com.example.prototipoeva3.bluetooth.canSend
import com.example.prototipoeva3.bluetooth.frameToHex
import com.example.prototipoeva3.bluetooth.normalizeServiceUuid
import com.example.prototipoeva3.bluetooth.operationForHex
import com.example.prototipoeva3.bluetooth.reduceSendState
import com.example.prototipoeva3.bluetooth.reduceScanState
import com.example.prototipoeva3.bluetooth.ARDUINO_NAME_SYSTEM
import com.example.prototipoeva3.bluetooth.MAX_AUTOMATIC_SCAN_ATTEMPTS
import com.example.prototipoeva3.bluetooth.shouldResetAutomaticScanAttempts
import com.example.prototipoeva3.bluetooth.shouldStartAutomaticScan
import com.example.prototipoeva3.bluetooth.MAX_RECONNECT_ATTEMPTS
import com.example.prototipoeva3.bluetooth.nextReconnectDelay
import com.example.prototipoeva3.bluetooth.reduceReconnectState
import com.example.prototipoeva3.bluetooth.shouldRetryConnection
import com.example.prototipoeva3.bluetooth.ReconnectState
import com.example.prototipoeva3.bluetooth.ReconnectStatus
import com.example.prototipoeva3.parking.FirebaseParkingRepository
import com.example.prototipoeva3.parking.ParkingRepository
import com.example.prototipoeva3.storage.PendingDataStore
import com.example.prototipoeva3.storage.PendingSyncCoordinator
import com.example.prototipoeva3.storage.EncryptedArduinoIdentityStore
import com.example.prototipoeva3.storage.DistanceSample
import com.example.prototipoeva3.storage.PendingRecord
import com.example.prototipoeva3.storage.createStableRecordId
import com.example.prototipoeva3.storage.detectSuddenChange
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ValuesScreen(
    onBack: () -> Unit,
    bleScanner: BleScanner,
    bleIoT: BleIoT,
    modifier: Modifier = Modifier,
    parkingRepository: ParkingRepository = remember { FirebaseParkingRepository() },
    pendingDataStore: PendingDataStore,
    pendingSyncCoordinator: PendingSyncCoordinator,
    encryptedArduinoIdentityStore: EncryptedArduinoIdentityStore,
    connectivityState: ConnectivityState,
) {
    var distance by remember { mutableFloatStateOf(50f) } // 0 to 100 cm
    var isTracking by remember { mutableStateOf(false) }
    var selectedSensorLocation by remember { mutableStateOf("Frontal") }
    var parkingNote by remember { mutableStateOf("") }
    var saveStatusMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var serviceUuid by rememberSaveable { mutableStateOf(ARDUINO_SERVICE_UUID) }
    var bleScanState by remember { mutableStateOf(BleScanState()) }
    var selectedDevice by remember { mutableStateOf<com.example.prototipoeva3.bluetooth.FoundBleDevice?>(null) }
    var gattState by remember { mutableStateOf(BleGattState.Disconnected) }
    var scanAttempt by rememberSaveable { mutableIntStateOf(0) }
    var knownArduinoDevice by remember { mutableStateOf<com.example.prototipoeva3.bluetooth.FoundBleDevice?>(null) }
    var reconnectAttempt by rememberSaveable { mutableIntStateOf(0) }
    var reconnectState by remember { mutableStateOf(ReconnectState()) }
    var pendingCount by remember { mutableIntStateOf(0) }
    var sendState by remember { mutableStateOf(ControlSendState()) }
    var commandInput by rememberSaveable { mutableStateOf("10") }
    var valueInput by rememberSaveable { mutableStateOf("01") }
    var sequenceCounter by rememberSaveable { mutableIntStateOf(1) }
    var lastReceivedFrameHex by remember { mutableStateOf<String?>(null) }
    var ackStatusMessage by remember { mutableStateOf<String?>(null) }
    var hasReceivedAckForCurrentCommand by remember { mutableStateOf(false) }

    // Tracking states for abrupt distance reduction detection (< 1 second)
    var dragStartDistance by remember { mutableFloatStateOf(50f) }
    var dragStartTimeMs by remember { mutableLongStateOf(0L) }
    var suddenChangeTriggeredForCurrentDrag by remember { mutableStateOf(false) }
    var sensorSequence by rememberSaveable { mutableIntStateOf(0) }

    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    LaunchedEffect(encryptedArduinoIdentityStore) {
        encryptedArduinoIdentityStore.loadAddress()?.let { address ->
            knownArduinoDevice = com.example.prototipoeva3.bluetooth.FoundBleDevice(
                address = address,
                name = ARDUINO_NAME_SYSTEM,
            )
        }
    }

    LaunchedEffect(pendingDataStore) {
        pendingDataStore.records.collect { records -> pendingCount = records.count { !it.synchronized } }
    }

    LaunchedEffect(connectivityState, pendingSyncCoordinator) {
        if (connectivityState == ConnectivityState.Connected) {
            val result = pendingSyncCoordinator.synchronize()
            if (result.synchronizedCount > 0) {
                saveStatusMessage = "Sincronizados ${result.synchronizedCount} registros pendientes."
            }
        }
    }

    val isRedActive = distance <= 10f
    val isYellowActive = distance > 10f && distance <= 50f
    val isGreenActive = distance > 50f

    val redColor by animateColorAsState(
        if (isRedActive) Color(0xFFE53935) else Color(0xFF5C1D1D),
        label = "red",
    )
    val yellowColor by animateColorAsState(
        if (isYellowActive) Color(0xFFFFB300) else Color(0xFF5C4A1D),
        label = "yellow",
    )
    val greenColor by animateColorAsState(
        if (isGreenActive) Color(0xFF43A047) else Color(0xFF1D5C20),
        label = "green",
    )

    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF42A5F5),
            Color(0xFF1E88E5),
            Color(0xFF0D47A1),
        ),
    )

    val defaultSavedSuccessPattern = stringResource(R.string.saved_firestore_success, "")
    val defaultSavedSuddenChangePattern = stringResource(R.string.saved_sudden_change_success, "")
    val pendingStoredMessage = stringResource(R.string.pending_record_stored)
    val pendingSyncErrorMessage = stringResource(R.string.pending_sync_error)

    val connectionState = when (gattState) {
        BleGattState.Ready -> ControlConnectionState.Ready
        BleGattState.Connecting,
        BleGattState.Discovering -> ControlConnectionState.Connecting
        BleGattState.Disconnected,
        BleGattState.Error -> ControlConnectionState.Disconnected
    }
    val frameValidation = remember(commandInput, valueInput) {
        buildControlFrameFromHex(commandInput, valueInput)
    }
    val frameValidationMessage = stringResource(
        protocolErrorResource(frameValidation.exceptionOrNull()),
    )
    val framePreview = frameValidation.getOrNull()?.let(::frameToHex)
    val sendMessage = when (sendState.status) {
        ControlSendStatus.NotConnected -> stringResource(R.string.control_send_not_connected)
        ControlSendStatus.Ready -> null
        ControlSendStatus.InvalidFrame -> stringResource(
            protocolErrorResource(frameValidation.exceptionOrNull()),
        )
        ControlSendStatus.Sending -> stringResource(R.string.control_send_progress)
        ControlSendStatus.Sent -> stringResource(
            R.string.control_send_success,
            operationLabel(sendState.operation),
        )
        ControlSendStatus.Failed -> stringResource(
            R.string.control_send_error,
            sendState.error ?: "error desconocido",
        )
    }

    val queuePendingRecord: (PendingRecord) -> Unit = { record ->
        coroutineScope.launch {
            val inserted = pendingDataStore.enqueue(record)
            if (!inserted) return@launch

            if (connectivityState == ConnectivityState.Connected) {
                val result = pendingSyncCoordinator.synchronize()
                saveStatusMessage = if (result.failedId == null) {
                    defaultSavedSuccessPattern.format(record.id)
                } else {
                    pendingSyncErrorMessage
                }
            } else {
                saveStatusMessage = pendingStoredMessage
            }
        }
    }

    val handleDistanceUpdate: (Float) -> Unit = { rawTarget ->
        // Si la lectura supera 55 cm (espacio libre), fijar a 100 cm (Zona Segura) para evitar ruido de fondo
        val clampedTarget = if (rawTarget > 55f) 100f else rawTarget.coerceIn(0f, 100f)
        val rawDistance = clampedTarget
        // Filtro suavizado de media móvil ponderada para eliminar rebotes y ruido del sensor
        val newDistance = if (Math.abs(distance - rawDistance) > 30f) {
            rawDistance
        } else {
            (distance * 0.6f + rawDistance * 0.4f)
        }
        val now = System.currentTimeMillis()
        val sequence = sensorSequence++
        if (!isTracking) {
            isTracking = true
            dragStartDistance = distance
            dragStartTimeMs = now
            suddenChangeTriggeredForCurrentDrag = false
        }

        val dropCm = dragStartDistance - newDistance
        val timeDelta = now - dragStartTimeMs

        // Check for sudden abrupt distance reduction (< 1 second and drop >= 20 cm)
        val suddenChange = detectSuddenChange(
            previous = DistanceSample(dragStartDistance.toInt(), dragStartTimeMs),
            current = DistanceSample(newDistance.toInt(), now),
        )
        if (!suddenChangeTriggeredForCurrentDrag && suddenChange != null) {
            suddenChangeTriggeredForCurrentDrag = true
            queuePendingRecord(
                PendingRecord(
                    id = createStableRecordId("arduino", now, sequence * 2),
                    recordType = "CAMBIO_BRUSCO",
                    distanceCm = newDistance.toInt(),
                    initialDistanceCm = suddenChange.initialDistanceCm,
                    finalDistanceCm = suddenChange.finalDistanceCm,
                    variationCm = suddenChange.variationCm,
                    timeDeltaMs = suddenChange.timeDeltaMs,
                    sensorLocation = selectedSensorLocation,
                    note = parkingNote,
                    capturedAtMs = now,
                ),
            )
        } else if (newDistance > distance) {
            dragStartDistance = newDistance
            dragStartTimeMs = now
            suddenChangeTriggeredForCurrentDrag = false
        }

        val previousDistance = distance
        distance = newDistance

        // Cada notificación válida se persiste primero en la cola local. La sincronización
        // posterior puede ocurrir de inmediato o cuando ConnectivityMonitor vuelva a Connected.
        queuePendingRecord(
            PendingRecord(
                id = createStableRecordId("arduino", now, sequence * 2 + 1),
                recordType = "APARCAMIENTO",
                distanceCm = newDistance.toInt(),
                sensorLocation = selectedSensorLocation,
                note = parkingNote,
                capturedAtMs = now,
            ),
        )
    }

    val bleListener = remember(bleIoT) {
        object : BleIoTListener {
            override fun onStateChanged(state: BleGattState) {
                gattState = state
                reconnectState = reduceReconnectState(reconnectState, state)
                if (state == BleGattState.Ready) {
                    knownArduinoDevice = selectedDevice
                    reconnectAttempt = 0
                    selectedDevice?.let { device ->
                        coroutineScope.launch {
                            encryptedArduinoIdentityStore.saveAddress(device.address)
                        }
                    }
                }
                if (shouldResetAutomaticScanAttempts(state)) {
                    if (knownArduinoDevice == null) {
                        scanAttempt = 0
                        selectedDevice = null
                        bleScanState = BleScanState()
                    }
                } else {
                    bleScanner.stopScan()
                }
                sendState = reduceSendState(
                    sendState,
                    ControlSendEvent.ConnectionChanged(
                        when (state) {
                            BleGattState.Ready -> ControlConnectionState.Ready
                            BleGattState.Connecting,
                            BleGattState.Discovering -> ControlConnectionState.Connecting
                            BleGattState.Disconnected,
                            BleGattState.Error -> ControlConnectionState.Disconnected
                        },
                    ),
                )
            }

            override fun onCharacteristicWrite(success: Boolean, status: Int) {
                sendState = reduceSendState(
                    sendState,
                    if (success) {
                        ControlSendEvent.SendSucceeded
                    } else {
                        ControlSendEvent.SendFailed("código Bluetooth $status")
                    },
                )
            }

            override fun onError(message: String) {
                gattState = BleGattState.Error
                sendState = reduceSendState(sendState, ControlSendEvent.SendFailed(message))
            }

            override fun onDataReceived(data: ByteArray) {
                val hex = com.example.prototipoeva3.bluetooth.frameToHex(data)
                lastReceivedFrameHex = hex

                val ackParsed = com.example.prototipoeva3.bluetooth.parseIncomingAckFrame(data)
                if (ackParsed.isSuccess) {
                    val ackResult = ackParsed.getOrThrow()
                    ackStatusMessage = if (ackResult.isSuccess) {
                        "✅ Comando 0x${"%02X".format(ackResult.command)} ejecutado en Arduino (ACK Recibido)"
                    } else {
                        "⚠️ Arduino rechazó el comando 0x${"%02X".format(ackResult.command)} (ACK Error)"
                    }
                    hasReceivedAckForCurrentCommand = true
                    return
                }

                val parsed = com.example.prototipoeva3.bluetooth.parseIncomingSensorFrame(data)
                parsed.getOrNull()?.let { sensorValue ->
                    handleDistanceUpdate(sensorValue.toFloat())
                }
            }
        }
    }

    val arduinoDevice = bleScanState.devices.firstOrNull { device ->
        device.name.equals(ARDUINO_NAME_SYSTEM, ignoreCase = true)
    }

    LaunchedEffect(gattState, knownArduinoDevice?.address, reconnectAttempt) {
        val device = knownArduinoDevice ?: return@LaunchedEffect
        if (!shouldRetryConnection(gattState, reconnectAttempt, hasKnownDevice = true)) {
            return@LaunchedEffect
        }

        val nextAttempt = reconnectAttempt + 1
        reconnectState = reconnectState.copy(
            status = ReconnectStatus.Waiting,
            attempt = nextAttempt,
            reason = "Conexión BLE perdida",
        )
        delay(nextReconnectDelay(nextAttempt))
        if (gattState != BleGattState.Disconnected && gattState != BleGattState.Error) {
            return@LaunchedEffect
        }
        reconnectAttempt = nextAttempt
        reconnectState = reconnectState.copy(status = ReconnectStatus.Connecting)
        selectedDevice = device
        if (!bleIoT.connect(device.address, bleListener)) {
            gattState = BleGattState.Error
        }
    }

    LaunchedEffect(gattState, bleScanState.status, scanAttempt, serviceUuid, arduinoDevice?.address) {
        if (!shouldStartAutomaticScan(
                gattState = gattState,
                scanStatus = bleScanState.status,
                attempts = scanAttempt,
                arduinoFound = arduinoDevice != null,
                knownDeviceAvailable = knownArduinoDevice != null,
                reconnectAttempts = reconnectAttempt,
            )
        ) {
            return@LaunchedEffect
        }

        if (scanAttempt > 0) {
            delay(DEFAULT_RETRYING_SCAN_DURATION_MILLIS)
        }

        if (!shouldStartAutomaticScan(
                gattState = gattState,
                scanStatus = bleScanState.status,
                attempts = scanAttempt,
                arduinoFound = arduinoDevice != null,
                knownDeviceAvailable = knownArduinoDevice != null,
                reconnectAttempts = reconnectAttempt,
            )
        ) {
            return@LaunchedEffect
        }

        val uuidResult = normalizeServiceUuid(serviceUuid)
        when (
            val validation = canStartBleScan(
                permissionsGranted = bleScanner.hasRequiredPermissions(),
                bluetoothAvailable = bleScanner.isBluetoothAvailable(),
                serviceUuid = uuidResult,
            )
        ) {
            com.example.prototipoeva3.bluetooth.BleScanValidation.Ready -> {
                if (bleScanner.startScan(serviceUuid) { event ->
                        bleScanState = reduceScanState(bleScanState, event)
                    }
                ) {
                    scanAttempt++
                }
            }

            com.example.prototipoeva3.bluetooth.BleScanValidation.InvalidUuid ->
                bleScanState = bleScanState.copy(status = BleScanStatus.InvalidUuid)

            com.example.prototipoeva3.bluetooth.BleScanValidation.MissingPermissions ->
                bleScanState = bleScanState.copy(status = BleScanStatus.PermissionDenied)

            com.example.prototipoeva3.bluetooth.BleScanValidation.BluetoothUnavailable ->
                bleScanState = bleScanState.copy(status = BleScanStatus.BluetoothUnavailable)
        }
    }

    LaunchedEffect(arduinoDevice?.address, gattState) {
        if (arduinoDevice == null || gattState != BleGattState.Disconnected) return@LaunchedEffect

        selectedDevice = arduinoDevice
        bleScanner.stopScan()
        if (!bleIoT.connect(arduinoDevice.address, bleListener)) {
            gattState = BleGattState.Error
        }
    }

    val bleMessage = when (com.example.prototipoeva3.bluetooth.visibleConnectionMessage(bleScanState)) {
        BleMessageKey.Idle -> null
        BleMessageKey.Searching -> stringResource(R.string.ble_searching_status)
        BleMessageKey.DeviceFound -> stringResource(R.string.ble_found_status)
        BleMessageKey.NoResults -> stringResource(R.string.ble_no_results_status)
        BleMessageKey.Expired -> stringResource(R.string.ble_expired_status)
        BleMessageKey.Cancelled -> stringResource(R.string.ble_cancelled_status)
        BleMessageKey.PermissionDenied -> stringResource(R.string.ble_permissions_status)
        BleMessageKey.BluetoothUnavailable -> stringResource(R.string.ble_unavailable_status)
        BleMessageKey.InvalidUuid -> stringResource(R.string.ble_invalid_uuid_status)
        BleMessageKey.Error -> stringResource(R.string.ble_error_status)
    }
    val reconnectMessage = when (reconnectState.status) {
        ReconnectStatus.Waiting,
        ReconnectStatus.Connecting -> stringResource(
            R.string.ble_reconnecting_status,
            reconnectState.attempt,
            MAX_RECONNECT_ATTEMPTS,
            reconnectState.reason ?: "conexión perdida",
        )
        else -> null
    }

    DisposableEffect(bleScanner, bleIoT) {
        onDispose {
            bleScanner.stopScan()
            bleIoT.close()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .padding(16.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top section: Back button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onBack,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                ) {
                    Text(
                        stringResource(R.string.back_to_configuration),
                        color = Color(0xFF0D47A1),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Center content: Title & Traffic light
                Text(
                    text = stringResource(R.string.values_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                )

            // 1. SECCIÓN ARRIBA: Semáforo y Medición de Distancia
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF1E1E1E),
                shadowElevation = 8.dp,
                modifier = Modifier.padding(4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(redColor),
                    )
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(yellowColor),
                    )
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(greenColor),
                    )
                }
            }

            // Lectura de Distancia en vivo
            Text(
                text = stringResource(R.string.distance_format, distance.toInt()),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )

            if (gattState == BleGattState.Ready) {
                Text(
                    text = "📡 Transmisión en vivo desde el sensor Arduino",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFC8E6C9),
                )
                if (lastReceivedFrameHex != null) {
                    Text(
                        text = "Trama BLE recibida: $lastReceivedFrameHex",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFFFF59D),
                    )
                }
            }

            // Banner de Estado de Monitoreo
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        isSaving -> Color(0xFF1565C0)
                        isTracking -> Color(0xFFFF8F00)
                        saveStatusMessage != null -> Color(0xFF2E7D32)
                        else -> Color(0x33FFFFFF)
                    },
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = when {
                            isSaving -> stringResource(R.string.saving_firestore_status)
                            isTracking -> stringResource(
                                R.string.tracking_active_status,
                                distance.toInt(),
                            )
                            saveStatusMessage != null -> saveStatusMessage!!
                            else -> "Monitoreo en vivo activo"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
            }

            // 2. SECCIÓN ABAJO: Botones de Control BLE
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.control_panel_title),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0D47A1),
                    )

                    val sendFrameAction: (String, String) -> Unit = { cmd, valStr ->
                        commandInput = cmd
                        valueInput = valStr
                        val c = parseHexByte(cmd).getOrNull() ?: 0x10
                        val v = parseHexByte(valStr).getOrNull() ?: 0x01
                        val currentSeq = sequenceCounter
                        sequenceCounter = (sequenceCounter + 1) % 256
                        val secureFrameRes = buildSecureControlFrame(c, v, currentSeq)
                        val op = operationForHex(cmd, valStr)
                        val validation = canSend(
                            connectionState = connectionState,
                            frameValidation = secureFrameRes,
                            sending = sendState.status == ControlSendStatus.Sending,
                        )
                        if (validation == com.example.prototipoeva3.bluetooth.ControlSendValidation.Allowed &&
                            op != null
                        ) {
                            val frame = secureFrameRes.getOrThrow()
                            sendState = reduceSendState(
                                sendState,
                                ControlSendEvent.SendStarted(frame, op),
                            )
                            ackStatusMessage = "Esperando confirmación (ACK) del Arduino..."
                            hasReceivedAckForCurrentCommand = false

                            if (!bleIoT.sendBytes(frame)) {
                                sendState = reduceSendState(
                                    sendState,
                                    ControlSendEvent.SendFailed("Bluetooth no aceptó el envío"),
                                )
                                ackStatusMessage = "No se pudo enviar el comando por Bluetooth."
                            } else {
                                coroutineScope.launch {
                                    delay(2500L)
                                    if (!hasReceivedAckForCurrentCommand) {
                                        ackStatusMessage = "⚠️ Alerta: El Arduino no respondió a la instrucción (ACK Timeout)"
                                    }
                                }
                            }
                        } else {
                            sendState = when (validation) {
                                com.example.prototipoeva3.bluetooth.ControlSendValidation.NotConnected ->
                                    reduceSendState(
                                        sendState,
                                        ControlSendEvent.ConnectionChanged(ControlConnectionState.Disconnected),
                                    )
                                com.example.prototipoeva3.bluetooth.ControlSendValidation.InvalidFrame ->
                                    reduceSendState(
                                        sendState,
                                        ControlSendEvent.FrameInvalid(
                                            frameValidationMessage,
                                        ),
                                    )
                                com.example.prototipoeva3.bluetooth.ControlSendValidation.Busy -> sendState
                                com.example.prototipoeva3.bluetooth.ControlSendValidation.Allowed -> sendState
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.control_presets_title),
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF0D47A1),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { sendFrameAction("10", "01") },
                            enabled = gattState == BleGattState.Ready &&
                                sendState.status != ControlSendStatus.Sending,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.control_preset_power_on))
                        }
                        Button(
                            onClick = { sendFrameAction("10", "02") },
                            enabled = gattState == BleGattState.Ready &&
                                sendState.status != ControlSendStatus.Sending,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.control_preset_power_off))
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { sendFrameAction("11", "01") },
                            enabled = gattState == BleGattState.Ready &&
                                sendState.status != ControlSendStatus.Sending,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.control_preset_blink))
                        }
                        Button(
                            onClick = { sendFrameAction("11", "02") },
                            enabled = gattState == BleGattState.Ready &&
                                sendState.status != ControlSendStatus.Sending,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.control_preset_buzzer))
                        }
                    }
                    if (sendMessage != null) {
                        Text(
                            text = sendMessage,
                            color = if (sendState.status == ControlSendStatus.Sent) {
                                Color(0xFF2E7D32)
                            } else {
                                Color(0xFF0D47A1)
                            },
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (ackStatusMessage != null) {
                        Text(
                            text = ackStatusMessage!!,
                            color = if (ackStatusMessage!!.contains("✅")) {
                                Color(0xFF2E7D32)
                            } else {
                                Color(0xFFC62828)
                            },
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            // 3. SECCIÓN MÁS ABAJO: Conexión Automática BLE
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.ble_connection_section_title),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0D47A1),
                    )
                    if (bleMessage != null) {
                        Text(
                            text = bleMessage,
                            color = if (bleScanState.status == BleScanStatus.DeviceFound || gattState == BleGattState.Ready) {
                                Color(0xFF2E7D32)
                            } else {
                                Color(0xFF0D47A1)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (reconnectMessage != null) {
                        Text(
                            text = reconnectMessage,
                            color = Color(0xFF0D47A1),
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    if (pendingCount > 0) {
                        Text(
                            text = stringResource(R.string.pending_records_status, pendingCount),
                            color = Color(0xFF8A4B00),
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    bleScanState.devices.forEach { device ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.ble_device_format,
                                    device.name ?: "BLE",
                                    device.address,
                                ),
                                color = Color.DarkGray,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    if (selectedDevice != null) {
                        Text(
                            text = when (gattState) {
                                BleGattState.Disconnected -> stringResource(R.string.control_connection_not_connected)
                                BleGattState.Connecting -> stringResource(R.string.control_connection_connecting)
                                BleGattState.Discovering -> stringResource(R.string.control_connection_discovering)
                                BleGattState.Ready -> stringResource(R.string.control_connection_ready)
                                BleGattState.Error -> stringResource(R.string.control_connection_error)
                            },
                            color = if (gattState == BleGattState.Ready) {
                                Color(0xFF2E7D32)
                            } else {
                                Color(0xFF0D47A1)
                            },
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (gattState != BleGattState.Disconnected) {
                        Button(
                            onClick = {
                                knownArduinoDevice = null
                                reconnectAttempt = MAX_RECONNECT_ATTEMPTS
                                reconnectState = ReconnectState()
                                bleIoT.close()
                                gattState = BleGattState.Disconnected
                                sendState = reduceSendState(
                                    sendState,
                                    ControlSendEvent.ConnectionChanged(ControlConnectionState.Disconnected),
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.control_disconnect_action))
                        }
                    }
                }
            }

            // 4. SECCIÓN CONTACTO DE SEGURIDAD (VINCULACIÓN CIFRADA AES-256)
        }
    }
}

@Composable
private fun operationLabel(operation: ControlOperation?): String = when (operation) {
    ControlOperation.PowerOn -> stringResource(R.string.control_operation_power_on)
    ControlOperation.PowerOff -> stringResource(R.string.control_operation_power_off)
    ControlOperation.BlinkLeds -> stringResource(R.string.control_operation_blink)
    ControlOperation.Buzzer -> stringResource(R.string.control_operation_buzzer)
    null -> "operación desconocida"
}

private fun protocolErrorResource(error: Throwable?): Int = when {
    error is com.example.prototipoeva3.bluetooth.ControlProtocolException &&
        error.error == ControlProtocolError.UnsupportedCommand -> R.string.control_unsupported_command
    error is com.example.prototipoeva3.bluetooth.ControlProtocolException &&
        error.error == ControlProtocolError.UnsupportedValue -> R.string.control_unsupported_value
    error is com.example.prototipoeva3.bluetooth.ControlProtocolException &&
        error.error == ControlProtocolError.InvalidByteRange -> R.string.control_invalid_byte
    else -> R.string.control_invalid_hex
}
