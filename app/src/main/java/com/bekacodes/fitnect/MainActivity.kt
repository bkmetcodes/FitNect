package com.bekacodes.fitnect

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bekacodes.fitnect.data.local.FitNectDatabase
import com.bekacodes.fitnect.service.WorkoutForegroundService
import com.bekacodes.fitnect.ui.FitNectScreen
import com.bekacodes.fitnect.ui.FitNectViewModel
import com.bekacodes.fitnect.ui.theme.FitNectTheme

class MainActivity : ComponentActivity() {

    private val database by lazy { FitNectDatabase.getInstance(applicationContext) }
    private val viewModel: FitNectViewModel by viewModels {
        FitNectViewModel.provideFactory(database.dao())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FitNectTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                // Keep persistent Health ForegroundService notification synced with live BLE state
                LaunchedEffect(
                    uiState.isForegroundServiceActive,
                    uiState.isSessionPaused,
                    uiState.currentBpm,
                    uiState.formattedElapsed
                ) {
                    if (uiState.isForegroundServiceActive) {
                        WorkoutForegroundService.syncNotification(
                            context = applicationContext,
                            bpm = uiState.currentBpm,
                            zoneLabel = "${uiState.activeZone.shortCode} · ${uiState.activeZone.title}",
                            elapsed = uiState.formattedElapsed,
                            isPaused = uiState.isSessionPaused
                        )
                    } else {
                        WorkoutForegroundService.stop(applicationContext)
                    }
                }

                FitNectScreen(
                    uiState = uiState,
                    onIntent = viewModel::onIntent
                )
            }
        }
    }
}