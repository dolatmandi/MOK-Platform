package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokAppColorRegistry
import com.example.ui.theme.MokCardColorOverride
import com.example.ui.theme.MokCardThemeConfig
import com.example.ui.theme.MokColorPalette
import com.example.ui.theme.MokColorPalettes
import com.example.ui.theme.MokColorPropertyRole
import com.example.ui.theme.MokThemeCardSlots
import com.example.ui.theme.MokThemeComponentEntry
import com.example.ui.theme.MokThemeSections
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.normalizeHexColor
import com.example.ui.theme.resolveMokCardColors
import com.example.ui.theme.sanitizeThemeKey
import com.example.ui.theme.wcagContrastRatio
import com.example.ui.theme.TextPrimary
import java.util.Locale

internal enum class ThemeTargetMode(val key: String, val labelFa: String) {
    GLOBAL("GLOBAL", "پالت سراسری کل برنامه"),
    SECTION("SECTION", "بخش‌ها و ماژول‌ها"),
    CARD("CARD", "فهرست کامل اجزا و صفحات")
}

class CardColorThemeEditorState(initialConfig: MokCardThemeConfig) {
    var draft by mutableStateOf(initialConfig)
    internal var targetMode by mutableStateOf(ThemeTargetMode.GLOBAL)
    var selectedSectionId by mutableStateOf(MokThemeSections.ORGANIZATIONS)
    var selectedCardId by mutableStateOf(MokThemeCardSlots.all.first().cardId)
    var customCardIdInput by mutableStateOf("")
    var customHexInput by mutableStateOf("")
    var hexValidationError by mutableStateOf<String?>(null)
    var selectedRole by mutableStateOf(MokColorPropertyRole.SURFACE)
    var registrySearchQuery by mutableStateOf("")
    var expandedCategories by mutableStateOf<Set<String>>(setOf("chrome_bars"))
    val pickerState = MokAdvancedPickerState()

    val effectiveCardId: String
        get() = sanitizeThemeKey(customCardIdInput) ?: selectedCardId

    val currentTargetTitleFa: String
        get() = when (targetMode) {
            ThemeTargetMode.GLOBAL -> "تم سراسری کل اپلیکیشن MOK"
            ThemeTargetMode.SECTION -> MokThemeSections.all.firstOrNull { it.id == selectedSectionId }?.titleFa
                ?: selectedSectionId
            ThemeTargetMode.CARD -> MokAppColorRegistry.findEntry(effectiveCardId)?.titleFa
                ?: MokThemeCardSlots.all.firstOrNull { it.cardId == effectiveCardId }?.titleFa
                ?: effectiveCardId
        }

    val supportedRolesForCurrentTarget: List<MokColorPropertyRole>
        get() = when (targetMode) {
            ThemeTargetMode.GLOBAL -> MokColorPropertyRole.ALL_STANDARD_ROLES
            ThemeTargetMode.SECTION -> MokColorPropertyRole.ALL_STANDARD_ROLES
            ThemeTargetMode.CARD -> MokAppColorRegistry.findEntry(effectiveCardId)?.supportedRoles
                ?: MokColorPropertyRole.ALL_STANDARD_ROLES
        }

    val currentTargetOverride: MokCardColorOverride?
        get() = when (targetMode) {
            ThemeTargetMode.GLOBAL -> draft.globalOverride
            ThemeTargetMode.SECTION -> draft.sectionOverrides[selectedSectionId]
            ThemeTargetMode.CARD -> draft.cardOverrides[effectiveCardId]
        }

    val previewSectionId: String?
        get() = when (targetMode) {
            ThemeTargetMode.GLOBAL -> null
            ThemeTargetMode.SECTION -> selectedSectionId
            ThemeTargetMode.CARD -> MokAppColorRegistry.findEntry(effectiveCardId)?.sectionId
                ?: MokThemeCardSlots.all.firstOrNull { it.cardId == effectiveCardId }?.sectionId
                ?: selectedSectionId
        }

    val previewCardId: String?
        get() = if (targetMode == ThemeTargetMode.CARD) effectiveCardId else null

