package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Window
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.EventApplicationStatus
import com.example.data.model.EventBannerConfig
import com.example.data.model.EventCalendarEntry
import com.example.data.model.EventCategory
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.EventRegistrationApplication
import com.example.data.model.MokEventKey
import com.example.data.model.MusicEvent
import com.example.data.model.OrganizationItem
import com.example.data.model.OunBaManNeedItem
import com.example.data.model.OunBaManNeedStatus
import com.example.data.model.PortalAuthSession
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoEmptyStateCard
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.GlobalAdminAddButton
import com.example.ui.components.GlobalAdminCardActionsRow
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.components.accentColorForMokEvent
import com.example.ui.components.defaultDrawableForMokEvent
import com.example.ui.components.eventApplicationStatusColors
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar
import com.example.util.PosterMediaValidator
import com.example.util.UrlUtils

private fun iconForMokEvent(eventKey: MokEventKey): ImageVector = when (eventKey) {
    MokEventKey.ORG_MUSIC_EVENTS -> Icons.Default.MusicNote
    MokEventKey.FREE_THINKING_CHAIRS -> Icons.Default.Forum
    MokEventKey.OUN_BA_MAN -> Icons.Default.Campaign
    MokEventKey.NO_WINNER_CONTEST -> Icons.Default.EmojiEvents
    MokEventKey.PANJEREH -> Icons.Default.Window
    MokEventKey.MUSIC_NIGHTS -> Icons.Default.NightsStay
}

