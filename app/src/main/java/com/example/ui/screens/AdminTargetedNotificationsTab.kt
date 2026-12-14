package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppNotification
import com.example.data.model.CrmFacets
import com.example.data.model.CrmMemberRecord
import com.example.data.model.NotificationAudiencePreview
import com.example.data.model.NotificationDeliveryLog
import com.example.data.model.OrganizationItem
import com.example.notifications.MokPushNotificationManager
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar

data class TargetedAudiencePayload(
    val audienceMode: String = "ALL",
    val targetUserId: String = "",
    val targetUserIds: List<String> = emptyList(),
    val targetRole: String = "",
    val targetOrganizationId: String = "",
    val targetSectionType: String = "",
    val targetSectionId: String = "",
    val targetMembershipStatus: String = "",
    val targetSubscriptionStatus: String = "",
    val expiringWithinDays: Int = 7,
    val targetSummary: String = ""
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TargetedNotificationAudienceSelector(
    audienceMode: String,
    onAudienceModeChange: (String) -> Unit,
    targetRole: String,
    onTargetRoleChange: (String) -> Unit,
    targetOrgId: String,
    onTargetOrgIdChange: (String) -> Unit,
    targetUserId: String,
    onTargetUserIdChange: (String) -> Unit,
    targetSectionType: String,
    onTargetSectionTypeChange: (String) -> Unit,
    targetSectionId: String,
    onTargetSectionIdChange: (String) -> Unit,
    targetMembershipStatus: String,
    onTargetMembershipStatusChange: (String) -> Unit,
    targetSubscriptionStatus: String,
    onTargetSubscriptionStatusChange: (String) -> Unit,
    expiringWithinDays: Int,
    onExpiringWithinDaysChange: (Int) -> Unit,
    selectedUsers: List<CrmMemberRecord>,
    onRemoveSelectedUser: (String) -> Unit,
    onClearSelectedUsers: () -> Unit,
    organizations: List<OrganizationItem>,
    crmFacets: CrmFacets,
    audiencePreview: NotificationAudiencePreview?,
    onRequestAudiencePreview: () -> Unit
) {
    val audienceModes = listOf(
        "ALL" to "همه کاربران",
        "SECTION" to "کلوب/خانه/تشکل",
        "ORG" to "تشکل خاص",
        "MEMBERSHIP" to "وضعیت عضویت",
        "SUBSCRIPTION" to "وضعیت اشتراک",
        "ROLE" to "نقش خاص",
        "USER" to "کاربر خاص",
        "SELECTED_USERS" to "منتخبین CRM (${selectedUsers.size})",
        "CUSTOM" to "فیلتر ترکیبی"
    )
    val rolesList = listOf(
        "USER" to "عضو عادی",
        "STUDENT" to "هنرجو",
        "AMBASSADOR" to "سفیر",
        "ORG_MANAGER" to "مدیر تشکل",
        "ADMIN" to "مدیران"
    )
    val sectionTypeChoices = listOf(
        "" to "همه بخش‌ها",
        "ORGANIZATION" to "تشکل‌ها",
        "HOUSE" to "خانه‌ها",
        "CLUB" to "کلوب‌ها/باشگاه‌ها",
        "HALL" to "تالارها",
        "SMART_MEMBERSHIP" to "عضویت هوشمند"
    )
    var showSectionMenu by remember { mutableStateOf(false) }

    val sectionOptions = remember(targetSectionType, crmFacets, organizations) {
        when (targetSectionType.uppercase()) {
            "ORGANIZATION" -> crmFacets.organizations.ifEmpty {
                organizations.map { com.example.data.model.CrmFacetOption(it.id, it.name) }
            }
            "HOUSE" -> crmFacets.houses
            "CLUB" -> crmFacets.clubs
            "HALL" -> crmFacets.halls
            else -> crmFacets.organizations + crmFacets.houses + crmFacets.clubs + crmFacets.halls
        }
    }
    val selectedSectionTitle = sectionOptions.firstOrNull { it.id == targetSectionId }?.title ?: "همه مقصدهای این دسته"

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("جامعه هدف (مخاطبان):", style = MaterialTheme.typography.labelMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            audienceModes.forEach { (key, label) ->
                FilterChip(
                    selected = audienceMode == key,
                    onClick = { onAudienceModeChange(key) },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("admin_notif_audience_$key")
                )
            }
        }

        if (audienceMode == "ROLE" || audienceMode == "CUSTOM") {
            Text("نقش کاربری:", style = MaterialTheme.typography.labelSmall, color = DeepGold, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                rolesList.forEach { (rk, rl) ->
                    FilterChip(
                        selected = targetRole == rk,
                        onClick = { onTargetRoleChange(if (targetRole == rk && audienceMode == "CUSTOM") "" else rk) },
                        label = { Text(rl, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        if (audienceMode == "ORG") {
            if (organizations.isEmpty()) {
                Text("تشکلی برای انتخاب ثبت نشده است.", style = MaterialTheme.typography.labelSmall, color = DeepGold)
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    organizations.take(10).forEach { org ->
                        FilterChip(
                            selected = targetOrgId == org.id,
                            onClick = { onTargetOrgIdChange(org.id) },
                            label = { Text(org.shortTitle.ifBlank { org.name }, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        if (audienceMode == "SECTION" || audienceMode == "CUSTOM") {
            Text("دسته و جامعه مقصد:", style = MaterialTheme.typography.labelSmall, color = DeepGold, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                sectionTypeChoices.forEach { (stKey, stLbl) ->
                    FilterChip(
                        selected = targetSectionType == stKey,
                        onClick = {
                            onTargetSectionTypeChange(stKey)
                            onTargetSectionIdChange("")
                        },
                        label = { Text(stLbl, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("admin_notif_sec_type_${stKey.ifBlank { "ALL" }}")
                    )
                }
            }
            if (sectionOptions.isNotEmpty()) {
                Box {
                    OutlinedButton(
                        onClick = { showSectionMenu = true },
                        border = BorderStroke(1.dp, GoldAccent),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_notif_sec_dropdown")
                    ) {
                        Text("مقصد انتخابی: $selectedSectionTitle", color = DarkBrown, style = MaterialTheme.typography.labelSmall)
                    }
                    DropdownMenu(expanded = showSectionMenu, onDismissRequest = { showSectionMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("همه مقصدهای این دسته") },
                            onClick = {
                                showSectionMenu = false
                                onTargetSectionIdChange("")
                            }
                        )
                        sectionOptions.distinctBy { it.id }.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(opt.title) },
                                onClick = {
                                    showSectionMenu = false
                                    onTargetSectionIdChange(opt.id)
                                }
                            )
                        }
                    }
                }
            }
        }

        if (audienceMode == "MEMBERSHIP" || audienceMode == "CUSTOM") {
            Text("وضعیت عضویت مخاطبان:", style = MaterialTheme.typography.labelSmall, color = DeepGold, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    "ACTIVE" to "عضو فعال",
                    "PENDING" to "در انتظار تأیید",
                    "SUSPENDED" to "عضویت معلق",
                    "REJECTED" to "ردشده"
                ).forEach { (st, lbl) ->
                    FilterChip(
                        selected = targetMembershipStatus == st,
                        onClick = {
                            onTargetMembershipStatusChange(if (targetMembershipStatus == st && audienceMode == "CUSTOM") "" else st)
                        },
                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("admin_notif_mem_status_$st")
                    )
                }
            }
        }

        if (audienceMode == "SUBSCRIPTION" || audienceMode == "CUSTOM") {
            Text("وضعیت اشتراک مخاطبان:", style = MaterialTheme.typography.labelSmall, color = DeepGold, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    "ACTIVE" to "اشتراک فعال",
                    "EXPIRING_SOON" to "رو به اتمام",
                    "EXPIRED" to "منقضی‌شده",
                    "NONE" to "بدون اشتراک"
                ).forEach { (st, lbl) ->
                    FilterChip(
                        selected = targetSubscriptionStatus == st,
                        onClick = {
                            onTargetSubscriptionStatusChange(if (targetSubscriptionStatus == st && audienceMode == "CUSTOM") "" else st)
                        },
                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("admin_notif_sub_status_$st")
                    )
                }
            }
            if (targetSubscriptionStatus == "EXPIRING_SOON") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(3, 7, 14, 30).forEach { d ->
                        FilterChip(
                            selected = expiringWithinDays == d,
                            onClick = { onExpiringWithinDaysChange(d) },
                            label = { Text("تا ${JalaliCalendar.toPersianDigits(d.toString())} روز آینده", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        if (audienceMode == "USER") {
            OutlinedTextField(
                value = targetUserId,
                onValueChange = onTargetUserIdChange,
                label = { Text("شناسه یا شماره کاربر هدف") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (audienceMode == "SELECTED_USERS" || (selectedUsers.isNotEmpty() && audienceMode == "CUSTOM")) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CreamBg,
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().testTag("admin_notif_selected_users_box")
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "کاربران منتخب از CRM (${JalaliCalendar.toPersianDigits(selectedUsers.size.toString())})",
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        if (selectedUsers.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onClearSelectedUsers,
                                border = BorderStroke(1.dp, ErrorRed),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("پاک‌کردن", color = ErrorRed, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                    if (selectedUsers.isEmpty()) {
                        Text(
                            text = "از تب «مدیریت اعضا و کاربران» یک یا چند عضو را انتخاب و گزینه «ارسال اعلان هدفمند» را بزنید.",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepGold
                        )
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            selectedUsers.forEach { u ->
                                InputChip(
                                    selected = true,
                                    onClick = { onRemoveSelectedUser(u.userId) },
                                    label = { Text(u.fullName, style = MaterialTheme.typography.labelSmall) },
                                    trailingIcon = {
                                        Icon(Icons.Default.Close, contentDescription = "حذف ${u.fullName}", modifier = Modifier.size(14.dp))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Audience Preview Row
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MokDeepNavy.copy(alpha = 0.06f),
            border = BorderStroke(1.dp, ClassicalNavy.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (audiencePreview == null) {
                            "پیش‌نمایش دقیق تعداد گیرندگان هدف را استعلام بگیرید"
                        } else {
                            "گیرندگان منطبق: ${JalaliCalendar.toPersianDigits(audiencePreview.matchedCount.toString())} عضو • دستگاه آماده پوش: ${JalaliCalendar.toPersianDigits(audiencePreview.pushReadyTokensCount.toString())}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ClassicalNavy,
                        fontWeight = FontWeight.Bold
                    )
                    if (audiencePreview != null && audiencePreview.sampleRecipients.isNotEmpty()) {
                        Text(
                            text = "نمونه: ${audiencePreview.sampleRecipients.take(4).joinToString("، ") { it.fullName }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = onRequestAudiencePreview,
                    border = BorderStroke(1.dp, ClassicalNavy),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ClassicalNavy),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_notif_preview_audience_btn")
                ) {
                    Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("محاسبه مخاطبان", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

fun LazyListScope.adminNotificationDeliveryHistorySection(
    notifications: List<AppNotification>,
    deliveryLogs: List<NotificationDeliveryLog>,
    onRefreshHistory: () -> Unit,
    onSelectEditNotification: (AppNotification) -> Unit,
    canEdit: Boolean
) {
    if (notifications.isEmpty() && deliveryLogs.isEmpty()) return

    item(key = "admin_notif_delivery_header") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "تاریخچه و وضعیت تحویل اعلان‌های هدفمند (${JalaliCalendar.toPersianDigits(maxOf(notifications.size, deliveryLogs.size).toString())})",
                    style = MaterialTheme.typography.titleMedium,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "تضمین ایزوله‌سازی مخاطبان هدف و ثبت وضعیت ارسال پوش نوتیفیکیشن",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepGold
                )
            }
            IconButton(
                onClick = onRefreshHistory,
                modifier = Modifier.size(48.dp).testTag("admin_notif_history_refresh_btn")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "بروزرسانی تاریخچه اعلان‌ها", tint = DarkBrown)
            }
        }
    }

    if (deliveryLogs.isNotEmpty()) {
        item(key = "admin_notif_delivery_table_card") {
            BetmoLuxuryGlassCard(
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("admin_notif_delivery_table")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier
                            .background(MokDeepNavy)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("عنوان اعلان", style = MaterialTheme.typography.labelSmall, color = GoldLight, fontWeight = FontWeight.Bold, modifier = Modifier.width(180.dp))
                        Text("جامعه هدف", style = MaterialTheme.typography.labelSmall, color = GoldLight, fontWeight = FontWeight.Bold, modifier = Modifier.width(180.dp))
                        Text("تعداد مخاطب", style = MaterialTheme.typography.labelSmall, color = GoldLight, fontWeight = FontWeight.Bold, modifier = Modifier.width(90.dp))
                        Text("توکن پوش", style = MaterialTheme.typography.labelSmall, color = GoldLight, fontWeight = FontWeight.Bold, modifier = Modifier.width(90.dp))
                        Text("وضعیت ارسال", style = MaterialTheme.typography.labelSmall, color = GoldLight, fontWeight = FontWeight.Bold, modifier = Modifier.width(130.dp))
                        Text("زمان ثبت", style = MaterialTheme.typography.labelSmall, color = GoldLight, fontWeight = FontWeight.Bold, modifier = Modifier.width(140.dp))
                    }
                    deliveryLogs.take(25).forEachIndexed { idx, log ->
                        val bg = if (idx % 2 == 0) WarmWhite else CreamBg
                        val (statusFa, statusColor) = when (log.status.uppercase()) {
                            "SENT", "DELIVERED" -> "ارسال موفق (${log.deliveredCount})" to SuccessGreen
                            "PARTIAL" -> "ارسال جزئی" to FestivalAmber
                            "FAILED" -> "ناموفق" to ErrorRed
                            "DISPATCHED_PULL_READY" -> "آماده دریافت درون‌برنامه" to TraditionalJade
                            else -> log.status to ClassicalNavy
                        }
                        Row(
                            modifier = Modifier
                                .background(bg)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("admin_notif_log_row_${log.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(log.notificationTitle, style = MaterialTheme.typography.labelSmall, color = DarkBrown, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(180.dp))
                            Text(log.targetSummary.ifBlank { log.audienceMode }, style = MaterialTheme.typography.labelSmall, color = ClassicalNavy, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(180.dp))
                            Text(JalaliCalendar.toPersianDigits(log.targetedRecipientsCount.toString()), style = MaterialTheme.typography.labelSmall, color = DarkBrown, modifier = Modifier.width(90.dp))
                            Text(JalaliCalendar.toPersianDigits(log.targetedTokensCount.toString()), style = MaterialTheme.typography.labelSmall, color = DarkBrown, modifier = Modifier.width(90.dp))
                            Box(modifier = Modifier.width(130.dp)) {
                                CrmStatusPill(statusFa, statusColor)
                            }
                            Text(formatCrmDate(log.dispatchedAt), style = MaterialTheme.typography.labelSmall, color = DeepGold, maxLines = 1, modifier = Modifier.width(140.dp))
                        }
                        HorizontalDivider(color = GoldAccent.copy(alpha = 0.2f))
                    }
                }
            }
        }
    }

    notifications.take(20).forEach { n ->
        item(key = "adm_notif_card_${n.id}") {
            val catLabel = MokPushNotificationManager.notificationCategoryPersian(n.category)
            val statusFa = when (n.status.uppercase()) {
                "DRAFT" -> "پیش‌نویس"
                "SCHEDULED" -> "زمان‌بندی‌شده"
                else -> "منتشرشده"
            }
            BetmoLuxuryGlassCard(
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("admin_notif_row_${n.id}")
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(n.title, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                            Text(
                                text = "$catLabel • $statusFa • مخاطب: ${n.targetSummary.ifBlank { n.audienceMode }} • تحویل: ${n.deliveryStatus}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold
                            )
                        }
                        if (canEdit) {
                            IconButton(
                                onClick = { onSelectEditNotification(n) },
                                modifier = Modifier.size(48.dp).testTag("admin_edit_notif_btn_${n.id}")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش اعلان", tint = DarkBrown)
                            }
                        }
                    }
                    Text(n.body, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                    if (n.isAppUpdate && (n.targetVersionName.isNotBlank() || n.targetVersionCode > 0)) {
                        val verSummary = buildString {
                            if (n.targetVersionName.isNotBlank()) append("نسخه ${JalaliCalendar.toPersianDigits(n.targetVersionName)}")
                            if (n.targetVersionCode > 0) {
                                if (isNotEmpty()) append(" ")
                                append("(کد ${JalaliCalendar.toPersianDigits(n.targetVersionCode.toString())})")
                            }
                        }
                        Text("مشخصات نسخه: $verSummary", style = MaterialTheme.typography.labelSmall, color = TraditionalJade, fontWeight = FontWeight.SemiBold)
                    }
                    if (n.scheduledAt.isNotBlank()) {
                        Text("زمان انتشار: ${n.scheduledAt}", style = MaterialTheme.typography.labelSmall, color = ClassicalNavy)
                    }
                }
            }
        }
    }
}
