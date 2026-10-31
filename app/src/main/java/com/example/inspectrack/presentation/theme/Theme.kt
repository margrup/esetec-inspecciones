package com.example.inspectrack.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = OnPrimaryWhite,
    primaryContainer = PrimaryBlueContainer,
    onPrimaryContainer = OnPrimaryBlueContainer,
    background = AppBackground,
    onBackground = OnBackgroundDark,
    surface = AppSurface,
    onSurface = OnSurfaceDark,
    surfaceVariant = AppBackground,
    onSurfaceVariant = OnSurfaceVariant,
    outline = OutlineGrey,
    error = StatusVencidoRed,
    onError = OnStatusVencidoWhite,
    errorContainer = StatusVencidoContainer,
    onErrorContainer = OnStatusVencidoContainer
)

@Composable
fun InspecTrackTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}
