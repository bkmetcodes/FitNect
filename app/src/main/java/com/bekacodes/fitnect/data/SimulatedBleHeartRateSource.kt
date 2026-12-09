package com.bekacodes.fitnect.data

import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SimulatedBleHeartRateSource @Inject constructor(
    private val bleEngine: BleHeartRateEngine
) : HeartRateTelemetrySource {

    override fun observeHeartRateStream(
        isConnectedProvider: () -> Boolean,
        isPausedProvider: () -> Boolean
    ): Flow<BleHeartRateReading> {
        return bleEngine.observeHeartRateStream(isConnectedProvider, isPausedProvider)
    }
}
