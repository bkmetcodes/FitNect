package com.bekacodes.fitnect.ui

import androidx.lifecycle.viewModelScope
import com.bekacodes.fitnect.data.BleHeartRateEngine
import com.bekacodes.fitnect.data.HealthConnectRepository
import com.bekacodes.fitnect.data.SimulatedBleHeartRateSource
import com.bekacodes.fitnect.data.local.FitNectDao
import com.bekacodes.fitnect.data.local.WorkoutSessionEntity
import com.bekacodes.fitnect.domain.ai.AiRecoveryCoach
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FitNectViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeDao: FakeFitNectDao
    private lateinit var bleEngine: BleHeartRateEngine
    private lateinit var aiCoach: AiRecoveryCoach

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeDao = FakeFitNectDao()
        bleEngine = BleHeartRateEngine()
        aiCoach = AiRecoveryCoach()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `BleHeartRateEngine decodes 8-bit GATT 0x2A37 packet with sensor contact and RR interval`() {
        // Flags 0x16 = UINT8 HR (bit0=0), Contact Supported & Detected (bits1-2=11), RR Present (bit4=1)
        // HR = 142 (0x8E), RR = 512 (0x0200 little-endian -> 512/1024s = 500ms)
        val packet = byteArrayOf(0x16, 0x8E.toByte(), 0x00, 0x02)

        val reading = bleEngine.decodeHeartRatePacket(packet, batteryPercent = 84)

        assertEquals(142, reading.bpm)
        assertTrue(reading.sensorContactDetected)
        assertEquals(500, reading.rrIntervalMs)
        assertEquals(84, reading.batteryPercent)
    }

    @Test
    fun `BleHeartRateEngine decodes 16-bit GATT 0x2A37 packet skipping Energy Expended bytes`() {
        // Flags 0x1F = UINT16 HR (bit0=1), Contact Detected (bits1-2=11), Energy Expended (bit3=1), RR Present (bit4=1)
        // HR = 260 (0x0104 LE -> 0x04, 0x01), Energy = 2 bytes (0x10, 0x00), RR = 1024 (0x0400 LE -> 1000ms)
        val packet = byteArrayOf(0x1F, 0x04, 0x01, 0x10, 0x00, 0x00, 0x04)

        val reading = bleEngine.decodeHeartRatePacket(packet)

        assertEquals(260, reading.bpm)
        assertTrue(reading.sensorContactDetected)
        assertEquals(1000, reading.rrIntervalMs)
    }

    @Test
    fun `HeartRateZone maps live BPM accurately against max heart rate`() {
        assertEquals(HeartRateZone.ZONE_1, HeartRateZone.fromBpm(bpm = 100, maxHr = 182))
        assertEquals(HeartRateZone.ZONE_2, HeartRateZone.fromBpm(bpm = 120, maxHr = 182))
        assertEquals(HeartRateZone.ZONE_3, HeartRateZone.fromBpm(bpm = 142, maxHr = 182))
        assertEquals(HeartRateZone.ZONE_4, HeartRateZone.fromBpm(bpm = 158, maxHr = 182))
        assertEquals(HeartRateZone.ZONE_5, HeartRateZone.fromBpm(bpm = 172, maxHr = 182))
    }

    @Test
    fun `AiRecoveryCoach adapts workout plan for HIIT and lower-back constraints`() {
        val hiitPlan = aiCoach.generatePlan("20 min HIIT sprint intervals", readinessScore = 88)
        assertTrue(hiitPlan.title.contains("VO2 Max Intervals (20m)"))
        assertEquals(4, hiitPlan.exercises.size)

        val backSafePlan =
            aiCoach.generatePlan("35 min dumbbell workout, lower back is sore", readinessScore = 82)
        assertTrue(backSafePlan.title.contains("Lower-Back Safe Hypertrophy (35m)"))
        assertTrue(backSafePlan.exercises.any { it.name.contains("Chest-Supported") })
    }

    @Test
    fun `ViewModel accumulates BLE workout ticks, freezes on pause, and persists on End and Sync`() =
        runTest(testDispatcher) {
            val simulatedTelemetry = SimulatedBleHeartRateSource(bleEngine)
            val hcRepo = HealthConnectRepository(null)
            val viewModel = FitNectViewModel(fakeDao, simulatedTelemetry, aiCoach, hcRepo)
            val initialElapsed = viewModel.uiState.value.elapsedSeconds

            // Tick 0 fires immediately on collection; advance 2 seconds for 2 more ticks
            runCurrent()
            advanceTimeBy(2_000L)
            runCurrent()

            val elapsedAfterActive = viewModel.uiState.value.elapsedSeconds
            assertEquals(initialElapsed + 3, elapsedAfterActive)

            // Pause service -> Elapsed time must stop incrementing while BLE ticks continue
            viewModel.onIntent(FitNectIntent.TogglePauseSession)
            runCurrent()
            advanceTimeBy(3_000L)
            runCurrent()

            assertTrue(viewModel.uiState.value.isSessionPaused)
            assertEquals(elapsedAfterActive, viewModel.uiState.value.elapsedSeconds)

            // End & Sync Health Connect -> Persists session to Room and resets active counters
            viewModel.onIntent(FitNectIntent.EndAndSyncWorkout)
            runCurrent()

            val postEndState = viewModel.uiState.value
            assertEquals(1, postEndState.completedSessionsCount)
            assertEquals(0, postEndState.elapsedSeconds)
            assertEquals(0, postEndState.activeCaloriesKcal)
            assertFalse(postEndState.isForegroundServiceActive)

            viewModel.viewModelScope.cancel()
        }
}

private class FakeFitNectDao : FitNectDao {
    private val sessionsFlow = MutableStateFlow<List<WorkoutSessionEntity>>(emptyList())

    override fun observeSyncedSessionsCount(): Flow<Int> =
        sessionsFlow.map { list -> list.count { it.syncedToHealthConnect } }

    override fun observeRecentSessions(): Flow<List<WorkoutSessionEntity>> = sessionsFlow

    override suspend fun insertSession(session: WorkoutSessionEntity) {
        sessionsFlow.value = listOf(session) + sessionsFlow.value
    }
}
