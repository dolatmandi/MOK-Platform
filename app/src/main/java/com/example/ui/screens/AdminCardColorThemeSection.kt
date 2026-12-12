package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokCardColorOverride
import com.example.ui.theme.MokCardThemeConfig
import com.example.ui.theme.MokColorPalette
import com.example.ui.theme.MokColorPalettes
import com.example.ui.theme.MokThemeCardSlots
import com.example.ui.theme.MokThemeSections
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.normalizeHexColor
import com.example.ui.theme.parseHexColorOrDefault
import com.example.ui.theme.resolveMokCardColors
import com.example.ui.theme.sanitizeThemeKey
import com.example.ui.theme.wcagContrastRatio
import java.util.Locale

internal enum class ThemeTargetMode(val key: String, val labelFa: String) {
    GLOBAL("GLOBAL", "پالت سراسری"),
    SECTION("SECTION", "بخش‌ها و صفحات"),
    CARD("CARD", "کادرهای اختصاصی")
}

class CardColorThemeEditorState(initialConfig: MokCardThemeConfig) {
    var draft by mutableStateOf(initialConfig)
    internal var targetMode by mutableStateOf(ThemeTargetMode.GLOBAL)
    var selectedSectionId by mutableStateOf(MokThemeSections.ORGANIZATIONS)
    var selectedCardId by mutableStateOf(MokThemeCardSlots.all.first().cardId)
    var customCardIdInput by mutableStateOf("")
    var customHexInput by mutableStateOf("")
    var hexValidationError by mutableStateOf<String?>(null)

    val effectiveCardId: String
        get() = sanitizeThemeKey(customCardIdInput) ?: selectedCardId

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
            ThemeTargetMode.CARD -> MokThemeCardSlots.all.firstOrNull { it.cardId == effectiveCardId }?.sectionId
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_card_color_theme_studio"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header info card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = LuxuryBlack,
                border = BorderStroke(1.2.dp, GoldAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = GoldLight,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "شخصی‌سازی رنگ کادرها و پالت‌ها",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldLight,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "رنگ هر کادر، بنر یا بخش را به‌صورت سراسری، بخشی یا تکی از بین ۱۰ پالت استاندارد یا کد رنگ دلخواه (#RRGGBB) تغییر دهید. خوانایی متن و کنتراست به‌صورت خودکار تنظیم می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmWhite.copy(alpha = 0.88f)
                    )
                }
            }

            // Level selector tabs (Global / Section / Card)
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
                        label = { Text(mode.labelFa, fontWeight = FontWeight.Bold) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("theme_mode_${mode.key.lowercase()}")
                    )
                }
            }
        }
    }

    if (state.targetMode == ThemeTargetMode.SECTION || state.targetMode == ThemeTargetMode.CARD) {
        item(key = "admin_card_theme_target_selector") {
            ThemeTargetSelectorCard(state = state)
        }
    }

    item(key = "admin_card_theme_preview_actions") {
        ThemeLivePreviewAndActionsCard(
            state = state,
            onSaveConfig = onSaveConfig,
            onResetAll = onResetAll
        )
    }

    item(key = "admin_card_theme_custom_hex") {
        ThemeCustomHexCard(state = state)
    }

    item(key = "admin_card_theme_palettes_title") {
        Text(
            text = "۱۰ پالت رنگی استاندارد MOK (از تیره‌ترین تا روشن‌ترین طیف)",
            style = MaterialTheme.typography.titleSmall,
            color = DarkBrown,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 4.dp)
        )
    }

    items(items = MokColorPalettes.all, key = { "theme_palette_${it.id}" }) { palette ->
        PaletteRowCard(
            palette = palette,
            selectedOverride = state.currentTargetOverride,
            onSelectShade = { shadeIdx ->
                state.applyOverrideToTarget(MokCardColorOverride.fromPalette(palette.id, shadeIdx))
            }
        )
    }

    if (state.draft.sectionOverrides.isNotEmpty() || state.draft.cardOverrides.isNotEmpty()) {
        item(key = "admin_card_theme_active_overrides") {
            ActiveOverridesSummaryCard(state = state)
        }
    }
}

