package com.example.prototipoeva3.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import java.util.UUID

enum class BleGattState {
    Disconnected,
    Connecting,
    Discovering,
    Ready,
    Error,
}

interface BleIoTListener {
    fun onStateChanged(state: BleGattState)
    fun onCharacteristicWrite(success: Boolean, status: Int)
    fun onError(message: String)
    fun onDataReceived(data: ByteArray) {}
}

/** Contrato GATT para conectar, descubrir la característica y escribir tramas BLE. */
interface BleIoT {
    val state: BleGattState

    fun connect(deviceAddress: String, listener: BleIoTListener): Boolean

    fun sendBytes(data: ByteArray): Boolean

    fun close()
}

/** Adaptador Android nativo para el enlace GATT del Arduino UNO R4 WiFi. */
class AndroidBleIoT(context: Context) : BleIoT {
    private val appContext = context.applicationContext
    private val bluetoothManager =
        appContext.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private var gatt: BluetoothGatt? = null
    private var writeCharacteristic: BluetoothGattCharacteristic? = null
    private var listener: BleIoTListener? = null
    private var _state = BleGattState.Disconnected
    private var isWriting = false

    override val state: BleGattState
        get() = _state

    @SuppressLint("MissingPermission")
    override fun connect(deviceAddress: String, listener: BleIoTListener): Boolean {
        close()
        this.listener = listener

        if (!hasConnectPermission()) {
            publishError("Falta el permiso Bluetooth para conectar con el Arduino.")
            return false
        }

        val adapter = bluetoothManager.adapter
        if (adapter == null || !adapter.isEnabled) {
            publishError("Bluetooth no está disponible o está desactivado.")
            return false
        }

        val device = try {
            adapter.getRemoteDevice(deviceAddress)
        } catch (_: IllegalArgumentException) {
            publishError("La dirección del dispositivo Arduino no es válida.")
            return false
        }

        publishState(BleGattState.Connecting)
        gatt = device.connectGatt(
            appContext,
            false,
            gattCallback,
            BluetoothDevice.TRANSPORT_LE,
        )
        if (gatt == null) {
            publishError("No fue posible iniciar la conexión GATT.")
            return false
        }
        return true
    }

    @SuppressLint("MissingPermission")
    override fun sendBytes(data: ByteArray): Boolean {
        val activeGatt = gatt
        val characteristic = writeCharacteristic
        if (_state != BleGattState.Ready || activeGatt == null || characteristic == null) {
            publishError("El Arduino aún no está listo para recibir datos.")
            return false
        }
        if (data.isEmpty()) {
            publishError("No se puede enviar una trama vacía.")
            return false
        }
        if (isWriting) {
            publishError("Ya hay un envío en proceso.")
            return false
        }
        val writeType = if ((characteristic.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0 &&
            (characteristic.properties and BluetoothGattCharacteristic.PROPERTY_WRITE) == 0
        ) {
            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        } else {
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        }

        isWriting = true
        val acceptedByGatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activeGatt.writeCharacteristic(
                characteristic,
                data,
                writeType,
            ) == BluetoothStatusCodes.SUCCESS
        } else {
            @Suppress("DEPRECATION")
            run {
                characteristic.value = data
                characteristic.writeType = writeType
                activeGatt.writeCharacteristic(characteristic)
            }
        }

        if (!acceptedByGatt) {
            isWriting = false
            listener?.onCharacteristicWrite(false, BluetoothGatt.GATT_FAILURE)
            publishError("Bluetooth rechazó el inicio del envío.")
        } else if (writeType == BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE) {
            isWriting = false
            listener?.onCharacteristicWrite(true, BluetoothGatt.GATT_SUCCESS)
        }
        return acceptedByGatt
    }

    @SuppressLint("MissingPermission")
    override fun close() {
        isWriting = false
        writeCharacteristic = null
        gatt?.disconnect()
        gatt?.close()
        gatt = null
        if (_state != BleGattState.Disconnected) {
            publishState(BleGattState.Disconnected)
        }
    }

    @SuppressLint("MissingPermission")
    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(
            gatt: BluetoothGatt,
            status: Int,
            newState: Int,
        ) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                isWriting = false
                publishError("La conexión GATT terminó con código $status.")
                closeGatt(gatt)
                return
            }

            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    publishState(BleGattState.Discovering)
                    if (!gatt.discoverServices()) {
                        publishError("No fue posible descubrir los servicios del Arduino.")
                        closeGatt(gatt)
                    }
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    isWriting = false
                    writeCharacteristic = null
                    closeGatt(gatt)
                    publishState(BleGattState.Disconnected)
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                publishError("El descubrimiento de servicios falló con código $status.")
                closeGatt(gatt)
                return
            }

            val service = gatt.getService(UUID.fromString(ARDUINO_SERVICE_UUID))
            val writeChar = service?.getCharacteristic(
                UUID.fromString(ARDUINO_COMMAND_CHARACTERISTIC_UUID),
            )
            val notifyChar = service?.getCharacteristic(
                UUID.fromString(ARDUINO_NOTIFY_CHARACTERISTIC_UUID),
            ) ?: writeChar

            if (service == null || writeChar == null || !canWrite(writeChar)) {
                publishError("No se encontró una característica de escritura compatible.")
                closeGatt(gatt)
                return
            }

            writeCharacteristic = writeChar

            if (notifyChar != null && canNotify(notifyChar)) {
                enableNotifications(gatt, notifyChar)
            }

            publishState(BleGattState.Ready)
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            isWriting = false
            val success = status == BluetoothGatt.GATT_SUCCESS
            listener?.onCharacteristicWrite(success, status)
            if (!success) {
                listener?.onError("El Arduino rechazó la escritura BLE con código $status.")
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
        ) {
            listener?.onDataReceived(value)
        }

        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
        ) {
            val bytes = characteristic.value ?: return
            listener?.onDataReceived(bytes)
        }
    }

    @Suppress("DEPRECATION")
    private fun extractValue(characteristic: BluetoothGattCharacteristic): ByteArray? =
        characteristic.value

    private fun canNotify(characteristic: BluetoothGattCharacteristic): Boolean =
        characteristic.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0 ||
            characteristic.properties and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0

    @SuppressLint("MissingPermission")
    private fun enableNotifications(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
    ) {
        gatt.setCharacteristicNotification(characteristic, true)
        val cccdUuid = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        val descriptor = characteristic.getDescriptor(cccdUuid)
            ?: characteristic.descriptors?.firstOrNull()
        if (descriptor != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
            } else {
                @Suppress("DEPRECATION")
                descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                @Suppress("DEPRECATION")
                gatt.writeDescriptor(descriptor)
            }
        }
    }

    private fun canWrite(characteristic: BluetoothGattCharacteristic): Boolean =
        characteristic.properties and BluetoothGattCharacteristic.PROPERTY_WRITE != 0 ||
            characteristic.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0

    private fun hasConnectPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED

    private fun publishState(state: BleGattState) {
        _state = state
        listener?.onStateChanged(state)
    }

    private fun publishError(message: String) {
        _state = BleGattState.Error
        listener?.onError(message)
        listener?.onStateChanged(BleGattState.Error)
    }

    @SuppressLint("MissingPermission")
    private fun closeGatt(activeGatt: BluetoothGatt) {
        if (gatt === activeGatt) {
            gatt = null
            writeCharacteristic = null
            activeGatt.close()
        }
    }
}
