package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/**
 * Corporate White & Navy visual identity exclusively for the MOK Admin Panel.
 * Public user-facing screens continue to use the main app theme untouched.
 */
object MokAdminPalette {
    // Surfaces
    val Canvas = Color(0xFFF3F6FA)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceAlt = Color(0xFFF8FAFC)
    val SurfaceMuted = Color(0xFFF1F5F9)
    val SurfaceSelected = Color(0xFFE7EEF7)

    // Navy Hierarchy
    val Navy900 = Color(0xFF0C1B33)
    val Navy800 = Color(0xFF14284B)
    val Navy700 = Color(0xFF1D3B6B)
    val Navy600 = Color(0xFF2B4F86)
    val Navy100 = Color(0xFFDCE6F4)
    val Navy50 = Color(0xFFF0F4FA)

    // Text & Hairlines
    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF475569)
    val TextMuted = Color(0xFF64748B)
    val TextOnNavy = Color(0xFFFFFFFF)
    val TextOnNavyMuted = Color(0xFFCBD5E1)
    val Border = Color(0xFFDCE3EC)
    val BorderStrong = Color(0xFFB8C5D6)
    val GridLine = Color(0xFFE2E8F0)

    // Restrained Status Accents
    val Success = Color(0xFF15803D)
    val SuccessBg = Color(0xFFECFDF5)
    val SuccessBorder = Color(0xFFA7F3D0)

    val Warning = Color(0xFFB45309)
    val WarningBg = Color(0xFFFFFBEB)
    val WarningBorder = Color(0xFFFDE68A)

    val Danger = Color(0xFFB91C1C)
    val DangerBg = Color(0xFFFEF2F2)
    val DangerBorder = Color(0xFFFECACA)

    val Info = Color(0xFF1D4ED8)
    val InfoBg = Color(0xFFEFF6FF)
    val InfoBorder = Color(0xFFBFDBFE)

    val Neutral = Color(0xFF475569)
    val NeutralBg = Color(0xFFF1F5F9)
    val NeutralBorder = Color(0xFFCBD5E1)
}

private val MokAdminColorScheme = lightColorScheme(
    primary = MokAdminPalette.Navy800,
    onPrimary = MokAdminPalette.TextOnNavy,
    primaryContainer = MokAdminPalette.Navy100,
    onPrimaryContainer = MokAdminPalette.Navy900,
    secondary = MokAdminPalette.Navy600,
    onSecondary = MokAdminPalette.TextOnNavy,
    secondaryContainer = MokAdminPalette.Navy50,
    onSecondaryContainer = MokAdminPalette.Navy900,
    tertiary = MokAdminPalette.Info,
    onTertiary = MokAdminPalette.TextOnNavy,
    background = MokAdminPalette.Canvas,
    onBackground = MokAdminPalette.TextPrimary,
    surface = MokAdminPalette.Surface,
    onSurface = MokAdminPalette.TextPrimary,
    surfaceVariant = MokAdminPalette.SurfaceAlt,
    onSurfaceVariant = MokAdminPalette.TextSecondary,
    outline = MokAdminPalette.BorderStrong,
    outlineVariant = MokAdminPalette.Border,
    error = MokAdminPalette.Danger,
    onError = MokAdminPalette.TextOnNavy,
    errorContainer = MokAdminPalette.DangerBg,
    onErrorContainer = MokAdminPalette.Danger
)

@Composable
fun MokAdminTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = MokAdminColorScheme,
            typography = MaterialTheme.typography,
            shapes = MaterialTheme.shapes,
            content = content
        )
    }
}
