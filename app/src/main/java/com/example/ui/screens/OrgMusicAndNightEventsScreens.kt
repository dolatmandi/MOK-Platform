package com.example.ui.screens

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
            Text(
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
                                Text(
                                    text = role.titleFa,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                Text(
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
                            Text(role.actionLabelFa, fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }
        }

        item {
            Text(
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
                            Text(
                                text = role.titleFa,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            Text(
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
                        Text(role.actionLabelFa, fontWeight = FontWeight.Normal)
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
    onSubmitRoleApprovalRequest: (entitlementKey: String, note: String) -> Unit = { _, _ -> }
) {
    val eventKey = MokEventKey.NO_WINNER_CONTEST
    val accent = accentColorForMokEvent(eventKey)
    val eventEntries = remember(calendarEntries) { calendarEntries.filter { it.eventKey == eventKey.key && it.active } }
    val eventApps = remember(applications) { applications.filter { it.eventKey == eventKey.key } }
    var selectedDateLabel by remember { mutableStateOf("") }
    var activeRole by remember { mutableStateOf<EventParticipationRole?>(null) }
    val viewerAccess = remember(session, unifiedMembershipOverview) {
        EventRoleAccessRules.resolve("BIBARANDEH_VIEWER", session, unifiedMembershipOverview)
    }
    val performerAccess = remember(session, unifiedMembershipOverview) {
        EventRoleAccessRules.resolve("BIBARANDEH_PERFORMER", session, unifiedMembershipOverview)
    }

    val infoDescription = banner?.descriptionOverride?.takeIf { it.isNotBlank() } ?: eventKey.defaultDescriptionFa
    val infoHeadline = banner?.headline?.takeIf { it.isNotBlank() } ?: eventKey.titleFa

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
                showExactDescription = false,
                bannerLabelFa = "بنر تبلیغ"
            )
        }

        item {
            Text(
                text = "بنر تبلیغ و تقویم برنامه",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.testTag("no_winner_banner_calendar_heading")
            )
        }

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val useTwoColumns = maxWidth >= 300.dp
                val calendarContent: @Composable (Modifier) -> Unit = { colMod ->
                    JalaliMonthlyCalendarCard(
                        eventKey = eventKey,
                        entries = eventEntries,
                        selectedDateLabel = selectedDateLabel,
                        onSelectDateEntry = { label, _ -> selectedDateLabel = label },
                        accentColor = accent,
                        calendarHeading = "تقویم برنامه",
                        compact = true,
                        modifier = colMod
                    )
                }
                val infoContent: @Composable (Modifier) -> Unit = { colMod ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = WarmWhite,
                        border = BorderStroke(1.dp, GoldHairline),
                        shadowElevation = 2.dp,
                        modifier = colMod.testTag("no_winner_info_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BetmoAccentBadge(
                                text = banner?.badgeText?.takeIf { it.isNotBlank() } ?: eventKey.badgeFa,
                                accentColor = accent,
                                lightText = false
                            )
                            Text(
                                text = infoHeadline,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            Text(
                                text = infoDescription,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            if (selectedDateLabel.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = accent.copy(alpha = 0.12f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "تاریخ انتخاب‌شده: $selectedDateLabel",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }

                if (useTwoColumns) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("no_winner_two_column_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            // First child in RTL Row = Right column (~50%): Calendar
                            calendarContent(Modifier.weight(1f))
                            // Second child in RTL Row = Left column (~50%): Information & Descriptions
                            infoContent(Modifier.weight(1f))
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        calendarContent(Modifier.fillMaxWidth())
                        infoContent(Modifier.fillMaxWidth())
                    }
                }
            }
        }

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
                    Text(
                        text = "درخواست حضور در مسابقه بی‌برنده",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    EventRoleAccessCard(
                        roleState = performerAccess,
                        accentColor = accent,
                        requestButtonLabel = "درخواست نقش اجراکننده مسابقه بی‌برنده",
                        approvedButtonLabel = "ورود و تکمیل اجرا در مسابقه بی‌برنده",
                        onActionClick = {
                            when {
                                !session.authenticated -> onRequireAuth()
                                performerAccess.allowed -> activeRole = EventParticipationRole.PERFORMER
                                else -> onSubmitRoleApprovalRequest("BIBARANDEH_PERFORMER", "درخواست نقش اجراکننده مسابقه بی‌برنده")
                            }
                        }
                    )
                    EventRoleAccessCard(
                        roleState = viewerAccess,
                        accentColor = accent,
                        openButtonLabel = "حضور آزاد به عنوان تماشاگر",
                        onActionClick = { activeRole = EventParticipationRole.SPECTATOR }
                    )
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
            selectedDateLabel = selectedDateLabel,
            onDismiss = { activeRole = null },
            onSubmit = { app ->
                onSubmitApplication(app) { activeRole = null }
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
    onSubmitRoleApprovalRequest: (entitlementKey: String, note: String) -> Unit = { _, _ -> }
) {
    val eventKey = MokEventKey.PANJEREH
    val accent = accentColorForMokEvent(eventKey)
    val eventEntries = remember(calendarEntries) { calendarEntries.filter { it.eventKey == eventKey.key && it.active } }
    val eventApps = remember(applications) { applications.filter { it.eventKey == eventKey.key } }
    var selectedDateLabel by remember { mutableStateOf("") }
    var activeRole by remember { mutableStateOf<EventParticipationRole?>(null) }
    val viewerAccess = remember(session, unifiedMembershipOverview) {
        EventRoleAccessRules.resolve("PANJEREH_VIEWER", session, unifiedMembershipOverview)
    }
    val builderAccess = remember(session, unifiedMembershipOverview) {
        EventRoleAccessRules.resolve("PANJEREH_BUILDER", session, unifiedMembershipOverview)
    }
    val performerAccess = remember(session, unifiedMembershipOverview) {
        EventRoleAccessRules.resolve("PANJEREH_PERFORMER", session, unifiedMembershipOverview)
    }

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
                showExactDescription = true,
                bannerLabelFa = "بنر تبلیغ"
            )
        }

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
                    calendarHeading = "تقویم برنامه",
                    managementNote = "ماه، روز ویژه و توضیحات تقویم توسط مدیریت موک کنترل می‌شود.",
                    compact = true,
                    modifier = Modifier.widthIn(max = 380.dp)
                )
            }
        }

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
                    Text(
                        text = "انتخاب نوع حضور در رویداد پنجره",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    EventRoleAccessCard(
                        roleState = performerAccess,
                        accentColor = MokDeepNavy,
                        requestButtonLabel = "درخواست نقش اجراکننده رویداد پنجره",
                        approvedButtonLabel = "ورود و تکمیل اجرا در رویداد پنجره",
                        onActionClick = {
                            when {
                                !session.authenticated -> onRequireAuth()
                                performerAccess.allowed -> activeRole = EventParticipationRole.PERFORMER
                                else -> onSubmitRoleApprovalRequest("PANJEREH_PERFORMER", "درخواست نقش اجراکننده رویداد پنجره")
                            }
                        }
                    )
                    EventRoleAccessCard(
                        roleState = viewerAccess,
                        accentColor = MokDeepNavy,
                        openButtonLabel = "حضور آزاد به عنوان تماشاگر رویداد پنجره",
                        onActionClick = { activeRole = EventParticipationRole.SPECTATOR }
                    )
                    EventRoleAccessCard(
                        roleState = builderAccess,
                        accentColor = StageBurgundy,
                        openButtonLabel = "انتخاب مستقیم نقش سازنده رویداد پنجره",
                        onActionClick = { activeRole = EventParticipationRole.PANJEREH_BUILDER }
                    )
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
            selectedDateLabel = selectedDateLabel,
            onDismiss = { activeRole = null },
            onSubmit = { app ->
                onSubmitApplication(app) { activeRole = null }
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
    onSubmitRoleApprovalRequest: (entitlementKey: String, note: String) -> Unit = { _, _ -> }
) {
    val eventKey = MokEventKey.MUSIC_NIGHTS
    val accent = accentColorForMokEvent(eventKey)
    val eventEntries = remember(calendarEntries) { calendarEntries.filter { it.eventKey == eventKey.key && it.active } }
    val eventApps = remember(applications) { applications.filter { it.eventKey == eventKey.key } }
    val viewerAccess = remember(session, unifiedMembershipOverview) {
        EventRoleAccessRules.resolve("MUSIC_NIGHTS_VIEWER", session, unifiedMembershipOverview)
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
        item {
            EventPromoBannerCard(
                eventKey = eventKey,
                banner = banner,
                accentColor = accent,
                showExactDescription = true,
                bannerLabelFa = "بنر تبلیغ"
            )
        }

        if (linkedTimer != null) {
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

        if (linkedKermanshahEvent != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("music_nights_linked_event_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = linkedKermanshahEvent.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        val resolvedDate = linkedKermanshahEvent.resolvedDateText()
                        val resolvedTime = linkedKermanshahEvent.resolvedTimeText()
                        if (resolvedDate.isNotBlank() || resolvedTime.isNotBlank()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Schedule, null, Modifier.size(16.dp), tint = DeepGold)
                                Text(
                                    text = "$resolvedDate $resolvedTime".trim(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                        if (linkedKermanshahEvent.location.isNotBlank()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.LocationOn, null, Modifier.size(16.dp), tint = DeepGold)
                                Text(
                                    text = "${linkedKermanshahEvent.location}${if (linkedKermanshahEvent.city.isNotBlank()) " (${linkedKermanshahEvent.city})" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        val extraUrl = linkedKermanshahEvent.ticketUrl.ifBlank { linkedKermanshahEvent.registrationLink }
                        if (extraUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onOpenInAppUrl(linkedKermanshahEvent.title, extraUrl) },
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                            ) {
                                Icon(Icons.Default.ConfirmationNumber, null, tint = DeepGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("لینک تکمیلی برنامه", color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "بنر تبلیغ و تقویم برنامه",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.testTag("music_nights_banner_calendar_heading")
            )
        }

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
                    calendarHeading = "تقویم برنامه",
                    compact = true,
                    modifier = Modifier.widthIn(max = 380.dp)
                )
            }
        }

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
                    Text(
                        text = "ثبت درخواست حضور در شب‌های موسیقی",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    Text(
                        text = "با انتخاب هر گزینه، فرم مشخصات برای تیم موک ارسال می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    EventRoleAccessCard(
                        roleState = performerAccess,
                        accentColor = accent,
                        requestButtonLabel = "درخواست نقش اجراکننده شب‌های موسیقی",
                        approvedButtonLabel = "ورود و تکمیل اجرا در شب‌های موسیقی",
                        onActionClick = {
                            when {
                                !session.authenticated -> onRequireAuth()
                                performerAccess.allowed -> activeRole = EventParticipationRole.PERFORMER
                                else -> onSubmitRoleApprovalRequest("MUSIC_NIGHTS_PERFORMER", "درخواست نقش اجراکننده شب‌های موسیقی")
                            }
                        }
                    )
                    EventRoleAccessCard(
                        roleState = viewerAccess,
                        accentColor = accent,
                        openButtonLabel = "حضور آزاد به عنوان تماشاگر شب‌های موسیقی",
                        onActionClick = { activeRole = EventParticipationRole.SPECTATOR }
                    )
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
                Text(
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
                                Text(
                                    text = "${app.applicantName} • ${app.participationRoleLabel}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(shape = RoundedCornerShape(50), color = bg) {
                                    Text(
                                        text = status.labelFa,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = fg,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                            if (app.selectedDateLabel.isNotBlank()) {
                                Text("تاریخ: ${app.selectedDateLabel}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            if (app.adminNotes.isNotBlank()) {
                                Text("نظر مدیریت: ${app.adminNotes}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}
