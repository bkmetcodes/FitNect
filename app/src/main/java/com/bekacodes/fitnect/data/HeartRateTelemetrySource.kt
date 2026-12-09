package com.bekacodes.fitnect.data

import kotlinx.coroutines.flow.Flow

interface HeartRateTelemetrySource {
    fun observeHeartRateStream(
        isConnectedProvider: () -> Boolean,
        isPausedProvider: () -> Boolean
    ): Flow<BleHeartRateReading>
}
