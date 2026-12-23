package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.HierarchicalFilterNode
import com.example.data.model.SectionManagementAction
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.UnifiedMembershipRow
import com.example.ui.screens.ProfileAvatarImage
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar

@Composable
fun HierarchicalCategoryDropdown(
    nodes: List<HierarchicalFilterNode>,
    selectedKey: String,
    onSelectKey: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "hierarchical_filter_dropdown"
) {
    var expanded by remember { mutableStateOf(false) }
    val expandedNodes = remember {
        mutableStateMapOf<String, Boolean>().apply {
            nodes.forEach { put(it.key, false) }
        }
    }

    val selectedLabel = remember(nodes, selectedKey) {
        findFilterNodeLabel(nodes, selectedKey) ?: "همه بخش‌ها"
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = WarmWhite,
            border = BorderStroke(1.1.dp, GoldAccent.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { expanded = true }
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FilterList, contentDescription = null, tint = DeepGold)
                    Column {
                        MokText(
                            text = "دسته‌بندی سلسله‌مراتبی عضویت‌ها",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepGold
                        )
                        MokText(
                            text = selectedLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "باز کردن فیلتر سلسله‌مراتبی",
                    tint = DarkBrown
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .widthIn(min = 300.dp, max = 420.dp)
                .background(WarmWhite)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                nodes.forEach { node ->
                    HierarchicalFilterMenuBranch(
                        node = node,
                        depth = 0,
                        selectedKey = selectedKey,
                        expandedNodes = expandedNodes,
                        onSelect = { key ->
                            onSelectKey(key)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HierarchicalFilterMenuBranch(
    node: HierarchicalFilterNode,
    depth: Int,
    selectedKey: String,
    expandedNodes: MutableMap<String, Boolean>,
    onSelect: (String) -> Unit
) {
    val isSelected = selectedKey == node.key
    val hasChildren = node.children.isNotEmpty()
    val isExpanded = expandedNodes[node.key] ?: false
    val startPad = (depth * 14).dp

    val optionTestTag = when {
        node.key == "ALL" -> "section_filter_all"
        node.key.startsWith("TYPE:") -> "section_filter_${node.key.removePrefix("TYPE:")}"
        node.key.startsWith("SECTION_TYPE:") -> "section_filter_${node.key.removePrefix("SECTION_TYPE:")}"
        else -> "hierarchy_option_${node.key}"
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isSelected) MokDeepNavy else Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startPad)
            .testTag(optionTestTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { onSelect(node.key) }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MokText(
                text = node.label,
                style = MaterialTheme.typography.bodySmall,
                color = if (isSelected) GoldLight else DarkBrown,
                fontWeight = if (isSelected || depth == 0) FontWeight.Normal else FontWeight.Normal,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (node.pendingCount > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = FestivalAmber.copy(alpha = 0.2f)
                ) {
                    MokText(
                        text = "${JalaliCalendar.toPersianDigits(node.pendingCount.toString())} در انتظار",
                        style = MaterialTheme.typography.labelSmall,
                        color = FestivalAmber,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            } else if (node.totalCount > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = (if (isSelected) GoldLight else DeepGold).copy(alpha = 0.16f)
                ) {
                    MokText(
                        text = JalaliCalendar.toPersianDigits(node.totalCount.toString()),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) GoldLight else DeepGold,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            if (hasChildren) {
                IconButton(
                    onClick = { expandedNodes[node.key] = !isExpanded },
                    modifier = Modifier.testTag("hierarchy_expand_${node.key}")
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "نمایش زیرمجموعه‌ها",
                        tint = if (isSelected) GoldLight else DarkBrown
                    )
                }
            }
        }
    }

    if (hasChildren && isExpanded) {
        node.children.forEach { child ->
            HierarchicalFilterMenuBranch(
                node = child,
                depth = depth + 1,
                selectedKey = selectedKey,
                expandedNodes = expandedNodes,
                onSelect = onSelect
            )
        }
    }
}

private fun findFilterNodeLabel(nodes: List<HierarchicalFilterNode>, key: String): String? {
    nodes.forEach { node ->
        if (node.key == key) return node.label
        val nested = findFilterNodeLabel(node.children, key)
        if (nested != null) return nested
    }
    return null
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MembershipRequestsCrmTable(
    rows: List<UnifiedMembershipRow>,
    selectedIds: Set<String>,
    onToggleSelect: (String) -> Unit,
    onSelectAll: (Boolean) -> Unit,
    sortBy: String,
    sortDir: String,
    onChangeSort: (String) -> Unit,
    onOpenDossier: (UnifiedMembershipRow) -> Unit,
    onApprove: (UnifiedMembershipRow) -> Unit,
    onReject: (UnifiedMembershipRow) -> Unit,
    onReview: (UnifiedMembershipRow) -> Unit,
    onBulkAction: (SectionManagementAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val allSelected = rows.isNotEmpty() && rows.all { it.id in selectedIds }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("crm_pending_requests_table_container"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Sort controls & Bulk toolbar
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "createdAt" to "تاریخ ثبت",
                "userName" to "نام",
                "sectionTitle" to "بخش",
                "status" to "وضعیت"
            ).forEach { (key, label) ->
                val active = sortBy == key
                FilterChip(
                    selected = active,
                    onClick = { onChangeSort(key) },
                    label = {
                        MokText(
                            text = if (active) "$label ${if (sortDir == "asc") "↑" else "↓"}" else label,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                )
            }
        }

        if (selectedIds.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MokDeepNavy,
                border = BorderStroke(1.dp, MetallicGoldBrush),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("crm_pending_bulk_bar")
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MokText(
                        text = "${JalaliCalendar.toPersianDigits(selectedIds.size.toString())} مورد انتخاب‌شده",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    Button(
                        onClick = { onBulkAction(SectionManagementAction.APPROVE) },
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("bulk_approve_btn")
                    ) {
                        MokText("تأیید گروهی (۳۰ روزه)")
                    }
                    Button(
                        onClick = { onBulkAction(SectionManagementAction.REJECT) },
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("bulk_reject_btn")
                    ) {
                        MokText("رد گروهی")
                    }
                    OutlinedButton(
                        onClick = { onSelectAll(false) },
                        border = BorderStroke(1.dp, GoldLight)
                    ) {
                        MokText("لغو انتخاب", color = GoldLight)
                    }
                }
            }
        }

        // Horizontally scrollable CRM Table
        val scrollState = rememberScrollState()
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = WarmWhite,
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
            ) {
                // Header Row
                Row(
                    modifier = Modifier
                        .background(MokDeepNavy)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = allSelected,
                        onCheckedChange = { onSelectAll(it) },
                        colors = CheckboxDefaults.colors(checkedColor = GoldLight, uncheckedColor = WarmWhite)
                    )
                    TableHeaderCell("ردیف", 52.dp)
                    TableHeaderCell("تصویر پروفایل", 82.dp)
                    TableHeaderCell("نام و نام خانوادگی", 150.dp)
                    TableHeaderCell("شماره تماس", 120.dp)
                    TableHeaderCell("بخش درخواستی", 155.dp)
                    TableHeaderCell("دسته اصلی و زیرمجموعه", 160.dp)
                    TableHeaderCell("تاریخ و ساعت ثبت", 150.dp)
                    TableHeaderCell("زمان سپری‌شده", 105.dp)
                    TableHeaderCell("وضعیت", 115.dp)
                    TableHeaderCell("عملیات", 260.dp)
                }

                rows.forEachIndexed { idx, row ->
                    val checked = row.id in selectedIds
                    val zebra = if (idx % 2 == 0) WarmWhite else Color(0xFFFAF5EA)
                    Row(
                        modifier = Modifier
                            .background(zebra)
                            .clickable { onOpenDossier(row) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("section_pending_item_${row.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggleSelect(row.id) }
                        )
                        TableBodyCell(JalaliCalendar.toPersianDigits((idx + 1).toString()), 52.dp, bold = true)
                        Box(modifier = Modifier.width(82.dp), contentAlignment = Alignment.Center) {
                            ProfileAvatarImage(
                                avatarUrl = row.userAvatarUrl,
                                modifier = Modifier.size(36.dp).clip(CircleShape),
                                applyDefaultTag = false
                            )
                        }
                        TableBodyCell(row.userName.ifBlank { row.userId }, 150.dp, bold = true)
                        TableBodyCell(row.userPhone.ifBlank { "—" }, 120.dp)
                        TableBodyCell(row.sectionTitle.ifBlank { row.sectionId }, 155.dp, color = DeepGold, bold = true)
                        TableBodyCell(
                            text = buildString {
                                append(row.mainCategoryLabel)
                                val sub = row.subCategoryLabel.ifBlank { row.subUnit }
                                if (sub.isNotBlank()) append(" / $sub")
                            },
                            width = 160.dp
                        )
                        TableBodyCell(JalaliCalendar.formatIsoDateTimeJalali(row.createdAt, "—"), 150.dp)
                        TableBodyCell(row.elapsedTimeLabel, 105.dp)
                        Box(modifier = Modifier.width(115.dp)) {
                            MembershipValidityStatusChip(row)
                        }
                        Row(
                            modifier = Modifier.width(260.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onOpenDossier(row) },
                                modifier = Modifier.testTag("section_dossier_btn_${row.id}")
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = "مشاهده پرونده", tint = ClassicalNavy)
                            }
                            Button(
                                onClick = { onApprove(row) },
                                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("section_approve_btn_${row.id}")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "تأیید عضویت", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                MokText("تأیید", style = MaterialTheme.typography.labelSmall)
                            }
                            Button(
                                onClick = { onReject(row) },
                                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("section_reject_btn_${row.id}")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "رد درخواست", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                MokText("رد", style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(
                                onClick = { onReview(row) },
                                modifier = Modifier.testTag("section_review_suspend_btn_${row.id}")
                            ) {
                                Icon(Icons.Default.FactCheck, contentDescription = "بررسی تکمیلی", tint = MokRoyalNavy)
                            }
                        }
                    }
                    HorizontalDivider(color = GoldAccent.copy(alpha = 0.2f))
                }
            }
        }
    }
}

@Composable
fun ActiveMembersValidityTable(
    rows: List<UnifiedMembershipRow>,
    expiringSoonOnly: Boolean,
    expiringSoonCount: Int,
    onToggleExpiringSoon: () -> Unit,
    onExportCsv: () -> Unit,
    onOpenDossier: (UnifiedMembershipRow) -> Unit,
    onRenew: (UnifiedMembershipRow) -> Unit,
    onRevoke: (UnifiedMembershipRow) -> Unit,
    onShowHistory: (UnifiedMembershipRow) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("active_members_validity_table_container"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = expiringSoonOnly,
                onClick = onToggleExpiringSoon,
                leadingIcon = { Icon(Icons.Default.WarningAmber, contentDescription = null) },
                label = {
                    val suffix = if (expiringSoonCount > 0) " (${JalaliCalendar.toPersianDigits(expiringSoonCount.toString())})" else ""
                    MokText("نزدیک انقضا (≤ ۵ روز)$suffix")
                },
                modifier = Modifier.testTag("active_expiring_soon_filter_chip")
            )
            OutlinedButton(
                onClick = onExportCsv,
                border = BorderStroke(1.dp, TraditionalJade),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("active_members_export_csv_btn")
            ) {
                Icon(Icons.Default.TableView, contentDescription = "خروجی اکسل", tint = TraditionalJade)
                Spacer(Modifier.width(4.dp))
                MokText("خروجی Excel", color = TraditionalJade, fontWeight = FontWeight.Normal)
            }
        }

        val scrollState = rememberScrollState()
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = WarmWhite,
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
            ) {
                Row(
                    modifier = Modifier
                        .background(MokDeepNavy)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TableHeaderCell("ردیف و تصویر", 95.dp)
                    TableHeaderCell("نام و نام خانوادگی", 150.dp)
                    TableHeaderCell("شماره تماس", 120.dp)
                    TableHeaderCell("نام ساختار", 150.dp)
                    TableHeaderCell("دسته اصلی و زیرمجموعه", 155.dp)
                    TableHeaderCell("تاریخ تأیید", 145.dp)
                    TableHeaderCell("شروع و پایان اعتبار", 185.dp)
                    TableHeaderCell("وضعیت", 150.dp)
                    TableHeaderCell("عملیات", 270.dp)
                }

                rows.forEachIndexed { idx, row ->
                    val zebra = when {
                        row.status == SectionMembershipStatus.EXPIRED -> ErrorRed.copy(alpha = 0.06f)
                        row.isExpiringSoon -> FestivalAmber.copy(alpha = 0.08f)
                        idx % 2 == 0 -> WarmWhite
                        else -> Color(0xFFFAF5EA)
                    }
                    Row(
                        modifier = Modifier
                            .background(zebra)
                            .clickable { onOpenDossier(row) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("section_active_item_${row.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.width(95.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MokText(
                                text = JalaliCalendar.toPersianDigits((idx + 1).toString()),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            ProfileAvatarImage(
                                avatarUrl = row.userAvatarUrl,
                                modifier = Modifier.size(34.dp).clip(CircleShape),
                                applyDefaultTag = false
                            )
                        }
                        TableBodyCell(row.userName.ifBlank { row.userId }, 150.dp, bold = true)
                        TableBodyCell(row.userPhone.ifBlank { "—" }, 120.dp)
                        TableBodyCell(row.sectionTitle.ifBlank { row.sectionId }, 150.dp, color = DeepGold, bold = true)
                        TableBodyCell(
                            text = buildString {
                                append(row.mainCategoryLabel)
                                val sub = row.subCategoryLabel.ifBlank { row.subUnit }
                                if (sub.isNotBlank()) append(" / $sub")
                            },
                            width = 155.dp
                        )
                        TableBodyCell(JalaliCalendar.formatIsoDateTimeJalali(row.approvedAt.ifBlank { row.reviewedAt }, "—"), 145.dp)
                        val startLbl = JalaliCalendar.formatIsoDateTimeJalali(row.startAt, "—")
                        val endLbl = JalaliCalendar.formatIsoDateTimeJalali(row.endAt, "—")
                        TableBodyCell("از $startLbl\nتا $endLbl", 185.dp)
                        Box(modifier = Modifier.width(150.dp)) {
                            MembershipValidityStatusChip(row)
                        }
                        Row(
                            modifier = Modifier.width(270.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onRenew(row) },
                                colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = Color.White),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("section_renew_btn_${row.id}")
                            ) {
                                Icon(Icons.Default.Autorenew, contentDescription = "تمدید عضویت", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                MokText("تمدید ۳۰ روز", style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(
                                onClick = { onShowHistory(row) },
                                modifier = Modifier.testTag("section_history_btn_${row.id}")
                            ) {
                                Icon(Icons.Default.History, contentDescription = "تاریخچه عضویت", tint = ClassicalNavy)
                            }
                            IconButton(
                                onClick = { onRevoke(row) },
                                modifier = Modifier.testTag("section_reject_btn_${row.id}")
                            ) {
                                Icon(Icons.Default.Block, contentDescription = "لغو عضویت", tint = ErrorRed)
                            }
                        }
                    }
                    HorizontalDivider(color = GoldAccent.copy(alpha = 0.2f))
                }
            }
        }
    }
}

@Composable
private fun TableHeaderCell(text: String, width: Dp) {
    MokText(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = GoldLight,
        fontWeight = FontWeight.Normal,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 4.dp)
    )
}

@Composable
private fun TableBodyCell(
    text: String,
    width: Dp,
    color: Color = DarkBrown,
    bold: Boolean = false
) {
    MokText(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = color,
        fontWeight = if (bold) FontWeight.Normal else FontWeight.Normal,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 4.dp)
    )
}
