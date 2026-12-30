package com.krishna.assistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val KrishnaScheme = darkColorScheme(
    primary = Cyan,
    onPrimary = Color(0xFF001318),
    primaryContainer = CyanDim,
    onPrimaryContainer = Cyan,
    secondary = Violet,
    onSecondary = Color.White,
    background = Bg,
    onBackground = TextPrimary,
    surface = BgElevated,
    onSurface = TextPrimary,
    surfaceVariant = BgCard,
    onSurfaceVariant = TextSecondary,
    error = Danger,
    onError = Color.White
)

@Composable
fun KrishnaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KrishnaScheme,
        content = content
    )
}
