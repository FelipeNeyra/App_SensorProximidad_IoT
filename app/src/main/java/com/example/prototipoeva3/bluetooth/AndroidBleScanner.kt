package com.example.prototipoeva3.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import androidx.core.content.ContextCompat
import java.util.UUID

interface BleScanner {
    fun isBleSupported(): Boolean
    fun isBluetoothAvailable(): Boolean
    fun hasRequiredPermissions(): Boolean
    fun startScan(serviceUuid: String, onEvent: (BleScanEvent) -> Unit): Boolean
    fun stopScan()
}

/** Adaptador Android del escaneo BLE; no solicita permisos ni contiene lógica de UI. */
class AndroidBleScanner(context: Context) : BleScanner {
    private val appContext = context.applicationContext
    private val bluetoothManager =
        appContext.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    private val mainHandler = Handler(Looper.getMainLooper())
    private var scanner: BluetoothLeScanner? = null
    private var scanCallback: ScanCallback? = null
    private var timeoutRunnable: Runnable? = null

    /** Comprobación de Listado de permisos. */
    override fun isBleSupported(): Boolean =
        appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)

    override fun isBluetoothAvailable(): Boolean = isBleSupported() && bluetoothAdapter?.isEnabled == true

    override fun hasRequiredPermissions(): Boolean {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        return permissions.all { permission ->
            ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    /** Inicia una búsqueda filtrada por UUID y la detiene como máximo al minuto. */
    @SuppressLint("MissingPermission")
    override fun startScan(
        serviceUuid: String,
        onEvent: (BleScanEvent) -> Unit,
    ): Boolean {
        if (scanCallback != null || !hasRequiredPermissions() || !isBluetoothAvailable()) {
            onEvent(
                if (!hasRequiredPermissions()) {
                    BleScanEvent.PermissionDenied
                } else {
                    BleScanEvent.BluetoothUnavailable
                },
            )
            return false
        }

        val normalizedUuid = normalizeServiceUuid(serviceUuid).getOrElse {
            onEvent(BleScanEvent.SearchError)
            return false
        }
        val bluetoothScanner = bluetoothAdapter?.bluetoothLeScanner ?: run {
            onEvent(BleScanEvent.BluetoothUnavailable)
            return false
        }

        val startMillis = System.currentTimeMillis()
        val deadlineMillis = scanDeadline(startMillis)
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val name = result.scanRecord?.deviceName
                onEvent(BleScanEvent.DeviceReported(FoundBleDevice(result.device.address, name)))
            }

            override fun onScanFailed(errorCode: Int) {
                stopScan()
                onEvent(BleScanEvent.SearchError)
            }
        }

        val filter = ScanFilter.Builder()
            .setServiceUuid(ParcelUuid(UUID.fromString(normalizedUuid)))
            .build()
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        scanner = bluetoothScanner
        scanCallback = callback
        onEvent(BleScanEvent.Started(normalizedUuid, deadlineMillis))
        bluetoothScanner.startScan(listOf(filter), settings, callback)

        val timeout = Runnable {
            stopScan()
            onEvent(BleScanEvent.SearchExpired)
        }
        timeoutRunnable = timeout
        mainHandler.postDelayed(timeout, deadlineMillis - startMillis)
        return true
    }

    @SuppressLint("MissingPermission")
    override fun stopScan() {
        timeoutRunnable?.let(mainHandler::removeCallbacks)
        timeoutRunnable = null
        val activeScanner = scanner
        val activeCallback = scanCallback
        if (activeScanner != null && activeCallback != null) {
            activeScanner.stopScan(activeCallback)
        }
        scanner = null
        scanCallback = null
    }
}
