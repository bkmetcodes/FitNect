package com.bekacodes.fitnect.domain.ai

import com.bekacodes.fitnect.ui.WorkoutExerciseUiModel

data class AdaptedWorkoutPlan(
    val title: String,
    val exercises: List<WorkoutExerciseUiModel>,
    val readinessHeadline: String,
    val coachSummary: String
)