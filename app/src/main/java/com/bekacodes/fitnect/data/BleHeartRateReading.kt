package com.bekacodes.fitnect.data

data class BleHeartRateReading(
    val bpm: Int,
    val rrIntervalMs: Int,
    val sensorContactDetected: Boolean,
    val batteryPercent: Int,
    val rawPacketHex: String
)