package com.bekacodes.fitnect.ui

import androidx.compose.runtime.Immutable

@Immutable
data class WorkoutExerciseUiModel(
    val id: String,
    val name: String,
    val prescription: String,
    val restSeconds: Int,
    val isCompleted: Boolean = false
)