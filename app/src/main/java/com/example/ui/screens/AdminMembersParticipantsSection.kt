package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminMemberDossier
import com.example.data.model.AdminMembersDirectoryState
import com.example.data.model.DirectoryBtmoMemberRow
import com.example.data.model.DirectoryMemberEntry
import com.example.data.model.DirectoryPerformerAppRow
import com.example.ui.theme.DeepGold
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun btmoStatusLabelFa(status: String): String = when (status.uppercase()) {
    "APPROVED" -> "تأییدشده"
    "PENDING" -> "در انتظار بررسی"
    "REJECTED" -> "ردشده"
    "SUSPENDED" -> "تعلیق / منقضی"
    else -> "ثبت‌نام نشده"
}

private fun btmoStatusColor(status: String): Color = when (status.uppercase()) {
    "APPROVED" -> TraditionalJade
    "PENDING" -> DeepGold
    "REJECTED", "SUSPENDED" -> StageBurgundy
    else -> TextSecondary
}

private fun formatEpochShort(ms: Long): String {
    if (ms <= 0L) return "—"
    return runCatching {
        SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date(ms))
    }.getOrDefault("—")
}

@Composable
fun AdminMembersParticipantsSection(
    directory: AdminMembersDirectoryState,
    selectedDossier: AdminMemberDossier?,
    dossierLoading: Boolean,
    onRefresh: () -> Unit,
    onOpenMemberDossier: (userId: String) -> Unit,
    onDismissDossier: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedClubId by rememberSaveable { mutableStateOf("") }
    var selectedHouseId by rememberSaveable { mutableStateOf("") }
    var eventFilter by rememberSaveable { mutableIntStateOf(0) } // 0=مسابقه بی‌برنده, 1=رویداد پنجره
    var btmoFilter by rememberSaveable { mutableIntStateOf(0) } // 0=APPROVED, 1=PENDING, 2=REJECTED, 3=SUSPENDED

    val tabs = remember { listOf("کلوب‌ها", "خانه‌ها", "رویدادها", "اعضای BTMO") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_members_participants_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Refresh
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = WarmWhite,
            border = BorderStroke(1.dp, MokDeepNavy.copy(alpha = 0.14f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    MokText(
                        text = "مدیریت اعضا و مشارکت‌کنندگان",
                        style = MaterialTheme.typography.titleMedium,
                        color = MokDeepNavy,
                        fontWeight = FontWeight.Bold
                    )
                    MokText(
                        text = "کلوب‌ها: ${directory.summary.totalClubMemberships} | خانه‌ها: ${directory.summary.totalHouseMemberships} | رویدادها: ${directory.summary.noWinnerContestApps + directory.summary.panjerehApps} | BTMO تأییدشده: ${directory.summary.btmoApproved}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                OutlinedButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("admin_members_directory_refresh_btn"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "به‌روزرسانی فهرست", modifier = Modifier.size(18.dp))
                }
            }
        }

        // Category tabs (الف/ب/ج/د)
        TabRow(
            selectedTabIndex = activeTab,
            containerColor = WarmWhite,
            contentColor = MokDeepNavy
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    modifier = Modifier.testTag("admin_members_tab_$idx"),
                    text = {
                        MokText(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        if (directory.isLoading && !directory.loaded) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(color = MokDeepNavy, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                MokText("در حال بارگذاری اطلاعات اعضا و مشارکت‌کنندگان...", color = TextSecondary)
            }
        } else if (directory.errorMessage.isNotBlank() && !directory.loaded) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = StageBurgundy.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, StageBurgundy.copy(alpha = 0.3f))
            ) {
                MokText(
                    text = directory.errorMessage,
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = StageBurgundy
                )
            }
        } else {
            when (activeTab) {
                // الف) اعضای کلوب‌ها (۶ کلوب مجزا)
                0 -> {
                    val activeGroup = directory.clubs.firstOrNull { it.id == selectedClubId } ?: directory.clubs.firstOrNull()
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(directory.clubs, key = { it.id }) { club ->
                            FilterChip(
                                selected = activeGroup?.id == club.id,
                                onClick = { selectedClubId = club.id },
                                modifier = Modifier.height(48.dp),
                                label = { MokText("${club.titleFa} (${club.totalMembers})") }
                            )
                        }
                    }
                    if (activeGroup == null || activeGroup.members.isEmpty()) {
                        EmptyDirectoryCard("هنوز عضوی در ${activeGroup?.titleFa ?: "این کلوب"} ثبت نشده است.")
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            activeGroup.members.forEach { member ->
                                DirectoryMemberCard(
                                    member = member,
                                    onClick = { onOpenMemberDossier(member.userId) }
                                )
                            }
                        }
                    }
                }
                // ب) اعضای خانه‌های موسیقی (۹ خانه مجزا)
                1 -> {
                    val activeGroup = directory.houses.firstOrNull { it.id == selectedHouseId } ?: directory.houses.firstOrNull()
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(directory.houses, key = { it.id }) { house ->
                            FilterChip(
                                selected = activeGroup?.id == house.id,
                                onClick = { selectedHouseId = house.id },
                                modifier = Modifier.height(48.dp),
                                label = { MokText("${house.titleFa} (${house.totalMembers})") }
                            )
                        }
                    }
                    if (activeGroup == null || activeGroup.members.isEmpty()) {
                        EmptyDirectoryCard("هنوز عضوی در ${activeGroup?.titleFa ?: "این خانه موسیقی"} ثبت نشده است.")
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            activeGroup.members.forEach { member ->
                                DirectoryMemberCard(
                                    member = member,
                                    onClick = { onOpenMemberDossier(member.userId) }
                                )
                            }
                        }
                    }
                }
                // ج) درخواست‌های اجراکنندگی رویدادها (مجزا از عضویت کلوب‌ها/خانه‌ها)
                2 -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = eventFilter == 0,
                            onClick = { eventFilter = 0 },
                            modifier = Modifier.height(48.dp),
                            label = { MokText("مسابقه بی‌برنده (${directory.noWinnerContestApps.size})") }
                        )
                        FilterChip(
                            selected = eventFilter == 1,
                            onClick = { eventFilter = 1 },
                            modifier = Modifier.height(48.dp),
                            label = { MokText("رویداد پنجره (${directory.panjerehApps.size})") }
                        )
                    }
                    val list = if (eventFilter == 0) directory.noWinnerContestApps else directory.panjerehApps
                    if (list.isEmpty()) {
                        EmptyDirectoryCard("درخواست اجراکنندگی برای این رویداد ثبت نشده است.")
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            list.forEach { app ->
                                DirectoryPerformerCard(
                                    app = app,
                                    onClick = { onOpenMemberDossier(app.userId) }
                                )
                            }
                        }
                    }
                }
                // د) اعضای BTMO بر اساس وضعیت
                3 -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = btmoFilter == 0,
                                onClick = { btmoFilter = 0 },
                                modifier = Modifier.height(48.dp),
                                label = { MokText("تأییدشده (${directory.btmoApproved.size})") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = btmoFilter == 1,
                                onClick = { btmoFilter = 1 },
                                modifier = Modifier.height(48.dp),
                                label = { MokText("در انتظار (${directory.btmoPending.size})") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = btmoFilter == 2,
                                onClick = { btmoFilter = 2 },
                                modifier = Modifier.height(48.dp),
                                label = { MokText("ردشده (${directory.btmoRejected.size})") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = btmoFilter == 3,
                                onClick = { btmoFilter = 3 },
                                modifier = Modifier.height(48.dp),
                                label = { MokText("تعلیق‌شده (${directory.btmoSuspended.size})") }
                            )
                        }
                    }
                    val list = when (btmoFilter) {
                        0 -> directory.btmoApproved
                        1 -> directory.btmoPending
                        2 -> directory.btmoRejected
                        else -> directory.btmoSuspended
                    }
                    if (list.isEmpty()) {
                        EmptyDirectoryCard("عضوی با این وضعیت BTMO یافت نشد.")
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            list.forEach { row ->
                                DirectoryBtmoCard(
                                    row = row,
                                    onClick = { onOpenMemberDossier(row.userId) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Member Detail Dossier Dialog (all 8 required items)
    if (dossierLoading || selectedDossier != null) {
        AlertDialog(
            onDismissRequest = onDismissDossier,
            containerColor = WarmWhite,
            title = {
                MokText(
                    text = selectedDossier?.fullName?.ifBlank { "پرونده عضو" } ?: "در حال بارگذاری پرونده...",
                    style = MaterialTheme.typography.titleMedium,
                    color = MokDeepNavy
                )
            },
            text = {
                if (dossierLoading && selectedDossier == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = MokDeepNavy, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        MokText("در حال دریافت اطلاعات کامل عضو...", color = TextSecondary)
                    }
                } else if (selectedDossier != null) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp)
                            .testTag("admin_member_dossier_dialog"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            MokText("۱) اطلاعات اصلی پروفایل MOK", style = MaterialTheme.typography.labelLarge, color = MokDeepNavy)
                            MokText("نام: ${selectedDossier.fullName.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            MokText("شماره تماس: ${selectedDossier.phone.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            MokText("شهر: ${selectedDossier.city.ifBlank { "—" }} | ساز/تخصص: ${selectedDossier.primaryInstrument.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        item { HorizontalDivider() }
                        item {
                            val stColor = btmoStatusColor(selectedDossier.btmoStatus)
                            MokText("۲ و ۳) وضعیت عضویت BTMO و تاریخ تأیید", style = MaterialTheme.typography.labelLarge, color = MokDeepNavy)
                            MokText("وضعیت: ${btmoStatusLabelFa(selectedDossier.btmoStatus)} (${selectedDossier.btmoRole.ifBlank { "—" }})", style = MaterialTheme.typography.bodySmall, color = stColor)
                            MokText("کد عضویت: ${selectedDossier.btmoMembershipId.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            MokText("تاریخ تأیید: ${formatEpochShort(selectedDossier.btmoApprovedAtMs)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            if (selectedDossier.btmoRejectionReason.isNotBlank()) {
                                MokText("دلیل رد: ${selectedDossier.btmoRejectionReason}", style = MaterialTheme.typography.bodySmall, color = StageBurgundy)
                            }
                            if (selectedDossier.btmoDeactivationReason.isNotBlank()) {
                                MokText("دلیل تعلیق: ${selectedDossier.btmoDeactivationReason}", style = MaterialTheme.typography.bodySmall, color = StageBurgundy)
                            }
                        }
                        item { HorizontalDivider() }
                        item {
                            MokText("۴) کلوب‌های عضو (${selectedDossier.joinedClubs.size})", style = MaterialTheme.typography.labelLarge, color = MokDeepNavy)
                            if (selectedDossier.joinedClubs.isEmpty()) {
                                MokText("عضو هیچ کلوبی نشده است.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            } else {
                                selectedDossier.joinedClubs.forEach { m ->
                                    MokText("• ${m.sectionTitle} — ${m.status}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                            }
                        }
                        item { HorizontalDivider() }
                        item {
                            MokText("۵) خانه‌های موسیقی عضو (${selectedDossier.joinedHouses.size})", style = MaterialTheme.typography.labelLarge, color = MokDeepNavy)
                            if (selectedDossier.joinedHouses.isEmpty()) {
                                MokText("عضو هیچ خانه موسیقی نشده است.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            } else {
                                selectedDossier.joinedHouses.forEach { m ->
                                    MokText("• ${m.sectionTitle} — ${m.status}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                            }
                        }
                        item { HorizontalDivider() }
                        item {
                            MokText("۶ و ۷) درخواست‌های اجراکنندگی و وضعیت هرکدام (${selectedDossier.performerApplications.size})", style = MaterialTheme.typography.labelLarge, color = MokDeepNavy)
                            if (selectedDossier.performerApplications.isEmpty()) {
                                MokText("درخواست اجراکنندگی ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            } else {
                                selectedDossier.performerApplications.forEach { app ->
                                    MokText(
                                        "• ${app.eventTitleFa}: ${app.performanceTitle.ifBlank { app.instrumentOrSkill.ifBlank { app.id } }} — ${app.statusLabelFa}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                        item { HorizontalDivider() }
                        item {
                            MokText("۸) سابقه تغییرات و رویدادها (${selectedDossier.auditHistory.size})", style = MaterialTheme.typography.labelLarge, color = MokDeepNavy)
                            if (selectedDossier.auditHistory.isEmpty()) {
                                MokText("سابقه‌ای ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            } else {
                                selectedDossier.auditHistory.take(15).forEach { aud ->
                                    MokText(
                                        "• [${aud.category}] ${aud.action} (${aud.statusSummary}) — ${formatEpochShort(aud.timestampMs)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    if (aud.note.isNotBlank()) {
                                        MokText("  ${aud.note}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissDossier, modifier = Modifier.height(48.dp)) {
                    MokText("بستن", color = MokDeepNavy)
                }
            }
        )
    }
}

@Composable
private fun EmptyDirectoryCard(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, MokDeepNavy.copy(alpha = 0.12f))
    ) {
        MokText(
            text = message,
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun DirectoryMemberCard(member: DirectoryMemberEntry, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("directory_member_${member.userId}"),
        shape = RoundedCornerShape(14.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, MokDeepNavy.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.Person, contentDescription = null, tint = MokDeepNavy, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MokText(member.fullName.ifBlank { member.userId }, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                MokText(
                    text = listOf(member.phone, member.city, member.primaryInstrument).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "بدون جزئیات" },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            MokText(
                text = "BTMO: ${btmoStatusLabelFa(member.btmoStatus)}",
                style = MaterialTheme.typography.labelSmall,
                color = btmoStatusColor(member.btmoStatus)
            )
        }
    }
}

@Composable
private fun DirectoryPerformerCard(app: DirectoryPerformerAppRow, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("directory_perf_${app.id}"),
        shape = RoundedCornerShape(14.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.Star, contentDescription = null, tint = DeepGold, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MokText(app.fullName.ifBlank { app.userId }, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                MokText(
                    text = "${app.performanceTitle.ifBlank { app.instrumentOrSkill.ifBlank { app.eventTitleFa } }} • ${app.statusLabelFa}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            MokText(
                text = btmoStatusLabelFa(app.btmoStatus),
                style = MaterialTheme.typography.labelSmall,
                color = btmoStatusColor(app.btmoStatus)
            )
        }
    }
}

@Composable
private fun DirectoryBtmoCard(row: DirectoryBtmoMemberRow, onClick: () -> Unit) {
    val accent = btmoStatusColor(row.btmoStatus)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("directory_btmo_${row.userId}"),
        shape = RoundedCornerShape(14.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = when (row.btmoStatus) {
                    "APPROVED" -> Icons.Default.CheckCircle
                    "PENDING" -> Icons.Default.VerifiedUser
                    "REJECTED", "SUSPENDED" -> Icons.Default.MusicNote
                    else -> Icons.Default.Groups
                },
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MokText(row.fullName.ifBlank { row.userId }, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                MokText(
                    text = "کلوب‌ها: ${row.joinedClubsCount} | خانه‌ها: ${row.joinedHousesCount} | رویدادها: ${row.performerApplicationsCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            MokText(
                text = btmoStatusLabelFa(row.btmoStatus),
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }
    }
}
