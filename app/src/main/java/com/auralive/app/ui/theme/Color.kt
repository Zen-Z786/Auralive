package com.auralive.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Shared Brand Gradients (Identical in Dark & Light themes)
val AuraPurple = Color(0xFF8B5CF6)
val AuraPink = Color(0xFFEC4899)
val AuraOrange = Color(0xFFF97316)
val AuraCyan = Color(0xFF06B6D4)
val AuraGold = Color(0xFFF59E0B)
val AuraOnlineGreen = Color(0xFF22C55E)

val AuraGradientColors = listOf(AuraPurple, AuraPink, AuraOrange)
val AuraPrimaryBrush = Brush.linearGradient(colors = AuraGradientColors)
val AuraHorizontalBrush = Brush.horizontalGradient(colors = AuraGradientColors)

// Dark Theme Palette
val AuraDarkBackground = Color(0xFF0B0614)
val AuraDarkSurface = Color(0xFF140D24)
val AuraDarkElevated = Color(0xFF1C1333)
val AuraDarkCard = Color(0x16FFFFFF)
val AuraDarkCardBorder = Color(0x30FFFFFF)
val AuraDarkTextPrimary = Color(0xFFF9FAFB)
val AuraDarkTextSecondary = Color(0xFFB3AED0)
val AuraDarkTextMuted = Color(0xFF8680A6)
val AuraDarkError = Color(0xFFFF5C7A)

// Light Theme Palette
val AuraLightBackground = Color(0xFFF7F3FF)
val AuraLightSurface = Color(0xFFFFFFFF)
val AuraLightElevated = Color(0xFFF1EBFB)
val AuraLightCard = Color(0xFFFFFFFF)
val AuraLightCardBorder = Color(0xFFE3DAF5)
val AuraLightTextPrimary = Color(0xFF1A102E)
val AuraLightTextSecondary = Color(0xFF5E5577)
val AuraLightTextMuted = Color(0xFF7E7596)
val AuraLightError = Color(0xFFDC2646)
