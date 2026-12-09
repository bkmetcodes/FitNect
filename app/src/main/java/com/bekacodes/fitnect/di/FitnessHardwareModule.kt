package com.bekacodes.fitnect.di

import android.content.Context
import com.bekacodes.fitnect.data.BleHeartRateEngine
import com.bekacodes.fitnect.data.HeartRateTelemetrySource
import com.bekacodes.fitnect.data.RealBleGattHeartRateSource
import com.bekacodes.fitnect.data.local.FitNectDao
import com.bekacodes.fitnect.data.local.FitNectDatabase
import com.bekacodes.fitnect.domain.ai.AiRecoveryCoach
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FitnessHardwareModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FitNectDatabase {
        return FitNectDatabase.getInstance(context)
    }

    @Provides
    @Singleton
    fun provideDao(database: FitNectDatabase): FitNectDao {
        return database.dao()
    }

    @Provides
    @Singleton
    fun provideBleHeartRateEngine(): BleHeartRateEngine {
        return BleHeartRateEngine()
    }

    @Provides
    @Singleton
    fun provideAiRecoveryCoach(): AiRecoveryCoach {
        return AiRecoveryCoach()
    }

    @Provides
    @Singleton
    fun provideHeartRateTelemetrySource(
        realBleSource: RealBleGattHeartRateSource
    ): HeartRateTelemetrySource {
        return realBleSource
    }
}
