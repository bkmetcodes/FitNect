package com.bekacodes.fitnect.data

import android.content.Context
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.units.Energy
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.ZoneOffset
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
open class HealthConnectRepository @Inject constructor(
    @ApplicationContext private val context: Context?
) {

    open suspend fun writeWorkoutSession(
        title: String,
        startTime: Instant,
        endTime: Instant,
        avgBpm: Int,
        caloriesKcal: Int
    ): Boolean {
        return try {
            val ctx = context ?: return false
            val sdkStatus = HealthConnectClient.getSdkStatus(ctx)
            if (sdkStatus != HealthConnectClient.SDK_AVAILABLE) {
                Log.w(TAG, "Health Connect provider not available on device (status=$sdkStatus). Graceful Room fallback enabled.")
                return false
            }

            val client = HealthConnectClient.getOrCreate(ctx)

            val sessionRecord = ExerciseSessionRecord(
                startTime = startTime,
                startZoneOffset = ZoneOffset.UTC,
                endTime = endTime,
                endZoneOffset = ZoneOffset.UTC,
                exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT,
                title = title
            )

            val heartRateRecord = HeartRateRecord(
                startTime = startTime,
                startZoneOffset = ZoneOffset.UTC,
                endTime = endTime,
                endZoneOffset = ZoneOffset.UTC,
                samples = listOf(
                    HeartRateRecord.Sample(
                        time = endTime,
                        beatsPerMinute = avgBpm.toLong()
                    )
                )
            )

            val caloriesRecord = TotalCaloriesBurnedRecord(
                startTime = startTime,
                startZoneOffset = ZoneOffset.UTC,
                endTime = endTime,
                endZoneOffset = ZoneOffset.UTC,
                energy = Energy.kilocalories(caloriesKcal.toDouble())
            )

            val records: List<Record> = listOf(
                sessionRecord as Record,
                heartRateRecord as Record,
                caloriesRecord as Record
            )
            client.insertRecords(records)
            Log.i(TAG, "Exported ExerciseSessionRecord, HeartRateRecord, TotalCaloriesBurnedRecord to Health Connect.")
            true
        } catch (t: Throwable) {
            Log.w(TAG, "Health Connect export skipped due to missing package/permissions. Using local Room fallback.", t)
            false
        }
    }

    companion object {
        private const val TAG = "HealthConnectRepo"
    }
}
