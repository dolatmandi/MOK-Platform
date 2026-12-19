package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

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
    CARD("تنظیم اختصاصی جزء")
}

enum class MokColorPropertyRole(
    val key: String,
    val titleFa: String,
    val shortTitleFa: String
) {
    SURFACE("surface", "رنگ سطح / کادر", "سطح"),
    BACKGROUND("background", "رنگ پس‌زمینه", "پس‌زمینه"),
    TITLE("title", "رنگ عنوان", "عنوان"),
    SUBTITLE("subtitle", "رنگ زیرعنوان", "زیرعنوان"),
    TEXT("text", "رنگ متن", "متن"),
    BORDER("border", "رنگ حاشیه", "حاشیه"),
    ICON("icon", "رنگ آیکون", "آیکون"),
    BUTTON("button", "رنگ دکمه", "دکمه"),
    BUTTON_TEXT("buttonText", "رنگ متن دکمه", "متن دکمه"),
    SELECTED("selected", "رنگ حالت انتخاب‌شده", "انتخاب‌شده"),
    UNSELECTED("unselected", "رنگ حالت انتخاب‌نشده", "انتخاب‌نشده"),
    PRESSED("pressed", "رنگ فشرده‌شده / هاور", "فشرده/هاور"),
    GRADIENT("gradient", "رنگ گرادیانت", "گرادیانت");

    companion object {
        val ALL_STANDARD_ROLES: List<MokColorPropertyRole> = listOf(
            SURFACE,
            BACKGROUND,
            TITLE,
            SUBTITLE,
            TEXT,
            BORDER,
            ICON,
            BUTTON,
            BUTTON_TEXT,
            SELECTED,
            UNSELECTED,
            PRESSED,
            GRADIENT
        )
    }
}

