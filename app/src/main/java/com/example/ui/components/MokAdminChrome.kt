package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MokAdminPalette
import com.example.util.JalaliCalendar

data class AdminStatusStyle(
    val textColor: Color,
    val bgColor: Color,
    val borderColor: Color
)

fun adminStatusStyleFor(rawStatus: String): AdminStatusStyle = when (rawStatus.trim().uppercase()) {
    "ACTIVE", "APPROVED", "PUBLISHED", "RESOLVED" -> AdminStatusStyle(
        textColor = MokAdminPalette.Success,
        bgColor = MokAdminPalette.SuccessBg,
        borderColor = MokAdminPalette.SuccessBorder
    )
    "PENDING", "NEW", "REVIEWING", "UNDER_REVIEW", "NEEDS_INFO", "INACTIVE", "EXPIRING_SOON" -> AdminStatusStyle(
        textColor = MokAdminPalette.Warning,
        bgColor = MokAdminPalette.WarningBg,
        borderColor = MokAdminPalette.WarningBorder
    )
    "REJECTED", "EXPIRED", "REVOKED", "BLOCKED", "ERROR" -> AdminStatusStyle(
        textColor = MokAdminPalette.Danger,
        bgColor = MokAdminPalette.DangerBg,
        borderColor = MokAdminPalette.DangerBorder
    )
    "SUSPENDED", "ON_HOLD", "REVIEWED" -> AdminStatusStyle(
        textColor = MokAdminPalette.Info,
        bgColor = MokAdminPalette.InfoBg,
        borderColor = MokAdminPalette.InfoBorder
    )
    else -> AdminStatusStyle(
        textColor = MokAdminPalette.Neutral,
        bgColor = MokAdminPalette.NeutralBg,
        borderColor = MokAdminPalette.NeutralBorder
    )
}

@Composable
fun MokAdminStatusBadge(
    label: String,
    rawStatus: String,
    modifier: Modifier = Modifier
) {
    val style = adminStatusStyleFor(rawStatus)
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = style.bgColor,
        border = BorderStroke(0.8.dp, style.borderColor),
        modifier = modifier
    ) {
        Text(
            text = label,
            color = style.textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
        )
    }
}

@Composable
fun MokAdminCountChip(
    count: Int,
    color: Color = MokAdminPalette.Navy700,
    bgColor: Color = MokAdminPalette.Navy50,
    prefix: String = "",
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(0.6.dp, color.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Text(
            text = "$prefix${JalaliCalendar.toPersianDigits(count.toString())}",
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
        )
    }
}

/**
 * Clean collapsible accordion card for grouping tools, filters, and lists
 * across the entire MOK Admin Panel.
 */
@Composable
fun MokAdminAccordionSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    icon: ImageVector? = null,
    countBadge: Int? = null,
    alertBadgeCount: Int = 0,
    headerTag: String = "",
    trailingAction: (@Composable () -> Unit)? = null,
    contentPaddingDp: Int = 10,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = MokAdminPalette.Surface,
        border = BorderStroke(
            width = if (expanded) 1.dp else 0.8.dp,
            color = if (expanded) MokAdminPalette.Navy700.copy(alpha = 0.45f) else MokAdminPalette.Border
        ),
        shadowElevation = if (expanded) 1.dp else 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (expanded) MokAdminPalette.Navy50 else MokAdminPalette.Surface)
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .let { if (headerTag.isNotBlank()) it.testTag(headerTag) else it },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (icon != null) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (expanded) MokAdminPalette.Navy800 else MokAdminPalette.Navy50),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = if (expanded) MokAdminPalette.TextOnNavy else MokAdminPalette.Navy700,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MokAdminPalette.Navy900,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 9.5.sp,
                            color = MokAdminPalette.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (alertBadgeCount > 0) {
                    MokAdminCountChip(
                        count = alertBadgeCount,
                        color = MokAdminPalette.Danger,
                        bgColor = MokAdminPalette.DangerBg,
                        prefix = "جدید "
                    )
                }
                if (countBadge != null && countBadge > 0) {
                    MokAdminCountChip(
                        count = countBadge,
                        color = MokAdminPalette.Navy700,
                        bgColor = MokAdminPalette.Navy100
                    )
                }
                if (trailingAction != null) {
                    trailingAction()
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "بستن بخش $title" else "باز کردن بخش $title",
                    tint = MokAdminPalette.Navy700,
                    modifier = Modifier.size(18.dp)
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MokAdminPalette.Border, thickness = 0.8.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(contentPaddingDp.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
fun MokAdminKpiTile(
    label: String,
    count: Int,
    accent: Color = MokAdminPalette.Navy800,
    selected: Boolean = false,
    tag: String = "",
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MokAdminPalette.Navy800 else MokAdminPalette.Surface,
        border = BorderStroke(
            width = if (selected) 1.2.dp else 0.8.dp,
            color = if (selected) MokAdminPalette.Navy900 else MokAdminPalette.Border
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(clickableModifier)
            .let { if (tag.isNotBlank()) it.testTag(tag) else it }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = JalaliCalendar.toPersianDigits(count.toString()),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) MokAdminPalette.TextOnNavy else accent,
                maxLines = 1
            )
            Text(
                text = label,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (selected) MokAdminPalette.TextOnNavyMuted else MokAdminPalette.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MokAdminInfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = MokAdminPalette.TextMuted,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(112.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = value.ifBlank { "—" },
            fontSize = 11.sp,
            color = MokAdminPalette.TextPrimary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
    }
}
