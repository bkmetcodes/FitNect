package com.bekacodes.fitnect.data

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import android.util.Log
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RealBleGattHeartRateSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val bleEngine: BleHeartRateEngine
) : HeartRateTelemetrySource {

    private val simulatedSource = SimulatedBleHeartRateSource(bleEngine)

    companion object {
        private const val TAG = "RealBleGattHRS"
        val HR_SERVICE_UUID: UUID = UUID.fromString("0000180D-0000-1000-8000-00805F9B34FB")
        val HR_CHARACTERISTIC_UUID: UUID = UUID.fromString("00002A37-0000-1000-8000-00805F9B34FB")
        val CCCD_DESCRIPTOR_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805F9B34FB")
    }

    override fun observeHeartRateStream(
        isConnectedProvider: () -> Boolean,
        isPausedProvider: () -> Boolean
    ): Flow<BleHeartRateReading> {
        if (!isBleHardwareAvailableAndPermitted()) {
            Log.w(TAG, "BLE hardware unavailable or permissions missing. Falling back to simulated Polar H10 stream.")
            return simulatedSource.observeHeartRateStream(isConnectedProvider, isPausedProvider)
        }

        return channelFlow {
            val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = bluetoothManager?.adapter

            if (adapter == null || !adapter.isEnabled) {
                Log.w(TAG, "Bluetooth adapter disabled. Falling back to simulated telemetry.")
                simulatedSource.observeHeartRateStream(isConnectedProvider, isPausedProvider).collect {
                    send(it)
                }
                return@channelFlow
            }

            var gatt: BluetoothGatt? = null
            var isGattConnected = false

            @SuppressLint("MissingPermission")
            val gattCallback = object : BluetoothGattCallback() {
                override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
                    if (newState == BluetoothProfile.STATE_CONNECTED) {
                        Log.i(TAG, "Connected to BLE GATT peripheral. Discovering services...")
                        isGattConnected = true
                        g.discoverServices()
                    } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                        Log.i(TAG, "Disconnected from BLE GATT peripheral.")
                        isGattConnected = false
                        g.close()
                    }
                }

                override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
                    if (status == BluetoothGatt.GATT_SUCCESS) {
                        val hrService = g.getService(HR_SERVICE_UUID)
                        val hrChar = hrService?.getCharacteristic(HR_CHARACTERISTIC_UUID)
                        if (hrChar != null) {
                            g.setCharacteristicNotification(hrChar, true)
                            val cccd = hrChar.getDescriptor(CCCD_DESCRIPTOR_UUID)
                            if (cccd != null) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    g.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                                } else {
                                    @Suppress("DEPRECATION")
                                    cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                                    @Suppress("DEPRECATION")
                                    g.writeDescriptor(cccd)
                                }
                                Log.i(TAG, "CCCD notification registered for 0x2A37 Heart Rate Measurement")
                            }
                        }
                    }
                }

                override fun onCharacteristicChanged(
                    g: BluetoothGatt,
                    characteristic: BluetoothGattCharacteristic,
                    value: ByteArray
                ) {
                    if (characteristic.uuid == HR_CHARACTERISTIC_UUID && isConnectedProvider()) {
                        val reading = bleEngine.decodeHeartRatePacket(value)
                        trySend(reading)
                    }
                }

                @Deprecated("Deprecated in API 33")
                override fun onCharacteristicChanged(
                    g: BluetoothGatt,
                    characteristic: BluetoothGattCharacteristic
                ) {
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU && characteristic.uuid == HR_CHARACTERISTIC_UUID && isConnectedProvider()) {
                        @Suppress("DEPRECATION")
                        val bytes = characteristic.value ?: return
                        val reading = bleEngine.decodeHeartRatePacket(bytes)
                        trySend(reading)
                    }
                }
            }

            val scanner = adapter.bluetoothLeScanner
            var isScanning = false

            @SuppressLint("MissingPermission")
            val scanCallback = object : ScanCallback() {
                override fun onScanResult(callbackType: Int, result: ScanResult?) {
                    val device = result?.device ?: return
                    if (isScanning && scanner != null) {
                        scanner.stopScan(this)
                        isScanning = false
                        Log.i(TAG, "Found Heart Rate peripheral: ${device.address}. Connecting GATT...")
                        gatt = device.connectGatt(context, false, gattCallback)
                    }
                }

                override fun onScanFailed(errorCode: Int) {
                    Log.e(TAG, "BLE scan failed with error code: $errorCode")
                }
            }

            try {
                if (scanner != null) {
                    val filter = ScanFilter.Builder()
                        .setServiceUuid(ParcelUuid(HR_SERVICE_UUID))
                        .build()
                    val settings = ScanSettings.Builder()
                        .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                        .build()
                    isScanning = true
                    scanner.startScan(listOf(filter), settings, scanCallback)
                    Log.i(TAG, "Started BLE GATT scan for 0x180D Heart Rate peripherals.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error initiating BLE scan", e)
            }

            val simJob = launch {
                simulatedSource.observeHeartRateStream(isConnectedProvider, isPausedProvider).collect { reading ->
                    if (!isGattConnected) {
                        send(reading)
                    }
                }
            }

            awaitClose {
                simJob.cancel()
                if (isScanning && scanner != null) {
                    try {
                        scanner.stopScan(scanCallback)
                    } catch (e: Exception) {
                        // ignore permission error on close
                    }
                }
                try {
                    gatt?.disconnect()
                    gatt?.close()
                } catch (e: Exception) {
                    // ignore
                }
            }
        }
    }

    private fun isBleHardwareAvailableAndPermitted(): Boolean {
        val hasBleFeature = context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
        if (!hasBleFeature) return false

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }
    }
}
