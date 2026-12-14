package com.notora.app.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class NotoraColors(
    val canvas: Color,
    val sidebar: Color,
    val card: Color,
    val cardElevated: Color,
    val glass: Color,
    val specular: Color,
    val border: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSecondary: Color,
    val accentSoft: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val info: Color,
    val purple: Color,
    val isDark: Boolean
)

// Linear & Craft inspired layered Obsidian Velvet palette (warm neutral dark tones, zero eye strain)
val DarkNotoraColors = NotoraColors(
    canvas = Color(0xFF0E1015),
    sidebar = Color(0xFF13151C),
    card = Color(0xFF181B24),
    cardElevated = Color(0xFF202430),
    glass = Color(0xDD151822),
    specular = Color(0x18FFFFFF),
    border = Color(0xFF2A2F3E),
    borderSubtle = Color(0xFF1E222E),
    textPrimary = Color(0xFFF1F3F8),
    textSecondary = Color(0xFFA3AAB8),
    textMuted = Color(0xFF6B7385),
    accent = Color(0xFF818CF8),
    accentSecondary = Color(0xFF6366F1),
    accentSoft = Color(0x24818CF8),
    success = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFF87171),
    info = Color(0xFF38BDF8),
    purple = Color(0xFFA78BFA),
    isDark = true
)

// Craft Docs & Things 3 inspired Tactile Alabaster Paper light palette
val LightNotoraColors = NotoraColors(
    canvas = Color(0xFFF6F7FB),
    sidebar = Color(0xFFEDF0F7),
    card = Color(0xFFFFFFFF),
    cardElevated = Color(0xFFF2F4FA),
    glass = Color(0xEBFFFFFF),
    specular = Color(0x0A0F172A),
    border = Color(0xFFE1E5F0),
    borderSubtle = Color(0xFFECEFF6),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF8A94A6),
    accent = Color(0xFF4F46E5),
    accentSecondary = Color(0xFF6366F1),
    accentSoft = Color(0x184F46E5),
    success = Color(0xFF059669),
    warning = Color(0xFFD97706),
    danger = Color(0xFFDC2626),
    info = Color(0xFF0284C7),
    purple = Color(0xFF7C3AED),
    isDark = false
)

val LocalNotoraColors = staticCompositionLocalOf { DarkNotoraColors }

private val NotoraTypography = Typography(
    displaySmall = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.9).sp, lineHeight = 38.sp),
    headlineLarge = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontSize = 17.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp, lineHeight = 23.sp),
    titleMedium = TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.15).sp, lineHeight = 20.sp),
    titleSmall = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp, lineHeight = 18.sp),
    bodyLarge = TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.Normal, lineHeight = 22.5.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.05).sp),
    labelMedium = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.25.sp)
)

@Composable
fun NotoraTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val target = if (darkTheme) DarkNotoraColors else LightNotoraColors

    // Smooth cross-fade when toggling Dark <-> Light mode!
    val animSpec = tween<Color>(durationMillis = 280)
    val canvas by animateColorAsState(target.canvas, animSpec)
    val sidebar by animateColorAsState(target.sidebar, animSpec)
    val card by animateColorAsState(target.card, animSpec)
    val cardElevated by animateColorAsState(target.cardElevated, animSpec)
    val glass by animateColorAsState(target.glass, animSpec)
    val border by animateColorAsState(target.border, animSpec)
    val borderSubtle by animateColorAsState(target.borderSubtle, animSpec)
    val textPrimary by animateColorAsState(target.textPrimary, animSpec)
    val textSecondary by animateColorAsState(target.textSecondary, animSpec)
    val accent by animateColorAsState(target.accent, animSpec)

    val animatedColors = target.copy(
        canvas = canvas,
        sidebar = sidebar,
        card = card,
        cardElevated = cardElevated,
        glass = glass,
        border = border,
        borderSubtle = borderSubtle,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        accent = accent
    )

    val m3Scheme = if (darkTheme) {
        darkColorScheme(
            primary = animatedColors.accent,
            onPrimary = Color(0xFF0E1015),
            secondary = animatedColors.purple,
            background = animatedColors.canvas,
            onBackground = animatedColors.textPrimary,
            surface = animatedColors.card,
            onSurface = animatedColors.textPrimary,
            surfaceVariant = animatedColors.cardElevated,
            onSurfaceVariant = animatedColors.textSecondary,
            outline = animatedColors.border,
            error = animatedColors.danger
        )
    } else {
        lightColorScheme(
            primary = animatedColors.accent,
            onPrimary = Color.White,
            secondary = animatedColors.purple,
            background = animatedColors.canvas,
            onBackground = animatedColors.textPrimary,
            surface = animatedColors.card,
            onSurface = animatedColors.textPrimary,
            surfaceVariant = animatedColors.cardElevated,
            onSurfaceVariant = animatedColors.textSecondary,
            outline = animatedColors.border,
            error = animatedColors.danger
        )
    }

    CompositionLocalProvider(LocalNotoraColors provides animatedColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = NotoraTypography,
            content = content
        )
    }
}
