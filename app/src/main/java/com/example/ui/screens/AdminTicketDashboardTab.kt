package com.example.ui.screens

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
import com.example.ui.components.MokDropdownOption
import com.example.ui.components.MokStandardDropdown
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
import com.example.ui.theme.TextPrimary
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
                        MokText(
                            text = "داشبورد مدیریت و پاسخگویی تیکت‌ها",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.testTag("admin_ticket_dashboard_title")
                        )
                        MokText(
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

            val statusFilterOptions = listOf(
                MokDropdownOption("ALL", "همه تیکت‌ها", count = page.counts.all, badgeColor = MokRoyalNavy, testTag = "admin_ticket_tab_ALL"),
                MokDropdownOption("NEW", "باز / تیکت‌های جدید", count = page.counts.newCount, badgeColor = ticketStatusColor("NEW"), testTag = "admin_ticket_tab_NEW"),
                MokDropdownOption("PENDING", "در انتظار", count = page.counts.pending, badgeColor = ticketStatusColor("PENDING"), testTag = "admin_ticket_tab_PENDING"),
                MokDropdownOption("IN_PROGRESS", "در حال بررسی", count = page.counts.inProgress, badgeColor = ticketStatusColor("IN_PROGRESS"), testTag = "admin_ticket_tab_IN_PROGRESS"),
                MokDropdownOption("ANSWERED", "پاسخ‌داده‌شده", count = page.counts.answered, badgeColor = ticketStatusColor("ANSWERED"), testTag = "admin_ticket_tab_ANSWERED"),
                MokDropdownOption("CLOSED", "بسته", count = page.counts.closed, badgeColor = ticketStatusColor("CLOSED"), testTag = "admin_ticket_tab_CLOSED")
            )
            MokStandardDropdown(
                label = "فیلتر وضعیت تیکت",
                options = statusFilterOptions,
                selectedValue = query.status.uppercase().ifBlank { "ALL" },
                onSelect = { stKey -> onQueryChange { it.copy(status = stKey, page = 1) } },
                testTag = "admin_ticket_status_filter_dropdown"
            )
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
                    label = { MokText("جستجو با نام کاربر، موبایل، شماره تیکت یا موضوع...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "جستجوی تیکت", tint = DeepGold) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("admin_ticket_search_input")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MokStandardDropdown(
                    label = "دسته‌بندی",
                    options = listOf(
                        MokDropdownOption("ALL", "همه دسته‌ها", testTag = "admin_ticket_cat_ALL"),
                        MokDropdownOption("GENERAL", "عمومی", testTag = "admin_ticket_cat_GENERAL"),
                        MokDropdownOption("ORG", "تشکل‌ها", testTag = "admin_ticket_cat_ORG"),
                        MokDropdownOption("MEMBERSHIP", "عضویت", testTag = "admin_ticket_cat_MEMBERSHIP"),
                        MokDropdownOption("BILLING", "مالی", testTag = "admin_ticket_cat_BILLING"),
                        MokDropdownOption("TECH", "فنی", testTag = "admin_ticket_cat_TECH")
                    ),
                    selectedValue = query.category.uppercase().ifBlank { "ALL" },
                    onSelect = { catKey -> onQueryChange { it.copy(category = catKey, page = 1) } },
                    matchAnchorWidth = false,
                    modifier = Modifier.weight(1f),
                    testTag = "admin_ticket_cat_filter_dropdown"
                )
                MokStandardDropdown(
                    label = "اولویت",
                    options = listOf(
                        MokDropdownOption("ALL", "همه اولویت‌ها", testTag = "admin_ticket_prio_ALL"),
                        MokDropdownOption("LOW", "کم", testTag = "admin_ticket_prio_LOW"),
                        MokDropdownOption("NORMAL", "معمول", testTag = "admin_ticket_prio_NORMAL"),
                        MokDropdownOption("HIGH", "فوری", testTag = "admin_ticket_prio_HIGH"),
                        MokDropdownOption("URGENT", "اضطراری", testTag = "admin_ticket_prio_URGENT")
                    ),
                    selectedValue = query.priority.uppercase().ifBlank { "ALL" },
                    onSelect = { pKey -> onQueryChange { it.copy(priority = pKey, page = 1) } },
                    matchAnchorWidth = false,
                    modifier = Modifier.weight(1f),
                    testTag = "admin_ticket_prio_filter_dropdown"
                )
            }

            val assigneeFilterOptions = remember(assignableAdmins) {
                buildList {
                    add(MokDropdownOption("ALL", "همه مدیران", testTag = "admin_ticket_assignee_ALL"))
                    add(MokDropdownOption("UNASSIGNED", "تخصیص‌نیافته", testTag = "admin_ticket_assignee_UNASSIGNED"))
                    assignableAdmins.forEach { adm ->
                        add(
                            MokDropdownOption(
                                value = adm.username,
                                label = "${adm.displayTitle.ifBlank { adm.username }} (${adm.role})",
                                testTag = "admin_ticket_assignee_${adm.username}"
                            )
                        )
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MokStandardDropdown(
                    label = "مدیر مسئول",
                    options = assigneeFilterOptions,
                    selectedValue = query.assignedAdmin.ifBlank { "ALL" },
                    onSelect = { admKey -> onQueryChange { it.copy(assignedAdmin = admKey, page = 1) } },
                    modifier = Modifier.weight(1f, fill = false).widthIn(min = 210.dp),
                    testTag = "admin_ticket_assignee_filter_btn"
                )

                FilterChip(
                    selected = query.dateFrom.isNotBlank(),
                    onClick = {
                        val ms = ServerClock.nowMs() - 7L * 24L * 60L * 60L * 1000L
                        val sevenDaysAgo = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                            timeZone = TimeZone.getTimeZone("UTC")
                        }.format(Date(ms))
                        onQueryChange { it.copy(dateFrom = if (it.dateFrom.isBlank()) sevenDaysAgo else "", page = 1) }
                    },
                    label = { MokText("۷ روز اخیر", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("admin_ticket_date_7d")
                )

                TextButton(
                    onClick = {
                        searchDraft = ""
                        onQueryChange { TicketFilterQuery(pageSize = it.pageSize) }
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_ticket_reset_filters_btn")
                ) {
                    MokText("بازنشانی فیلترها", color = ErrorRed, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Normal)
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
                        MokText(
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
                                MokText(
                                    text = JalaliCalendar.toPersianDigits(codeText),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ClassicalNavy,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1
                                )
                                MokText(
                                    text = prioFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = prioColor,
                                    fontWeight = FontWeight.Normal
                                )
                            }

                            // 2. User name & mobile
                            Column(Modifier.width(175.dp).padding(end = 6.dp)) {
                                MokText(
                                    text = ticket.userName.ifBlank { "کاربر MOK" },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                MokText(
                                    text = JalaliCalendar.toPersianDigits(ticket.phone.ifBlank { "—" }),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepGold,
                                    maxLines = 1
                                )
                            }

                            // 3. Subject & category
                            Column(Modifier.width(220.dp).padding(end = 6.dp)) {
                                MokText(
                                    text = ticket.subject,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                MokText(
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
                            MokText(
                                text = formatCrmDate(ticket.createdAtText),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                modifier = Modifier.width(145.dp),
                                maxLines = 1
                            )

                            // 5. Status
                            Box(Modifier.width(125.dp)) {
                                CrmStatusPill(ticketStatusPersian(ticket.status), statusColor)
                            }

                            // 6. Assigned admin
                            MokText(
                                text = ticket.assignedAdminTitle.ifBlank {
                                    ticket.assignedAdminUsername.ifBlank { "تخصیص‌نیافته" }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ticket.assignedAdminUsername.isBlank()) DarkBrown.copy(alpha = 0.55f) else TraditionalJade,
                                fontWeight = if (ticket.assignedAdminUsername.isBlank()) FontWeight.Normal else FontWeight.Normal,
                                modifier = Modifier.width(150.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            // 7. Last response date
                            MokText(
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
                    .background(com.example.ui.theme.mokScreenBackgroundFallback())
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
                    MokText("صفحه قبلی", color = TextPrimary, style = MaterialTheme.typography.labelSmall)
                }
                MokText(
                    text = "صفحه ${JalaliCalendar.toPersianDigits(page.page.toString())} از ${JalaliCalendar.toPersianDigits(page.totalPages.toString())} • کل: ${JalaliCalendar.toPersianDigits(page.total.toString())} تیکت",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.Center
                )
                OutlinedButton(
                    onClick = { onPageChange((page.page + 1).coerceAtMost(page.totalPages)) },
                    enabled = page.page < page.totalPages,
                    border = BorderStroke(1.dp, GoldAccent),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_ticket_next_page_btn")
                ) {
                    MokText("صفحه بعدی", color = TextPrimary, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun TicketHeaderCell(title: String, width: Dp) {
    MokText(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = GoldLight,
        fontWeight = FontWeight.Normal,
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
        MokText(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) GoldAccent else GoldLight,
            fontWeight = FontWeight.Normal,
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.example.ui.components.MokSafeDialogInsetsFrame(
            scrimAlpha = 0.50f,
            onDismissRequest = onDismiss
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
                            MokText(
                                text = "${resolvedTicket.ticketCode.ifBlank { resolvedTicket.id }} • ${resolvedTicket.subject}",
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            MokText(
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
                                    MokText("حذف تیکت", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Normal)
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
                            MokText("در حال بارگذاری سابقه کامل تیکت...", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                        }
                    }

                    // Status, Priority, Assignment Controls
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CreamBg,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val normalizedTicketStatus = if (resolvedTicket.status.equals("NEW", ignoreCase = true)) {
                                "OPEN"
                            } else {
                                resolvedTicket.status.uppercase().ifBlank { "OPEN" }
                            }
                            val workspaceStatusOptions = listOf(
                                MokDropdownOption("OPEN", "باز", badgeColor = ticketStatusColor("OPEN"), testTag = "admin_ticket_set_status_OPEN"),
                                MokDropdownOption("IN_PROGRESS", "در حال بررسی", badgeColor = ticketStatusColor("IN_PROGRESS"), testTag = "admin_ticket_set_status_IN_PROGRESS"),
                                MokDropdownOption("ANSWERED", "پاسخ‌داده‌شده", badgeColor = ticketStatusColor("ANSWERED"), testTag = "admin_ticket_set_status_ANSWERED"),
                                MokDropdownOption("CLOSED", "بسته", badgeColor = ticketStatusColor("CLOSED"), testTag = "admin_ticket_set_status_CLOSED")
                            )
                            MokStandardDropdown(
                                label = "وضعیت تیکت",
                                options = workspaceStatusOptions,
                                selectedValue = normalizedTicketStatus,
                                onSelect = { st -> onUpdateTicketMeta(st, null, null, null) },
                                testTag = "admin_ticket_set_status_dropdown"
                            )

                            val workspacePriorityOptions = listOf(
                                MokDropdownOption("LOW", "کم", badgeColor = ClassicalNavy, testTag = "admin_ticket_set_prio_LOW"),
                                MokDropdownOption("NORMAL", "معمول", badgeColor = DeepGold, testTag = "admin_ticket_set_prio_NORMAL"),
                                MokDropdownOption("HIGH", "فوری", badgeColor = StageBurgundy, testTag = "admin_ticket_set_prio_HIGH"),
                                MokDropdownOption("URGENT", "اضطراری", badgeColor = ErrorRed, testTag = "admin_ticket_set_prio_URGENT")
                            )
                            MokStandardDropdown(
                                label = "اولویت",
                                options = workspacePriorityOptions,
                                selectedValue = resolvedTicket.priority.uppercase().ifBlank { "NORMAL" },
                                onSelect = { pk -> onUpdateTicketMeta(null, pk, null, null) },
                                testTag = "admin_ticket_set_prio_dropdown"
                            )

                            val assignOptions = remember(adminsList) {
                                buildList {
                                    add(MokDropdownOption("", "تخصیص‌نیافته", icon = Icons.Default.PersonAdd, testTag = "admin_ticket_assign_NONE"))
                                    adminsList.forEach { adm ->
                                        add(
                                            MokDropdownOption(
                                                value = adm.username,
                                                label = "${adm.displayTitle.ifBlank { adm.username }} (${adm.role})",
                                                icon = Icons.Default.PersonAdd,
                                                badgeColor = TraditionalJade,
                                                testTag = "admin_ticket_assign_${adm.username}"
                                            )
                                        )
                                    }
                                }
                            }
                            MokStandardDropdown(
                                label = "تخصیص مدیر مسئول",
                                options = assignOptions,
                                selectedValue = resolvedTicket.assignedAdminUsername,
                                onSelect = { assignee -> onUpdateTicketMeta(null, null, assignee, null) },
                                testTag = "admin_ticket_assign_admin_btn"
                            )

                            if (resolvedTicket.statusHistory.isNotEmpty()) {
                                HorizontalDivider(color = GoldAccent.copy(alpha = 0.25f))
                                MokText("سابقه تغییر وضعیت تیکت:", style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                resolvedTicket.statusHistory.takeLast(5).forEach { h ->
                                    val fromLabel = if (h.fromStatus.isBlank()) "ایجاد" else ticketStatusPersian(h.fromStatus)
                                    val toLabel = ticketStatusPersian(h.toStatus)
                                    MokText(
                                        text = "• $fromLabel ← $toLabel (${h.actorUsername.ifBlank { h.actorRole }})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeepGold
                                    )
                                }
                            }
                        }
                    }

                    // Conversation History
                    MokText(
                        text = "تاریخچه مکالمه با کاربر (${JalaliCalendar.toPersianDigits(resolvedMessages.size.toString())})",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    if (resolvedMessages.isEmpty()) {
                        MokText("هنوز پیامی ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = DeepGold)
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
                                        MokText(
                                            text = if (m.isAdmin) "پشتیبانی (${m.senderName})" else m.senderName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (m.isAdmin) TraditionalJade else DeepGold,
                                            fontWeight = FontWeight.Normal
                                        )
                                        val msgTime = formatCrmDate(m.createdAtText)
                                        MokText(msgTime, style = MaterialTheme.typography.labelSmall, color = DarkBrown.copy(alpha = 0.65f))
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
                                        MokText(m.body, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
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
                            label = { MokText("پاسخ رسمی به کاربر") },
                            minLines = 2,
                            modifier = Modifier.weight(1f).testTag("admin_ticket_reply_input")
                        )
                        Button(
                            onClick = {
                                val trimmed = replyDraft.trim()
                                if (trimmed.isNotEmpty() && !isVoiceUploading) {
                                    onReplyText(trimmed)
                                    replyDraft = ""
                                }
                            },
                            enabled = replyDraft.isNotBlank() && !isVoiceUploading,
                            colors = ButtonDefaults.buttonColors(containerColor = MokRoyalNavy, contentColor = GoldLight),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("admin_ticket_reply_send_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "ارسال پاسخ")
                        }
                    }

                    VoiceMessageRecorderBar(
                        enabled = !isVoiceUploading,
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
                                MokText(
                                    text = "یادداشت‌های داخلی مدیران (محرمانه • غیرقابل مشاهده برای کاربر)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StageBurgundy,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            if (resolvedTicket.internalNotes.isEmpty()) {
                                MokText("یادداشت داخلی ثبت نشده است.", style = MaterialTheme.typography.labelSmall, color = DarkBrown.copy(alpha = 0.7f))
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
                                                MokText(
                                                    text = "${note.authorTitle.ifBlank { note.authorUsername }} (${note.authorRole})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = StageBurgundy,
                                                    fontWeight = FontWeight.Normal
                                                )
                                                MokText(formatCrmDate(note.createdAt), style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                            }
                                            MokText(note.note, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = internalNoteDraft,
                                    onValueChange = { internalNoteDraft = it },
                                    label = { MokText("افزودن یادداشت داخلی جدید") },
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
                                    MokText("ثبت یادداشت", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Normal)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}
