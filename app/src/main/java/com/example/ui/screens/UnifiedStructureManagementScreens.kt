package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminAnalyticsReport
import com.example.data.model.AdminCenterCategoryKey
import com.example.data.model.AdminCenterNavDestination
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.SectionManagementAction
import com.example.data.model.SectionMembershipAuditLog
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SectionType
import com.example.data.model.SpaceArchiveComment
import com.example.data.model.SpacePieceProposal
import com.example.data.model.StructureSettingsUpdate
import com.example.data.model.UnifiedMembershipRow
import com.example.data.model.UnifiedStructureDetail
import com.example.data.model.UnifiedStructureItem
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.MembershipHistoryDialog
import com.example.ui.components.MembershipRejectReasonDialog
import com.example.ui.components.MembershipRenewDialog
import com.example.ui.components.MembershipRevokeReasonDialog
import com.example.ui.components.MembershipValidityStatusChip
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.unifiedAdminCenterOverviewSection(
    analytics: AdminAnalyticsReport,
    structures: List<UnifiedStructureItem>,
    onNavigate: (AdminCenterNavDestination) -> Unit,
    onExportExcel: () -> Unit
) {
    item {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MokDeepNavy,
            border = BorderStroke(1.3.dp, MetallicGoldBrush),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("unified_center_overview_hero")
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "مرکز مدیریت ساختارها و اعضای MOK",
                    style = MaterialTheme.typography.titleLarge,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "نقطه ورود یکپارچه به کاربران، درخواست‌های عضویت (اعتبار ۳۰ روزه)، خانه‌های تخصصی، باشگاه‌ها، تالارهای واقعی، تشکل‌ها، فعالیت‌ها و گزارش‌های آماری.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmWhite.copy(alpha = 0.88f)
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OverviewStatTile("کل کاربران", analytics.totalUsers, ClassicalNavy, Modifier.weight(1f))
                    OverviewStatTile("در انتظار بررسی", analytics.pendingMemberships, FestivalAmber, Modifier.weight(1f))
                    OverviewStatTile("اعضای فعال", analytics.activeMemberships, SuccessGreen, Modifier.weight(1f))
                    OverviewStatTile("نزدیک انقضا / منقضی", analytics.expiringSoonMemberships + analytics.expiredMemberships, StageBurgundy, Modifier.weight(1f))
                }
            }
        }
    }

    item {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickCenterRouteCard(
                title = "تأیید عضویت و درخواست‌ها",
                subtitle = "${JalaliCalendar.toPersianDigits(analytics.pendingMemberships.toString())} در انتظار بررسی",
                accent = FestivalAmber,
                modifier = Modifier.weight(1f).testTag("center_quick_memberships"),
                onClick = {
                    onNavigate(
                        AdminCenterNavDestination(
                            routeId = "MEMBERSHIPS_ALL",
                            category = AdminCenterCategoryKey.USERS_MEMBERSHIPS,
                            title = "همه اعضا"
                        )
                    )
                }
            )
            QuickCenterRouteCard(
                title = "خانه‌های ساز و آواز (${JalaliCalendar.toPersianDigits(analytics.housesCount.toString())})",
                subtitle = "۹ خانه تخصصی + مدیریت ظرفیت",
                accent = TraditionalJade,
                modifier = Modifier.weight(1f).testTag("center_quick_houses"),
                onClick = {
                    onNavigate(
                        AdminCenterNavDestination(
                            routeId = "HOUSES_ALL",
                            category = AdminCenterCategoryKey.HOUSES,
                            title = "فهرست تمام خانه‌ها",
                            sectionType = SectionType.HOUSE
                        )
                    )
                }
            )
            QuickCenterRouteCard(
                title = "باشگاه‌ها و کلوب‌ها (${JalaliCalendar.toPersianDigits(analytics.clubsCount.toString())})",
                subtitle = "عمومی + ۶ باشگاه تخصصی",
                accent = StageBurgundy,
                modifier = Modifier.weight(1f).testTag("center_quick_clubs"),
                onClick = {
                    onNavigate(
                        AdminCenterNavDestination(
                            routeId = "CLUBS_SETTINGS",
                            category = AdminCenterCategoryKey.CLUBS,
                            title = "مدیریت باشگاه‌ها و کلوب‌ها",
                            sectionType = SectionType.CLUB
                        )
                    )
                }
            )
            QuickCenterRouteCard(
                title = "تالارهای واقعی (${JalaliCalendar.toPersianDigits(analytics.hallsCount.toString())})",
                subtitle = "فهرست پویا + تجهیزات و زیرساخت",
                accent = DeepGold,
                modifier = Modifier.weight(1f).testTag("center_quick_halls"),
                onClick = {
                    onNavigate(
                        AdminCenterNavDestination(
                            routeId = "HALLS_ALL",
                            category = AdminCenterCategoryKey.HALLS,
                            title = "فهرست پویای تمام تالارهای واقعی",
                            sectionType = SectionType.HALL
                        )
                    )
                }
            )
            QuickCenterRouteCard(
                title = "تشکل‌های MOK (${JalaliCalendar.toPersianDigits(analytics.organizationsCount.toString())})",
                subtitle = "دانش‌آموزی، دانشجویی، آزاد، موزیسین‌ها",
                accent = ClassicalNavy,
                modifier = Modifier.weight(1f).testTag("center_quick_orgs"),
                onClick = {
                    onNavigate(
                        AdminCenterNavDestination(
                            routeId = "ORGS_MANAGEMENT",
                            category = AdminCenterCategoryKey.ORGANIZATIONS,
                            title = "اعضا، مدیران، درخواست‌ها و سوابق تشکل‌ها",
                            sectionType = SectionType.ORGANIZATION
                        )
                    )
                }
            )
            QuickCenterRouteCard(
                title = "گزارش‌ها و خروجی Excel",
                subtitle = "آمار، ممیزی، عملکرد مدیران و CSV",
                accent = TraditionalJade,
                modifier = Modifier.weight(1f).testTag("center_quick_reports"),
                onClick = {
                    onNavigate(
                        AdminCenterNavDestination(
                            routeId = "REP_USERS_MEMBERS",
                            category = AdminCenterCategoryKey.REPORTS_STATS,
                            title = "آمار کاربران، اعضا و درخواست‌ها",
                            reportTabKey = "USERS_MEMBERS"
                        )
                    )
                }
            )
        }
    }

    if (analytics.expiringSoonMembers.isNotEmpty()) {
        item {
            BetmoLuxuryGlassCard(
                shape = RoundedCornerShape(16.dp),
                borderStroke = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.6f))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = FestivalAmber)
                            Text("هشدار عضویت‌های نزدیک به انقضا (≤ ۵ روز)", style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = onExportExcel) {
                            Text("خروجی Excel", color = TraditionalJade)
                        }
                    }
                    analytics.expiringSoonMembers.take(5).forEach { row ->
                        Text(
                            text = "• ${row.userName} در «${row.sectionTitle}» — ${JalaliCalendar.toPersianDigits(row.daysRemaining.toString())} روز باقیمانده",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewStatTile(label: String, count: Int, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = WarmWhite.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.65f)),
        modifier = modifier.width(120.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = JalaliCalendar.toPersianDigits(count.toString()),
                style = MaterialTheme.typography.titleMedium,
                color = GoldLight,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = WarmWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickCenterRouteCard(
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(16.dp),
        borderStroke = BorderStroke(1.1.dp, accent.copy(alpha = 0.45f)),
        onClick = onClick,
        modifier = modifier.width(170.dp).heightIn(min = 96.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = DarkBrown, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = accent)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.unifiedStructureDirectorySection(
    destination: AdminCenterNavDestination,
    structures: List<UnifiedStructureItem>,
    onOpenStructureDetail: (UnifiedStructureItem) -> Unit,
    onFilterSubCategory: (AdminCenterNavDestination) -> Unit
) {
    val sectionType = destination.sectionType
    val filtered = structures.filter { item ->
        (sectionType == null || item.sectionType == sectionType) &&
            (destination.subCategoryKey.isBlank() || item.subCategoryKey.equals(destination.subCategoryKey, ignoreCase = true)) &&
            (destination.orgSectorKey.isBlank() || item.sectorKey.equals(destination.orgSectorKey, ignoreCase = true))
    }

    item {
        BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = destination.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "تعداد ساختارهای شناسایی‌شده: ${JalaliCalendar.toPersianDigits(filtered.size.toString())} مورد • مجموع اعضای فعال: ${JalaliCalendar.toPersianDigits(filtered.sumOf { it.activeMembersCount }.toString())}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DeepGold,
                    fontWeight = FontWeight.SemiBold
                )
                if (sectionType == SectionType.CLUB) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = destination.subCategoryKey.isBlank(),
                            onClick = { onFilterSubCategory(destination.copy(subCategoryKey = "", routeId = "CLUBS_SETTINGS")) },
                            label = { Text("همه باشگاه‌ها") }
                        )
                        FilterChip(
                            selected = destination.subCategoryKey == "PUBLIC",
                            onClick = { onFilterSubCategory(destination.copy(subCategoryKey = "PUBLIC", routeId = "CLUB_PUBLIC")) },
                            label = { Text("باشگاه عمومی") }
                        )
                        FilterChip(
                            selected = destination.subCategoryKey == "SPECIALIZED",
                            onClick = { onFilterSubCategory(destination.copy(subCategoryKey = "SPECIALIZED", routeId = "CLUBS_SPECIALIZED")) },
                            label = { Text("باشگاه‌های تخصصی") }
                        )
                    }
                } else if (sectionType == SectionType.ORGANIZATION) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "" to "همه تشکل‌ها",
                            "STUDENT" to "دانش‌آموزی",
                            "UNIVERSITY" to "دانشجویی",
                            "CIVIC" to "شهروندان آزاد",
                            "MUSICIANS" to "نوازندگان"
                        ).forEach { (secKey, label) ->
                            FilterChip(
                                selected = destination.orgSectorKey == secKey,
                                onClick = {
                                    onFilterSubCategory(
                                        destination.copy(
                                            orgSectorKey = secKey,
                                            routeId = if (secKey.isBlank()) "ORGS_MANAGEMENT" else "ORG_SECTOR_$secKey"
                                        )
                                    )
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (filtered.isEmpty()) {
        item {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                Text(
                    text = "ساختاری برای این دسته یافت نشد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBrown,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    } else {
        items(filtered, key = { "struct_${it.sectionType.wireValue}_${it.id}" }) { item ->
            val ratio = if (item.capacity > 0) (item.activeMembersCount.toFloat() / item.capacity.toFloat()).coerceIn(0f, 1f) else 0f
            BetmoLuxuryGlassCard(
                shape = RoundedCornerShape(16.dp),
                onClick = { onOpenStructureDetail(item) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("unified_structure_card_${item.id}")
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                            Text(
                                text = buildString {
                                    append(item.sectionType.persianLabel)
                                    if (item.subCategoryLabel.isNotBlank()) append(" • ${item.subCategoryLabel}")
                                    if (item.city.isNotBlank()) append(" • ${item.city}")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (item.active) SuccessGreen.copy(alpha = 0.14f) else ErrorRed.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = item.statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.active) SuccessGreen else ErrorRed,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("فعال: ${JalaliCalendar.toPersianDigits(item.activeMembersCount.toString())}", style = MaterialTheme.typography.labelSmall, color = TraditionalJade, fontWeight = FontWeight.Bold)
                        if (item.pendingRequestsCount > 0) {
                            Text("در انتظار: ${JalaliCalendar.toPersianDigits(item.pendingRequestsCount.toString())}", style = MaterialTheme.typography.labelSmall, color = FestivalAmber, fontWeight = FontWeight.Bold)
                        }
                        if (item.capacity > 0) {
                            Text("ظرفیت: ${JalaliCalendar.toPersianDigits(item.capacity.toString())} نفر", style = MaterialTheme.typography.labelSmall, color = DarkBrown)
                        }
                        if (item.expiringSoonCount > 0) {
                            Text("نزدیک انقضا: ${JalaliCalendar.toPersianDigits(item.expiringSoonCount.toString())}", style = MaterialTheme.typography.labelSmall, color = StageBurgundy, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (item.capacity > 0) {
                        LinearProgressIndicator(
                            progress = { ratio },
                            color = if (ratio > 0.9f) StageBurgundy else TraditionalJade,
                            trackColor = GoldAccent.copy(alpha = 0.2f),
                            modifier = Modifier.fillMaxWidth().height(6.dp)
                        )
                    }

                    if (item.assignedManagers.isNotEmpty()) {
                        Text(
                            text = "مدیران: ${item.assignedManagers.joinToString("، ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ClassicalNavy
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.unifiedStructureDetailSection(
    detail: UnifiedStructureDetail,
    auditLogs: List<SectionMembershipAuditLog>,
    onPerformMembershipAction: (UnifiedMembershipRow, SectionManagementAction, String) -> Unit,
    onRenewMembership: (UnifiedMembershipRow, Int, String) -> Unit,
    onSaveSettings: (StructureSettingsUpdate) -> Unit,
    onOpenDossier: (UnifiedMembershipRow) -> Unit
) {
    val st = detail.structure
    item {
        var activeTab by remember(st.id) { mutableStateOf("ACTIVE") }
        var rejectTarget by remember { mutableStateOf<UnifiedMembershipRow?>(null) }
        var revokeTarget by remember { mutableStateOf<UnifiedMembershipRow?>(null) }
        var renewTarget by remember { mutableStateOf<UnifiedMembershipRow?>(null) }
        var historyTarget by remember { mutableStateOf<UnifiedMembershipRow?>(null) }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MokDeepNavy,
                border = BorderStroke(1.2.dp, MetallicGoldBrush),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("structure_detail_header_${st.id}")
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(st.title, style = MaterialTheme.typography.titleMedium, color = GoldLight, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${st.sectionType.persianLabel}${if (st.subCategoryLabel.isNotBlank()) " • ${st.subCategoryLabel}" else ""}${if (st.city.isNotBlank()) " • ${st.city}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmWhite.copy(alpha = 0.85f)
                    )
                    if (st.address.isNotBlank()) {
                        Text("نشانی: ${st.address}", style = MaterialTheme.typography.labelSmall, color = WarmWhite.copy(alpha = 0.8f))
                    }
                    if (st.assignedManagers.isNotEmpty()) {
                        Text("مدیران مسئول: ${st.assignedManagers.joinToString("، ")}", style = MaterialTheme.typography.labelSmall, color = GoldLight)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OverviewStatTile("اعضای فعال", detail.activeMembers.size, SuccessGreen)
                        OverviewStatTile("در انتظار بررسی", detail.pendingRequests.size, FestivalAmber)
                        OverviewStatTile("منقضی / لغوشده", detail.expiredOrRevokedMembers.size, StageBurgundy)
                        if (st.capacity > 0) OverviewStatTile("ظرفیت کل", st.capacity, DeepGold)
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf(
                    "ACTIVE" to "اعضای فعال (${detail.activeMembers.size})",
                    "PENDING" to "درخواست‌ها (${detail.pendingRequests.size})",
                    "EXPIRED" to "منقضی و لغو (${detail.expiredOrRevokedMembers.size})",
                    "ACTIVITIES" to "فعالیت‌ها (${detail.recentActivities.size})",
                    "AUDIT" to "ممیزی (${detail.auditLogs.size})",
                    "SETTINGS" to "تنظیمات و امکانات"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = activeTab == key,
                        onClick = { activeTab = key },
                        label = { Text(label) },
                        modifier = Modifier.testTag("structure_detail_tab_$key")
                    )
                }
            }

            when (activeTab) {
                "ACTIVE" -> {
                    if (detail.activeMembers.isEmpty()) {
                        EmptyInfoCard("هنوز عضو فعالی در این ساختار ثبت نشده است.")
                    } else {
                        detail.activeMembers.forEach { row ->
                            StructureMemberMiniCard(
                                row = row,
                                onOpenDossier = { onOpenDossier(row) },
                                onRenew = { renewTarget = row },
                                onRevoke = { revokeTarget = row },
                                onHistory = { historyTarget = row }
                            )
                        }
                    }
                }
                "PENDING" -> {
                    if (detail.pendingRequests.isEmpty()) {
                        EmptyInfoCard("درخواست عضویت در انتظار بررسی برای این ساختار وجود ندارد.")
                    } else {
                        detail.pendingRequests.forEach { row ->
                            StructurePendingMiniCard(
                                row = row,
                                onOpenDossier = { onOpenDossier(row) },
                                onApprove = { onPerformMembershipAction(row, SectionManagementAction.APPROVE, "تأیید عضویت ۳۰ روزه") },
                                onReject = { rejectTarget = row }
                            )
                        }
                    }
                }
                "EXPIRED" -> {
                    if (detail.expiredOrRevokedMembers.isEmpty()) {
                        EmptyInfoCard("عضویت منقضی یا لغوشده‌ای در این ساختار وجود ندارد.")
                    } else {
                        detail.expiredOrRevokedMembers.forEach { row ->
                            StructureMemberMiniCard(
                                row = row,
                                onOpenDossier = { onOpenDossier(row) },
                                onRenew = { renewTarget = row },
                                onRevoke = null,
                                onHistory = { historyTarget = row }
                            )
                        }
                    }
                }
                "ACTIVITIES" -> {
                    if (detail.recentActivities.isEmpty()) {
                        EmptyInfoCard("فعالیت یا درخواست اجرای ثبت‌شده‌ای برای این ساختار موجود نیست.")
                    } else {
                        detail.recentActivities.forEach { act ->
                            BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(act.title, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                                    Text("${act.userName} • وضعیت: ${act.status}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                    if (act.description.isNotBlank()) Text(act.description, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                                }
                            }
                        }
                    }
                }
                "AUDIT" -> {
                    val logs = detail.auditLogs.ifEmpty { auditLogs.filter { it.sectionId == st.id } }
                    if (logs.isEmpty()) {
                        EmptyInfoCard("رویداد ممیزی برای این ساختار ثبت نشده است.")
                    } else {
                        logs.forEach { log ->
                            BetmoLuxuryGlassCard(shape = RoundedCornerShape(12.dp)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("${log.action} • ${log.previousStatus.ifBlank { "—" }} ← ${log.newStatus}", style = MaterialTheme.typography.labelLarge, color = DarkBrown, fontWeight = FontWeight.Bold)
                                    Text("کاربر: ${log.userId} • اقدام: ${log.actorUsername} • ${JalaliCalendar.formatIsoDateTimeJalali(log.createdAt)}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                    if (log.note.isNotBlank()) Text(log.note, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                                }
                            }
                        }
                    }
                }
                "SETTINGS" -> {
                    StructureSettingsEditorCard(
                        structure = st,
                        onSaveSettings = onSaveSettings
                    )
                }
            }
        }

        rejectTarget?.let { row ->
            MembershipRejectReasonDialog(
                userName = row.userName.ifBlank { row.userId },
                sectionTitle = st.title,
                onDismiss = { rejectTarget = null },
                onConfirm = { reason ->
                    onPerformMembershipAction(row, SectionManagementAction.REJECT, reason)
                    rejectTarget = null
                }
            )
        }
        revokeTarget?.let { row ->
            MembershipRevokeReasonDialog(
                userName = row.userName.ifBlank { row.userId },
                sectionTitle = st.title,
                onDismiss = { revokeTarget = null },
                onConfirm = { reason ->
                    onPerformMembershipAction(row, SectionManagementAction.REVOKE, reason)
                    revokeTarget = null
                }
            )
        }
        renewTarget?.let { row ->
            MembershipRenewDialog(
                row = row,
                onDismiss = { renewTarget = null },
                onConfirm = { days, reason ->
                    onRenewMembership(row, days, reason)
                    renewTarget = null
                }
            )
        }
        historyTarget?.let { row ->
            MembershipHistoryDialog(
                row = row,
                auditLogs = auditLogs,
                onDismiss = { historyTarget = null }
            )
        }
    }
}

@Composable
private fun StructureMemberMiniCard(
    row: UnifiedMembershipRow,
    onOpenDossier: () -> Unit,
    onRenew: () -> Unit,
    onRevoke: (() -> Unit)?,
    onHistory: () -> Unit
) {
    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp), onClick = onOpenDossier) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(row.userName.ifBlank { row.userId }, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                    Text("تماس: ${row.userPhone.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                }
                MembershipValidityStatusChip(row)
            }
            Text(
                text = "اعتبار: ${JalaliCalendar.formatIsoDateTimeJalali(row.startAt, "—")} تا ${JalaliCalendar.formatIsoDateTimeJalali(row.endAt, "—")}",
                style = MaterialTheme.typography.labelSmall,
                color = DarkBrown
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onRenew,
                    colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = Color.White),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Autorenew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تمدید ۳۰ روزه")
                }
                IconButton(onClick = onHistory) {
                    Icon(Icons.Default.History, contentDescription = "تاریخچه عضویت", tint = ClassicalNavy)
                }
                if (onRevoke != null) {
                    IconButton(onClick = onRevoke) {
                        Icon(Icons.Default.Block, contentDescription = "لغو عضویت", tint = ErrorRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun StructurePendingMiniCard(
    row: UnifiedMembershipRow,
    onOpenDossier: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp), onClick = onOpenDossier) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(row.userName.ifBlank { row.userId }, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                    Text("${row.userPhone.ifBlank { "—" }} • ${row.elapsedTimeLabel}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                }
                MembershipValidityStatusChip(row)
            }
            if (row.requestNote.isNotBlank()) {
                Text(row.requestNote, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onApprove,
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تأیید ۳۰ روزه")
                }
                Button(
                    onClick = onReject,
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("رد درخواست")
                }
            }
        }
    }
}

@Composable
private fun StructureSettingsEditorCard(
    structure: UnifiedStructureItem,
    onSaveSettings: (StructureSettingsUpdate) -> Unit
) {
    var title by remember(structure.id) { mutableStateOf(structure.title) }
    var capacityText by remember(structure.id) { mutableStateOf(structure.capacity.toString()) }
    var city by remember(structure.id) { mutableStateOf(structure.city) }
    var address by remember(structure.id) { mutableStateOf(structure.address) }
    var infrastructure by remember(structure.id) { mutableStateOf(structure.infrastructure) }
    var equipment by remember(structure.id) { mutableStateOf(structure.equipment) }
    var facilitiesText by remember(structure.id) { mutableStateOf(structure.facilities.joinToString("، ")) }
    var description by remember(structure.id) { mutableStateOf(structure.description) }
    var active by remember(structure.id) { mutableStateOf(structure.active) }
    var membershipEnabled by remember(structure.id) { mutableStateOf(structure.membershipEnabled) }

    BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("تنظیمات، ظرفیت، زیرساخت و تجهیزات «${structure.title}»", style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("نام ساختار") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = capacityText, onValueChange = { capacityText = it.filter { ch -> ch.isDigit() } }, label = { Text("ظرفیت (نفر)") }, modifier = Modifier.fillMaxWidth().testTag("structure_settings_capacity_input"))
            OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("شهر / منطقه") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("نشانی / موقعیت") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = infrastructure, onValueChange = { infrastructure = it }, label = { Text("زیرساخت و ضوابط") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = equipment, onValueChange = { equipment = it }, label = { Text("تجهیزات تخصصی") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = facilitiesText, onValueChange = { facilitiesText = it }, label = { Text("امکانات (جداشده با ویرگول)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("ساختار فعال است", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                Switch(checked = active, onCheckedChange = { active = it })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("پذیرش درخواست عضویت فعال باشد", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                Switch(checked = membershipEnabled, onCheckedChange = { membershipEnabled = it })
            }

            Button(
                onClick = {
                    onSaveSettings(
                        StructureSettingsUpdate(
                            sectionType = structure.sectionType,
                            sectionId = structure.id,
                            title = title.trim(),
                            city = city.trim(),
                            address = address.trim(),
                            description = description.trim(),
                            infrastructure = infrastructure.trim(),
                            equipment = equipment.trim(),
                            facilities = facilitiesText.split("،", ",").map { it.trim() }.filter { it.isNotBlank() },
                            capacity = capacityText.toIntOrNull() ?: structure.capacity,
                            active = active,
                            membershipEnabled = membershipEnabled
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("structure_settings_save_btn")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("ذخیره تنظیمات ساختار", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.unifiedActivitiesContentSection(
    activeTabKey: String,
    execRequests: List<ClubExecutiveRequest>,
    pieceProposals: List<SpacePieceProposal>,
    archiveComments: List<SpaceArchiveComment>,
    onSelectTab: (String) -> Unit,
    onUpdateExecRequestStatus: (String, String, String) -> Unit,
    onDeletePieceProposal: (String) -> Unit,
    onDeleteArchiveComment: (String) -> Unit
) {
    item {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "EXEC_REQUESTS" to "درخواست‌های اجرا (${execRequests.size})",
                "PIECE_PROPOSALS" to "پیشنهاد قطعات (${pieceProposals.size})",
                "ARCHIVE_COMMENTS" to "نظرات و دیدگاه‌ها (${archiveComments.size})",
                "ARCHIVE" to "آرشیو (${execRequests.count { it.status.equals("ARCHIVED", true) || it.status.equals("COMPLETED", true) }})"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = activeTabKey == key,
                    onClick = { onSelectTab(key) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("unified_activity_tab_$key")
                )
            }
        }
    }

    when (activeTabKey) {
        "PIECE_PROPOSALS" -> {
            if (pieceProposals.isEmpty()) {
                item { EmptyInfoCard("هنوز پیشنهاد قطعه‌ای ثبت نشده است.") }
            } else {
                items(pieceProposals, key = { "prop_${it.id}" }) { p ->
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(p.pieceTitle.ifBlank { p.composerOrStyle }, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                                Text("${p.proposerName} • ${p.spaceTitle.ifBlank { p.spaceId }}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                if (p.description.isNotBlank()) Text(p.description, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                            }
                            IconButton(onClick = { onDeletePieceProposal(p.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف پیشنهاد", tint = ErrorRed)
                            }
                        }
                    }
                }
            }
        }
        "ARCHIVE_COMMENTS" -> {
            if (archiveComments.isEmpty()) {
                item { EmptyInfoCard("هنوز نظر یا دیدگاهی ثبت نشده است.") }
            } else {
                items(archiveComments, key = { "cmt_${it.id}" }) { c ->
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(c.userName.ifBlank { c.userId }, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                                Text("${c.spaceId.ifBlank { c.mediaId }} • ${c.createdAtText}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                Text(c.body, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                            }
                            IconButton(onClick = { onDeleteArchiveComment(c.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف نظر", tint = ErrorRed)
                            }
                        }
                    }
                }
            }
        }
        else -> {
            val shown = if (activeTabKey == "ARCHIVE") {
                execRequests.filter {
                    it.status.equals("ARCHIVED", ignoreCase = true) ||
                        it.status.equals("COMPLETED", ignoreCase = true) ||
                        it.status.equals("APPROVED", ignoreCase = true)
                }
            } else {
                execRequests
            }
            if (shown.isEmpty()) {
                item { EmptyInfoCard("رکوردی در این بخش ثبت نشده است.") }
            } else {
                items(shown, key = { "exec_${it.id}" }) { req ->
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(req.title, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                            Text("${req.userName} • ${req.clubTitle.ifBlank { req.clubId }} • وضعیت: ${req.status}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                            if (req.description.isNotBlank()) Text(req.description, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                            if (activeTabKey != "ARCHIVE") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = { onUpdateExecRequestStatus(req.id, "APPROVED", "تأیید درخواست اجرا") },
                                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("تأیید") }
                                    OutlinedButton(
                                        onClick = { onUpdateExecRequestStatus(req.id, "ARCHIVED", "انتقال به آرشیو") },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("آرشیو", color = DarkBrown) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.unifiedReportsAnalyticsSection(
    activeReportTab: String,
    report: AdminAnalyticsReport,
    onSelectReportTab: (String) -> Unit,
    onShareExcelCsv: () -> Unit,
    onSaveExcelCsvToDevice: () -> Unit
) {
    item {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "USERS_MEMBERS" to "آمار کاربران، اعضا و درخواست‌ها",
                "STRUCTURES_EXPIRED" to "آمار ساختارها و منقضی‌شده‌ها",
                "MANAGERS" to "عملکرد مدیران",
                "EXCEL" to "خروجی Excel"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = activeReportTab == key,
                    onClick = { onSelectReportTab(key) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("unified_report_tab_$key")
                )
            }
        }
    }

    when (activeReportTab) {
        "EXCEL" -> {
            item {
                BetmoLuxuryGlassCard(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("unified_excel_export_card")
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.TableView, contentDescription = null, tint = TraditionalJade)
                            Text("خروجی اکسل اعضا، عضویت‌ها و ساختارهای MOK", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "فایل خروجی با فرمت CSV سازگار با Microsoft Excel (همراه با UTF-8 BOM برای نمایش صحیح حروف فارسی) و شامل ستون‌های ردیف، نام، تماس، ساختار، دسته، زیرمجموعه، وضعیت، شروع/پایان اعتبار ۳۰ روزه و تعداد تمدید تولید می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = onShareExcelCsv,
                                colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = Color.White),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("report_excel_share_btn")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("اشتراک‌گذاری CSV / Excel", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onSaveExcelCsvToDevice,
                                border = BorderStroke(1.dp, DarkBrown),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("report_excel_save_btn")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, tint = DarkBrown)
                                Spacer(Modifier.width(4.dp))
                                Text("ذخیره فایل در دستگاه", color = DarkBrown, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        "MANAGERS" -> {
            if (report.managerPerformance.isEmpty()) {
                item { EmptyInfoCard("هنوز عملکرد ثبت‌شده‌ای برای مدیران وجود ندارد.") }
            } else {
                items(report.managerPerformance, key = { "mgr_${it.username}" }) { mgr ->
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${mgr.username}${if (mgr.role.isNotBlank()) " (${mgr.role})" else ""}", style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                            Text(
                                text = "کل اقدامات: ${mgr.totalActions} • تأیید: ${mgr.approvedCount} • تمدید: ${mgr.renewedCount} • رد: ${mgr.rejectedCount} • لغو: ${mgr.revokedCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DeepGold
                            )
                            if (mgr.lastActionAt.isNotBlank()) {
                                Text("آخرین اقدام: ${JalaliCalendar.formatIsoDateTimeJalali(mgr.lastActionAt)}", style = MaterialTheme.typography.labelSmall, color = DarkBrown)
                            }
                        }
                    }
                }
            }
        }
        "STRUCTURES_EXPIRED" -> {
            items(report.categoryStats, key = { "cat_stat_${it.categoryKey}" }) { cs ->
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${cs.categoryLabel} (${cs.structuresCount} ساختار)", style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                        Text(
                            text = "فعال: ${cs.activeMembers} • در انتظار: ${cs.pendingRequests} • نزدیک انقضا: ${cs.expiringSoon} • منقضی: ${cs.expiredMembers} • لغوشده: ${cs.revokedCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepGold
                        )
                    }
                }
            }
        }
        else -> {
            item {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("شاخص‌های کلیدی کاربران و عضویت‌ها", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                        Text("• کل کاربران: ${report.totalUsers} (فعال: ${report.activeUserAccounts} | معلق: ${report.suspendedUserAccounts})", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                        Text("• کل رکوردهای عضویت: ${report.totalMemberships}", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                        Text("• اعضای فعال ۳۰ روزه: ${report.activeMemberships} | در انتظار: ${report.pendingMemberships}", style = MaterialTheme.typography.bodySmall, color = TraditionalJade)
                        Text("• نزدیک به انقضا: ${report.expiringSoonMemberships} | منقضی‌شده: ${report.expiredMemberships}", style = MaterialTheme.typography.bodySmall, color = FestivalAmber)
                        Text("• ردشده: ${report.rejectedMemberships} | لغوشده: ${report.revokedMemberships} | تمدیدها: ${report.renewalTotalCount}", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                        Text("• نرخ تأیید: ${report.approvalRatePercent}٪", style = MaterialTheme.typography.titleSmall, color = DeepGold, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyInfoCard(message: String) {
    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = DarkBrown,
            modifier = Modifier.padding(14.dp)
        )
    }
}
