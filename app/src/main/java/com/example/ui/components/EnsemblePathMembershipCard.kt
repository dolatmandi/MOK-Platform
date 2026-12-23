package com.example.ui.components

import com.example.ui.cms.MokText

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.BandSelectionPath
import com.example.data.model.PortalAuthSession
import com.example.data.model.UnifiedMembershipCountdown
import com.example.data.model.UnifiedMembershipRecord
import com.example.data.model.UnifiedMembershipUserOverview
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.IdentityValidators
import com.example.util.JalaliCalendar

/**
 * Merged path-introduction and 30-day ensemble membership/renewal card.
 * Keeps status strictly isolated per [BandSelectionPath.pathId] and preserves
 * two independent forms («درخواست عضویت» and «تمدید عضویت») that wait for the
 * real server response before showing success or closing.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MergedEnsemblePathMembershipCard(
    path: BandSelectionPath,
    overview: UnifiedMembershipUserOverview,
    portalSession: PortalAuthSession,
    isBusy: Boolean,
    onRequireAuth: () -> Unit,
    onSubmitEnsembleMembership: (
        requestKind: String,
        firstName: String,
        lastName: String,
        phone: String,
        note: String,
        confirmOverwrite: Boolean,
        onResult: (Result<UnifiedMembershipRecord>) -> Unit
    ) -> Unit,
    onOpenPathIntroRequest: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = bandPaletteFor(path.pillarId)
    val nowMs = if (overview.serverTimeMs > 0L) overview.serverTimeMs else System.currentTimeMillis()

    val pathRecords = remember(overview.records, path.pathId) {
        overview.records.filter { rec ->
            rec.entitlementKey.equals("ENSEMBLE_SUBSCRIPTION", ignoreCase = true) &&
                (rec.ensemblePathId.equals(path.pathId, ignoreCase = true) ||
                    rec.targetRef.equals(path.pathId, ignoreCase = true))
        }
    }
    val activeRecord = remember(pathRecords) {
        pathRecords.firstOrNull { it.status == "ACTIVE" }
            ?: pathRecords.firstOrNull { it.status == "PENDING" }
            ?: pathRecords.firstOrNull { it.status == "EXPIRED" }
            ?: pathRecords.firstOrNull()
    }

    val effectiveStatus = activeRecord?.effectiveUiStatus?.ifBlank { activeRecord.status } ?: "NONE"
    val isActive = activeRecord?.status == "ACTIVE" ||
        effectiveStatus == "ACTIVE" ||
        effectiveStatus == "RENEWAL_PENDING"
    val isRenewalPending = effectiveStatus.equals("RENEWAL_PENDING", ignoreCase = true) ||
        pathRecords.any { it.status == "PENDING" && it.requestKind.equals("RENEWAL", ignoreCase = true) }
    val isInitialPending = pathRecords.any {
        it.status == "PENDING" && !it.requestKind.equals("RENEWAL", ignoreCase = true)
    }
    val isRejected = activeRecord?.status == "REJECTED" && !isActive

    var activeDialogKind by remember(path.pathId) { mutableStateOf<String?>(null) }
    var lastCardSuccessMessage by remember(path.pathId) { mutableStateOf<String?>(null) }

    BetmoLuxuryGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("band_merged_membership_intro_card"),
        shape = RoundedCornerShape(18.dp),
        borderStroke = BorderStroke(1.3.dp, GoldAccent.copy(alpha = 0.7f))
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
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LibraryMusic,
                        contentDescription = "عضویت و تمدید گروه‌نوازی سی‌روزه",
                        tint = palette.inkColor,
                        modifier = Modifier.size(22.dp)
                    )
                    MokText(
                        text = "عضویت و تمدید گروه‌نوازی سی‌روزه",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                }
                Spacer(Modifier.width(8.dp))
                SubscriptionCountdownBadge(
                    status = effectiveStatus,
                    requiresSubscription = true,
                    startAtMs = activeRecord?.startAtMs ?: 0L,
                    endAtMs = activeRecord?.endAtMs ?: 0L,
                    nowMs = nowMs,
                    compact = true,
                    modifier = Modifier.testTag("band_detail_status_badge")
                )
            }

            // Hierarchy chips: Pillar / Category / SubCategory / Age Group
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PathMetaChip(label = "شاخه: ${path.pillarTitle}")
                PathMetaChip(label = "سبک: ${path.categoryTitle}")
                if (!path.subCategoryTitle.isNullOrBlank()) {
                    PathMetaChip(label = "فعالیت: ${path.subCategoryTitle}")
                }
                PathMetaChip(label = "رده سنی: ${path.ageGroup.titleFa}")
            }

            MokText(
                text = "این مسیر زیرشاخه‌ای از لایه ${path.pillarTitle} در شاخه «${path.categoryTitle}»" +
                    (if (!path.subCategoryTitle.isNullOrBlank()) " — بخش «${path.subCategoryTitle}»" else "") +
                    " برای گروه سنی «${path.ageGroup.titleFa}» است. می‌توانید درخواست عضویت اولیه یا تمدید سی‌روزه حضور، تمرین و اجرا را به‌صورت اختصاصی برای همین مسیر ثبت کنید.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )

            if (activeRecord != null && (activeRecord.startAtMs > 0L || activeRecord.endAtMs > 0L)) {
                val snap = UnifiedMembershipCountdown.compute(
                    status = activeRecord.status,
                    requiresSubscription = true,
                    startAtMs = activeRecord.startAtMs,
                    endAtMs = activeRecord.endAtMs,
                    nowMs = nowMs
                )
                LinearProgressIndicator(
                    progress = { snap.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = when {
                        snap.isExpired -> ErrorRed
                        snap.isExpiringSoon -> FestivalAmber
                        else -> TraditionalJade
                    },
                    trackColor = CreamBg
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MokText(
                        text = if (activeRecord.startAtMs > 0L) {
                            "شروع: ${JalaliCalendar.formatEpochJalaliDate(activeRecord.startAtMs)}"
                        } else "شروع: —",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    MokText(
                        text = if (activeRecord.endAtMs > 0L) {
                            "پایان: ${JalaliCalendar.formatEpochJalaliDate(activeRecord.endAtMs)}"
                        } else "پایان: —",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            lastCardSuccessMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SuccessGreen.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("band_detail_submit_success_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "ثبت موفق",
                            tint = SuccessGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        MokText(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (isInitialPending) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FestivalAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MokText(
                        text = "درخواست عضویت شما برای این مسیر ثبت شده و پس از تأیید کارشناس، اشتراک ۳۰ روزه فعال می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else if (isRenewalPending) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FestivalAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MokText(
                        text = "درخواست تمدید ۳۰ روزه این مسیر در صف بررسی کارشناس است؛ تا زمان تأیید، وضعیت فعلی حفظ می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else if (isRejected && activeRecord != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ErrorRed.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MokText(
                        text = if (activeRecord.rejectionReason.isNotBlank()) {
                            "درخواست قبلی این مسیر رد شده است: ${activeRecord.rejectionReason}"
                        } else {
                            "درخواست قبلی شما برای این مسیر تأیید نشد؛ می‌توانید درخواست جدید ثبت کنید."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Two independent actions inside the merged card: Membership & Renewal
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        lastCardSuccessMessage = null
                        if (!portalSession.authenticated) onRequireAuth()
                        else activeDialogKind = "NEW"
                    },
                    enabled = !isBusy && !isInitialPending && !isActive,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LuxuryBlack,
                        contentColor = GoldLight,
                        disabledContainerColor = ParchmentCream,
                        disabledContentColor = TextSecondary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("band_detail_membership_request_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = "درخواست عضویت",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    MokText(
                        text = "درخواست عضویت",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = {
                        lastCardSuccessMessage = null
                        if (!portalSession.authenticated) onRequireAuth()
                        else activeDialogKind = "RENEWAL"
                    },
                    enabled = !isBusy && !isRenewalPending && !isInitialPending,
                    border = BorderStroke(
                        1.2.dp,
                        if (!isRenewalPending && !isInitialPending) TraditionalJade else GoldHairline
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("band_detail_membership_renew_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Autorenew,
                        contentDescription = "تمدید عضویت",
                        tint = if (!isRenewalPending && !isInitialPending) TraditionalJade else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    MokText(
                        text = "تمدید عضویت",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (!isRenewalPending && !isInitialPending) TraditionalJade else TextSecondary,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (onOpenPathIntroRequest != null) {
                HorizontalDivider(color = GoldHairline.copy(alpha = 0.7f))
                TextButton(
                    onClick = onOpenPathIntroRequest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("band_submit_path_request_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        tint = palette.inkColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    MokText(
                        text = "ثبت درخواست معرفی یا هماهنگی مسیر",
                        color = palette.inkColor,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }

    activeDialogKind?.let { reqKind ->
        EnsemblePathMembershipDialog(
            path = path,
            requestKind = reqKind,
            portalSession = portalSession,
            isExternalBusy = isBusy,
            onDismiss = { activeDialogKind = null },
            onSubmit = { first, last, phone, note, overwrite, onDone ->
                onSubmitEnsembleMembership(reqKind, first, last, phone, note, overwrite) { result ->
                    result.onSuccess { record ->
                        val scope = record.pathBreadcrumbFa.ifBlank { path.rtlBreadcrumb }
                        lastCardSuccessMessage = if (reqKind.equals("RENEWAL", ignoreCase = true)) {
                            "درخواست تمدید ۳۰ روزه برای مسیر «$scope» با موفقیت ثبت شد."
                        } else {
                            "درخواست عضویت شما برای مسیر «$scope» با موفقیت ثبت شد."
                        }
                    }
                    onDone(result)
                }
            }
        )
    }
}

@Composable
private fun PathMetaChip(label: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ParchmentCream,
        border = BorderStroke(0.8.dp, GoldHairline)
    ) {
        MokText(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun EnsemblePathMembershipDialog(
    path: BandSelectionPath,
    requestKind: String,
    portalSession: PortalAuthSession,
    isExternalBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        firstName: String,
        lastName: String,
        phone: String,
        note: String,
        confirmOverwrite: Boolean,
        onResult: (Result<UnifiedMembershipRecord>) -> Unit
    ) -> Unit
) {
    val isRenewal = requestKind.equals("RENEWAL", ignoreCase = true)

    val sanitizedDisplayName = remember(portalSession.authenticated, portalSession.displayName) {
        val raw = portalSession.displayName.trim()
        val lower = raw.lowercase()
        val isGuest = !portalSession.authenticated || raw.isBlank() ||
            lower == "مهمان mok" || lower == "مهمان" || lower == "guest" ||
            lower == "بازدیدکننده مهمان" || lower == "بازدیدکننده مهمان mok"
        if (isGuest) "" else raw
    }
    val fallbackSplit = remember(sanitizedDisplayName) {
        val parts = sanitizedDisplayName.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.size >= 2) parts.first() to parts.drop(1).joinToString(" ")
        else parts.firstOrNull().orEmpty() to ""
    }
    val baselineFirst = if (portalSession.authenticated) portalSession.firstName.ifBlank { fallbackSplit.first }.trim() else ""
    val baselineLast = if (portalSession.authenticated) portalSession.lastName.ifBlank { fallbackSplit.second }.trim() else ""
    val baselinePhone = if (portalSession.authenticated) portalSession.phone.trim() else ""

    var firstName by remember(portalSession.userId, path.pathId, requestKind) { mutableStateOf(baselineFirst) }
    var lastName by remember(portalSession.userId, path.pathId, requestKind) { mutableStateOf(baselineLast) }
    var phone by remember(portalSession.userId, path.pathId, requestKind) { mutableStateOf(baselinePhone) }
    var note by remember(portalSession.userId, path.pathId, requestKind) { mutableStateOf("") }
    var confirmOverwrite by remember(portalSession.userId, path.pathId, requestKind) { mutableStateOf(false) }

    var submitting by remember(path.pathId, requestKind) { mutableStateOf(false) }
    var errorMsg by remember(path.pathId, requestKind) { mutableStateOf<String?>(null) }
    var successMsg by remember(path.pathId, requestKind) { mutableStateOf<String?>(null) }

    val busy = submitting || isExternalBusy

    val hasDifferingProfile =
        (baselineFirst.isNotBlank() && firstName.trim() != baselineFirst) ||
            (baselineLast.isNotBlank() && lastName.trim() != baselineLast) ||
            (baselinePhone.isNotBlank() &&
                IdentityValidators.normalizeDigits(phone.trim()) != IdentityValidators.normalizeDigits(baselinePhone))

    Dialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.example.ui.components.MokSafeDialogInsetsFrame(
            scrimAlpha = 0.50f,
            onDismissRequest = { if (!busy) onDismiss() }
        ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = WarmWhite,
                border = BorderStroke(1.3.dp, GoldAccent),
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .testTag(if (isRenewal) "ensemble_renewal_dialog" else "ensemble_membership_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                            Icon(
                                imageVector = if (isRenewal) Icons.Default.Autorenew else Icons.Default.PersonAdd,
                                contentDescription = if (isRenewal) "تمدید عضویت" else "درخواست عضویت",
                                tint = if (isRenewal) TraditionalJade else DeepGold
                            )
                            Column {
                                MokText(
                                    text = if (isRenewal) "تمدید عضویت سی‌روزه" else "درخواست عضویت گروه‌نوازی",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                MokText(
                                    text = path.rtlBreadcrumb,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        IconButton(
                            onClick = { if (!busy) onDismiss() },
                            enabled = !busy
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "بستن", tint = TextPrimary)
                        }
                    }

                    if (successMsg != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SuccessGreen.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ensemble_dialog_success_box")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen)
                                MokText(
                                    text = successMsg.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRenewal) TraditionalJade else LuxuryBlack,
                                contentColor = if (isRenewal) WarmWhite else GoldLight
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("ensemble_dialog_done_btn")
                        ) {
                            MokText("بستن", fontWeight = FontWeight.Normal)
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ParchmentCream,
                            border = BorderStroke(1.dp, GoldHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MokText(
                                text = if (isRenewal) {
                                    "تمدید سی‌روزه به‌صورت مستقل فقط برای همین مسیر گروه‌نوازی ثبت و در پنل مدیریت بررسی می‌شود."
                                } else {
                                    "مشخصات خود را وارد و «ثبت درخواست» را لمس کنید. درخواست شما مستقیماً با کد دقیق این مسیر در پنل مدیریت ثبت می‌شود."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = firstName,
                                onValueChange = { firstName = it; errorMsg = null },
                                enabled = !busy,
                                label = { MokText("نام") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ensemble_form_first_name")
                            )
                            OutlinedTextField(
                                value = lastName,
                                onValueChange = { lastName = it; errorMsg = null },
                                enabled = !busy,
                                label = { MokText("نام خانوادگی") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ensemble_form_last_name")
                            )
                        }

                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it; errorMsg = null },
                            enabled = !busy,
                            label = { MokText("شماره تماس") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ensemble_form_phone")
                        )

                        if (isRenewal) {
                            OutlinedTextField(
                                value = note,
                                onValueChange = { note = it; errorMsg = null },
                                enabled = !busy,
                                label = { MokText("توضیحات تمدید (اختیاری)") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ensemble_form_renewal_note")
                            )
                        }

                        if (hasDifferingProfile) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = confirmOverwrite,
                                    enabled = !busy,
                                    onCheckedChange = { confirmOverwrite = it; errorMsg = null },
                                    modifier = Modifier.testTag("ensemble_form_confirm_overwrite")
                                )
                                MokText(
                                    text = "تغییر اطلاعات ثبت‌شده قبلی در پروفایل اصلی را تأیید می‌کنم.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown
                                )
                            }
                        }

                        errorMsg?.let { err ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ErrorRed.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ensemble_dialog_error_box")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = "خطا",
                                        tint = ErrorRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    MokText(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ErrorRed,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                enabled = !busy,
                                modifier = Modifier
                                    .weight(0.8f)
                                    .heightIn(min = 48.dp)
                            ) {
                                MokText("انصراف", color = DeepGold, fontWeight = FontWeight.Normal)
                            }
                            Button(
                                onClick = {
                                    if (busy) return@Button
                                    val f = firstName.trim()
                                    val l = lastName.trim()
                                    val p = IdentityValidators.normalizeDigits(phone.trim())
                                    when {
                                        f.length < 2 -> errorMsg = "نام معتبر وارد کنید."
                                        l.length < 2 -> errorMsg = "نام خانوادگی معتبر وارد کنید."
                                        p.length < 8 -> errorMsg = "شماره تماس معتبر وارد کنید."
                                        hasDifferingProfile && !confirmOverwrite ->
                                            errorMsg = "برای جایگزینی اطلاعات قبلی پروفایل، گزینه تأیید را علامت بزنید."
                                        else -> {
                                            errorMsg = null
                                            submitting = true
                                            onSubmit(f, l, p, note.trim(), confirmOverwrite) { res ->
                                                submitting = false
                                                res.onSuccess { rec ->
                                                    // Reset form fields only after confirmed backend success
                                                    note = ""
                                                    confirmOverwrite = false
                                                    val scope = rec.pathBreadcrumbFa.ifBlank { path.rtlBreadcrumb }
                                                    successMsg = if (isRenewal) {
                                                        "درخواست تمدید ۳۰ روزه برای «$scope» ثبت شد و در انتظار تأیید کارشناس است."
                                                    } else {
                                                        "درخواست عضویت برای «$scope» ثبت شد و در انتظار تأیید کارشناس است."
                                                    }
                                                }.onFailure { err ->
                                                    errorMsg = err.message?.takeIf { it.isNotBlank() }
                                                        ?: "ثبت درخواست با خطا مواجه شد. لطفاً دوباره تلاش کنید."
                                                }
                                            }
                                        }
                                    }
                                },
                                enabled = !busy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isRenewal) TraditionalJade else LuxuryBlack,
                                    contentColor = if (isRenewal) WarmWhite else GoldLight
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .heightIn(min = 48.dp)
                                    .testTag(if (isRenewal) "ensemble_renewal_submit_btn" else "ensemble_membership_submit_btn")
                            ) {
                                if (busy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = if (isRenewal) WarmWhite else GoldLight
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    MokText("در حال ارسال...", fontWeight = FontWeight.Normal)
                                } else {
                                    Icon(
                                        imageVector = if (isRenewal) Icons.Default.Autorenew else Icons.Default.PersonAdd,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    MokText(
                                        text = if (isRenewal) "ثبت درخواست تمدید" else "ثبت درخواست",
                                        fontWeight = FontWeight.Normal
                                    )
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
