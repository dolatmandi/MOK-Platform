package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

@Immutable
data class MokColorPalette(
    val id: String,
    val nameEn: String,
    val nameFa: String,
    val hexShades: List<String>
) {
    val colors: List<Color> = hexShades.map { parseHexColorOrDefault(it, WarmWhite) }

    fun shadeColor(index: Int): Color = colors[index.coerceIn(0, colors.lastIndex)]
    fun shadeHex(index: Int): String = hexShades[index.coerceIn(0, hexShades.lastIndex)]
}

@Immutable
data class MokThemeSectionDescriptor(
    val id: String,
    val titleFa: String,
    val subtitleFa: String
)

@Immutable
data class MokThemeCardSlotDescriptor(
    val cardId: String,
    val sectionId: String,
    val titleFa: String,
    val descriptionFa: String
)

enum class MokColorResolutionScope(val labelFa: String) {
    DEFAULT("پیش‌فرض MOK"),
    GLOBAL("پالت سراسری"),
    SECTION("تنظیم اختصاصی بخش"),
    CARD("تنظیم اختصاصی کادر")
}

@Immutable
data class MokCardColorOverride(
    val paletteId: String = "",
    val shadeIndex: Int = 5,
    val customHex: String = ""
) {
    val isValid: Boolean
        get() = normalizeHexColor(customHex) != null || MokColorPalettes.findById(paletteId) != null

    fun resolveHex(): String? {
        normalizeHexColor(customHex)?.let { return it }
        val palette = MokColorPalettes.findById(paletteId) ?: return null
        return palette.shadeHex(shadeIndex.coerceIn(0, 5))
    }

    fun resolveColor(): Color? = resolveHex()?.let { parseHexColorOrDefault(it, WarmWhite) }

    fun displayLabelFa(): String {
        normalizeHexColor(customHex)?.let { return "رنگ دلخواه ($it)" }
        val palette = MokColorPalettes.findById(paletteId) ?: return "پیش‌فرض"
        val idx = shadeIndex.coerceIn(0, 5)
        return "${palette.nameFa} • طیف ${idx + 1} (${palette.shadeHex(idx)})"
    }

    fun toJson(): JSONObject = JSONObject().apply {
        if (paletteId.isNotBlank()) put("paletteId", paletteId)
        put("shadeIndex", shadeIndex.coerceIn(0, 5))
        normalizeHexColor(customHex)?.let { put("customHex", it) }
    }

    companion object {
        fun fromPalette(paletteId: String, shadeIndex: Int): MokCardColorOverride =
            MokCardColorOverride(
                paletteId = paletteId.trim().lowercase(),
                shadeIndex = shadeIndex.coerceIn(0, 5),
                customHex = ""
            )

        fun fromCustomHex(rawHex: String): MokCardColorOverride? {
            val normalized = normalizeHexColor(rawHex) ?: return null
            return MokCardColorOverride(paletteId = "", shadeIndex = 0, customHex = normalized)
        }

        fun fromJson(obj: JSONObject?): MokCardColorOverride? {
            if (obj == null) return null
            val customHex = normalizeHexColor(obj.optString("customHex", "")).orEmpty()
            val paletteId = obj.optString("paletteId", "").trim().lowercase()
            val shadeIndex = obj.optInt("shadeIndex", 5).coerceIn(0, 5)
            val candidate = MokCardColorOverride(
                paletteId = if (customHex.isNotEmpty()) "" else paletteId,
                shadeIndex = shadeIndex,
                customHex = customHex
            )
            return candidate.takeIf { it.isValid }
        }
    }
}

