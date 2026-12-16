package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AdminTicketDetail
import com.example.data.model.AdminTicketsPage
import com.example.data.model.AssignableAdminSummary
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.data.model.TicketFilterQuery
import com.example.ui.components.AdminEntityActionBar
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.VoiceMessagePlayerRow
import com.example.ui.components.VoiceMessageRecorderBar
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar
import com.example.util.ServerClock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal fun ticketPriorityLabel(priority: String): Pair<String, Color> = when (priority.uppercase()) {
    "URGENT" -> "اضطراری" to ErrorRed
    "HIGH" -> "فوری" to StageBurgundy
    "LOW" -> "کم" to ClassicalNavy
    else -> "معمول" to DeepGold
}

internal fun ticketCategoryLabel(category: String): String = when (category.uppercase()) {
    "ORG" -> "تشکل‌ها"
    "TECH" -> "فنی"
    "MEMBERSHIP" -> "عضویت"
    "BILLING" -> "مالی و اشتراک"
    else -> "عمومی"
}

internal fun ticketStatusColor(status: String): Color = when (status.uppercase()) {
    "NEW", "OPEN" -> StageBurgundy
    "PENDING", "WAITING" -> FestivalAmber
    "IN_PROGRESS", "INPROGRESS", "REVIEWING" -> ClassicalNavy
    "ANSWERED", "REPLIED" -> SuccessGreen
    "CLOSED", "RESOLVED" -> DarkBrown.copy(alpha = 0.7f)
    else -> DeepGold
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.adminTicketDashboardSection(
    page: AdminTicketsPage,
    query: TicketFilterQuery,
    isLoading: Boolean,
    onQueryChange: ((TicketFilterQuery) -> TicketFilterQuery) -> Unit,
    onRefresh: () -> Unit,
    onOpenTicketWorkspace: (SupportTicket) -> Unit,
    onDeleteTicket: ((SupportTicket) -> Unit)? = null,
    onViewTicketDetails: ((SupportTicket) -> Unit)? = null,
    onEditTicket: ((SupportTicket) -> Unit)? = null,
    deletingTicketIds: Set<String> = emptySet()
) {
    item(key = "admin_ticket_header_tabs") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.SupportAgent, contentDescription = null, tint = DeepGold)
                    Column {
                        Text(
                            text = "داشبورد مدیریت و پاسخگویی تیکت‌ها",
                            style = MaterialTheme.typography.titleLarge,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("admin_ticket_dashboard_title")
                        )
                        Text(
                            text = "پیگیری ساختاریافته، ارجاع به مدیران، پاسخ متنی و صوتی و یادداشت‌های داخلی",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepGold
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.size(48.dp).testTag("admin_ticket_refresh_btn")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = DeepGold)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "بروزرسانی فهرست تیکت‌ها", tint = DarkBrown)
                    }
                }
            }

            // 6 Category Status Tabs
            val statusTabs = listOf(
                Triple("ALL", "همه تیکت‌ها", page.counts.all),
                Triple("NEW", "تیکت‌های جدید", page.counts.newCount),
                Triple("PENDING", "در انتظار", page.counts.pending),
                Triple("IN_PROGRESS", "در حال بررسی", page.counts.inProgress),
                Triple("ANSWERED", "پاسخ‌داده‌شده", page.counts.answered),
                Triple("CLOSED", "بسته‌شده", page.counts.closed)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                statusTabs.forEach { (stKey, stLabel, count) ->
                    val selected = query.status.equals(stKey, ignoreCase = true)
                    val accent = if (stKey == "ALL") MokRoyalNavy else ticketStatusColor(stKey)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) accent else WarmWhite,
                        border = BorderStroke(1.dp, accent.copy(alpha = if (selected) 1f else 0.4f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { onQueryChange { it.copy(status = stKey, page = 1) } }
                            .testTag("admin_ticket_tab_$stKey")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) GoldLight else DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) GoldAccent else accent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = JalaliCalendar.toPersianDigits(count.toString()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MokDeepNavy else accent,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    item(key = "admin_ticket_search_filters") {
        TicketSearchAndFiltersCard(
            query = query,
            assignableAdmins = page.assignableAdmins,
            onQueryChange = onQueryChange
        )
    }

    item(key = "admin_ticket_spreadsheet_table") {
        TicketSpreadsheetTableCard(
            page = page,
            query = query,
            onToggleSort = { col ->
                onQueryChange { cur ->
                    val nextDir = if (cur.sortBy == col && cur.sortDir == "asc") "desc" else "asc"
                    cur.copy(sortBy = col, sortDir = nextDir, page = 1)
                }
            },
            onRowClick = onOpenTicketWorkspace,
            onPageChange = { newPage -> onQueryChange { it.copy(page = newPage) } },
            onViewTicket = onViewTicketDetails ?: onOpenTicketWorkspace,
            onEditTicket = onEditTicket ?: onOpenTicketWorkspace,
            onDeleteTicket = onDeleteTicket,
            deletingTicketIds = deletingTicketIds
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TicketSearchAndFiltersCard(
    query: TicketFilterQuery,
    assignableAdmins: List<AssignableAdminSummary>,
    onQueryChange: ((TicketFilterQuery) -> TicketFilterQuery) -> Unit
) {
    var searchDraft by remember(query.q) { mutableStateOf(query.q) }
    var showAdminMenu by remember { mutableStateOf(false) }

    val selectedAdminLabel = when (query.assignedAdmin) {
        "", "ALL" -> "همه مدیران"
        "UNASSIGNED" -> "تخصیص‌نیافته"
        else -> assignableAdmins.firstOrNull { it.username == query.assignedAdmin }?.displayTitle ?: query.assignedAdmin
    }

    BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchDraft,
                    onValueChange = {
                        searchDraft = it
                        onQueryChange { cur -> cur.copy(q = it, page = 1) }
                    },
                    label = { Text("جستجو با نام کاربر، موبایل، شماره تیکت یا موضوع...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "جستجوی تیکت", tint = DeepGold) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("admin_ticket_search_input")
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    "ALL" to "همه دسته‌ها",
                    "GENERAL" to "عمومی",
                    "ORG" to "تشکل‌ها",
                    "MEMBERSHIP" to "عضویت",
                    "BILLING" to "مالی",
                    "TECH" to "فنی"
                ).forEach { (catKey, catLbl) ->
                    FilterChip(
                        selected = query.category == catKey,
                        onClick = { onQueryChange { it.copy(category = catKey, page = 1) } },
                        label = { Text(catLbl, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("admin_ticket_cat_$catKey")
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    "ALL" to "همه اولویت‌ها",
                    "LOW" to "کم",
                    "NORMAL" to "معمول",
                    "HIGH" to "فوری",
                    "URGENT" to "اضطراری"
                ).forEach { (pKey, pLbl) ->
                    FilterChip(
                        selected = query.priority == pKey,
                        onClick = { onQueryChange { it.copy(priority = pKey, page = 1) } },
                        label = { Text(pLbl, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("admin_ticket_prio_$pKey")
                    )
                }

                Box {
                    OutlinedButton(
                        onClick = { showAdminMenu = true },
                        border = BorderStroke(1.dp, GoldAccent),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_ticket_assignee_filter_btn")
                    ) {
                        Text("مسئول: $selectedAdminLabel", color = DarkBrown, style = MaterialTheme.typography.labelSmall)
                    }
                    DropdownMenu(expanded = showAdminMenu, onDismissRequest = { showAdminMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("همه مدیران") },
                            onClick = { showAdminMenu = false; onQueryChange { it.copy(assignedAdmin = "ALL", page = 1) } }
                        )
                        DropdownMenuItem(
                            text = { Text("تخصیص‌نیافته") },
                            onClick = { showAdminMenu = false; onQueryChange { it.copy(assignedAdmin = "UNASSIGNED", page = 1) } }
                        )
                        assignableAdmins.forEach { adm ->
                            DropdownMenuItem(
                                text = { Text("${adm.displayTitle.ifBlank { adm.username }} (${adm.role})") },
                                onClick = { showAdminMenu = false; onQueryChange { it.copy(assignedAdmin = adm.username, page = 1) } }
                            )
                        }
                    }
                }

                FilterChip(
                    selected = query.dateFrom.isNotBlank(),
                    onClick = {
                        val ms = ServerClock.nowMs() - 7L * 24L * 60L * 60L * 1000L
                        val sevenDaysAgo = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                            timeZone = TimeZone.getTimeZone("UTC")
                        }.format(Date(ms))
                        onQueryChange { it.copy(dateFrom = if (it.dateFrom.isBlank()) sevenDaysAgo else "", page = 1) }
                    },
                    label = { Text("۷ روز اخیر", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("admin_ticket_date_7d")
                )

                TextButton(
                    onClick = {
                        searchDraft = ""
                        onQueryChange { TicketFilterQuery(pageSize = it.pageSize) }
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_ticket_reset_filters_btn")
                ) {
                    Text("بازنشانی فیلترها", color = ErrorRed, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TicketSpreadsheetTableCard(
    page: AdminTicketsPage,
    query: TicketFilterQuery,
    onToggleSort: (String) -> Unit,
    onRowClick: (SupportTicket) -> Unit,
    onPageChange: (Int) -> Unit,
    onViewTicket: (SupportTicket) -> Unit = onRowClick,
    onEditTicket: (SupportTicket) -> Unit = onRowClick,
    onDeleteTicket: ((SupportTicket) -> Unit)? = null,
    deletingTicketIds: Set<String> = emptySet()
) {
    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(16.dp),
        borderStroke = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
        modifier = Modifier.testTag("admin_ticket_table")
    ) {
        Column(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier
                        .background(MokDeepNavy)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TicketSortHeaderCell("کد تیکت", "ticketCode", 115.dp, query, onToggleSort)
                    TicketSortHeaderCell("کاربر و موبایل", "userName", 175.dp, query, onToggleSort)
                    TicketHeaderCell("موضوع و دسته‌بندی", 220.dp)
                    TicketSortHeaderCell("تاریخ ثبت", "createdAt", 145.dp, query, onToggleSort)
                    TicketSortHeaderCell("وضعیت", "status", 125.dp, query, onToggleSort)
                    TicketHeaderCell("مدیر مسئول", 150.dp)
                    TicketHeaderCell("آخرین پاسخ", 145.dp)
                    TicketHeaderCell("عملیات", 390.dp)
                }

                if (page.tickets.isEmpty()) {
                    Box(
                        modifier = Modifier.width(900.dp).padding(24.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "هیچ تیکتی مطابق فیلتر انتخابی ثبت نشده است.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DeepGold
                        )
                    }
                } else {
                    page.tickets.forEachIndexed { idx, ticket ->
                        val bg = if (idx % 2 == 0) WarmWhite else CreamBg
                        val (prioFa, prioColor) = ticketPriorityLabel(ticket.priority)
                        val statusColor = ticketStatusColor(ticket.status)
                        val codeText = ticket.ticketCode.ifBlank { ticket.id.take(10) }

                        Row(
                            modifier = Modifier
                                .background(bg)
                                .clickable { onRowClick(ticket) }
                                .padding(horizontal = 10.dp, vertical = 9.dp)
                                .testTag("admin_ticket_row_${ticket.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. Ticket ID
                            Column(Modifier.width(115.dp).padding(end = 6.dp)) {
                                Text(
                                    text = JalaliCalendar.toPersianDigits(codeText),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ClassicalNavy,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                                Text(
                                    text = prioFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = prioColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // 2. User name & mobile
                            Column(Modifier.width(175.dp).padding(end = 6.dp)) {
                                Text(
                                    text = ticket.userName.ifBlank { "کاربر MOK" },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = JalaliCalendar.toPersianDigits(ticket.phone.ifBlank { "—" }),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepGold,
                                    maxLines = 1
                                )
                            }

                            // 3. Subject & category
                            Column(Modifier.width(220.dp).padding(end = 6.dp)) {
                                Text(
                                    text = ticket.subject,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(ticketCategoryLabel(ticket.category))
                                        if (ticket.messagesCount > 0) append(" • ${JalaliCalendar.toPersianDigits(ticket.messagesCount.toString())} پیام")
                                        if (ticket.internalNotesCount > 0) append(" • ${JalaliCalendar.toPersianDigits(ticket.internalNotesCount.toString())} یادداشت محرمانه")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // 4. Submission date
                            Text(
                                text = formatCrmDate(ticket.createdAtText),
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown,
                                modifier = Modifier.width(145.dp),
                                maxLines = 1
                            )

                            // 5. Status
                            Box(Modifier.width(125.dp)) {
                                CrmStatusPill(ticketStatusPersian(ticket.status), statusColor)
                            }

                            // 6. Assigned admin
                            Text(
                                text = ticket.assignedAdminTitle.ifBlank {
                                    ticket.assignedAdminUsername.ifBlank { "تخصیص‌نیافته" }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ticket.assignedAdminUsername.isBlank()) DarkBrown.copy(alpha = 0.55f) else TraditionalJade,
                                fontWeight = if (ticket.assignedAdminUsername.isBlank()) FontWeight.Normal else FontWeight.Bold,
                                modifier = Modifier.width(150.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            // 7. Last response date
                            Text(
                                text = formatCrmDate(ticket.lastResponseAtText.ifBlank { ticket.createdAtText }),
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold,
                                modifier = Modifier.width(145.dp),
                                maxLines = 1
                            )

                            // 8. Actions
                            Box(modifier = Modifier.width(390.dp)) {
                                AdminEntityActionBar(
                                    viewTag = "admin_view_ticket_btn_${ticket.id}",
                                    editTag = "admin_edit_ticket_btn_${ticket.id}",
                                    deleteTag = "admin_delete_ticket_btn_${ticket.id}",
                                    deleteLabel = "حذف تیکت",
                                    canEdit = true,
                                    canDelete = onDeleteTicket != null,
                                    isDeleting = ticket.id in deletingTicketIds,
                                    onView = { onViewTicket(ticket) },
                                    onEdit = { onEditTicket(ticket) },
                                    onDelete = { onDeleteTicket?.invoke(ticket) }
                                )
                            }
                        }
                        HorizontalDivider(color = GoldAccent.copy(alpha = 0.22f))
                    }
                }
            }

            // Pagination Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CreamBg)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onPageChange((page.page - 1).coerceAtLeast(1)) },
                    enabled = page.page > 1,
                    border = BorderStroke(1.dp, GoldAccent),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_ticket_prev_page_btn")
                ) {
                    Text("صفحه قبلی", color = DarkBrown, style = MaterialTheme.typography.labelSmall)
                }
                Text(
                    text = "صفحه ${JalaliCalendar.toPersianDigits(page.page.toString())} از ${JalaliCalendar.toPersianDigits(page.totalPages.toString())} • کل: ${JalaliCalendar.toPersianDigits(page.total.toString())} تیکت",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                OutlinedButton(
                    onClick = { onPageChange((page.page + 1).coerceAtMost(page.totalPages)) },
                    enabled = page.page < page.totalPages,
                    border = BorderStroke(1.dp, GoldAccent),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_ticket_next_page_btn")
                ) {
                    Text("صفحه بعدی", color = DarkBrown, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun TicketHeaderCell(title: String, width: Dp) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = GoldLight,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(width).padding(end = 6.dp)
    )
}

@Composable
private fun TicketSortHeaderCell(
    title: String,
    sortKey: String,
    width: Dp,
    query: TicketFilterQuery,
    onToggleSort: (String) -> Unit
) {
    val active = query.sortBy == sortKey
    Row(
        modifier = Modifier
            .width(width)
            .clickable { onToggleSort(sortKey) }
            .padding(end = 6.dp, top = 4.dp, bottom = 4.dp)
            .testTag("admin_ticket_sort_$sortKey"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) GoldAccent else GoldLight,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (active) {
            Icon(
                imageVector = if (query.sortDir == "asc") Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                contentDescription = "مرتب‌سازی بر اساس $title",
                tint = GoldAccent,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminTicketWorkspaceDialog(
    ticket: SupportTicket,
    detail: AdminTicketDetail?,
    fallbackMessages: List<SupportTicketMessage>,
    assignableAdmins: List<AssignableAdminSummary>,
    isLoading: Boolean,
    isVoiceUploading: Boolean,
    authToken: String,
    onDismiss: () -> Unit,
    onUpdateTicketMeta: (status: String?, priority: String?, assignedAdminUsername: String?, category: String?) -> Unit,
    onReplyText: (String) -> Unit,
    onReplyVoice: (bytes: ByteArray, durationSec: Int, fileName: String) -> Unit,
    onAddInternalNote: (String) -> Unit,
    onDeleteTicket: (() -> Unit)? = null,
    isDeleting: Boolean = false
) {
    val resolvedTicket = detail?.ticket?.takeIf { it.id == ticket.id } ?: ticket
    val resolvedMessages = if (detail != null && detail.ticket.id == ticket.id) detail.messages else fallbackMessages
    val adminsList = if (detail != null && detail.assignableAdmins.isNotEmpty()) detail.assignableAdmins else assignableAdmins

    var replyDraft by remember(resolvedTicket.id) { mutableStateOf("") }
    var internalNoteDraft by remember(resolvedTicket.id) { mutableStateOf("") }
    var showAssignMenu by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = WarmWhite,
            border = BorderStroke(1.2.dp, GoldAccent),
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .widthIn(max = 860.dp)
                .padding(vertical = 12.dp)
                .testTag("admin_ticket_workspace_dialog")
        ) {
            Column(Modifier.fillMaxWidth()) {
                // Header
                Surface(color = MokDeepNavy, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${resolvedTicket.ticketCode.ifBlank { resolvedTicket.id }} • ${resolvedTicket.subject}",
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldLight,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${resolvedTicket.userName} (${JalaliCalendar.toPersianDigits(resolvedTicket.phone)}) • ثبت: ${formatCrmDate(resolvedTicket.createdAtText)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmWhite.copy(alpha = 0.85f)
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onDeleteTicket != null) {
                                Button(
                                    onClick = onDeleteTicket,
                                    enabled = !isDeleting,
                                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = WarmWhite),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("admin_ticket_workspace_delete_btn")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف تیکت", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("حذف تیکت", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("admin_ticket_workspace_close_btn")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "بستن پنجره تیکت", tint = GoldLight)
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 620.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isLoading) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = DeepGold)
                            Text("در حال بارگذاری سابقه کامل تیکت...", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                        }
                    }

                    // Status, Priority, Assignment Controls
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CreamBg,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("وضعیت تیکت:", style = MaterialTheme.typography.labelSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("NEW", "PENDING", "IN_PROGRESS", "ANSWERED", "CLOSED").forEach { st ->
                                    FilterChip(
                                        selected = resolvedTicket.status.equals(st, ignoreCase = true) ||
                                            (st == "NEW" && resolvedTicket.status.equals("OPEN", true)),
                                        onClick = { onUpdateTicketMeta(st, null, null, null) },
                                        label = { Text(ticketStatusPersian(st), style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("admin_ticket_set_status_$st")
                                    )
                                }
                            }

                            Text("اولویت و تخصیص مدیر مسئول:", style = MaterialTheme.typography.labelSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("LOW" to "کم", "NORMAL" to "معمول", "HIGH" to "فوری", "URGENT" to "اضطراری").forEach { (pk, pl) ->
                                    FilterChip(
                                        selected = resolvedTicket.priority.equals(pk, ignoreCase = true),
                                        onClick = { onUpdateTicketMeta(null, pk, null, null) },
                                        label = { Text(pl, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("admin_ticket_set_prio_$pk")
                                    )
                                }
                            }

                            Box {
                                val currentAssignee = resolvedTicket.assignedAdminTitle.ifBlank {
                                    resolvedTicket.assignedAdminUsername.ifBlank { "تخصیص به مدیر..." }
                                }
                                OutlinedButton(
                                    onClick = { showAssignMenu = true },
                                    border = BorderStroke(1.dp, TraditionalJade),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_ticket_assign_admin_btn")
                                ) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = null, tint = TraditionalJade, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("مدیر مسئول فعلی: $currentAssignee", color = TraditionalJade, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                DropdownMenu(expanded = showAssignMenu, onDismissRequest = { showAssignMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text("حذف تخصیص (تخصیص‌نیافته)") },
                                        onClick = {
                                            showAssignMenu = false
                                            onUpdateTicketMeta(null, null, "", null)
                                        }
                                    )
                                    adminsList.forEach { adm ->
                                        DropdownMenuItem(
                                            text = { Text("${adm.displayTitle.ifBlank { adm.username }} (${adm.role})") },
                                            onClick = {
                                                showAssignMenu = false
                                                onUpdateTicketMeta(null, null, adm.username, null)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Conversation History
                    Text(
                        text = "تاریخچه مکالمه با کاربر (${JalaliCalendar.toPersianDigits(resolvedMessages.size.toString())})",
                        style = MaterialTheme.typography.titleSmall,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    if (resolvedMessages.isEmpty()) {
                        Text("هنوز پیامی ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = DeepGold)
                    } else {
                        resolvedMessages.forEach { m ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (m.isAdmin) TraditionalJade.copy(alpha = 0.11f) else GoldLight.copy(alpha = 0.22f),
                                border = BorderStroke(0.8.dp, if (m.isAdmin) TraditionalJade.copy(alpha = 0.55f) else DeepGold.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth().testTag("admin_ticket_msg_${m.id}")
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (m.isAdmin) "پشتیبانی (${m.senderName})" else m.senderName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (m.isAdmin) TraditionalJade else DeepGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                        val msgTime = formatCrmDate(m.createdAtText)
                                        Text(msgTime, style = MaterialTheme.typography.labelSmall, color = DarkBrown.copy(alpha = 0.65f))
                                    }
                                    if (m.isVoiceMessage && m.audioUrl.isNotBlank()) {
                                        VoiceMessagePlayerRow(
                                            audioUrl = m.audioUrl,
                                            durationSec = m.durationSec,
                                            title = if (m.isAdmin) "پاسخ صوتی پشتیبانی" else "پیام صوتی کاربر",
                                            authToken = authToken,
                                            modifier = Modifier.testTag("admin_ticket_voice_player_${m.id}")
                                        )
                                    }
                                    if (m.body.isNotBlank() && (!m.isVoiceMessage || m.body != "پیام صوتی")) {
                                        Text(m.body, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                                    }
                                }
                            }
                        }
                    }

                    // Reply Composer
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = replyDraft,
                            onValueChange = { replyDraft = it },
                            label = { Text("پاسخ رسمی به کاربر") },
                            minLines = 2,
                            modifier = Modifier.weight(1f).testTag("admin_ticket_reply_input")
                        )
                        Button(
                            onClick = {
                                if (replyDraft.isNotBlank()) {
                                    onReplyText(replyDraft.trim())
                                    replyDraft = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MokRoyalNavy, contentColor = GoldLight),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("admin_ticket_reply_send_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "ارسال پاسخ")
                        }
                    }

                    VoiceMessageRecorderBar(
                        enabled = true,
                        requirePreviewBeforeSend = true,
                        isUploading = isVoiceUploading,
                        buttonLabel = "ضبط و ارسال پاسخ صوتی",
                        onVoiceRecorded = { fname, bytes, _, dur ->
                            onReplyVoice(bytes, dur, fname)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("admin_ticket_voice_recorder_${resolvedTicket.id}")
                    )

                    HorizontalDivider(color = GoldAccent.copy(alpha = 0.45f))

                    // Confidential Internal Notes
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StageBurgundy.copy(alpha = 0.07f),
                        border = BorderStroke(1.dp, StageBurgundy.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().testTag("admin_ticket_internal_notes_panel")
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = StageBurgundy, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "یادداشت‌های داخلی مدیران (محرمانه • غیرقابل مشاهده برای کاربر)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StageBurgundy,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (resolvedTicket.internalNotes.isEmpty()) {
                                Text("یادداشت داخلی ثبت نشده است.", style = MaterialTheme.typography.labelSmall, color = DarkBrown.copy(alpha = 0.7f))
                            } else {
                                resolvedTicket.internalNotes.forEach { note ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = WarmWhite,
                                        border = BorderStroke(0.8.dp, StageBurgundy.copy(alpha = 0.25f)),
                                        modifier = Modifier.fillMaxWidth().testTag("admin_ticket_internal_note_${note.id}")
                                    ) {
                                        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "${note.authorTitle.ifBlank { note.authorUsername }} (${note.authorRole})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = StageBurgundy,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(formatCrmDate(note.createdAt), style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                            }
                                            Text(note.note, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = internalNoteDraft,
                                    onValueChange = { internalNoteDraft = it },
                                    label = { Text("افزودن یادداشت داخلی جدید") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("admin_ticket_internal_note_input")
                                )
                                Button(
                                    onClick = {
                                        if (internalNoteDraft.isNotBlank()) {
                                            onAddInternalNote(internalNoteDraft.trim())
                                            internalNoteDraft = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = StageBurgundy, contentColor = WarmWhite),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_ticket_add_note_btn")
                                ) {
                                    Text("ثبت یادداشت", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