    fun applyOverrideToTarget(override: MokCardColorOverride?) {
        draft = when (targetMode) {
            ThemeTargetMode.GLOBAL -> draft.withGlobalOverride(override)
            ThemeTargetMode.SECTION -> draft.withSectionOverride(selectedSectionId, override)
            ThemeTargetMode.CARD -> draft.withCardOverride(effectiveCardId, override)
        }
    }

    fun applyRoleHex(role: MokColorPropertyRole, rawHex: String): Boolean {
        val norm = normalizeHexColor(rawHex) ?: return false
        val base = currentTargetOverride ?: MokCardColorOverride()
        val updated = if (role == MokColorPropertyRole.SURFACE && !base.hasAnyRoleColor && base.paletteId.isBlank()) {
            MokCardColorOverride.fromCustomHex(norm)!!
        } else {
            base.withRoleHex(role, norm)
        }
        applyOverrideToTarget(updated)
        return true
    }

    fun applyRolePalette(role: MokColorPropertyRole, paletteId: String, shadeIdx: Int) {
        val base = currentTargetOverride
        val updated = if (base == null || (role == MokColorPropertyRole.SURFACE && !base.hasAnyRoleColor)) {
            MokCardColorOverride.fromPalette(paletteId, shadeIdx)
        } else {
            base.withRolePalette(role, paletteId, shadeIdx)
        }
        applyOverrideToTarget(updated)
    }

    fun clearRole(role: MokColorPropertyRole) {
        val base = currentTargetOverride ?: return
        val next = if (role == MokColorPropertyRole.SURFACE) {
            base.copy(paletteId = "", customHex = "", surfaceHex = "")
        } else {
            base.withRoleHex(role, null)
        }
        applyOverrideToTarget(next.takeIf { it.isValid })
    }

    fun applyGradient(colors: List<String>, angleDeg: Int) {
        val base = currentTargetOverride ?: MokCardColorOverride()
        applyOverrideToTarget(base.withGradient(colors, angleDeg))
    }

    fun clearGradient() {
        val base = currentTargetOverride ?: return
        val next = base.clearGradient()
        applyOverrideToTarget(next.takeIf { it.isValid })
    }

    fun toggleCategoryExpanded(categoryId: String) {
        expandedCategories = if (categoryId in expandedCategories) {
            expandedCategories - categoryId
        } else {
            expandedCategories + categoryId
        }
    }

    fun selectRegistryEntry(entry: MokThemeComponentEntry) {
        selectedCardId = entry.componentId
        customCardIdInput = ""
        hexValidationError = null
        if (selectedRole !in entry.supportedRoles) {
            selectedRole = entry.supportedRoles.firstOrNull() ?: MokColorPropertyRole.SURFACE
        }
    }
}

@Composable
fun rememberCardColorThemeEditorState(currentConfig: MokCardThemeConfig): CardColorThemeEditorState {
    val state = remember { CardColorThemeEditorState(currentConfig) }
    LaunchedEffect(currentConfig) {
        state.draft = currentConfig
    }
    return state
}

