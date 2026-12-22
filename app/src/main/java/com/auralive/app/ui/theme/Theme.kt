package com.auralive.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.auralive.app.data.AppLanguage
import com.auralive.app.data.AppLanguageHolder
import com.auralive.app.data.AppThemeMode
import com.auralive.app.data.LocalAppLanguage

@Immutable
data class AuraColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val cardShadowElevation: Dp,
    val inputBackground: Color,
    val statContainerBackground: Color,
    val navBarBackground: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val onGradient: Color,
    val error: Color,
    val accentPurple: Color,
    val accentPink: Color,
    val accentOrange: Color,
    val accentCyan: Color,
    val accentGold: Color,
    val divider: Color,
    val orbAlphaScale: Float,
    val logoInnerSurface: Color,
    val googleBadgeBackground: Color,
    val googleBadgeText: Color
)

val DarkColors = AuraColors(
    isDark = true,
    background = AuraDarkBackground,
    surface = AuraDarkSurface,
    surfaceElevated = AuraDarkElevated,
    cardBackground = AuraDarkCard,
    cardBorder = AuraDarkCardBorder,
    cardShadowElevation = 0.dp,
    inputBackground = AuraDarkElevated.copy(alpha = 0.72f),
    statContainerBackground = Color(0x0EFFFFFF),
    navBarBackground = Color(0xF2130C24),
    textPrimary = AuraDarkTextPrimary,
    textSecondary = AuraDarkTextSecondary,
    textMuted = AuraDarkTextMuted,
    onGradient = Color(0xFFFFFFFF),
    error = AuraDarkError,
    accentPurple = AuraPurple,
    accentPink = AuraPink,
    accentOrange = AuraOrange,
    accentCyan = Color(0xFF22D3EE),
    accentGold = Color(0xFFFACC15),
    divider = AuraDarkCardBorder,
    orbAlphaScale = 1.0f,
    logoInnerSurface = Color(0xFF140E29),
    googleBadgeBackground = Color(0xFFFFFFFF),
    googleBadgeText = Color(0xFFDB4437)
)

val LightColors = AuraColors(
    isDark = false,
    background = AuraLightBackground,
    surface = AuraLightSurface,
    surfaceElevated = AuraLightElevated,
    cardBackground = AuraLightCard,
    cardBorder = AuraLightCardBorder,
    cardShadowElevation = 8.dp,
    inputBackground = Color(0xFFF9F6FF),
    statContainerBackground = Color(0xFFF4EEFF),
    navBarBackground = Color(0xFAFFFFFF),
    textPrimary = AuraLightTextPrimary,
    textSecondary = AuraLightTextSecondary,
    textMuted = AuraLightTextMuted,
    onGradient = Color(0xFFFFFFFF),
    error = AuraLightError,
    accentPurple = Color(0xFF7C3AED),
    accentPink = Color(0xFFDB2777),
    accentOrange = Color(0xFFEA580C),
    accentCyan = Color(0xFF0891B2),
    accentGold = Color(0xFFD97706),
    divider = AuraLightCardBorder,
    orbAlphaScale = 0.42f,
    logoInnerSurface = Color(0xFF140E29),
    googleBadgeBackground = Color(0xFFF1EBFB),
    googleBadgeText = Color(0xFFDB4437)
)

val LocalAuraColors = staticCompositionLocalOf { DarkColors }

object AuraTheme {
    val colors: AuraColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAuraColors.current
}

private val MaterialDarkScheme = darkColorScheme(
    primary = AuraPink,
    onPrimary = DarkColors.onGradient,
    secondary = AuraPurple,
    onSecondary = DarkColors.onGradient,
    tertiary = AuraOrange,
    background = DarkColors.background,
    onBackground = DarkColors.textPrimary,
    surface = DarkColors.surface,
    onSurface = DarkColors.textPrimary,
    surfaceVariant = DarkColors.surfaceElevated,
    onSurfaceVariant = DarkColors.textSecondary,
    outline = DarkColors.cardBorder,
    error = DarkColors.error,
    onError = DarkColors.onGradient
)

private val MaterialLightScheme = lightColorScheme(
    primary = AuraPink,
    onPrimary = LightColors.onGradient,
    secondary = AuraPurple,
    onSecondary = LightColors.onGradient,
    tertiary = AuraOrange,
    background = LightColors.background,
    onBackground = LightColors.textPrimary,
    surface = LightColors.surface,
    onSurface = LightColors.textPrimary,
    surfaceVariant = LightColors.surfaceElevated,
    onSurfaceVariant = LightColors.textSecondary,
    outline = LightColors.cardBorder,
    error = LightColors.error,
    onError = LightColors.onGradient
)

@Composable
fun isThemeDark(themeMode: AppThemeMode): Boolean {
    return when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
    }
}

@Composable
fun AuraLiveTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    language: AppLanguage = AppLanguage.ENGLISH,
    content: @Composable () -> Unit
) {
    val useDark = isThemeDark(themeMode)
    val auraColors = if (useDark) DarkColors else LightColors
    val materialScheme = if (useDark) MaterialDarkScheme else MaterialLightScheme
    AppLanguageHolder.current = language

    CompositionLocalProvider(
        LocalAuraColors provides auraColors,
        LocalAppLanguage provides language
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = AuraTypography,
            content = content
        )
    }
}
