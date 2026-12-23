package com.example.ui.screens

import com.example.ui.cms.MokText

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AccessCheckResult
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.EventCategory
import com.example.data.model.EventCountdownTimer
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.MokAccessPolicy
import com.example.data.model.MusicEvent
import com.example.data.model.PortalAuthSession
import com.example.data.model.ProductItem
import com.example.data.model.SeedData
import com.example.data.model.Workshop
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.EventCountdownBanner
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.RequestSubmissionDialog
import com.example.util.JalaliCalendar
import com.example.util.PosterMediaValidator
import com.example.util.ServerClock
import com.example.util.UrlUtils
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldLight
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

@Composable
fun TalentPlanScreen(
    pages: List<CmsPage>,
    contactSettings: ContactSettings,
    currentUserName: String,
    onSubmitTalentRequest: (userName: String, phone: String, requestType: String, targetTitle: String, description: String) -> Unit,
    onOpenOunBaMan: () -> Unit,
    onOpenContact: () -> Unit
) {
    var selectedPath by remember { mutableStateOf(SeedData.talentPlanPaths.first().first) }
    var showApplyDialog by remember { mutableStateOf(false) }

    val customPages = pages.filter {
        it.categoryId == "program_talent" && it.status == "PUBLISHED"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("talent_plan_screen"),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                modifier = Modifier.widthIn(max = 760.dp),
                accentColor = FestivalAmber,
                backgroundImageRes = R.drawable.img_hero_music_world
            ) {
                BetmoAccentBadge(text = "برنامه ویژه استعدادیابی و پرورش MOK — ارک موسیقی", accentColor = FestivalAmber)
                MokText(
                    text = "ارک موسیقی — مسیر ۴ مرحله‌ای جامعه موسیقی",
                    style = MaterialTheme.typography.headlineSmall,
                    color = WarmWhite,
                    fontWeight = FontWeight.Normal
                )
                MokText(
                    text = "از کشف تا ساخت استعداد: مسیر شما بر اساس علاقه، سن و آمادگی هنری طراحی می‌شود.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GoldLight
                )
            }
        }

        items(SeedData.talentPlanPaths, key = { it.first }) { (title, desc, audience) ->
            val selected = selectedPath == title
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .testTag("talent_path_${title.hashCode()}"),
                shape = RoundedCornerShape(18.dp),
                onClick = { selectedPath = title }
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MokText(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) DarkBrown else GoldLight.copy(alpha = 0.28f)
                        ) {
                            MokText(
                                text = if (selected) "مسیر انتخاب‌شده" else audience,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) GoldLight else DarkBrown,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    MokText(desc, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                }
            }
        }

        items(customPages, key = { it.id }) { p ->
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MokText(p.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    MokText(p.content, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LuxuryGoldButton(
                    onClick = { showApplyDialog = true },
                    darkStyle = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("talent_plan_screen_apply_btn")
                ) {
                    MokText("می‌خواهم در ارک موسیقی شرکت کنم", fontWeight = FontWeight.Normal)
                }
                OutlinedButton(
                    onClick = onOpenOunBaMan,
                    border = BorderStroke(1.2.dp, TraditionalJade),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    MokText("آشنایی با پویش ویژه «اون با من»", color = TraditionalJade, fontWeight = FontWeight.Normal)
                }
            }
        }

        item {
            BetmoContactFooter(
                contactSettings = contactSettings,
                onOpenContactPage = onOpenContact,
                modifier = Modifier.widthIn(max = 760.dp)
            )
            Spacer(Modifier.height(72.dp))
        }
    }

    if (showApplyDialog) {
        RequestSubmissionDialog(
            title = "ثبت‌نام ارک موسیقی ($selectedPath)",
            requestType = "TALENT_PLAN",
            targetTitle = selectedPath,
            defaultName = currentUserName,
            onDismiss = { showApplyDialog = false },
            onSubmit = { name, phone, type, target, desc ->
                onSubmitTalentRequest(name, phone, type, target, desc)
            }
        )
    }
}