@Composable
private fun ThemeTargetSelectorCard(state: CardColorThemeEditorState) {
    val draft = state.draft
    val targetMode = state.targetMode
    val selectedSectionId = state.selectedSectionId
    val selectedCardId = state.selectedCardId
    val customCardIdInput = state.customCardIdInput
    val effectiveCardId = state.effectiveCardId

    if (targetMode == ThemeTargetMode.SECTION) {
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
                Text(
                    text = "انتخاب بخش یا صفحه هدف",
                    style = MaterialTheme.typography.labelLarge,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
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
                            label = { Text(sec.titleFa, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("theme_section_chip_${sec.id}")
                        )
                    }
                }
                MokThemeSections.all.firstOrNull { it.id == selectedSectionId }?.let { activeSec ->
                    Text(
                        text = activeSec.subtitleFa,
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.72f)
                    )
                }
            }
        }
    } else if (targetMode == ThemeTargetMode.CARD) {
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
                Text(
                    text = "انتخاب کادر یا بنر اختصاصی (مثلاً تغییر یک کادر آبی به قرمز)",
                    style = MaterialTheme.typography.labelLarge,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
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
                            label = { Text(slot.titleFa, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("theme_card_slot_${slot.cardId}")
                        )
                    }
                }
                OutlinedTextField(
                    value = customCardIdInput,
                    onValueChange = { state.customCardIdInput = it },
                    label = { Text("شناسه کادر سفارشی (اختیاری - مثلاً org_intro_student)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_custom_card_id_input")
                )
                Text(
                    text = "شناسه فعال فعلی: $effectiveCardId",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepGold,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ThemeLivePreviewAndActionsCard(
    state: CardColorThemeEditorState,
    onSaveConfig: (MokCardThemeConfig) -> Unit,
    onResetAll: () -> Unit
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
            defaultContainerColor = WarmWhite
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Live Preview Card with automatic contrast indicator
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = previewResolved.containerColor,
            border = BorderStroke(1.5.dp, previewResolved.borderColor),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("theme_live_preview_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ColorLens,
                            contentDescription = null,
                            tint = previewResolved.iconTintColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "پیش‌نمایش زنده کادر",
                            style = MaterialTheme.typography.titleMedium,
                            color = previewResolved.primaryTextColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = previewResolved.badgeContainerColor
                    ) {
                        Text(
                            text = previewResolved.scope.labelFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = previewResolved.badgeContentColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = "نمونه متن و خوانایی خودکار بر اساس سطح روشنایی رنگ انتخابی (${previewResolved.resolvedHex}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = previewResolved.secondaryTextColor
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val contrastStr = String.format(Locale.US, "%.1f:1", previewResolved.contrastRatio)
                    Text(
                        text = "کنتراست خوانایی: $contrastStr • متن ${if (previewResolved.isDarkSurface) "روشن" else "تیره"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = previewResolved.primaryTextColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("theme_preview_contrast_label")
                    )
                    Text(
                        text = currentTargetOverride?.displayLabelFa() ?: "بدون رنگ اختصاصی",
                        style = MaterialTheme.typography.labelSmall,
                        color = previewResolved.secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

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
                Text("ذخیره و اعمال", fontWeight = FontWeight.Bold)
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
                Text("بازنشانی مورد", color = DarkBrown, fontWeight = FontWeight.Bold)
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
            Text("بازنشانی کامل همه رنگ‌ها به پیش‌فرض MOK", color = ErrorRed, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ThemeCustomHexCard(state: CardColorThemeEditorState) {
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = DeepGold, modifier = Modifier.size(18.dp))
                Text(
                    text = "انتخاب کد رنگ دلخواه (Hex)",
                    style = MaterialTheme.typography.labelLarge,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val liveHexColor = normalizeHexColor(state.customHexInput)?.let { parseHexColorOrDefault(it, WarmWhite) }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(liveHexColor ?: WarmWhite)
                        .border(1.5.dp, DarkBrown.copy(alpha = 0.35f), CircleShape)
                )
                OutlinedTextField(
                    value = state.customHexInput,
                    onValueChange = {
                        state.customHexInput = it
                        state.hexValidationError = null
                    },
                    label = { Text("مثلاً #E25454") },
                    singleLine = true,
                    isError = state.hexValidationError != null,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_custom_hex_input")
                )
                Button(
                    onClick = {
                        val override = MokCardColorOverride.fromCustomHex(state.customHexInput)
                        if (override == null) {
                            state.hexValidationError = "کد رنگ معتبر ۶ رقمی مثل #E25454 وارد کنید."
                        } else {
                            state.hexValidationError = null
                            state.applyOverrideToTarget(override)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepGold, contentColor = WarmWhite),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("theme_apply_custom_hex_btn")
                ) {
                    Text("اعمال", fontWeight = FontWeight.Bold)
                }
            }
            if (!state.hexValidationError.isNullOrBlank()) {
                Text(
                    text = state.hexValidationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorRed
                )
            }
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
            Text(
                text = "تغییرات فعال بخش‌ها و کادرها",
                style = MaterialTheme.typography.labelLarge,
                color = DarkBrown,
                fontWeight = FontWeight.Bold
            )
            draft.sectionOverrides.forEach { (secId, ov) ->
                val title = MokThemeSections.all.firstOrNull { it.id == secId }?.titleFa ?: secId
                ActiveOverrideRow(
                    label = "بخش: $title",
                    override = ov,
                    onRemove = { state.draft = state.draft.resetSection(secId) }
                )
            }
            draft.cardOverrides.forEach { (cId, ov) ->
                val title = MokThemeCardSlots.all.firstOrNull { it.cardId == cId }?.titleFa ?: cId
                ActiveOverrideRow(
                    label = "کادر: $title ($cId)",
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
                Text(
                    text = palette.nameFa,
                    style = MaterialTheme.typography.titleSmall,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = palette.nameEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepGold,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                palette.hexShades.forEachIndexed { idx, hex ->
                    val swatchColor = palette.shadeColor(idx)
                    val isSelected = selectedOverride != null &&
                        selectedOverride.customHex.isBlank() &&
                        selectedOverride.paletteId == palette.id &&
                        selectedOverride.shadeIndex == idx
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
                            Text(
                                text = hex.removePrefix("#"),
                                color = swatchTextColor,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1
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
                    .background(swatchColor)
                    .border(1.dp, DarkBrown.copy(alpha = 0.35f), CircleShape)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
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
