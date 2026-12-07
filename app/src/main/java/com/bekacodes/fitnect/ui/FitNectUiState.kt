package com.bekacodes.fitnect.ui

import androidx.compose.runtime.Immutable

@Immutable
data class FitNectUiState(
    // 1. BLE Hardware & Health Connect Header
    val sensorName: String = "Polar H10",
    val sensorBatteryPercent: Int = 84,
    val bleStatus: BleSensorStatus = BleSensorStatus.CONNECTED,
    val isHealthConnectSynced: Boolean = true,
    val lastSyncSummary: String? = null,

    // 2. Live Heart-Rate & ECG Telemetry
    val currentBpm: Int = 142,
    val maxHeartRate: Int = 182,
    val liveRrIntervalMs: Int = 422,
    val elapsedSeconds: Int = 24 * 60 + 18, // 24:18
    val activeCaloriesKcal: Int = 312,
    val isSessionPaused: Boolean = false,
    val isForegroundServiceActive: Boolean = true,

    // 3. Recovery & Readiness Biometrics
    val readinessScore: Int = 88,
    val readinessHeadline: String = "Prime for Threshold",
    val hrvMs: Int = 74,
    val hrvTrendLabel: String = "(+8%)",
    val restingHrBpm: Int = 51,
    val sleepDurationLabel: String = "7h 48m",

    // 4. AI Adaptive Coach & Active Workout Plan
    val workoutPlanTitle: String = "AI Coach · Lower-Back Safe Hypertrophy (30m)",
    val exercises: List<WorkoutExerciseUiModel> = listOf(
        WorkoutExerciseUiModel("ex_1", "Incline DB Press", "3x10 @ RPE 8", 60),
        WorkoutExerciseUiModel("ex_2", "Chest-Supported DB Row", "3x12 @ RPE 8", 60),
        WorkoutExerciseUiModel("ex_3", "Seated DB Shoulder Press", "3x10 @ RPE 7.5", 75),
        WorkoutExerciseUiModel("ex_4", "Bulgarian Split Squat", "3x10 / leg @ RPE 8", 90)
    ),
    val currentExerciseIndex: Int = 0,
    val completedSessionsCount: Int = 0,

    // 5. Bottom AI Coach Command Bar
    val commandInput: String = "30 min dumbbell session, lower back is sore",
    val statusBanner: String? = null
) {
    val activeZone: HeartRateZone
        get() = HeartRateZone.fromBpm(currentBpm, maxHeartRate)

    val maxHrPercent: Int
        get() = ((currentBpm.toFloat() / maxHeartRate.coerceAtLeast(100)) * 100).toInt().coerceIn(0, 100)

    val formattedElapsed: String
        get() {
            val mins = elapsedSeconds / 60
            val secs = elapsedSeconds % 60
            return "%02d:%02d".format(mins, secs)
        }

    val activeExercise: WorkoutExerciseUiModel
        get() = exercises.getOrElse(currentExerciseIndex) { exercises.first() }
}