@Composable
fun EventDetailScreen(
    event: MusicEvent?,
    workshops: List<Workshop>,
    products: List<ProductItem>,
    contactSettings: ContactSettings,
    currentUserName: String,
    onOpenInAppUrl: (String, String) -> Unit,
    onOpenWorkshop: (String) -> Unit,
    onOpenProduct: (String) -> Unit,
    onSubmitRegistration: (userName: String, phone: String, requestType: String, targetTitle: String, description: String, participantRole: String, instrument: String) -> Unit,
    onOpenContact: () -> Unit,
    portalSession: PortalAuthSession = PortalAuthSession(),
    onRequireAuth: () -> Unit = {},
    eventCategories: List<EventCategory> = SeedData.defaultEventCategories,
    eventTimers: List<EventCountdownTimer> = emptyList(),
    socialEventDetail: com.example.data.model.SocialEventDetailPayload? = null,
    socialEventAttendees: List<com.example.data.model.SocialEventAttendee> = emptyList(),
    socialEventsBusy: Boolean = false,
    onRsvpSocialEvent: ((com.example.data.model.SocialEventRsvpStatus) -> Unit)? = null,
    onUpdateSocialEvent: ((com.example.data.model.SocialEventUpsertRequest) -> Unit)? = null,
    onCancelSocialEvent: ((reason: String, notifyRegistrants: Boolean) -> Unit)? = null,
    onLoadSocialEventAttendees: (() -> Unit)? = null,
    onManageSocialEventAttendee: ((targetUserId: String, action: String) -> Unit)? = null
) {
    val context = LocalContext.current
    var showRegDialog by remember { mutableStateOf(false) }
    var deniedNotice by remember { mutableStateOf<String?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var showAttendeesDialog by remember { mutableStateOf(false) }

    if (event == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(com.example.ui.theme.mokScreenBackgroundFallback())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MokText("رویداد موردنظر یافت نشد.", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
        return
    }

    val nowMs = ServerClock.nowMs()
    val lifecycleStatus = event.effectiveLifecycleStatus(nowMs)
    val categoryTitle = eventCategories.firstOrNull { it.id == event.categoryId }?.title ?: "رویداد موسیقی"
    val linkedTimers = remember(eventTimers, event.id) {
        eventTimers.filter { it.eventId == event.id }
    }
    val safeGallery = remember(event.galleryImages) {
        event.galleryImages.filter { it.isNotBlank() && PosterMediaValidator.isSafePosterUrl(it) }
    }
    val linkedWorkshops = remember(workshops, event.id) {
        workshops.filter { it.linkedEventId.trim() == event.id.trim() }
    }
    val linkedProducts = remember(products, event.id) {
        products.filter { it.active && it.published && it.relatedEventId.trim() == event.id.trim() }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("event_detail_${event.id}"),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                modifier = Modifier.widthIn(max = 760.dp),
                accentColor = if (lifecycleStatus == EventLifecycleStatus.CANCELLED) StageBurgundy else StageBurgundy,
                backgroundImageRes = R.drawable.img_venue_hall_stage
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BetmoAccentBadge(text = categoryTitle, accentColor = StageBurgundy)
                    BetmoAccentBadge(
                        text = lifecycleStatus.titleFa,
                        accentColor = if (lifecycleStatus == EventLifecycleStatus.CANCELLED) StageBurgundy else TraditionalJade
                    )
                }
                MokText(event.title, style = MaterialTheme.typography.headlineSmall, color = WarmWhite, fontWeight = FontWeight.Normal)
                if (event.subtitle.isNotBlank()) {
                    MokText(event.subtitle, style = MaterialTheme.typography.bodyMedium, color = WarmWhite.copy(alpha = 0.90f))
                }
                val startDate = event.resolvedDateText()
                val startTime = event.resolvedTimeText()
                val meta = listOfNotNull(
                    listOf(startDate, startTime).filter { it.isNotBlank() }.joinToString(" • ").takeIf { it.isNotBlank() },
                    event.location.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                if (meta.isNotBlank()) {
                    MokText(meta, style = MaterialTheme.typography.bodySmall, color = GoldLight)
                }
            }
        }

        if (lifecycleStatus == EventLifecycleStatus.CANCELLED) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StageBurgundy.copy(alpha = 0.14f),
                    border = BorderStroke(1.2.dp, StageBurgundy),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)
                ) {
                    MokText(
                        text = linkedTimers.firstOrNull()?.cancelledMessage?.ifBlank { null }
                            ?: "این رویداد توسط برگزارکننده لغو شده است.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StageBurgundy,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        if (event.imageUrl.isNotBlank() && PosterMediaValidator.isSafePosterUrl(event.imageUrl)) {
            item {
                AsyncImage(
                    model = event.imageUrl,
                    contentDescription = event.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .height(210.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }
        }

        if (linkedTimers.isNotEmpty()) {
            item {
                EventCountdownBanner(
                    timers = linkedTimers,
                    events = listOf(event),
                    isHomePlacement = false,
                    onOpenTicketUrl = onOpenInAppUrl,
                    onOpenRegistrationUrl = onOpenInAppUrl,
                    modifier = Modifier.widthIn(max = 760.dp)
                )
            }
        } else if (event.startEpochMs > 0L && lifecycleStatus != EventLifecycleStatus.DRAFT && lifecycleStatus != EventLifecycleStatus.ARCHIVED) {
            // Reuse existing EventCountdownBanner even when linked timer hasn't synced from backend yet
            item {
                val autoTimer = remember(event.id, event.startEpochMs, event.title, event.cancellationReason) {
                    EventCountdownTimer(
                        id = "auto_${event.id}",
                        eventId = event.id,
                        title = event.title,
                        displayTitle = event.title,
                        subText = event.resolvedShortSummary(),
                        eventDateText = event.resolvedDateText(),
                        eventTimeText = event.resolvedTimeText(),
                        targetEpochMs = event.startEpochMs,
                        location = event.location,
                        ticketUrl = event.ticketUrl,
                        registrationUrl = event.registrationLink,
                        posterUrl = event.imageUrl,
                        cancelledMessage = event.cancellationReason.ifBlank { "این رویداد توسط برگزارکننده لغو شده است." },
                        displayPlacement = com.example.data.model.TimerDisplayPlacement.EVENT_ONLY.key,
                        active = true
                    )
                }
                EventCountdownBanner(
                    timers = listOf(autoTimer),
                    events = listOf(event),
                    isHomePlacement = false,
                    onOpenTicketUrl = onOpenInAppUrl,
                    onOpenRegistrationUrl = onOpenInAppUrl,
                    modifier = Modifier.widthIn(max = 760.dp)
                )
            }
        }

        val showSocialRsvpSection = onRsvpSocialEvent != null ||
            socialEventDetail != null ||
            event.maxCapacity > 0 ||
            event.membersOnly ||
            event.registrationDeadlineEpochMs > 0L
        if (showSocialRsvpSection) {
            item {
                val summary = socialEventDetail?.rsvpSummary ?: com.example.data.model.SocialEventRsvpSummary(
                    maxCapacity = event.maxCapacity,
                    remainingCapacity = if (event.maxCapacity > 0) event.maxCapacity else -1
                )
                val isClosed = (socialEventDetail?.isRegistrationClosed == true) ||
                    lifecycleStatus == EventLifecycleStatus.CANCELLED ||
                    lifecycleStatus == EventLifecycleStatus.ENDED ||
                    lifecycleStatus == EventLifecycleStatus.ARCHIVED ||
                    !event.registrationEnabled ||
                    (event.registrationDeadlineEpochMs > 0L && nowMs > event.registrationDeadlineEpochMs)
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .testTag("event_detail_rsvp_card"),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MokText(
                            text = "وضعیت حضور و ظرفیت",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Normal,
                            color = TextPrimary
                        )
                        if (event.membersOnly) {
                            MokText(
                                text = "ثبت‌نام این رویداد مخصوص اعضای فعال مجموعه است.",
                                style = MaterialTheme.typography.labelSmall,
                                color = StageBurgundy,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        if (event.registrationDeadlineEpochMs > 0L) {
                            val tz = event.timezoneId.ifBlank { "Asia/Tehran" }
                            val dlDate = com.example.util.JalaliCalendar.formatEpochJalaliDate(event.registrationDeadlineEpochMs, tz)
                            val dlTime = com.example.util.JalaliCalendar.formatEpochJalaliTime(event.registrationDeadlineEpochMs, tz)
                            MokText(
                                text = "مهلت ثبت‌نام: $dlDate ساعت $dlTime",
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown.copy(alpha = 0.78f)
                            )
                        }
                        com.example.ui.components.socialevents.SocialEventRsvpQuickBar(
                            myRsvpStatus = socialEventDetail?.myRsvpStatus.orEmpty(),
                            rsvpSummary = summary,
                            isClosed = isClosed,
                            onSelectRsvp = { st ->
                                if (!portalSession.authenticated) onRequireAuth()
                                else onRsvpSocialEvent?.invoke(st)
                            },
                            accentColor = StageBurgundy
                        )
                        if (socialEventDetail?.canManage == true || (portalSession.isAdminSession && (onUpdateSocialEvent != null || onCancelSocialEvent != null))) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (onUpdateSocialEvent != null && lifecycleStatus != EventLifecycleStatus.CANCELLED) {
                                    OutlinedButton(
                                        onClick = { showEditorDialog = true },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("event_detail_manage_edit_btn")
                                    ) { MokText("ویرایش رویداد", style = MaterialTheme.typography.labelSmall) }
                                }
                                if (onLoadSocialEventAttendees != null) {
                                    OutlinedButton(
                                        onClick = {
                                            onLoadSocialEventAttendees.invoke()
                                            showAttendeesDialog = true
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("event_detail_manage_attendees_btn")
                                    ) { MokText("شرکت‌کنندگان", style = MaterialTheme.typography.labelSmall) }
                                }
                                if (onCancelSocialEvent != null && lifecycleStatus != EventLifecycleStatus.CANCELLED) {
                                    OutlinedButton(
                                        onClick = { showCancelDialog = true },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("event_detail_manage_cancel_btn")
                                    ) { MokText("لغو", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall) }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (event.organizer.isNotBlank()) {
                        MokText("برگزارکننده: ${event.organizer}", style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Normal)
                    }
                    if (event.artistsSummary.isNotBlank()) {
                        MokText("هنرمندان و گروه‌ها: ${event.artistsSummary}", style = MaterialTheme.typography.labelMedium, color = DeepGold, fontWeight = FontWeight.Normal)
                    }
                    if (event.description.isNotBlank()) {
                        MokText(event.description, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    } else if (event.shortDescription.isNotBlank()) {
                        MokText(event.shortDescription, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }

                    // Schedule & Venue Details
                    val endDateText = if (event.endEpochMs > 0L) {
                        "${JalaliCalendar.formatEpochJalaliDate(event.endEpochMs, event.timezoneId)} • ${JalaliCalendar.formatEpochJalaliTime(event.endEpochMs, event.timezoneId)}"
                    } else ""
                    val tzLabel = JalaliCalendar.supportedTimeZones.firstOrNull { it.first == event.timezoneId }?.second ?: event.timezoneId
                    if (event.startEpochMs > 0L || endDateText.isNotBlank()) {
                        MokText(
                            text = buildString {
                                append("زمان‌بندی: ${event.resolvedDateText()} ${event.resolvedTimeText()}".trim())
                                if (endDateText.isNotBlank()) append(" تا $endDateText")
                                if (tzLabel.isNotBlank()) append(" ($tzLabel)")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepGold
                        )
                    }
                    if (event.fullAddress.isNotBlank() || event.city.isNotBlank()) {
                        MokText(
                            text = "نشانی: ${listOf(event.city, event.location, event.fullAddress).filter { it.isNotBlank() }.distinct().joinToString(" — ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                    if (event.venueNotes.isNotBlank()) {
                        MokText("توضیحات محل برگزاری: ${event.venueNotes}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    if (event.capacityText.isNotBlank()) {
                        MokText("ظرفیت: ${event.capacityText}", style = MaterialTheme.typography.labelMedium, color = TraditionalJade)
                    }
                    if (event.attendanceConditions.isNotBlank()) {
                        MokText("شرایط حضور: ${event.attendanceConditions}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }

                    if (event.registrationEnabled &&
                        lifecycleStatus != EventLifecycleStatus.CANCELLED &&
                        lifecycleStatus != EventLifecycleStatus.ENDED &&
                        lifecycleStatus != EventLifecycleStatus.ARCHIVED
                    ) {
                        LuxuryGoldButton(
                            onClick = { showRegDialog = true },
                            darkStyle = true,
                            modifier = Modifier.fillMaxWidth().testTag("event_detail_register_btn")
                        ) {
                            MokText(
                                text = "ثبت‌نام به‌عنوان شرکت‌کننده یا اجراکننده",
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }

                    // Action Buttons (Registration Link, Map, Website, Video, Phones)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (event.registrationLink.isNotBlank() && UrlUtils.isSafeWebUrl(event.registrationLink)) {
                            OutlinedButton(
                                onClick = { onOpenInAppUrl(event.title, event.registrationLink) },
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { MokText("لینک خارجی", color = TextPrimary) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (event.mapUrl.isNotBlank() && UrlUtils.isSafeWebUrl(event.mapUrl)) {
                            OutlinedButton(
                                onClick = { onOpenInAppUrl("نقشه ${event.location.ifBlank { event.title }}", event.mapUrl) },
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { MokText("مشاهده روی نقشه", color = TextPrimary) }
                        }
                        if (event.websiteUrl.isNotBlank() && UrlUtils.isSafeWebUrl(event.websiteUrl)) {
                            OutlinedButton(
                                onClick = { onOpenInAppUrl(event.title, event.websiteUrl) },
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { MokText("وب‌سایت رویداد", color = TextPrimary) }
                        }
                        if (event.videoLink.isNotBlank() && UrlUtils.isSafeWebUrl(event.videoLink)) {
                            OutlinedButton(
                                onClick = { onOpenInAppUrl("ویدئوی ${event.title}", UrlUtils.toAparatEmbedUrl(event.videoLink)) },
                                border = BorderStroke(1.dp, TraditionalJade),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { MokText("تماشای ویدئو", color = TraditionalJade) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (event.organizerPhone.isNotBlank()) {
                            OutlinedButton(
                                onClick = { UrlUtils.dialPhone(context, event.organizerPhone) },
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { MokText("تماس برگزارکننده", color = TextPrimary) }
                        }
                        if (event.supportPhone.isNotBlank()) {
                            OutlinedButton(
                                onClick = { UrlUtils.dialPhone(context, event.supportPhone) },
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { MokText("پشتیبانی رویداد", color = TextPrimary) }
                        }
                    }
                }
            }
        }

        if (safeGallery.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MokText("گالری تصاویر رویداد", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(safeGallery) { imgUrl ->
                            AsyncImage(
                                model = imgUrl,
                                contentDescription = "تصویر گالری ${event.title}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(200.dp)
                                    .height(130.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                    }
                }
            }
        }

        if (linkedWorkshops.isNotEmpty()) {
            item {
                MokText(
                    "کارگاه‌های متصل به این رویداد",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)
                )
            }
            items(linkedWorkshops, key = { it.id }) { ws ->
                BetmoLuxuryGlassCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                    shape = RoundedCornerShape(16.dp),
                    onClick = { onOpenWorkshop(ws.id) }
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MokText(ws.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                        MokText("${ws.instructor} • ${ws.displayTypeOrPriceLabel()}", style = MaterialTheme.typography.bodySmall, color = DeepGold)
                    }
                }
            }
        }

        if (linkedProducts.isNotEmpty()) {
            item {
                MokText(
                    "محصولات و خدمات مرتبط",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)
                )
            }
            items(linkedProducts, key = { it.id }) { prod ->
                ProductPreviewCard(prod, onOpenProduct, Modifier.widthIn(max = 760.dp))
            }
        }

        item {
            BetmoContactFooter(
                contactSettings = contactSettings,
                onOpenContactPage = onOpenContact,
                modifier = Modifier.widthIn(max = 760.dp)
            )
            Spacer(Modifier.height(72.dp))
        }
    }

    if (showRegDialog) {
        var regName by remember(event.id) { mutableStateOf(currentUserName) }
        var regPhone by remember(event.id) { mutableStateOf(portalSession.phone) }
        var regInstrument by remember(event.id) { mutableStateOf("") }
        var regDesc by remember(event.id) { mutableStateOf("") }
        var regError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showRegDialog = false },
            containerColor = WarmWhite,
            title = {
                MokText(
                    text = "ثبت‌نام به‌عنوان شرکت‌کننده یا اجراکننده — ${event.title}",
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = regName,
                        onValueChange = { regName = it; regError = null },
                        label = { MokText("نام و نام خانوادگی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("event_detail_reg_name_input")
                    )
                    OutlinedTextField(
                        value = regPhone,
                        onValueChange = { regPhone = it; regError = null },
                        label = { MokText("شماره تماس") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("event_detail_reg_phone_input")
                    )
                    OutlinedTextField(
                        value = regInstrument,
                        onValueChange = { regInstrument = it },
                        label = { MokText("نقش / ساز یا سبک اجرایی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("event_detail_reg_instrument_input")
                    )
                    OutlinedTextField(
                        value = regDesc,
                        onValueChange = { regDesc = it; regError = null },
                        label = { MokText("توضیحات، تشکل معرف یا عنوان قطعه") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("event_detail_reg_desc_input")
                    )
                    if (regError != null) {
                        MokText(regError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            regName.trim().isEmpty() -> regError = "نام خود را وارد کنید."
                            regPhone.trim().length < 5 -> regError = "شماره تماس معتبر وارد کنید."
                            else -> {
                                onSubmitRegistration(
                                    regName.trim(),
                                    regPhone.trim(),
                                    "EVENT_REGISTRATION",
                                    event.title,
                                    regDesc.trim().ifBlank { "ثبت‌نام به‌عنوان شرکت‌کننده یا اجراکننده" },
                                    "PERFORMER_OR_PARTICIPANT",
                                    regInstrument.trim()
                                )
                                showRegDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier.testTag("event_detail_reg_submit_btn")
                ) { MokText("ثبت نهایی") }
            },
            dismissButton = {
                TextButton(onClick = { showRegDialog = false }) { MokText("انصراف", color = DeepGold) }
            }
        )
    }

    if (showEditorDialog && onUpdateSocialEvent != null) {
        com.example.ui.components.socialevents.SocialEventEditorDialog(
            initialEvent = event,
            defaultOrganizer = event.organizer,
            isBusy = socialEventsBusy,
            onDismiss = { showEditorDialog = false },
            onSubmit = { req ->
                showEditorDialog = false
                onUpdateSocialEvent(req)
            }
        )
    }

    if (showCancelDialog && onCancelSocialEvent != null) {
        com.example.ui.components.socialevents.SocialEventCancelDialog(
            eventTitle = event.title,
            isBusy = socialEventsBusy,
            onDismiss = { showCancelDialog = false },
            onConfirm = { reason, notify ->
                showCancelDialog = false
                onCancelSocialEvent(reason, notify)
            }
        )
    }

    if (showAttendeesDialog) {
        com.example.ui.components.socialevents.SocialEventAttendeesDialog(
            eventTitle = event.title,
            rsvpSummary = socialEventDetail?.rsvpSummary ?: com.example.data.model.SocialEventRsvpSummary(maxCapacity = event.maxCapacity),
            attendees = socialEventAttendees,
            isBusy = socialEventsBusy,
            onDismiss = { showAttendeesDialog = false },
            onManageAttendee = { uid, action -> onManageSocialEventAttendee?.invoke(uid, action) }
        )
    }

    deniedNotice?.let { msg ->
        AlertDialog(
            onDismissRequest = { deniedNotice = null },
            containerColor = WarmWhite,
            title = { MokText("محدودیت ثبت‌نام رویداد", color = TextPrimary, fontWeight = FontWeight.Normal) },
            text = { MokText(msg, style = MaterialTheme.typography.bodyMedium, color = TextPrimary) },
            confirmButton = {
                if (!portalSession.authenticated) {
                    Button(
                        onClick = {
                            deniedNotice = null
                            onRequireAuth()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                    ) { MokText("ورود / ثبت‌نام") }
                } else {
                    Button(
                        onClick = { deniedNotice = null },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                    ) { MokText("متوجه شدم") }
                }
            },
            dismissButton = if (!portalSession.authenticated) {
                {
                    TextButton(onClick = { deniedNotice = null }) { MokText("بستن", color = DeepGold) }
                }
            } else null
        )
    }
}

@Composable
fun WorkshopDetailScreen(
    workshop: Workshop?,
    events: List<MusicEvent>,
    contactSettings: ContactSettings,
    currentUserName: String,
    onOpenInAppUrl: (String, String) -> Unit,
    onOpenEvent: (String) -> Unit,
    onSubmitWorkshopRegistration: (userName: String, phone: String, requestType: String, targetTitle: String, description: String) -> Unit,
    onOpenContact: () -> Unit,
    portalSession: PortalAuthSession = PortalAuthSession(),
    onRequireAuth: () -> Unit = {}
) {
    var showRegDialog by remember { mutableStateOf(false) }
    var deniedNotice by remember { mutableStateOf<String?>(null) }

    if (workshop == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(com.example.ui.theme.mokScreenBackgroundFallback())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MokText("کارگاه موردنظر یافت نشد.", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
        return
    }

    val linkedEvent = events.firstOrNull { it.id == workshop.linkedEventId }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("workshop_detail_${workshop.id}"),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                modifier = Modifier.widthIn(max = 760.dp),
                accentColor = TraditionalJade,
                backgroundImageRes = R.drawable.img_hero_music_world
            ) {
                BetmoAccentBadge(text = workshop.badgeLabelFa(), accentColor = TraditionalJade)
                MokText(workshop.title, style = MaterialTheme.typography.headlineSmall, color = WarmWhite, fontWeight = FontWeight.Normal)
                MokText("مدرس: ${workshop.instructor} • ${workshop.displayTypeOrPriceLabel()}", style = MaterialTheme.typography.bodySmall, color = GoldLight)
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (workshop.dateText.isNotBlank() || workshop.location.isNotBlank()) {
                        MokText("زمان و محل: ${workshop.dateText} ${workshop.timeText} • ${workshop.location}", style = MaterialTheme.typography.labelMedium, color = DeepGold, fontWeight = FontWeight.Normal)
                    }
                    if (workshop.capacity.isNotBlank()) {
                        MokText("ظرفیت پذیرش: ${workshop.capacity}", style = MaterialTheme.typography.labelSmall, color = TraditionalJade)
                    }
                    if (workshop.conditions.isNotBlank()) {
                        MokText("شرایط شرکت: ${workshop.conditions}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    if (workshop.description.isNotBlank()) {
                        MokText(workshop.description, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                    LuxuryGoldButton(
                        onClick = {
                            when (val access = MokAccessPolicy.canJoinWorkshop(portalSession, workshop)) {
                                AccessCheckResult.Allowed -> showRegDialog = true
                                is AccessCheckResult.Denied -> deniedNotice = access.message
                            }
                        },
                        darkStyle = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MokText("ثبت درخواست شرکت در کارگاه", fontWeight = FontWeight.Normal)
                    }
                    if (workshop.registrationLink.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onOpenInAppUrl(workshop.title, workshop.registrationLink) },
                            border = BorderStroke(1.dp, DeepGold),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            MokText("لینک ثبت‌نام تکمیلی", color = TextPrimary)
                        }
                    }
                }
            }
        }

        if (linkedEvent != null) {
            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                    shape = RoundedCornerShape(16.dp),
                    onClick = { onOpenEvent(linkedEvent.id) }
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MokText("رویداد اصلی مرتبط", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                        MokText(linkedEvent.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                        MokText("${linkedEvent.dateText} • ${linkedEvent.location}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }
            }
        }

        item {
            BetmoContactFooter(
                contactSettings = contactSettings,
                onOpenContactPage = onOpenContact,
                modifier = Modifier.widthIn(max = 760.dp)
            )
            Spacer(Modifier.height(72.dp))
        }
    }

    if (showRegDialog) {
        RequestSubmissionDialog(
            title = "ثبت‌نام کارگاه ${workshop.title}",
            requestType = "WORKSHOP",
            targetTitle = workshop.title,
            defaultName = currentUserName,
            onDismiss = { showRegDialog = false },
            onSubmit = { name, phone, type, target, desc ->
                onSubmitWorkshopRegistration(name, phone, type, target, desc)
            }
        )
    }

    deniedNotice?.let { msg ->
        AlertDialog(
            onDismissRequest = { deniedNotice = null },
            containerColor = WarmWhite,
            title = { MokText("محدودیت ثبت‌نام کارگاه", color = TextPrimary, fontWeight = FontWeight.Normal) },
            text = { MokText(msg, style = MaterialTheme.typography.bodyMedium, color = TextPrimary) },
            confirmButton = {
                if (!portalSession.authenticated) {
                    Button(
                        onClick = {
                            deniedNotice = null
                            onRequireAuth()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                    ) { MokText("ورود / ثبت‌نام") }
                } else {
                    Button(
                        onClick = { deniedNotice = null },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                    ) { MokText("متوجه شدم") }
                }
            },
            dismissButton = if (!portalSession.authenticated) {
                {
                    TextButton(onClick = { deniedNotice = null }) { MokText("بستن", color = DeepGold) }
                }
            } else null
        )
    }
}