@Immutable
data class MokCardThemeConfig(
    val globalOverride: MokCardColorOverride? = null,
    val sectionOverrides: Map<String, MokCardColorOverride> = emptyMap(),
    val cardOverrides: Map<String, MokCardColorOverride> = emptyMap(),
    val updatedAtEpochMs: Long = 0L,
    val updatedBy: String = ""
) {
    val hasAnyCustomization: Boolean
        get() = globalOverride?.isValid == true ||
            sectionOverrides.values.any { it.isValid } ||
            cardOverrides.values.any { it.isValid }

    fun withGlobalOverride(override: MokCardColorOverride?, updatedBy: String = this.updatedBy, nowMs: Long = System.currentTimeMillis()): MokCardThemeConfig =
        copy(
            globalOverride = override?.takeIf { it.isValid },
            updatedAtEpochMs = nowMs,
            updatedBy = updatedBy
        )

    fun withSectionOverride(
        sectionId: String,
        override: MokCardColorOverride?,
        updatedBy: String = this.updatedBy,
        nowMs: Long = System.currentTimeMillis()
    ): MokCardThemeConfig {
        val cleanId = sanitizeThemeKey(sectionId) ?: return this
        val next = sectionOverrides.toMutableMap()
        if (override == null || !override.isValid) {
            next.remove(cleanId)
        } else {
            next[cleanId] = override
        }
        return copy(sectionOverrides = next, updatedAtEpochMs = nowMs, updatedBy = updatedBy)
    }

    fun withCardOverride(
        cardId: String,
        override: MokCardColorOverride?,
        updatedBy: String = this.updatedBy,
        nowMs: Long = System.currentTimeMillis()
    ): MokCardThemeConfig {
        val cleanId = sanitizeThemeKey(cardId) ?: return this
        val next = cardOverrides.toMutableMap()
        if (override == null || !override.isValid) {
            next.remove(cleanId)
        } else {
            next[cleanId] = override
        }
        return copy(cardOverrides = next, updatedAtEpochMs = nowMs, updatedBy = updatedBy)
    }

    fun resetCard(cardId: String, updatedBy: String = this.updatedBy, nowMs: Long = System.currentTimeMillis()): MokCardThemeConfig =
        withCardOverride(cardId, null, updatedBy, nowMs)

    fun resetSection(sectionId: String, updatedBy: String = this.updatedBy, nowMs: Long = System.currentTimeMillis()): MokCardThemeConfig =
        withSectionOverride(sectionId, null, updatedBy, nowMs)

    fun resetAll(updatedBy: String = this.updatedBy, nowMs: Long = System.currentTimeMillis()): MokCardThemeConfig =
        MokCardThemeConfig(
            globalOverride = null,
            sectionOverrides = emptyMap(),
            cardOverrides = emptyMap(),
            updatedAtEpochMs = nowMs,
            updatedBy = updatedBy
        )

    fun toJson(): JSONObject = JSONObject().apply {
        globalOverride?.takeIf { it.isValid }?.let { put("globalOverride", it.toJson()) }
        val sectionsJson = JSONObject()
        sectionOverrides.entries.take(100).forEach { (k, v) ->
            val cleanKey = sanitizeThemeKey(k)
            if (cleanKey != null && v.isValid) {
                sectionsJson.put(cleanKey, v.toJson())
            }
        }
        put("sectionOverrides", sectionsJson)
        val cardsJson = JSONObject()
        cardOverrides.entries.take(200).forEach { (k, v) ->
            val cleanKey = sanitizeThemeKey(k)
            if (cleanKey != null && v.isValid) {
                cardsJson.put(cleanKey, v.toJson())
            }
        }
        put("cardOverrides", cardsJson)
        put("updatedAtEpochMs", updatedAtEpochMs)
        if (updatedBy.isNotBlank()) put("updatedBy", updatedBy.take(120))
    }

    companion object {
        fun fromJson(obj: JSONObject?): MokCardThemeConfig? {
            if (obj == null || obj.length() == 0) return null
            val global = MokCardColorOverride.fromJson(obj.optJSONObject("globalOverride"))
            val sections = LinkedHashMap<String, MokCardColorOverride>()
            obj.optJSONObject("sectionOverrides")?.let { secObj ->
                val keys = secObj.keys()
                while (keys.hasNext() && sections.size < 100) {
                    val key = sanitizeThemeKey(keys.next()) ?: continue
                    MokCardColorOverride.fromJson(secObj.optJSONObject(key))?.let { sections[key] = it }
                }
            }
            val cards = LinkedHashMap<String, MokCardColorOverride>()
            obj.optJSONObject("cardOverrides")?.let { cardObj ->
                val keys = cardObj.keys()
                while (keys.hasNext() && cards.size < 200) {
                    val key = sanitizeThemeKey(keys.next()) ?: continue
                    MokCardColorOverride.fromJson(cardObj.optJSONObject(key))?.let { cards[key] = it }
                }
            }
            return MokCardThemeConfig(
                globalOverride = global,
                sectionOverrides = sections,
                cardOverrides = cards,
                updatedAtEpochMs = obj.optLong("updatedAtEpochMs", 0L),
                updatedBy = obj.optString("updatedBy", "").take(120)
            )
        }

        fun fromRawJson(raw: String?): MokCardThemeConfig? {
            if (raw.isNullOrBlank()) return null
            return runCatching { fromJson(JSONObject(raw)) }.getOrNull()
        }
    }
}

