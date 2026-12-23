package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Window
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.ContactSettings
import com.example.data.model.EventApplicationStatus
import com.example.data.model.EventBannerConfig
import com.example.data.model.EventCalendarEntry
import com.example.data.model.EventCountdownTimer
import com.example.data.model.EventParticipationRole
import com.example.data.model.EventRegistrationApplication
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.data.model.EventRoleAccessRules
import com.example.data.model.MokEventKey
import com.example.data.model.MusicEvent
import com.example.data.model.PortalAuthSession
import com.example.data.model.UnifiedMembershipUserOverview
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.EventCountdownBanner
import com.example.ui.components.EventPromoBannerCard
import com.example.ui.components.EventRoleAccessCard
import com.example.ui.components.JalaliMonthlyCalendarCard
import com.example.ui.components.SharedEventRegistrationDialog
import com.example.ui.components.accentColorForMokEvent
import com.example.ui.components.eventApplicationStatusColors
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

@Composable
fun OrgMusicEventsScreen(
    banner: EventBannerConfig?,
    applications: List<EventRegistrationApplication>,
    session: PortalAuthSession,
    contactSettings: ContactSettings,
    onSubmitApplication: (EventRegistrationApplication, () -> Unit) -> Unit,
    onOpenContact: () -> Unit
) {
    var activeRole by remember { mutableStateOf<EventParticipationRole?>(null) }
    val eventKey = MokEventKey.ORG_MUSIC_EVENTS
    val accent = accentColorForMokEvent(eventKey)
    val eventApps = remember(applications) { applications.filter { it.eventKey == eventKey.key } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("screen_${eventKey.key}"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            EventPromoBannerCard(
                eventKey = eventKey,
                banner = banner,
                accentColor = accent,
                showExactDescription = true
            )
        }

        item {
            MokText(
                text = "بخش اول: نوازندگان و گروه‌های اجرایی",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
        }

        val performerCards = listOf(
            Triple(
                EventParticipationRole.MUSICIAN,
                Icons.Default.MusicNote,
                "ثبت‌نام انفرادی نوازندگان، خوانندگان و آهنگسازان با معرفی ساز تخصصی و نمونه اجرا."
            ),
            Triple(
                EventParticipationRole.ENSEMBLE,
                Icons.Default.Groups,
                "ثبت‌نام آنسامبل‌ها، گروه‌های سنتی، کلاسیک، پاپ و تلفیقی به همراه مشخصات اعضای گروه."
            )
        )

        val spectatorCard = Triple(
            EventParticipationRole.INTERESTED_SPECTATOR,
            Icons.Default.Visibility,
            "درخواست حضور تماشاگران و علاقه‌مندان هنر موسیقی در اجراهای رسمی تشکل MOK."
        )

        performerCards.forEach { (role, icon, desc) ->
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.2.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("org_music_role_card_${role.key}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accent.copy(alpha = 0.12f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = role.titleFa,
                                    tint = accent,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                MokText(
                                    text = role.titleFa,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                MokText(
                                    text = desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Button(
                            onClick = { activeRole = role },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = WarmWhite
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("org_music_role_btn_${role.key}")
                        ) {
                            MokText(role.actionLabelFa, fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }
        }

        item {
            MokText(
                text = "بخش دوم: تماشاگران علاقه‌مند",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
        }

        item {
            val (role, icon, desc) = spectatorCard
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = WarmWhite,
                border = BorderStroke(1.2.dp, accent.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("org_music_role_card_${role.key}")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accent.copy(alpha = 0.12f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = role.titleFa,
                                tint = accent,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            MokText(
                                text = role.titleFa,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Button(
                        onClick = { activeRole = role },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = WarmWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("org_music_role_btn_${role.key}")
                    ) {
                        MokText(role.actionLabelFa, fontWeight = FontWeight.Normal)
                    }
                }
            }
        }

        eventApplicationsHistoryItems(eventApps)

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }

    activeRole?.let { role ->
        SharedEventRegistrationDialog(
            eventKey = eventKey,
            role = role,
            session = session,
            onDismiss = { activeRole = null },
            onSubmit = { app ->
                onSubmitApplication(app) { activeRole = null }
            }
        )
    }
}

@Composable
fun NoWinnerContestScreen(
    banner: EventBannerConfig?,
    calendarEntries: List<EventCalendarEntry>,
    applications: List<EventRegistrationApplication>,
    session: PortalAuthSession,
    contactSettings: ContactSettings,
    onSubmitApplication: (EventRegistrationApplication, () -> Unit) -> Unit,
    onOpenContact: () -> Unit,
    unifiedMembershipOverview: UnifiedMembershipUserOverview = UnifiedMembershipUserOverview(),
    onRequireAuth: () -> Unit = {},
    onSubmitRoleApprovalRequest: (entitlementKey: String, note: String) -> Unit = { _, _ -> },
    mediaItems: List<com.example.data.model.MediaItem> = emptyList(),
    onOpenVideo: (String) -> Unit = {},
    onSaveMedia: ((com.example.data.model.MediaItem) -> Unit)? = null,
    onUploadMedia: com.example.ui.components.MediaUploadHandler? = null,
    btmoMembershipGate: com.example.data.model.BtmoMembershipGateState = com.example.data.model.BtmoMembershipGateState(),
    myPerformerApplications: List<com.example.data.model.EventPerformerApplicationRecord> = emptyList(),
    onRefreshBtmoGate: () -> Unit = {},
    onOpenBtmoMembership: () -> Unit = {},
    onSubmitGatedPerformerApplication: ((EventRegistrationApplication, () -> Unit) -> Unit)? = null,
    onSubmitGuestRegistration: ((firstName: String, lastName: String, phone: String, onResult: (Boolean, String, String) -> Unit) -> Unit)? = null
) {
    val eventKey = MokEventKey.NO_WINNER_CONTEST
    val accent = accentColorForMokEvent(eventKey)
    val eventEntries = remember(calendarEntries) { calendarEntries.filter { it.eventKey == eventKey.key && it.active } }
    val eventApps = remember(applications) { applications.filter { it.eventKey == eventKey.key } }
    val myContestPerformerApp = remember(myPerformerApplications) {
        myPerformerApplications.firstOrNull { it.eventKey.equals(eventKey.key, ignoreCase = true) && it.isActive }
    }
    val contestVideos = remember(mediaItems) {
        mediaItems.filter {
            it.active && (
                it.sourceSection.equals(eventKey.key, ignoreCase = true) ||
                    it.categoryId.equals(eventKey.key, ignoreCase = true)
                )
        }
    }
    var selectedDateLabel by remember { mutableStateOf("") }
    var activeRole by remember { mutableStateOf<EventParticipationRole?>(null) }

    androidx.compose.runtime.LaunchedEffect(session.authenticated, session.userId) {
        onRefreshBtmoGate()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("screen_${eventKey.key}"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (banner?.isSectionEnabled("banner") != false) {
            item {
                EventPromoBannerCard(
                    eventKey = eventKey,
                    banner = banner,
                    accentColor = accent,
                    showExactDescription = true,
                    collapsibleDescription = true,
                    initiallyExpanded = false,
                    bannerLabelFa = "بنر تبلیغ"
                )
            }
        }

        if (banner?.isSectionEnabled("calendar") != false) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    JalaliMonthlyCalendarCard(
                        eventKey = eventKey,
                        entries = eventEntries,
                        selectedDateLabel = selectedDateLabel,
                        onSelectDateEntry = { label, _ -> selectedDateLabel = label },
                        accentColor = accent,
                        calendarHeading = banner?.buttonLabelOr("calendar_heading", "تقویم برنامه") ?: "تقویم برنامه",
                        compact = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                    )
                }
            }

            if (selectedDateLabel.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MokText(
                            text = "تاریخ انتخاب‌شده: $selectedDateLabel",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }

        if (banner?.isSectionEnabled("registration") != false) {
            item {
                var guestFirstName by remember { mutableStateOf("") }
                var guestLastName by remember { mutableStateOf("") }
                var guestPhone by remember { mutableStateOf("") }
                var guestBusy by remember { mutableStateOf(false) }
                var guestError by remember { mutableStateOf<String?>(null) }
                var guestTrackingCode by remember { mutableStateOf<String?>(null) }

                BetmoLuxuryGlassCard(
                    shape = RoundedCornerShape(18.dp),
                    borderStroke = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("no_winner_guest_form_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MokText(
                            text = banner?.buttonLabelOr("primary_cta", "ثبت‌نام مهمان در مسابقه بی‌برنده")
                                ?: "ثبت‌نام مهمان در مسابقه بی‌برنده",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = "برای ثبت درخواست در مسابقه بی‌برنده نیازی به ورود، عضویت یا پین شخصی نیست. فقط نام، نام خانوادگی و شماره تماس خود را وارد کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepGold
                        )
                        if (guestTrackingCode != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accent.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    MokText(
                                        text = "درخواست شما با موفقیت ثبت و برای بررسی کارشناس ارسال شد.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                    MokText(
                                        text = "کد پیگیری: $guestTrackingCode",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = accent,
                                        modifier = Modifier.testTag("no_winner_tracking_code")
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = guestFirstName,
                            onValueChange = { guestFirstName = it; guestError = null },
                            label = { MokText("نام") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("no_winner_first_name_input")
                        )
                        OutlinedTextField(
                            value = guestLastName,
                            onValueChange = { guestLastName = it; guestError = null },
                            label = { MokText("نام خانوادگی") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("no_winner_last_name_input")
                        )
                        OutlinedTextField(
                            value = guestPhone,
                            onValueChange = { guestPhone = it; guestError = null },
                            label = { MokText("شماره تماس") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("no_winner_phone_input")
                        )
                        if (guestError != null) {
                            MokText(
                                text = guestError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Button(
                            enabled = !guestBusy,
                            onClick = {
                                val f = guestFirstName.trim()
                                val l = guestLastName.trim()
                                val p = guestPhone.trim()
                                if (f.length < 2) {
                                    guestError = "لطفاً نام خود را وارد کنید (حداقل ۲ کاراکتر)."
                                    return@Button
                                }
                                if (l.length < 2) {
                                    guestError = "لطفاً نام خانوادگی خود را وارد کنید (حداقل ۲ کاراکتر)."
                                    return@Button
                                }
                                if (p.length < 10) {
                                    guestError = "لطفاً شماره تماس معتبر وارد کنید."
                                    return@Button
                                }
                                guestBusy = true
                                guestError = null
                                val handler = onSubmitGuestRegistration
                                if (handler != null) {
                                    handler(f, l, p) { ok, code, msg ->
                                        guestBusy = false
                                        if (ok) {
                                            guestTrackingCode = code
                                            guestFirstName = ""
                                            guestLastName = ""
                                            guestPhone = ""
                                        } else {
                                            guestError = msg
                                        }
                                    }
                                } else {
                                    guestBusy = false
                                    guestError = "سرویس ثبت‌نام مهمان در دسترس نیست."
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = WarmWhite),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("no_winner_guest_submit_btn")
                        ) {
                            MokText(if (guestBusy) "در حال ارسال..." else "ثبت درخواست مسابقه بی‌برنده")
                        }
                    }
                }
            }
        }

        if (banner?.isSectionEnabled("videos") != false) {
            item {
                com.example.ui.components.EventVideoHubSection(
                    eventKey = eventKey,
                    videos = contestVideos,
                    session = session,
                    canUpload = session.isAdminSession && session.hasPermission("MEDIA") && onSaveMedia != null,
                    accentColor = accent,
                    onOpenVideo = onOpenVideo,
                    onSaveVideo = onSaveMedia,
                    onUploadMedia = onUploadMedia
                )
            }
        }

        if (banner?.isSectionEnabled("history") != false) {
            eventApplicationsHistoryItems(eventApps)
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }

    activeRole?.let { role ->
        SharedEventRegistrationDialog(
            eventKey = eventKey,
            role = role,
            session = session,
            selectedDateLabel = selectedDateLabel,
            verifiedBtmoProfile = btmoMembershipGate.verifiedProfile.takeIf { btmoMembershipGate.canApplyForPerformance },
            onDismiss = { activeRole = null },
            onSubmit = { app ->
                val done: () -> Unit = { activeRole = null }
                if (onSubmitGatedPerformerApplication != null) {
                    onSubmitGatedPerformerApplication(app, done)
                } else {
                    onSubmitApplication(app, done)
                }
            }
        )
    }
}

@Composable
fun PanjerehEventScreen(
    banner: EventBannerConfig?,
    calendarEntries: List<EventCalendarEntry>,
    applications: List<EventRegistrationApplication>,
    session: PortalAuthSession,
    contactSettings: ContactSettings,
    onSubmitApplication: (EventRegistrationApplication, () -> Unit) -> Unit,
    onOpenContact: () -> Unit,
    unifiedMembershipOverview: UnifiedMembershipUserOverview = UnifiedMembershipUserOverview(),
    onRequireAuth: () -> Unit = {},
    onSubmitRoleApprovalRequest: (entitlementKey: String, note: String) -> Unit = { _, _ -> },
    mediaItems: List<com.example.data.model.MediaItem> = emptyList(),
    onOpenVideo: (String) -> Unit = {},
    onSaveMedia: ((com.example.data.model.MediaItem) -> Unit)? = null,
    onUploadMedia: com.example.ui.components.MediaUploadHandler? = null,
    onSubmitPerformerRequest: ((com.example.ui.components.PanjerehPerformerSubmission, String, () -> Unit) -> Unit)? = null,
    btmoMembershipGate: com.example.data.model.BtmoMembershipGateState = com.example.data.model.BtmoMembershipGateState(),
    myPerformerApplications: List<com.example.data.model.EventPerformerApplicationRecord> = emptyList(),
    onRefreshBtmoGate: () -> Unit = {},
    onOpenBtmoMembership: () -> Unit = {}
) {
    val eventKey = MokEventKey.PANJEREH
    val accent = accentColorForMokEvent(eventKey)
    val eventEntries = remember(calendarEntries) { calendarEntries.filter { it.eventKey == eventKey.key && it.active } }
    val eventApps = remember(applications) { applications.filter { it.eventKey == eventKey.key } }
    val myPanjerehPerformerApp = remember(myPerformerApplications) {
        myPerformerApplications.firstOrNull { it.eventKey.equals(eventKey.key, ignoreCase = true) && it.isActive }
    }
    val panjerehVideos = remember(mediaItems) {
        mediaItems.filter {
            it.active && (
                it.sourceSection.equals("PANJEREH", ignoreCase = true) ||
                    it.categoryId.equals("PANJEREH", ignoreCase = true)
                )
        }
    }
    var selectedDateLabel by remember { mutableStateOf("") }
    var showPerformerForm by remember { mutableStateOf(false) }
    val canUploadVideo = session.isAdminSession && session.hasPermission("MEDIA") && onSaveMedia != null

    androidx.compose.runtime.LaunchedEffect(session.authenticated, session.userId) {
        onRefreshBtmoGate()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("screen_${eventKey.key}"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (banner?.isSectionEnabled("banner") != false) {
            item {
                EventPromoBannerCard(
                    eventKey = eventKey,
                    banner = banner,
                    accentColor = accent,
                    showExactDescription = true,
                    bannerLabelFa = "بنر تبلیغ"
                )
            }
        }

        // Unified calendar matching No-Winner Contest template (expands cleanly on mobile)
        if (banner?.isSectionEnabled("calendar") != false) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    JalaliMonthlyCalendarCard(
                        eventKey = eventKey,
                        entries = eventEntries,
                        selectedDateLabel = selectedDateLabel,
                        onSelectDateEntry = { label, _ -> selectedDateLabel = label },
                        accentColor = accent,
                        calendarHeading = banner?.buttonLabelOr("calendar_heading", "تقویم برنامه") ?: "تقویم برنامه",
                        compact = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                    )
                }
            }
        }

        // Performer participation gated by verified BTMO membership
        if (banner?.isSectionEnabled("registration") != false) {
            item {
                com.example.ui.components.BtmoMembershipGateCard(
                    eventKey = eventKey.key,
                    eventTitleFa = banner?.resolvedTitle(eventKey.titleFa) ?: eventKey.titleFa,
                    lockedMessage = "برای ثبت درخواست اجراکنندگی رویداد پنجره باید در BTMO عضو شوید.",
                    lockedButtonLabel = "عضویت در BTMO",
                    isAuthenticated = session.authenticated,
                    gateState = btmoMembershipGate,
                    existingApplication = myPanjerehPerformerApp,
                    unlockedActionLabel = banner?.buttonLabelOr("primary_cta", "ثبت درخواست اجراکننده رویداد پنجره")
                        ?: "ثبت درخواست اجراکننده رویداد پنجره",
                    onOpenBtmo = {
                        if (!session.authenticated) onRequireAuth()
                        else onOpenBtmoMembership()
                    },
                    onRetryCheck = onRefreshBtmoGate,
                    onOpenPerformerForm = { showPerformerForm = true },
                    modifier = Modifier.testTag("panjereh_participation_card")
                )
            }
        }

        // Compact Barg-Rizan-style video search, publish-type & style filters (upload strictly admin/MEDIA)
        if (banner?.isSectionEnabled("videos") != false) {
            item {
                com.example.ui.components.EventVideoHubSection(
                    eventKey = eventKey,
                    videos = panjerehVideos,
                    session = session,
                    canUpload = canUploadVideo,
                    accentColor = accent,
                    onOpenVideo = onOpenVideo,
                    onSaveVideo = onSaveMedia,
                    onUploadMedia = onUploadMedia,
                    showPublishTypeFilter = true,
                    showStyleFilter = true
                )
            }
        }

        if (banner?.isSectionEnabled("history") != false) {
            eventApplicationsHistoryItems(eventApps)
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }

    if (showPerformerForm && btmoMembershipGate.canApplyForPerformance) {
        com.example.ui.components.PanjerehPerformerApplicationDialog(
            session = session,
            selectedDateLabel = selectedDateLabel,
            verifiedBtmoProfile = btmoMembershipGate.verifiedProfile,
            onDismiss = { showPerformerForm = false },
            onSubmit = { submission ->
                val done: () -> Unit = { showPerformerForm = false }
                if (onSubmitPerformerRequest != null) {
                    onSubmitPerformerRequest(submission, selectedDateLabel, done)
                } else {
                    onSubmitApplication(
                        EventRegistrationApplication(
                            id = "panj_${System.currentTimeMillis()}",
                            eventKey = MokEventKey.PANJEREH.key,
                            eventTitle = MokEventKey.PANJEREH.titleFa,
                            participationRoleKey = EventParticipationRole.PERFORMER.key,
                            participationRoleLabel = "اجراکننده رویداد پنجره",
                            applicantUserId = session.userId,
                            applicantName = submission.fullName,
                            phone = submission.phone,
                            city = submission.city,
                            selectedDateLabel = selectedDateLabel,
                            notes = submission.experience,
                            createdAtEpochMs = System.currentTimeMillis()
                        ),
                        done
                    )
                }
            }
        )
    }
}

@Composable
fun MusicNightsEventScreen(
    banner: EventBannerConfig?,
    calendarEntries: List<EventCalendarEntry>,
    linkedKermanshahEvent: MusicEvent?,
    eventTimers: List<EventCountdownTimer>,
    applications: List<EventRegistrationApplication>,
    session: PortalAuthSession,
    contactSettings: ContactSettings,
    onSubmitApplication: (EventRegistrationApplication, () -> Unit) -> Unit,
    onOpenInAppUrl: (String, String) -> Unit,
    onOpenContact: () -> Unit,
    unifiedMembershipOverview: UnifiedMembershipUserOverview = UnifiedMembershipUserOverview(),
    onRequireAuth: () -> Unit = {},
    onSubmitRoleApprovalRequest: (entitlementKey: String, note: String) -> Unit = { _, _ -> },
    mediaItems: List<com.example.data.model.MediaItem> = emptyList(),
    onOpenVideo: (String) -> Unit = {},
    onSaveMedia: ((com.example.data.model.MediaItem) -> Unit)? = null,
    onUploadMedia: com.example.ui.components.MediaUploadHandler? = null
) {
    val eventKey = MokEventKey.MUSIC_NIGHTS
    val accent = accentColorForMokEvent(eventKey)
    val eventEntries = remember(calendarEntries) { calendarEntries.filter { it.eventKey == eventKey.key && it.active } }
    val eventApps = remember(applications) { applications.filter { it.eventKey == eventKey.key } }
    val musicNightsVideos = remember(mediaItems) {
        mediaItems.filter {
            it.active && (
                it.sourceSection.equals(eventKey.key, ignoreCase = true) ||
                    it.categoryId.equals(eventKey.key, ignoreCase = true)
                )
        }
    }
    val performerAccess = remember(session, unifiedMembershipOverview) {
        EventRoleAccessRules.resolve("MUSIC_NIGHTS_PERFORMER", session, unifiedMembershipOverview)
    }
    val linkedTimer = remember(eventTimers, linkedKermanshahEvent) {
        eventTimers.firstOrNull { t ->
            t.active && (
                t.eventId == "event_kermanshah_nights" ||
                    (linkedKermanshahEvent != null && t.eventId == linkedKermanshahEvent.id) ||
                    t.title.contains("شب‌های موسیقی")
                )
        }
    }
    var selectedDateLabel by remember { mutableStateOf("") }
    var activeRole by remember { mutableStateOf<EventParticipationRole?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("screen_${eventKey.key}"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (banner?.isSectionEnabled("banner") != false) {
            item {
                EventPromoBannerCard(
                    eventKey = eventKey,
                    banner = banner,
                    accentColor = accent,
                    showExactDescription = true,
                    bannerLabelFa = "بنر تبلیغ"
                )
            }
        }

        if (linkedTimer != null && banner?.isSectionEnabled("countdown") != false) {
            item {
                EventCountdownBanner(
                    timers = listOf(linkedTimer),
                    events = listOfNotNull(linkedKermanshahEvent),
                    onOpenTicketUrl = onOpenInAppUrl,
                    onOpenRegistrationUrl = { _, _ -> activeRole = EventParticipationRole.PERFORMER },
                    compact = true
                )
            }
        }

        if (linkedKermanshahEvent != null && banner?.isSectionEnabled("venue") != false) {
            item {
                com.example.ui.components.EventVenueScheduleCard(
                    event = linkedKermanshahEvent,
                    accentColor = accent,
                    onOpenExtraUrl = onOpenInAppUrl,
                    modifier = Modifier.testTag("music_nights_linked_event_card")
                )
            }
        }

        if (banner?.isSectionEnabled("calendar") != false) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    JalaliMonthlyCalendarCard(
                        eventKey = eventKey,
                        entries = eventEntries,
                        selectedDateLabel = selectedDateLabel,
                        onSelectDateEntry = { label, _ -> selectedDateLabel = label },
                        accentColor = accent,
                        calendarHeading = banner?.buttonLabelOr("calendar_heading", "تقویم برنامه") ?: "تقویم برنامه",
                        compact = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                    )
                }
            }
        }

        if (banner?.isSectionEnabled("registration") != false) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.dp, GoldHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MokText(
                            text = banner?.buttonLabelOr("registration_title", "ثبت درخواست حضور در شب‌های موسیقی")
                                ?: "ثبت درخواست حضور در شب‌های موسیقی",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = "با انتخاب هر گزینه، فرم مشخصات برای تیم موک ارسال می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        EventRoleAccessCard(
                            roleState = performerAccess,
                            accentColor = accent,
                            requestButtonLabel = banner?.buttonLabelOr("primary_cta", "درخواست نقش اجراکننده شب‌های موسیقی")
                                ?: "درخواست نقش اجراکننده شب‌های موسیقی",
                            approvedButtonLabel = "ورود و تکمیل اجرا در شب‌های موسیقی",
                            onActionClick = {
                                when {
                                    !session.authenticated -> onRequireAuth()
                                    performerAccess.allowed -> activeRole = EventParticipationRole.PERFORMER
                                    else -> onSubmitRoleApprovalRequest("MUSIC_NIGHTS_PERFORMER", "درخواست نقش اجراکننده شب‌های موسیقی")
                                }
                            }
                        )
                    }
                }
            }
        }

        if (banner?.isSectionEnabled("videos") != false) {
            item {
                com.example.ui.components.EventVideoHubSection(
                    eventKey = eventKey,
                    videos = musicNightsVideos,
                    session = session,
                    canUpload = session.isAdminSession && session.hasPermission("MEDIA") && onSaveMedia != null,
                    accentColor = accent,
                    onOpenVideo = onOpenVideo,
                    onSaveVideo = onSaveMedia,
                    onUploadMedia = onUploadMedia
                )
            }
        }

        if (banner?.isSectionEnabled("history") != false) {
            eventApplicationsHistoryItems(eventApps)
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }

    activeRole?.let { role ->
        SharedEventRegistrationDialog(
            eventKey = eventKey,
            role = role,
            session = session,
            selectedDateLabel = selectedDateLabel,
            onDismiss = { activeRole = null },
            onSubmit = { app ->
                onSubmitApplication(app) { activeRole = null }
            }
        )
    }
}

internal fun LazyListScope.eventApplicationsHistoryItems(apps: List<EventRegistrationApplication>) {
    if (apps.isEmpty()) return
    item {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = WarmWhite,
            border = BorderStroke(1.dp, GoldHairline),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("event_applications_history_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MokText(
                    text = "درخواست‌های ثبت‌شده شما در این رویداد",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                apps.take(8).forEach { app ->
                    val status = EventApplicationStatus.fromKey(app.statusKey)
                    val (bg, fg) = eventApplicationStatusColors(app.statusKey)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CreamBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MokText(
                                    text = "${app.applicantName} • ${app.participationRoleLabel}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(shape = RoundedCornerShape(50), color = bg) {
                                    MokText(
                                        text = status.labelFa,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = fg,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                            if (app.selectedDateLabel.isNotBlank()) {
                                MokText("تاریخ: ${app.selectedDateLabel}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            if (app.adminNotes.isNotBlank()) {
                                MokText("نظر مدیریت: ${app.adminNotes}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}
