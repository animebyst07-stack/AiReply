package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val PremiumDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    secondary = NeonBlueLight,
    tertiary = GlowingCyan,
    background = SlateBlack,
    surface = DeepDarkSurface,
    surfaceVariant = CardSurfaceDark,
    outline = BorderOutlineDark,
    onPrimary = TextWhite,
    onSecondary = SlateBlack,
    onBackground = TextWhite,
    onSurface = TextWhite,
    onSurfaceVariant = TextWhite,
    error = SystemRed
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force Dark mode as requested
    dynamicColor: Boolean = false, // Disable dynamic colors to keep premium theme
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = PremiumDarkColorScheme,
        typography = Typography,
        content = content
    )
}