@Immutable
data class ResolvedMokCardColors(
    val isCustomized: Boolean,
    val scope: MokColorResolutionScope,
    val containerColor: Color,
    val containerSecondaryColor: Color,
    val primaryTextColor: Color,
    val secondaryTextColor: Color,
    val borderColor: Color,
    val accentColor: Color,
    val badgeContainerColor: Color,
    val badgeContentColor: Color,
    val iconTintColor: Color,
    val isDarkSurface: Boolean,
    val contrastRatio: Double,
    val resolvedHex: String
)

object MokColorPalettes {
    val midnightEmerald = MokColorPalette(
        id = "midnight_emerald",
        nameEn = "Midnight Emerald",
        nameFa = "زمرد نیمه‌شب",
        hexShades = listOf("#071D16", "#0E3B2E", "#174D38", "#2E7D5B", "#5EBE97", "#D6F7E8")
    )
    val sunsetCoral = MokColorPalette(
        id = "sunset_coral",
        nameEn = "Sunset Coral",
        nameFa = "مرجانی غروب",
        hexShades = listOf("#351016", "#A52E36", "#E25454", "#FF806A", "#FFB29D", "#FFE5DE")
    )
    val arcticIce = MokColorPalette(
        id = "arctic_ice",
        nameEn = "Arctic Ice",
        nameFa = "یخ قطبی",
        hexShades = listOf("#0B2A3D", "#104E6F", "#1E7EA0", "#4DB6D6", "#A9E4F7", "#E6F8FF")
    )
    val royalSapphire = MokColorPalette(
        id = "royal_sapphire",
        nameEn = "Royal Sapphire",
        nameFa = "یاقوت کبود سلطنتی",
        hexShades = listOf("#091747", "#0D2C8E", "#1746A2", "#3B82F6", "#7DB2FF", "#E6F0FF")
    )
    val champagneGold = MokColorPalette(
        id = "champagne_gold",
        nameEn = "Champagne Gold",
        nameFa = "طلایی شامپاینی",
        hexShades = listOf("#2E1A05", "#5C3311", "#A66B2E", "#D1A450", "#F2D7A4", "#FFF5E1")
    )
    val dustyRose = MokColorPalette(
        id = "dusty_rose",
        nameEn = "Dusty Rose",
        nameFa = "رز غبارآلود",
        hexShades = listOf("#381A27", "#6E2D40", "#98546D", "#C27C92", "#E7A9BA", "#F7E4E9")
    )
    val cyberLime = MokColorPalette(
        id = "cyber_lime",
        nameEn = "Cyber Lime",
        nameFa = "لیمو نئونی",
        hexShades = listOf("#0B1405", "#1F3D0D", "#4A7C0E", "#8FD728", "#C7F45B", "#EAFED6")
    )
    val tealOcean = MokColorPalette(
        id = "teal_ocean",
        nameEn = "Teal Ocean",
        nameFa = "فیروزه‌ای اقیانوسی",
        hexShades = listOf("#062C30", "#0B6B6E", "#0FA3A8", "#2ED4C7", "#82ECE4", "#D9FAF6")
    )
    val amethyst = MokColorPalette(
        id = "amethyst",
        nameEn = "Amethyst",
        nameFa = "آمتیست",
        hexShades = listOf("#24103D", "#4B1E7A", "#7038A5", "#A56DE2", "#D6B6F5", "#F3E8FF")
    )
    val burntCopper = MokColorPalette(
        id = "burnt_copper",
        nameEn = "Burnt Copper",
        nameFa = "مس سوخته",
        hexShades = listOf("#3B1F0E", "#6A2E14", "#A14E22", "#D2693C", "#E8A067", "#FCE9D8")
    )

