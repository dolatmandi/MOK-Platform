package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ContactSettings
import com.example.data.model.LiaisonContact
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.UnifiedMembershipCountdown
import com.example.data.model.UnifiedMembershipUserOverview
import com.example.data.model.UserRequest
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.components.SubscriptionCountdownBadge
import com.example.ui.components.UnifiedMembershipIdentityDialog
import com.example.ui.theme.ContemporaryTeal
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar

private fun isFakeGuestPlaceholderName(raw: String): Boolean {
    val normalized = raw.trim().lowercase().replace(Regex("\\s+"), " ")
    return normalized == "مهمان mok" ||
        normalized == "مهمان" ||
        normalized == "بازدیدکننده مهمان" ||
        normalized == "بازدیدکننده مهمان mok" ||
        normalized == "guest"
}

/**
 * BTMO Ambassador («سفیر») Portal & Direct Membership / Candidate Referral screen.
 * Connects schools, universities, institutes, and civic music organizations across Kermanshah.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmbassadorPortalScreen(
    portalSession: PortalAuthSession,
    organizations: List<OrganizationItem>,
    requests: List<UserRequest>,
    contactSettings: ContactSettings,
    onSubmitAmbassadorReferral: (
        candidateName: String,
        candidatePhone: String,
        organizationId: String,
        targetTitle: String,
        instrument: String,
        notes: String
    ) -> Unit,
    onSubmitRequest: (
        userName: String,
        phone: String,
        requestType: String,
        targetTitle: String,
        description: String
    ) -> Unit,
    onOpenContact: () -> Unit,
    onSubmitAmbassadorWithLiaisons: (
        fullName: String,
        phone: String,
        orgName: String,
        orgType: String,
        schoolOrOrgName: String,
        liaisons: List<LiaisonContact>,
        notes: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit = { fullName, phone, orgName, orgType, schoolOrOrgName, liaisons, notes, onResult ->
        val liaisonText = liaisons.filter { it.fullName.isNotBlank() }.joinToString(" | ") {
            "${it.fullName} (پایه: ${it.gradeLevel}، کلاس: ${it.className}، سمت: ${it.responsibility})"
        }
        onSubmitRequest(
            fullName,
            phone,
            "AMBASSADOR_APPLICATION",
            "سفیر: $orgName",
            "نوع تشکل: $orgType | مدرسه/سازمان: $schoolOrOrgName | رابطین: $liaisonText | $notes"
        )
        onResult(true, "درخواست ارسال شد.")
    },
    unifiedMembershipOverview: UnifiedMembershipUserOverview = UnifiedMembershipUserOverview(),
    isMembershipBusy: Boolean = false,
    onRequireAuthForMembership: () -> Unit = {},
    onSubmitUnifiedMembership: (
        requestKind: String,
        firstName: String,
        lastName: String,
        phone: String,
        note: String,
        confirmOverwrite: Boolean
    ) -> Unit = { _, _, _, _, _, _ -> }
) {
    val activeOrgs = organizations.filter { it.active }
    val referrals = requests.filter {
        it.requestType == "AMBASSADOR_REFERRAL" ||
            it.requestType == "AMBASSADOR_APPLICATION" ||
            it.requestType == "AMBASSADOR_LIAISON"
    }

    var candidateName by remember { mutableStateOf("") }
    var candidatePhone by remember { mutableStateOf("") }
    var instrument by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedOrg by remember(activeOrgs) { mutableStateOf(activeOrgs.firstOrNull()) }
    var orgExpanded by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var showTrainingVideoNote by remember { mutableStateOf(false) }
    var showLiaisonApplicationForm by remember { mutableStateOf(false) }
    var showRenewalDialog by remember { mutableStateOf(false) }

    // Full name MUST always start empty — never pre-fill "مهمان MOK" or session placeholder.
    var ambassadorFullName by remember { mutableStateOf("") }
    var ambassadorPhone by remember {
        mutableStateOf(if (portalSession.authenticated) portalSession.phone else "")
    }
    LaunchedEffect(portalSession.authenticated, portalSession.userId, portalSession.phone) {
        if (portalSession.authenticated && ambassadorPhone.isBlank() && portalSession.phone.isNotBlank()) {
            ambassadorPhone = portalSession.phone
        }
    }
    var ambassadorIntent by remember { mutableStateOf("درخواست سفیر شدن") } // "درخواست سفیر شدن" or "درخواست همکاری با تیم"
    var ambassadorRoleChoice by remember { mutableStateOf("سفیر") } // "سفیر" or "رابط"
    var ambassadorCity by remember { mutableStateOf("") }
    var ambassadorHistory by remember { mutableStateOf("") }
    var ambassadorOrgName by remember { mutableStateOf("") }
    var ambassadorOrgType by remember { mutableStateOf("دانش‌آموزی") }
    var ambassadorSchoolOrOrg by remember { mutableStateOf("") }
    var ambassadorUniversity by remember { mutableStateOf("") }
    var ambassadorNotes by remember { mutableStateOf("") }
    var liaisonError by remember { mutableStateOf<String?>(null) }
    var isSubmittingLiaisons by remember { mutableStateOf(false) }
    val liaisons = remember { mutableStateListOf(LiaisonContact()) }

    val ambassadorMembershipRecord = remember(unifiedMembershipOverview.records) {
        val matching = unifiedMembershipOverview.records.filter {
            it.entitlementKey.equals("AMBASSADOR_PORTAL", ignoreCase = true)
        }
        matching.firstOrNull { it.status == "ACTIVE" }
            ?: matching.firstOrNull { it.status == "PENDING" }
            ?: matching.firstOrNull { it.status == "EXPIRED" }
            ?: matching.firstOrNull()
    }
    val ambassadorCatalogItem = remember(unifiedMembershipOverview.catalog) {
        unifiedMembershipOverview.catalog.firstOrNull { it.key.equals("AMBASSADOR_PORTAL", ignoreCase = true) }
    }
    val serverNowMs = if (unifiedMembershipOverview.serverTimeMs > 0L) {
        unifiedMembershipOverview.serverTimeMs
    } else {
        System.currentTimeMillis()
    }
    val effectiveMembershipStatus = ambassadorCatalogItem?.effectiveUiStatus
        ?.ifBlank { ambassadorMembershipRecord?.effectiveUiStatus ?: "NONE" }
        ?: ambassadorMembershipRecord?.effectiveUiStatus?.ifBlank { ambassadorMembershipRecord.status }
        ?: "NONE"
    val isMembershipActive = (ambassadorMembershipRecord != null && (
        ambassadorMembershipRecord.status == "ACTIVE" ||
            effectiveMembershipStatus == "ACTIVE" ||
            effectiveMembershipStatus == "RENEWAL_PENDING"
        )) || ambassadorCatalogItem?.allowed == true
    val isRenewalPending = ambassadorCatalogItem?.hasPendingRenewal == true ||
        effectiveMembershipStatus.equals("RENEWAL_PENDING", ignoreCase = true) ||
        (ambassadorMembershipRecord?.status == "PENDING" && ambassadorMembershipRecord.requestKind.equals("RENEWAL", ignoreCase = true))
    val isInitialPending = ambassadorMembershipRecord?.status == "PENDING" && !isRenewalPending
    val isRejected = ambassadorMembershipRecord?.status == "REJECTED" && !isMembershipActive

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("ambassador_portal_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = ContemporaryTeal,
                backgroundImageRes = R.drawable.img_btmo_corridor
            ) {
                BetmoAccentBadge(
                    text = "سفیران فرهنگی جامعه موسیقی",
                    accentColor = ContemporaryTeal
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = GoldLight)
                    MokText(
                        text = "پورتال سفیران MOK و عضویت مستقیم",
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal
                    )
                }
                MokText(
                    text = "سفیران MOK پل ارتباطی میان آموزشگاه‌ها، مدارس، دانشگاه‌ها و تشکل‌های موسیقی کرمانشاه هستند. اعضای دارای نقش سفیر می‌توانند هنرجویان، نوازندگان و متقاضیان جدید را مستقیماً به شبکه تشکل‌ها معرفی کنند.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.92f)
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GoldAccent.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, GoldAccent)
                ) {
                    MokText(
                        text = if (portalSession.isAmbassador) {
                            "نقش فعال: ${portalSession.role.persianLabel} (دسترسی معرفی و ثبت‌نام مستقیم فعال)"
                        } else {
                            "وضعیت فعلی: ${portalSession.role.persianLabel} — امکان ثبت درخواست سفیر شدن یا عضویت مستقیم"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ambassador_portal_two_icon_membership_card"),
                shape = RoundedCornerShape(20.dp),
                borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MokText(
                                text = "عضویت و تمدید پورتال سفیران سی‌روزه",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "دسترسی سفیران و معرفی تشکل‌ها با ارتباط سی‌روزه، پس از بررسی و تأیید کارشناسان فعال می‌شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        SubscriptionCountdownBadge(
                            status = effectiveMembershipStatus,
                            requiresSubscription = ambassadorMembershipRecord?.requiresSubscription ?: true,
                            startAtMs = ambassadorMembershipRecord?.startAtMs ?: 0L,
                            endAtMs = ambassadorMembershipRecord?.endAtMs ?: 0L,
                            nowMs = serverNowMs,
                            compact = true,
                            modifier = Modifier.testTag("ambassador_portal_status_badge")
                        )
                    }

                    if (ambassadorMembershipRecord != null && (ambassadorMembershipRecord.startAtMs > 0L || ambassadorMembershipRecord.endAtMs > 0L)) {
                        val snap = UnifiedMembershipCountdown.compute(
                            status = ambassadorMembershipRecord.status,
                            requiresSubscription = true,
                            startAtMs = ambassadorMembershipRecord.startAtMs,
                            endAtMs = ambassadorMembershipRecord.endAtMs,
                            nowMs = serverNowMs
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
                                text = if (ambassadorMembershipRecord.startAtMs > 0L) {
                                    "شروع: ${JalaliCalendar.formatEpochJalaliDate(ambassadorMembershipRecord.startAtMs)}"
                                } else "شروع: —",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            MokText(
                                text = if (ambassadorMembershipRecord.endAtMs > 0L) {
                                    "پایان: ${JalaliCalendar.formatEpochJalaliDate(ambassadorMembershipRecord.endAtMs)}"
                                } else "پایان: —",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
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
                                text = "درخواست عضویت شما ثبت شده و پس از تأیید کارشناس، اشتراک ۳۰ روزه فعال خواهد شد.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal,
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
                                text = "درخواست تمدید ۳۰ روزه شما ثبت شده و در انتظار تأیید کارشناس است؛ تا زمان تأیید، اشتراک فعلی شما معتبر می‌ماند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else if (isRejected && ambassadorMembershipRecord != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ErrorRed.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MokText(
                                text = if (ambassadorMembershipRecord.rejectionReason.isNotBlank()) {
                                    "درخواست قبلی رد شده است: ${ambassadorMembershipRecord.rejectionReason}"
                                } else {
                                    "درخواست قبلی شما توسط کارشناس تأیید نشد؛ می‌توانید درخواست جدید ثبت کنید."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = ErrorRed,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = GoldHairline.copy(alpha = 0.7f))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Badge, contentDescription = null, tint = ContemporaryTeal)
                            MokText(
                                text = "درخواست عضویت در شبکه سفیران و معرفی رابطین",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        MokText(
                            text = "اگر در مدرسه، دانشگاه، آموزشگاه یا تشکل موسیقی فعال هستید، می‌توانید اطلاعات تشکل و فهرست رابطین خود را به‌صورت یکجا ثبت کنید تا پس از بررسی مدیریت فعال شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary.copy(alpha = 0.88f)
                        )
                    }

                    // Independent primary action (ambassador & liaisons form) and independent renewal action
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LuxuryGoldButton(
                            onClick = { showLiaisonApplicationForm = !showLiaisonApplicationForm },
                            darkStyle = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("ambassador_apply_btn")
                        ) {
                            MokText(
                                text = if (showLiaisonApplicationForm) "بستن فرم سفیر و رابطین" else "ثبت درخواست سفیر و معرفی رابطین",
                                fontWeight = FontWeight.Normal
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                if (!portalSession.authenticated) onRequireAuthForMembership()
                                else showRenewalDialog = true
                            },
                            enabled = !isMembershipBusy && !isRenewalPending && !isInitialPending,
                            border = BorderStroke(
                                1.2.dp,
                                if (!isRenewalPending && !isInitialPending) TraditionalJade else GoldHairline
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("ambassador_portal_membership_renew_btn")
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
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }

                    AnimatedVisibility(visible = showLiaisonApplicationForm) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .testTag("ambassador_liaison_form"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(color = GoldHairline.copy(alpha = 0.6f))

                            // Section 1: Request details
                            MokText(
                                text = "نوع درخواست همکاری",
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepGold,
                                fontWeight = FontWeight.Normal
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "درخواست سفیر شدن" to "ambassador_intent_ambassador",
                                    "درخواست همکاری با تیم" to "ambassador_intent_team"
                                ).forEach { (intentOpt, intentTag) ->
                                    val selected = ambassadorIntent == intentOpt
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) LuxuryBlack else CreamBg,
                                        border = BorderStroke(1.dp, if (selected) GoldAccent else DeepGold.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clickable { ambassadorIntent = intentOpt }
                                            .testTag(intentTag)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                                        ) {
                                            MokText(
                                                text = intentOpt,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) GoldLight else DarkBrown,
                                                fontWeight = FontWeight.Normal,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                            MokText(
                                text = "انتخاب نقش (دوحالته)",
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepGold,
                                fontWeight = FontWeight.Normal
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("سفیر" to "ambassador_role_ambassador", "رابط" to "ambassador_role_liaison").forEach { (roleOpt, roleTag) ->
                                    val selected = ambassadorRoleChoice == roleOpt
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) ContemporaryTeal else CreamBg,
                                        border = BorderStroke(1.dp, if (selected) GoldAccent else DeepGold.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clickable { ambassadorRoleChoice = roleOpt }
                                            .testTag(roleTag)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                                        ) {
                                            MokText(
                                                text = "نقش: $roleOpt",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) WarmWhite else DarkBrown,
                                                fontWeight = FontWeight.Normal,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }

                            // Section 2: Applicant info (full name always empty initially)
                            OutlinedTextField(
                                value = ambassadorFullName,
                                onValueChange = { ambassadorFullName = it; liaisonError = null },
                                label = { MokText("نام و نام خانوادگی") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ambassador_form_name")
                            )
                            OutlinedTextField(
                                value = ambassadorPhone,
                                onValueChange = { ambassadorPhone = it; liaisonError = null },
                                label = { MokText("شماره تماس") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ambassador_form_phone")
                            )
                            OutlinedTextField(
                                value = ambassadorCity,
                                onValueChange = { ambassadorCity = it },
                                label = { MokText("شهر") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ambassador_form_city")
                            )
                            OutlinedTextField(
                                value = ambassadorHistory,
                                onValueChange = { ambassadorHistory = it },
                                label = { MokText("سابقه فعالیت") },
                                minLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ambassador_form_history")
                            )
                            OutlinedTextField(
                                value = ambassadorOrgName,
                                onValueChange = { ambassadorOrgName = it; liaisonError = null },
                                label = { MokText("نام تشکل") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ambassador_form_org_name")
                            )

                            // Section 3: Organization info (separate School/Org & University fields)
                            MokText(
                                text = "نوع تشکل",
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepGold,
                                fontWeight = FontWeight.Normal
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "دانش‌آموزی" to "ambassador_org_type_student",
                                    "دانشجویی" to "ambassador_org_type_university",
                                    "سایر" to "ambassador_org_type_other"
                                ).forEach { (t, tag) ->
                                    val selected = ambassadorOrgType == t
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) DarkBrown else CreamBg,
                                        border = BorderStroke(1.dp, if (selected) GoldAccent else DeepGold.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clickable { ambassadorOrgType = t }
                                            .testTag(tag)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                                        ) {
                                            MokText(
                                                text = t,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) GoldLight else DarkBrown,
                                                fontWeight = FontWeight.Normal,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = ambassadorSchoolOrOrg,
                                onValueChange = { ambassadorSchoolOrOrg = it; liaisonError = null },
                                label = { MokText("نام مدرسه یا سازمان") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ambassador_form_school")
                            )
                            OutlinedTextField(
                                value = ambassadorUniversity,
                                onValueChange = { ambassadorUniversity = it; liaisonError = null },
                                label = { MokText("نام دانشگاه") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ambassador_form_university")
                            )

                            MusicalRhythmDivider(accentColor = ContemporaryTeal)

                            // Section 4: Introduced liaisons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MokText(
                                    text = "رابطین معرفی‌شده (${liaisons.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                OutlinedButton(
                                    onClick = { liaisons.add(LiaisonContact()) },
                                    border = BorderStroke(1.dp, ContemporaryTeal),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("ambassador_add_liaison_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "افزودن رابط", tint = ContemporaryTeal)
                                    Spacer(Modifier.width(4.dp))
                                    MokText("افزودن رابط", color = ContemporaryTeal)
                                }
                            }

                            liaisons.forEachIndexed { lIdx, item ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = CreamBg,
                                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            MokText(
                                                text = "رابط شماره ${lIdx + 1}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = DeepGold,
                                                fontWeight = FontWeight.Normal
                                            )
                                            if (liaisons.size > 1) {
                                                IconButton(
                                                    onClick = { liaisons.removeAt(lIdx) },
                                                    modifier = Modifier.testTag("remove_liaison_$lIdx")
                                                ) {
                                                    Icon(Icons.Default.DeleteOutline, contentDescription = "حذف رابط", tint = StageBurgundy)
                                                }
                                            }
                                        }
                                        OutlinedTextField(
                                            value = item.fullName,
                                            onValueChange = { v -> liaisons[lIdx] = item.copy(fullName = v) },
                                            label = { MokText("نام و نام خانوادگی رابط") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("liaison_name_$lIdx")
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = item.gradeLevel,
                                                onValueChange = { v -> liaisons[lIdx] = item.copy(gradeLevel = v) },
                                                label = { MokText("پایه تحصیلی") },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("liaison_grade_$lIdx")
                                            )
                                            OutlinedTextField(
                                                value = item.className,
                                                onValueChange = { v -> liaisons[lIdx] = item.copy(className = v) },
                                                label = { MokText("کلاس") },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("liaison_class_$lIdx")
                                            )
                                        }
                                        OutlinedTextField(
                                            value = item.responsibility,
                                            onValueChange = { v -> liaisons[lIdx] = item.copy(responsibility = v) },
                                            label = { MokText("سمت / مسئولیت") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("liaison_role_$lIdx")
                                        )
                                    }
                                }
                            }

                            // Section 5: Additional notes
                            OutlinedTextField(
                                value = ambassadorNotes,
                                onValueChange = { ambassadorNotes = it },
                                label = { MokText("توضیحات تکمیلی (اختیاری)") },
                                minLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ambassador_form_notes")
                            )

                            if (liaisonError != null) {
                                MokText(
                                    text = liaisonError!!,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.testTag("ambassador_form_error")
                                )
                            }

                            // Section 6: Final submission
                            LuxuryGoldButton(
                                onClick = {
                                    val cleanName = ambassadorFullName.trim()
                                    val cleanPhone = ambassadorPhone.trim()
                                    val cleanOrgName = ambassadorOrgName.trim()
                                    val cleanSchool = ambassadorSchoolOrOrg.trim()
                                    val cleanUniversity = ambassadorUniversity.trim()
                                    val resolvedInstitution = cleanSchool.ifBlank { cleanUniversity }
                                    when {
                                        cleanName.isEmpty() || isFakeGuestPlaceholderName(cleanName) || cleanName.length < 2 ->
                                            liaisonError = "لطفاً نام و نام خانوادگی واقعی خود را وارد کنید."
                                        cleanPhone.length < 5 ->
                                            liaisonError = "شماره تماس معتبر وارد کنید."
                                        cleanOrgName.isEmpty() ->
                                            liaisonError = "نام تشکل را وارد کنید."
                                        resolvedInstitution.isEmpty() ->
                                            liaisonError = "نام مدرسه، سازمان یا دانشگاه را وارد کنید."
                                        else -> {
                                            val combinedNotes = buildString {
                                                append("نوع درخواست: $ambassadorIntent")
                                                append(" | نقش انتخابی: $ambassadorRoleChoice")
                                                if (ambassadorCity.isNotBlank()) append(" | شهر: ${ambassadorCity.trim()}")
                                                if (ambassadorHistory.isNotBlank()) append(" | سابقه فعالیت: ${ambassadorHistory.trim()}")
                                                if (cleanSchool.isNotBlank()) append(" | مدرسه/سازمان: $cleanSchool")
                                                if (cleanUniversity.isNotBlank()) append(" | دانشگاه: $cleanUniversity")
                                                if (ambassadorNotes.isNotBlank()) append(" | توضیحات: ${ambassadorNotes.trim()}")
                                            }
                                            isSubmittingLiaisons = true
                                            liaisonError = null
                                            onSubmitAmbassadorWithLiaisons(
                                                cleanName,
                                                cleanPhone,
                                                cleanOrgName,
                                                ambassadorOrgType,
                                                resolvedInstitution,
                                                liaisons.toList(),
                                                combinedNotes
                                            ) { ok, msg ->
                                                isSubmittingLiaisons = false
                                                if (ok) {
                                                    ambassadorFullName = ""
                                                    ambassadorCity = ""
                                                    ambassadorHistory = ""
                                                    ambassadorOrgName = ""
                                                    ambassadorSchoolOrOrg = ""
                                                    ambassadorUniversity = ""
                                                    ambassadorNotes = ""
                                                    liaisons.clear()
                                                    liaisons.add(LiaisonContact())
                                                    liaisonError = null
                                                    showLiaisonApplicationForm = false
                                                } else {
                                                    liaisonError = msg.ifBlank { "ارسال فرم ناموفق بود. لطفاً دوباره تلاش کنید." }
                                                }
                                            }
                                        }
                                    }
                                },
                                enabled = !isSubmittingLiaisons,
                                darkStyle = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("ambassador_liaison_submit_btn")
                            ) {
                                MokText(
                                    if (isSubmittingLiaisons) "در حال ارسال..." else "ارسال نهایی فرم سفیر و رابطین",
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(
                shape = RoundedCornerShape(16.dp),
                borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ambassador_criteria_notice")
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MokText(
                        text = "وضعیت پذیرش و انتخاب دوحالته «سفیر» یا «رابط»",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "متقاضیان می‌توانند نقش خود را به‌صورت دوحالته («سفیر» یا «رابط») به همراه شهر و سابقه فعالیت ثبت کنند. ضوابط نهایی پذیرش، ارزیابی و سطح دسترسی پس از تأیید مدیریت ابلاغ می‌گردد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.85f)
                    )
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.65f)),
                onClick = { showTrainingVideoNote = !showTrainingVideoNote },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ambassador_training_video_card")
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LuxuryBlack,
                            border = BorderStroke(1.dp, GoldAccent),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.PlayCircle, contentDescription = null, tint = GoldLight)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            MokText(
                                text = "ویدئوی معرفی و آموزش سفیران و رابطین",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "آشنایی با شرح وظایف سفیر مدرسه/دانشگاه و نحوه معرفی رابطین پایه و کلاس",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown.copy(alpha = 0.8f)
                            )
                        }
                    }
                    AnimatedVisibility(visible = showTrainingVideoNote) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LuxuryBlack,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MokText(
                                text = "جایگاه پخش ویدئوی توجیهی سفیران (در حال اتصال به آرشیو ویدئویی آپارات مدیریت): سفیر مسئول هماهنگی تشکل در مدرسه یا مرکز است و می‌تواند برای هر پایه و کلاس یک یا چند رابط معرفی کند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldLight,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        if (portalSession.isAmbassador || portalSession.isAdminSession) {
            item {
                StaggeredLuxuryReveal(index = 0) {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.GroupAdd, contentDescription = null, tint = ContemporaryTeal)
                                MokText(
                                    text = "فرم معرفی و ثبت عضو جدید توسط سفیر",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                            }

                            OutlinedTextField(
                                value = candidateName,
                                onValueChange = { candidateName = it; validationError = null },
                                label = { MokText("نام و نام خانوادگی متقاضی") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ambassador_candidate_name")
                            )

                            OutlinedTextField(
                                value = candidatePhone,
                                onValueChange = { candidatePhone = it; validationError = null },
                                label = { MokText("شماره تماس متقاضی") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ambassador_candidate_phone")
                            )

                            ExposedDropdownMenuBox(
                                expanded = orgExpanded,
                                onExpandedChange = { orgExpanded = !orgExpanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = selectedOrg?.name ?: "انتخاب تشکل مقصد",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { MokText("تشکل مقصد") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = orgExpanded) },
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                        .fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = orgExpanded,
                                    onDismissRequest = { orgExpanded = false }
                                ) {
                                    activeOrgs.forEach { org ->
                                        DropdownMenuItem(
                                            text = { MokText(org.name) },
                                            onClick = {
                                                selectedOrg = org
                                                orgExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = instrument,
                                onValueChange = { instrument = it },
                                label = { MokText("ساز یا تخصص موسیقایی") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ambassador_candidate_instrument")
                            )

                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it; validationError = null },
                                label = { MokText("توضیحات معرفی و پیشنهاد همکاری") },
                                minLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ambassador_candidate_notes")
                            )

                            if (validationError != null) {
                                MokText(
                                    text = validationError!!,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            LuxuryGoldButton(
                                onClick = {
                                    when {
                                        candidateName.trim().length < 2 ->
                                            validationError = "نام متقاضی را وارد کنید."
                                        candidatePhone.trim().length < 5 ->
                                            validationError = "شماره تماس معتبر وارد کنید."
                                        else -> {
                                            onSubmitAmbassadorReferral(
                                                candidateName,
                                                candidatePhone,
                                                selectedOrg?.id.orEmpty(),
                                                selectedOrg?.name.orEmpty().ifBlank { "معرفی سفیر MOK" },
                                                instrument,
                                                notes
                                            )
                                            candidateName = ""
                                            candidatePhone = ""
                                            instrument = ""
                                            notes = ""
                                        }
                                    }
                                },
                                darkStyle = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ambassador_submit_referral_btn")
                            ) {
                                MokText("ثبت معرفی از طرف سفیر", fontWeight = FontWeight.Normal)
                            }
                        }
                    }
                }
            }
        }

        if (referrals.isNotEmpty()) {
            item {
                MusicalRhythmDivider(accentColor = ContemporaryTeal)
                MokText(
                    text = "سوابق معرفی و درخواست‌های سفیران",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            }
            itemsIndexed(referrals, key = { _, it -> it.id }) { index, req ->
                StaggeredLuxuryReveal(index = index) {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            MokText(
                                text = "${req.userName} (${req.phone}) — ${req.status}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "مقصد: ${req.targetTitle}${if (req.instrument.isNotBlank()) " • مرکز: ${req.instrument}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold
                            )
                            if (req.description.isNotBlank()) {
                                MokText(req.description, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
        item { Spacer(Modifier.height(72.dp)) }
    }

    if (showRenewalDialog) {
        UnifiedMembershipIdentityDialog(
            sectionTitleFa = "عضویت و تمدید پورتال سفیران سی‌روزه",
            requestKind = "RENEWAL",
            portalSession = portalSession,
            onDismiss = { showRenewalDialog = false },
            onConfirm = { first, last, ph, note, confirmOverwrite ->
                showRenewalDialog = false
                onSubmitUnifiedMembership("RENEWAL", first, last, ph, note, confirmOverwrite)
            }
        )
    }
}
