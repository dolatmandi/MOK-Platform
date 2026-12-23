package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.EventApplicationStatus
import com.example.data.model.EventBannerConfig
import com.example.data.model.EventCalendarEntry
import com.example.data.model.EventParticipationRole
import com.example.data.model.EventRegistrationApplication
import com.example.data.model.MokEventKey
import com.example.data.model.MusicEvent
import com.example.data.model.PortalAuthSession
import com.example.ui.cms.mokCmsText
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar
import com.example.util.PosterMediaValidator
import com.example.util.ServerClock
import java.util.Calendar
import java.util.TimeZone

@DrawableRes
fun defaultDrawableForMokEvent(eventKey: MokEventKey): Int = when (eventKey) {
    MokEventKey.ORG_MUSIC_EVENTS -> R.drawable.img_venue_hall_stage
    MokEventKey.FREE_THINKING_CHAIRS -> R.drawable.img_event_free_thinking_hall
    MokEventKey.OUN_BA_MAN -> R.drawable.img_event_oun_ba_man_ensemble
    MokEventKey.NO_WINNER_CONTEST -> R.drawable.img_event_no_winner_recital
    MokEventKey.PANJEREH -> R.drawable.img_event_panjereh_stage
    MokEventKey.MUSIC_NIGHTS -> R.drawable.img_mok_moon_night
}

fun accentColorForMokEvent(eventKey: MokEventKey): Color = when (eventKey) {
    MokEventKey.ORG_MUSIC_EVENTS -> StageBurgundy
    MokEventKey.FREE_THINKING_CHAIRS -> MokRoyalNavy
    MokEventKey.OUN_BA_MAN -> TraditionalJade
    MokEventKey.NO_WINNER_CONTEST -> FestivalAmber
    MokEventKey.PANJEREH -> MokDeepNavy
    MokEventKey.MUSIC_NIGHTS -> Color(0xFF125A6B)
}

fun eventApplicationStatusColors(statusKey: String): Pair<Color, Color> =
    when (EventApplicationStatus.fromKey(statusKey)) {
        EventApplicationStatus.APPROVED -> SuccessGreen.copy(alpha = 0.14f) to SuccessGreen
        EventApplicationStatus.REJECTED -> ErrorRed.copy(alpha = 0.14f) to ErrorRed
        EventApplicationStatus.SUSPENDED -> FestivalAmber.copy(alpha = 0.16f) to FestivalAmber
        EventApplicationStatus.PENDING -> MokRoyalNavy.copy(alpha = 0.12f) to MokRoyalNavy
    }