    val all: List<MokColorPalette> = listOf(
        midnightEmerald,
        sunsetCoral,
        arcticIce,
        royalSapphire,
        champagneGold,
        dustyRose,
        cyberLime,
        tealOcean,
        amethyst,
        burntCopper
    )

    private val byId: Map<String, MokColorPalette> = all.associateBy { it.id }

    fun findById(id: String?): MokColorPalette? = id?.trim()?.lowercase()?.let { byId[it] }
}

object MokThemeSections {
    const val ACCESS = "access"
    const val ORGANIZATIONS = "organizations"
    const val WORKSHOPS = "workshops"
    const val GROUP_PERFORMANCE = "group_performance"
    const val NEWS = "news"
    const val PROFILE = "profile"
    const val ADMIN = "admin"
    const val PERFORMANCES = "performances"
    const val CLUBS = "clubs"
    const val BARG_RIZAN = "barg_rizan"
    const val STORES = "stores"
    const val BTMO_EDUCATION = "btmo_education"
    const val PAYKARHA = "paykarha"

    val all: List<MokThemeSectionDescriptor> = listOf(
        MokThemeSectionDescriptor(ACCESS, "صفحه اصلی و دسترسی‌ها", "کادرها و بنرهای صفحه نخست MOK"),
        MokThemeSectionDescriptor(ORGANIZATIONS, "تشکل‌ها", "دسته‌بندی تشکل‌ها و صفحات پنج‌گانه تشکل‌ها"),
        MokThemeSectionDescriptor(WORKSHOPS, "کارگاه‌ها و برنامه‌ها", "رویدادها، کارگاه‌های آموزشی و برنامه‌ها"),
        MokThemeSectionDescriptor(GROUP_PERFORMANCE, "گروه‌نوازی و جشنواره‌ها", "جشنواره شب‌های موسیقی کرمانشاه و گروه‌نوازی"),
        MokThemeSectionDescriptor(NEWS, "اخبار و اطلاعیه‌ها", "فید یکپارچه اخبار و کارت‌های اطلاع‌رسانی"),
        MokThemeSectionDescriptor(PROFILE, "پروفایل کاربری", "اطلاعات کاربری، عضویت‌ها و تنظیمات حساب"),
        MokThemeSectionDescriptor(ADMIN, "پنل مدیریت", "داشبورد مدیریت MOK و کارت‌های آماری"),
        MokThemeSectionDescriptor(PERFORMANCES, "اجراها و تالارها", "تالارها، صحنه‌های اجرا و فضاهای هنری"),
        MokThemeSectionDescriptor(CLUBS, "کلوب‌ها و سرای نوازندگان", "کلوب‌های سبک موسیقی و خانه‌های ساز"),
        MokThemeSectionDescriptor(BARG_RIZAN, "برگ‌ریزان", "آرشیو ویدئویی و آثار هنری برگ‌ریزان"),
        MokThemeSectionDescriptor(STORES, "فروشگاه‌ها و خدمات", "فروشگاه‌های ساز و خدمات تخصصی موسیقی"),
        MokThemeSectionDescriptor(BTMO_EDUCATION, "آموزش موسیقی و معرفی BTMO", "صفحه معرفی BTMO و ویدئوهای آموزشی"),
        MokThemeSectionDescriptor(PAYKARHA, "پای‌کارها و پویش‌ها", "پویش‌ها، پیشنهادات و فعالیت‌های مشارکتی")
    )

