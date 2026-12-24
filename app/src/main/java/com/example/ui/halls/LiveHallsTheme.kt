package com.example.ui.halls

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import org.json.JSONObject

/**
 * Semantic emerald green LIVE status ring color.
 * Invariant: ALWAYS remains green across every Live Halls theme preset and custom theme.
 */
val LiveRingEmerald = Color(0xFF10B981)
val LiveRingEmeraldGlow = Color(0xFF34D399)
val LiveBadgeDangerRed = Color(0xFFEF4444)

@Immutable
data class LiveHallsThemeColors(
    val background: Color = Color(0xFF0B0D10),
    val surface: Color = Color(0xFF171A1E),
    val cardBackground: Color = Color(0xFF1B1E23),
    val border: Color = Color(0xFF3A3323),
    val primaryAccent: Color = Color(0xFFD9B44A),
    val secondaryAccent: Color = Color(0xFFF3D98B),
    val textPrimary: Color = Color(0xFFF8F7F2),
    val textSecondary: Color = Color(0xFFC4BEB0),
    val buttonBackground: Color = Color(0xFFD9B44A),
    val buttonText: Color = Color(0xFF121316),
    val inactiveRing: Color = Color(0xFF4D535E),
    val scheduledDot: Color = Color(0xFFD9B44A),
    val liveRing: Color = LiveRingEmerald
) {
    /** Always returns the semantic green LIVE ring regardless of preset/custom overrides. */
    val semanticLiveRing: Color get() = LiveRingEmerald
}