@Composable
fun EventPromoBannerCard(
    eventKey: MokEventKey,
    banner: EventBannerConfig?,
    accentColor: Color = accentColorForMokEvent(eventKey),
    showExactDescription: Boolean = true,
    bannerLabelFa: String? = null,
    collapsibleDescription: Boolean = true,
    initiallyExpanded: Boolean = false,
    accordionTitleFa: String = "درباره این رویداد • توضیحات بیشتر",
    modifier: Modifier = Modifier
) {
    val hasRemoteImage = banner?.imageUrl?.takeIf { PosterMediaValidator.isSafePosterUrl(it) && it.isNotBlank() }
    val defaultTitle = banner?.headline?.takeIf { it.isNotBlank() } ?: eventKey.titleFa
    val headline = mokCmsText("event.${eventKey.key}.headline", defaultTitle)
    val defaultSubtitle = banner?.subtitle?.takeIf { it.isNotBlank() } ?: eventKey.badgeFa
    val subtitle = mokCmsText("event.${eventKey.key}.subtitle", defaultSubtitle)
    val badge = banner?.badgeText?.takeIf { it.isNotBlank() } ?: eventKey.badgeFa
    val defaultDesc = banner?.descriptionOverride?.takeIf { it.isNotBlank() } ?: eventKey.defaultDescriptionFa
    val description = mokCmsText("event.${eventKey.key}.description", defaultDesc)
    val resolvedAccordionTitle = mokCmsText("event.${eventKey.key}.accordion_title", accordionTitleFa)

    var expanded by remember(eventKey.key) { mutableStateOf(initiallyExpanded) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 240),
        label = "event_desc_chevron_${eventKey.key}"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("event_promo_banner_${eventKey.key}"),
        shape = RoundedCornerShape(24.dp),
        color = WarmWhite,
        border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.45f)),
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
            ) {
                if (hasRemoteImage != null) {
                    AsyncImage(
                        model = hasRemoteImage,
                        contentDescription = eventKey.titleFa,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = defaultDrawableForMokEvent(eventKey)),
                        contentDescription = eventKey.titleFa,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    LuxuryBlack.copy(alpha = 0.14f),
                                    LuxuryBlack.copy(alpha = 0.42f),
                                    LuxuryBlack.copy(alpha = 0.84f)
                                )
                            )
                        )
                )
                if (!bannerLabelFa.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp),
                        shape = RoundedCornerShape(50),
                        color = LuxuryBlack.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.7f))
                    ) {
                        MokText(
                            text = bannerLabelFa,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldLight,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = GoldLight.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.65f))
                    ) {
                        MokText(
                            text = badge,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldLight,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    val displayTitle = banner?.resolvedTitle(eventKey.titleFa) ?: eventKey.titleFa
                    MokText(
                        text = displayTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = WarmWhite,
                        fontWeight = FontWeight.Normal
                    )
                    if (headline != displayTitle) {
                        MokText(
                            text = headline,
                            style = MaterialTheme.typography.titleSmall,
                            color = GoldLight,
                            fontWeight = FontWeight.Normal,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    MokText(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmWhite.copy(alpha = 0.90f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            val effectiveAccordionTitle = banner?.accordionTitle?.takeIf { it.isNotBlank() } ?: resolvedAccordionTitle
            if (banner?.isSectionEnabled("announcement") != false && !banner?.announcementText.isNullOrBlank()) {
                Surface(
                    color = accentColor.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_announcement_bar_${eventKey.key}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Info, contentDescription = "اطلاعیه رویداد", tint = accentColor, modifier = Modifier.size(18.dp))
                        MokText(
                            text = banner?.announcementText.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            if (showExactDescription && description.isNotBlank()) {
                if (collapsibleDescription) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CreamBg.copy(alpha = 0.85f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { expanded = !expanded }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("event_desc_accordion_toggle_${eventKey.key}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                MokText(
                                    text = if (expanded) "بستن توضیحات رویداد" else effectiveAccordionTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = if (expanded) "بستن توضیحات" else "باز کردن توضیحات",
                                tint = accentColor,
                                modifier = Modifier
                                    .size(22.dp)
                                    .rotate(chevronRotation)
                            )
                        }
                        AnimatedVisibility(
                            visible = expanded,
                            enter = expandVertically(animationSpec = tween(260)) + fadeIn(animationSpec = tween(220)),
                            exit = shrinkVertically(animationSpec = tween(220)) + fadeOut(animationSpec = tween(160))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                                    .testTag("event_desc_accordion_body_${eventKey.key}"),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HorizontalDivider(color = GoldHairline.copy(alpha = 0.7f))
                                MokText(
                                    text = description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    lineHeight = 24.sp
                                )
                                if (!banner?.extraDescription.isNullOrBlank()) {
                                    MokText(
                                        text = banner?.extraDescription.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        lineHeight = 22.sp
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CreamBg.copy(alpha = 0.75f))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MokText(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        if (!banner?.extraDescription.isNullOrBlank()) {
                            MokText(
                                text = banner?.extraDescription.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
            if (banner?.isSectionEnabled("custom_sections") != false) {
                val blocks = banner?.orderedCustomSections().orEmpty()
                if (blocks.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        blocks.forEach { blk ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CreamBg,
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("event_custom_block_${blk.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (blk.imageUrl.isNotBlank() && PosterMediaValidator.isSafePosterUrl(blk.imageUrl)) {
                                        AsyncImage(
                                            model = blk.imageUrl,
                                            contentDescription = blk.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(140.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                    if (blk.title.isNotBlank()) {
                                        MokText(blk.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                    }
                                    if (blk.subtitle.isNotBlank()) {
                                        MokText(blk.subtitle, style = MaterialTheme.typography.labelMedium, color = accentColor)
                                    }
                                    if (blk.body.isNotBlank()) {
                                        MokText(blk.body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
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

/**
 * Redesigned Venue, Address, Date & Time Card with dedicated icons, emphasized venue name,
 * separate readable address block supporting long text, and distinct date/start-end time section.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventVenueScheduleCard(
    event: MusicEvent,
    accentColor: Color,
    onOpenExtraUrl: ((title: String, url: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val resolvedDate = event.resolvedDateText()
    val startTime = event.resolvedTimeText()
    val endTime = remember(event.endEpochMs, event.timezoneId) {
        if (event.endEpochMs > 0L) {
            JalaliCalendar.formatEpochJalaliTime(event.endEpochMs, event.timezoneId)
        } else ""
    }
    val combinedTime = when {
        startTime.isNotBlank() && endTime.isNotBlank() && endTime != startTime -> "$startTime تا $endTime"
        else -> startTime.ifBlank { endTime }
    }
    val venueName = event.location.ifBlank { event.title }.trim()
    val addressText = event.fullAddress.ifBlank { event.venueNotes }.trim()
    val extraUrl = event.ticketUrl.ifBlank { event.registrationLink }.trim()

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("event_venue_schedule_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Emphasized Venue / Hall Name Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "محل برگزاری",
                            tint = accentColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    MokText(
                        text = "محل برگزاری",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = venueName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                }
                if (event.city.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = GoldLight.copy(alpha = 0.28f),
                        border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.55f))
                    ) {
                        MokText(
                            text = event.city,
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkBrown,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Separate readable Address Section (supports long multi-line addresses)
            if (addressText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CreamBg.copy(alpha = 0.85f),
                    border = BorderStroke(0.8.dp, GoldHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "نشانی دقیق",
                            tint = DeepGold,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            MokText(
                                text = "نشانی دقیق:",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = addressText,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }

            // Separate Date & Time Section
            if (resolvedDate.isNotBlank() || combinedTime.isNotBlank()) {
                HorizontalDivider(color = GoldHairline.copy(alpha = 0.7f))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (resolvedDate.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accentColor.copy(alpha = 0.08f),
                            border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.25f)),
                            modifier = Modifier.widthIn(min = 136.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "تاریخ اجرا",
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    MokText(
                                        text = "تاریخ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    MokText(
                                        text = JalaliCalendar.toPersianDigits(resolvedDate),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                    if (combinedTime.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = GoldLight.copy(alpha = 0.2f),
                            border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.widthIn(min = 136.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = "ساعت شروع و پایان",
                                    tint = DeepGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    MokText(
                                        text = "ساعت برگزاری",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    MokText(
                                        text = JalaliCalendar.toPersianDigits(combinedTime),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (extraUrl.isNotBlank() && onOpenExtraUrl != null) {
                OutlinedButton(
                    onClick = { onOpenExtraUrl(event.title, extraUrl) },
                    border = BorderStroke(1.dp, DeepGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ConfirmationNumber,
                        contentDescription = null,
                        tint = DeepGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    MokText("لینک تکمیلی برنامه", color = TextPrimary)
                }
            }
        }
    }
}

@Composable
fun JalaliMonthlyCalendarCard(
    eventKey: MokEventKey,
    entries: List<EventCalendarEntry>,
    selectedDateLabel: String,
    onSelectDateEntry: (dateLabel: String, entry: EventCalendarEntry?) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = accentColorForMokEvent(eventKey),
    calendarHeading: String = "تقویم اجرایی رویداد",
    managementNote: String? = null,
    compact: Boolean = false
) {
    val currentJalali = remember {
        val parts = JalaliCalendar.epochMsToJalaliParts(ServerClock.nowMs())
        parts.year to parts.month
    }
    val initialMonthYear = remember(eventKey) {
        val firstEntry = entries.firstOrNull()
        if (firstEntry != null) firstEntry.jalaliYear to firstEntry.jalaliMonth else currentJalali
    }
    var displayYear by remember(eventKey) { mutableIntStateOf(initialMonthYear.first) }
    var displayMonth by remember(eventKey) { mutableIntStateOf(initialMonthYear.second) }
    var selectedDay by remember(eventKey, displayYear, displayMonth) { mutableStateOf<Int?>(null) }
    var initializedFromEntries by remember(eventKey) { mutableStateOf(entries.isNotEmpty()) }

    val firstEntryId = entries.firstOrNull()?.id
    LaunchedEffect(eventKey, firstEntryId) {
        val first = entries.firstOrNull()
        if (first != null && !initializedFromEntries) {
            displayYear = first.jalaliYear
            displayMonth = first.jalaliMonth
            selectedDay = first.jalaliDay
            initializedFromEntries = true
        } else if (first == null) {
            initializedFromEntries = false
        }
    }

    val daysInMonth = remember(displayYear, displayMonth) {
        JalaliCalendar.daysInJalaliMonth(displayYear, displayMonth)
    }
    val leadingBlanks = remember(displayYear, displayMonth) {
        jalaliMonthFirstWeekdayOffset(displayYear, displayMonth)
    }
    val entriesInMonth = remember(entries, displayYear, displayMonth) {
        entries.filter { it.jalaliYear == displayYear && it.jalaliMonth == displayMonth }
    }
    val entriesByDay = remember(entriesInMonth) {
        entriesInMonth.groupBy { it.jalaliDay }
    }

    val weekdayHeaders = remember {
        listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = if (compact) 460.dp else 560.dp)
            .testTag("jalali_calendar_card_${eventKey.key}"),
        shape = RoundedCornerShape(if (compact) 16.dp else 20.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, GoldHairline),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 8.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = calendarHeading,
                        tint = accentColor,
                        modifier = Modifier.size(if (compact) 18.dp else 22.dp)
                    )
                    MokText(
                        text = calendarHeading,
                        style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (entries.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accentColor.copy(alpha = 0.12f)
                    ) {
                        MokText(
                            text = JalaliCalendar.toPersianDigits(
                                if (compact) "${entries.size} تاریخ" else "${entries.size} تاریخ ثبت‌شده"
                            ),
                            modifier = Modifier.padding(
                                horizontal = if (compact) 8.dp else 10.dp,
                                vertical = if (compact) 2.dp else 4.dp
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
            if (!managementNote.isNullOrBlank()) {
                MokText(
                    text = managementNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            // Month & Year header with previous/next controls (48dp touch targets, compact vertical visuals)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(if (compact) 10.dp else 12.dp))
                    .background(ParchmentCream.copy(alpha = 0.65f))
                    .padding(horizontal = 2.dp, vertical = 0.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (displayMonth <= 1) {
                            displayMonth = 12
                            displayYear -= 1
                        } else {
                            displayMonth -= 1
                        }
                    },
                    modifier = Modifier.testTag("cal_prev_month_${eventKey.key}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "ماه قبل",
                        tint = DarkBrown,
                        modifier = Modifier.size(if (compact) 18.dp else 22.dp)
                    )
                }

                MokText(
                    text = "${JalaliCalendar.persianMonthName(displayMonth)} ${JalaliCalendar.toPersianDigits(displayYear.toString())}",
                    style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    modifier = Modifier.testTag("cal_month_header_${eventKey.key}")
                )

                IconButton(
                    onClick = {
                        if (displayMonth >= 12) {
                            displayMonth = 1
                            displayYear += 1
                        } else {
                            displayMonth += 1
                        }
                    },
                    modifier = Modifier.testTag("cal_next_month_${eventKey.key}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "ماه بعد",
                        tint = DarkBrown,
                        modifier = Modifier.size(if (compact) 18.dp else 22.dp)
                    )
                }
            }

            // Weekday row
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    weekdayHeaders.forEachIndexed { idx, label ->
                        MokText(
                            text = label,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                            color = if (idx == 6) StageBurgundy else TextSecondary,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }

                val totalCells = leadingBlanks + daysInMonth
                val rowCount = (totalCells + 6) / 7
                val cellGap = if (compact) 2.dp else 3.dp
                val cellMinHeight = if (compact) 29.dp else 36.dp
                Column(verticalArrangement = Arrangement.spacedBy(cellGap)) {
                    for (r in 0 until rowCount) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(cellGap)
                        ) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val day = cellIndex - leadingBlanks + 1
                                if (day in 1..daysInMonth) {
                                    val dayEntries = entriesByDay[day].orEmpty()
                                    val hasEvents = dayEntries.isNotEmpty()
                                    val isSelected = selectedDay == day
                                    val dayLabel = JalaliCalendar.toPersianDigits(
                                        "$day ${JalaliCalendar.persianMonthName(displayMonth)} $displayYear"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = cellMinHeight)
                                            .clip(RoundedCornerShape(if (compact) 7.dp else 10.dp))
                                            .background(
                                                when {
                                                    isSelected -> accentColor
                                                    hasEvents -> GoldLight.copy(alpha = 0.55f)
                                                    else -> CreamBg.copy(alpha = 0.55f)
                                                }
                                            )
                                            .clickable {
                                                selectedDay = day
                                                onSelectDateEntry(dayLabel, dayEntries.firstOrNull())
                                            }
                                            .testTag("cal_day_${eventKey.key}_${displayYear}_${displayMonth}_$day"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            MokText(
                                                text = JalaliCalendar.toPersianDigits(day.toString()),
                                                style = if (compact) {
                                                    MaterialTheme.typography.labelSmall
                                                } else {
                                                    MaterialTheme.typography.labelLarge
                                                },
                                                maxLines = 1,
                                                softWrap = false,
                                                color = if (isSelected) WarmWhite else DarkBrown,
                                                fontWeight = if (hasEvents || isSelected) FontWeight.Normal else FontWeight.Normal
                                            )
                                            if (hasEvents) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(if (compact) 4.dp else 5.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isSelected) GoldLight else accentColor)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Spacer(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(cellMinHeight)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = GoldHairline.copy(alpha = 0.7f))

            if (entries.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CreamBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cal_empty_notice_${eventKey.key}")
                ) {
                    MokText(
                        text = "در حال حاضر هیچ تاریخ اجرایی برای این رویداد توسط مدیریت ثبت نشده است.",
                        modifier = Modifier.padding(if (compact) 8.dp else 12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            } else {
                val activeDayEntries = selectedDay?.let { entriesByDay[it] }
                val listToShow = activeDayEntries ?: entriesInMonth.ifEmpty { entries }
                if (selectedDay != null && activeDayEntries.isNullOrEmpty()) {
                    MokText(
                        text = "در تاریخ انتخاب‌شده برنامه‌ای ثبت نشده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
                        MokText(
                            text = if (selectedDay != null) {
                                "برنامه تاریخ انتخابی (${selectedDateLabel.ifBlank { "" }}):"
                            } else {
                                "تاریخ‌های ثبت‌شده توسط مدیریت:"
                            },
                            style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        listToShow.forEach { entry ->
                            val entryDateLabel = entry.formattedJalaliDateFa()
                            Surface(
                                shape = RoundedCornerShape(if (compact) 11.dp else 14.dp),
                                color = CreamBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (selectedDateLabel == entryDateLabel) accentColor else GoldHairline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectDateEntry(entryDateLabel, entry) }
                                    .testTag("cal_entry_card_${entry.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(if (compact) 8.dp else 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MokText(
                                            text = entry.title,
                                            style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Normal,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = accentColor.copy(alpha = 0.14f)
                                        ) {
                                            MokText(
                                                text = entryDateLabel,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accentColor,
                                                fontWeight = FontWeight.Normal
                                            )
                                        }
                                    }
                                    if (entry.description.isNotBlank()) {
                                        MokText(
                                            text = entry.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    val timeRangeLabel = entry.formattedTimeRangeFa()
                                    if (timeRangeLabel.isNotBlank() || entry.location.isNotBlank()) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (timeRangeLabel.isNotBlank()) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.Schedule, null, Modifier.size(14.dp), tint = DeepGold)
                                                    MokText(
                                                        text = timeRangeLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextPrimary
                                                    )
                                                }
                                            }
                                            if (entry.location.isNotBlank()) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.LocationOn, null, Modifier.size(14.dp), tint = DeepGold)
                                                    MokText(
                                                        text = entry.location,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextPrimary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (entry.exactAddress.isNotBlank()) {
                                        MokText(
                                            text = "آدرس دقیق: ${entry.exactAddress}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    if (entry.extraInfo.isNotBlank()) {
                                        MokText(
                                            text = entry.extraInfo,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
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

private fun jalaliMonthFirstWeekdayOffset(jy: Int, jm: Int): Int {
    val (gy, gm, gd) = JalaliCalendar.jalaliToGregorian(jy, jm, 1)
    val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Tehran")).apply {
        clear()
        set(Calendar.YEAR, gy)
        set(Calendar.MONTH, gm - 1)
        set(Calendar.DAY_OF_MONTH, gd)
    }
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.SATURDAY -> 0
        Calendar.SUNDAY -> 1
        Calendar.MONDAY -> 2
        Calendar.TUESDAY -> 3
        Calendar.WEDNESDAY -> 4
        Calendar.THURSDAY -> 5
        Calendar.FRIDAY -> 6
        else -> 0
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedEventRegistrationDialog(
    eventKey: MokEventKey,
    role: EventParticipationRole,
    session: PortalAuthSession,
    selectedDateLabel: String = "",
    relatedNeedId: String = "",
    relatedNeedTitle: String = "",
    verifiedBtmoProfile: com.example.data.model.BtmoVerifiedProfileSummary? = null,
    onDismiss: () -> Unit,
    onSubmit: (EventRegistrationApplication) -> Unit
) {
    val hasVerifiedBtmo = verifiedBtmoProfile != null &&
        (verifiedBtmoProfile.fullName.isNotBlank() || verifiedBtmoProfile.phone.isNotBlank())
    var fullName by remember(session.authenticated, session.displayName, verifiedBtmoProfile) {
        mutableStateOf(
            verifiedBtmoProfile?.fullName?.takeIf { it.isNotBlank() }
                ?: if (session.authenticated) session.displayName.takeIf { it.isNotBlank() && it != "مهمان MOK" }.orEmpty() else ""
        )
    }
    var phone by remember(session.authenticated, session.phone, verifiedBtmoProfile) {
        mutableStateOf(
            verifiedBtmoProfile?.phone?.takeIf { it.isNotBlank() }
                ?: if (session.authenticated) session.phone else ""
        )
    }
    var city by remember(verifiedBtmoProfile) {
        mutableStateOf(verifiedBtmoProfile?.city?.takeIf { it.isNotBlank() } ?: "کرمانشاه")
    }
    var instrumentOrSkill by remember(session, verifiedBtmoProfile) {
        mutableStateOf(
            verifiedBtmoProfile?.instrumentOrField?.takeIf { it.isNotBlank() } ?: session.primaryInstrument
        )
    }
    var ensembleName by remember { mutableStateOf("") }
    var ensembleCount by remember { mutableStateOf("") }
    var debaterSubRole by remember { mutableStateOf("سخنران") }
    var notes by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val needsInstrumentField = role in setOf(
        EventParticipationRole.MUSICIAN,
        EventParticipationRole.PERFORMER,
        EventParticipationRole.SUSPEND,
        EventParticipationRole.OUN_BA_MAN_COMMITMENT
    )
    val isEnsemble = role == EventParticipationRole.ENSEMBLE
    val isDebater = role == EventParticipationRole.DEBATER_AGREE || role == EventParticipationRole.DEBATER_OPPOSE

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        titleContentColor = DarkBrown,
        textContentColor = DarkBrown,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MokText(
                    text = eventKey.titleFa,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Normal,
                    color = TextPrimary
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accentColorForMokEvent(eventKey).copy(alpha = 0.12f)
                ) {
                    MokText(
                        text = role.actionLabelFa,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColorForMokEvent(eventKey),
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedDateLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ParchmentCream
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.EventAvailable, null, tint = DeepGold, modifier = Modifier.size(18.dp))
                            MokText(
                                text = "تاریخ انتخاب‌شده: $selectedDateLabel",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
                if (relatedNeedTitle.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TraditionalJade.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CheckCircle, null, tint = TraditionalJade, modifier = Modifier.size(18.dp))
                            MokText(
                                text = "موضوع مسئولیت: $relatedNeedTitle",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Normal,
                                color = TextPrimary
                            )
                        }
                    }
                }
                if (hasVerifiedBtmo) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TraditionalJade.copy(alpha = 0.12f),
                        modifier = Modifier.testTag("six_event_btmo_verified_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CheckCircle, null, tint = TraditionalJade, modifier = Modifier.size(18.dp))
                            MokText(
                                text = "مشخصات هویتی شما از عضویت تأییدشده BTMO تکمیل شده است.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TraditionalJade
                            )
                        }
                    }
                }

                val nameReadOnly = hasVerifiedBtmo && verifiedBtmoProfile?.fullName?.isNotBlank() == true
                val phoneReadOnly = hasVerifiedBtmo && verifiedBtmoProfile?.phone?.isNotBlank() == true
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { if (!nameReadOnly) { fullName = it; localError = null } },
                    readOnly = nameReadOnly,
                    label = { MokText(if (nameReadOnly) "نام و نام خانوادگی (تأییدشده در BTMO)" else "نام و نام خانوادگی") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("six_event_reg_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (!phoneReadOnly) { phone = it; localError = null } },
                    readOnly = phoneReadOnly,
                    label = { MokText(if (phoneReadOnly) "شماره تماس (تأییدشده در BTMO)" else "شماره تماس (موبایل)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("six_event_reg_phone_input")
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { MokText("شهر") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("six_event_reg_city_input")
                )

                if (isEnsemble) {
                    OutlinedTextField(
                        value = ensembleName,
                        onValueChange = { ensembleName = it; localError = null },
                        label = { MokText("نام گروه اجرایی") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("six_event_reg_ensemble_name_input")
                    )
                    OutlinedTextField(
                        value = ensembleCount,
                        onValueChange = { ensembleCount = it },
                        label = { MokText("تعداد اعضای گروه") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("six_event_reg_ensemble_count_input")
                    )
                    OutlinedTextField(
                        value = instrumentOrSkill,
                        onValueChange = { instrumentOrSkill = it },
                        label = { MokText("سبک و سازهای گروه") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("six_event_reg_instrument_input")
                    )
                } else if (needsInstrumentField) {
                    val label = when (role) {
                        EventParticipationRole.OUN_BA_MAN_COMMITMENT -> "توانمندی، تخصص یا امکانات پیشنهادی"
                        EventParticipationRole.SUSPEND -> "شرح زمینه حضور و آمادگی به‌عنوان ساسپند"
                        else -> "ساز اصلی / تخصص اجرایی"
                    }
                    OutlinedTextField(
                        value = instrumentOrSkill,
                        onValueChange = { instrumentOrSkill = it; localError = null },
                        label = { MokText(label) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("six_event_reg_instrument_input")
                    )
                }

                if (isDebater) {
                    MokText(
                        text = "نقش شما در تیم مناظره:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Normal
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "سخنران" to "six_event_debater_speaker_chip",
                            "محقق" to "six_event_debater_researcher_chip"
                        ).forEach { (option, tag) ->
                            FilterChip(
                                selected = debaterSubRole == option,
                                onClick = { debaterSubRole = option },
                                label = { MokText(option) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MokRoyalNavy,
                                    selectedLabelColor = WarmWhite
                                ),
                                modifier = Modifier.testTag(tag)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = {
                        MokText(
                            if (role == EventParticipationRole.OUN_BA_MAN_COMMITMENT) "برنامه پیشنهادی برای رفع کاستی"
                            else "توضیحات، سوابق یا پیام برای مدیریت"
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("six_event_reg_notes_input")
                )

                localError?.let { msg ->
                    MokText(
                        text = msg,
                        color = ErrorRed,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.testTag("six_event_reg_error")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = fullName.trim()
                    val cleanPhone = phone.trim()
                    if (cleanName.length < 2) {
                        localError = "لطفاً نام و نام خانوادگی معتبر وارد کنید."
                        return@Button
                    }
                    if (cleanPhone.length < 8) {
                        localError = "لطفاً شماره تماس معتبر وارد کنید."
                        return@Button
                    }
                    if (isEnsemble && ensembleName.trim().length < 2) {
                        localError = "لطفاً نام گروه اجرایی را وارد کنید."
                        return@Button
                    }
                    if (role == EventParticipationRole.OUN_BA_MAN_COMMITMENT && instrumentOrSkill.trim().length < 2) {
                        localError = "لطفاً توانمندی یا امکانات پیشنهادی خود را بنویسید."
                        return@Button
                    }
                    val isOpenRole = role.isOpenRole || role == EventParticipationRole.PANJEREH_BUILDER
                    onSubmit(
                        EventRegistrationApplication(
                            eventKey = eventKey.key,
                            eventTitle = eventKey.titleFa,
                            participationRoleKey = role.key,
                            participationRoleLabel = role.actionLabelFa,
                            applicantUserId = session.userId,
                            applicantName = cleanName,
                            phone = cleanPhone,
                            city = city.trim().ifBlank { "کرمانشاه" },
                            instrumentOrSkill = instrumentOrSkill.trim(),
                            ensembleName = ensembleName.trim(),
                            ensembleMemberCount = ensembleCount.trim(),
                            debaterSubRole = if (isDebater) debaterSubRole else "",
                            relatedNeedId = relatedNeedId,
                            relatedNeedTitle = relatedNeedTitle,
                            selectedDateLabel = selectedDateLabel,
                            notes = notes.trim(),
                            statusKey = if (isOpenRole) EventApplicationStatus.APPROVED.key else EventApplicationStatus.PENDING.key
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColorForMokEvent(eventKey),
                    contentColor = WarmWhite
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("six_event_reg_submit_btn")
            ) {
                MokText(
                    text = if (role.isOpenRole || role == EventParticipationRole.PANJEREH_BUILDER) "تأیید و حضور آزاد" else "ثبت درخواست",
                    fontWeight = FontWeight.Normal
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("six_event_reg_cancel_btn")
            ) {
                MokText("انصراف", color = TextSecondary)
            }
        }
    )
}