    fun sectionIdForRoute(route: String?): String {
        val clean = route?.substringBefore("?")?.substringBefore("/")?.trim().orEmpty()
        return when (clean) {
            "access", "landing", "search", "notifications", "support_tickets", "contact" -> ACCESS
            "org_tracks", "sector_student", "sector_university", "azad_kanoon",
            "sector_civic", "sector_musicians", "sector_independent", "community",
            "community_group", "org", "colorful_portals", "golden_angels_portal",
            "atlas_portal", "ambassador_portal", "angels_skill_center" -> ORGANIZATIONS
            "programs", "workshop", "event", "chairs", "clinic_music", "talent_plan" -> WORKSHOPS
            "event_hub", "band", "band_detail" -> GROUP_PERFORMANCE
            "news" -> NEWS
            "profile", "student_onboarding", "smart_membership", "community_onboarding" -> PROFILE
            "admin" -> ADMIN
            "performances", "venue", "artist" -> PERFORMANCES
            "clubs", "saraye_navazandegan", "house", "instrument" -> CLUBS
            "barg_rizan", "video", "notable_members" -> BARG_RIZAN
            "stores", "store", "product", "music_services", "arc_music", "arc_sub", "arc_core" -> STORES
            "about_btmo", "btmo_subpage", "positions", "position" -> BTMO_EDUCATION
            "paykarha", "campaigns", "campaign", "oun_ba_man", "suggestions" -> PAYKARHA
            else -> ACCESS
        }
    }
}

object MokThemeCardSlots {
    val all: List<MokThemeCardSlotDescriptor> = listOf(
        MokThemeCardSlotDescriptor("hero_banner", MokThemeSections.ACCESS, "بنر بالای صفحات (سراسری)", "کادر هدر بالای صفحاتی که از بنر قهرمان استفاده می‌کنند"),
        MokThemeCardSlotDescriptor("org_intro_student", MokThemeSections.ORGANIZATIONS, "کادر معرفی تشکل دانش‌آموزی", "کارت معرفی و ویدئوی تشکل موسیقی دانش‌آموزی"),
        MokThemeCardSlotDescriptor("org_intro_university", MokThemeSections.ORGANIZATIONS, "کادر معرفی تشکل دانشجویی", "کارت معرفی و ویدئوی تشکل موسیقی دانشجویی"),
        MokThemeCardSlotDescriptor("org_intro_civic", MokThemeSections.ORGANIZATIONS, "کادر معرفی تشکل شهروندی", "کارت معرفی و ویدئوی تشکل موسیقی شهروندی"),
        MokThemeCardSlotDescriptor("org_intro_musicians", MokThemeSections.ORGANIZATIONS, "کادر معرفی تشکل فعالین موسیقی", "کارت معرفی و ویدئوی تشکل فعالین حوزه موسیقی"),
        MokThemeCardSlotDescriptor("org_intro_independent", MokThemeSections.ORGANIZATIONS, "کادر معرفی بخش مستقل", "کارت معرفی و ویدئوی بخش مستقل موسیقی"),
        MokThemeCardSlotDescriptor("group_music_nights_banner", MokThemeSections.GROUP_PERFORMANCE, "بنر شب‌های موسیقی کرمانشاه", "کادر مرکزی رویداد جشنواره شب‌های موسیقی کرمانشاه"),
        MokThemeCardSlotDescriptor("workshop_btmo_education_card", MokThemeSections.WORKSHOPS, "کادر آموزش موسیقی BTMO", "کارت هدایت به بخش آموزش موسیقی BTMO در کارگاه‌ها"),
        MokThemeCardSlotDescriptor("news_featured_card", MokThemeSections.NEWS, "کادر خبر ویژه / اول", "کارت اصلی اخبار در صفحه اخبار و اطلاعیه‌ها"),
        MokThemeCardSlotDescriptor("profile_identity_card", MokThemeSections.PROFILE, "کادر هویت کاربر در پروفایل", "کارت مشخصات و نقش کاربر در صفحه پروفایل"),
        MokThemeCardSlotDescriptor("profile_memberships_card", MokThemeSections.PROFILE, "کادر عضویت‌های من در پروفایل", "کارت نمایش تشکل‌ها، کلوب‌ها و خانه‌های عضویت کاربر"),
        MokThemeCardSlotDescriptor("admin_overview_card", MokThemeSections.ADMIN, "کادر نمای کلی پنل مدیریت", "کارت‌های خلاصه وضعیت و آمار در پنل مدیریت"),
        MokThemeCardSlotDescriptor("btmo_showcase_card", MokThemeSections.BTMO_EDUCATION, "کادر معرفی و ویدئوی BTMO", "کارت اصلی معرفی سیستم آموزشی BTMO")
    )
}