fun LazyListScope.adminCardColorThemeSection(
    state: CardColorThemeEditorState,
    onSaveConfig: (MokCardThemeConfig) -> Unit,
    onResetAll: () -> Unit
) {
    item(key = "admin_card_theme_header") {
        val totalRegistered = MokAppColorRegistry.entries.size
        val customizedCount = state.draft.cardOverrides.size +
            state.draft.sectionOverrides.size +
            (if (state.draft.globalOverride?.isValid == true) 1 else 0)

        val studioHeaderColors = com.example.ui.theme.rememberMokResolvedColors(
            componentId = "admin_theme_studio_card",
            sectionId = MokThemeSections.ADMIN,
            defaultContainerColor = LuxuryBlack,
            defaultTitleColor = GoldLight,
            defaultSubtitleColor = WarmWhite,
            defaultTextColor = WarmWhite,
            defaultBorderColor = GoldAccent,
            defaultIconColor = GoldLight
        )
        val studioBg = if (studioHeaderColors.hasSurfaceOverride || studioHeaderColors.hasBackgroundOverride) {
            studioHeaderColors.containerColor
        } else {
            LuxuryBlack
        }
        val studioTitle = if (studioHeaderColors.hasTitleOverride || studioHeaderColors.hasSurfaceOverride) {
            studioHeaderColors.titleColor
        } else {
            GoldLight
        }
        val studioBody = if (studioHeaderColors.hasTextOverride || studioHeaderColors.hasSurfaceOverride) {
            studioHeaderColors.primaryTextColor
        } else {
            WarmWhite.copy(alpha = 0.88f)
        }
        val studioIcon = if (studioHeaderColors.hasIconOverride || studioHeaderColors.hasSurfaceOverride) {
            studioHeaderColors.iconTintColor
        } else {
            GoldLight
        }
        val studioBorder = if (studioHeaderColors.hasBorderOverride) {
            studioHeaderColors.borderColor
        } else {
            GoldAccent
        }
        val studioGradient = studioHeaderColors.surfaceGradientBrush()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_card_color_theme_studio"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header info card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = studioBg,
                border = BorderStroke(1.2.dp, studioBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .then(if (studioGradient != null) Modifier.background(studioGradient) else Modifier)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = studioIcon,
                            modifier = Modifier.size(22.dp)
                        )
                        MokText(
                            text = "مدیریت جامع رنگ و ظاهر اپلیکیشن MOK",
                            style = MaterialTheme.typography.titleMedium,
                            color = studioTitle,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    MokText(
                        text = "تمامی صفحات، نوارهای ناوبری، دکمه‌ها، کارت‌ها، بنرها، دیالوگ‌ها و فرم‌ها ($totalRegistered جزء ثبت‌شده) به‌صورت مستقل با دایره رنگ، HSV، گرادیانت، کد HEX و ۱۰ پالت استاندارد قابل شخصی‌سازی هستند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = studioBody
                    )
                    MokText(
                        text = "تنظیمات فعال فعلی: $customizedCount مورد • خوانایی و کنتراست WCAG به‌صورت خودکار پایش می‌شود.",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldAccent,
                        fontWeight = FontWeight.Normal
                    )
                }
            }

            // Level selector tabs (Global / Section / Component Registry)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeTargetMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.targetMode == mode,
                        onClick = {
                            state.targetMode = mode
                            state.hexValidationError = null
                        },
                        label = { MokText(mode.labelFa, fontWeight = FontWeight.Normal) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("theme_mode_${mode.key.lowercase()}")
                    )
                }
            }
        }
    }

    item(key = "admin_card_theme_preview") {
        ThemeLivePreviewCard(state = state)
    }

    item(key = "admin_card_theme_actions") {
        ThemeSaveResetActionsCard(
            state = state,
            onSaveConfig = onSaveConfig,
            onResetAll = onResetAll
        )
    }

    if (state.targetMode == ThemeTargetMode.SECTION) {
        item(key = "admin_card_theme_section_selector") {
            ThemeSectionTargetSelectorCard(state = state)
        }
    } else if (state.targetMode == ThemeTargetMode.CARD) {
        item(key = "admin_card_theme_quick_slots_and_search") {
            ThemeQuickSlotsAndSearchCard(state = state)
        }
        val groupedEntries = MokAppColorRegistry.filterEntries(state.registrySearchQuery)
        val isSearching = state.registrySearchQuery.isNotBlank()
        groupedEntries.forEach { (category, catEntries) ->
            val isExpanded = isSearching || (category.id in state.expandedCategories)
            item(key = "theme_cat_${category.id}") {
                ThemeRegistryCategoryHeaderCard(
                    category = category,
                    entries = catEntries,
                    draft = state.draft,
                    isExpanded = isExpanded,
                    onToggleExpand = { state.toggleCategoryExpanded(category.id) }
                )
            }
            if (isExpanded) {
                items(
                    items = catEntries,
                    key = { "theme_entry_${category.id}_${it.componentId}" }
                ) { entry ->
                    ThemeRegistryEntryRowCard(
                        entry = entry,
                        isSelected = state.customCardIdInput.isBlank() && state.selectedCardId == entry.componentId,
                        itemOverride = state.draft.cardOverrides[entry.componentId],
                        onSelect = { state.selectRegistryEntry(entry) }
                    )
                }
            }
        }
        item(key = "admin_card_theme_custom_card_id") {
            ThemeCustomCardIdInputCard(state = state)
        }
    }

    item(key = "admin_card_theme_role_selector") {
        ThemePropertyRoleSelectorCard(state = state)
    }

    mokAdvancedColorPickerItems(
        pickerState = state.pickerState,
        targetTitleFa = state.currentTargetTitleFa,
        activeRole = state.selectedRole,
        currentOverride = state.currentTargetOverride,
        hexInput = state.customHexInput,
        hexValidationError = state.hexValidationError,
        onHexInputChanged = { raw ->
            state.customHexInput = raw
            state.hexValidationError = null
        },
        onApplyHex = { rawHex ->
            if (!state.applyRoleHex(state.selectedRole, rawHex)) {
                state.hexValidationError = "کد رنگ معتبر ۶ رقمی مثل #E25454 وارد کنید."
            } else {
                state.hexValidationError = null
            }
        },
        onClearRole = {
            state.clearRole(state.selectedRole)
        },
        onApplyGradient = { colors, angleDeg ->
            state.applyGradient(colors, angleDeg)
        },
        onClearGradient = {
            state.clearGradient()
        }
    )

    item(key = "admin_card_theme_palettes_title") {
        MokText(
            text = "۱۰ پالت رنگی استاندارد MOK (اعمال روی «${state.selectedRole.titleFa}»)",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.padding(top = 4.dp)
        )
    }

    items(items = MokColorPalettes.all, key = { "theme_palette_${it.id}" }) { palette ->
        PaletteRowCard(
            palette = palette,
            activeRole = state.selectedRole,
            selectedOverride = state.currentTargetOverride,
            onSelectShade = { shadeIdx ->
                state.hexValidationError = null
                state.customHexInput = palette.shadeHex(shadeIdx)
                state.applyRolePalette(state.selectedRole, palette.id, shadeIdx)
            }
        )
    }

    if (state.draft.globalOverride != null || state.draft.sectionOverrides.isNotEmpty() || state.draft.cardOverrides.isNotEmpty()) {
        item(key = "admin_card_theme_active_overrides") {
            ActiveOverridesSummaryCard(state = state)
        }
    }
}