@Immutable
data class LiveHallsThemeConfig(
    val presetKey: String = PRESET_MOK_BLACK_GOLD,
    val labelFa: String = "مشکی و طلایی موک (پیش‌فرض)",
    val colors: LiveHallsThemeColors = MokBlackGoldColors,
    val updatedBy: String = "",
    val updatedAt: String = ""
) {
    companion object {
        const val PRESET_MOK_BLACK_GOLD = "MOK_BLACK_GOLD"
        const val PRESET_PURPLE_PINK = "PURPLE_PINK"
        const val PRESET_BLACK_NEON_GREEN = "BLACK_NEON_GREEN"
        const val PRESET_MIDNIGHT_PREMIUM = "MIDNIGHT_PREMIUM"
        const val PRESET_CUSTOM = "CUSTOM"

        val MokBlackGoldColors = LiveHallsThemeColors()

        val PurplePinkColors = LiveHallsThemeColors(
            background = Color(0xFF100918),
            surface = Color(0xFF1B1228),
            cardBackground = Color(0xFF221633),
            border = Color(0xFF4B2B63),
            primaryAccent = Color(0xFFC084FC),
            secondaryAccent = Color(0xFFF472B6),
            textPrimary = Color(0xFFFAF5FF),
            textSecondary = Color(0xFFD8BFE8),
            buttonBackground = Color(0xFFC084FC),
            buttonText = Color(0xFF140A1E),
            inactiveRing = Color(0xFF5E4C70),
            scheduledDot = Color(0xFFF472B6),
            liveRing = LiveRingEmerald
        )

        val BlackNeonGreenColors = LiveHallsThemeColors(
            background = Color(0xFF070C09),
            surface = Color(0xFF101913),
            cardBackground = Color(0xFF142018),
            border = Color(0xFF1E3F2C),
            primaryAccent = Color(0xFF22C55E),
            secondaryAccent = Color(0xFF86EFAC),
            textPrimary = Color(0xFFF0FDF4),
            textSecondary = Color(0xFFB4D4BE),
            buttonBackground = Color(0xFF22C55E),
            buttonText = Color(0xFF05110A),
            inactiveRing = Color(0xFF405246),
            scheduledDot = Color(0xFF86EFAC),
            liveRing = LiveRingEmerald
        )

        val MidnightPremiumColors = LiveHallsThemeColors(
            background = Color(0xFF090D16),
            surface = Color(0xFF121A2B),
            cardBackground = Color(0xFF172136),
            border = Color(0xFF2B3D5C),
            primaryAccent = Color(0xFFE2C275),
            secondaryAccent = Color(0xFF7AA2F7),
            textPrimary = Color(0xFFF1F5F9),
            textSecondary = Color(0xFFB6C4D8),
            buttonBackground = Color(0xFFE2C275),
            buttonText = Color(0xFF0B1120),
            inactiveRing = Color(0xFF475569),
            scheduledDot = Color(0xFF7AA2F7),
            liveRing = LiveRingEmerald
        )

        val AllPresets: List<LiveHallsThemeConfig> = listOf(
            LiveHallsThemeConfig(PRESET_MOK_BLACK_GOLD, "مشکی و طلایی موک (پیش‌فرض)", MokBlackGoldColors),
            LiveHallsThemeConfig(PRESET_PURPLE_PINK, "بنفش و صورتی", PurplePinkColors),
            LiveHallsThemeConfig(PRESET_BLACK_NEON_GREEN, "مشکی و سبز نئونی", BlackNeonGreenColors),
            LiveHallsThemeConfig(PRESET_MIDNIGHT_PREMIUM, "نیمه‌شب لوکس", MidnightPremiumColors)
        )

        fun forPreset(key: String): LiveHallsThemeConfig =
            AllPresets.firstOrNull { it.presetKey.equals(key, ignoreCase = true) } ?: AllPresets.first()

        fun fromJson(obj: JSONObject?): LiveHallsThemeConfig {
            if (obj == null) return forPreset(PRESET_MOK_BLACK_GOLD)
            val presetKey = obj.optString("preset_key", PRESET_MOK_BLACK_GOLD).ifBlank { PRESET_MOK_BLACK_GOLD }
            val fallback = forPreset(presetKey).colors
            val c = obj.optJSONObject("colors")
            val parsedColors = if (c != null) {
                LiveHallsThemeColors(
                    background = parseHexColor(c.optString("background"), fallback.background),
                    surface = parseHexColor(c.optString("surface"), fallback.surface),
                    cardBackground = parseHexColor(c.optString("card_background"), fallback.cardBackground),
                    border = parseHexColor(c.optString("border"), fallback.border),
                    primaryAccent = parseHexColor(c.optString("primary_accent"), fallback.primaryAccent),
                    secondaryAccent = parseHexColor(c.optString("secondary_accent"), fallback.secondaryAccent),
                    textPrimary = parseHexColor(c.optString("text_primary"), fallback.textPrimary),
                    textSecondary = parseHexColor(c.optString("text_secondary"), fallback.textSecondary),
                    buttonBackground = parseHexColor(c.optString("button_background"), fallback.buttonBackground),
                    buttonText = parseHexColor(c.optString("button_text"), fallback.buttonText),
                    inactiveRing = parseHexColor(c.optString("inactive_ring"), fallback.inactiveRing),
                    scheduledDot = parseHexColor(c.optString("scheduled_dot"), fallback.scheduledDot),
                    liveRing = LiveRingEmerald // Enforce semantic green LIVE ring invariant
                )
            } else {
                fallback
            }
            return LiveHallsThemeConfig(
                presetKey = presetKey,
                labelFa = obj.optString("label_fa").ifBlank { forPreset(presetKey).labelFa },
                colors = parsedColors,
                updatedBy = obj.optString("updated_by"),
                updatedAt = obj.optString("updated_at")
            )
        }
    }
}

fun parseHexColor(raw: String?, fallback: Color): Color {
    val clean = raw?.trim().orEmpty().removePrefix("#")
    if (clean.length != 6) return fallback
    val value = clean.toLongOrNull(16) ?: return fallback
    return Color((0xFF000000L or value).toInt())
}

fun Color.toHexRgb(): String {
    val r = (red * 255f).toInt().coerceIn(0, 255)
    val g = (green * 255f).toInt().coerceIn(0, 255)
    val b = (blue * 255f).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}

/**
 * In-memory reactive cache so discovery, detail, live room, and admin panel
 * immediately share theme updates without restarting or affecting global MOK theme.
 */
object LiveHallsThemeHolder {
    var current: LiveHallsThemeConfig by mutableStateOf(
        LiveHallsThemeConfig.forPreset(LiveHallsThemeConfig.PRESET_MOK_BLACK_GOLD)
    )
}

val LocalLiveHallsTheme = staticCompositionLocalOf<LiveHallsThemeColors> {
    LiveHallsThemeConfig.MokBlackGoldColors
}

@Composable
fun ProvideLiveHallsTheme(
    themeConfig: LiveHallsThemeConfig,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLiveHallsTheme provides themeConfig.colors) {
        content()
    }
}
