package com.bekacodes.fitnect.ui

enum class BleSensorStatus(val label: String) {
    CONNECTED("BLE GATT 0x180D"),
    RECONNECTING("SCANNING 0x180D..."),
    DISCONNECTED("SENSOR PAUSED")
}