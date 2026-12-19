package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

val LocalReduceMotion = compositionLocalOf { false }

private val BetmoLightColorScheme = lightColorScheme(
    primary = DarkBrown,
    onPrimary = WarmWhite,
    primaryContainer = GoldLight,
    onPrimaryContainer = TextPrimary,
    secondary = GoldAccent,
    onSecondary = TextPrimary,
    secondaryContainer = CreamBg,
    onSecondaryContainer = TextPrimary,
    tertiary = DeepGold,
    onTertiary = WarmWhite,
    tertiaryContainer = GoldLight.copy(alpha = 0.45f),
    onTertiaryContainer = TextPrimary,
    background = CreamBg,
    onBackground = TextPrimary,
    surface = WarmWhite,
    onSurface = TextPrimary,
    surfaceVariant = CreamBg,
    onSurfaceVariant = TextSecondary,
    outline = GoldHairline,
    outlineVariant = GoldHairline,
    error = ErrorRed,
    onError = WarmWhite
)

private val BetmoDarkColorScheme = darkColorScheme(
    primary = GoldAccent,
    onPrimary = LuxuryBlack,
    primaryContainer = DarkSurfaceVariant,
    onPrimaryContainer = DarkOnSurface,
    secondary = GoldLight,
    onSecondary = LuxuryBlack,
    secondaryContainer = DarkBrown,
    onSecondaryContainer = WarmWhite,
    tertiary = DeepGold,
    onTertiary = WarmWhite,
    background = LuxuryBlack,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = GoldLight,
    outline = DeepGold,
    error = ErrorRed,
    onError = WarmWhite
)

val BetmoShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun BetmoTheme(
    darkTheme: Boolean = false,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BetmoDarkColorScheme else BetmoLightColorScheme
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalReduceMotion provides reduceMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BetmoTypography,
            shapes = BetmoShapes,
            content = content
        )
    }
}