fun LazyListScope.eventsHubSectionItems(
    bannerConfigs: List<EventBannerConfig>,
    calendarEntries: List<EventCalendarEntry>,
    ounBaManNeeds: List<OunBaManNeedItem>,
    eventRegistrations: List<EventRegistrationApplication>,
    uniqueEvents: List<MusicEvent>,
    eventCategories: List<EventCategory>,
    isEditor: Boolean,
    onOpenSixEvent: (MokEventKey) -> Unit,
    onOpenEventDetail: (String) -> Unit,
    onOpenEventDialog: (MusicEvent) -> Unit,
    onOpenInAppUrl: (String, String) -> Unit,
    onOpenArcSubsection: (String) -> Unit,
    onOpenOunBaMan: () -> Unit,
    onOpenChairs: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenContact: () -> Unit,
    portalSession: PortalAuthSession = PortalAuthSession(),
    onOpenEditEvent: ((MusicEvent?) -> Unit)? = null,
    onRequestDeleteEvent: ((MusicEvent) -> Unit)? = null
) {
    item {
        BetmoSectionHeroCard(
            accentColor = FestivalAmber,
            backgroundImageRes = R.drawable.img_hero_music_world
        ) {
            BetmoAccentBadge(text = "بخش جامع رویدادهای MOK", accentColor = FestivalAmber)
            Text(
                text = "رویدادها و اجراهای صحنه‌ای",
                style = MaterialTheme.typography.titleLarge,
                color = GoldLight,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "رویدادهای تخصصی و مردمی تشکل موسیقی کرمانشاه با ثبت‌نام مجزا، تقویم شمسی و پیگیری وضعیت درخواست‌ها.",
                style = MaterialTheme.typography.bodySmall,
                color = WarmWhite.copy(alpha = 0.90f)
            )
        }
    }

    item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "رویدادهای اصلی تشکل",
                style = MaterialTheme.typography.titleMedium,
                color = DarkBrown,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "برای مشاهده جزئیات کامل، تقویم و ثبت درخواست مشارکت، روی هر رویداد بزنید.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }

    itemsIndexed(
        items = MokEventKey.entries.filter { it != MokEventKey.ORG_MUSIC_EVENTS },
        key = { _, evKey -> "hub_six_${evKey.key}" }
    ) { idx, eventKey ->
        val banner = bannerConfigs.firstOrNull { it.eventKey == eventKey.key }
        val accent = accentColorForMokEvent(eventKey)
        val hasRemoteImg = banner?.imageUrl?.takeIf { PosterMediaValidator.isSafePosterUrl(it) && it.isNotBlank() }
        val calCount = calendarEntries.count { it.eventKey == eventKey.key && it.active }
        val openNeedsCount = if (eventKey == MokEventKey.OUN_BA_MAN) {
            ounBaManNeeds.count { it.active && it.statusKey == OunBaManNeedStatus.OPEN.key }
        } else 0
        val myAppCount = eventRegistrations.count { it.eventKey == eventKey.key }
        val descText = banner?.descriptionOverride?.takeIf { it.isNotBlank() } ?: eventKey.defaultDescriptionFa

        StaggeredLuxuryReveal(index = idx) {
            Surface(
                onClick = { onOpenSixEvent(eventKey) },
                shape = RoundedCornerShape(20.dp),
                color = WarmWhite,
                border = BorderStroke(1.2.dp, accent.copy(alpha = 0.40f)),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hub_event_card_${eventKey.key}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(LuxuryBlack)
                        ) {
                            if (hasRemoteImg != null) {
                                AsyncImage(
                                    model = hasRemoteImg,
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
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = accent.copy(alpha = 0.90f)
                            ) {
                                Icon(
                                    imageVector = iconForMokEvent(eventKey),
                                    contentDescription = null,
                                    tint = GoldLight,
                                    modifier = Modifier
                                        .padding(4.dp)
                                        .size(16.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = eventKey.titleFa,
                                style = MaterialTheme.typography.headlineSmall,
                                color = DarkBrown,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (calCount > 0 || openNeedsCount > 0 || myAppCount > 0) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (calCount > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = accent.copy(alpha = 0.12f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.CalendarMonth, null, Modifier.size(12.dp), tint = accent)
                                                Text(
                                                    text = JalaliCalendar.toPersianDigits("$calCount تاریخ"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accent,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    if (openNeedsCount > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = TraditionalJade.copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = JalaliCalendar.toPersianDigits("$openNeedsCount نیاز باز"),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TraditionalJade,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    if (myAppCount > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = GoldAccent.copy(alpha = 0.22f)
                                        ) {
                                            Text(
                                                text = JalaliCalendar.toPersianDigits("$myAppCount درخواست ثبت‌شده"),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DarkBrown,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = descText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    Button(
                        onClick = { onOpenSixEvent(eventKey) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = WarmWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("hub_open_event_btn_${eventKey.key}")
                    ) {
                        Text(
                            text = banner?.ctaText?.ifBlank { "ورود به صفحه رویداد" } ?: "ورود به صفحه رویداد",
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (eventRegistrations.isNotEmpty()) {
        item {
            BetmoLuxuryGlassCard(
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.dp, GoldHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hub_my_event_applications_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "پیگیری وضعیت درخواست‌های ثبت‌شده در رویدادها",
                        style = MaterialTheme.typography.titleSmall,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    eventRegistrations.take(5).forEach { app ->
                        val status = EventApplicationStatus.fromKey(app.statusKey)
                        val (pillBg, pillFg) = eventApplicationStatusColors(app.statusKey)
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
                                        text = "${app.eventTitle} — ${app.participationRoleLabel}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = DarkBrown,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(shape = RoundedCornerShape(50), color = pillBg) {
                                        Text(
                                            text = status.labelFa,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = pillFg,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (app.adminNotes.isNotBlank()) {
                                    Text(
                                        text = "یادداشت مدیریت: ${app.adminNotes}",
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

    item {
        BetmoLuxuryGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("programs_events_subsection_icons"),
            shape = RoundedCornerShape(18.dp),
            borderStroke = BorderStroke(1.2.dp, FestivalAmber.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "دسترسی سریع زیرمجموعه رویدادها",
                    style = MaterialTheme.typography.titleSmall,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { onOpenSixEvent(MokEventKey.NO_WINNER_CONTEST) },
                        shape = RoundedCornerShape(14.dp),
                        color = ParchmentCream,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                            .testTag("programs_events_contest_icon")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = "مسابقه بی‌برنده",
                                tint = DeepGold,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "مسابقه بی‌برنده",
                                style = MaterialTheme.typography.labelLarge,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                    Surface(
                        onClick = { onOpenSixEvent(MokEventKey.OUN_BA_MAN) },
                        shape = RoundedCornerShape(14.dp),
                        color = ParchmentCream,
                        border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                            .testTag("programs_events_oun_ba_man_icon")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Groups,
                                contentDescription = "پویش اون با من",
                                tint = TraditionalJade,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "پویش اون با من",
                                style = MaterialTheme.typography.labelLarge,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    val canManageEvents = portalSession.isAdminSession && (
        portalSession.hasPermission("EVENTS") ||
            portalSession.hasPermission("EVENTS_CREATE") ||
            portalSession.hasPermission("EVENTS_EDIT")
        )
    val canDeleteEvents = portalSession.isAdminSession && (
        portalSession.hasPermission("EVENTS") ||
            portalSession.hasPermission("EVENTS_DELETE")
        )

    if (canManageEvents && onOpenEditEvent != null) {
        item(key = "hub_admin_add_event_banner") {
            GlobalAdminAddButton(
                label = "مدیریت سریع رویدادها",
                testTagName = "programs_admin_add_event_btn",
                onClick = { onOpenEditEvent(null) }
            )
        }
    }

    val visibleHubEvents = uniqueEvents.filterNot { ev ->
        ev.id == "event_kermanshah_nights" ||
            (ev.title.trim() == "جشنواره شب‌های موسیقی کرمانشاه" &&
                (ev.location.contains("تالار فرهنگ و هنر") || ev.dateText.contains("۲۲ خرداد")))
    }
    if (visibleHubEvents.isNotEmpty()) {
        itemsIndexed(
            items = visibleHubEvents,
            key = { idx, ev -> "prog_ev_${ev.id.trim().ifBlank { idx.toString() }}" }
        ) { idx, ev ->
            val canManageThisEvent = canManageEvents && (
                !portalSession.role.isOrgManager ||
                    portalSession.managedOrganizationId.isBlank() ||
                    ev.organizationId.equals(portalSession.managedOrganizationId, ignoreCase = true)
                )
            StaggeredLuxuryReveal(index = idx) {
                BetmoLuxuryGlassCard(
                    shape = RoundedCornerShape(18.dp),
                    borderStroke = BorderStroke(1.2.dp, FestivalAmber.copy(alpha = 0.35f)),
                    onClick = { onOpenEventDetail(ev.id) }
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val evStatus = ev.effectiveLifecycleStatus()
                        val hasRemotePoster = ev.imageUrl.isNotBlank() && PosterMediaValidator.isSafePosterUrl(ev.imageUrl)
                        if (hasRemotePoster) {
                            AsyncImage(
                                model = ev.imageUrl,
                                contentDescription = ev.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!hasRemotePoster) {
                                Surface(
                                    modifier = Modifier.size(56.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = LuxuryBlack,
                                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.75f))
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_rehearsal_ensemble_1796895866399),
                                        contentDescription = ev.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = ev.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (evStatus == EventLifecycleStatus.CANCELLED || evStatus == EventLifecycleStatus.ENDED || evStatus == EventLifecycleStatus.ONGOING) {
                                    BetmoAccentBadge(
                                        text = evStatus.titleFa,
                                        accentColor = if (evStatus == EventLifecycleStatus.CANCELLED) StageBurgundy else TraditionalJade
                                    )
                                }
                            }
                        }
                        val resolvedDate = ev.resolvedDateText()
                        val resolvedTime = ev.resolvedTimeText()
                        if (resolvedDate.isNotBlank() || resolvedTime.isNotBlank()) {
                            Text("زمان: $resolvedDate $resolvedTime".trim(), style = MaterialTheme.typography.labelMedium, color = FestivalAmber, fontWeight = FontWeight.Bold)
                        }
                        if (ev.location.isNotBlank()) {
                            Text("مکان: ${ev.location}${if (ev.city.isNotBlank()) " (${ev.city})" else ""}", style = MaterialTheme.typography.bodySmall, color = DarkBrown, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (ev.resolvedShortSummary().isNotBlank()) {
                            Text(ev.resolvedShortSummary(), style = MaterialTheme.typography.bodySmall, color = DarkBrown, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }

                        MusicalRhythmDivider(accentColor = FestivalAmber)

                        LuxuryGoldButton(
                            onClick = { onOpenEventDialog(ev) },
                            darkStyle = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("event_register_btn_${ev.id}")
                        ) {
                            Icon(Icons.Default.HowToReg, contentDescription = null, tint = GoldAccent)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "ثبت‌نام به‌عنوان شرکت‌کننده یا اجراکننده",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (ev.registrationLink.isNotBlank() && UrlUtils.isSafeWebUrl(ev.registrationLink)) {
                                OutlinedButton(
                                    onClick = { onOpenInAppUrl("ثبت‌نام ${ev.title}", ev.registrationLink) },
                                    border = BorderStroke(1.dp, DeepGold),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                ) { Text("لینک خارجی", color = DarkBrown) }
                            }
                            if (ev.videoLink.isNotBlank() && UrlUtils.isSafeWebUrl(ev.videoLink)) {
                                OutlinedButton(
                                    onClick = { onOpenInAppUrl("ویدئو ${ev.title}", UrlUtils.toAparatEmbedUrl(ev.videoLink)) },
                                    border = BorderStroke(1.dp, DeepGold),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                ) {
                                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = DeepGold)
                                    Spacer(Modifier.width(4.dp))
                                    Text("ویدئوی اجرا", color = DarkBrown)
                                }
                            }
                        }

                        if (canManageThisEvent && onOpenEditEvent != null) {
                            GlobalAdminCardActionsRow(
                                onEdit = { onOpenEditEvent(ev) },
                                onDelete = if (canDeleteEvents && onRequestDeleteEvent != null) {
                                    { onRequestDeleteEvent(ev) }
                                } else null,
                                editTag = "programs_admin_edit_event_${ev.id}",
                                deleteTag = "programs_admin_delete_event_${ev.id}"
                            )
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
                .testTag("programs_chairs_entry_card"),
            shape = RoundedCornerShape(16.dp),
            borderStroke = BorderStroke(1.2.dp, ClassicalNavy.copy(alpha = 0.45f))
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "کرسی‌های آزاداندیشی موسیقی کرمانشاه",
                    style = MaterialTheme.typography.headlineSmall,
                    color = DarkBrown,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "ثبت‌نام حضوری، درخواست سخنرانی یا پیشنهاد موضوع جدید در نشست‌های گفتگومحور.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBrown
                )
                OutlinedButton(
                    onClick = onOpenChairs,
                    border = BorderStroke(1.2.dp, ClassicalNavy),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("programs_open_chairs_btn")
                ) {
                    Text("ورود به کرسی‌های آزاداندیشی", color = ClassicalNavy, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
