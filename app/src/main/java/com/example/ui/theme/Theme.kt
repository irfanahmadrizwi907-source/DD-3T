package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Dd3tDarkColorScheme = darkColorScheme(
    primary = BossCyanMid,
    onPrimary = Color.White,
    primaryContainer = BossCyanDeep,
    onPrimaryContainer = BossCyanBright,
    secondary = ReadoutCyan,
    onSecondary = PanelDeep,
    secondaryContainer = StudioSurfaceElevated,
    onSecondaryContainer = CreditSilver,
    tertiary = LedOnCore,
    onTertiary = Color.White,
    background = StudioBgEdge,
    onBackground = PanelLabelWhite,
    surface = StudioSurface,
    onSurface = PanelLabelWhite,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = CreditSilver,
    outline = StudioBorder,
    error = ErrorCoral,
    onError = PanelDeep,
)

@Composable
fun Dd3tTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Dd3tDarkColorScheme,
        typography = Dd3tTypography,
        content = content,
    )
}
