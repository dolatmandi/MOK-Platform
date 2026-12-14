package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PortalAuthSession
import com.example.data.model.SectionManagementAction
import com.example.data.model.SectionMembershipAuditLog
import com.example.data.model.SectionMembershipCounts
import com.example.data.model.SectionMembershipItem
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SectionType
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite

private val ApproveGreen = Color(0xFF1B8E3E)
private val RejectRed = Color(0xFFC62828)
private val ReviewBlue = Color(0xFF1565C0)

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.sectionMembershipManagementSection(
    memberships: List<SectionMembershipItem>,
    counts: SectionMembershipCounts,
    auditLogs: List<SectionMembershipAuditLog>,
    selectedSectionFilter: SectionType?,
    onSelectSectionFilter: (SectionType?) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    activeSubTab: String,
    onSelectSubTab: (String) -> Unit,
    showSuspendedList: Boolean,
    onToggleSuspendedList: () -> Unit,
    onRefresh: () -> Unit,
    onPerformAction: (
        membership: SectionMembershipItem,
        action: SectionManagementAction,
        adminNote: String,
        allowResubmit: Boolean
    ) -> Unit
) {
    val filteredBySection = rememberSectionFilter(memberships, selectedSectionFilter, searchQuery)
    val pendingList = filteredBySection.filter { it.status.isPendingBucket }
    val activeList = filteredBySection.filter { it.status == SectionMembershipStatus.ACTIVE }
    val restrictedList = filteredBySection.filter {
        it.status == SectionMembershipStatus.SUSPENDED ||
            it.status == SectionMembershipStatus.REJECTED ||
            it.status == SectionMembershipStatus.REVOKED
    }

    item {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = LuxuryBlack,
            border = BorderStroke(1.3.dp, MetallicGoldBrush),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("section_membership_header_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = GoldLight)
                        Text(
                            text = "مدیریت مستقل عضویت ۴ بخش",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldLight,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("section_membership_refresh_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "بروزرسانی فهرست عضویت", tint = GoldLight)
                    }
                }
                Text(
                    text = "تأیید عضویت هر تالار، باشگاه/کلوب، خانه یا تشکل کاملاً مستقل است و هیچ‌گونه تأیید خودکار بین بخش‌ها انجام نمی‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmWhite.copy(alpha = 0.88f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CountPill(
                        label = "در انتظار تأیید",
                        count = pendingList.size,
                        totalHint = counts.pending,
                        color = FestivalAmber,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("section_pending_count_badge")
                    )
                    CountPill(
                        label = "اعضای فعال",
                        count = activeList.size,
                        totalHint = counts.active,
                        color = ApproveGreen,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("section_active_count_badge")
                    )
                    CountPill(
                        label = "معلق / لغو",
                        count = restrictedList.size,
                        totalHint = counts.suspended + counts.revoked + counts.rejected,
                        color = ReviewBlue,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("section_restricted_count_badge")
                    )
                }
            }
        }
    }

    item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = activeSubTab == "LISTS",
                    onClick = { onSelectSubTab("LISTS") },
                    leadingIcon = { Icon(Icons.Default.Groups, contentDescription = null) },
                    label = { Text("فهرست‌های عضویت") },
                    modifier = Modifier.testTag("section_subtab_lists")
                )
                FilterChip(
                    selected = activeSubTab == "AUDIT",
                    onClick = { onSelectSubTab("AUDIT") },
                    leadingIcon = { Icon(Icons.Default.History, contentDescription = null) },
                    label = { Text("تاریخچه ممیزی (${auditLogs.size})") },
                    modifier = Modifier.testTag("section_subtab_audit")
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = selectedSectionFilter == null,
                    onClick = { onSelectSectionFilter(null) },
                    label = { Text("همه بخش‌ها") },
                    modifier = Modifier.testTag("section_filter_all")
                )
                SectionType.entries.forEach { sec ->
                    FilterChip(
                        selected = selectedSectionFilter == sec,
                        onClick = { onSelectSectionFilter(sec) },
                        label = { Text(sec.pluralLabel) },
                        modifier = Modifier.testTag("section_filter_${sec.wireValue}")
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                label = { Text("جستجو بر اساس نام عضو، شماره تماس یا نام بخش") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("section_membership_search_input")
            )
        }
    }

    if (activeSubTab == "AUDIT") {
        val visibleLogs = auditLogs.filter {
            selectedSectionFilter == null || it.sectionType == selectedSectionFilter
        }
        if (visibleLogs.isEmpty()) {
            item {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                    Text(
                        text = "هنوز رویداد ممیزی برای این فیلتر ثبت نشده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(visibleLogs, key = { "sec_audit_${it.id}" }) { log ->
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${log.action} • ${log.sectionType.persianLabel} (${log.sectionId})",
                            style = MaterialTheme.typography.labelLarge,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "وضعیت: ${log.previousStatus.ifBlank { "—" }} ← ${log.newStatus} • کاربر: ${log.userId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepGold
                        )
                        if (log.note.isNotBlank()) {
                            Text("یادداشت: ${log.note}", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                        }
                        Text(
                            text = "اقدام‌کننده: ${log.actorUsername} (${log.actorRole}) • ${log.createdAt}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        return
    }

    // --- LIST A: PENDING MEMBERSHIP REQUESTS ---
    item {
        Surface(
            color = FestivalAmber.copy(alpha = 0.14f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("section_pending_list_header")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.HourglassTop, contentDescription = null, tint = DarkBrown)
                    Text(
                        text = "الف) درخواست‌های عضویت در انتظار تأیید",
                        style = MaterialTheme.typography.titleSmall,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    color = FestivalAmber,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "${pendingList.size} مورد",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }

    if (pendingList.isEmpty()) {
        item {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                Text(
                    text = "درخواست عضویت در انتظار تأیید برای این بخش وجود ندارد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBrown,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    } else {
        items(pendingList, key = { "sec_pend_${it.id}" }) { item ->
            SectionMembershipRowCard(
                item = item,
                onPerformAction = onPerformAction,
                cardTestTag = "section_pending_item_${item.id}"
            )
        }
    }

    // --- LIST B: ACTIVE MEMBERS ---
    item {
        Spacer(Modifier.height(4.dp))
        Surface(
            color = ApproveGreen.copy(alpha = 0.12f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ApproveGreen.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("section_active_list_header")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ApproveGreen)
                    Text(
                        text = "ب) اعضای فعال و تأییدشده",
                        style = MaterialTheme.typography.titleSmall,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    color = ApproveGreen,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "${activeList.size} عضو فعال",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }

    if (activeList.isEmpty()) {
        item {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                Text(
                    text = "هنوز عضو فعالی در این بخش ثبت نشده است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBrown,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    } else {
        items(activeList, key = { "sec_act_${it.id}" }) { item ->
            SectionMembershipRowCard(
                item = item,
                onPerformAction = onPerformAction,
                cardTestTag = "section_active_item_${item.id}"
            )
        }
    }

    // --- LIST C: SUSPENDED / REVOKED / REJECTED ---
    if (restrictedList.isNotEmpty()) {
        item {
            OutlinedButton(
                onClick = onToggleSuspendedList,
                border = BorderStroke(1.dp, ReviewBlue.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("section_toggle_restricted_btn")
            ) {
                Text(
                    text = if (showSuspendedList) {
                        "بستن فهرست معلق / ردشده / لغوشده (${restrictedList.size})"
                    } else {
                        "نمایش سوابق معلق / ردشده / لغوشده (${restrictedList.size})"
                    },
                    color = DarkBrown,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        if (showSuspendedList) {
            items(restrictedList, key = { "sec_rest_${it.id}" }) { item ->
                SectionMembershipRowCard(
                    item = item,
                    onPerformAction = onPerformAction,
                    cardTestTag = "section_restricted_item_${item.id}"
                )
            }
        }
    }
}

private fun rememberSectionFilter(
    list: List<SectionMembershipItem>,
    sectionFilter: SectionType?,
    query: String
): List<SectionMembershipItem> {
    val cleanQuery = query.trim().lowercase()
    return list.filter { item ->
        val matchesSection = sectionFilter == null || item.sectionType == sectionFilter
        val matchesQuery = cleanQuery.isBlank() ||
            item.userName.lowercase().contains(cleanQuery) ||
            item.userPhone.lowercase().contains(cleanQuery) ||
            item.sectionTitle.lowercase().contains(cleanQuery) ||
            item.sectionId.lowercase().contains(cleanQuery) ||
            item.userId.lowercase().contains(cleanQuery)
        matchesSection && matchesQuery
    }
}

@Composable
private fun CountPill(
    label: String,
    count: Int,
    totalHint: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = GoldLight,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (totalHint != count && totalHint > 0) "$label (کل: $totalHint)" else label,
                style = MaterialTheme.typography.labelSmall,
                color = WarmWhite.copy(alpha = 0.9f)
            )
        }
    }
}

@Composable
private fun SectionMembershipRowCard(
    item: SectionMembershipItem,
    onPerformAction: (SectionMembershipItem, SectionManagementAction, String, Boolean) -> Unit,
    cardTestTag: String
) {
    var pendingConfirmAction by remember(item.id) { mutableStateOf<SectionManagementAction?>(null) }
    var noteInput by remember(item.id) { mutableStateOf(item.adminNote) }
    var allowResubmitInput by remember(item.id) { mutableStateOf(item.allowResubmit) }

    val statusColor = when (item.status) {
        SectionMembershipStatus.ACTIVE -> ApproveGreen
        SectionMembershipStatus.PENDING -> FestivalAmber
        SectionMembershipStatus.UNDER_REVIEW -> ReviewBlue
        SectionMembershipStatus.SUSPENDED -> ReviewBlue
        SectionMembershipStatus.REJECTED, SectionMembershipStatus.REVOKED -> RejectRed
    }

    val redAction = if (item.status == SectionMembershipStatus.ACTIVE) {
        SectionManagementAction.REVOKE
    } else {
        SectionManagementAction.REJECT
    }
    val blueAction = if (item.status == SectionMembershipStatus.ACTIVE) {
        SectionManagementAction.SUSPEND
    } else {
        SectionManagementAction.REVIEW
    }

    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(16.dp),
        borderStroke = BorderStroke(1.1.dp, statusColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(cardTestTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = item.userName.ifBlank { item.userId },
                        style = MaterialTheme.typography.titleSmall,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${item.sectionType.persianLabel}: ${item.sectionTitle.ifBlank { item.sectionId }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepGold,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Surface(
                    color = statusColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = item.status.persianLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (item.userPhone.isNotBlank() || item.trackKey.isNotBlank()) {
                Text(
                    text = buildString {
                        if (item.userPhone.isNotBlank()) append("تماس: ${item.userPhone}")
                        if (item.trackKey.isNotBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append("مسیر: ${item.trackKey}")
                        }
                        if (item.subUnit.isNotBlank()) append(" (${item.subUnit})")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (item.requestNote.isNotBlank()) {
                Text(
                    text = "توضیح درخواست‌کننده: ${item.requestNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBrown
                )
            }
            if (item.adminNote.isNotBlank()) {
                Text(
                    text = "یادداشت مدیر: ${item.adminNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor
                )
            }

            HorizontalDivider(color = GoldAccent.copy(alpha = 0.25f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // GREEN BUTTON – APPROVE
                Button(
                    onClick = { pendingConfirmAction = SectionManagementAction.APPROVE },
                    enabled = item.status != SectionMembershipStatus.ACTIVE,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ApproveGreen,
                        contentColor = Color.White,
                        disabledContainerColor = ApproveGreen.copy(alpha = 0.3f),
                        disabledContentColor = Color.White.copy(alpha = 0.8f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("section_approve_btn_${item.id}")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "تأیید عضویت")
                    Spacer(Modifier.width(4.dp))
                    Text("تأیید", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                }

                // RED BUTTON – REJECT / REVOKE
                Button(
                    onClick = { pendingConfirmAction = redAction },
                    enabled = item.status != SectionMembershipStatus.REJECTED && item.status != SectionMembershipStatus.REVOKED,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RejectRed,
                        contentColor = Color.White,
                        disabledContainerColor = RejectRed.copy(alpha = 0.3f),
                        disabledContentColor = Color.White.copy(alpha = 0.8f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("section_reject_btn_${item.id}")
                ) {
                    Icon(
                        imageVector = if (redAction == SectionManagementAction.REVOKE) Icons.Default.Block else Icons.Default.Close,
                        contentDescription = redAction.buttonLabel
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (redAction == SectionManagementAction.REVOKE) "لغو" else "رد",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                // BLUE BUTTON – REVIEW / SUSPEND
                Button(
                    onClick = { pendingConfirmAction = blueAction },
                    enabled = !(blueAction == SectionManagementAction.REVIEW && item.status == SectionMembershipStatus.UNDER_REVIEW) &&
                        !(blueAction == SectionManagementAction.SUSPEND && item.status == SectionMembershipStatus.SUSPENDED),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ReviewBlue,
                        contentColor = Color.White,
                        disabledContainerColor = ReviewBlue.copy(alpha = 0.3f),
                        disabledContentColor = Color.White.copy(alpha = 0.8f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("section_review_suspend_btn_${item.id}")
                ) {
                    Icon(
                        imageVector = if (blueAction == SectionManagementAction.SUSPEND) Icons.Default.PauseCircle else Icons.Default.FactCheck,
                        contentDescription = blueAction.buttonLabel
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (blueAction == SectionManagementAction.SUSPEND) "تعلیق" else "بررسی",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }

    pendingConfirmAction?.let { action ->
        val actionColor = when (action) {
            SectionManagementAction.APPROVE -> ApproveGreen
            SectionManagementAction.REJECT, SectionManagementAction.REVOKE -> RejectRed
            SectionManagementAction.REVIEW, SectionManagementAction.SUSPEND -> ReviewBlue
        }
        AlertDialog(
            onDismissRequest = { pendingConfirmAction = null },
            containerColor = WarmWhite,
            modifier = Modifier.testTag("section_action_confirm_dialog"),
            title = {
                Text(
                    text = "${action.buttonLabel} • ${item.userName.ifBlank { item.userId }}",
                    color = actionColor,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                val promptMessage = when (action) {
                    SectionManagementAction.APPROVE -> "آیا مطمئن هستید که می‌خواهید عضویت این کاربر را در این بخش تأیید و فعال کنید؟"
                    SectionManagementAction.REJECT -> "آیا مطمئن هستید که می‌خواهید این درخواست عضویت را رد کنید؟"
                    SectionManagementAction.REVOKE -> "آیا مطمئن هستید که می‌خواهید عضویت فعال این کاربر را لغو و دسترسی او را قطع کنید؟"
                    SectionManagementAction.REVIEW -> "آیا می‌خواهید این درخواست را در وضعیت بررسی تکمیلی قرار دهید؟"
                    SectionManagementAction.SUSPEND -> "با تعلیق موقت، سوابق کاربر حفظ می‌شود اما دسترسی او به این بخش مسدود خواهد شد."
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "$promptMessage\n\nبخش: ${item.sectionType.persianLabel} «${item.sectionTitle.ifBlank { item.sectionId }}»",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("یادداشت یا دلیل مدیر (اختیاری)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("section_action_note_input")
                    )
                    if (action == SectionManagementAction.REJECT) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = allowResubmitInput,
                                onCheckedChange = { allowResubmitInput = it },
                                modifier = Modifier.testTag("section_reject_allow_resubmit_checkbox")
                            )
                            Text(
                                text = "اجازه ارسال مجدد درخواست توسط کاربر",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPerformAction(
                            item,
                            action,
                            noteInput,
                            if (action == SectionManagementAction.REJECT) allowResubmitInput else false
                        )
                        pendingConfirmAction = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = actionColor, contentColor = Color.White),
                    modifier = Modifier.testTag("section_action_confirm_btn")
                ) {
                    Text("تأیید عملیات: ${action.buttonLabel}", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirmAction = null }) {
                    Text("انصراف", color = DarkBrown)
                }
            }
        )
    }
}

@Composable
fun SectionMembershipUserCard(
    sectionType: SectionType,
    sectionId: String,
    sectionTitle: String,
    portalSession: PortalAuthSession,
    membership: SectionMembershipItem?,
    onRequireAuth: () -> Unit,
    onRequestMembership: (note: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showRequestDialog by remember { mutableStateOf(false) }
    var noteInput by remember { mutableStateOf("") }

    val status = membership?.status
    val statusColor = when (status) {
        SectionMembershipStatus.ACTIVE -> ApproveGreen
        SectionMembershipStatus.PENDING -> FestivalAmber
        SectionMembershipStatus.UNDER_REVIEW, SectionMembershipStatus.SUSPENDED -> ReviewBlue
        SectionMembershipStatus.REJECTED, SectionMembershipStatus.REVOKED -> RejectRed
        null -> DeepGold
    }

    BetmoLuxuryGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("section_user_card_${sectionType.wireValue}_$sectionId"),
        shape = RoundedCornerShape(18.dp),
        borderStroke = BorderStroke(1.1.dp, statusColor.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "وضعیت عضویت مستقل در ${sectionType.persianLabel}",
                        style = MaterialTheme.typography.titleSmall,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = sectionTitle.ifBlank { sectionId },
                        style = MaterialTheme.typography.labelMedium,
                        color = DeepGold
                    )
                }
                Surface(
                    color = statusColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = status?.persianLabel ?: "عضویت ثبت نشده",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("section_user_status_${sectionType.wireValue}_$sectionId")
                    )
                }
            }

            when (status) {
                SectionMembershipStatus.ACTIVE -> {
                    Text(
                        text = "عضویت شما در این ${sectionType.persianLabel} فعال است و دسترسی به اتاق‌های صوتی خصوصی و امکانات اعضا برقرار می‌باشد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TraditionalJade
                    )
                }
                SectionMembershipStatus.SUSPENDED -> {
                    Surface(
                        color = ReviewBlue.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ReviewBlue.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "عضویت شما در این ${sectionType.persianLabel} موقتاً معلق شده است؛ سوابق شما محفوظ بوده اما تا رفع تعلیق امکان استفاده از دسترسی‌های اختصاصی این بخش وجود ندارد.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ReviewBlue,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                SectionMembershipStatus.REVOKED, SectionMembershipStatus.REJECTED -> {
                    Surface(
                        color = RejectRed.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RejectRed.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (status == SectionMembershipStatus.REVOKED) {
                                "عضویت شما در این ${sectionType.persianLabel} لغو شده است. در صورت نیاز می‌توانید درخواست بررسی مجدد ارسال کنید."
                            } else {
                                "درخواست عضویت قبلی شما در این ${sectionType.persianLabel} رد شده است."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = RejectRed,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                SectionMembershipStatus.PENDING, SectionMembershipStatus.UNDER_REVIEW -> {
                    Text(
                        text = "درخواست عضویت شما فقط برای همین ${sectionType.persianLabel} ثبت شده و در انتظار تصمیم مستقل مدیر این بخش است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown
                    )
                }
                null -> {
                    Text(
                        text = "عضویت در هر بخش کاملاً مستقل است؛ درخواست عضویت در «$sectionTitle» فقط برای همین بخش بررسی و ذخیره می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.85f)
                    )
                }
            }

            if (membership != null && membership.adminNote.isNotBlank()) {
                Text(
                    text = "پاسخ مدیریت: ${membership.adminNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor
                )
            }

            if (status == null || status == SectionMembershipStatus.REJECTED || status == SectionMembershipStatus.REVOKED) {
                Button(
                    onClick = {
                        if (!portalSession.authenticated) {
                            onRequireAuth()
                        } else {
                            showRequestDialog = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("section_membership_request_btn_${sectionType.wireValue}_$sectionId")
                ) {
                    Text(
                        text = if (status == null) {
                            "درخواست عضویت در $sectionTitle"
                        } else {
                            "ثبت مجدد درخواست عضویت در $sectionTitle"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showRequestDialog) {
        AlertDialog(
            onDismissRequest = { showRequestDialog = false },
            containerColor = WarmWhite,
            title = {
                Text(
                    text = "درخواست عضویت در ${sectionType.persianLabel}: $sectionTitle",
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "این درخواست فقط برای بخش «$sectionTitle» ثبت می‌شود و عضویت سایر بخش‌ها را تغییر نمی‌دهد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("توضیح یا معرفی کوتاه (اختیاری)") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("section_membership_request_note_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRequestMembership(noteInput)
                        noteInput = ""
                        showRequestDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier.testTag("section_membership_request_confirm_btn")
                ) {
                    Text("ارسال درخواست", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRequestDialog = false }) {
                    Text("انصراف", color = DarkBrown)
                }
            }
        )
    }
}
