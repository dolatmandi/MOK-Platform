package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyListScope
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AccessCheckResult
import com.example.data.model.BandCatalog
import com.example.data.model.BandPillarId
import com.example.data.model.BandSelectionPath
import com.example.data.model.Campaign
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.EventCategory
import com.example.data.model.EventCountdownTimer
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.MokAccessPolicy
import com.example.data.model.MusicEvent
import com.example.data.model.OunBaManConfig
import com.example.data.model.PortalAuthSession
import com.example.data.model.ProductItem
import com.example.data.model.SeedData
import com.example.data.model.Venue
import com.example.data.model.Workshop
import com.example.data.model.distinctByNormalizedId
import com.example.data.model.normalizeOunBaManHeroTitle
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
import com.example.ui.theme.BandCrustPrimary
import com.example.ui.theme.BandMantlePrimary
import com.example.ui.theme.BandWaterPrimary
import com.example.ui.theme.CampaignBlue
import com.example.ui.theme.CampaignDark
import com.example.ui.theme.CampaignGreen
import com.example.ui.theme.CampaignRed
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite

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
            .background(CreamBg)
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
                Text(
                    text = "ارک موسیقی — مسیر ۴ مرحله‌ای جامعه موسیقی",
                    style = MaterialTheme.typography.headlineSmall,
                    color = WarmWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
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
                        Text(title, style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) DarkBrown else GoldLight.copy(alpha = 0.28f)
                        ) {
                            Text(
                                text = if (selected) "مسیر انتخاب‌شده" else audience,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) GoldLight else DarkBrown,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(desc, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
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
                    Text(p.title, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                    Text(p.content, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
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
                    Text("می‌خواهم در ارک موسیقی شرکت کنم", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenOunBaMan,
                    border = BorderStroke(1.2.dp, TraditionalJade),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("آشنایی با پویش ویژه «اون با من»", color = TraditionalJade, fontWeight = FontWeight.Bold)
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
    eventTimers: List<EventCountdownTimer> = emptyList()
) {
    val context = LocalContext.current
    var showRegDialog by remember { mutableStateOf(false) }
    var deniedNotice by remember { mutableStateOf<String?>(null) }

    if (event == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CreamBg)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("رویداد موردنظر یافت نشد.", style = MaterialTheme.typography.titleMedium, color = DarkBrown)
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
            .background(CreamBg)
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
                Text(event.title, style = MaterialTheme.typography.headlineSmall, color = WarmWhite, fontWeight = FontWeight.Bold)
                if (event.subtitle.isNotBlank()) {
                    Text(event.subtitle, style = MaterialTheme.typography.bodyMedium, color = WarmWhite.copy(alpha = 0.90f))
                }
                val startDate = event.resolvedDateText()
                val startTime = event.resolvedTimeText()
                val meta = listOfNotNull(
                    listOf(startDate, startTime).filter { it.isNotBlank() }.joinToString(" • ").takeIf { it.isNotBlank() },
                    event.location.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = GoldLight)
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
                    Text(
                        text = linkedTimers.firstOrNull()?.cancelledMessage?.ifBlank { null }
                            ?: "این رویداد توسط برگزارکننده لغو شده است.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StageBurgundy,
                        fontWeight = FontWeight.Bold,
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
                        Text("برگزارکننده: ${event.organizer}", style = MaterialTheme.typography.labelLarge, color = DarkBrown, fontWeight = FontWeight.Bold)
                    }
                    if (event.artistsSummary.isNotBlank()) {
                        Text("هنرمندان و گروه‌ها: ${event.artistsSummary}", style = MaterialTheme.typography.labelMedium, color = DeepGold, fontWeight = FontWeight.Bold)
                    }
                    if (event.description.isNotBlank()) {
                        Text(event.description, style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
                    } else if (event.shortDescription.isNotBlank()) {
                        Text(event.shortDescription, style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
                    }

                    // Schedule & Venue Details
                    val endDateText = if (event.endEpochMs > 0L) {
                        "${JalaliCalendar.formatEpochJalaliDate(event.endEpochMs, event.timezoneId)} • ${JalaliCalendar.formatEpochJalaliTime(event.endEpochMs, event.timezoneId)}"
                    } else ""
                    val tzLabel = JalaliCalendar.supportedTimeZones.firstOrNull { it.first == event.timezoneId }?.second ?: event.timezoneId
                    if (event.startEpochMs > 0L || endDateText.isNotBlank()) {
                        Text(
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
                        Text(
                            text = "نشانی: ${listOf(event.city, event.location, event.fullAddress).filter { it.isNotBlank() }.distinct().joinToString(" — ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown
                        )
                    }
                    if (event.venueNotes.isNotBlank()) {
                        Text("توضیحات محل برگزاری: ${event.venueNotes}", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                    }
                    if (event.capacityText.isNotBlank()) {
                        Text("ظرفیت: ${event.capacityText}", style = MaterialTheme.typography.labelMedium, color = TraditionalJade)
                    }
                    if (event.attendanceConditions.isNotBlank()) {
                        Text("شرایط حضور: ${event.attendanceConditions}", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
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
                            Text(
                                text = "ثبت‌نام به‌عنوان شرکت‌کننده یا اجراکننده",
                                fontWeight = FontWeight.Bold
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
                            ) { Text("لینک خارجی", color = DarkBrown) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (event.mapUrl.isNotBlank() && UrlUtils.isSafeWebUrl(event.mapUrl)) {
                            OutlinedButton(
                                onClick = { onOpenInAppUrl("نقشه ${event.location.ifBlank { event.title }}", event.mapUrl) },
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("مشاهده روی نقشه", color = DarkBrown) }
                        }
                        if (event.websiteUrl.isNotBlank() && UrlUtils.isSafeWebUrl(event.websiteUrl)) {
                            OutlinedButton(
                                onClick = { onOpenInAppUrl(event.title, event.websiteUrl) },
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("وب‌سایت رویداد", color = DarkBrown) }
                        }
                        if (event.videoLink.isNotBlank() && UrlUtils.isSafeWebUrl(event.videoLink)) {
                            OutlinedButton(
                                onClick = { onOpenInAppUrl("ویدئوی ${event.title}", UrlUtils.toAparatEmbedUrl(event.videoLink)) },
                                border = BorderStroke(1.dp, TraditionalJade),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("تماشای ویدئو", color = TraditionalJade) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (event.organizerPhone.isNotBlank()) {
                            OutlinedButton(
                                onClick = { UrlUtils.dialPhone(context, event.organizerPhone) },
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("تماس برگزارکننده", color = DarkBrown) }
                        }
                        if (event.supportPhone.isNotBlank()) {
                            OutlinedButton(
                                onClick = { UrlUtils.dialPhone(context, event.supportPhone) },
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("پشتیبانی رویداد", color = DarkBrown) }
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
                    Text("گالری تصاویر رویداد", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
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
                Text(
                    "کارگاه‌های متصل به این رویداد",
                    style = MaterialTheme.typography.titleMedium,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold,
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
                        Text(ws.title, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                        Text("${ws.instructor} • ${if (ws.free) "رایگان" else ws.priceText}", style = MaterialTheme.typography.bodySmall, color = DeepGold)
                    }
                }
            }
        }

        if (linkedProducts.isNotEmpty()) {
            item {
                Text(
                    "محصولات و خدمات مرتبط",
                    style = MaterialTheme.typography.titleMedium,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold,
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
                Text(
                    text = "ثبت‌نام به‌عنوان شرکت‌کننده یا اجراکننده — ${event.title}",
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = regName,
                        onValueChange = { regName = it; regError = null },
                        label = { Text("نام و نام خانوادگی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("event_detail_reg_name_input")
                    )
                    OutlinedTextField(
                        value = regPhone,
                        onValueChange = { regPhone = it; regError = null },
                        label = { Text("شماره تماس") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("event_detail_reg_phone_input")
                    )
                    OutlinedTextField(
                        value = regInstrument,
                        onValueChange = { regInstrument = it },
                        label = { Text("نقش / ساز یا سبک اجرایی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("event_detail_reg_instrument_input")
                    )
                    OutlinedTextField(
                        value = regDesc,
                        onValueChange = { regDesc = it; regError = null },
                        label = { Text("توضیحات، تشکل معرف یا عنوان قطعه") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("event_detail_reg_desc_input")
                    )
                    if (regError != null) {
                        Text(regError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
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
                ) { Text("ثبت نهایی") }
            },
            dismissButton = {
                TextButton(onClick = { showRegDialog = false }) { Text("انصراف", color = DeepGold) }
            }
        )
    }

    deniedNotice?.let { msg ->
        AlertDialog(
            onDismissRequest = { deniedNotice = null },
            containerColor = WarmWhite,
            title = { Text("محدودیت ثبت‌نام رویداد", color = DarkBrown, fontWeight = FontWeight.Bold) },
            text = { Text(msg, style = MaterialTheme.typography.bodyMedium, color = DarkBrown) },
            confirmButton = {
                if (!portalSession.authenticated) {
                    Button(
                        onClick = {
                            deniedNotice = null
                            onRequireAuth()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                    ) { Text("ورود / ثبت‌نام") }
                } else {
                    Button(
                        onClick = { deniedNotice = null },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                    ) { Text("متوجه شدم") }
                }
            },
            dismissButton = if (!portalSession.authenticated) {
                {
                    TextButton(onClick = { deniedNotice = null }) { Text("بستن", color = DeepGold) }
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
                .background(CreamBg)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("کارگاه موردنظر یافت نشد.", style = MaterialTheme.typography.titleMedium, color = DarkBrown)
        }
        return
    }

    val linkedEvent = events.firstOrNull { it.id == workshop.linkedEventId }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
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
                BetmoAccentBadge(text = if (workshop.free) "کارگاه رایگان" else "کارگاه تخصصی", accentColor = TraditionalJade)
                Text(workshop.title, style = MaterialTheme.typography.headlineSmall, color = WarmWhite, fontWeight = FontWeight.Bold)
                Text("مدرس: ${workshop.instructor} • ${if (workshop.free) "رایگان" else workshop.priceText}", style = MaterialTheme.typography.bodySmall, color = GoldLight)
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (workshop.dateText.isNotBlank() || workshop.location.isNotBlank()) {
                        Text("زمان و محل: ${workshop.dateText} ${workshop.timeText} • ${workshop.location}", style = MaterialTheme.typography.labelMedium, color = DeepGold, fontWeight = FontWeight.Bold)
                    }
                    if (workshop.capacity.isNotBlank()) {
                        Text("ظرفیت پذیرش: ${workshop.capacity}", style = MaterialTheme.typography.labelSmall, color = TraditionalJade)
                    }
                    if (workshop.conditions.isNotBlank()) {
                        Text("شرایط شرکت: ${workshop.conditions}", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                    }
                    if (workshop.description.isNotBlank()) {
                        Text(workshop.description, style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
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
                        Text("ثبت درخواست شرکت در کارگاه", fontWeight = FontWeight.Bold)
                    }
                    if (workshop.registrationLink.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onOpenInAppUrl(workshop.title, workshop.registrationLink) },
                            border = BorderStroke(1.dp, DeepGold),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("لینک ثبت‌نام تکمیلی", color = DarkBrown)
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
                        Text("رویداد اصلی مرتبط", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                        Text(linkedEvent.title, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                        Text("${linkedEvent.dateText} • ${linkedEvent.location}", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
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
            title = { Text("محدودیت ثبت‌نام کارگاه", color = DarkBrown, fontWeight = FontWeight.Bold) },
            text = { Text(msg, style = MaterialTheme.typography.bodyMedium, color = DarkBrown) },
            confirmButton = {
                if (!portalSession.authenticated) {
                    Button(
                        onClick = {
                            deniedNotice = null
                            onRequireAuth()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                    ) { Text("ورود / ثبت‌نام") }
                } else {
                    Button(
                        onClick = { deniedNotice = null },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                    ) { Text("متوجه شدم") }
                }
            },
            dismissButton = if (!portalSession.authenticated) {
                {
                    TextButton(onClick = { deniedNotice = null }) { Text("بستن", color = DeepGold) }
                }
            } else null
        )
    }
}

class OunBaManSectionState(
    initialBranchKey: String = "DARK",
    initialGenreKey: String = "folk",
    initialLayer: String = "MANTLE"
) {
    var selectedBranchKey by mutableStateOf(initialBranchKey)
    var expandedGenreKey by mutableStateOf(initialGenreKey)
    var selectedLayer by mutableStateOf(initialLayer)
}

@Composable
fun rememberOunBaManSectionState(): OunBaManSectionState = remember { OunBaManSectionState() }

fun LazyListScope.ounBaManItems(
    state: OunBaManSectionState,
    config: OunBaManConfig,
    campaigns: List<Campaign>,
    onOpenCampaign: (String) -> Unit,
    venues: List<Venue> = emptyList(),
    onOpenVenue: (String) -> Unit = {},
    onOpenBandPath: (BandSelectionPath) -> Unit = {},
    reduceMotion: Boolean = false
) {
    val selectedBranchKey = state.selectedBranchKey
    val expandedGenreKey = state.expandedGenreKey
    val selectedLayer = state.selectedLayer
    val activeBranch = config.branches.firstOrNull { it.key.equals(selectedBranchKey, true) }
        ?: config.branches.firstOrNull()
        ?: com.example.data.model.OunBaManBranchConfig(
            key = selectedBranchKey,
            title = "شاخه $selectedBranchKey",
            subtitle = "",
            description = ""
        )
    val branchColor = when (selectedBranchKey) {
        "RED" -> CampaignRed
        "GREEN" -> CampaignGreen
        "BLUE" -> CampaignBlue
        else -> CampaignDark
    }
    val relatedCampaigns = campaigns
        .distinctByNormalizedId { it.id }
        .filter {
            it.ounBaMan && it.colorCategory.equals(selectedBranchKey, true) && it.status == "ACTIVE"
        }

    item(key = "oun_hero") {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            shape = RoundedCornerShape(24.dp),
            color = CampaignDark,
            border = BorderStroke(1.4.dp, GoldLight)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (!reduceMotion) {
                    AutumnLeavesAccentCanvas(modifier = Modifier.matchParentSize())
                }
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BetmoAccentBadge(text = "یکپارچه در بخش گروه‌نوازی", accentColor = BandMantlePrimary)
                    Text(
                        text = normalizeOunBaManHeroTitle(config.heroTitle),
                        style = MaterialTheme.typography.headlineSmall,
                        color = WarmWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = config.heroSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = GoldLight
                    )
                }
            }
        }
    }

    item(key = "oun_layers_card") {
        BetmoLuxuryGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            shape = RoundedCornerShape(18.dp),
            borderStroke = BorderStroke(1.2.dp, BandMantlePrimary.copy(alpha = 0.45f))
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "ساختار یکپارچه زیست‌بوم موسیقی «اون با من» و گروه‌نوازی (هسته تا آب)",
                    style = MaterialTheme.typography.titleMedium,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        Triple("CORE", "هسته (Core)", DarkBrown),
                        Triple("MANTLE", config.mantleTitle.ifBlank { "گوشته (Mantle)" }, BandMantlePrimary),
                        Triple("CRUST", config.crustTitle.ifBlank { "پوسته (Crust)" }, BandCrustPrimary),
                        Triple("WATER", config.waterTitle.ifBlank { "آب (Water)" }, BandWaterPrimary)
                    ).forEach { (key, label, layerColor) ->
                        FilterChip(
                            selected = selectedLayer == key,
                            onClick = { state.selectedLayer = key },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = layerColor,
                                selectedLabelColor = WarmWhite
                            ),
                            modifier = Modifier.testTag("oun_layer_$key")
                        )
                    }
                }
                val layerText = when (selectedLayer) {
                    "CORE" -> "هسته (Core): مبانی بنیادی و نقطه آغاز یادگیری، کشف استعداد و ورود به شاخه‌های سنتی، پاپ، راک و محلی."
                    "CRUST" -> config.crustDescription
                    "WATER" -> config.waterDescription
                    else -> config.mantleDescription
                }
                val activePillar = BandCatalog.pillars.firstOrNull {
                    it.id.key.equals(selectedLayer, ignoreCase = true)
                }
                val boxTint = when (selectedLayer) {
                    "MANTLE" -> BandMantlePrimary.copy(alpha = 0.14f)
                    "CRUST" -> BandCrustPrimary.copy(alpha = 0.14f)
                    "WATER" -> BandWaterPrimary.copy(alpha = 0.14f)
                    else -> GoldLight.copy(alpha = 0.22f)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = boxTint,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = layerText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = DarkBrown
                        )
                        if (activePillar != null) {
                            Text(
                                text = "دسته‌بندی‌های ${activePillar.title} در این لایه:",
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                activePillar.categories.forEach { cat ->
                                    val firstSub = cat.subCategories.firstOrNull()
                                    val defaultAge = firstSub?.ageGroups?.firstOrNull()
                                        ?: cat.ageGroups.firstOrNull()
                                        ?: com.example.data.model.BandAgeGroup.ADULT
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            onOpenBandPath(
                                                BandSelectionPath(
                                                    pathId = BandCatalog.buildPathId(activePillar.id, cat.id, firstSub?.id, defaultAge),
                                                    pillarId = activePillar.id,
                                                    pillarTitle = activePillar.title,
                                                    categoryId = cat.id,
                                                    categoryTitle = cat.title,
                                                    subCategoryId = firstSub?.id,
                                                    subCategoryTitle = firstSub?.title,
                                                    ageGroup = defaultAge
                                                )
                                            )
                                        },
                                        label = { Text(cat.title, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("oun_band_cat_${activePillar.id.key}_${cat.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    item(key = "oun_branches_row") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("۴ شاخه رنگی پویش «اون با من»", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    "DARK" to "تیره (سبک‌ها)",
                    "RED" to "قرمز",
                    "GREEN" to "سبز",
                    "BLUE" to "آبی"
                ).forEach { (key, label) ->
                    val color = when (key) {
                        "RED" -> CampaignRed
                        "GREEN" -> CampaignGreen
                        "BLUE" -> CampaignBlue
                        else -> CampaignDark
                    }
                    FilterChip(
                        selected = selectedBranchKey == key,
                        onClick = { state.selectedBranchKey = key },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = color,
                            selectedLabelColor = WarmWhite
                        ),
                        modifier = Modifier.testTag("oun_branch_$key")
                    )
                }
            }
        }
    }

    item(key = "oun_active_branch_card") {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            shape = RoundedCornerShape(18.dp),
            color = WarmWhite,
            border = BorderStroke(1.4.dp, branchColor)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(activeBranch.title, style = MaterialTheme.typography.titleLarge, color = branchColor, fontWeight = FontWeight.Bold)
                if (activeBranch.subtitle.isNotBlank()) {
                    Text(activeBranch.subtitle, style = MaterialTheme.typography.bodyMedium, color = DarkBrown, fontWeight = FontWeight.SemiBold)
                }
                if (activeBranch.description.isNotBlank()) {
                    Text(activeBranch.description, style = MaterialTheme.typography.bodySmall, color = DeepGold)
                }
            }
        }
    }

    if (selectedBranchKey == "DARK") {
        item(key = "oun_dark_genres_header") {
            Text(
                "۶ شاخه سبک موسیقی در پویش تیره",
                style = MaterialTheme.typography.titleMedium,
                color = DarkBrown,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            )
        }
        items(SeedData.ounBaManDarkGenres, key = { "oun_genre_${it.key}" }) { genre ->
            val expanded = expandedGenreKey == genre.key
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .testTag("oun_dark_genre_${genre.key}"),
                shape = RoundedCornerShape(16.dp),
                onClick = { state.expandedGenreKey = if (expanded) "" else genre.key }
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(genre.title, style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                        if (genre.subLevels.isNotEmpty()) {
                            Surface(shape = RoundedCornerShape(8.dp), color = DarkBrown) {
                                Text(
                                    "${genre.subLevels.size} زیرشاخه",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldLight,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(genre.description, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                    if (genre.subLevels.isNotEmpty() && expanded) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            genre.subLevels.forEach { lvl ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = GoldLight.copy(alpha = 0.30f),
                                    border = BorderStroke(1.dp, DeepGold)
                                ) {
                                    Text(
                                        text = lvl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DarkBrown,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (relatedCampaigns.isNotEmpty()) {
        item(key = "oun_related_camps_header") {
            Text(
                "پویش‌های فعال مرتبط با این شاخه",
                style = MaterialTheme.typography.titleMedium,
                color = DarkBrown,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            )
        }
        items(relatedCampaigns, key = { "oun_camp_${it.id}" }) { camp ->
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                shape = RoundedCornerShape(16.dp),
                onClick = { onOpenCampaign(camp.id) }
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(camp.title, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                    Text(camp.summary, style = MaterialTheme.typography.bodySmall, color = DeepGold)
                }
            }
        }
    }

    if (venues.isNotEmpty()) {
        item(key = "oun_venues_header") {
            Text(
                text = "فضاهای اجرای مرتبط با زیست‌بوم اجرایی «اون با من»",
                style = MaterialTheme.typography.titleMedium,
                color = DarkBrown,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            )
        }
        items(venues.distinctByNormalizedId { it.id }.filter { it.active }.take(4), key = { "oun_ven_${it.id}" }) { v ->
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .testTag("oun_venue_${v.id}"),
                shape = RoundedCornerShape(16.dp),
                onClick = { onOpenVenue(v.id) }
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(v.name, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                    if (v.address.isNotBlank()) {
                        Text(v.address, style = MaterialTheme.typography.bodySmall, color = DeepGold)
                    }
                }
            }
        }
    }
}

@Composable
fun OunBaManEmbeddedSection(
    config: OunBaManConfig,
    campaigns: List<Campaign>,
    onOpenCampaign: (String) -> Unit,
    venues: List<Venue> = emptyList(),
    onOpenVenue: (String) -> Unit = {},
    onOpenBandPath: (BandSelectionPath) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var selectedBranchKey by remember { mutableStateOf("DARK") }
    var expandedGenreKey by remember { mutableStateOf("folk") }
    var selectedLayer by remember { mutableStateOf("MANTLE") }

    val activeBranch = config.branches.firstOrNull { it.key.equals(selectedBranchKey, true) }
        ?: config.branches.firstOrNull()
        ?: com.example.data.model.OunBaManBranchConfig(
            key = selectedBranchKey,
            title = "شاخه $selectedBranchKey",
            subtitle = "",
            description = ""
        )
    val branchColor = when (selectedBranchKey) {
        "RED" -> CampaignRed
        "GREEN" -> CampaignGreen
        "BLUE" -> CampaignBlue
        else -> CampaignDark
    }
    val relatedCampaigns = campaigns
        .distinctByNormalizedId { it.id }
        .filter {
            it.ounBaMan && it.colorCategory.equals(selectedBranchKey, true) && it.status == "ACTIVE"
        }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp)
            .testTag("oun_ba_man_embedded_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = CampaignDark,
            border = BorderStroke(1.4.dp, GoldLight)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (!reduceMotion) {
                    AutumnLeavesAccentCanvas(modifier = Modifier.matchParentSize())
                }
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BetmoAccentBadge(text = "یکپارچه در بخش گروه‌نوازی", accentColor = BandMantlePrimary)
                    Text(
                        text = normalizeOunBaManHeroTitle(config.heroTitle),
                        style = MaterialTheme.typography.headlineSmall,
                        color = WarmWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = config.heroSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = GoldLight
                    )
                }
            }
        }

        BetmoLuxuryGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            borderStroke = BorderStroke(1.2.dp, BandMantlePrimary.copy(alpha = 0.45f))
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "ساختار یکپارچه زیست‌بوم موسیقی «اون با من» و گروه‌نوازی (هسته تا آب)",
                    style = MaterialTheme.typography.titleMedium,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        Triple("CORE", "هسته (Core)", DarkBrown),
                        Triple("MANTLE", config.mantleTitle.ifBlank { "گوشته (Mantle)" }, BandMantlePrimary),
                        Triple("CRUST", config.crustTitle.ifBlank { "پوسته (Crust)" }, BandCrustPrimary),
                        Triple("WATER", config.waterTitle.ifBlank { "آب (Water)" }, BandWaterPrimary)
                    ).forEach { (key, label, layerColor) ->
                        FilterChip(
                            selected = selectedLayer == key,
                            onClick = { selectedLayer = key },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = layerColor,
                                selectedLabelColor = WarmWhite
                            ),
                            modifier = Modifier.testTag("oun_layer_$key")
                        )
                    }
                }
                val layerText = when (selectedLayer) {
                    "CORE" -> "هسته (Core): مبانی بنیادی و نقطه آغاز یادگیری، کشف استعداد و ورود به شاخه‌های سنتی، پاپ، راک و محلی."
                    "CRUST" -> config.crustDescription
                    "WATER" -> config.waterDescription
                    else -> config.mantleDescription
                }
                val activePillar = BandCatalog.pillars.firstOrNull {
                    it.id.key.equals(selectedLayer, ignoreCase = true)
                }
                val boxTint = when (selectedLayer) {
                    "MANTLE" -> BandMantlePrimary.copy(alpha = 0.14f)
                    "CRUST" -> BandCrustPrimary.copy(alpha = 0.14f)
                    "WATER" -> BandWaterPrimary.copy(alpha = 0.14f)
                    else -> GoldLight.copy(alpha = 0.22f)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = boxTint,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = layerText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = DarkBrown
                        )
                        if (activePillar != null) {
                            Text(
                                text = "دسته‌بندی‌های ${activePillar.title} در این لایه:",
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                activePillar.categories.forEach { cat ->
                                    val firstSub = cat.subCategories.firstOrNull()
                                    val defaultAge = firstSub?.ageGroups?.firstOrNull()
                                        ?: cat.ageGroups.firstOrNull()
                                        ?: com.example.data.model.BandAgeGroup.ADULT
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            onOpenBandPath(
                                                BandSelectionPath(
                                                    pathId = BandCatalog.buildPathId(activePillar.id, cat.id, firstSub?.id, defaultAge),
                                                    pillarId = activePillar.id,
                                                    pillarTitle = activePillar.title,
                                                    categoryId = cat.id,
                                                    categoryTitle = cat.title,
                                                    subCategoryId = firstSub?.id,
                                                    subCategoryTitle = firstSub?.title,
                                                    ageGroup = defaultAge
                                                )
                                            )
                                        },
                                        label = { Text(cat.title, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("oun_band_cat_${activePillar.id.key}_${cat.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("۴ شاخه رنگی پویش «اون با من»", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    "DARK" to "تیره (سبک‌ها)",
                    "RED" to "قرمز",
                    "GREEN" to "سبز",
                    "BLUE" to "آبی"
                ).forEach { (key, label) ->
                    val color = when (key) {
                        "RED" -> CampaignRed
                        "GREEN" -> CampaignGreen
                        "BLUE" -> CampaignBlue
                        else -> CampaignDark
                    }
                    FilterChip(
                        selected = selectedBranchKey == key,
                        onClick = { selectedBranchKey = key },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = color,
                            selectedLabelColor = WarmWhite
                        ),
                        modifier = Modifier.testTag("oun_branch_$key")
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = WarmWhite,
            border = BorderStroke(1.4.dp, branchColor)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(activeBranch.title, style = MaterialTheme.typography.titleLarge, color = branchColor, fontWeight = FontWeight.Bold)
                if (activeBranch.subtitle.isNotBlank()) {
                    Text(activeBranch.subtitle, style = MaterialTheme.typography.bodyMedium, color = DarkBrown, fontWeight = FontWeight.SemiBold)
                }
                if (activeBranch.description.isNotBlank()) {
                    Text(activeBranch.description, style = MaterialTheme.typography.bodySmall, color = DeepGold)
                }
            }
        }

        if (selectedBranchKey == "DARK") {
            Text(
                "۶ شاخه سبک موسیقی در پویش تیره",
                style = MaterialTheme.typography.titleMedium,
                color = DarkBrown,
                fontWeight = FontWeight.Bold
            )
            SeedData.ounBaManDarkGenres.forEach { genre ->
                val expanded = expandedGenreKey == genre.key
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("oun_dark_genre_${genre.key}"),
                    shape = RoundedCornerShape(16.dp),
                    onClick = { expandedGenreKey = if (expanded) "" else genre.key }
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(genre.title, style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                            if (genre.subLevels.isNotEmpty()) {
                                Surface(shape = RoundedCornerShape(8.dp), color = DarkBrown) {
                                    Text(
                                        "${genre.subLevels.size} زیرشاخه",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldLight,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(genre.description, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                        if (genre.subLevels.isNotEmpty() && expanded) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                genre.subLevels.forEach { lvl ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = GoldLight.copy(alpha = 0.30f),
                                        border = BorderStroke(1.dp, DeepGold)
                                    ) {
                                        Text(
                                            text = lvl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DarkBrown,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (relatedCampaigns.isNotEmpty()) {
            Text(
                "پویش‌های فعال مرتبط با این شاخه",
                style = MaterialTheme.typography.titleMedium,
                color = DarkBrown,
                fontWeight = FontWeight.Bold
            )
            relatedCampaigns.forEach { camp ->
                BetmoLuxuryGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    onClick = { onOpenCampaign(camp.id) }
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(camp.title, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                        Text(camp.summary, style = MaterialTheme.typography.bodySmall, color = DeepGold)
                    }
                }
            }
        }

        if (venues.isNotEmpty()) {
            Text(
                text = "فضاهای اجرای مرتبط با زیست‌بوم اجرایی «اون با من»",
                style = MaterialTheme.typography.titleMedium,
                color = DarkBrown,
                fontWeight = FontWeight.Bold
            )
            venues.distinctByNormalizedId { it.id }.filter { it.active }.take(4).forEach { v ->
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("oun_venue_${v.id}"),
                    shape = RoundedCornerShape(16.dp),
                    onClick = { onOpenVenue(v.id) }
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(v.name, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                        if (v.address.isNotBlank()) {
                            Text(v.address, style = MaterialTheme.typography.bodySmall, color = DeepGold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OunBaManScreen(
    config: OunBaManConfig,
    campaigns: List<Campaign>,
    contactSettings: ContactSettings,
    onOpenCampaign: (String) -> Unit,
    onOpenContact: () -> Unit,
    venues: List<Venue> = emptyList(),
    onOpenVenue: (String) -> Unit = {},
    onOpenBandPath: (BandSelectionPath) -> Unit = {}
) {
    val reduceMotion = LocalReduceMotion.current
    val sectionState = rememberOunBaManSectionState()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .testTag("oun_ba_man_screen"),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ounBaManItems(
            state = sectionState,
            config = config,
            campaigns = campaigns,
            onOpenCampaign = onOpenCampaign,
            venues = venues,
            onOpenVenue = onOpenVenue,
            onOpenBandPath = onOpenBandPath,
            reduceMotion = reduceMotion
        )
        item {
            BetmoContactFooter(
                contactSettings = contactSettings,
                onOpenContactPage = onOpenContact,
                modifier = Modifier.widthIn(max = 760.dp)
            )
            Spacer(Modifier.height(72.dp))
        }
    }
}

@Composable
private fun AutumnLeavesAccentCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val leaves = listOf(
            Offset(w * 0.14f, h * 0.24f) to Color(0xFFD4A017).copy(alpha = 0.18f),
            Offset(w * 0.85f, h * 0.32f) to Color(0xFFB3392A).copy(alpha = 0.18f),
            Offset(w * 0.72f, h * 0.76f) to Color(0xFFD4A017).copy(alpha = 0.14f)
        )
        leaves.forEach { (pt, color) ->
            val path = Path().apply {
                moveTo(pt.x, pt.y - 16f)
                quadraticTo(pt.x + 18f, pt.y - 4f, pt.x, pt.y + 18f)
                quadraticTo(pt.x - 18f, pt.y - 4f, pt.x, pt.y - 16f)
                close()
            }
            drawPath(path = path, color = color)
        }
    }
}
