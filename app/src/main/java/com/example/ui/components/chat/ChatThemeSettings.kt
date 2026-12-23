package com.example.ui.components.chat

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatAppearancePreferences
import com.example.data.model.ChatThemeMode
import com.example.util.JalaliCalendar

@Composable
fun ChatLivePreviewCard(
    preferences: ChatAppearancePreferences,
    previewPalette: ChatPalette,
    modifier: Modifier = Modifier,
    authToken: String = ""
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, previewPalette.headerBorder),
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .testTag("chat_appearance_live_preview")
    ) {
        ChatBackgroundLayer(
            preferences = preferences,
            palette = previewPalette,
            authToken = authToken,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Date chip preview
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Surface(shape = RoundedCornerShape(12.dp), color = previewPalette.dateChipBg) {
                        MokText(
                            text = "امروز",
                            style = MaterialTheme.typography.labelSmall,
                            color = previewPalette.dateChipText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                // Incoming sample bubble
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                    Surface(
                        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
                        color = previewPalette.incomingBubble,
                        border = BorderStroke(0.8.dp, previewPalette.incomingBubbleBorder),
                        modifier = Modifier.widthIn(max = 260.dp)
                    ) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            MokText(
                                text = "استاد کمانچه",
                                style = MaterialTheme.typography.labelMedium,
                                color = senderColorFor("preview_sender", previewPalette.isDark),
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "سلام! تمرین قطعات امروز ساعت ۱۷ شروع می‌شود 🎻",
                                style = MaterialTheme.typography.bodySmall,
                                color = previewPalette.incomingText
                            )
                            MokText(
                                text = JalaliCalendar.toPersianDigits("16:45"),
                                style = MaterialTheme.typography.labelSmall,
                                color = previewPalette.incomingSubtext,
                                modifier = Modifier.align(Alignment.End)
                            )
                        }
                    }
                }

                // Outgoing sample bubble
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Surface(
                        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
                        color = previewPalette.outgoingBubble,
                        border = BorderStroke(0.8.dp, previewPalette.outgoingBubbleBorder),
                        modifier = Modifier.widthIn(max = 260.dp)
                    ) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            MokText(
                                text = "بسیار عالی، من هم با نت‌های جدید آماده‌ام!",
                                style = MaterialTheme.typography.bodySmall,
                                color = previewPalette.outgoingText
                            )
                            Row(
                                modifier = Modifier.align(Alignment.End),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MokText(
                                    text = JalaliCalendar.toPersianDigits("16:46"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = previewPalette.outgoingSubtext
                                )
                                Icon(
                                    Icons.Default.DoneAll,
                                    contentDescription = null,
                                    tint = previewPalette.checkRead,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatThemeModeSection(
    selectedMode: ChatThemeMode,
    palette: ChatPalette,
    onSelectMode: (ChatThemeMode) -> Unit,
    patternEnabled: Boolean,
    onTogglePattern: (Boolean) -> Unit,
    dimAmount: Float,
    onDimChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MokText(
            text = "حالت نمایش گفتگو",
            style = MaterialTheme.typography.titleSmall,
            color = palette.headerContent,
            fontWeight = FontWeight.Normal
        )

        ChatThemeMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            val icon = when (mode) {
                ChatThemeMode.LIGHT -> Icons.Default.LightMode
                ChatThemeMode.DARK -> Icons.Default.DarkMode
                ChatThemeMode.AUTO -> Icons.Default.BrightnessAuto
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) palette.accent.copy(alpha = 0.12f) else palette.surfaceCard,
                border = BorderStroke(
                    width = if (selected) 1.3.dp else 0.8.dp,
                    color = if (selected) palette.accent else palette.surfaceBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectMode(mode) }
                    .testTag("chat_theme_mode_${mode.key}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.accent.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        MokText(
                            text = mode.labelFa,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.headerContent,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = mode.subtitleFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.headerSubtext
                        )
                    }
                    if (selected) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "انتخاب‌شده", tint = palette.accent)
                    } else {
                        RadioButton(
                            selected = false,
                            onClick = { onSelectMode(mode) },
                            colors = RadioButtonDefaults.colors(unselectedColor = palette.headerSubtext)
                        )
                    }
                }
            }
        }

        // Pattern toggle & contrast slider
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.surfaceCard,
            border = BorderStroke(0.8.dp, palette.surfaceBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        MokText(
                            text = "طرح‌های ظریف روی پس‌زمینه",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.headerContent,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = "نمایش نت‌های موسیقی و نقوش هندسی روی رنگ‌های ساده",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.headerSubtext
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = patternEnabled,
                        onCheckedChange = onTogglePattern,
                        colors = SwitchDefaults.colors(checkedThumbColor = palette.onAccent, checkedTrackColor = palette.accent),
                        modifier = Modifier.testTag("chat_pattern_toggle")
                    )
                }

                val pct = JalaliCalendar.toPersianDigits("${(dimAmount * 100).toInt()}٪")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MokText(
                        text = "لایه تیرگی پس‌زمینه (خوانایی متن)",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.headerContent,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = pct,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent,
                        fontWeight = FontWeight.Normal
                    )
                }
                Slider(
                    value = dimAmount.coerceIn(0f, 0.75f),
                    onValueChange = onDimChange,
                    valueRange = 0f..0.75f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("chat_dim_slider")
                )
            }
        }
    }
}
