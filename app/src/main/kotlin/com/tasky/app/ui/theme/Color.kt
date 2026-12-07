package com.tasky.app.ui.theme

import androidx.compose.ui.graphics.Color

// Fallback brand palette used on devices below Android 12 (no dynamic color).
val md_purple_primary = Color(0xFF6750A4)
val md_purple_onPrimary = Color(0xFFFFFFFF)
val md_purple_primaryContainer = Color(0xFFEADDFF)
val md_purple_onPrimaryContainer = Color(0xFF21005D)
val md_purple_secondary = Color(0xFF625B71)
val md_purple_secondaryContainer = Color(0xFFE8DEF8)
val md_purple_tertiary = Color(0xFF7D5260)
val md_purple_tertiaryContainer = Color(0xFFFFD8E4)

val md_dark_primary = Color(0xFFD0BCFF)
val md_dark_onPrimary = Color(0xFF381E72)
val md_dark_primaryContainer = Color(0xFF4F378B)
val md_dark_onPrimaryContainer = Color(0xFFEADDFF)
val md_dark_secondary = Color(0xFFCCC2DC)
val md_dark_secondaryContainer = Color(0xFF4A4458)
val md_dark_tertiary = Color(0xFFEFB8C8)
val md_dark_tertiaryContainer = Color(0xFF633B48)

// Semantic accents reused across the app (overdue, high priority, etc.).
val PriorityHigh = Color(0xFFB3261E)
val PriorityNormal = Color(0xFF6750A4)
val PriorityLow = Color(0xFF4A6363)

// A set of pleasant seed colors offered when creating a list.
val ListSeedColors = listOf(
    0xFF6750A4.toInt(), // purple
    0xFF386A20.toInt(), // green
    0xFF0061A4.toInt(), // blue
    0xFF8C4A00.toInt(), // orange
    0xFFB3261E.toInt(), // red
    0xFF006A6A.toInt(), // teal
    0xFF7D5260.toInt(), // mauve
    0xFF555900.toInt(), // olive
)
