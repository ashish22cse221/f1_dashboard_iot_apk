package com.apexdash.app.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

enum class BlePhase {
    DISCONNECTED, SCANNING, CONNECTING, DISCOVERING, READY, ERROR
}

data class ApexBleState(
    val phase: BlePhase = BlePhase.DISCONNECTED,
    val deviceName: String = "apexdash",
    val status: String = "Not connected",
    val lastCommand: String? = null,
)

class ApexBleManager(private val context: Context) {
    companion object {
        val SERVICE_UUID: UUID = UUID.fromString("6E400001-B5A3-F393-E0A9-E50E24DCCA9E")
        val PAGE_UUID: UUID = UUID.fromString("6E400002-B5A3-F393-E0A9-E50E24DCCA9E")
        val STATUS_UUID: UUID = UUID.fromString("6E400003-B5A3-F393-E0A9-E50E24DCCA9E")
        private val CLIENT_CONFIG_UUID =
            UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }

    private val manager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val adapter: BluetoothAdapter? get() = manager.adapter
    private val handler = Handler(Looper.getMainLooper())
    private var gatt: BluetoothGatt? = null
    private var pageCharacteristic: BluetoothGattCharacteristic? = null
    private var statusCharacteristic: BluetoothGattCharacteristic? = null

    private val _state = MutableStateFlow(ApexBleState())
    val state: StateFlow<ApexBleState> = _state.asStateFlow()

    fun hasPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) ==
                PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    fun startScan() {
        if (!hasPermissions()) {
            _state.value = ApexBleState(BlePhase.ERROR, status = "Bluetooth permission required")
            return
        }
        val bluetoothAdapter = adapter
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) {
            _state.value = ApexBleState(BlePhase.ERROR, status = "Turn on Bluetooth")
            return
        }
        disconnect()
        _state.value = ApexBleState(BlePhase.SCANNING, status = "Searching for apexdash…")
        bluetoothAdapter.bluetoothLeScanner?.startScan(scanCallback)
        handler.postDelayed({
            if (_state.value.phase == BlePhase.SCANNING) {
                bluetoothAdapter.bluetoothLeScanner?.stopScan(scanCallback)
                _state.value = ApexBleState(
                    BlePhase.ERROR,
                    status = "apexdash not found. Check that the ESP32 is powered."
                )
            }
        }, 12_000)
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        runCatching { adapter?.bluetoothLeScanner?.stopScan(scanCallback) }
        gatt?.disconnect()
        gatt?.close()
        gatt = null
        pageCharacteristic = null
        statusCharacteristic = null
        if (_state.value.phase != BlePhase.SCANNING) {
            _state.value = ApexBleState()
        }
    }

    @SuppressLint("MissingPermission")
    fun sendPage(page: String): Boolean {
        return sendPayload(page, page)
    }

    @SuppressLint("MissingPermission")
    fun sendPayload(payload: String, label: String): Boolean {
        val characteristic = pageCharacteristic ?: run {
            _state.value = _state.value.copy(status = "Connect apexdash first")
            return false
        }
        val bytes = payload.toByteArray(Charsets.UTF_8)
        val currentGatt = gatt ?: return false
        val started = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            currentGatt.writeCharacteristic(
                characteristic,
                bytes,
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            ) == android.bluetooth.BluetoothStatusCodes.SUCCESS
        } else {
            @Suppress("DEPRECATION")
            characteristic.value = bytes
            @Suppress("DEPRECATION")
            currentGatt.writeCharacteristic(characteristic)
        }
        if (started) {
            _state.value = _state.value.copy(
                status = "Sending ${label.replace('_', ' ')}…",
                lastCommand = label
            )
        }
        return started
    }

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val advertisedName = result.scanRecord?.deviceName
            val systemName = runCatching { result.device.name }.getOrNull()
            if (!advertisedName.equals("apexdash", ignoreCase = true) &&
                !systemName.equals("apexdash", ignoreCase = true)
            ) return

            adapter?.bluetoothLeScanner?.stopScan(this)
            if (result.device.bondState == android.bluetooth.BluetoothDevice.BOND_NONE) {
                result.device.createBond()
            }
            _state.value = ApexBleState(
                BlePhase.CONNECTING,
                status = "Pairing & connecting to apexdash…"
            )
            gatt = result.device.connectGatt(context, false, gattCallback)
        }

        override fun onScanFailed(errorCode: Int) {
            _state.value = ApexBleState(BlePhase.ERROR, status = "BLE scan failed ($errorCode)")
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(
            bluetoothGatt: BluetoothGatt,
            status: Int,
            newState: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS &&
                newState == BluetoothProfile.STATE_CONNECTED
            ) {
                gatt = bluetoothGatt
                _state.value = ApexBleState(
                    BlePhase.DISCOVERING,
                    status = "Connected. Loading dashboard service…"
                )
                bluetoothGatt.requestMtu(185)
                bluetoothGatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                pageCharacteristic = null
                statusCharacteristic = null
                bluetoothGatt.close()
                _state.value = ApexBleState(status = "apexdash disconnected")
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(bluetoothGatt: BluetoothGatt, status: Int) {
            val service: BluetoothGattService? = bluetoothGatt.getService(SERVICE_UUID)
            pageCharacteristic = service?.getCharacteristic(PAGE_UUID)
            statusCharacteristic = service?.getCharacteristic(STATUS_UUID)
            if (status != BluetoothGatt.GATT_SUCCESS || pageCharacteristic == null) {
                _state.value = ApexBleState(
                    BlePhase.ERROR,
                    status = "ApexDash BLE service was not found"
                )
                return
            }

            statusCharacteristic?.let { characteristic ->
                bluetoothGatt.setCharacteristicNotification(characteristic, true)
                characteristic.getDescriptor(CLIENT_CONFIG_UUID)?.let { descriptor ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        bluetoothGatt.writeDescriptor(
                            descriptor,
                            BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        @Suppress("DEPRECATION")
                        bluetoothGatt.writeDescriptor(descriptor)
                    }
                }
            }
            _state.value = ApexBleState(BlePhase.READY, status = "OLED link ready")
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            receiveStatus(value)
        }

        @Deprecated("Deprecated in Android 13")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            @Suppress("DEPRECATION")
            receiveStatus(characteristic.value ?: return)
        }
    }

    private fun receiveStatus(bytes: ByteArray) {
        val message = bytes.toString(Charsets.UTF_8)
        _state.value = _state.value.copy(
            phase = BlePhase.READY,
            status = message.replace(':', ' ').replaceFirstChar { it.uppercase() }
        )
    }
}
