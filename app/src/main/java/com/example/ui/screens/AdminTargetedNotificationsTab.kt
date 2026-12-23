package com.example.ui.screens

import com.example.ui.cms.MokText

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
import androidx.compose.runtime.remember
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
import com.example.ui.components.AdminEntityActionBar
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.MokDropdownOption
import com.example.ui.components.MokStandardDropdown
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
import com.example.ui.theme.TextPrimary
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

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MokStandardDropdown(
            label = "جامعه هدف (مخاطبان)",
            options = audienceModes.map { (key, label) ->
                MokDropdownOption(
                    value = key,
                    label = label,
                    icon = Icons.Default.Groups,
                    testTag = "admin_notif_audience_$key"
                )
            },
            selectedValue = audienceMode,
            onSelect = onAudienceModeChange,
            testTag = "admin_notif_audience_dropdown"
        )

        if (audienceMode == "ROLE" || audienceMode == "CUSTOM") {
            val roleOptions = buildList {
                if (audienceMode == "CUSTOM") {
                    add(MokDropdownOption(value = "", label = "همه نقش‌ها", testTag = "admin_notif_role_ALL"))
                }
                rolesList.forEach { (rk, rl) ->
                    add(MokDropdownOption(value = rk, label = rl, testTag = "admin_notif_role_$rk"))
                }
            }
            MokStandardDropdown(
                label = "نقش کاربری",
                placeholder = "انتخاب نقش کاربری",
                options = roleOptions,
                selectedValue = targetRole,
                onSelect = onTargetRoleChange,
                testTag = "admin_notif_role_dropdown"
            )
        }

        if (audienceMode == "ORG") {
            if (organizations.isEmpty()) {
                MokText("تشکلی برای انتخاب ثبت نشده است.", style = MaterialTheme.typography.labelSmall, color = DeepGold)
            } else {
                MokStandardDropdown(
                    label = "تشکل هدف",
                    placeholder = "انتخاب تشکل",
                    options = organizations.map { org ->
                        MokDropdownOption(
                            value = org.id,
                            label = org.shortTitle.ifBlank { org.name },
                            testTag = "admin_notif_org_${org.id}"
                        )
                    },
                    selectedValue = targetOrgId,
                    onSelect = onTargetOrgIdChange,
                    testTag = "admin_notif_org_dropdown"
                )
            }
        }

        if (audienceMode == "SECTION" || audienceMode == "CUSTOM") {
            MokStandardDropdown(
                label = "دسته و جامعه مقصد",
                options = sectionTypeChoices.map { (stKey, stLbl) ->
                    MokDropdownOption(
                        value = stKey,
                        label = stLbl,
                        testTag = "admin_notif_sec_type_${stKey.ifBlank { "ALL" }}"
                    )
                },
                selectedValue = targetSectionType,
                onSelect = { stKey ->
                    onTargetSectionTypeChange(stKey)
                    onTargetSectionIdChange("")
                },
                testTag = "admin_notif_sec_type_dropdown"
            )
            if (sectionOptions.isNotEmpty()) {
                val itemOptions = buildList {
                    add(
                        MokDropdownOption(
                            value = "",
                            label = "همه مقصدهای این دسته",
                            testTag = "admin_notif_sec_opt_ALL"
                        )
                    )
                    sectionOptions.distinctBy { it.id }.forEach { opt ->
                        add(
                            MokDropdownOption(
                                value = opt.id,
                                label = opt.title,
                                testTag = "admin_notif_sec_opt_${opt.id}"
                            )
                        )
                    }
                }
                MokStandardDropdown(
                    label = "مقصد انتخابی",
                    options = itemOptions,
                    selectedValue = targetSectionId,
                    onSelect = onTargetSectionIdChange,
                    testTag = "admin_notif_sec_dropdown"
                )
            }
        }

        if (audienceMode == "MEMBERSHIP" || audienceMode == "CUSTOM") {
            val membershipStatusOptions = buildList {
                if (audienceMode == "CUSTOM") {
                    add(MokDropdownOption(value = "", label = "همه وضعیت‌های عضویت", testTag = "admin_notif_mem_status_ALL"))
                }
                listOf(
                    "ACTIVE" to ("عضو فعال" to SuccessGreen),
                    "PENDING" to ("در انتظار تأیید" to FestivalAmber),
                    "SUSPENDED" to ("عضویت معلق" to TraditionalJade),
                    "REJECTED" to ("ردشده" to ErrorRed)
                ).forEach { (st, meta) ->
                    add(
                        MokDropdownOption(
                            value = st,
                            label = meta.first,
                            badgeColor = meta.second,
                            testTag = "admin_notif_mem_status_$st"
                        )
                    )
                }
            }
            MokStandardDropdown(
                label = "وضعیت عضویت مخاطبان",
                placeholder = "انتخاب وضعیت عضویت",
                options = membershipStatusOptions,
                selectedValue = targetMembershipStatus,
                onSelect = onTargetMembershipStatusChange,
                testTag = "admin_notif_mem_status_dropdown"
            )
        }

        if (audienceMode == "USER") {
            OutlinedTextField(
                value = targetUserId,
                onValueChange = onTargetUserIdChange,
                label = { MokText("شناسه یا شماره کاربر هدف") },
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
                        MokText(
                            text = "کاربران منتخب از CRM (${JalaliCalendar.toPersianDigits(selectedUsers.size.toString())})",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        if (selectedUsers.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onClearSelectedUsers,
                                border = BorderStroke(1.dp, ErrorRed),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { MokText("پاک‌کردن", color = ErrorRed, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                    if (selectedUsers.isEmpty()) {
                        MokText(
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
                                    label = { MokText(u.fullName, style = MaterialTheme.typography.labelSmall) },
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
                    MokText(
                        text = if (audiencePreview == null) {
                            "پیش‌نمایش دقیق تعداد گیرندگان هدف را استعلام بگیرید"
                        } else {
                            "گیرندگان منطبق: ${JalaliCalendar.toPersianDigits(audiencePreview.matchedCount.toString())} عضو • دستگاه آماده پوش: ${JalaliCalendar.toPersianDigits(audiencePreview.pushReadyTokensCount.toString())}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ClassicalNavy,
                        fontWeight = FontWeight.Normal
                    )
                    if (audiencePreview != null && audiencePreview.sampleRecipients.isNotEmpty()) {
                        MokText(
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
                    MokText("محاسبه مخاطبان", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Normal)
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
    canEdit: Boolean,
    onViewNotificationDetails: ((AppNotification) -> Unit)? = null,
    onDeleteNotification: ((AppNotification) -> Unit)? = null,
    deletingNotificationIds: Set<String> = emptySet()
) {
    if (notifications.isEmpty() && deliveryLogs.isEmpty()) return

    item(key = "admin_notif_delivery_header") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                MokText(
                    text = "تاریخچه و وضعیت تحویل اعلان‌های هدفمند (${JalaliCalendar.toPersianDigits(maxOf(notifications.size, deliveryLogs.size).toString())})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                MokText(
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
                        MokText("عنوان اعلان", style = MaterialTheme.typography.labelSmall, color = GoldLight, fontWeight = FontWeight.Normal, modifier = Modifier.width(180.dp))
                        MokText("جامعه هدف", style = MaterialTheme.typography.labelSmall, color = GoldLight, fontWeight = FontWeight.Normal, modifier = Modifier.width(180.dp))
                        MokText("تعداد مخاطب", style = MaterialTheme.typography.labelSmall, color = GoldLight, fontWeight = FontWeight.Normal, modifier = Modifier.width(90.dp))
                        MokText("توکن پوش", style = MaterialTheme.typography.labelSmall, color = GoldLight, fontWeight = FontWeight.Normal, modifier = Modifier.width(90.dp))
                        MokText("وضعیت ارسال", style = MaterialTheme.typography.labelSmall, color = GoldLight, fontWeight = FontWeight.Normal, modifier = Modifier.width(130.dp))
                        MokText("زمان ثبت", style = MaterialTheme.typography.labelSmall, color = GoldLight, fontWeight = FontWeight.Normal, modifier = Modifier.width(140.dp))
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
                            MokText(log.notificationTitle, style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(180.dp))
                            MokText(log.targetSummary.ifBlank { log.audienceMode }, style = MaterialTheme.typography.labelSmall, color = ClassicalNavy, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(180.dp))
                            MokText(JalaliCalendar.toPersianDigits(log.targetedRecipientsCount.toString()), style = MaterialTheme.typography.labelSmall, color = TextPrimary, modifier = Modifier.width(90.dp))
                            MokText(JalaliCalendar.toPersianDigits(log.targetedTokensCount.toString()), style = MaterialTheme.typography.labelSmall, color = TextPrimary, modifier = Modifier.width(90.dp))
                            Box(modifier = Modifier.width(130.dp)) {
                                CrmStatusPill(statusFa, statusColor)
                            }
                            MokText(formatCrmDate(log.dispatchedAt), style = MaterialTheme.typography.labelSmall, color = DeepGold, maxLines = 1, modifier = Modifier.width(140.dp))
                        }
                        HorizontalDivider(color = GoldAccent.copy(alpha = 0.2f))
                    }
                }
            }
        }
    }

    notifications.forEach { n ->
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
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Column(Modifier.fillMaxWidth()) {
                        MokText(n.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                        MokText(
                            text = "$catLabel • $statusFa • مخاطب: ${n.targetSummary.ifBlank { n.audienceMode }} • تحویل: ${n.deliveryStatus}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepGold
                        )
                    }
                    MokText(n.body, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    if (n.isAppUpdate && (n.targetVersionName.isNotBlank() || n.targetVersionCode > 0)) {
                        val verSummary = buildString {
                            if (n.targetVersionName.isNotBlank()) append("نسخه ${JalaliCalendar.toPersianDigits(n.targetVersionName)}")
                            if (n.targetVersionCode > 0) {
                                if (isNotEmpty()) append(" ")
                                append("(کد ${JalaliCalendar.toPersianDigits(n.targetVersionCode.toString())})")
                            }
                        }
                        MokText("مشخصات نسخه: $verSummary", style = MaterialTheme.typography.labelSmall, color = TraditionalJade, fontWeight = FontWeight.Normal)
                    }
                    if (n.scheduledAt.isNotBlank()) {
                        MokText("زمان انتشار: ${n.scheduledAt}", style = MaterialTheme.typography.labelSmall, color = ClassicalNavy)
                    }
                    HorizontalDivider(color = GoldAccent.copy(alpha = 0.25f))
                    AdminEntityActionBar(
                        viewTag = "admin_view_notif_btn_${n.id}",
                        editTag = "admin_edit_notif_btn_${n.id}",
                        deleteTag = "admin_delete_notif_btn_${n.id}",
                        deleteLabel = "حذف اعلان",
                        canEdit = canEdit,
                        canDelete = onDeleteNotification != null,
                        isDeleting = n.id in deletingNotificationIds,
                        onView = { onViewNotificationDetails?.invoke(n) ?: onSelectEditNotification(n) },
                        onEdit = { onSelectEditNotification(n) },
                        onDelete = { onDeleteNotification?.invoke(n) }
                    )
                }
            }
        }
    }
}