@Immutable
data class MokCardColorOverride(
    val paletteId: String = "",
    val shadeIndex: Int = 5,
    val customHex: String = "",
    val backgroundHex: String = "",
    val surfaceHex: String = "",
    val titleHex: String = "",
    val subtitleHex: String = "",
    val textHex: String = "",
    val borderHex: String = "",
    val iconHex: String = "",
    val buttonHex: String = "",
    val buttonTextHex: String = "",
    val selectedHex: String = "",
    val unselectedHex: String = "",
    val pressedHex: String = "",
    val gradientColors: List<String> = emptyList(),
    val gradientAngleDeg: Int = 90
) {
    private fun cleanGradientList(): List<String> =
        gradientColors.mapNotNull { normalizeHexColor(it) }.take(4)

    val hasValidGradient: Boolean
        get() = cleanGradientList().size >= 2

    val hasPrimarySurfaceFill: Boolean
        get() = normalizeHexColor(surfaceHex) != null ||
            normalizeHexColor(backgroundHex) != null ||
            normalizeHexColor(customHex) != null ||
            MokColorPalettes.findById(paletteId) != null ||
            hasValidGradient

    val hasAnyRoleColor: Boolean
        get() = listOf(
            backgroundHex,
            surfaceHex,
            titleHex,
            subtitleHex,
            textHex,
            borderHex,
            iconHex,
            buttonHex,
            buttonTextHex,
            selectedHex,
            unselectedHex,
            pressedHex
        ).any { normalizeHexColor(it) != null } || hasValidGradient

    val isValid: Boolean
        get() = normalizeHexColor(customHex) != null ||
            MokColorPalettes.findById(paletteId) != null ||
            hasAnyRoleColor

    fun resolvePrimaryContainerHex(): String? {
        normalizeHexColor(surfaceHex)?.let { return it }
        normalizeHexColor(backgroundHex)?.let { return it }
        normalizeHexColor(customHex)?.let { return it }
        val palette = MokColorPalettes.findById(paletteId)
        if (palette != null) {
            return palette.shadeHex(shadeIndex.coerceIn(0, 5))
        }
        return cleanGradientList().firstOrNull()
    }

    fun resolveHex(): String? {
        resolvePrimaryContainerHex()?.let { return it }
        return listOf(
            buttonHex,
            selectedHex,
            titleHex,
            textHex,
            subtitleHex,
            borderHex,
            iconHex,
            buttonTextHex,
            unselectedHex,
            pressedHex
        ).firstNotNullOfOrNull { normalizeHexColor(it) }
    }

    fun resolveColor(): Color? = resolveHex()?.let { parseHexColorOrDefault(it, WarmWhite) }

    fun hexForRole(role: MokColorPropertyRole): String? = when (role) {
        MokColorPropertyRole.SURFACE -> {
            normalizeHexColor(surfaceHex)
                ?: normalizeHexColor(customHex)
                ?: MokColorPalettes.findById(paletteId)?.shadeHex(shadeIndex.coerceIn(0, 5))
        }
        MokColorPropertyRole.BACKGROUND -> normalizeHexColor(backgroundHex)
        MokColorPropertyRole.TITLE -> normalizeHexColor(titleHex)
        MokColorPropertyRole.SUBTITLE -> normalizeHexColor(subtitleHex)
        MokColorPropertyRole.TEXT -> normalizeHexColor(textHex)
        MokColorPropertyRole.BORDER -> normalizeHexColor(borderHex)
        MokColorPropertyRole.ICON -> normalizeHexColor(iconHex)
        MokColorPropertyRole.BUTTON -> normalizeHexColor(buttonHex)
        MokColorPropertyRole.BUTTON_TEXT -> normalizeHexColor(buttonTextHex)
        MokColorPropertyRole.SELECTED -> normalizeHexColor(selectedHex)
        MokColorPropertyRole.UNSELECTED -> normalizeHexColor(unselectedHex)
        MokColorPropertyRole.PRESSED -> normalizeHexColor(pressedHex)
        MokColorPropertyRole.GRADIENT -> cleanGradientList().firstOrNull()
    }

    fun withRoleHex(role: MokColorPropertyRole, rawHex: String?): MokCardColorOverride {
        val hex = normalizeHexColor(rawHex).orEmpty()
        return when (role) {
            MokColorPropertyRole.SURFACE -> copy(
                paletteId = "",
                shadeIndex = 0,
                customHex = hex,
                surfaceHex = hex
            )
            MokColorPropertyRole.BACKGROUND -> copy(backgroundHex = hex)
            MokColorPropertyRole.TITLE -> copy(titleHex = hex)
            MokColorPropertyRole.SUBTITLE -> copy(subtitleHex = hex)
            MokColorPropertyRole.TEXT -> copy(textHex = hex)
            MokColorPropertyRole.BORDER -> copy(borderHex = hex)
            MokColorPropertyRole.ICON -> copy(iconHex = hex)
            MokColorPropertyRole.BUTTON -> copy(buttonHex = hex)
            MokColorPropertyRole.BUTTON_TEXT -> copy(buttonTextHex = hex)
            MokColorPropertyRole.SELECTED -> copy(selectedHex = hex)
            MokColorPropertyRole.UNSELECTED -> copy(unselectedHex = hex)
            MokColorPropertyRole.PRESSED -> copy(pressedHex = hex)
            MokColorPropertyRole.GRADIENT -> {
                if (hex.isEmpty()) {
                    copy(gradientColors = emptyList())
                } else {
                    val current = cleanGradientList().toMutableList()
                    if (current.isEmpty()) {
                        current.add(hex)
                        current.add(colorToHex(blendColor(parseHexColorOrDefault(hex, WarmWhite), LuxuryBlack, 0.35f)))
                    } else {
                        current[0] = hex
                    }
                    copy(gradientColors = current.take(4))
                }
            }
        }
    }

    fun withRolePalette(role: MokColorPropertyRole, paletteId: String, shadeIndex: Int): MokCardColorOverride {
        val cleanPaletteId = paletteId.trim().lowercase()
        val palette = MokColorPalettes.findById(cleanPaletteId) ?: return this
        val idx = shadeIndex.coerceIn(0, 5)
        val hex = palette.shadeHex(idx)
        return when (role) {
            MokColorPropertyRole.SURFACE -> copy(
                paletteId = cleanPaletteId,
                shadeIndex = idx,
                customHex = "",
                surfaceHex = ""
            )
            else -> withRoleHex(role, hex)
        }
    }

    fun withGradient(colors: List<String>, angleDeg: Int = gradientAngleDeg): MokCardColorOverride {
        val clean = colors.mapNotNull { normalizeHexColor(it) }.take(4)
        return copy(
            gradientColors = clean,
            gradientAngleDeg = ((angleDeg % 360) + 360) % 360
        )
    }

    fun clearGradient(): MokCardColorOverride = copy(gradientColors = emptyList())

    fun activeRoleCount(): Int {
        var count = 0
        if (normalizeHexColor(surfaceHex) != null || normalizeHexColor(customHex) != null || MokColorPalettes.findById(paletteId) != null) count++
        if (normalizeHexColor(backgroundHex) != null) count++
        if (normalizeHexColor(titleHex) != null) count++
        if (normalizeHexColor(subtitleHex) != null) count++
        if (normalizeHexColor(textHex) != null) count++
        if (normalizeHexColor(borderHex) != null) count++
        if (normalizeHexColor(iconHex) != null) count++
        if (normalizeHexColor(buttonHex) != null) count++
        if (normalizeHexColor(buttonTextHex) != null) count++
        if (normalizeHexColor(selectedHex) != null) count++
        if (normalizeHexColor(unselectedHex) != null) count++
        if (normalizeHexColor(pressedHex) != null) count++
        if (hasValidGradient) count++
        return count
    }

    fun displayLabelFa(): String {
        val roleCount = activeRoleCount()
        if (hasValidGradient && roleCount <= 1) {
            val g = cleanGradientList()
            return "گرادیانت ${g.size} رنگ (${g.joinToString(" ← ")})"
        }
        normalizeHexColor(surfaceHex)?.let {
            return if (roleCount > 1) "رنگ سطح $it (+${roleCount - 1} تنظیم)" else "رنگ دلخواه ($it)"
        }
        normalizeHexColor(customHex)?.let {
            return if (roleCount > 1) "رنگ دلخواه $it (+${roleCount - 1} تنظیم)" else "رنگ دلخواه ($it)"
        }
        val palette = MokColorPalettes.findById(paletteId)
        if (palette != null) {
            val idx = shadeIndex.coerceIn(0, 5)
            val base = "${palette.nameFa} • طیف ${idx + 1} (${palette.shadeHex(idx)})"
            return if (roleCount > 1) "$base (+${roleCount - 1} تنظیم)" else base
        }
        val firstHex = resolveHex() ?: return "پیش‌فرض"
        return if (roleCount > 1) "$roleCount ویژگی رنگی ($firstHex)" else "رنگ ویژگی ($firstHex)"
    }

    fun toJson(): JSONObject = JSONObject().apply {
        if (paletteId.isNotBlank()) put("paletteId", paletteId)
        put("shadeIndex", shadeIndex.coerceIn(0, 5))
        normalizeHexColor(customHex)?.let { put("customHex", it) }
        normalizeHexColor(backgroundHex)?.let { put("backgroundHex", it) }
        normalizeHexColor(surfaceHex)?.let { put("surfaceHex", it) }
        normalizeHexColor(titleHex)?.let { put("titleHex", it) }
        normalizeHexColor(subtitleHex)?.let { put("subtitleHex", it) }
        normalizeHexColor(textHex)?.let { put("textHex", it) }
        normalizeHexColor(borderHex)?.let { put("borderHex", it) }
        normalizeHexColor(iconHex)?.let { put("iconHex", it) }
        normalizeHexColor(buttonHex)?.let { put("buttonHex", it) }
        normalizeHexColor(buttonTextHex)?.let { put("buttonTextHex", it) }
        normalizeHexColor(selectedHex)?.let { put("selectedHex", it) }
        normalizeHexColor(unselectedHex)?.let { put("unselectedHex", it) }
        normalizeHexColor(pressedHex)?.let { put("pressedHex", it) }
        val cleanGrad = cleanGradientList()
        if (cleanGrad.size >= 2) {
            put("gradientColors", JSONArray(cleanGrad))
            put("gradientAngleDeg", ((gradientAngleDeg % 360) + 360) % 360)
        }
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
            val gradArray = obj.optJSONArray("gradientColors")
            val gradColors = buildList {
                if (gradArray != null) {
                    for (i in 0 until minOf(gradArray.length(), 4)) {
                        normalizeHexColor(gradArray.optString(i, ""))?.let { add(it) }
                    }
                }
            }
            val candidate = MokCardColorOverride(
                paletteId = if (customHex.isNotEmpty()) "" else paletteId,
                shadeIndex = shadeIndex,
                customHex = customHex,
                backgroundHex = normalizeHexColor(obj.optString("backgroundHex", "")).orEmpty(),
                surfaceHex = normalizeHexColor(obj.optString("surfaceHex", "")).orEmpty(),
                titleHex = normalizeHexColor(obj.optString("titleHex", "")).orEmpty(),
                subtitleHex = normalizeHexColor(obj.optString("subtitleHex", "")).orEmpty(),
                textHex = normalizeHexColor(obj.optString("textHex", "")).orEmpty(),
                borderHex = normalizeHexColor(obj.optString("borderHex", "")).orEmpty(),
                iconHex = normalizeHexColor(obj.optString("iconHex", "")).orEmpty(),
                buttonHex = normalizeHexColor(obj.optString("buttonHex", "")).orEmpty(),
                buttonTextHex = normalizeHexColor(obj.optString("buttonTextHex", "")).orEmpty(),
                selectedHex = normalizeHexColor(obj.optString("selectedHex", "")).orEmpty(),
                unselectedHex = normalizeHexColor(obj.optString("unselectedHex", "")).orEmpty(),
                pressedHex = normalizeHexColor(obj.optString("pressedHex", "")).orEmpty(),
                gradientColors = gradColors,
                gradientAngleDeg = obj.optInt("gradientAngleDeg", 90)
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

    fun withGlobalOverride(
        override: MokCardColorOverride?,
        updatedBy: String = this.updatedBy,
        nowMs: Long = System.currentTimeMillis()
    ): MokCardThemeConfig = copy(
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
        sectionOverrides.entries.take(1000).forEach { (k, v) ->
            val cleanKey = sanitizeThemeKey(k)
            if (cleanKey != null && v.isValid) {
                sectionsJson.put(cleanKey, v.toJson())
            }
        }
        put("sectionOverrides", sectionsJson)
        val cardsJson = JSONObject()
        cardOverrides.entries.take(2500).forEach { (k, v) ->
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
                while (keys.hasNext() && sections.size < 1000) {
                    val key = sanitizeThemeKey(keys.next()) ?: continue
                    MokCardColorOverride.fromJson(secObj.optJSONObject(key))?.let { sections[key] = it }
                }
            }
            val cards = LinkedHashMap<String, MokCardColorOverride>()
            obj.optJSONObject("cardOverrides")?.let { cardObj ->
                val keys = cardObj.keys()
                while (keys.hasNext() && cards.size < 2500) {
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
    val resolvedHex: String,
    val backgroundColor: Color = containerColor,
    val titleColor: Color = primaryTextColor,
    val subtitleColor: Color = secondaryTextColor,
    val buttonColor: Color = accentColor,
    val buttonContentColor: Color = badgeContentColor,
    val selectedColor: Color = accentColor,
    val unselectedColor: Color = secondaryTextColor,
    val pressedColor: Color = containerSecondaryColor,
    val gradientColors: List<Color> = emptyList(),
    val gradientAngleDeg: Int = 90,
    val hasCustomGradient: Boolean = false,
    val hasSurfaceOverride: Boolean = isCustomized,
    val hasBackgroundOverride: Boolean = false,
    val hasBorderOverride: Boolean = false,
    val hasButtonOverride: Boolean = false,
    val hasTitleOverride: Boolean = false,
    val hasSubtitleOverride: Boolean = false,
    val hasTextOverride: Boolean = false,
    val hasIconOverride: Boolean = false,
    val hasSelectedOverride: Boolean = false,
    val hasUnselectedOverride: Boolean = false,
    val hasPressedOverride: Boolean = false,
    val readabilityWarning: Boolean = contrastRatio < 4.5
) {
    fun surfaceGradientBrush(): Brush? {
        if (!hasCustomGradient || gradientColors.size < 2) return null
        return angledLinearGradient(gradientColors, gradientAngleDeg)
    }

    fun surfaceBrushOrColor(): Brush {
        surfaceGradientBrush()?.let { return it }
        return Brush.verticalGradient(listOf(containerColor, containerColor))
    }
}

fun angledLinearGradient(colors: List<Color>, angleDeg: Int): Brush {
    val safeColors = if (colors.size >= 2) colors else listOf(colors.firstOrNull() ?: WarmWhite, WarmWhite)
    val rad = (((angleDeg % 360) + 360) % 360) * (PI / 180.0)
    val dx = cos(rad).toFloat()
    val dy = sin(rad).toFloat()
    return Brush.linearGradient(
        colors = safeColors,
        start = Offset(if (dx >= 0f) 0f else Float.POSITIVE_INFINITY, if (dy >= 0f) 0f else Float.POSITIVE_INFINITY),
        end = Offset(if (dx >= 0f) Float.POSITIVE_INFINITY else 0f, if (dy >= 0f) Float.POSITIVE_INFINITY else 0f)
    )
}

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
        MokThemeSectionDescriptor(ACCESS, "صفحه اصلی و دسترسی‌ها", "کادرها، نوارها و بنرهای سراسری MOK"),
        MokThemeSectionDescriptor(ORGANIZATIONS, "تشکل‌ها", "دسته‌بندی تشکل‌ها، انجمن‌ها و صفحات پنج‌گانه"),
        MokThemeSectionDescriptor(WORKSHOPS, "کارگاه‌ها و برنامه‌ها", "رویدادها، کارگاه‌های آموزشی، کرسی‌ها و کلینیک موزیک"),
        MokThemeSectionDescriptor(GROUP_PERFORMANCE, "گروه‌نوازی و جشنواره‌ها", "جشنواره شب‌های موسیقی کرمانشاه و گروه‌نوازی"),
        MokThemeSectionDescriptor(NEWS, "اخبار و اطلاعیه‌ها", "فید یکپارچه اخبار و کارت‌های اطلاع‌رسانی"),
        MokThemeSectionDescriptor(PROFILE, "پروفایل کاربری", "اطلاعات کاربری، عضویت هوشمند و تنظیمات حساب"),
        MokThemeSectionDescriptor(ADMIN, "پنل مدیریت", "داشبورد مدیریت MOK، مرکز یکپارچه و کارت‌های آماری"),
        MokThemeSectionDescriptor(PERFORMANCES, "اجراها و تالارها", "تالارها، اتاق‌های صوتی، صحنه‌های اجرا و فضاهای هنری"),
        MokThemeSectionDescriptor(CLUBS, "کلوب‌ها و سرای نوازندگان", "کلوب‌های سبک موسیقی و خانه‌های ساز"),
        MokThemeSectionDescriptor(BARG_RIZAN, "برگ‌ریزان", "آرشیو ویدئویی و آثار هنری برگ‌ریزان"),
        MokThemeSectionDescriptor(STORES, "نمایشگاه موسیقی", "نمایشگاه‌های ساز، کتاب، اکسسوری، نقاشی روی سازها و آرک موسیقی"),
        MokThemeSectionDescriptor(BTMO_EDUCATION, "آموزش موسیقی و معرفی BTMO", "صفحه معرفی BTMO و ویدئوهای آموزشی"),
        MokThemeSectionDescriptor(PAYKARHA, "پای‌کارها و پویش‌ها", "پویش‌ها، سفیران، اطلس‌ها، انجلز و پیشنهادات")
    )

    fun sectionIdForRoute(route: String?): String {
        val clean = route?.substringBefore("?")?.substringBefore("/")?.trim().orEmpty()
        return when (clean) {
            "access", "landing", "search", "notifications", "support_tickets", "contact" -> ACCESS
            "org_tracks", "sector_student", "sector_university", "azad_kanoon",
            "sector_civic", "sector_musicians", "sector_independent", "community",
            "community_group", "org", "community_onboarding" -> ORGANIZATIONS
            "programs", "workshop", "event", "event_hub", "chairs", "clinic_music", "talent_plan" -> WORKSHOPS
            "band", "band_detail", "oun_ba_man" -> GROUP_PERFORMANCE
            "news" -> NEWS
            "profile", "student_onboarding", "smart_membership", "about_us" -> PROFILE
            "admin" -> ADMIN
            "performances", "venue", "artist" -> PERFORMANCES
            "clubs", "saraye_navazandegan", "house", "instrument" -> CLUBS
            "barg_rizan", "video", "notable_members" -> BARG_RIZAN
            "stores", "store", "product", "music_services", "arc_music", "arc_sub", "arc_core", "custom_category" -> STORES
            "about_btmo", "btmo_subpage", "positions", "position" -> BTMO_EDUCATION
            "paykarha", "campaigns", "campaign", "suggestions", "ambassador_portal",
            "atlas_portal", "colorful_portals", "golden_angels_portal", "angels_skill_center" -> PAYKARHA
            "chat_hub" -> ORGANIZATIONS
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
val LocalMokScreenComponentId = compositionLocalOf<String?> { null }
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
 * Converts HSV values (hue 0..360, saturation 0..1, value 0..1) into an sRGB Color & #RRGGBB hex.
 */
fun hsvToColor(hue: Float, saturation: Float, value: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val v = value.coerceIn(0f, 1f)
    val c = v * s
    val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
    val m = v - c
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f),
        alpha = 1f
    )
}

/**
 * Extracts (hue 0..360, saturation 0..1, value 0..1) from an sRGB Color.
 */
fun colorToHsv(color: Color): Triple<Float, Float, Float> {
    val r = color.red.coerceIn(0f, 1f)
    val g = color.green.coerceIn(0f, 1f)
    val b = color.blue.coerceIn(0f, 1f)
    val cMax = max(r, max(g, b))
    val cMin = min(r, min(g, b))
    val delta = cMax - cMin
    val hue = when {
        delta <= 1e-5f -> 0f
        cMax == r -> 60f * (((g - b) / delta) % 6f)
        cMax == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    val sat = if (cMax <= 1e-5f) 0f else (delta / cMax).coerceIn(0f, 1f)
    return Triple(hue, sat, cMax.coerceIn(0f, 1f))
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

fun blendColor(a: Color, b: Color, ratioB: Float): Color {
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
 * Layered 4-level card, component & section color resolver with independent per-property fallback:
 * 1. Individual card/component override (`cardId`, or `"$sectionId:$cardId"`)
 * 2. Section / page override (`sectionId`)
 * 3. Global default palette override
 * 4. MOK default theme color
 */
fun resolveMokCardColors(
    config: MokCardThemeConfig,
    sectionId: String? = null,
    cardId: String? = null,
    defaultContainerColor: Color = WarmWhite,
    defaultAccentColor: Color = GoldAccent,
    defaultBackgroundColor: Color = CreamBg,
    defaultTextColor: Color? = null,
    defaultTitleColor: Color? = null,
    defaultSubtitleColor: Color? = null,
    defaultBorderColor: Color? = null,
    defaultIconColor: Color? = null,
    defaultButtonColor: Color? = null,
    defaultButtonContentColor: Color? = null,
    defaultSelectedColor: Color? = null,
    defaultUnselectedColor: Color? = null
): ResolvedMokCardColors {
    val cleanSection = sanitizeThemeKey(sectionId)
    val cleanCard = sanitizeThemeKey(cardId)

    val scopedCardOverride = if (cleanSection != null && cleanCard != null) {
        config.cardOverrides["$cleanSection:$cleanCard"]?.takeIf { it.isValid }
    } else null
    val directCardOverride = cleanCard?.let { config.cardOverrides[it]?.takeIf { o -> o.isValid } }
    val sectionOverride = cleanSection?.let { config.sectionOverrides[it]?.takeIf { o -> o.isValid } }
    val globalOverride = config.globalOverride?.takeIf { it.isValid }

    val layerChain = listOfNotNull(
        scopedCardOverride?.let { MokColorResolutionScope.CARD to it },
        directCardOverride?.let { MokColorResolutionScope.CARD to it },
        sectionOverride?.let { MokColorResolutionScope.SECTION to it },
        globalOverride?.let { MokColorResolutionScope.GLOBAL to it }
    )

    val primarySurfaceEntry = layerChain.firstOrNull { (_, ov) -> ov.hasPrimarySurfaceFill }
    val anyEntry = layerChain.firstOrNull()

    val scope = primarySurfaceEntry?.first ?: anyEntry?.first ?: MokColorResolutionScope.DEFAULT
    val chosenOverride = primarySurfaceEntry?.second ?: anyEntry?.second
    val isCustomized = anyEntry != null
    val hasSurfaceOverride = primarySurfaceEntry != null

    fun pickRoleHex(selector: (MokCardColorOverride) -> String?): Pair<MokColorResolutionScope, String>? {
        for ((sc, ov) in layerChain) {
            val h = normalizeHexColor(selector(ov))
            if (h != null) return sc to h
        }
        return null
    }

    val explicitGradientEntry = layerChain.firstOrNull { (_, ov) -> ov.hasValidGradient }
    val gradientHexes = explicitGradientEntry?.second?.gradientColors
        ?.mapNotNull { normalizeHexColor(it) }
        ?.take(4)
        ?: emptyList()
    val gradientColorList = gradientHexes.map { parseHexColorOrDefault(it, defaultContainerColor) }
    val gradientAngleDeg = explicitGradientEntry?.second?.gradientAngleDeg ?: 90
    val hasCustomGradient = gradientColorList.size >= 2

    val explicitSurfaceHex = pickRoleHex {
        normalizeHexColor(it.surfaceHex)
            ?: normalizeHexColor(it.customHex)
            ?: MokColorPalettes.findById(it.paletteId)?.shadeHex(it.shadeIndex)
    }
    val explicitBackgroundHex = pickRoleHex { it.backgroundHex }

    val container = when {
        explicitSurfaceHex != null -> parseHexColorOrDefault(explicitSurfaceHex.second, defaultContainerColor)
        hasCustomGradient -> gradientColorList.first()
        explicitBackgroundHex != null -> parseHexColorOrDefault(explicitBackgroundHex.second, defaultContainerColor)
        else -> defaultContainerColor
    }
    val backgroundColor = when {
        explicitBackgroundHex != null -> parseHexColorOrDefault(explicitBackgroundHex.second, defaultBackgroundColor)
        explicitSurfaceHex != null -> parseHexColorOrDefault(explicitSurfaceHex.second, defaultContainerColor)
        hasCustomGradient -> gradientColorList.first()
        else -> defaultBackgroundColor
    }

    val resolvedHex = explicitSurfaceHex?.second
        ?: gradientHexes.firstOrNull()
        ?: explicitBackgroundHex?.second
        ?: anyEntry?.second?.resolveHex()
        ?: colorToHex(container)

    val lightInk = Color(0xFFFFFFFF)
    val warmDarkInk = Color(0xFF1F2E42)
    val pureDarkInk = Color(0xFF000000)
    val contrastWithLight = wcagContrastRatio(lightInk, container)
    val contrastWithPureDark = wcagContrastRatio(pureDarkInk, container)
    val isDarkSurface = contrastWithLight >= contrastWithPureDark

    val darkInk = if (wcagContrastRatio(warmDarkInk, container) >= 4.5) warmDarkInk else pureDarkInk
    val autoPrimaryText = if (isDarkSurface) lightInk else darkInk
    val autoSecondaryText = if (isDarkSurface) {
        lightInk.copy(alpha = 0.88f)
    } else {
        if (wcagContrastRatio(Color(0xFF4A5A70), container) >= 4.5) Color(0xFF4A5A70) else darkInk.copy(alpha = 0.84f)
    }

    val explicitText = pickRoleHex { it.textHex }
    val explicitTitle = pickRoleHex { it.titleHex }
    val explicitSubtitle = pickRoleHex { it.subtitleHex }

    val primaryText = explicitText?.let { parseHexColorOrDefault(it.second, autoPrimaryText) }
        ?: defaultTextColor
        ?: autoPrimaryText
    val titleColor = explicitTitle?.let { parseHexColorOrDefault(it.second, primaryText) }
        ?: explicitText?.let { parseHexColorOrDefault(it.second, primaryText) }
        ?: defaultTitleColor
        ?: primaryText
    val subtitleColor = explicitSubtitle?.let { parseHexColorOrDefault(it.second, autoSecondaryText) }
        ?: defaultSubtitleColor
        ?: autoSecondaryText

    val bestContrast = wcagContrastRatio(titleColor, container)

    val secondaryContainer = if (hasCustomGradient && gradientColorList.size >= 2) {
        gradientColorList.last()
    } else if (isDarkSurface) {
        blendColor(container, Color.White, 0.10f)
    } else {
        blendColor(container, Color.Black, 0.04f)
    }

    val palette = chosenOverride?.let { MokColorPalettes.findById(it.paletteId) }
    val autoAccent = when {
        palette != null && isDarkSurface -> palette.shadeColor(4)
        palette != null && !isDarkSurface -> palette.shadeColor(1)
        hasSurfaceOverride && isDarkSurface -> blendColor(container, Color.White, 0.65f)
        hasSurfaceOverride && !isDarkSurface -> blendColor(container, Color.Black, 0.52f)
        else -> defaultAccentColor
    }

    val explicitBorder = pickRoleHex { it.borderHex }
    val autoBorder = if (isDarkSurface) autoAccent.copy(alpha = 0.58f) else autoAccent.copy(alpha = 0.42f)
    val border = explicitBorder?.let { parseHexColorOrDefault(it.second, autoBorder) }
        ?: defaultBorderColor
        ?: autoBorder

    val explicitIcon = pickRoleHex { it.iconHex }
    val autoIconTint = if (isDarkSurface) {
        if (wcagContrastRatio(autoAccent, container) >= 3.5) autoAccent else lightInk
    } else {
        if (wcagContrastRatio(autoAccent, container) >= 3.5) autoAccent else darkInk
    }
    val iconTint = explicitIcon?.let { parseHexColorOrDefault(it.second, autoIconTint) }
        ?: defaultIconColor
        ?: autoIconTint

    val explicitButton = pickRoleHex { it.buttonHex }
    val buttonColor = explicitButton?.let { parseHexColorOrDefault(it.second, autoAccent) }
        ?: defaultButtonColor
        ?: autoAccent
    val autoButtonContent = if (wcagContrastRatio(lightInk, buttonColor) >= wcagContrastRatio(pureDarkInk, buttonColor)) {
        lightInk
    } else {
        darkInk
    }
    val explicitButtonText = pickRoleHex { it.buttonTextHex }
    val buttonContentColor = explicitButtonText?.let { parseHexColorOrDefault(it.second, autoButtonContent) }
        ?: defaultButtonContentColor
        ?: autoButtonContent

    val explicitSelected = pickRoleHex { it.selectedHex }
    val selectedColor = explicitSelected?.let { parseHexColorOrDefault(it.second, buttonColor) }
        ?: defaultSelectedColor
        ?: buttonColor

    val explicitUnselected = pickRoleHex { it.unselectedHex }
    val unselectedColor = explicitUnselected?.let { parseHexColorOrDefault(it.second, subtitleColor) }
        ?: defaultUnselectedColor
        ?: subtitleColor

    val explicitPressed = pickRoleHex { it.pressedHex }
    val autoPressed = if (isDarkSurface) blendColor(container, Color.White, 0.16f) else blendColor(container, Color.Black, 0.09f)
    val pressedColor = explicitPressed?.let { parseHexColorOrDefault(it.second, autoPressed) } ?: autoPressed

    val badgeBg = if (isDarkSurface) {
        Color.White.copy(alpha = 0.16f)
    } else {
        selectedColor.copy(alpha = 0.14f)
    }
    val badgeFg = if (isDarkSurface) {
        lightInk
    } else {
        if (wcagContrastRatio(selectedColor, container) >= 4.5) selectedColor else darkInk
    }

    return ResolvedMokCardColors(
        isCustomized = isCustomized,
        scope = scope,
        containerColor = container,
        containerSecondaryColor = secondaryContainer,
        primaryTextColor = primaryText,
        secondaryTextColor = subtitleColor,
        borderColor = border,
        accentColor = selectedColor,
        badgeContainerColor = badgeBg,
        badgeContentColor = badgeFg,
        iconTintColor = iconTint,
        isDarkSurface = isDarkSurface,
        contrastRatio = bestContrast,
        resolvedHex = resolvedHex,
        backgroundColor = backgroundColor,
        titleColor = titleColor,
        subtitleColor = subtitleColor,
        buttonColor = buttonColor,
        buttonContentColor = buttonContentColor,
        selectedColor = selectedColor,
        unselectedColor = unselectedColor,
        pressedColor = pressedColor,
        gradientColors = gradientColorList,
        gradientAngleDeg = gradientAngleDeg,
        hasCustomGradient = hasCustomGradient,
        hasSurfaceOverride = hasSurfaceOverride,
        hasBackgroundOverride = explicitBackgroundHex != null,
        hasBorderOverride = explicitBorder != null,
        hasButtonOverride = explicitButton != null || explicitButtonText != null,
        hasTitleOverride = explicitTitle != null,
        hasSubtitleOverride = explicitSubtitle != null,
        hasTextOverride = explicitText != null,
        hasIconOverride = explicitIcon != null,
        hasSelectedOverride = explicitSelected != null,
        hasUnselectedOverride = explicitUnselected != null,
        hasPressedOverride = explicitPressed != null,
        readabilityWarning = bestContrast < 4.5
    )
}
