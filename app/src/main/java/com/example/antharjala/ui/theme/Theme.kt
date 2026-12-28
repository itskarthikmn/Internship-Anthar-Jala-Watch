package com.example.antharjala.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AntharJalaColors = darkColorScheme(
    primary = IndigoLight,
    onPrimary = Night,
    primaryContainer = Indigo,
    onPrimaryContainer = TextMain,
    secondaryContainer = Indigo,
    onSecondaryContainer = TextMain,
    background = Night,
    onBackground = TextMain,
    surface = Night,
    onSurface = TextMain,
    surfaceVariant = NightCard,
    onSurfaceVariant = TextMuted,
    surfaceContainer = NightCard,
    outline = NightOutline,
    error = CriticalRed,
    onError = Night
)

/** The app is always dark, so it looks the same on every phone. */
@Composable
fun AntharJalaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AntharJalaColors, typography = Typography, content = content)
}
