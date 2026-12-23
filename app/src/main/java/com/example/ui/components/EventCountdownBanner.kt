package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.CountdownScope
import com.example.data.model.EventCountdownTimer
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.HomeEventsDisplayConfig
import com.example.data.model.MusicEvent
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.MokNavySlate
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.rememberMokResolvedColors
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar
import com.example.util.PosterMediaValidator
import com.example.util.ServerClock
import com.example.util.UrlUtils
import kotlinx.coroutines.delay

fun resolveVisibleCountdownTimers(
    timers: List<EventCountdownTimer>,
    events: List<MusicEvent>,
    scopeKey: String,
    nowMs: Long,
    homeConfig: HomeEventsDisplayConfig?,
    isHomePlacement: Boolean
): List<EventCountdownTimer> {
    if (isHomePlacement && homeConfig != null && !homeConfig.showHomeWidget) {
        return emptyList()
    }
    val eventsById = events.associateBy { it.id }
    val filtered = timers.filter { timer ->
        if (timer.id.equals("timer_band_showcase", ignoreCase = true) ||
            timer.title.contains("همایش گروه‌نوازی پاییزه و باشگاهی") ||
            timer.displayTitle.contains("همایش گروه‌نوازی پاییزه و باشگاهی")
        ) {
            return@filter false
        }
        val linked = if (timer.eventId.isNotBlank()) eventsById[timer.eventId] else null
        if (linked == null && timer.eventId.isNotBlank() && events.isNotEmpty() && isHomePlacement) {
            return@filter false
        }
        timer.shouldDisplayAt(nowMs = nowMs, linkedEvent = linked, forHome = isHomePlacement) &&
            timer.matchesScope(scopeKey)
    }

    val primaryId = homeConfig?.primaryEventId.orEmpty().trim()
    val sorted = filtered.sortedWith(
        compareBy<EventCountdownTimer>(
            { !(primaryId.isNotBlank() && (it.eventId == primaryId || it.id == primaryId)) },
            {
                val linked = eventsById[it.eventId]
                linked?.effectiveLifecycleStatus(nowMs) == EventLifecycleStatus.CANCELLED
            },
            { it.remainingAt(nowMs).isExpired },
            { it.targetEpochMs },
            { it.sortOrder }
        )
    )
    if (sorted.isNotEmpty()) return sorted

    // Fallback: if homeConfig picks a published event with future startEpochMs even without standalone timer entry
    if (isHomePlacement && homeConfig != null && primaryId.isNotBlank()) {
        val primaryEv = eventsById[primaryId]
        if (primaryEv != null && primaryEv.isVisibleToPublic(nowMs) && primaryEv.startEpochMs > 0L) {
            return listOf(
                EventCountdownTimer(
                    id = "auto_${primaryEv.id}",
                    title = primaryEv.title,
                    displayTitle = primaryEv.title,
                    subText = primaryEv.resolvedShortSummary(),
                    eventDateText = primaryEv.resolvedDateText(),
                    eventTimeText = primaryEv.resolvedTimeText(),
                    targetEpochMs = primaryEv.startEpochMs,
                    description = primaryEv.description,
                    location = primaryEv.location,
                    contactPhone = primaryEv.organizerPhone.ifBlank { primaryEv.supportPhone },
                    ticketUrl = primaryEv.ticketUrl,
                    registrationUrl = primaryEv.registrationLink,
                    posterUrl = primaryEv.imageUrl,
                    categoryScope = CountdownScope.ALL.key,
                    active = true,
                    eventId = primaryEv.id
                )
            )
        }
    }
    return emptyList()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventCountdownBanner(
    timers: List<EventCountdownTimer>,
    scopeKey: String = CountdownScope.ALL.key,
    onOpenTicketUrl: (title: String, url: String) -> Unit = { _, _ -> },
    onOpenAllEvents: (() -> Unit)? = null,
    overrideNowMs: Long? = null,
    modifier: Modifier = Modifier,
    events: List<MusicEvent> = emptyList(),
    homeConfig: HomeEventsDisplayConfig? = null,
    isHomePlacement: Boolean = false,
    onOpenEventDetails: ((String) -> Unit)? = null,
    onOpenRegistrationUrl: ((String, String) -> Unit)? = null,
    compact: Boolean = false
) {
    val context = LocalContext.current
    var liveNowMs by remember(overrideNowMs) {
        mutableLongStateOf(overrideNowMs ?: ServerClock.nowMs())
    }
    LaunchedEffect(overrideNowMs) {
        if (overrideNowMs != null) {
            liveNowMs = overrideNowMs
        } else {
            while (true) {
                liveNowMs = ServerClock.nowMs()
                delay(1_000L)
            }
        }
    }

    val matchingTimers = remember(timers, events, scopeKey, liveNowMs, homeConfig, isHomePlacement) {
        resolveVisibleCountdownTimers(
            timers = timers,
            events = events,
            scopeKey = scopeKey,
            nowMs = liveNowMs,
            homeConfig = homeConfig,
            isHomePlacement = isHomePlacement
        )
    }

    if (matchingTimers.isEmpty()) return

    var selectedTimerId by remember(matchingTimers.map { it.id }) {
        mutableStateOf(matchingTimers.first().id)
    }
    val selectedTimer = matchingTimers.firstOrNull { it.id == selectedTimerId } ?: matchingTimers.first()
    val linkedEvent = remember(events, selectedTimer.eventId) {
        if (selectedTimer.eventId.isBlank()) null else events.firstOrNull { it.id == selectedTimer.eventId }
    }
    val lifecycleStatus = linkedEvent?.effectiveLifecycleStatus(liveNowMs)
    val isCancelled = lifecycleStatus == EventLifecycleStatus.CANCELLED
    val effectiveTargetMs = linkedEvent?.startEpochMs?.takeIf { it > 0L } ?: selectedTimer.targetEpochMs
    val effectiveTimer = if (effectiveTargetMs != selectedTimer.targetEpochMs) {
        selectedTimer.copy(targetEpochMs = effectiveTargetMs)
    } else {
        selectedTimer
    }
    val remaining = effectiveTimer.remainingAt(liveNowMs)
    var detailsExpanded by remember(selectedTimer.id) { mutableStateOf(false) }

    val resolvedTitle = selectedTimer.resolvedTitle().ifBlank { linkedEvent?.title.orEmpty() }
    val resolvedSubText = selectedTimer.resolvedSubText().ifBlank { linkedEvent?.resolvedShortSummary().orEmpty() }
    val resolvedPoster = (linkedEvent?.imageUrl?.ifBlank { selectedTimer.posterUrl } ?: selectedTimer.posterUrl).trim()
    val resolvedLocation = (linkedEvent?.location?.ifBlank { selectedTimer.location } ?: selectedTimer.location).trim()
    val resolvedDate = (linkedEvent?.resolvedDateText()?.ifBlank { selectedTimer.eventDateText } ?: selectedTimer.eventDateText).trim()
    val resolvedTime = (linkedEvent?.resolvedTimeText()?.ifBlank { selectedTimer.eventTimeText } ?: selectedTimer.eventTimeText).trim()
    val resolvedTicketUrl = (linkedEvent?.ticketUrl?.ifBlank { selectedTimer.ticketUrl } ?: selectedTimer.ticketUrl).trim()
    val resolvedRegUrl = (linkedEvent?.registrationLink?.ifBlank { selectedTimer.registrationUrl } ?: selectedTimer.registrationUrl).trim()
    val resolvedPhone = (linkedEvent?.organizerPhone?.ifBlank { selectedTimer.contactPhone } ?: selectedTimer.contactPhone).trim()

    val showPoster = homeConfig?.showPoster ?: true
    val showShortDesc = homeConfig?.showShortDescription ?: true
    val showLocation = homeConfig?.showLocation ?: isHomePlacement
    val showTicketBtn = homeConfig?.showTicketButton ?: true
    val showRegBtn = homeConfig?.showRegistrationButton ?: true
    val showDetailsBtn = homeConfig?.showDetailsButton ?: true
    val blockOrder = homeConfig?.infoBlockOrder?.takeIf { it.isNotEmpty() }
        ?: listOf("POSTER", "COUNTDOWN", "DESCRIPTION", "LOCATION", "ACTIONS")

    val bannerColors = rememberMokResolvedColors(
        componentId = "event_countdown_banner_card",
        sectionId = com.example.ui.theme.MokThemeSections.WORKSHOPS,
        defaultContainerColor = MokMidnight,
        defaultBackgroundColor = MokDeepNavy,
        defaultTitleColor = WarmWhite,
        defaultSubtitleColor = GoldLight,
        defaultTextColor = WarmWhite,
        defaultBorderColor = GoldAccent,
        defaultIconColor = MokMidnight
    )
    val bannerBg = if (bannerColors.hasSurfaceOverride || bannerColors.hasBackgroundOverride) bannerColors.containerColor else MokMidnight
    val bannerBorder = if (bannerColors.hasBorderOverride) androidx.compose.ui.graphics.SolidColor(bannerColors.borderColor) else MetallicGoldBrush
    val bannerGrad = bannerColors.surfaceGradientBrush()
        ?: if (bannerColors.hasSurfaceOverride || bannerColors.hasBackgroundOverride) {
            Brush.verticalGradient(listOf(bannerColors.containerColor, bannerColors.containerSecondaryColor))
        } else {
            Brush.verticalGradient(listOf(MokMidnight, MokDeepNavy, MokMidnight))
        }
    val bannerSubtitleColor = if (bannerColors.hasSubtitleOverride || bannerColors.hasSurfaceOverride) bannerColors.subtitleColor else GoldLight
    val bannerTitleColor = if (bannerColors.hasTitleOverride || bannerColors.hasSurfaceOverride) bannerColors.titleColor else WarmWhite
    val bannerIconBadgeBg = when {
        isCancelled -> StageBurgundy
        bannerColors.hasButtonOverride -> bannerColors.buttonColor
        else -> GoldAccent
    }
    val bannerIconTint = when {
        isCancelled -> WarmWhite
        bannerColors.hasIconOverride -> bannerColors.iconTintColor
        else -> MokMidnight
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("event_countdown_banner"),
        shape = RoundedCornerShape(if (compact) 15.dp else 18.dp),
        color = bannerBg,
        border = BorderStroke(1.5.dp, bannerBorder),
        shadowElevation = if (compact) 3.dp else 5.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(bannerGrad)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (compact) 10.dp else 12.dp)
                    .testTag("event_countdown_card_${selectedTimer.id}"),
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (compact) 28.dp else 32.dp)
                                .clip(RoundedCornerShape(if (compact) 8.dp else 10.dp))
                                .background(bannerIconBadgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = "شمارش معکوس رویداد",
                                tint = bannerIconTint,
                                modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            MokText(
                                text = "شمارش معکوس رویداد",
                                style = MaterialTheme.typography.labelSmall,
                                color = bannerSubtitleColor,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = resolvedTitle,
                                style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                                color = bannerTitleColor,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }

                    when {
                        isCancelled -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StageBurgundy,
                                border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.6f)),
                                modifier = Modifier.testTag("countdown_cancelled_badge")
                            ) {
                                MokText(
                                    text = "لغو شده",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmWhite,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        remaining.isExpired -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StageBurgundy,
                                border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.6f)),
                                modifier = Modifier.testTag("countdown_expired_badge")
                            ) {
                                MokText(
                                    text = selectedTimer.expiredMessage.ifBlank { "این رویداد به پایان رسید" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmWhite,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        else -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = GoldAccent.copy(alpha = 0.20f),
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f))
                            ) {
                                MokText(
                                    text = CountdownScope.fromRaw(selectedTimer.categoryScope).titleFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldLight,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                if (matchingTimers.size > 1) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        matchingTimers.forEach { item ->
                            FilterChip(
                                selected = item.id == selectedTimer.id,
                                onClick = { selectedTimerId = item.id },
                                label = { MokText(item.resolvedTitle(), maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldAccent,
                                    selectedLabelColor = MokMidnight,
                                    containerColor = MokNavySlate,
                                    labelColor = WarmWhite
                                ),
                                modifier = Modifier.testTag("timer_chip_${item.id}")
                            )
                        }
                    }
                }

                if (isCancelled) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StageBurgundy.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, StageBurgundy)
                    ) {
                        MokText(
                            text = selectedTimer.cancelledMessage.ifBlank { "این رویداد توسط برگزارکننده لغو شده است." },
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmWhite,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                blockOrder.forEach { blockKey ->
                    when (blockKey) {
                        "POSTER" -> {
                            if (showPoster && resolvedPoster.isNotBlank() && PosterMediaValidator.isSafePosterUrl(resolvedPoster)) {
                                AsyncImage(
                                    model = resolvedPoster,
                                    contentDescription = "پوستر $resolvedTitle",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(128.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                        }
                        "COUNTDOWN" -> {
                            if (!isCancelled) {
                                val unitSpecs = buildList {
                                    if (selectedTimer.showDays) add(Triple(remaining.days.coerceAtLeast(0L), "روز", "countdown_days"))
                                    if (selectedTimer.showHours) add(Triple(remaining.hours.coerceAtLeast(0L), "ساعت", "countdown_hours"))
                                    if (selectedTimer.showMinutes) add(Triple(remaining.minutes.coerceAtLeast(0L), "دقیقه", "countdown_minutes"))
                                    if (selectedTimer.showSeconds) add(Triple(remaining.seconds.coerceAtLeast(0L), "ثانیه", "countdown_seconds"))
                                }
                                if (unitSpecs.isNotEmpty()) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 6.dp)
                                        ) {
                                            unitSpecs.forEach { (value, label, tag) ->
                                                CountdownUnitCell(
                                                    value = value,
                                                    label = label,
                                                    tag = tag,
                                                    expired = remaining.isExpired,
                                                    compact = compact,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        "DESCRIPTION" -> {
                            if (showShortDesc && resolvedSubText.isNotBlank()) {
                                MokText(
                                    text = resolvedSubText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmWhite.copy(alpha = 0.90f)
                                )
                            }
                        }
                        "LOCATION" -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (resolvedDate.isNotBlank() || resolvedTime.isNotBlank() || (showLocation && resolvedLocation.isNotBlank())) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = GoldLight,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        val metaText = buildList {
                                            val dt = listOf(resolvedDate, resolvedTime).filter { it.isNotBlank() }.joinToString(" • ")
                                            if (dt.isNotBlank()) add(dt)
                                            if (showLocation && resolvedLocation.isNotBlank()) add(resolvedLocation)
                                        }.joinToString(" | ")
                                        MokText(
                                            text = metaText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = WarmWhite.copy(alpha = 0.92f),
                                            fontWeight = FontWeight.Normal
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }

                                TextButton(
                                    onClick = { detailsExpanded = !detailsExpanded },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("countdown_details_toggle")
                                ) {
                                    MokText(
                                        text = if (detailsExpanded) "بستن جزئیات" else "جزئیات رویداد",
                                        color = GoldLight,
                                        fontWeight = FontWeight.Normal
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = if (detailsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = if (detailsExpanded) "بستن جزئیات رویداد" else "نمایش جزئیات رویداد",
                                        tint = GoldLight
                                    )
                                }
                            }
                        }
                        "ACTIONS" -> {
                            if (showDetailsBtn && linkedEvent != null && onOpenEventDetails != null) {
                                Button(
                                    onClick = { onOpenEventDetails(linkedEvent.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = MokMidnight),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("home_event_details_btn")
                                ) {
                                    Icon(Icons.Default.Info, contentDescription = null, tint = MokMidnight, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    MokText("مشاهده جزئیات کامل رویداد", fontWeight = FontWeight.Normal)
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = detailsExpanded) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CreamBg,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("countdown_details_panel")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (resolvedLocation.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = "مکان رویداد",
                                        tint = DeepGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    MokText(
                                        text = "مکان: $resolvedLocation",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                            if (selectedTimer.description.isNotBlank()) {
                                MokText(
                                    text = selectedTimer.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (resolvedPhone.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { UrlUtils.dialPhone(context, resolvedPhone) },
                                        border = BorderStroke(1.dp, DeepGold),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DarkBrown),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("countdown_phone_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Call,
                                            contentDescription = "تماس با هماهنگی رویداد",
                                            tint = DeepGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        MokText(resolvedPhone, fontWeight = FontWeight.Normal)
                                    }
                                }
                                if (showTicketBtn && resolvedTicketUrl.isNotBlank() && UrlUtils.isSafeWebUrl(resolvedTicketUrl)) {
                                    OutlinedButton(
                                        onClick = { onOpenTicketUrl(resolvedTitle, resolvedTicketUrl) },
                                        border = BorderStroke(1.dp, MokDeepNavy),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MokDeepNavy),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("countdown_ticket_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = "لینک رویداد یا تهیه بلیت",
                                            tint = MokDeepNavy,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        MokText("لینک ثبت‌نام / بلیت", fontWeight = FontWeight.Normal)
                                    }
                                }
                            }
                            if (showRegBtn && resolvedRegUrl.isNotBlank() && UrlUtils.isSafeWebUrl(resolvedRegUrl) && onOpenRegistrationUrl != null) {
                                OutlinedButton(
                                    onClick = { onOpenRegistrationUrl("ثبت‌نام $resolvedTitle", resolvedRegUrl) },
                                    border = BorderStroke(1.dp, DeepGold),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    MokText("لینک مستقیم ثبت‌نام رویداد", color = TextPrimary, fontWeight = FontWeight.Normal)
                                }
                            }
                            if (onOpenAllEvents != null) {
                                OutlinedButton(
                                    onClick = onOpenAllEvents,
                                    border = BorderStroke(1.dp, GoldAccent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("countdown_all_events_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EventAvailable,
                                        contentDescription = null,
                                        tint = DeepGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    MokText("مشاهده برنامه‌ها و رویدادها", color = TextPrimary, fontWeight = FontWeight.Normal)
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
private fun CountdownUnitCell(
    value: Long,
    label: String,
    tag: String,
    expired: Boolean,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val formatted = value.coerceAtLeast(0L).toString().padStart(2, '0')
    Surface(
        modifier = modifier.height(if (compact) 46.dp else 60.dp),
        shape = RoundedCornerShape(if (compact) 9.dp else 12.dp),
        color = if (expired) MokNavySlate.copy(alpha = 0.65f) else MokNavySlate,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = if (expired) 0.30f else 0.72f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 3.dp, vertical = if (compact) 3.dp else 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            MokText(
                text = formatted,
                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                color = if (expired) WarmWhite.copy(alpha = 0.65f) else GoldLight,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag(tag)
            )
            MokText(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = WarmWhite.copy(alpha = 0.88f),
                textAlign = TextAlign.Center
            )
        }
    }
}

fun formatCompactClock(rem: com.example.data.model.CountdownRemaining): String {
    val d = rem.days.coerceAtLeast(0L).toString().padStart(2, '0')
    val h = rem.hours.coerceAtLeast(0L).toString().padStart(2, '0')
    val m = rem.minutes.coerceAtLeast(0L).toString().padStart(2, '0')
    val s = rem.seconds.coerceAtLeast(0L).toString().padStart(2, '0')
    return if (rem.days > 0L) "$d:$h:$m:$s" else "$h:$m:$s"
}

@Composable
fun SlimCampaignCountdownStrip(
    timers: List<EventCountdownTimer>,
    onOpenCampaign: (String) -> Unit,
    onOpenAllCampaigns: () -> Unit,
    overrideNowMs: Long? = null,
    modifier: Modifier = Modifier
) {
    var liveNowMs by remember(overrideNowMs) {
        mutableLongStateOf(overrideNowMs ?: ServerClock.nowMs())
    }
    LaunchedEffect(overrideNowMs) {
        if (overrideNowMs != null) {
            liveNowMs = overrideNowMs
        } else {
            while (true) {
                liveNowMs = ServerClock.nowMs()
                delay(1_000L)
            }
        }
    }

    val activeCampaignTimers = remember(timers, liveNowMs) {
        timers.filter { timer ->
            val isCampaignScope = CountdownScope.fromRaw(timer.categoryScope) == CountdownScope.CAMPAIGNS ||
                timer.resolvedCampaignId().isNotBlank()
            val notExpired = !timer.remainingAt(liveNowMs).isExpired
            val displayStarted = timer.displayStartEpochMs <= 0L || liveNowMs >= timer.displayStartEpochMs
            timer.active && isCampaignScope && notExpired && displayStarted
        }.sortedWith(compareBy<EventCountdownTimer>({ it.targetEpochMs }, { it.sortOrder }))
    }

    if (activeCampaignTimers.isEmpty()) return

    var activeIndex by remember(activeCampaignTimers.size) { mutableIntStateOf(0) }
    val safeIndex = activeIndex.coerceIn(0, activeCampaignTimers.lastIndex)
    val selected = activeCampaignTimers[safeIndex]
    val remaining = selected.remainingAt(liveNowMs)
    val targetCampId = selected.resolvedCampaignId()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clickable {
                if (targetCampId.isNotBlank()) onOpenCampaign(targetCampId) else onOpenAllCampaigns()
            }
            .testTag("global_campaign_countdown_strip"),
        shape = RoundedCornerShape(12.dp),
        color = MokMidnight,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.72f)),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = "ساعت‌شمار پویش فعال",
                tint = GoldAccent,
                modifier = Modifier.size(16.dp)
            )
            MokText(
                text = selected.resolvedTitle(),
                style = MaterialTheme.typography.labelMedium,
                color = WarmWhite,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (activeCampaignTimers.size > 1) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MokNavySlate,
                    border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .clickable { activeIndex = (safeIndex + 1) % activeCampaignTimers.size }
                        .testTag("campaign_countdown_next_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "پویش بعدی",
                            tint = GoldLight,
                            modifier = Modifier.size(13.dp)
                        )
                        MokText(
                            text = "${safeIndex + 1}/${activeCampaignTimers.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldLight
                        )
                    }
                }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = GoldAccent.copy(alpha = 0.18f),
                    border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.75f))
                ) {
                    MokText(
                        text = formatCompactClock(remaining),
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("campaign_countdown_clock")
                    )
                }
            }
        }
    }
}

@Composable
fun SlimEventCountdownBar(
    timers: List<EventCountdownTimer>,
    events: List<MusicEvent> = emptyList(),
    scopeKey: String = CountdownScope.MUSIC_NIGHTS.key,
    onOpenEventDetails: (String) -> Unit = {},
    overrideNowMs: Long? = null,
    modifier: Modifier = Modifier
) {
    var liveNowMs by remember(overrideNowMs) {
        mutableLongStateOf(overrideNowMs ?: ServerClock.nowMs())
    }
    LaunchedEffect(overrideNowMs) {
        if (overrideNowMs != null) {
            liveNowMs = overrideNowMs
        } else {
            while (true) {
                liveNowMs = ServerClock.nowMs()
                delay(1_000L)
            }
        }
    }

    val visibleTimers = remember(timers, events, scopeKey, liveNowMs) {
        resolveVisibleCountdownTimers(
            timers = timers,
            events = events,
            scopeKey = scopeKey,
            nowMs = liveNowMs,
            homeConfig = null,
            isHomePlacement = false
        ).filter { !it.remainingAt(liveNowMs).isExpired }
    }
    if (visibleTimers.isEmpty()) return

    var activeIndex by remember(visibleTimers.size) { mutableIntStateOf(0) }
    val safeIdx = activeIndex.coerceIn(0, visibleTimers.lastIndex)
    val selected = visibleTimers[safeIdx]
    val remaining = selected.remainingAt(liveNowMs)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (selected.eventId.isNotBlank()) {
                    Modifier.clickable { onOpenEventDetails(selected.eventId) }
                } else Modifier
            )
            .testTag("slim_event_countdown_bar"),
        shape = RoundedCornerShape(12.dp),
        color = MokMidnight,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = "شمارش معکوس رویداد",
                tint = GoldAccent,
                modifier = Modifier.size(16.dp)
            )
            MokText(
                text = selected.resolvedTitle(),
                style = MaterialTheme.typography.labelMedium,
                color = WarmWhite,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (visibleTimers.size > 1) {
                IconButton(
                    onClick = { activeIndex = (safeIdx + 1) % visibleTimers.size },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = "رویداد بعدی",
                        tint = GoldLight,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = GoldAccent.copy(alpha = 0.2f),
                    border = BorderStroke(0.8.dp, GoldAccent)
                ) {
                    MokText(
                        text = formatCompactClock(remaining),
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}