@Composable
private fun ThemeSectionTargetSelectorCard(state: CardColorThemeEditorState) {
    val draft = state.draft
    val selectedSectionId = state.selectedSectionId
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MokText(
                text = "انتخاب بخش یا ماژول هدف (${MokThemeSections.all.size} بخش)",
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MokThemeSections.all.forEach { sec ->
                    val hasOverride = draft.sectionOverrides.containsKey(sec.id)
                    val dotColor = draft.sectionOverrides[sec.id]?.resolveColor()
                    FilterChip(
                        selected = selectedSectionId == sec.id,
                        onClick = { state.selectedSectionId = sec.id },
                        leadingIcon = if (hasOverride && dotColor != null) {
                            {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                        .border(1.dp, DarkBrown.copy(alpha = 0.4f), CircleShape)
                                )
                            }
                        } else null,
                        label = { MokText(sec.titleFa, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("theme_section_chip_${sec.id}")
                    )
                }
            }
            MokThemeSections.all.firstOrNull { it.id == selectedSectionId }?.let { activeSec ->
                MokText(
                    text = activeSec.subtitleFa,
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBrown.copy(alpha = 0.72f)
                )
            }
        }
    }
}

@Composable
private fun ThemeQuickSlotsAndSearchCard(state: CardColorThemeEditorState) {
    val draft = state.draft
    val selectedCardId = state.selectedCardId
    val customCardIdInput = state.customCardIdInput
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MokText(
                text = "دسترسی سریع کادرهای پرکاربرد",
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MokThemeCardSlots.all.forEach { slot ->
                    val slotColor = draft.cardOverrides[slot.cardId]?.resolveColor()
                    FilterChip(
                        selected = customCardIdInput.isBlank() && selectedCardId == slot.cardId,
                        onClick = {
                            state.selectedCardId = slot.cardId
                            state.customCardIdInput = ""
                        },
                        leadingIcon = if (slotColor != null) {
                            {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(slotColor)
                                        .border(1.dp, DarkBrown.copy(alpha = 0.4f), CircleShape)
                                )
                            }
                        } else null,
                        label = { MokText(slot.titleFa, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("theme_card_slot_${slot.cardId}")
                    )
                }
            }

            HorizontalDivider(color = GoldAccent.copy(alpha = 0.25f))

            MokText(
                text = "فهرست کامل و کشویی اجزای برنامه (${MokAppColorRegistry.entries.size} صفحه و کامپوننت)",
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            OutlinedTextField(
                value = state.registrySearchQuery,
                onValueChange = { state.registrySearchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = DeepGold) },
                label = { MokText("جستجو در صفحات، نوارها، دکمه‌ها، فرم‌ها و دیالوگ‌ها...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("theme_registry_search_input")
            )
        }
    }
}

@Composable
private fun ThemeRegistryCategoryHeaderCard(
    category: com.example.ui.theme.MokThemeRegistryCategory,
    entries: List<MokThemeComponentEntry>,
    draft: MokCardThemeConfig,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val customizedInCat = entries.count { draft.cardOverrides.containsKey(it.componentId) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CreamBg,
        border = BorderStroke(
            1.dp,
            if (customizedInCat > 0) DeepGold else GoldAccent.copy(alpha = 0.28f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable { onToggleExpand() }
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("theme_registry_category_${category.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                MokText(
                    text = "${category.titleFa} (${entries.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                MokText(
                    text = category.subtitleFa,
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkBrown.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (customizedInCat > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = DeepGold
                    ) {
                        MokText(
                            text = "$customizedInCat فعال",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "بستن دسته" else "باز کردن دسته",
                    tint = DeepGold
                )
            }
        }
    }
}

@Composable
private fun ThemeRegistryEntryRowCard(
    entry: MokThemeComponentEntry,
    isSelected: Boolean,
    itemOverride: MokCardColorOverride?,
    onSelect: () -> Unit
) {
    val dotColor = itemOverride?.resolveColor()
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) LuxuryBlack else WarmWhite,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) GoldAccent else GoldAccent.copy(alpha = 0.25f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp)
            .heightIn(min = 48.dp)
            .clickable { onSelect() }
            .testTag("theme_registry_item_${entry.componentId}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(dotColor ?: if (isSelected) GoldLight.copy(alpha = 0.3f) else CreamBg)
                    .border(1.dp, GoldAccent.copy(alpha = 0.55f), CircleShape)
            )
            Column(modifier = Modifier.weight(1f)) {
                MokText(
                    text = entry.titleFa,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isSelected) GoldLight else DarkBrown,
                    fontWeight = FontWeight.Normal
                )
                MokText(
                    text = entry.descriptionFa,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) WarmWhite.copy(alpha = 0.8f) else DarkBrown.copy(alpha = 0.68f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "انتخاب‌شده",
                    tint = GoldAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ThemeCustomCardIdInputCard(state: CardColorThemeEditorState) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state.customCardIdInput,
                onValueChange = { state.customCardIdInput = it },
                label = { MokText("شناسه کادر یا جزء سفارشی (اختیاری - مثلاً org_intro_student)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("theme_custom_card_id_input")
            )
            MokText(
                text = "هدف فعال: ${state.currentTargetTitleFa} (${state.effectiveCardId})",
                style = MaterialTheme.typography.labelSmall,
                color = DeepGold,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemePropertyRoleSelectorCard(state: CardColorThemeEditorState) {
    val roles = state.supportedRolesForCurrentTarget
    val currentOverride = state.currentTargetOverride
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MokText(
                text = "انتخاب ویژگی رنگ برای «${state.currentTargetTitleFa}»",
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            MokText(
                text = "هر ویژگی کاملاً مستقل است؛ تغییر رنگ یک ویژگی، رنگ سایر بخش‌ها یا دکمه‌ها را خراب نمی‌کند.",
                style = MaterialTheme.typography.labelSmall,
                color = DarkBrown.copy(alpha = 0.72f)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                roles.forEach { role ->
                    val roleHex = currentOverride?.hexForRole(role)
                    val isGradientSet = role == MokColorPropertyRole.GRADIENT && currentOverride?.hasValidGradient == true
                    val selected = state.selectedRole == role
                    FilterChip(
                        selected = selected,
                        onClick = { state.selectedRole = role },
                        leadingIcon = if (roleHex != null || isGradientSet) {
                            {
                                val dot = if (roleHex != null) {
                                    com.example.ui.theme.parseHexColorOrDefault(roleHex, GoldAccent)
                                } else {
                                    GoldAccent
                                }
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(dot)
                                        .border(1.dp, DarkBrown.copy(alpha = 0.4f), CircleShape)
                                )
                            }
                        } else null,
                        label = {
                            MokText(
                                text = role.shortTitleFa,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Normal else FontWeight.Normal
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("theme_role_chip_${role.key}")
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeLivePreviewCard(
    state: CardColorThemeEditorState
) {
    val draft = state.draft
    val previewSectionId = state.previewSectionId
    val previewCardId = state.previewCardId
    val currentTargetOverride = state.currentTargetOverride
    val previewResolved = remember(draft, previewSectionId, previewCardId) {
        resolveMokCardColors(
            config = draft,
            sectionId = previewSectionId,
            cardId = previewCardId,
            defaultContainerColor = WarmWhite,
            defaultBackgroundColor = CreamBg
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Multi-role Live Preview Backdrop + Surface/Gradient Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = previewResolved.backgroundColor,
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = previewResolved.containerColor,
                    border = BorderStroke(1.6.dp, previewResolved.borderColor),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_live_preview_card")
                ) {
                    val gradientBrush = previewResolved.surfaceGradientBrush()
                    Column(
                        modifier = Modifier
                            .then(
                                if (gradientBrush != null) {
                                    Modifier.background(gradientBrush)
                                } else {
                                    Modifier.background(previewResolved.containerColor)
                                }
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ColorLens,
                                    contentDescription = null,
                                    tint = previewResolved.iconTintColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    MokText(
                                        text = "پیش‌نمایش زنده: ${state.currentTargetTitleFa}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = previewResolved.titleColor,
                                        fontWeight = FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    MokText(
                                        text = "زیرعنوان و جزئیات جزء",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = previewResolved.subtitleColor
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = previewResolved.badgeContainerColor
                            ) {
                                MokText(
                                    text = previewResolved.scope.labelFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = previewResolved.badgeContentColor,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        MokText(
                            text = "نمونه متن اصلی و خوانایی خودکار بر اساس سطح روشنایی رنگ (${previewResolved.resolvedHex}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = previewResolved.primaryTextColor
                        )

                        // Interactive Controls Sample Row (Button + Selected Chip + Unselected Chip + Pressed Swatch)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = previewResolved.buttonColor,
                                border = BorderStroke(1.dp, previewResolved.borderColor)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TouchApp,
                                        contentDescription = null,
                                        tint = previewResolved.buttonContentColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    MokText(
                                        text = "دکمه نمونه",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = previewResolved.buttonContentColor,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = previewResolved.selectedColor.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, previewResolved.selectedColor)
                            ) {
                                MokText(
                                    text = "انتخاب‌شده",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = previewResolved.primaryTextColor,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = previewResolved.unselectedColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, previewResolved.unselectedColor.copy(alpha = 0.5f))
                            ) {
                                MokText(
                                    text = "عادی",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = previewResolved.unselectedColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = previewResolved.pressedColor,
                                border = BorderStroke(1.dp, previewResolved.borderColor.copy(alpha = 0.5f))
                            ) {
                                MokText(
                                    text = "فشرده",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = previewResolved.primaryTextColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val contrastStr = String.format(Locale.US, "%.1f:1", previewResolved.contrastRatio)
                            MokText(
                                text = "کنتراست خوانایی: $contrastStr • متن ${if (previewResolved.isDarkSurface) "روشن" else "تیره"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (previewResolved.readabilityWarning) ErrorRed else previewResolved.primaryTextColor,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.testTag("theme_preview_contrast_label")
                            )
                            MokText(
                                text = currentTargetOverride?.displayLabelFa() ?: "بدون رنگ اختصاصی",
                                style = MaterialTheme.typography.labelSmall,
                                color = previewResolved.subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeSaveResetActionsCard(
    state: CardColorThemeEditorState,
    onSaveConfig: (MokCardThemeConfig) -> Unit,
    onResetAll: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Action Buttons (Save / Reset Target / Reset All)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onSaveConfig(state.draft) },
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("theme_save_apply_btn")
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                MokText("ذخیره و اعمال", fontWeight = FontWeight.Normal)
            }
            OutlinedButton(
                onClick = { state.applyOverrideToTarget(null) },
                border = BorderStroke(1.dp, DeepGold),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("theme_reset_current_btn")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = DeepGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                MokText("بازنشانی مورد", color = TextPrimary, fontWeight = FontWeight.Normal)
            }
        }

        OutlinedButton(
            onClick = {
                state.draft = state.draft.resetAll()
                onResetAll()
            },
            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.65f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("theme_reset_all_btn")
        ) {
            Icon(Icons.Default.Delete, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            MokText("بازنشانی کامل همه رنگ‌ها به پیش‌فرض MOK", color = ErrorRed, fontWeight = FontWeight.Normal)
        }
    }
}

@Composable
private fun ActiveOverridesSummaryCard(state: CardColorThemeEditorState) {
    val draft = state.draft
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MokText(
                text = "تغییرات فعال سراسر اپلیکیشن",
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            draft.globalOverride?.takeIf { it.isValid }?.let { ov ->
                ActiveOverrideRow(
                    label = "سراسری کل برنامه",
                    override = ov,
                    onRemove = { state.draft = state.draft.withGlobalOverride(null) }
                )
            }
            draft.sectionOverrides.forEach { (secId, ov) ->
                val title = MokThemeSections.all.firstOrNull { it.id == secId }?.titleFa ?: secId
                ActiveOverrideRow(
                    label = "بخش: $title",
                    override = ov,
                    onRemove = { state.draft = state.draft.resetSection(secId) }
                )
            }
            draft.cardOverrides.forEach { (cId, ov) ->
                val title = MokAppColorRegistry.findEntry(cId)?.titleFa
                    ?: MokThemeCardSlots.all.firstOrNull { it.cardId == cId }?.titleFa
                    ?: cId
                ActiveOverrideRow(
                    label = "جزء: $title ($cId)",
                    override = ov,
                    onRemove = { state.draft = state.draft.resetCard(cId) }
                )
            }
        }
    }
}

@Composable
private fun PaletteRowCard(
    palette: MokColorPalette,
    activeRole: MokColorPropertyRole,
    selectedOverride: MokCardColorOverride?,
    onSelectShade: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.32f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("theme_palette_card_${palette.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    text = palette.nameFa,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                MokText(
                    text = palette.nameEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepGold,
                    fontWeight = FontWeight.Normal
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                palette.hexShades.forEachIndexed { idx, hex ->
                    val swatchColor = palette.shadeColor(idx)
                    val roleHex = selectedOverride?.hexForRole(activeRole)
                    val isSelected = if (activeRole == MokColorPropertyRole.SURFACE) {
                        selectedOverride != null &&
                            selectedOverride.customHex.isBlank() &&
                            selectedOverride.surfaceHex.isBlank() &&
                            selectedOverride.paletteId == palette.id &&
                            selectedOverride.shadeIndex == idx
                    } else {
                        roleHex != null && roleHex.equals(hex, ignoreCase = true)
                    }
                    val swatchTextColor = if (wcagContrastRatio(WarmWhite, swatchColor) >= wcagContrastRatio(LuxuryBlack, swatchColor)) {
                        WarmWhite
                    } else {
                        LuxuryBlack
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(swatchColor)
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) GoldAccent else swatchTextColor.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectShade(idx) }
                            .testTag("theme_swatch_${palette.id}_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(2.dp)
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "انتخاب‌شده",
                                    tint = swatchTextColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            MokText(
                                text = hex.removePrefix("#"),
                                color = swatchTextColor,
                                style = com.example.ui.theme.MokTypography.badge,
                                maxLines = 1,
                                overflow = TextOverflow.Clip,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveOverrideRow(
    label: String,
    override: MokCardColorOverride,
    onRemove: () -> Unit
) {
    val swatchColor = override.resolveColor() ?: WarmWhite
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .then(
                        if (override.hasValidGradient) {
                            val colors = override.gradientColors.map { com.example.ui.theme.parseHexColorOrDefault(it, WarmWhite) }
                            Modifier.background(Brush.horizontalGradient(colors))
                        } else {
                            Modifier.background(swatchColor)
                        }
                    )
                    .border(1.dp, DarkBrown.copy(alpha = 0.35f), CircleShape)
            )
            Column {
                MokText(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MokText(
                    text = override.displayLabelFa(),
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkBrown.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(onClick = onRemove) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "حذف رنگ اختصاصی",
                tint = ErrorRed,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
