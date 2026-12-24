package com.example.ui.halls

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.cms.MokText
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Upgraded visual theme picker & preview card for MOK Halls (reused globally & per-hall).
 *
 * Features:
 * - 15 genuinely distinct theme presets with bespoke decorative Canvas artwork per motif
 * - Independent `MOK Signature` HTML WebGL theme card with live WebView preview modal & enable/disable switch
 * - Custom hex editor (all 12+ tokens)
 * - Revert to previous theme button & optional Reset to global theme (for per-hall customization)
 * - Semantic LIVE ring invariant (#10B981) strictly preserved
 */
@Composable
fun AdminLiveHallsThemeCard(
    currentTheme: LiveHallsThemeConfig,
    isSaving: Boolean,
    errorMessage: String? = null,
    scopeTitle: String = "تنظیمات ظاهر و قالب تالارهای زنده",
    isPerHallScope: Boolean = false,
    onRevertTheme: (() -> Unit)? = null,
    onResetToGlobal: (() -> Unit)? = null,
    onSaveTheme: (LiveHallsThemeConfig) -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
    showCardChrome: Boolean = true,
    showFooterActions: Boolean = true,
    onPreviewConfigChange: ((LiveHallsThemeConfig) -> Unit)? = null
) {
    var selectedPreset by remember(currentTheme.presetKey) { mutableStateOf(currentTheme.presetKey) }
    var mokSignatureEnabled by remember(currentTheme.mokSignatureEnabled) {
        mutableStateOf(currentTheme.mokSignatureEnabled)
    }
    var showSignaturePreviewDialog by remember { mutableStateOf(false) }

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
        selectedPreset, mokSignatureEnabled, bgHex, surfaceHex, cardHex, borderHex,
        primaryHex, secondaryHex, textHex, textSecondaryHex,
        buttonBgHex, buttonTextHex, inactiveRingHex, scheduledDotHex
    ) {
        if (selectedPreset == LiveHallsThemeConfig.PRESET_CUSTOM) {
            val base = LiveHallsThemeConfig.MokBlackGoldColors
            LiveHallsThemeConfig(
                presetKey = LiveHallsThemeConfig.PRESET_CUSTOM,
                labelFa = "سفارشی مدیر",
                moodFa = "پالت رنگ سفارشی",
                mokSignatureEnabled = mokSignatureEnabled,
                colors = LiveHallsThemeColors(
                    background = parseHexColor(bgHex, base.background),
                    backgroundSecondary = parseHexColor(surfaceHex, base.backgroundSecondary),
                    surface = parseHexColor(surfaceHex, base.surface),
                    cardBackground = parseHexColor(cardHex, base.cardBackground),
                    border = parseHexColor(borderHex, base.border),
                    primaryAccent = parseHexColor(primaryHex, base.primaryAccent),
                    secondaryAccent = parseHexColor(secondaryHex, base.secondaryAccent),
                    glowAccent = parseHexColor(primaryHex, base.glowAccent),
                    textPrimary = parseHexColor(textHex, base.textPrimary),
                    textSecondary = parseHexColor(textSecondaryHex, base.textSecondary),
                    buttonBackground = parseHexColor(buttonBgHex, base.buttonBackground),
                    buttonText = parseHexColor(buttonTextHex, base.buttonText),
                    inactiveRing = parseHexColor(inactiveRingHex, base.inactiveRing),
                    scheduledDot = parseHexColor(scheduledDotHex, base.scheduledDot),
                    liveRing = LiveRingEmerald
                )
            )
        } else {
            LiveHallsThemeConfig.forPreset(selectedPreset).copy(
                mokSignatureEnabled = mokSignatureEnabled
            )
        }
    }

    val previewColors = previewConfig.colors

    LaunchedEffect(previewConfig) {
        onPreviewConfigChange?.invoke(previewConfig)
    }

    val contentBlock: @Composable () -> Unit = {
        Column(
            modifier = if (showCardChrome) Modifier.padding(16.dp) else Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showHeader) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Palette, contentDescription = null, tint = DeepGold)
                    Column(modifier = Modifier.weight(1f)) {
                        MokText(
                            scopeTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        MokText(
                            if (isPerHallScope) {
                                "این تنظیم فقط برای همین تالار ذخیره می‌شود و بقیه تالارها را تغییر نمی‌دهد."
                            } else {
                                "بیش از ۱۵ تم متمایز با پیش‌نمایش زنده. حلقه سبز «زنده» همیشه ثابت می‌ماند."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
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

            // MOK Signature Enable / Disable Control & Live Preview Trigger
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF0C1216),
                border = BorderStroke(1.dp, Color(0xFFE6D096).copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFFE6D096), modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        MokText(
                            "تم اختصاصی «امضای موک»",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFFAF8F2),
                            fontWeight = FontWeight.Bold
                        )
                        MokText(
                            if (mokSignatureEnabled) "فعال — آماده انتخاب برای پس‌زمینه تالار" else "غیرفعال — از دسترس خارج شده است",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFC4CCC4)
                        )
                    }
                    IconButton(
                        onClick = { showSignaturePreviewDialog = true },
                        modifier = Modifier.testTag("mok_signature_preview_btn")
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = "پیش‌نمایش امضای موک", tint = Color(0xFF9AE6C2))
                    }
                    Switch(
                        checked = mokSignatureEnabled,
                        onCheckedChange = { enabled ->
                            mokSignatureEnabled = enabled
                            if (!enabled && selectedPreset == LiveHallsThemeConfig.PRESET_MOK_SIGNATURE) {
                                selectedPreset = LiveHallsThemeConfig.PRESET_MOK_BLACK_GOLD
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF090D10),
                            checkedTrackColor = Color(0xFFE6D096)
                        ),
                        modifier = Modifier.testTag("mok_signature_enable_switch")
                    )
                }
            }

            // Visual Theme Cards (2 columns with bespoke motif Canvas artwork)
            val presets = LiveHallsThemeConfig.AllPresets
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                presets.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { preset ->
                            val isDisabledSignature =
                                preset.presetKey == LiveHallsThemeConfig.PRESET_MOK_SIGNATURE && !mokSignatureEnabled
                            val selected = selectedPreset == preset.presetKey
                            ThemeVisualPreviewCard(
                                preset = preset,
                                selected = selected,
                                disabled = isDisabledSignature,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_preset_${preset.presetKey}"),
                                onClick = {
                                    if (isDisabledSignature) return@ThemeVisualPreviewCard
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
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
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

            // Live Mini Preview
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("theme_live_preview_box"),
                shape = RoundedCornerShape(16.dp),
                color = previewColors.background,
                border = BorderStroke(1.dp, previewColors.border)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    ThemeMotifArtCanvas(
                        motifStyle = previewConfig.motifStyle,
                        colors = previewColors,
                        modifier = Modifier.matchParentSize()
                    )
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MokText(
                                "پیش‌نمایش: ${previewConfig.labelFa}",
                                style = MaterialTheme.typography.labelMedium,
                                color = previewColors.secondaryAccent,
                                fontWeight = FontWeight.Bold
                            )
                            if (previewConfig.isHtmlTheme) {
                                OutlinedButton(
                                    onClick = { showSignaturePreviewDialog = true },
                                    border = BorderStroke(1.dp, previewColors.primaryAccent.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.heightIn(min = 36.dp)
                                ) {
                                    Icon(Icons.Default.Visibility, contentDescription = null, tint = previewColors.primaryAccent, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    MokText("اجرای زنده تم", fontSize = 10.sp, color = previewColors.primaryAccent)
                                }
                            }
                        }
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
                            color = previewColors.cardBackground.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, previewColors.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    MokText("نمونه تالار فعال", color = previewColors.textPrimary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    MokText(previewConfig.moodFa, color = previewColors.textSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                MokText("● ۲۴۵ بیننده", color = previewColors.semanticLiveRing, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            if (showFooterActions) {
                LiveHallsThemeFooterActions(
                    currentTheme = currentTheme,
                    isSaving = isSaving,
                    isPerHallScope = isPerHallScope,
                    onRevertTheme = onRevertTheme,
                    onResetToGlobal = onResetToGlobal,
                    onSaveClick = { onSaveTheme(previewConfig) }
                )
            }
        }
    }

    if (showCardChrome) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("admin_live_halls_theme_card"),
            shape = RoundedCornerShape(18.dp),
            color = WarmWhite,
            border = BorderStroke(1.dp, GoldHairline),
            content = contentBlock
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .testTag("admin_live_halls_theme_card")
        ) {
            contentBlock()
        }
    }

    if (showSignaturePreviewDialog) {
        Dialog(
            onDismissRequest = { showSignaturePreviewDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF05070B))) {
                    MokSignatureThemeBackground(
                        modifier = Modifier.fillMaxSize(),
                        respectSystemBars = true
                    )
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Black.copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, Color(0xFFE6D096).copy(alpha = 0.55f)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 16.dp, vertical = 28.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                MokText("پیش‌نمایش تم اختصاصی «امضای موک»", color = Color(0xFFFAF8F2), fontWeight = FontWeight.Bold)
                                MokText("اجرای آفلاین با WebGL و حفاظت باتری", color = Color(0xFFC4CCC4), fontSize = 11.sp)
                            }
                            IconButton(onClick = { showSignaturePreviewDialog = false }) {
                                Icon(Icons.Default.Close, contentDescription = "بستن پیش‌نمایش", tint = Color(0xFFFAF8F2))
                            }
                        }
                    }
                    Button(
                        onClick = {
                            if (mokSignatureEnabled) {
                                selectedPreset = LiveHallsThemeConfig.PRESET_MOK_SIGNATURE
                            }
                            showSignaturePreviewDialog = false
                        },
                        enabled = mokSignatureEnabled,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE6D096),
                            contentColor = Color(0xFF090D10)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 24.dp, vertical = 32.dp)
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        MokText(
                            if (mokSignatureEnabled) "انتخاب تم «امضای موک»" else "این تم غیرفعال است",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Reusable action footer (Revert / Reset to global / primary Save & Sync button).
 * Rendered inline by AdminLiveHallsThemeCard or pinned as a sticky bottom bar inside LiveHallsThemeEditorDialog.
 */
@Composable
fun LiveHallsThemeFooterActions(
    currentTheme: LiveHallsThemeConfig,
    isSaving: Boolean,
    isPerHallScope: Boolean,
    onRevertTheme: (() -> Unit)?,
    onResetToGlobal: (() -> Unit)?,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if ((currentTheme.hasPreviousTheme && onRevertTheme != null) || (isPerHallScope && onResetToGlobal != null)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (currentTheme.hasPreviousTheme && onRevertTheme != null) {
                    OutlinedButton(
                        onClick = onRevertTheme,
                        enabled = !isSaving,
                        border = BorderStroke(1.dp, GoldHairline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_revert_theme_btn")
                    ) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        MokText(
                            "بازگشت به قبلی",
                            color = TextPrimary,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                if (isPerHallScope && onResetToGlobal != null) {
                    OutlinedButton(
                        onClick = onResetToGlobal,
                        enabled = !isSaving,
                        border = BorderStroke(1.dp, GoldHairline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_reset_hall_theme_btn")
                    ) {
                        MokText(
                            "تم عمومی",
                            color = TextSecondary,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        Button(
            onClick = onSaveClick,
            enabled = !isSaving,
            colors = ButtonDefaults.buttonColors(
                containerColor = MokDeepNavy,
                contentColor = WarmWhite
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("admin_save_live_halls_theme_btn")
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = WarmWhite,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
            } else {
                Icon(
                    Icons.Default.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            MokText(
                if (isPerHallScope) "ذخیره تم اختصاصی این تالار" else "ذخیره و همگام‌سازی تم",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ThemeVisualPreviewCard(
    preset: LiveHallsThemeConfig,
    selected: Boolean,
    disabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 108.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = !disabled, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = preset.colors.background,
        border = BorderStroke(
            if (selected) 2.5.dp else 1.dp,
            when {
                disabled -> Color.Gray.copy(alpha = 0.4f)
                selected -> DeepGold
                else -> preset.colors.border
            }
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(110.dp)) {
            ThemeMotifArtCanvas(
                motifStyle = preset.motifStyle,
                colors = preset.colors,
                modifier = Modifier.fillMaxSize()
            )
            // Soft bottom scrim for crisp Persian text legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = if (disabled) 0.78f else 0.62f))
                        )
                    )
            )
            if (preset.isHtmlTheme) {
                Surface(
                    color = preset.colors.primaryAccent,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                ) {
                    MokText(
                        "ویژه",
                        fontSize = 9.sp,
                        color = preset.colors.buttonText,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            if (selected) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "انتخاب‌شده",
                    tint = LiveRingEmerald,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(18.dp)
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                MokText(
                    preset.labelFa,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (disabled) Color.LightGray else preset.colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MokText(
                    if (disabled) "غیرفعال" else preset.moodFa,
                    fontSize = 9.sp,
                    color = if (disabled) Color.Gray else preset.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Lightweight, zero-overhead decorative Canvas artwork differentiating every hall theme visually
 * across picker cards, previews, and hall public page headers.
 */
@Composable
fun ThemeMotifArtCanvas(
    motifStyle: String,
    colors: LiveHallsThemeColors,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(colors.background, colors.backgroundSecondary, colors.background),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        )
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.42f

        when (motifStyle.uppercase()) {
            "ROYAL_CROWN", "GOLD_ARCH" -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(colors.glowAccent.copy(alpha = 0.34f), Color.Transparent), Offset(cx, cy), w * 0.55f),
                    radius = w * 0.55f,
                    center = Offset(cx, cy)
                )
                val arch = Path().apply {
                    moveTo(w * 0.14f, h)
                    cubicTo(w * 0.14f, h * 0.2f, w * 0.86f, h * 0.2f, w * 0.86f, h)
                }
                drawPath(arch, color = colors.primaryAccent.copy(alpha = 0.42f), style = Stroke(width = 2.2f))
                drawCircle(colors.secondaryAccent.copy(alpha = 0.55f), radius = 3.5f, center = Offset(cx, h * 0.18f))
            }
            "ROSE_PETALS", "FLORAL_BLOOM" -> {
                for (i in 0 until 6) {
                    val ang = (i * 60.0) * PI / 180.0
                    val px = cx + (cos(ang) * w * 0.14f).toFloat()
                    val py = cy + (sin(ang) * h * 0.18f).toFloat()
                    drawCircle(
                        brush = Brush.radialGradient(listOf(colors.primaryAccent.copy(alpha = 0.42f), Color.Transparent), Offset(px, py), w * 0.24f),
                        radius = w * 0.24f,
                        center = Offset(px, py)
                    )
                }
                drawCircle(colors.secondaryAccent.copy(alpha = 0.5f), radius = 6f, center = Offset(cx, cy))
            }
            "PERSIAN_TILE" -> {
                val r = minOf(w, h) * 0.30f
                for (k in 0 until 2) {
                    val path = Path()
                    val rot = k * PI / 4.0
                    for (i in 0 until 4) {
                        val a = rot + i * PI / 2.0
                        val px = cx + (cos(a) * r).toFloat()
                        val py = cy + (sin(a) * r).toFloat()
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                    drawPath(path, color = (if (k == 0) colors.primaryAccent else colors.secondaryAccent).copy(alpha = 0.45f), style = Stroke(width = 2.2f))
                }
                drawCircle(colors.glowAccent.copy(alpha = 0.22f), radius = r * 1.45f, center = Offset(cx, cy))
            }
            "CRYSTAL_FACET" -> {
                val p1 = Path().apply {
                    moveTo(cx, h * 0.08f)
                    lineTo(w * 0.78f, cy)
                    lineTo(cx, h * 0.85f)
                    lineTo(w * 0.22f, cy)
                    close()
                }
                drawPath(p1, color = colors.glowAccent.copy(alpha = 0.22f))
                drawPath(p1, color = colors.primaryAccent.copy(alpha = 0.52f), style = Stroke(width = 1.8f))
                drawLine(colors.secondaryAccent.copy(alpha = 0.35f), Offset(0f, h * 0.2f), Offset(w, h * 0.82f), strokeWidth = 1.4f)
            }
            "EMERALD_ARCH" -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(colors.primaryAccent.copy(alpha = 0.30f), Color.Transparent), Offset(cx, cy), w * 0.6f),
                    radius = w * 0.6f,
                    center = Offset(cx, cy)
                )
                for (i in 0..2) {
                    val inset = 0.14f + i * 0.09f
                    val path = Path().apply {
                        moveTo(w * inset, h)
                        lineTo(w * inset, h * 0.45f)
                        quadraticTo(cx, h * (0.05f + i * 0.1f), w * (1f - inset), h * 0.45f)
                        lineTo(w * (1f - inset), h)
                    }
                    drawPath(path, color = (if (i == 1) colors.secondaryAccent else colors.primaryAccent).copy(alpha = 0.35f), style = Stroke(width = 1.6f))
                }
            }
            "GALAXY_NEBULA", "STARLIGHT" -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(colors.glowAccent.copy(alpha = 0.45f), Color.Transparent), Offset(w * 0.28f, h * 0.32f), w * 0.55f),
                    radius = w * 0.55f,
                    center = Offset(w * 0.28f, h * 0.32f)
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(colors.secondaryAccent.copy(alpha = 0.30f), Color.Transparent), Offset(w * 0.78f, h * 0.62f), w * 0.42f),
                    radius = w * 0.42f,
                    center = Offset(w * 0.78f, h * 0.62f)
                )
                listOf(0.18f to 0.22f, 0.42f to 0.16f, 0.72f to 0.28f, 0.85f to 0.18f, 0.60f to 0.45f, 0.25f to 0.55f).forEachIndexed { idx, (sx, sy) ->
                    drawCircle(
                        color = if (idx % 2 == 0) colors.textPrimary.copy(alpha = 0.8f) else colors.primaryAccent.copy(alpha = 0.85f),
                        radius = if (idx % 3 == 0) 2.5f else 1.6f,
                        center = Offset(w * sx, h * sy)
                    )
                }
            }
            "CANDLE_BOKEH" -> {
                listOf(0.22f to 0.35f, 0.52f to 0.28f, 0.78f to 0.42f, 0.36f to 0.65f, 0.68f to 0.70f).forEachIndexed { idx, (bx, by) ->
                    val col = if (idx % 2 == 0) colors.primaryAccent else colors.scheduledDot
                    drawCircle(
                        brush = Brush.radialGradient(listOf(col.copy(alpha = 0.34f), Color.Transparent), Offset(w * bx, h * by), w * 0.2f),
                        radius = w * 0.2f,
                        center = Offset(w * bx, h * by)
                    )
                }
            }
            "SIGNATURE_HTML" -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(colors.secondaryAccent.copy(alpha = 0.36f), Color.Transparent), Offset(cx, cy), w * 0.48f),
                    radius = w * 0.48f,
                    center = Offset(cx, cy)
                )
                for (i in 0 until 8) {
                    val a = i * (PI / 4.0)
                    val px = cx + (cos(a) * w * 0.18f).toFloat()
                    val py = cy + (sin(a) * h * 0.22f).toFloat()
                    drawCircle(colors.primaryAccent.copy(alpha = 0.32f), radius = w * 0.08f, center = Offset(px, py))
                }
                drawCircle(colors.primaryAccent.copy(alpha = 0.72f), radius = 5f, center = Offset(cx, cy))
            }
            else -> {
                // MINIMAL_LINES
                drawLine(colors.primaryAccent.copy(alpha = 0.45f), Offset(w * 0.1f, h * 0.24f), Offset(w * 0.9f, h * 0.24f), strokeWidth = 1.4f)
                drawLine(colors.secondaryAccent.copy(alpha = 0.25f), Offset(w * 0.22f, h * 0.38f), Offset(w * 0.78f, h * 0.38f), strokeWidth = 1f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(colors.glowAccent.copy(alpha = 0.22f), Color.Transparent), Offset(w * 0.8f, h * 0.25f), w * 0.4f),
                    radius = w * 0.4f,
                    center = Offset(w * 0.8f, h * 0.25f)
                )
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
