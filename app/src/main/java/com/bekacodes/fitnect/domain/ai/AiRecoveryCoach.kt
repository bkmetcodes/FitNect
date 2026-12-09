package com.bekacodes.fitnect.domain.ai

import com.bekacodes.fitnect.ui.WorkoutExerciseUiModel

open class AiRecoveryCoach {

    open fun generatePlan(prompt: String, readinessScore: Int): AdaptedWorkoutPlan {
        val lower = prompt.lowercase()
        val durationMin = Regex("""(\d{2})\s*(?:min|m\b)""")
            .find(lower)
            ?.groupValues?.get(1)
            ?.toIntOrNull()
            ?.coerceIn(10, 90) ?: 30

        return when {
            lower.contains("back") || lower.contains("spine") -> AdaptedWorkoutPlan(
                title = "AI Coach · Lower-Back Safe Hypertrophy (${durationMin}m)",
                exercises = listOf(
                    WorkoutExerciseUiModel("ex_lb_1", "Incline DB Press", "3x10 @ RPE 8", 60),
                    WorkoutExerciseUiModel("ex_lb_2", "Chest-Supported DB Row", "3x12 @ RPE 8", 60),
                    WorkoutExerciseUiModel("ex_lb_3", "Seated DB Shoulder Press", "3x10 @ RPE 7.5", 75),
                    WorkoutExerciseUiModel("ex_lb_4", "Bulgarian Split Squat", "3x10 / leg @ RPE 8", 90)
                ),
                readinessHeadline = if (readinessScore >= 80) "Prime · Zero Axial Load" else "Moderate · Spine-Spared",
                coachSummary = "Swapped out barbell hinges for chest-supported & unilateral movements (${durationMin}m)."
            )

            lower.contains("hiit") || lower.contains("sprint") || lower.contains("interval") -> AdaptedWorkoutPlan(
                title = "AI Coach · VO2 Max Intervals (${durationMin}m)",
                exercises = listOf(
                    WorkoutExerciseUiModel("ex_hiit_1", "Zone 2 Ramp Warm-Up", "6 min @ 125-135 BPM", 30),
                    WorkoutExerciseUiModel("ex_hiit_2", "4x4m Threshold Intervals", "4 rounds @ 88% Max HR", 180),
                    WorkoutExerciseUiModel("ex_hiit_3", "30s All-Out Finisher", "4 rounds @ Zone 5", 90),
                    WorkoutExerciseUiModel("ex_hiit_4", "Parasympathetic Cooldown", "5 min nasal breathing", 0)
                ),
                readinessHeadline = "Cleared for Zone 4-5 Peak",
                coachSummary = "Built a ${durationMin}m interval block targeting Zone 4 threshold and HRV recovery."
            )

            lower.contains("recovery") || lower.contains("zone 2") || lower.contains("easy") || lower.contains("mobility") -> AdaptedWorkoutPlan(
                title = "AI Coach · Zone 2 Aerobic Flush (${durationMin}m)",
                exercises = listOf(
                    WorkoutExerciseUiModel("ex_z2_1", "Thoracic & Hip Mobility", "8 min controlled flow", 15),
                    WorkoutExerciseUiModel("ex_z2_2", "Steady Zone 2 Cardio", "${(durationMin - 12).coerceAtLeast(10)}m @ 118-130 BPM", 30),
                    WorkoutExerciseUiModel("ex_z2_3", "Box Breathing Down-Reg", "4 min (4-4-4-4 cadence)", 0)
                ),
                readinessHeadline = "Active Recovery Focus",
                coachSummary = "Capped intensity at Zone 2 (<70% Max HR) to accelerate overnight HRV rebound."
            )

            lower.contains("shoulder") -> AdaptedWorkoutPlan(
                title = "AI Coach · Shoulder-Safe Lower & Core (${durationMin}m)",
                exercises = listOf(
                    WorkoutExerciseUiModel("ex_sh_1", "Goblet Box Squat", "4x10 @ RPE 8", 75),
                    WorkoutExerciseUiModel("ex_sh_2", "Single-Leg RDL", "3x10 / leg @ RPE 7.5", 60),
                    WorkoutExerciseUiModel("ex_sh_3", "Weighted Glute Bridge", "3x12 @ RPE 8", 60),
                    WorkoutExerciseUiModel("ex_sh_4", "Dead-Bug Core Bracing", "3x12 slow tempo", 45)
                ),
                readinessHeadline = "Joint-Protected Strength",
                coachSummary = "Eliminated overhead pressing and loaded shoulder extension for ${durationMin}m."
            )

            else -> AdaptedWorkoutPlan(
                title = "AI Coach · Full-Body Metabolic Strength (${durationMin}m)",
                exercises = listOf(
                    WorkoutExerciseUiModel("ex_fb_1", "Dumbbell Front Squat", "3x10 @ RPE 8", 75),
                    WorkoutExerciseUiModel("ex_fb_2", "Flat DB Bench Press", "3x10 @ RPE 8", 60),
                    WorkoutExerciseUiModel("ex_fb_3", "One-Arm DB Row", "3x12 / side @ RPE 8", 60),
                    WorkoutExerciseUiModel("ex_fb_4", "Kettlebell Swing Finisher", "3x15 @ Zone 4", 60)
                ),
                readinessHeadline = "Prime for Threshold",
                coachSummary = "Generated a balanced ${durationMin}m strength block tuned to your $readinessScore% readiness."
            )
        }
    }
}