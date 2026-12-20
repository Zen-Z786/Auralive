package com.auralive.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AuraDarkColorScheme = darkColorScheme(
    primary = AuraPink,
    onPrimary = AuraTextPrimary,
    secondary = AuraPurple,
    onSecondary = AuraTextPrimary,
    tertiary = AuraOrange,
    background = AuraBgDeep,
    onBackground = AuraTextPrimary,
    surface = AuraBgSurface,
    onSurface = AuraTextPrimary,
    surfaceVariant = AuraBgElevated,
    onSurfaceVariant = AuraTextSecondary,
    error = AuraError,
    onError = AuraTextPrimary
)

@Composable
fun AuraLiveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AuraDarkColorScheme,
        typography = AuraTypography,
        content = content
    )
}
