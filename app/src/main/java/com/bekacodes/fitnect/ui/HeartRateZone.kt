package com.bekacodes.fitnect.ui

import androidx.compose.ui.graphics.Color

enum class HeartRateZone(
    val shortCode: String,
    val title: String,
    val accentColor: Color
) {
    ZONE_1("Z1", "RECOVERY", Color(0xFF64748B)),
    ZONE_2("Z2", "FAT BURN", Color(0xFF38BDF8)),
    ZONE_3("Z3", "AEROBIC", Color(0xFF10B981)),
    ZONE_4("Z4", "THRESHOLD", Color(0xFFF59E0B)),
    ZONE_5("Z5", "PEAK ANAEROBIC", Color(0xFFF43F5E));

    companion object {
        fun fromBpm(bpm: Int, maxHr: Int = 182): HeartRateZone {
            val pct = (bpm.toFloat() / maxHr.coerceAtLeast(100)) * 100f
            return when {
                pct < 60f -> ZONE_1
                pct < 70f -> ZONE_2
                pct < 80f -> ZONE_3
                pct < 90f -> ZONE_4
                else -> ZONE_5
            }
        }
    }
}