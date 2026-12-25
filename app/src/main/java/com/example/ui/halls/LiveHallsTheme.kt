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
    val background: Color = Color(0xFF05070C),
    val backgroundSecondary: Color = Color(0xFF0B1426),
    val surface: Color = Color(0xFF0E1A30),
    val cardBackground: Color = Color(0xFF13223B),
    val border: Color = Color(0xFF283B5C),
    val primaryAccent: Color = Color(0xFFC9A962),
    val secondaryAccent: Color = Color(0xFFE3CFA0),
    val glowAccent: Color = Color(0xFF1E3A66),
    val textPrimary: Color = Color(0xFFFFFFFF),
    val textSecondary: Color = Color(0xFFB8C4D8),
    val buttonBackground: Color = Color(0xFFC9A962),
    val buttonText: Color = Color(0xFF060A12),
    val inactiveRing: Color = Color(0xFF3E506E),
    val scheduledDot: Color = Color(0xFFC9A962),
    val liveRing: Color = LiveRingEmerald
) {
    /** Always returns the semantic green LIVE ring regardless of preset/custom overrides. */
    val semanticLiveRing: Color get() = LiveRingEmerald
}

@Immutable
data class LiveHallsThemeConfig(
    val presetKey: String = PRESET_MOK_BLACK_GOLD,
    val labelFa: String = "مشکی، سرمه‌ای و طلایی موک (پیش‌فرض)",
    val moodFa: String = "سرمه‌ای عمیق و مشکی با جزئیات طلایی متین",
    val motifStyle: String = "GOLD_ARCH",
    val isHtmlTheme: Boolean = false,
    val assetName: String = "",
    val mokSignatureEnabled: Boolean = true,
    val hasPreviousTheme: Boolean = false,
    val previousPresetKey: String = "",
    val colors: LiveHallsThemeColors = MokBlackGoldColors,
    val updatedBy: String = "",
    val updatedAt: String = ""
) {
    companion object {
        const val PRESET_MOK_BLACK_GOLD = "MOK_BLACK_GOLD"
        const val PRESET_GOLDEN_ROYAL = "GOLDEN_ROYAL"
        const val PRESET_ROSE_GARDEN = "ROSE_GARDEN"
        const val PRESET_MIDNIGHT_LUXURY = "MIDNIGHT_LUXURY"
        const val PRESET_PERSIAN_HERITAGE = "PERSIAN_HERITAGE"
        const val PRESET_CRYSTAL_BLUE = "CRYSTAL_BLUE"
        const val PRESET_EMERALD_PALACE = "EMERALD_PALACE"
        const val PRESET_PURPLE_GALAXY = "PURPLE_GALAXY"
        const val PRESET_ROMANTIC_NIGHT = "ROMANTIC_NIGHT"
        const val PRESET_MINIMAL_GOLD = "MINIMAL_GOLD"
        const val PRESET_FLORAL_FANTASY = "FLORAL_FANTASY"
        const val PRESET_MOK_SIGNATURE = "MOK_SIGNATURE"
        const val PRESET_PURPLE_PINK = "PURPLE_PINK"
        const val PRESET_BLACK_NEON_GREEN = "BLACK_NEON_GREEN"
        const val PRESET_MIDNIGHT_PREMIUM = "MIDNIGHT_PREMIUM"
        const val PRESET_CUSTOM = "CUSTOM"

        val MokBlackGoldColors = LiveHallsThemeColors()

        val GoldenRoyalColors = LiveHallsThemeColors(
            background = Color(0xFF100B05),
            backgroundSecondary = Color(0xFF241809),
            surface = Color(0xFF1B1308),
            cardBackground = Color(0xFF23190B),
            border = Color(0xFF6A4E1E),
            primaryAccent = Color(0xFFF5C451),
            secondaryAccent = Color(0xFFFFE29A),
            glowAccent = Color(0xFFEAB308),
            textPrimary = Color(0xFFFFFBEB),
            textSecondary = Color(0xFFE2D1A7),
            buttonBackground = Color(0xFFF5C451),
            buttonText = Color(0xFF1A1205),
            inactiveRing = Color(0xFF63513A),
            scheduledDot = Color(0xFFF5C451),
            liveRing = LiveRingEmerald
        )

        val RoseGardenColors = LiveHallsThemeColors(
            background = Color(0xFF14080E),
            backgroundSecondary = Color(0xFF2B101E),
            surface = Color(0xFF1F0D16),
            cardBackground = Color(0xFF28111D),
            border = Color(0xFF6D2E4B),
            primaryAccent = Color(0xFFFB7185),
            secondaryAccent = Color(0xFFFDA4AF),
            glowAccent = Color(0xFFF43F5E),
            textPrimary = Color(0xFFFFF1F2),
            textSecondary = Color(0xFFE9BCC7),
            buttonBackground = Color(0xFFFB7185),
            buttonText = Color(0xFF1E060F),
            inactiveRing = Color(0xFF6E4757),
            scheduledDot = Color(0xFFFDA4AF),
            liveRing = LiveRingEmerald
        )

        val MidnightLuxuryColors = LiveHallsThemeColors(
            background = Color(0xFF05070E),
            backgroundSecondary = Color(0xFF0E1628),
            surface = Color(0xFF0C1220),
            cardBackground = Color(0xFF121B30),
            border = Color(0xFF2E3F63),
            primaryAccent = Color(0xFFE8C56E),
            secondaryAccent = Color(0xFF93B4FF),
            glowAccent = Color(0xFF6366F1),
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xFFBCC8DF),
            buttonBackground = Color(0xFFE8C56E),
            buttonText = Color(0xFF070B14),
            inactiveRing = Color(0xFF475569),
            scheduledDot = Color(0xFF93B4FF),
            liveRing = LiveRingEmerald
        )

        val PersianHeritageColors = LiveHallsThemeColors(
            background = Color(0xFF061018),
            backgroundSecondary = Color(0xFF0D2733),
            surface = Color(0xFF0B1D27),
            cardBackground = Color(0xFF102836),
            border = Color(0xFF1F5D6B),
            primaryAccent = Color(0xFF2DD4BF),
            secondaryAccent = Color(0xFFF3C969),
            glowAccent = Color(0xFF14B8A6),
            textPrimary = Color(0xFFF0FDFA),
            textSecondary = Color(0xFFB3D6D9),
            buttonBackground = Color(0xFFF3C969),
            buttonText = Color(0xFF07171F),
            inactiveRing = Color(0xFF45636C),
            scheduledDot = Color(0xFFF3C969),
            liveRing = LiveRingEmerald
        )

        val CrystalBlueColors = LiveHallsThemeColors(
            background = Color(0xFF050D17),
            backgroundSecondary = Color(0xFF0B2239),
            surface = Color(0xFF0A192B),
            cardBackground = Color(0xFF10253E),
            border = Color(0xFF255785),
            primaryAccent = Color(0xFF38BDF8),
            secondaryAccent = Color(0xFFBAE6FD),
            glowAccent = Color(0xFF0EA5E9),
            textPrimary = Color(0xFFF0F9FF),
            textSecondary = Color(0xFFB8D6EC),
            buttonBackground = Color(0xFF38BDF8),
            buttonText = Color(0xFF051320),
            inactiveRing = Color(0xFF436078),
            scheduledDot = Color(0xFFBAE6FD),
            liveRing = LiveRingEmerald
        )

        val EmeraldPalaceColors = LiveHallsThemeColors(
            background = Color(0xFF04110C),
            backgroundSecondary = Color(0xFF0A2A1E),
            surface = Color(0xFF091D15),
            cardBackground = Color(0xFF0F291E),
            border = Color(0xFF215740),
            primaryAccent = Color(0xFF34D399),
            secondaryAccent = Color(0xFFE7CA7B),
            glowAccent = Color(0xFF10B981),
            textPrimary = Color(0xFFECFDF5),
            textSecondary = Color(0xFFB2D8C8),
            buttonBackground = Color(0xFFE7CA7B),
            buttonText = Color(0xFF061A12),
            inactiveRing = Color(0xFF3D5B4E),
            scheduledDot = Color(0xFFE7CA7B),
            liveRing = LiveRingEmerald
        )

        val PurpleGalaxyColors = LiveHallsThemeColors(
            background = Color(0xFF0B0617),
            backgroundSecondary = Color(0xFF20103D),
            surface = Color(0xFF150C2B),
            cardBackground = Color(0xFF1E123B),
            border = Color(0xFF52328A),
            primaryAccent = Color(0xFFA78BFA),
            secondaryAccent = Color(0xFFF0ABFC),
            glowAccent = Color(0xFF8B5CF6),
            textPrimary = Color(0xFFF5F3FF),
            textSecondary = Color(0xFFCFC3EC),
            buttonBackground = Color(0xFFA78BFA),
            buttonText = Color(0xFF120826),
            inactiveRing = Color(0xFF554572),
            scheduledDot = Color(0xFFF0ABFC),
            liveRing = LiveRingEmerald
        )

        val RomanticNightColors = LiveHallsThemeColors(
            background = Color(0xFF12070F),
            backgroundSecondary = Color(0xFF2C1222),
            surface = Color(0xFF1C0D17),
            cardBackground = Color(0xFF26121F),
            border = Color(0xFF68334C),
            primaryAccent = Color(0xFFF472B6),
            secondaryAccent = Color(0xFFFBCFE8),
            glowAccent = Color(0xFFEC4899),
            textPrimary = Color(0xFFFDF2F8),
            textSecondary = Color(0xFFE2BFD2),
            buttonBackground = Color(0xFFF472B6),
            buttonText = Color(0xFF1D0714),
            inactiveRing = Color(0xFF674759),
            scheduledDot = Color(0xFFFDE68A),
            liveRing = LiveRingEmerald
        )

        val MinimalGoldColors = LiveHallsThemeColors(
            background = Color(0xFF111214),
            backgroundSecondary = Color(0xFF1B1D21),
            surface = Color(0xFF181A1E),
            cardBackground = Color(0xFF1F2126),
            border = Color(0xFF3E382A),
            primaryAccent = Color(0xFFC9A86A),
            secondaryAccent = Color(0xFFEAE2CE),
            glowAccent = Color(0xFFC9A86A),
            textPrimary = Color(0xFFFAFAF8),
            textSecondary = Color(0xFFBFC0C4),
            buttonBackground = Color(0xFFEAE2CE),
            buttonText = Color(0xFF141518),
            inactiveRing = Color(0xFF52555E),
            scheduledDot = Color(0xFFC9A86A),
            liveRing = LiveRingEmerald
        )

        val FloralFantasyColors = LiveHallsThemeColors(
            background = Color(0xFF0F0816),
            backgroundSecondary = Color(0xFF241330),
            surface = Color(0xFF180E22),
            cardBackground = Color(0xFF21142E),
            border = Color(0xFF593469),
            primaryAccent = Color(0xFFE879F9),
            secondaryAccent = Color(0xFF6EE7B7),
            glowAccent = Color(0xFFD946EF),
            textPrimary = Color(0xFFFDF4FF),
            textSecondary = Color(0xFFDCC1E6),
            buttonBackground = Color(0xFFE879F9),
            buttonText = Color(0xFF1A0821),
            inactiveRing = Color(0xFF5F496B),
            scheduledDot = Color(0xFF6EE7B7),
            liveRing = LiveRingEmerald
        )

        val MokSignatureColors = LiveHallsThemeColors(
            background = Color(0xFF05070B),
            backgroundSecondary = Color(0xFF131C18),
            surface = Color(0xFF0F141A),
            cardBackground = Color(0xFF151C24),
            border = Color(0xFF465848),
            primaryAccent = Color(0xFFE6D096),
            secondaryAccent = Color(0xFF9AE6C2),
            glowAccent = Color(0xFFE6D096),
            textPrimary = Color(0xFFFAF8F2),
            textSecondary = Color(0xFFC4CCC4),
            buttonBackground = Color(0xFFE6D096),
            buttonText = Color(0xFF090D10),
            inactiveRing = Color(0xFF4B5952),
            scheduledDot = Color(0xFFE6D096),
            liveRing = LiveRingEmerald
        )

        val PurplePinkColors = LiveHallsThemeColors(
            background = Color(0xFF100918),
            backgroundSecondary = Color(0xFF241136),
            surface = Color(0xFF1B1228),
            cardBackground = Color(0xFF221633),
            border = Color(0xFF4B2B63),
            primaryAccent = Color(0xFFC084FC),
            secondaryAccent = Color(0xFFF472B6),
            glowAccent = Color(0xFFC084FC),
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
            backgroundSecondary = Color(0xFF0F2217),
            surface = Color(0xFF101913),
            cardBackground = Color(0xFF142018),
            border = Color(0xFF1E3F2C),
            primaryAccent = Color(0xFF22C55E),
            secondaryAccent = Color(0xFF86EFAC),
            glowAccent = Color(0xFF22C55E),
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
            backgroundSecondary = Color(0xFF131F36),
            surface = Color(0xFF121A2B),
            cardBackground = Color(0xFF172136),
            border = Color(0xFF2B3D5C),
            primaryAccent = Color(0xFFE2C275),
            secondaryAccent = Color(0xFF7AA2F7),
            glowAccent = Color(0xFF7AA2F7),
            textPrimary = Color(0xFFF1F5F9),
            textSecondary = Color(0xFFB6C4D8),
            buttonBackground = Color(0xFFE2C275),
            buttonText = Color(0xFF0B1120),
            inactiveRing = Color(0xFF475569),
            scheduledDot = Color(0xFF7AA2F7),
            liveRing = LiveRingEmerald
        )

        val AllPresets: List<LiveHallsThemeConfig> = listOf(
            LiveHallsThemeConfig(PRESET_MOK_BLACK_GOLD, "مشکی، سرمه‌ای و طلایی موک", "سرمه‌ای عمیق و مشکی با جزئیات طلایی متین", "GOLD_ARCH", false, "", true, false, "", MokBlackGoldColors),
            LiveHallsThemeConfig(PRESET_MOK_SIGNATURE, "امضای موک (ویژه)", "تم اختصاصی شبانه با انیمیشن زنده شکوفه", "SIGNATURE_HTML", true, "queen_of_the_night.html", true, false, "", MokSignatureColors),
            LiveHallsThemeConfig(PRESET_GOLDEN_ROYAL, "طلایی سلطنتی", "پرده مخملی و نورپردازی سلطنتی طلایی", "ROYAL_CROWN", false, "", true, false, "", GoldenRoyalColors),
            LiveHallsThemeConfig(PRESET_ROSE_GARDEN, "باغ رز", "گلبرگ‌های رز و هاله لطیف شبانه", "ROSE_PETALS", false, "", true, false, "", RoseGardenColors),
            LiveHallsThemeConfig(PRESET_MIDNIGHT_LUXURY, "شب لوکس", "آسمان مخملی نیمه‌شب با رگه‌های طلایی", "STARLIGHT", false, "", true, false, "", MidnightLuxuryColors),
            LiveHallsThemeConfig(PRESET_PERSIAN_HERITAGE, "میراث ایرانی", "کاشی‌کاری فیروزه‌ای، لاجوردی و تذهیب", "PERSIAN_TILE", false, "", true, false, "", PersianHeritageColors),
            LiveHallsThemeConfig(PRESET_CRYSTAL_BLUE, "آبی کریستالی", "درخشش بلورین و نورپردازی سرد صحنه", "CRYSTAL_FACET", false, "", true, false, "", CrystalBlueColors),
            LiveHallsThemeConfig(PRESET_EMERALD_PALACE, "کاخ زمردی", "شکوه زمرد تیره با قاب‌های برنجی", "EMERALD_ARCH", false, "", true, false, "", EmeraldPalaceColors),
            LiveHallsThemeConfig(PRESET_PURPLE_GALAXY, "کهکشان بنفش", "سحابی کیهانی با درخشش ارغوانی", "GALAXY_NEBULA", false, "", true, false, "", PurpleGalaxyColors),
            LiveHallsThemeConfig(PRESET_ROMANTIC_NIGHT, "شب رمانتیک", "نور شمع گرم، ارغوانی عمیق و آرامش", "CANDLE_BOKEH", false, "", true, false, "", RomanticNightColors),
            LiveHallsThemeConfig(PRESET_MINIMAL_GOLD, "طلایی مینیمال", "طراحی آرام، خطوط ظریف و کنتراست تمیز", "MINIMAL_LINES", false, "", true, false, "", MinimalGoldColors),
            LiveHallsThemeConfig(PRESET_FLORAL_FANTASY, "فانتزی گل‌دار", "شکوفه‌های درخشان با ترکیب ارغوانی و نعنایی", "FLORAL_BLOOM", false, "", true, false, "", FloralFantasyColors),
            LiveHallsThemeConfig(PRESET_PURPLE_PINK, "بنفش و صورتی", "انرژی کنسرت مدرن با نورهای نئون", "GALAXY_NEBULA", false, "", true, false, "", PurplePinkColors),
            LiveHallsThemeConfig(PRESET_BLACK_NEON_GREEN, "مشکی و سبز نئونی", "پالت مدرن الکترونیک و پرانرژی", "MINIMAL_LINES", false, "", true, false, "", BlackNeonGreenColors),
            LiveHallsThemeConfig(PRESET_MIDNIGHT_PREMIUM, "نیمه‌شب لوکس", "سرمه‌ای عمیق با خطوط طلایی و آبی", "STARLIGHT", false, "", true, false, "", MidnightPremiumColors)
        )

        fun forPreset(key: String): LiveHallsThemeConfig =
            AllPresets.firstOrNull { it.presetKey.equals(key, ignoreCase = true) } ?: AllPresets.first()

        fun fromJson(obj: JSONObject?): LiveHallsThemeConfig {
            if (obj == null) return forPreset(PRESET_MOK_BLACK_GOLD)
            val presetKey = obj.optString("preset_key", PRESET_MOK_BLACK_GOLD).ifBlank { PRESET_MOK_BLACK_GOLD }
            val basePreset = forPreset(presetKey)
            val fallback = basePreset.colors
            val c = obj.optJSONObject("colors")
            val parsedColors = if (c != null) {
                LiveHallsThemeColors(
                    background = parseHexColor(c.optString("background"), fallback.background),
                    backgroundSecondary = parseHexColor(c.optString("background_secondary"), fallback.backgroundSecondary),
                    surface = parseHexColor(c.optString("surface"), fallback.surface),
                    cardBackground = parseHexColor(c.optString("card_background"), fallback.cardBackground),
                    border = parseHexColor(c.optString("border"), fallback.border),
                    primaryAccent = parseHexColor(c.optString("primary_accent"), fallback.primaryAccent),
                    secondaryAccent = parseHexColor(c.optString("secondary_accent"), fallback.secondaryAccent),
                    glowAccent = parseHexColor(c.optString("glow_accent"), fallback.glowAccent),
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
                labelFa = obj.optString("label_fa").ifBlank { basePreset.labelFa },
                moodFa = obj.optString("mood_fa").ifBlank { basePreset.moodFa },
                motifStyle = obj.optString("motif_style").ifBlank { basePreset.motifStyle },
                isHtmlTheme = obj.optBoolean("is_html_theme", basePreset.isHtmlTheme),
                assetName = obj.optString("asset_name").ifBlank { basePreset.assetName },
                mokSignatureEnabled = obj.optBoolean("mok_signature_enabled", true),
                hasPreviousTheme = obj.optBoolean("has_previous_theme", false),
                previousPresetKey = obj.optString("previous_preset_key"),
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
 * Scoped light-luxury palette (White + Deep Navy + Black + Subtle Gold) used strictly inside
 * public user-facing Halls screens without altering admin presets or backend theme payloads.
 */
val MokHallsLightColors = LiveHallsThemeColors(
    background = Color(0xFFFFFFFF),
    backgroundSecondary = Color(0xFFF7F8FA),
    surface = Color(0xFFFFFFFF),
    cardBackground = Color(0xFFFFFFFF),
    border = Color(0xFFD6A83D).copy(alpha = 0.45f),
    primaryAccent = Color(0xFFD6A83D),
    secondaryAccent = Color(0xFF102542),
    glowAccent = Color(0xFF102542),
    textPrimary = Color(0xFF09182B),
    textSecondary = Color(0xFF454545),
    buttonBackground = Color(0xFF102542),
    buttonText = Color(0xFFFFFFFF),
    inactiveRing = Color(0xFFCBD5E1),
    scheduledDot = Color(0xFFD6A83D),
    liveRing = LiveRingEmerald
)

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
