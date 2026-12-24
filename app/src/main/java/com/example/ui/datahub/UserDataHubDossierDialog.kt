package com.example.ui.datahub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.UserDataHubDossier
import com.example.data.model.UserDataHubDossierRecord
import com.example.data.model.userDataHubStatusLabelFa
import com.example.ui.cms.MokCmsTextRole
import com.example.ui.cms.MokText
import com.example.ui.cms.ProvideMokScreenScope
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar

private val HubMutedText = Color(0xFF9FB0C7)

/**
 * Full-screen RTL dossier dialog showing all 12 MOK sections aggregated
 * strictly under persistent userId. Zero financial or payment data.
 * All user-facing labels are routed through the global Live Text CMS (`MokText`).
 */
@Composable
fun UserDataHubDossierDialog(
    dossier: UserDataHubDossier?,
    isLoading: Boolean,
    errorMessage: String?,
    isExporting: Boolean,
    onExportXlsx: (userId: String) -> Unit,
    onExportPdf: (userId: String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ProvideMokScreenScope("user_data_hub") {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth(0.96f)
                        .fillMaxHeight(0.92f)
                        .testTag("user_data_hub_dossier_dialog"),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF0A1628),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MokDeepNavy)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(22.dp))
                                Column {
                                    val headerTitle = dossier?.summary?.fullName?.ifBlank { dossier.summary.userId }
                                    if (headerTitle != null) {
                                        MokText(
                                            text = headerTitle,
                                            color = WarmWhite,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            cmsEditable = false
                                        )
                                    } else {
                                        MokText(
                                            text = "پرونده جامع کاربر",
                                            color = WarmWhite,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            cmsRole = MokCmsTextRole.TITLE
                                        )
                                    }
                                    MokText(
                                        text = "بدون اطلاعات مالی • مبتنی بر شناسه پایدار کاربر",
                                        color = HubMutedText,
                                        fontSize = 11.sp,
                                        cmsRole = MokCmsTextRole.SUBTITLE
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("dossier_close_button")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "بستن پرونده", tint = WarmWhite)
                            }
                        }

                        if (dossier != null && !isLoading) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF10203A))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onExportXlsx(dossier.summary.userId) },
                                    enabled = !isExporting,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GoldAccent,
                                        contentColor = Color(0xFF0A1628)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dossier_export_xlsx_btn")
                                ) {
                                    Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    MokText(
                                        text = "اکسل (XLSX)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        cmsRole = MokCmsTextRole.BUTTON_LABEL
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onExportPdf(dossier.summary.userId) },
                                    enabled = !isExporting,
                                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldAccent),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dossier_export_pdf_btn")
                                ) {
                                    Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    MokText(
                                        text = "گزارش PDF",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        cmsRole = MokCmsTextRole.BUTTON_LABEL
                                    )
                                }
                            }
                        }

                        when {
                            isLoading -> {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = GoldAccent)
                                }
                            }
                            !errorMessage.isNullOrBlank() -> {
                                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                    MokText(errorMessage, color = Color(0xFFFF8A80), fontSize = 13.sp)
                                }
                            }
                            dossier != null -> {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    item {
                                        val s = dossier.summary
                                        DossierSectionCard(title = "۱. خلاصه حساب کاربری") {
                                            DossierKvRow("شناسه کاربر", s.userId)
                                            DossierKvRow("نام کاربری", s.username.ifBlank { "—" })
                                            DossierKvRow("شماره تماس", s.phone.ifBlank { "—" })
                                            DossierKvRow("شهر / ساز اصلی", "${s.city.ifBlank { "—" }} • ${s.primaryInstrument.ifBlank { "—" }}")
                                            DossierKvRow("سطح حساب", "${s.roleLabel} (${userDataHubStatusLabelFa(s.accountStatus)})")
                                            DossierKvRow("تکمیل پروفایل", "${s.profileCompletionPercent}٪")
                                            DossierKvRow(
                                                "تاریخ ثبت‌نام",
                                                s.createdAt.takeIf { it.isNotBlank() }?.let { JalaliCalendar.formatIsoDateTimeJalali(it, it.take(10)) } ?: "—"
                                            )
                                            DossierKvRow(
                                                "آخرین فعالیت",
                                                s.lastActiveAt.takeIf { it.isNotBlank() }?.let { JalaliCalendar.formatIsoDateTimeJalali(it, it.take(10)) } ?: "—"
                                            )
                                        }
                                    }

                                    item {
                                        DossierSectionCard(
                                            title = "۲. اون با من",
                                            countBadge = "${dossier.onBaManParticipations.size + dossier.onBaManCityNeeds.size}"
                                        ) {
                                            DossierRecordsBlock(dossier.onBaManParticipations, "مشارکتی در اون با من ثبت نشده است.")
                                            if (dossier.onBaManCityNeeds.isNotEmpty()) {
                                                Spacer(Modifier.height(6.dp))
                                                DossierRecordsBlock(dossier.onBaManCityNeeds, "")
                                            }
                                        }
                                    }

                                    item {
                                        DossierSectionCard(
                                            title = "۳. اشتراک‌ها (بدون اطلاعات مالی)",
                                            countBadge = "${dossier.subscriptions.size}"
                                        ) {
                                            if (dossier.subscriptions.isEmpty()) {
                                                MokText(
                                                    text = "اشتراکی برای این کاربر ثبت نشده است.",
                                                    color = HubMutedText,
                                                    fontSize = 12.sp
                                                )
                                            } else {
                                                dossier.subscriptions.forEach { sub ->
                                                    DossierRecordRow(
                                                        title = sub.title,
                                                        status = userDataHubStatusLabelFa(sub.status),
                                                        detail = "پایان: ${sub.endAt.ifBlank { "—" }} • تمدیدها: ${sub.renewalCount}"
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    item {
                                        DossierSectionCard(title = "۴. اطلس موسیقی") {
                                            DossierKvRow("شهر", dossier.atlasCity.ifBlank { "—" })
                                            DossierKvRow("ساز اصلی", dossier.atlasInstrument.ifBlank { "—" })
                                            DossierKvRow("پرچم‌های محدودیت", dossier.atlasRestrictedCount.toString())
                                        }
                                    }

                                    item {
                                        DossierSectionCard(
                                            title = "۵. فرشتگان طلایی",
                                            countBadge = userDataHubStatusLabelFa(dossier.goldenAngelsStatus)
                                        ) {
                                            DossierRecordsBlock(dossier.goldenAngelsRecords, "رکوردی در فرشتگان طلایی ثبت نشده است.")
                                        }
                                    }

                                    item {
                                        DossierSectionCard(title = "۶. سفیران", countBadge = "${dossier.ambassadors.size}") {
                                            DossierRecordsBlock(dossier.ambassadors, "درخواستی در بخش سفیران ثبت نشده است.")
                                        }
                                    }

                                    item {
                                        DossierSectionCard(title = "۷. تشکل‌ها", countBadge = "${dossier.organizations.size}") {
                                            DossierRecordsBlock(dossier.organizations, "عضویتی در تشکل‌ها ثبت نشده است.")
                                        }
                                    }

                                    item {
                                        DossierSectionCard(title = "۸. گروه‌نوازی", countBadge = "${dossier.ensemble.size}") {
                                            DossierRecordsBlock(dossier.ensemble, "فعالیت گروه‌نوازی ثبت نشده است.")
                                        }
                                    }

                                    item {
                                        DossierSectionCard(title = "۹. باشگاه‌ها و خانه‌ها", countBadge = "${dossier.clubs.size}") {
                                            DossierRecordsBlock(dossier.clubs, "عضویتی در باشگاه‌ها یا خانه‌ها ثبت نشده است.")
                                        }
                                    }

                                    item {
                                        DossierSectionCard(title = "۱۰. رویدادها", countBadge = "${dossier.events.size}") {
                                            DossierRecordsBlock(dossier.events, "مشارکتی در رویدادها ثبت نشده است.")
                                        }
                                    }

                                    item {
                                        DossierSectionCard(title = "۱۱. تالارها و روم‌ها / گفتگو") {
                                            DossierKvRow("تالارهای دنبال‌شده", dossier.followedHallsCount.toString())
                                            DossierKvRow("ورود مهمان به تالار", dossier.guestHallsCount.toString())
                                            DossierKvRow("دیدگاه‌ها در تالارها", dossier.hallCommentsCount.toString())
                                            DossierKvRow("بازدید روم صوتی", dossier.audioRoomVisits.toString())
                                            DossierKvRow("بازدید ویدیوی زنده", dossier.liveVideoVisits.toString())
                                            DossierKvRow("تعداد پیام گفتگو", dossier.chatMessagesCount.toString())
                                        }
                                    }

                                    item {
                                        DossierSectionCard(
                                            title = "۱۲. درخواست‌ها، تیکت‌ها و پیشنهادها",
                                            countBadge = "${dossier.requests.size + dossier.tickets.size + dossier.suggestions.size}"
                                        ) {
                                            DossierRecordsBlock(
                                                dossier.requests + dossier.tickets + dossier.suggestions,
                                                "تیکت یا درخواستی ثبت نشده است."
                                            )
                                        }
                                    }
                                    item { Spacer(Modifier.height(16.dp)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DossierSectionCard(
    title: String,
    countBadge: String = "",
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF101F36),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    text = title,
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    cmsRole = MokCmsTextRole.TITLE,
                    modifier = Modifier.weight(1f)
                )
                if (countBadge.isNotBlank()) {
                    MokText(
                        text = countBadge,
                        color = HubMutedText,
                        fontSize = 11.sp,
                        cmsEditable = false
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun DossierKvRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        MokText(label, color = HubMutedText, fontSize = 12.sp)
        MokText(value, color = WarmWhite, fontSize = 12.sp, fontWeight = FontWeight.Medium, cmsEditable = false)
    }
}

@Composable
private fun DossierRecordsBlock(
    records: List<UserDataHubDossierRecord>,
    emptyText: String
) {
    if (records.isEmpty()) {
        if (emptyText.isNotBlank()) {
            MokText(emptyText, color = HubMutedText, fontSize = 12.sp)
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        records.forEach { rec ->
            DossierRecordRow(
                title = rec.title,
                status = userDataHubStatusLabelFa(rec.status),
                detail = rec.detail
            )
        }
    }
}

@Composable
private fun DossierRecordRow(
    title: String,
    status: String,
    detail: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = Color.White.copy(alpha = 0.04f)
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    text = title,
                    color = WarmWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    cmsEditable = false,
                    modifier = Modifier.weight(1f)
                )
                if (status.isNotBlank() && status != "ندارد") {
                    MokText(
                        text = status,
                        color = GoldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        cmsEditable = false
                    )
                }
            }
            if (detail.isNotBlank()) {
                MokText(
                    text = detail,
                    color = HubMutedText,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    cmsEditable = false
                )
            }
        }
    }
}
