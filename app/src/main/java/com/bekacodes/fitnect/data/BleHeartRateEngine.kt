package com.bekacodes.fitnect.data

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds

open class BleHeartRateEngine {

    /**
     * Decodes a Bluetooth SIG GATT Heart Rate Measurement characteristic (UUID 0x2A37) payload.
     * Spec:
     * - Bit 0 (0x01): Heart Rate Value Format (0 = UINT8, 1 = UINT16 little-endian)
     * - Bits 1-2 (0x06): Sensor Contact Status
     * - Bit 3 (0x08): Energy Expended Status (+2 bytes if set)
     * - Bit 4 (0x10): RR-Interval Present (UINT16 in 1/1024 sec units)
     */
    fun decodeHeartRatePacket(
        packet: ByteArray,
        batteryPercent: Int = 84
    ): BleHeartRateReading {
        require(packet.size >= 2) { "GATT 0x2A37 packet must be at least 2 bytes" }

        val flags = packet[0].toInt() and 0xFF
        val isUint16Format = (flags and 0x01) != 0
        val contactDetected = (flags and 0x06) == 0x06
        val hasEnergyExpended = (flags and 0x08) != 0
        val hasRrInterval = (flags and 0x10) != 0

        var offset = 1
        val bpm = if (isUint16Format && packet.size >= 3) {
            val low = packet[offset].toInt() and 0xFF
            val high = packet[offset + 1].toInt() and 0xFF
            offset += 2
            (high shl 8) or low
        } else {
            val value = packet[offset].toInt() and 0xFF
            offset += 1
            value
        }

        if (hasEnergyExpended && packet.size >= offset + 2) {
            offset += 2
        }

        val rrIntervalMs = if (hasRrInterval && packet.size >= offset + 2) {
            val rrLow = packet[offset].toInt() and 0xFF
            val rrHigh = packet[offset + 1].toInt() and 0xFF
            val raw1024Units = (rrHigh shl 8) or rrLow
            ((raw1024Units * 1000.0) / 1024.0).roundToInt()
        } else {
            (60_000.0 / bpm.coerceAtLeast(40)).roundToInt()
        }

        val hex = packet.joinToString(" ") { "%02X".format(it) }
        return BleHeartRateReading(
            bpm = bpm,
            rrIntervalMs = rrIntervalMs,
            sensorContactDetected = contactDetected,
            batteryPercent = batteryPercent,
            rawPacketHex = hex
        )
    }

    /**
     * Emits 1 Hz simulated Polar H10 GATT 0x2A37 packets routed through [decodeHeartRatePacket].
     * Responds dynamically to active vs. paused workout states.
     */
    open fun observeHeartRateStream(
        isConnectedProvider: () -> Boolean,
        isPausedProvider: () -> Boolean
    ): Flow<BleHeartRateReading> = flow {
        var tick = 0
        var battery = 84

        while (true) {
            if (isConnectedProvider()) {
                val paused = isPausedProvider()
                val baseHr = if (paused) 108.0 else 142.0
                val swing = if (paused) 4.0 else 16.0
                val hr = (baseHr + sin(tick * 0.14) * swing + sin(tick * 0.37) * 3.0)
                    .roundToInt()
                    .coerceIn(68, 178)

                // Convert HR to RR interval in 1/1024s units with slight HRV jitter
                val rrMs = (60_000.0 / hr) + sin(tick * 0.9) * 14.0
                val rrUnits1024 = ((rrMs * 1024.0) / 1000.0).roundToInt().coerceIn(300, 1500)

                // Build authentic 4-byte GATT 0x2A37 payload:
                // Flags = 0x16 (8-bit HR | Sensor Contact Supported & Detected | RR-Interval Present)
                val packet = byteArrayOf(
                    0x16.toByte(),
                    (hr and 0xFF).toByte(),
                    (rrUnits1024 and 0xFF).toByte(),
                    ((rrUnits1024 ushr 8) and 0xFF).toByte()
                )

                if (tick > 0 && tick % 120 == 0 && battery > 12) {
                    battery -= 1
                }

                emit(decodeHeartRatePacket(packet, batteryPercent = battery))
                tick++
            }
            delay(1000L.milliseconds)
        }
    }
}