package com.vyra.browser.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Bg = Color(0xFF070B12)
val Surface = Color(0xFF0E1622)
val Card = Color(0xFF121C2B)
val Cyan = Color(0xFF38E1FF)
val Violet = Color(0xFF8B6CFF)
val TextMain = Color(0xFFE8F1FA)
val Muted = Color(0xFF8A9BB0)
val Danger = Color(0xFFFF6B6B)

private val scheme = darkColorScheme(
    primary = Cyan,
    onPrimary = Color(0xFF04121A),
    secondary = Violet,
    background = Bg,
    onBackground = TextMain,
    surface = Surface,
    onSurface = TextMain,
    surfaceVariant = Card,
    onSurfaceVariant = Muted
)

@Composable
fun VyraTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}
