package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar

data class MokDropdownOption<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
    val count: Int? = null,
    val badgeColor: Color? = null,
    val enabled: Boolean = true,
    val testTag: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> MokStandardDropdown(
    options: List<MokDropdownOption<T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "انتخاب کنید",
    enabled: Boolean = true,
    isLoading: Boolean = false,
    matchAnchorWidth: Boolean = true,
    supportingText: String? = null,
    testTag: String,
    optionTagSuffix: (T) -> String = { it?.toString()?.ifBlank { "ALL" } ?: "ALL" }
) {
    var expanded by remember { mutableStateOf(false) }
    val effectiveEnabled = enabled && !isLoading && options.isNotEmpty()
    val selectedOption = remember(options, selectedValue) {
        options.firstOrNull { it.value == selectedValue }
    }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded && effectiveEnabled) 180f else 0f,
        label = "dropdown_chevron_rotation"
    )
    val accentColor = selectedOption?.badgeColor ?: DeepGold

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (!label.isNullOrBlank()) {
                MokText(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            }

            ExposedDropdownMenuBox(
                expanded = expanded && effectiveEnabled,
                onExpandedChange = { next ->
                    if (effectiveEnabled) expanded = next
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                val selectedText = selectedOption?.label ?: placeholder
                val a11yDescription = buildString {
                    if (!label.isNullOrBlank()) append(label).append(": ")
                    append(selectedText)
                    selectedOption?.count?.let { c ->
                        append(" (").append(JalaliCalendar.toPersianDigits(c.toString())).append(")")
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (effectiveEnabled) WarmWhite else CreamBg.copy(alpha = 0.85f),
                    border = BorderStroke(
                        width = if (expanded) 1.5.dp else 1.dp,
                        color = when {
                            !effectiveEnabled -> GoldAccent.copy(alpha = 0.35f)
                            expanded -> DeepGold
                            selectedOption?.badgeColor != null -> selectedOption.badgeColor.copy(alpha = 0.65f)
                            else -> GoldAccent.copy(alpha = 0.72f)
                        }
                    ),
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = effectiveEnabled)
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .semantics(mergeDescendants = true) {
                            role = Role.DropdownList
                            contentDescription = a11yDescription
                        }
                        .testTag(testTag)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        selectedOption?.icon?.let { ic ->
                            Icon(
                                imageVector = ic,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        MokText(
                            text = selectedText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (effectiveEnabled) DarkBrown else DarkBrown.copy(alpha = 0.55f),
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        selectedOption?.count?.let { c ->
                            DropdownCountBadge(
                                count = c,
                                accentColor = accentColor,
                                highlighted = true
                            )
                        }
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = DeepGold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = if (expanded) "بستن منو" else "باز کردن منو",
                                tint = if (effectiveEnabled) DeepGold else DeepGold.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(chevronRotation)
                            )
                        }
                    }
                }

                ExposedDropdownMenu(
                    expanded = expanded && effectiveEnabled,
                    onDismissRequest = { expanded = false },
                    matchTextFieldWidth = matchAnchorWidth,
                    modifier = Modifier
                        .background(WarmWhite)
                        .widthIn(min = 200.dp, max = 420.dp)
                        .heightIn(max = 320.dp)
                        .testTag("${testTag}_menu")
                ) {
                    options.forEachIndexed { idx, opt ->
                        val isSelected = opt.value == selectedValue
                        val itemTint = opt.badgeColor ?: if (isSelected) TraditionalJade else DarkBrown
                        val resolvedItemTag = opt.testTag ?: "${testTag}_option_${optionTagSuffix(opt.value)}"
                        DropdownMenuItem(
                            enabled = opt.enabled,
                            onClick = {
                                expanded = false
                                if (opt.enabled) {
                                    onSelect(opt.value)
                                }
                            },
                            leadingIcon = opt.icon?.let { ic ->
                                {
                                    Icon(
                                        imageVector = ic,
                                        contentDescription = null,
                                        tint = if (opt.enabled) itemTint else DarkBrown.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            trailingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "انتخاب‌شده",
                                        tint = TraditionalJade,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else null,
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MokText(
                                        text = opt.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = when {
                                            !opt.enabled -> DarkBrown.copy(alpha = 0.4f)
                                            isSelected -> TraditionalJade
                                            else -> DarkBrown
                                        },
                                        fontWeight = if (isSelected) FontWeight.Normal else FontWeight.Normal,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    opt.count?.let { c ->
                                        DropdownCountBadge(
                                            count = c,
                                            accentColor = opt.badgeColor ?: if (isSelected) TraditionalJade else DeepGold,
                                            highlighted = isSelected
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .background(if (isSelected) GoldLight.copy(alpha = 0.18f) else Color.Transparent)
                                .testTag(resolvedItemTag)
                        )
                        if (idx < options.lastIndex) {
                            HorizontalDivider(color = GoldAccent.copy(alpha = 0.16f))
                        }
                    }
                }
            }

            if (!supportingText.isNullOrBlank()) {
                MokText(
                    text = supportingText,
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepGold
                )
            }
        }
    }
}

@Composable
private fun DropdownCountBadge(
    count: Int,
    accentColor: Color,
    highlighted: Boolean
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accentColor.copy(alpha = if (highlighted) 0.16f else 0.10f),
        border = BorderStroke(0.6.dp, accentColor.copy(alpha = 0.35f))
    ) {
        MokText(
            text = JalaliCalendar.toPersianDigits(count.toString()),
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