val LocalMokCardThemeConfig = compositionLocalOf { MokCardThemeConfig() }
val LocalMokSectionId = compositionLocalOf { MokThemeSections.ACCESS }
val LocalMokResolvedCardColors = compositionLocalOf<ResolvedMokCardColors?> { null }

private val THEME_KEY_REGEX = Regex("^[a-zA-Z0-9_:\\-]{1,80}$")
private val HEX_6_REGEX = Regex("^#?[0-9a-fA-F]{6}$")

fun sanitizeThemeKey(raw: String?): String? {
    val clean = raw?.trim().orEmpty()
    if (clean.isEmpty() || !THEME_KEY_REGEX.matches(clean)) return null
    return clean
}

fun normalizeHexColor(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (!HEX_6_REGEX.matches(trimmed)) return null
    val body = trimmed.removePrefix("#").uppercase()
    return "#$body"
}

fun parseHexColorOrDefault(rawHex: String?, fallback: Color): Color {
    val normalized = normalizeHexColor(rawHex) ?: return fallback
    val rgb = normalized.removePrefix("#").toLongOrNull(16) ?: return fallback
    return Color(0xFF000000L or rgb)
}

fun colorToHex(color: Color): String {
    val r = (color.red * 255f).toInt().coerceIn(0, 255)
    val g = (color.green * 255f).toInt().coerceIn(0, 255)
    val b = (color.blue * 255f).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}

/**
 * WCAG 2.1 relative luminance for an sRGB color (0.0 = black, 1.0 = white).
 */
fun wcagRelativeLuminance(color: Color): Double {
    fun linearize(channel: Float): Double {
        val c = channel.toDouble().coerceIn(0.0, 1.0)
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * linearize(color.red) +
        0.7152 * linearize(color.green) +
        0.0722 * linearize(color.blue)
}

/**
 * WCAG 2.1 contrast ratio between two colors (1.0 .. 21.0).
 */
fun wcagContrastRatio(foreground: Color, background: Color): Double {
    val l1 = wcagRelativeLuminance(foreground)
    val l2 = wcagRelativeLuminance(background)
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05) / (darker + 0.05)
}

private fun blendColor(a: Color, b: Color, ratioB: Float): Color {
    val t = ratioB.coerceIn(0f, 1f)
    val inv = 1f - t
    return Color(
        red = (a.red * inv + b.red * t).coerceIn(0f, 1f),
        green = (a.green * inv + b.green * t).coerceIn(0f, 1f),
        blue = (a.blue * inv + b.blue * t).coerceIn(0f, 1f),
        alpha = 1f
    )
}

/**
 * Layered 4-level card & section color resolver:
 * 1. Individual card override (`cardId`, or `"$sectionId:$cardId"`)
 * 2. Section / page override (`sectionId`)
 * 3. Global default palette override
 * 4. MOK default theme color
 */
