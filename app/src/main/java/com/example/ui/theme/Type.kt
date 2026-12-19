package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val VazirmatnFontFamily = FontFamily(
    Font(R.font.vazirmatn, FontWeight.Light),
    Font(R.font.vazirmatn, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

val CinzelFontFamily = FontFamily(
    Font(R.font.cinzel, FontWeight.Normal)
)

/**
 * Single source of truth for the MOK Android typography scale (Material 3, SP units).
 *
 * All sizes scale automatically with Android system accessibility font-scale settings.
 * Weights are intentionally flat, soft, and delicate (Normal 400) to match the reference design.
 * Line heights are tuned generously for Persian (Vazirmatn) diacritics and descenders:
 * - Main page titles:   24–28 sp
 * - Section titles:     20–22 sp
 * - Card & menu titles: 16–18 sp
 * - Primary body text:  16 sp
 * - Secondary text:     14 sp
 * - Buttons:            14–16 sp
 * - Low-priority text:  >= 12 sp
 */
val BetmoTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 28.sp,
        lineHeight = 38.sp
    ),
    displayMedium = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 26.sp,
        lineHeight = 36.sp
    ),
    displaySmall = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 34.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 34.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
        lineHeight = 30.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 26.sp
    ),
    titleSmall = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 26.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp
    ),
    bodySmall = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

/**
 * Semantic typography tokens referencing [BetmoTypography] so custom chrome,
 * navigation bars, admin tables, badges, and dialogs stay synchronized from one file.
 */
object MokTypography {
    val pageTitleHero: TextStyle = BetmoTypography.displayLarge
    val pageTitle: TextStyle = BetmoTypography.headlineLarge
    val sectionTitle: TextStyle = BetmoTypography.headlineMedium
    val sectionSubtitle: TextStyle = BetmoTypography.headlineSmall
    val cardTitle: TextStyle = BetmoTypography.titleMedium
    val menuTitle: TextStyle = BetmoTypography.titleSmall
    val body: TextStyle = BetmoTypography.bodyLarge
    val bodySecondary: TextStyle = BetmoTypography.bodyMedium
    val bodySupporting: TextStyle = BetmoTypography.bodySmall
    val buttonPrimary: TextStyle = BetmoTypography.labelLarge
    val buttonSecondary: TextStyle = BetmoTypography.labelMedium.copy(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    )
    val chipLabel: TextStyle = BetmoTypography.labelMedium
    val badge: TextStyle = BetmoTypography.labelSmall.copy(
        fontWeight = FontWeight.Normal
    )
    val navLabel: TextStyle = BetmoTypography.labelSmall.copy(
        lineHeight = 15.sp
    )
    val topBarTitleCompact: TextStyle = BetmoTypography.titleSmall.copy(
        fontWeight = FontWeight.Normal,
        lineHeight = 22.sp
    )
    val kpiValue: TextStyle = BetmoTypography.titleMedium.copy(
        fontWeight = FontWeight.Normal,
        lineHeight = 24.sp
    )
    val tableHeader: TextStyle = BetmoTypography.labelSmall.copy(
        fontWeight = FontWeight.Normal
    )
    val tableCell: TextStyle = BetmoTypography.bodySmall.copy(
        fontSize = 13.sp,
        lineHeight = 18.sp
    )
    val adminLabel: TextStyle = BetmoTypography.labelMedium.copy(
        fontWeight = FontWeight.Normal
    )
    val adminSectionTitle: TextStyle = BetmoTypography.titleSmall.copy(
        fontWeight = FontWeight.Normal
    )
}
