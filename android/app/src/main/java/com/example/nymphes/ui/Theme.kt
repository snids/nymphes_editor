package com.example.nymphes.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Deep blue ground, blue panels, pink for the mod matrix.
val Bg = Color(0xFF0B1730)          // the window
val Panel = Color(0xFF13274F)       // a section
val Field = Color(0xFF1C3566)       // cells, buttons at rest
val Edge = Color(0xFF2C4A80)        // borders
val Text = Color(0xFFE8ECF6)
val Dim = Color(0xFF8C9BBB)         // secondary text
val Blue = Color(0xFF4D8DFF)        // titles, values, the selection
val Pink = Color(0xFFECBFEB)        // mod matrix amounts
val Go = Color(0xFF4E8A5A)          // connected, save
val Danger = Color(0xFFB85454)      // overwrite
val Warn = Color(0xFFE08A3C)        // unsaved changes

@Composable
fun NymphesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Blue, onPrimary = Bg,
            secondary = Pink, onSecondary = Bg,
            background = Bg, onBackground = Text,
            surface = Panel, onSurface = Text,
            surfaceVariant = Field, onSurfaceVariant = Dim,
            outline = Edge, error = Danger,
        ),
        content = content,
    )
}
