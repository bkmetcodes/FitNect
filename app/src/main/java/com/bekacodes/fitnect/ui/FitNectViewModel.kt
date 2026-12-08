package com.bekacodes.fitnect.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bekacodes.fitnect.data.BleHeartRateEngine
import com.bekacodes.fitnect.data.local.FitNectDao
import com.bekacodes.fitnect.data.local.WorkoutSessionEntity
import com.bekacodes.fitnect.domain.ai.AiRecoveryCoach
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class FitNectViewModel(
    private val dao: FitNectDao,
    private val bleEngine: BleHeartRateEngine = BleHeartRateEngine(),
    private val aiCoach: AiRecoveryCoach = AiRecoveryCoach()
) : ViewModel() {

    private val _uiState = MutableStateFlow(FitNectUiState())
    val uiState: StateFlow<FitNectUiState> = _uiState.asStateFlow()

    private var sessionBpmSum = 0L
    private var sessionBpmSamples = 0
    private var sessionPeakBpm = 142
    private var fractionalCalories = 312.0

    init {
        // 1. Observe Health Connect synced sessions count from Room SQLite
        viewModelScope.launch {
            dao.observeSyncedSessionsCount().collect { count ->
                _uiState.update { it.copy(completedSessionsCount = count) }
            }
        }

        // 2. Collect 1 Hz BLE GATT 0x180D Heart-Rate Measurement notifications
        viewModelScope.launch {
            bleEngine.observeHeartRateStream(
                isConnectedProvider = { _uiState.value.bleStatus == BleSensorStatus.CONNECTED },
                isPausedProvider = { _uiState.value.isSessionPaused }
            ).collect { reading ->
                _uiState.update { current ->
                    val paused = current.isSessionPaused
                    val nextElapsed = if (paused) current.elapsedSeconds else current.elapsedSeconds + 1

                    if (!paused) {
                        sessionBpmSum += reading.bpm
                        sessionBpmSamples++
                        if (reading.bpm > sessionPeakBpm) sessionPeakBpm = reading.bpm
                        // Approximate kcal/sec burn scaled to live heart rate
                        val kcalPerSecond = ((reading.bpm - 55).coerceAtLeast(10) * 0.0024)
                        fractionalCalories += kcalPerSecond
                    }

                    current.copy(
                        currentBpm = reading.bpm,
                        liveRrIntervalMs = reading.rrIntervalMs,
                        sensorBatteryPercent = reading.batteryPercent,
                        elapsedSeconds = nextElapsed,
                        activeCaloriesKcal = fractionalCalories.toInt()
                    )
                }
            }
        }
    }

    fun onIntent(intent: FitNectIntent) {
        when (intent) {
            is FitNectIntent.ToggleBleSensorConnection -> {
                _uiState.update { state ->
                    val nextStatus = if (state.bleStatus == BleSensorStatus.CONNECTED) {
                        BleSensorStatus.DISCONNECTED
                    } else {
                        BleSensorStatus.CONNECTED
                    }
                    state.copy(
                        bleStatus = nextStatus,
                        statusBanner = if (nextStatus == BleSensorStatus.CONNECTED) {
                            "Reconnected Polar H10 · GATT 0x180D / 0x2A37 Notify active"
                        } else {
                            "Disconnected BLE heart-rate strap · Tap pill to reconnect"
                        }
                    )
                }
            }

            is FitNectIntent.SyncHealthConnectNow -> {
                _uiState.update {
                    it.copy(
                        isHealthConnectSynced = true,
                        statusBanner = "Health Connect synchronized · HRV (${it.hrvMs} ms), RHR (${it.restingHrBpm} bpm), and ${it.completedSessionsCount} session(s) up to date"
                    )
                }
            }

            is FitNectIntent.TogglePauseSession -> {
                _uiState.update { state ->
                    val nextPaused = !state.isSessionPaused
                    state.copy(
                        isSessionPaused = nextPaused,
                        statusBanner = if (nextPaused) {
                            "⏸ Foreground workout service paused · Telemetry standby"
                        } else {
                            "▶ Resumed live BLE tracking & calorie accumulation"
                        }
                    )
                }
            }

            is FitNectIntent.CompleteCurrentSet -> {
                _uiState.update { state ->
                    val currentIdx = state.currentExerciseIndex
                    val completedName = state.activeExercise.name
                    val nextIdx = (currentIdx + 1) % state.exercises.size
                    val updatedList = state.exercises.mapIndexed { idx, ex ->
                        if (idx == currentIdx) ex.copy(isCompleted = true) else ex
                    }
                    state.copy(
                        exercises = updatedList,
                        currentExerciseIndex = nextIdx,
                        statusBanner = "✓ Logged $completedName · Next up: ${updatedList[nextIdx].name}"
                    )
                }
            }

            is FitNectIntent.EndAndSyncWorkout -> {
                persistAndSyncCurrentSession()
            }

            is FitNectIntent.UpdateCommandInput -> {
                _uiState.update { it.copy(commandInput = intent.text) }
            }

            is FitNectIntent.SubmitAiCoachPrompt -> {
                val prompt = _uiState.value.commandInput.trim()
                if (prompt.isEmpty()) return
                val adapted = aiCoach.generatePlan(prompt, _uiState.value.readinessScore)
                _uiState.update {
                    it.copy(
                        workoutPlanTitle = adapted.title,
                        exercises = adapted.exercises,
                        currentExerciseIndex = 0,
                        readinessHeadline = adapted.readinessHeadline,
                        statusBanner = adapted.coachSummary
                    )
                }
            }

            is FitNectIntent.DismissStatusBanner -> {
                _uiState.update { it.copy(statusBanner = null) }
            }
        }
    }

    private fun persistAndSyncCurrentSession() {
        val snapshot = _uiState.value
        val avgBpm = if (sessionBpmSamples > 0) {
            (sessionBpmSum / sessionBpmSamples).toInt()
        } else {
            snapshot.currentBpm
        }

        viewModelScope.launch {
            dao.insertSession(
                WorkoutSessionEntity(
                    id = "sess_${UUID.randomUUID().toString().take(8)}",
                    planTitle = snapshot.workoutPlanTitle,
                    durationSeconds = snapshot.elapsedSeconds,
                    avgBpm = avgBpm,
                    peakBpm = sessionPeakBpm,
                    caloriesKcal = snapshot.activeCaloriesKcal,
                    syncedToHealthConnect = true
                )
            )

            // Reset accumulators for next workout
            sessionBpmSum = 0L
            sessionBpmSamples = 0
            sessionPeakBpm = snapshot.currentBpm
            fractionalCalories = 0.0

            _uiState.update {
                it.copy(
                    elapsedSeconds = 0,
                    activeCaloriesKcal = 0,
                    isSessionPaused = true,
                    isForegroundServiceActive = false,
                    isHealthConnectSynced = true,
                    statusBanner = "✓ Exported ${snapshot.formattedElapsed} (${snapshot.activeCaloriesKcal} kcal, Avg $avgBpm BPM) to Room & Health Connect"
                )
            }
        }
    }

    companion object {
        fun provideFactory(dao: FitNectDao): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return FitNectViewModel(dao) as T
                }
            }
    }
}