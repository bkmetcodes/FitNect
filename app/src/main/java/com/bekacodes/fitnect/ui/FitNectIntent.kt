package com.bekacodes.fitnect.ui

sealed interface FitNectIntent {
    data object ToggleBleSensorConnection : FitNectIntent
    data object SyncHealthConnectNow : FitNectIntent
    data object TogglePauseSession : FitNectIntent
    data object CompleteCurrentSet : FitNectIntent
    data object EndAndSyncWorkout : FitNectIntent
    data class UpdateCommandInput(val text: String) : FitNectIntent
    data object SubmitAiCoachPrompt : FitNectIntent
    data object DismissStatusBanner : FitNectIntent
}