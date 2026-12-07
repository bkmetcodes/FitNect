package com.bekacodes.fitnect.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable


@Composable
fun FitNectTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Emerald,
            secondary = Cyan,
            tertiary = Indigo,
            error = Coral,
            background = Obsidian,
            surface = CardBg,
            outline = Border,
            onBackground = TextPri,
            onSurface = TextPri
        ),
        content = content
    )
}