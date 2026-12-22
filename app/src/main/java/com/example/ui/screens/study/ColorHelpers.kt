package com.example.ui.screens.study

import androidx.compose.ui.graphics.Color

val SubjectColorPalette = listOf(
    "#15803D", // Fresh Green
    "#84CC16", // Lime
    "#0EA5E9", // Sky Blue
    "#F97316", // Orange
    "#8B5CF6", // Violet
    "#EC4899", // Rose
    "#14B8A6", // Teal
    "#EAB308", // Amber
)

fun parseHexColor(hex: String, fallback: Color = Color(0xFF15803D)): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}
