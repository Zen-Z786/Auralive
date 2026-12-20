package com.auralive.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val AuraBgDeep = Color(0xFF070510)
val AuraBgSurface = Color(0xFF110D22)
val AuraBgElevated = Color(0xFF191331)

val AuraCardGlass = Color(0x16FFFFFF)
val AuraCardGlassStrong = Color(0x22FFFFFF)
val AuraCardBorder = Color(0x2EFFFFFF)

val AuraPurple = Color(0xFF8B5CF6)
val AuraPink = Color(0xFFEC4899)
val AuraOrange = Color(0xFFF97316)
val AuraCyan = Color(0xFF22D3EE)
val AuraGold = Color(0xFFFACC15)

val AuraTextPrimary = Color(0xFFF9FAFB)
val AuraTextSecondary = Color(0xFFB3AED0)
val AuraTextMuted = Color(0xFF7D789B)
val AuraError = Color(0xFFFF5C7A)

val AuraGradientColors = listOf(AuraPurple, AuraPink, AuraOrange)

val AuraPrimaryBrush = Brush.linearGradient(colors = AuraGradientColors)
val AuraHorizontalBrush = Brush.horizontalGradient(colors = AuraGradientColors)
val AuraBorderBrush = Brush.linearGradient(
    colors = listOf(
        AuraPurple.copy(alpha = 0.55f),
        AuraPink.copy(alpha = 0.45f),
        AuraOrange.copy(alpha = 0.40f)
    )
)
