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
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoLibrary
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
import com.example.data.model.BargRizanArchiveVideo
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.ManagedHallBanner
import com.example.data.model.MediaItem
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
import com.example.data.model.XlsxExportDataset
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
import com.example.ui.components.MokAdminAccordionSection
import com.example.ui.components.MokAdminKpiTile
import com.example.ui.theme.MokAdminPalette
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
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
            shape = RoundedCornerShape(12.dp),
            color = MokAdminPalette.Navy900,
            border = BorderStroke(1.dp, MokAdminPalette.Navy700),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("unified_center_overview_hero")
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "مرکز مدیریت ساختارها و اعضای MOK",
                    style = MaterialTheme.typography.titleMedium,
                    color = MokAdminPalette.TextOnNavy,
                    fontWeight = FontWeight.Normal
                )
                Text(
                    text = "مدیریت متمرکز کاربران، عضویت‌ها، ساختارها، ظرفیت‌ها، فعالیت‌ها و گزارش‌های آماری.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MokAdminPalette.TextOnNavyMuted
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val displayedUsersCount = analytics.totalUnifiedAccounts.coerceAtLeast(analytics.totalUsers)
                    val totalStructsCount = analytics.totalStructures.takeIf { it > 0 } ?: structures.size
                    OverviewStatTile("کل کاربران", displayedUsersCount, MokAdminPalette.Navy100, Modifier.weight(1f))
                    OverviewStatTile("مدیران RBAC", analytics.totalAdmins, MokAdminPalette.Navy100, Modifier.weight(1f))
                    OverviewStatTile("کاربران عادی", analytics.ordinaryUsersCount, MokAdminPalette.Navy100, Modifier.weight(1f))
                    OverviewStatTile("اعضای فعال", analytics.activeMemberships, MokAdminPalette.SuccessBorder, Modifier.weight(1f))
                    OverviewStatTile("در انتظار بررسی", analytics.pendingMemberships, MokAdminPalette.WarningBorder, Modifier.weight(1f))
                    OverviewStatTile("منقضی / لغوشده", analytics.expiredMemberships + analytics.revokedMemberships, MokAdminPalette.DangerBorder, Modifier.weight(1f))
                    OverviewStatTile("ساختارها", totalStructsCount, MokAdminPalette.Navy100, Modifier.weight(1f))
                    OverviewStatTile("مصرف ظرفیت٪", analytics.overallUtilizationPercent.toInt(), MokAdminPalette.SuccessBorder, Modifier.weight(1f))
                }
            }
        }
    }

    item {
        var quickMenuExpanded by remember { mutableStateOf(false) }
        MokAdminAccordionSection(
            title = "دسترسی سریع به بخش‌ها و ساختارهای MOK",
            subtitle = "کاربران، ظرفیت‌ها، عضویت‌ها، خانه‌ها، باشگاه‌ها، تالارها و تشکل‌ها",
            expanded = quickMenuExpanded,
            onToggle = { quickMenuExpanded = !quickMenuExpanded },
            icon = Icons.Default.AccountTree,
            countBadge = 9,
            headerTag = "center_quick_routes_accordion"
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickCenterRouteCard(
                    title = "تمامی کاربران MOK",
                subtitle = "${JalaliCalendar.toPersianDigits(analytics.totalUnifiedAccounts.coerceAtLeast(analytics.totalUsers).toString())} کاربر • ${JalaliCalendar.toPersianDigits(analytics.totalAdmins.toString())} مدیر",
                accent = ClassicalNavy,
                modifier = Modifier.weight(1f).testTag("center_quick_all_users"),
                onClick = {
                    onNavigate(
                        AdminCenterNavDestination(
                            routeId = "CRM_USERS",
                            category = AdminCenterCategoryKey.USERS_MEMBERSHIPS,
                            title = "تمامی کاربران MOK"
                        )
                    )
                }
            )
            QuickCenterRouteCard(
                title = "مدیریت یکپارچه ظرفیت‌ها",
                subtitle = "${JalaliCalendar.toPersianDigits(structures.size.toString())} ساختار • تکمیل ${JalaliCalendar.toPersianDigits(analytics.overallUtilizationPercent.toString())}٪",
                accent = DeepGold,
                modifier = Modifier.weight(1f).testTag("center_quick_capacity"),
                onClick = {
                    onNavigate(
                        AdminCenterNavDestination(
                            routeId = "CAPACITY_ALL",
                            category = AdminCenterCategoryKey.CAPACITY_MGMT,
                            title = "مدیریت یکپارچه ظرفیت‌ها"
                        )
                    )
                }
            )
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
                title = "ابزارهای مدیریت تخصصی",
                subtitle = "اجراها، قطعات، نظرات، آرشیو و زیرساخت تالار",
                accent = FestivalAmber,
                modifier = Modifier.weight(1f).testTag("center_quick_tools"),
                onClick = {
                    onNavigate(
                        AdminCenterNavDestination(
                            routeId = "ACT_EXEC_REQUESTS",
                            category = AdminCenterCategoryKey.ACTIVITIES_CONTENT,
                            title = "درخواست‌های اجرا",
                            activityTabKey = "EXEC_REQUESTS"
                        )
                    )
                }
            )
            QuickCenterRouteCard(
                title = "گزارش‌ها و خروجی Excel (XLSX)",
                subtitle = "آمار واقعی، روندها، ممیزی، عملکرد و اکسل",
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
                            Text("هشدار عضویت‌های نزدیک به انقضا (≤ ۵ روز)", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                        }
                        OutlinedButton(onClick = onExportExcel) {
                            Text("خروجی Excel", color = TraditionalJade)
                        }
                    }
                    analytics.expiringSoonMembers.take(5).forEach { row ->
                        Text(
                            text = "• ${row.userName} در «${row.sectionTitle}» — ${JalaliCalendar.toPersianDigits(row.daysRemaining.toString())} روز باقیمانده",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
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
        shape = RoundedCornerShape(8.dp),
        color = MokAdminPalette.Navy800,
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.4f)),
        modifier = modifier.width(110.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = JalaliCalendar.toPersianDigits(count.toString()),
                style = MaterialTheme.typography.titleMedium,
                color = MokAdminPalette.TextOnNavy,
                fontWeight = FontWeight.Normal
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MokAdminPalette.TextOnNavyMuted,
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
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = MokAdminPalette.Surface,
        border = BorderStroke(0.9.dp, MokAdminPalette.Border),
        onClick = onClick,
        modifier = modifier.width(160.dp).heightIn(min = 78.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MokAdminPalette.Navy900, fontWeight = FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MokAdminPalette.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
        val matchesSector = destination.orgSectorKey.isBlank() ||
            item.sectorKey.equals(destination.orgSectorKey, ignoreCase = true) ||
            (destination.orgSectorKey.equals("STUDENT", ignoreCase = true) && item.sectorKey.equals("STUDENT_SCHOOL", ignoreCase = true))
        (sectionType == null || item.sectionType == sectionType) &&
            (destination.subCategoryKey.isBlank() || item.subCategoryKey.equals(destination.subCategoryKey, ignoreCase = true)) &&
            matchesSector
    }

    item {
        BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = destination.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                Text(
                    text = "تعداد ساختارهای شناسایی‌شده: ${JalaliCalendar.toPersianDigits(filtered.size.toString())} مورد • مجموع اعضای فعال: ${JalaliCalendar.toPersianDigits(filtered.sumOf { it.activeMembersCount }.toString())}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DeepGold,
                    fontWeight = FontWeight.Normal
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
                            "CIVIC" to "شهروندی",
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
                    color = TextPrimary,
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
                            Text(item.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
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
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("فعال: ${JalaliCalendar.toPersianDigits(item.activeMembersCount.toString())}", style = MaterialTheme.typography.labelSmall, color = TraditionalJade, fontWeight = FontWeight.Normal)
                        if (item.pendingRequestsCount > 0) {
                            Text("در انتظار: ${JalaliCalendar.toPersianDigits(item.pendingRequestsCount.toString())}", style = MaterialTheme.typography.labelSmall, color = FestivalAmber, fontWeight = FontWeight.Normal)
                        }
                        if (item.isUnlimited) {
                            Text("ظرفیت: نامحدود", style = MaterialTheme.typography.labelSmall, color = ClassicalNavy, fontWeight = FontWeight.Normal)
                        } else {
                            Text("ظرفیت: ${JalaliCalendar.toPersianDigits(item.capacity.toString())} • باقی‌مانده: ${JalaliCalendar.toPersianDigits(item.remainingCapacity.toString())} (${JalaliCalendar.toPersianDigits(item.utilizationPercent.toString())}٪)", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                        Text(item.capacityStatusLabelFa, style = MaterialTheme.typography.labelSmall, color = DeepGold, fontWeight = FontWeight.Normal)
                        if (item.expiringSoonCount > 0) {
                            Text("نزدیک انقضا: ${JalaliCalendar.toPersianDigits(item.expiringSoonCount.toString())}", style = MaterialTheme.typography.labelSmall, color = StageBurgundy, fontWeight = FontWeight.Normal)
                        }
                    }

                    if (!item.isUnlimited && item.capacity > 0) {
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
                    Text(st.title, style = MaterialTheme.typography.titleMedium, color = GoldLight, fontWeight = FontWeight.Normal)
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
                                    Text(act.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                    Text("${act.userName} • وضعیت: ${act.status}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                    if (act.description.isNotBlank()) Text(act.description, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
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
                                    Text("${log.action} • ${log.previousStatus.ifBlank { "—" }} ← ${log.newStatus}", style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Normal)
                                    Text("کاربر: ${log.userId} • اقدام: ${log.actorUsername} • ${JalaliCalendar.formatIsoDateTimeJalali(log.createdAt)}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                    if (log.note.isNotBlank()) Text(log.note, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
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
                    Text(row.userName.ifBlank { row.userId }, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    Text("تماس: ${row.userPhone.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                }
                MembershipValidityStatusChip(row)
            }
            Text(
                text = "اعتبار: ${JalaliCalendar.formatIsoDateTimeJalali(row.startAt, "—")} تا ${JalaliCalendar.formatIsoDateTimeJalali(row.endAt, "—")}",
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary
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
                    Text(row.userName.ifBlank { row.userId }, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    Text("${row.userPhone.ifBlank { "—" }} • ${row.elapsedTimeLabel}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                }
                MembershipValidityStatusChip(row)
            }
            if (row.requestNote.isNotBlank()) {
                Text(row.requestNote, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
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
            val isClubStructure = structure.sectionType == SectionType.CLUB
            Text(
                text = if (isClubStructure) "تنظیمات و اطلاعات «${structure.title}»" else "تنظیمات، ظرفیت، زیرساخت و تجهیزات «${structure.title}»",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("نام ساختار") }, modifier = Modifier.fillMaxWidth())
            if (!isClubStructure) {
                OutlinedTextField(value = capacityText, onValueChange = { capacityText = it.filter { ch -> ch.isDigit() } }, label = { Text("ظرفیت (نفر)") }, modifier = Modifier.fillMaxWidth().testTag("structure_settings_capacity_input"))
            }
            OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("شهر / منطقه") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("نشانی / موقعیت") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = infrastructure, onValueChange = { infrastructure = it }, label = { Text("زیرساخت و ضوابط") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = equipment, onValueChange = { equipment = it }, label = { Text("تجهیزات تخصصی") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = facilitiesText, onValueChange = { facilitiesText = it }, label = { Text("امکانات (جداشده با ویرگول)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("ساختار فعال است", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                Switch(checked = active, onCheckedChange = { active = it })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("پذیرش درخواست عضویت فعال باشد", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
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
                            capacity = if (isClubStructure) 0 else (capacityText.toIntOrNull() ?: structure.capacity),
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
                Text("ذخیره تنظیمات ساختار", fontWeight = FontWeight.Normal)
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
    onDeleteArchiveComment: (String) -> Unit,
    bargRizanVideos: List<BargRizanArchiveVideo> = emptyList(),
    clubArchiveMedia: List<MediaItem> = emptyList(),
    managedHallBanners: List<ManagedHallBanner> = emptyList(),
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    execStageFilter: String = "ALL",
    onExecStageFilterChange: (String) -> Unit = {},
    onUpdateExecRequestWorkflow: ((
        requestId: String,
        status: String,
        adminNote: String,
        trainingSupportNote: String,
        hallAssignment: String,
        scheduledDateTimeText: String,
        equipmentNeeds: String
    ) -> Unit)? = null,
    onPublishExecRequestVideo: ((
        requestId: String,
        clubId: String,
        clubTitle: String,
        videoTitle: String,
        videoUrl: String,
        performersSummary: String,
        description: String
    ) -> Unit)? = null,
    onSaveManagedHallBanner: (ManagedHallBanner) -> Unit = {},
    onDeleteManagedHallBanner: (String) -> Unit = {},
    onNavigateToRealHallsCapacity: () -> Unit = {}
) {
    val archiveRequestsCount = execRequests.count {
        it.status.equals("ARCHIVED", true) ||
            it.status.equals("COMPLETED", true) ||
            it.status.equals("FILMED_PUBLISHED", true) ||
            it.publishedVideoUrl.isNotBlank()
    }
    val qTrim = searchQuery.trim()

    item(key = "tools_header_and_tabs") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ابزارهای مدیریت تخصصی MOK",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        label = { Text("جستجو در عنوان، نام کاربر، کلوب یا تالار...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "جستجو", tint = DeepGold) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("tools_search_input")
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "EXEC_REQUESTS" to "درخواست‌های اجرا (${execRequests.size})",
                            "PIECE_PROPOSALS" to "پیشنهاد قطعات (${pieceProposals.size})",
                            "ARCHIVE_COMMENTS" to "نظرات (${archiveComments.size})",
                            "ARCHIVE" to "آرشیو (${archiveRequestsCount + bargRizanVideos.size + clubArchiveMedia.size})",
                            "HALLS_INFRA" to "زیرساخت تالارها (${managedHallBanners.size})"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = activeTabKey == key,
                                onClick = { onSelectTab(key) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("unified_activity_tab_$key")
                            )
                        }
                    }
                }
            }
        }
    }

    when (activeTabKey) {
        "PIECE_PROPOSALS" -> {
            val shown = pieceProposals.filter { p ->
                qTrim.isBlank() ||
                    p.pieceTitle.contains(qTrim, true) ||
                    p.composerOrStyle.contains(qTrim, true) ||
                    p.proposerName.contains(qTrim, true) ||
                    p.spaceTitle.contains(qTrim, true)
            }
            if (shown.isEmpty()) {
                item { EmptyInfoCard("پیشنهاد قطعه‌ای مطابق جستجو ثبت نشده است.") }
            } else {
                items(shown, key = { "prop_${it.id}" }) { p ->
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(p.pieceTitle.ifBlank { p.composerOrStyle }, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                Text("${p.proposerName} • ${p.spaceTitle.ifBlank { p.spaceId }} • وضعیت: ${p.statusTitleFa()}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                if (p.neededInstruments.isNotEmpty()) {
                                    Text("سازهای مورد نیاز: ${p.neededInstruments.joinToString("، ")}", style = MaterialTheme.typography.labelSmall, color = ClassicalNavy)
                                }
                                if (p.description.isNotBlank()) Text(p.description, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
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
            val shown = archiveComments.filter { c ->
                qTrim.isBlank() ||
                    c.userName.contains(qTrim, true) ||
                    c.body.contains(qTrim, true) ||
                    c.spaceId.contains(qTrim, true) ||
                    c.mediaId.contains(qTrim, true)
            }
            if (shown.isEmpty()) {
                item { EmptyInfoCard("نظر یا دیدگاهی مطابق جستجو ثبت نشده است.") }
            } else {
                items(shown, key = { "cmt_${it.id}" }) { c ->
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(c.userName.ifBlank { c.userId }, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                Text("${c.spaceId.ifBlank { c.mediaId }} • ${c.createdAtText}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                Text(c.body, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                            IconButton(onClick = { onDeleteArchiveComment(c.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف نظر", tint = ErrorRed)
                            }
                        }
                    }
                }
            }
        }
        "ARCHIVE" -> {
            val archivedRequests = execRequests.filter { req ->
                (req.status.equals("ARCHIVED", ignoreCase = true) ||
                    req.status.equals("COMPLETED", ignoreCase = true) ||
                    req.status.equals("FILMED_PUBLISHED", ignoreCase = true) ||
                    req.publishedVideoUrl.isNotBlank()) &&
                    (qTrim.isBlank() || req.title.contains(qTrim, true) || req.userName.contains(qTrim, true) || req.clubTitle.contains(qTrim, true))
            }
            val filteredClubMedia = clubArchiveMedia.filter { m ->
                (m.sourceSection.equals("CLUB_ARCHIVE", ignoreCase = true) || m.genreTag.isNotBlank()) &&
                    (qTrim.isBlank() || m.title.contains(qTrim, true) || m.genreTag.contains(qTrim, true))
            }
            val filteredBargRizan = bargRizanVideos.filter { v ->
                qTrim.isBlank() || v.title.contains(qTrim, true) || v.description.contains(qTrim, true)
            }
            if (archivedRequests.isEmpty() && filteredClubMedia.isEmpty() && filteredBargRizan.isEmpty()) {
                item { EmptyInfoCard("موردی در آرشیو اجراها و ویدئوها ثبت نشده است.") }
            } else {
                if (archivedRequests.isNotEmpty()) {
                    item(key = "arch_exec_hdr") {
                        Text("اجراهای آرشیو و منتشرشده کلوب‌ها (${archivedRequests.size})", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    }
                    items(archivedRequests, key = { "arch_exec_${it.id}" }) { req ->
                        BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(req.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                Text("${req.userName} • ${req.clubTitle.ifBlank { req.clubId }} • ${req.statusTitleFa()}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                if (req.publishedVideoUrl.isNotBlank()) {
                                    Text("لینک ویدئو: ${req.publishedVideoUrl}", style = MaterialTheme.typography.labelSmall, color = TraditionalJade)
                                }
                                if (req.adminNote.isNotBlank()) {
                                    Text("یادداشت: ${req.adminNote}", style = MaterialTheme.typography.labelSmall, color = ClassicalNavy)
                                }
                            }
                        }
                    }
                }
                if (filteredClubMedia.isNotEmpty()) {
                    item(key = "arch_media_hdr") {
                        Text("ویدئوهای آرشیو کلوب (${filteredClubMedia.size})", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    }
                    items(filteredClubMedia, key = { "arch_med_${it.id}" }) { m ->
                        BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = StageBurgundy)
                                Column(Modifier.weight(1f)) {
                                    Text(m.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                    Text("${m.genreTag.ifBlank { m.sourceSection }} • ${m.mediaType}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                }
                            }
                        }
                    }
                }
                if (filteredBargRizan.isNotEmpty()) {
                    item(key = "arch_br_hdr") {
                        Text("آرشیو ویدئوهای برگ‌ریزان (${filteredBargRizan.size})", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    }
                    items(filteredBargRizan, key = { "arch_br_${it.id}" }) { v ->
                        BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = TraditionalJade)
                                Column(Modifier.weight(1f)) {
                                    Text(v.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                    if (v.createdAtText.isNotBlank()) Text(v.createdAtText, style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                    if (v.description.isNotBlank()) Text(v.description, style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
        "HALLS_INFRA" -> {
            item(key = "tools_halls_infra_actions") {
                var showAddHallDialog by remember { mutableStateOf(false) }
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { showAddHallDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("tools_add_hall_banner_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "افزودن بنر تالار", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("افزودن زیرساخت / بنر تالار", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Normal)
                        }
                        OutlinedButton(
                            onClick = onNavigateToRealHallsCapacity,
                            border = BorderStroke(1.dp, GoldAccent),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Stadium, contentDescription = null, tint = DeepGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ظرفیت تالارهای واقعی", color = TextPrimary, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (showAddHallDialog) {
                    ToolsManagedHallBannerDialog(
                        initial = ManagedHallBanner(),
                        onDismiss = { showAddHallDialog = false },
                        onSave = onSaveManagedHallBanner
                    )
                }
            }
            val shownHalls = managedHallBanners.filter { h ->
                qTrim.isBlank() || h.title.contains(qTrim, true) || h.address.contains(qTrim, true) || h.description.contains(qTrim, true)
            }
            if (shownHalls.isEmpty()) {
                item { EmptyInfoCard("هنوز زیرساخت یا بنر تالاری ثبت نشده است.") }
            } else {
                items(shownHalls, key = { "hall_inf_${it.id}" }) { banner ->
                    var editingThis by remember(banner.id) { mutableStateOf(false) }
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp), modifier = Modifier.testTag("tools_hall_banner_card_${banner.id}")) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(banner.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                    if (banner.eventDateTimeText.isNotBlank()) {
                                        Text("زمان برنامه: ${banner.eventDateTimeText}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                    }
                                    if (banner.address.isNotBlank()) {
                                        Text("نشانی: ${banner.address}", style = MaterialTheme.typography.labelSmall, color = ClassicalNavy)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (banner.active) SuccessGreen.copy(alpha = 0.14f) else ErrorRed.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = if (banner.active) "فعال" else "غیرفعال",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (banner.active) SuccessGreen else ErrorRed,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (banner.description.isNotBlank()) {
                                Text(banner.description, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { editingThis = true },
                                    border = BorderStroke(1.dp, GoldAccent),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "ویرایش تالار", tint = DarkBrown, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ویرایش", color = TextPrimary, style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(
                                    onClick = { onDeleteManagedHallBanner(banner.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف زیرساخت تالار", tint = ErrorRed)
                                }
                            }
                        }
                    }
                    if (editingThis) {
                        ToolsManagedHallBannerDialog(
                            initial = banner,
                            onDismiss = { editingThis = false },
                            onSave = onSaveManagedHallBanner
                        )
                    }
                }
            }
        }
        else -> {
            item(key = "tools_exec_stage_filters") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        "ALL" to "همه (${execRequests.size})",
                        "NEW" to "جدید",
                        "IN_REVIEW" to "در حال بررسی",
                        "APPROVED" to "تأییدشده",
                        "SCHEDULED" to "زمان‌بندی‌شده",
                        "FILMED_PUBLISHED" to "منتشرشده",
                        "REJECTED" to "ردشده"
                    ).forEach { (stKey, lbl) ->
                        FilterChip(
                            selected = execStageFilter == stKey,
                            onClick = { onExecStageFilterChange(stKey) },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
            val shown = execRequests.filter { req ->
                val matchesStatus = execStageFilter == "ALL" || req.status.equals(execStageFilter, ignoreCase = true)
                val matchesSearch = qTrim.isBlank() ||
                    req.title.contains(qTrim, true) ||
                    req.userName.contains(qTrim, true) ||
                    req.clubTitle.contains(qTrim, true) ||
                    req.hallAssignment.contains(qTrim, true)
                matchesStatus && matchesSearch
            }
            if (shown.isEmpty()) {
                item { EmptyInfoCard("درخواست اجرایی مطابق فیلتر ثبت نشده است.") }
            } else {
                items(shown, key = { "exec_${it.id}" }) { req ->
                    var showWorkflowDialog by remember(req.id) { mutableStateOf(false) }
                    var showPublishDialog by remember(req.id) { mutableStateOf(false) }
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp), modifier = Modifier.testTag("tools_exec_card_${req.id}")) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(req.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                    Text("${req.userName} • ${req.clubTitle.ifBlank { req.clubId }}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                }
                                Surface(shape = RoundedCornerShape(999.dp), color = MokDeepNavy.copy(alpha = 0.1f)) {
                                    Text(
                                        text = "مرحله ${JalaliCalendar.toPersianDigits(req.stageNumber().toString())}/۹ • ${req.statusTitleFa()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ClassicalNavy,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (req.description.isNotBlank()) Text(req.description, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            val metaLines = buildList {
                                if (req.hallAssignment.isNotBlank()) add("تالار: ${req.hallAssignment}")
                                if (req.scheduledDateTimeText.isNotBlank()) add("زمان: ${req.scheduledDateTimeText}")
                                if (req.equipmentNeeds.isNotBlank()) add("تجهیزات: ${req.equipmentNeeds}")
                                if (req.trainingSupportNote.isNotBlank()) add("آموزش: ${req.trainingSupportNote}")
                                if (req.adminNote.isNotBlank()) add("یادداشت مدیر: ${req.adminNote}")
                            }
                            if (metaLines.isNotEmpty()) {
                                Text(metaLines.joinToString(" • "), style = MaterialTheme.typography.labelSmall, color = TraditionalJade)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { showWorkflowDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("tools_exec_workflow_btn_${req.id}")
                                ) { Text("مدیریت ۹ مرحله‌ای", style = MaterialTheme.typography.labelSmall) }
                                if (onPublishExecRequestVideo != null) {
                                    OutlinedButton(
                                        onClick = { showPublishDialog = true },
                                        border = BorderStroke(1.dp, TraditionalJade),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("tools_exec_publish_btn_${req.id}")
                                    ) { Text("انتشار فیلم آرشیو", color = TraditionalJade, style = MaterialTheme.typography.labelSmall) }
                                }
                                OutlinedButton(
                                    onClick = { onUpdateExecRequestStatus(req.id, "APPROVED", "تأیید درخواست اجرا") },
                                    border = BorderStroke(1.dp, SuccessGreen),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("تأیید فوری", color = SuccessGreen, style = MaterialTheme.typography.labelSmall) }
                                OutlinedButton(
                                    onClick = { onUpdateExecRequestStatus(req.id, "ARCHIVED", "انتقال به آرشیو") },
                                    border = BorderStroke(1.dp, GoldAccent),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("آرشیو", color = TextPrimary, style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                    if (showWorkflowDialog) {
                        ToolsClubWorkflowDialog(
                            req = req,
                            onDismiss = { showWorkflowDialog = false },
                            onSaveWorkflow = { id, st, note, tr, hall, sch, eq ->
                                if (onUpdateExecRequestWorkflow != null) {
                                    onUpdateExecRequestWorkflow(id, st, note, tr, hall, sch, eq)
                                } else {
                                    onUpdateExecRequestStatus(id, st, note)
                                }
                            }
                        )
                    }
                    if (showPublishDialog && onPublishExecRequestVideo != null) {
                        ToolsPublishArchiveVideoDialog(
                            req = req,
                            onDismiss = { showPublishDialog = false },
                            onPublish = onPublishExecRequestVideo
                        )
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
    onSaveExcelCsvToDevice: () -> Unit,
    selectedXlsxDataset: XlsxExportDataset = XlsxExportDataset.USERS,
    onSelectXlsxDataset: (XlsxExportDataset) -> Unit = {},
    onExportXlsx: (dataset: XlsxExportDataset, saveToDevice: Boolean) -> Unit = { _, save ->
        if (save) onSaveExcelCsvToDevice() else onShareExcelCsv()
    }
) {
    item {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "USERS_MEMBERS" to "آمار کاربران، اعضا و روندها",
                "STRUCTURES_EXPIRED" to "ساختارها، ظرفیت و منقضی‌ها",
                "MANAGERS" to "عملکرد مدیران",
                "EXCEL" to "خروجی Excel (XLSX)"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = activeReportTab == key,
                    onClick = { onSelectReportTab(key) },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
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
                            Icon(Icons.Default.TableView, contentDescription = "خروجی اکسل واقعی", tint = TraditionalJade)
                            Text("خروجی واقعی Excel (.xlsx) با رعایت فیلترها و مجوزها", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                        }
                        Text(
                            text = "فایل استاندارد اکسل (OOXML XLSX) با ستون‌های فارسی، تاریخ خوانا، حفظ صفر ابتدای شماره تماس و شناسه‌ها، بدون داده‌های تکراری و همراه با ثبت ممیزی تولید می‌شود:",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            XlsxExportDataset.entries.forEach { ds ->
                                FilterChip(
                                    selected = selectedXlsxDataset == ds,
                                    onClick = { onSelectXlsxDataset(ds) },
                                    label = { Text(ds.titleFa, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("xlsx_dataset_chip_${ds.wireKey}")
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onExportXlsx(selectedXlsxDataset, false) },
                                colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = Color.White),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("report_excel_share_btn")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "اشتراک‌گذاری XLSX")
                                Spacer(Modifier.width(4.dp))
                                Text("اشتراک‌گذاری XLSX", fontWeight = FontWeight.Normal, style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = { onExportXlsx(selectedXlsxDataset, true) },
                                border = BorderStroke(1.dp, DarkBrown),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("report_excel_save_btn")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = "ذخیره فایل XLSX در دستگاه", tint = DarkBrown)
                                Spacer(Modifier.width(4.dp))
                                Text("ذخیره XLSX در دستگاه", color = TextPrimary, fontWeight = FontWeight.Normal, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
        "MANAGERS" -> {
            if (report.managerPerformance.isEmpty()) {
                item { EmptyInfoCard("هنوز عملکرد ثبت‌شده‌ای برای مدیران در دیتابیس ثبت نشده است.") }
            } else {
                items(report.managerPerformance, key = { "mgr_${it.username}" }) { mgr ->
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${mgr.username}${if (mgr.role.isNotBlank()) " (${mgr.role})" else ""}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                            Text(
                                text = "کل اقدامات: ${JalaliCalendar.toPersianDigits(mgr.totalActions.toString())} • تأیید: ${JalaliCalendar.toPersianDigits(mgr.approvedCount.toString())} • تمدید: ${JalaliCalendar.toPersianDigits(mgr.renewedCount.toString())} • رد: ${JalaliCalendar.toPersianDigits(mgr.rejectedCount.toString())} • لغو: ${JalaliCalendar.toPersianDigits(mgr.revokedCount.toString())}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DeepGold
                            )
                            if (mgr.lastActionAt.isNotBlank()) {
                                Text("آخرین اقدام: ${JalaliCalendar.formatIsoDateTimeJalali(mgr.lastActionAt)}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }
        "STRUCTURES_EXPIRED" -> {
            item {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("خلاصه ظرفیت مصرف‌شده ساختارها", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                        Text(
                            text = "کل ساختارها: ${JalaliCalendar.toPersianDigits(report.totalStructures.toString())} • ظرفیت محدود ثبت‌شده: ${JalaliCalendar.toPersianDigits(report.totalCapacityAllStructures.toString())} نفر • اشغال‌شده: ${JalaliCalendar.toPersianDigits(report.totalOccupiedSlots.toString())} • درصد مصرف کلی: ${JalaliCalendar.toPersianDigits(report.overallUtilizationPercent.toString())}٪",
                            style = MaterialTheme.typography.bodySmall,
                            color = ClassicalNavy
                        )
                        LinearProgressIndicator(
                            progress = { (report.overallUtilizationPercent.toFloat() / 100f).coerceIn(0f, 1f) },
                            color = if (report.overallUtilizationPercent > 85) StageBurgundy else TraditionalJade,
                            trackColor = GoldAccent.copy(alpha = 0.22f),
                            modifier = Modifier.fillMaxWidth().height(7.dp)
                        )
                    }
                }
            }
            items(report.categoryStats, key = { "cat_stat_${it.categoryKey}" }) { cs ->
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${cs.categoryLabel} (${JalaliCalendar.toPersianDigits(cs.structuresCount.toString())} ساختار)", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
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
                        Text("داشبورد آماری کاربران، مدیران و عضویت‌ها (داده واقعی)", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                        Text("• کل حساب‌های یکپارچه: ${report.totalUnifiedAccounts.coerceAtLeast(report.totalUsers)} (کاربران ثبت‌شده: ${report.totalUsers} | کاربران عادی: ${report.ordinaryUsersCount})", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Text("• مدیران RBAC: ${report.totalAdmins} (فعال: ${report.activeAdminsCount}) | حساب‌های فعال: ${report.activeUserAccounts} | معلق: ${report.suspendedUserAccounts}", style = MaterialTheme.typography.bodySmall, color = ClassicalNavy)
                        Text("• اعضای فعال ۳۰ روزه: ${report.activeMemberships} | در انتظار: ${report.pendingMemberships} | کل رکوردها: ${report.totalMemberships}", style = MaterialTheme.typography.bodySmall, color = TraditionalJade)
                        Text("• نزدیک انقضا: ${report.expiringSoonMemberships} | منقضی‌شده: ${report.expiredMemberships} | رد/لغوشده: ${report.rejectedMemberships + report.revokedMemberships}", style = MaterialTheme.typography.bodySmall, color = FestivalAmber)
                        Text("• نرخ تأیید: ${report.approvalRatePercent}٪ • مصرف ظرفیت کل: ${report.overallUtilizationPercent}٪", style = MaterialTheme.typography.titleSmall, color = DeepGold, fontWeight = FontWeight.Normal)
                    }
                }
            }
            if (report.membershipTrend.isNotEmpty() || report.registrationTrend.isNotEmpty()) {
                item {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("روند عضویت و ثبت‌نام‌های اخیر", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                            if (report.membershipTrend.isNotEmpty()) {
                                val maxVal = report.membershipTrend.maxOfOrNull { it.active + it.pending + it.expired }?.coerceAtLeast(1) ?: 1
                                report.membershipTrend.takeLast(7).forEach { pt ->
                                    val totalPt = pt.active + pt.pending + pt.expired
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("${pt.date}: فعال ${pt.active} • در انتظار ${pt.pending} • منقضی ${pt.expired}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                        LinearProgressIndicator(
                                            progress = { (totalPt.toFloat() / maxVal.toFloat()).coerceIn(0.05f, 1f) },
                                            color = TraditionalJade,
                                            trackColor = GoldAccent.copy(alpha = 0.2f),
                                            modifier = Modifier.fillMaxWidth().height(5.dp)
                                        )
                                    }
                                }
                            }
                            if (report.registrationTrend.isNotEmpty()) {
                                HorizontalDivider(color = GoldAccent.copy(alpha = 0.25f))
                                Text("ثبت‌نام کاربران اخیر: ${report.registrationTrend.takeLast(7).joinToString(" | ") { "${it.date}: ${it.count}" }}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                            }
                        }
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
            color = TextPrimary,
            modifier = Modifier.padding(14.dp)
        )
    }
}