fun resolveMokCardColors(
    config: MokCardThemeConfig,
    sectionId: String? = null,
    cardId: String? = null,
    defaultContainerColor: Color = WarmWhite,
    defaultAccentColor: Color = GoldAccent
): ResolvedMokCardColors {
    val cleanSection = sanitizeThemeKey(sectionId)
    val cleanCard = sanitizeThemeKey(cardId)

    val scopedCardOverride = if (cleanSection != null && cleanCard != null) {
        config.cardOverrides["$cleanSection:$cleanCard"]?.takeIf { it.isValid }
    } else null
    val directCardOverride = cleanCard?.let { config.cardOverrides[it]?.takeIf { o -> o.isValid } }
    val sectionOverride = cleanSection?.let { config.sectionOverrides[it]?.takeIf { o -> o.isValid } }
    val globalOverride = config.globalOverride?.takeIf { it.isValid }

    val (scope, chosenOverride) = when {
        scopedCardOverride != null -> MokColorResolutionScope.CARD to scopedCardOverride
        directCardOverride != null -> MokColorResolutionScope.CARD to directCardOverride
        sectionOverride != null -> MokColorResolutionScope.SECTION to sectionOverride
        globalOverride != null -> MokColorResolutionScope.GLOBAL to globalOverride
        else -> MokColorResolutionScope.DEFAULT to null
    }

    val container = chosenOverride?.resolveColor() ?: defaultContainerColor
    val isCustomized = chosenOverride != null
    val resolvedHex = chosenOverride?.resolveHex() ?: colorToHex(container)

    val lightInk = Color(0xFFFFFFFF)
    val warmDarkInk = Color(0xFF16120D)
    val pureDarkInk = Color(0xFF000000)
    val contrastWithLight = wcagContrastRatio(lightInk, container)
    val contrastWithPureDark = wcagContrastRatio(pureDarkInk, container)
    val isDarkSurface = contrastWithLight >= contrastWithPureDark

    val darkInk = if (wcagContrastRatio(warmDarkInk, container) >= 4.5) warmDarkInk else pureDarkInk
    val primaryText = if (isDarkSurface) lightInk else darkInk
    val secondaryText = if (isDarkSurface) {
        lightInk.copy(alpha = 0.88f)
    } else {
        if (wcagContrastRatio(Color(0xFF3E342A), container) >= 4.5) Color(0xFF3E342A) else pureDarkInk.copy(alpha = 0.88f)
    }
    val bestContrast = wcagContrastRatio(primaryText, container)

    val secondaryContainer = if (isDarkSurface) {
        blendColor(container, Color.White, 0.10f)
    } else {
        blendColor(container, Color.Black, 0.04f)
    }

    val palette = chosenOverride?.let { MokColorPalettes.findById(it.paletteId) }
    val accent = when {
        palette != null && isDarkSurface -> palette.shadeColor(4)
        palette != null && !isDarkSurface -> palette.shadeColor(1)
        isCustomized && isDarkSurface -> blendColor(container, Color.White, 0.65f)
        isCustomized && !isDarkSurface -> blendColor(container, Color.Black, 0.52f)
        else -> defaultAccentColor
    }

    val border = if (isDarkSurface) {
        accent.copy(alpha = 0.58f)
    } else {
        accent.copy(alpha = 0.42f)
    }

    val badgeBg = if (isDarkSurface) {
        Color.White.copy(alpha = 0.16f)
    } else {
        accent.copy(alpha = 0.14f)
    }
    val badgeFg = if (isDarkSurface) {
        lightInk
    } else {
        // Ensure badge text also keeps high contrast against light surface
        if (wcagContrastRatio(accent, container) >= 4.5) accent else darkInk
    }
    val iconTint = if (isDarkSurface) {
        if (wcagContrastRatio(accent, container) >= 3.5) accent else lightInk
    } else {
        if (wcagContrastRatio(accent, container) >= 3.5) accent else darkInk
    }

    return ResolvedMokCardColors(
        isCustomized = isCustomized,
        scope = scope,
        containerColor = container,
        containerSecondaryColor = secondaryContainer,
        primaryTextColor = primaryText,
        secondaryTextColor = secondaryText,
        borderColor = border,
        accentColor = accent,
        badgeContainerColor = badgeBg,
        badgeContentColor = badgeFg,
        iconTintColor = iconTint,
        isDarkSurface = isDarkSurface,
        contrastRatio = bestContrast,
        resolvedHex = resolvedHex
    )
}
