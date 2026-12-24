package com.example.ui.halls

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.cms.MokText
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmWhite

/**
 * Live Halls 2.1 theme customization card reused in both the Halls screen manager sheet
 * and the existing MOK Admin Panel.
 *
 * Exposes all 12 backend-persisted color tokens supported by POST /api/admin/halls/theme.
 * The semantic LIVE ring invariant (#10B981) always remains emerald green.
 */
@Composable
fun AdminLiveHallsThemeCard(
    currentTheme: LiveHallsThemeConfig,
    isSaving: Boolean,
    errorMessage: String? = null,
    onSaveTheme: (LiveHallsThemeConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPreset by remember(currentTheme.presetKey) { mutableStateOf(currentTheme.presetKey) }
    var bgHex by remember(currentTheme) { mutableStateOf(currentTheme.colors.background.toHexRgb()) }
    var surfaceHex by remember(currentTheme) { mutableStateOf(currentTheme.colors.surface.toHexRgb()) }
    var cardHex by remember(currentTheme) { mutableStateOf(currentTheme.colors.cardBackground.toHexRgb()) }
    var borderHex by remember(currentTheme) { mutableStateOf(currentTheme.colors.border.toHexRgb()) }
    var primaryHex by remember(currentTheme) { mutableStateOf(currentTheme.colors.primaryAccent.toHexRgb()) }
    var secondaryHex by remember(currentTheme) { mutableStateOf(currentTheme.colors.secondaryAccent.toHexRgb()) }
    var textHex by remember(currentTheme) { mutableStateOf(currentTheme.colors.textPrimary.toHexRgb()) }
    var textSecondaryHex by remember(currentTheme) { mutableStateOf(currentTheme.colors.textSecondary.toHexRgb()) }
    var buttonBgHex by remember(currentTheme) { mutableStateOf(currentTheme.colors.buttonBackground.toHexRgb()) }
    var buttonTextHex by remember(currentTheme) { mutableStateOf(currentTheme.colors.buttonText.toHexRgb()) }
    var inactiveRingHex by remember(currentTheme) { mutableStateOf(currentTheme.colors.inactiveRing.toHexRgb()) }
    var scheduledDotHex by remember(currentTheme) { mutableStateOf(currentTheme.colors.scheduledDot.toHexRgb()) }

    val previewConfig = remember(
        selectedPreset, bgHex, surfaceHex, cardHex, borderHex,
        primaryHex, secondaryHex, textHex, textSecondaryHex,
        buttonBgHex, buttonTextHex, inactiveRingHex, scheduledDotHex
    ) {
        if (selectedPreset == LiveHallsThemeConfig.PRESET_CUSTOM) {
            val base = LiveHallsThemeConfig.MokBlackGoldColors
            LiveHallsThemeConfig(
                presetKey = LiveHallsThemeConfig.PRESET_CUSTOM,
                labelFa = "سفارشی مدیر",
                colors = LiveHallsThemeColors(
                    background = parseHexColor(bgHex, base.background),
                    surface = parseHexColor(surfaceHex, base.surface),
                    cardBackground = parseHexColor(cardHex, base.cardBackground),
                    border = parseHexColor(borderHex, base.border),
                    primaryAccent = parseHexColor(primaryHex, base.primaryAccent),
                    secondaryAccent = parseHexColor(secondaryHex, base.secondaryAccent),
                    textPrimary = parseHexColor(textHex, base.textPrimary),
                    textSecondary = parseHexColor(textSecondaryHex, base.textSecondary),
                    buttonBackground = parseHexColor(buttonBgHex, base.buttonBackground),
                    buttonText = parseHexColor(buttonTextHex, base.buttonText),
                    inactiveRing = parseHexColor(inactiveRingHex, base.inactiveRing),
                    scheduledDot = parseHexColor(scheduledDotHex, base.scheduledDot),
                    liveRing = LiveRingEmerald // Semantic invariant
                )
            )
        } else {
            LiveHallsThemeConfig.forPreset(selectedPreset)
        }
    }

    val previewColors = previewConfig.colors

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_live_halls_theme_card"),
        shape = RoundedCornerShape(18.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, GoldHairline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Palette, contentDescription = null, tint = DeepGold)
                Column(modifier = Modifier.weight(1f)) {
                    MokText(
                        "تنظیمات ظاهر و قالب تالارهای زنده",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                    MokText(
                        "فقط روی بخش تالارهای زنده اعمال می‌شود. حلقه سبز «زنده» (#10B981) همیشه ثابت می‌ماند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ErrorRed.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MokText(
                        errorMessage,
                        color = ErrorRed,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Preset selector chips (2x2 grid)
            val presets = LiveHallsThemeConfig.AllPresets
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { preset ->
                            val selected = selectedPreset == preset.presetKey
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .clickable {
                                        selectedPreset = preset.presetKey
                                        bgHex = preset.colors.background.toHexRgb()
                                        surfaceHex = preset.colors.surface.toHexRgb()
                                        cardHex = preset.colors.cardBackground.toHexRgb()
                                        borderHex = preset.colors.border.toHexRgb()
                                        primaryHex = preset.colors.primaryAccent.toHexRgb()
                                        secondaryHex = preset.colors.secondaryAccent.toHexRgb()
                                        textHex = preset.colors.textPrimary.toHexRgb()
                                        textSecondaryHex = preset.colors.textSecondary.toHexRgb()
                                        buttonBgHex = preset.colors.buttonBackground.toHexRgb()
                                        buttonTextHex = preset.colors.buttonText.toHexRgb()
                                        inactiveRingHex = preset.colors.inactiveRing.toHexRgb()
                                        scheduledDotHex = preset.colors.scheduledDot.toHexRgb()
                                    }
                                    .testTag("theme_preset_${preset.presetKey}"),
                                shape = RoundedCornerShape(14.dp),
                                color = preset.colors.cardBackground,
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) DeepGold else preset.colors.border
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(preset.colors.primaryAccent)
                                            .border(2.dp, LiveRingEmerald, CircleShape)
                                    )
                                    MokText(
                                        preset.labelFa,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = preset.colors.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (selected) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "انتخاب‌شده",
                                            tint = LiveRingEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                // Custom option
                val isCustom = selectedPreset == LiveHallsThemeConfig.PRESET_CUSTOM
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { selectedPreset = LiveHallsThemeConfig.PRESET_CUSTOM }
                        .testTag("theme_preset_CUSTOM"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isCustom) MokDeepNavy else Color(0xFFF6F4EF),
                    border = BorderStroke(if (isCustom) 2.dp else 1.dp, if (isCustom) DeepGold else GoldHairline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MokText(
                            "قالب سفارشی (CUSTOM)",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isCustom) WarmWhite else TextPrimary
                        )
                        if (isCustom) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = LiveRingEmerald, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            if (selectedPreset == LiveHallsThemeConfig.PRESET_CUSTOM) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HexField("پس‌زمینه اصلی", bgHex, { bgHex = it }, Modifier.weight(1f))
                        HexField("سطح ثانویه", surfaceHex, { surfaceHex = it }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HexField("سطح کارت", cardHex, { cardHex = it }, Modifier.weight(1f))
                        HexField("حاشیه", borderHex, { borderHex = it }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HexField("رنگ اصلی / طلایی", primaryHex, { primaryHex = it }, Modifier.weight(1f))
                        HexField("رنگ مکمل", secondaryHex, { secondaryHex = it }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HexField("متن اصلی", textHex, { textHex = it }, Modifier.weight(1f))
                        HexField("متن فرعی", textSecondaryHex, { textSecondaryHex = it }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HexField("پس‌زمینه دکمه", buttonBgHex, { buttonBgHex = it }, Modifier.weight(1f))
                        HexField("متن دکمه", buttonTextHex, { buttonTextHex = it }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HexField("حلقه غیرفعال", inactiveRingHex, { inactiveRingHex = it }, Modifier.weight(1f))
                        HexField("نقطه زمان‌بندی", scheduledDotHex, { scheduledDotHex = it }, Modifier.weight(1f))
                    }
                }
            }

            // Live Mini Preview: circular row (LIVE + SCHEDULED + INACTIVE) + active broadcast card
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("theme_live_preview_box"),
                shape = RoundedCornerShape(16.dp),
                color = previewColors.background,
                border = BorderStroke(1.dp, previewColors.border)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MokText(
                        "پیش‌نمایش زنده (همگام با سرور پس از ذخیره)",
                        style = MaterialTheme.typography.labelMedium,
                        color = previewColors.secondaryAccent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                listOf(previewColors.semanticLiveRing.copy(alpha = 0.45f), Color.Transparent)
                                            )
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(previewColors.surface)
                                        .border(2.5.dp, previewColors.semanticLiveRing, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MokText("زنده", fontSize = 9.sp, color = previewColors.semanticLiveRing, fontWeight = FontWeight.Bold)
                                }
                            }
                            MokText("در حال پخش", fontSize = 10.sp, color = previewColors.textPrimary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(modifier = Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(previewColors.surface)
                                        .border(1.5.dp, previewColors.inactiveRing, CircleShape)
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .offset(y = 1.dp)
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(previewColors.scheduledDot)
                                        .border(1.5.dp, previewColors.background, CircleShape)
                                )
                            }
                            MokText("زمان‌بندی", fontSize = 10.sp, color = previewColors.textSecondary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(previewColors.surface)
                                    .border(1.5.dp, previewColors.inactiveRing, CircleShape)
                            )
                            MokText("غیرفعال", fontSize = 10.sp, color = previewColors.textSecondary)
                        }
                        Spacer(Modifier.weight(1f))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = previewColors.buttonBackground
                        ) {
                            MokText(
                                "ورود به تالار",
                                fontSize = 11.sp,
                                color = previewColors.buttonText,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = previewColors.cardBackground,
                        border = BorderStroke(1.dp, previewColors.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                MokText("نمونه تالار فعال", color = previewColors.textPrimary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                MokText("کرمانشاه • اجرای زنده", color = previewColors.textSecondary, fontSize = 10.sp)
                            }
                            MokText("● ۲۴۵ بیننده", color = previewColors.semanticLiveRing, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            Button(
                onClick = { onSaveTheme(previewConfig) },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = WarmWhite),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_save_live_halls_theme_btn")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = WarmWhite, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                MokText("ذخیره و همگام‌سازی تم")
            }
        }
    }
}

@Composable
private fun HexField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val swatch = parseHexColor(value, Color.Gray)
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= 7) onValueChange(it) },
        label = { MokText(label) },
        singleLine = true,
        leadingIcon = {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(swatch)
                    .border(1.dp, Color.Black.copy(alpha = 0.25f), CircleShape)
            )
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = DeepGold,
            unfocusedBorderColor = GoldHairline,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        modifier = modifier
    )
}
