package com.example.ui.components.socialevents

import com.example.ui.cms.MokText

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.EventCountdownTimer
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.MusicEvent
import com.example.data.model.SocialEventDetailPayload
import com.example.data.model.SocialEventRsvpStatus
import com.example.data.model.SocialEventRsvpSummary
import com.example.util.JalaliCalendar
import com.example.util.ServerClock
import com.example.util.UrlUtils
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.TimeZone

private val persianWeekdayHeaders = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

private fun persianWeekdayStartOffset(jy: Int, jm: Int): Int {
    val (gy, gm, gd) = JalaliCalendar.jalaliToGregorian(jy, jm, 1)
    val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Tehran")).apply {
        set(Calendar.YEAR, gy)
        set(Calendar.MONTH, gm - 1)
        set(Calendar.DAY_OF_MONTH, gd)
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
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

fun formatPersianCountdownCompact(timer: EventCountdownTimer?, targetEpochMs: Long, nowMs: Long): String {
    val effectiveTarget = when {
        targetEpochMs > 0L -> targetEpochMs
        timer != null && timer.targetEpochMs > 0L -> timer.targetEpochMs
        else -> 0L
    }
    if (effectiveTarget <= 0L) return ""
    val rem = (timer ?: EventCountdownTimer(targetEpochMs = effectiveTarget))
        .copy(targetEpochMs = effectiveTarget)
        .remainingAt(nowMs)
    if (rem.isExpired) return "آغاز شده / پایان یافته"
    val d = JalaliCalendar.toPersianDigits(rem.days.toString())
    val h = JalaliCalendar.toPersianDigits(rem.hours.toString().padStart(2, '0'))
    val m = JalaliCalendar.toPersianDigits(rem.minutes.toString().padStart(2, '0'))
    val s = JalaliCalendar.toPersianDigits(rem.seconds.toString().padStart(2, '0'))
    return if (rem.days > 0) "$d روز و $h:$m:$s" else "$h:$m:$s"
}

@Composable
fun rememberTickingNowMs(overrideNowMs: Long? = null): Long {
    var nowMs by remember(overrideNowMs) { mutableLongStateOf(overrideNowMs ?: ServerClock.nowMs()) }
    LaunchedEffect(overrideNowMs) {
        if (overrideNowMs != null) {
            nowMs = overrideNowMs
            return@LaunchedEffect
        }
        while (true) {
            delay(1_000L)
            nowMs = ServerClock.nowMs()
        }
    }
    return nowMs
}

@Composable
fun SocialEventsJalaliCalendarCard(
    events: List<MusicEvent>,
    accentColor: Color,
    onSelectEvent: (MusicEvent) -> Unit,
    modifier: Modifier = Modifier,
    overrideNowMs: Long? = null,
    detailsByEventId: Map<String, SocialEventDetailPayload> = emptyMap(),
    timers: List<EventCountdownTimer> = emptyList(),
    onRsvp: ((MusicEvent, SocialEventRsvpStatus) -> Unit)? = null
) {
    val nowMs = rememberTickingNowMs(overrideNowMs)
    val initialParts = remember(nowMs) { JalaliCalendar.epochMsToJalaliParts(nowMs, "Asia/Tehran") }
    var currentYear by remember { mutableIntStateOf(initialParts.year) }
    var currentMonth by remember { mutableIntStateOf(initialParts.month) }
    var selectedDay by remember { mutableStateOf<Int?>(initialParts.day) }

    val eventsByDay = remember(events, currentYear, currentMonth) {
        buildMap<Int, MutableList<MusicEvent>> {
            events.forEach { ev ->
                if (ev.startEpochMs <= 0L) return@forEach
                val tz = ev.timezoneId.ifBlank { "Asia/Tehran" }
                val parts = JalaliCalendar.epochMsToJalaliParts(ev.startEpochMs, tz)
                if (parts.year == currentYear && parts.month == currentMonth) {
                    getOrPut(parts.day) { mutableListOf() }.add(ev)
                }
            }
        }
    }

    val daysInMonth = remember(currentYear, currentMonth) {
        JalaliCalendar.daysInJalaliMonth(currentYear, currentMonth)
    }
    val leadingOffset = remember(currentYear, currentMonth) {
        persianWeekdayStartOffset(currentYear, currentMonth)
    }
    val totalCells = leadingOffset + daysInMonth
    val rowsCount = (totalCells + 6) / 7
    val dayEvents = remember(selectedDay, eventsByDay) {
        selectedDay?.let { eventsByDay[it].orEmpty() }.orEmpty()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("social_events_calendar_view"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            if (currentMonth == 1) {
                                currentMonth = 12
                                currentYear -= 1
                            } else {
                                currentMonth -= 1
                            }
                            selectedDay = null
                        },
                        modifier = Modifier.testTag("calendar_prev_month_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "ماه قبل"
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        MokText(
                            text = "${JalaliCalendar.persianMonthName(currentMonth)} ${JalaliCalendar.toPersianDigits(currentYear.toString())}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Normal
                        )
                    }

                    IconButton(
                        onClick = {
                            if (currentMonth == 12) {
                                currentMonth = 1
                                currentYear += 1
                            } else {
                                currentMonth += 1
                            }
                            selectedDay = null
                        },
                        modifier = Modifier.testTag("calendar_next_month_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "ماه بعد"
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    persianWeekdayHeaders.forEach { dayLabel ->
                        MokText(
                            text = dayLabel,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (r in 0 until rowsCount) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - leadingOffset + 1
                                if (dayNum !in 1..daysInMonth) {
                                    Spacer(modifier = Modifier.weight(1f).height(48.dp))
                                } else {
                                    val dayList = eventsByDay[dayNum].orEmpty()
                                    val hasEvents = dayList.isNotEmpty()
                                    val hasCancelled = dayList.any { it.effectiveLifecycleStatus(nowMs) == EventLifecycleStatus.CANCELLED }
                                    val isSelected = selectedDay == dayNum
                                    val isToday = currentYear == initialParts.year &&
                                        currentMonth == initialParts.month &&
                                        dayNum == initialParts.day
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .padding(2.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                when {
                                                    isSelected -> accentColor
                                                    isToday -> accentColor.copy(alpha = 0.14f)
                                                    hasEvents -> MaterialTheme.colorScheme.surfaceContainerHigh
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .clickable { selectedDay = dayNum }
                                            .testTag("calendar_day_$dayNum"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            MokText(
                                                text = JalaliCalendar.toPersianDigits(dayNum.toString()),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (hasEvents || isSelected || isToday) FontWeight.Normal else FontWeight.Normal,
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (hasEvents) {
                                                Spacer(Modifier.height(2.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            when {
                                                                isSelected -> Color.White
                                                                hasCancelled -> MaterialTheme.colorScheme.error
                                                                else -> accentColor
                                                            }
                                                        )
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

        val headerText = if (selectedDay != null) {
            "رویدادهای ${JalaliCalendar.toPersianDigits(selectedDay.toString())} ${JalaliCalendar.persianMonthName(currentMonth)}"
        } else {
            "همه رویدادهای ${JalaliCalendar.persianMonthName(currentMonth)}"
        }
        val listToShow = if (selectedDay != null) {
            dayEvents
        } else {
            eventsByDay.entries.sortedBy { it.key }.flatMap { it.value }
        }
        MokText(
            text = headerText,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Normal
        )
        if (listToShow.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                MokText(
                    text = "در این تاریخ رویدادی ثبت نشده است.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            listToShow.forEach { ev ->
                val detail = detailsByEventId[ev.id]
                val linkedTimer = detail?.linkedTimer ?: timers.firstOrNull { it.eventId == ev.id }
                SocialEventCard(
                    event = ev,
                    linkedTimer = linkedTimer,
                    rsvpSummary = detail?.rsvpSummary ?: SocialEventRsvpSummary(maxCapacity = ev.maxCapacity),
                    myRsvpStatus = detail?.myRsvpStatus.orEmpty(),
                    accentColor = accentColor,
                    nowMs = nowMs,
                    onClick = { onSelectEvent(ev) },
                    onRsvp = onRsvp?.let { cb -> { status -> cb(ev, status) } }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SocialEventRsvpQuickBar(
    myRsvpStatus: String,
    rsvpSummary: SocialEventRsvpSummary,
    isClosed: Boolean,
    onSelectRsvp: (SocialEventRsvpStatus) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (rsvpSummary.hasCapacityLimit) {
            val maxCap = rsvpSummary.maxCapacity.coerceAtLeast(1)
            val used = rsvpSummary.registeredCount.coerceIn(0, maxCap)
            val remaining = (maxCap - used).coerceAtLeast(0)
            val progress = used.toFloat() / maxCap.toFloat()
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(15.dp), tint = accentColor)
                        MokText(
                            text = "ثبت‌نام‌شده: ${JalaliCalendar.toPersianDigits(used.toString())} از ${JalaliCalendar.toPersianDigits(maxCap.toString())} نفر",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    MokText(
                        text = if (remaining == 0) "تکمیل ظرفیت" else "باقی‌مانده: ${JalaliCalendar.toPersianDigits(remaining.toString())} نفر",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Normal,
                        color = if (remaining == 0) MaterialTheme.colorScheme.error else accentColor
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                    color = if (remaining == 0) MaterialTheme.colorScheme.error else accentColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }
        } else if (rsvpSummary.registeredCount > 0 || rsvpSummary.maybeCount > 0) {
            MokText(
                text = "شرکت‌کنندگان تأییدشده: ${JalaliCalendar.toPersianDigits(rsvpSummary.registeredCount.toString())} نفر" +
                    if (rsvpSummary.maybeCount > 0) " • شاید: ${JalaliCalendar.toPersianDigits(rsvpSummary.maybeCount.toString())}" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val activeStatus = SocialEventRsvpStatus.fromRaw(myRsvpStatus)
            SocialEventRsvpStatus.entries.forEach { status ->
                val selected = activeStatus == status
                val enabled = !isClosed || status == SocialEventRsvpStatus.NOT_GOING
                val icon = when (status) {
                    SocialEventRsvpStatus.GOING -> Icons.Default.CheckCircle
                    SocialEventRsvpStatus.MAYBE -> Icons.Default.HelpOutline
                    SocialEventRsvpStatus.NOT_GOING -> Icons.Default.EventBusy
                }
                FilterChip(
                    selected = selected,
                    onClick = { onSelectRsvp(status) },
                    enabled = enabled,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rsvp_chip_${status.key.lowercase()}"),
                    label = {
                        MokText(
                            text = status.labelFa,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (status == SocialEventRsvpStatus.NOT_GOING) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            accentColor.copy(alpha = 0.16f)
                        }
                    )
                )
            }
        }
    }
}

@Composable
fun SocialEventCard(
    event: MusicEvent,
    linkedTimer: EventCountdownTimer?,
    rsvpSummary: SocialEventRsvpSummary,
    myRsvpStatus: String,
    accentColor: Color,
    nowMs: Long,
    onClick: () -> Unit,
    onRsvp: ((SocialEventRsvpStatus) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val lifecycle = event.effectiveLifecycleStatus(nowMs)
    val isCancelled = lifecycle == EventLifecycleStatus.CANCELLED
    val isEnded = lifecycle == EventLifecycleStatus.ENDED || lifecycle == EventLifecycleStatus.ARCHIVED
    val countdownText = if (!isCancelled && !isEnded) {
        formatPersianCountdownCompact(linkedTimer, event.startEpochMs, nowMs)
    } else ""
    val safeImage = remember(event.imageUrl) {
        val raw = event.imageUrl.trim()
        if (raw.isNotBlank() && UrlUtils.isSafeWebUrl(raw)) raw else ""
    }

    val statusLabel = when {
        isCancelled -> "لغو شده"
        isEnded -> "برگزار شده"
        lifecycle == EventLifecycleStatus.ONGOING -> "در حال برگزاری"
        else -> "آینده"
    }
    val statusColor = when {
        isCancelled -> MaterialTheme.colorScheme.error
        isEnded -> MaterialTheme.colorScheme.outline
        lifecycle == EventLifecycleStatus.ONGOING -> Color(0xFF0E7490)
        else -> accentColor
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("social_event_card_${event.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isCancelled) MaterialTheme.colorScheme.error.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (safeImage.isNotBlank()) {
                AsyncImage(
                    model = safeImage,
                    contentDescription = event.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                )
            }
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = statusColor.copy(alpha = 0.14f)
                        ) {
                            MokText(
                                text = statusLabel,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Normal,
                                color = statusColor
                            )
                        }
                        if (event.membersOnly) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(12.dp))
                                    MokText("مخصوص اعضا", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    if (countdownText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accentColor.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(13.dp), tint = accentColor)
                                MokText(
                                    text = countdownText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Normal,
                                    color = accentColor
                                )
                            }
                        }
                    }
                }

                MokText(
                    text = event.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val summary = event.resolvedShortSummary()
                if (summary.isNotBlank()) {
                    MokText(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isCancelled && event.cancellationReason.isNotBlank()) {
                    MokText(
                        text = "دلیل لغو: ${event.cancellationReason}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                val scheduleText = listOf(event.resolvedDateText(), event.resolvedTimeText())
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                if (scheduleText.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        MokText(scheduleText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (event.location.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        MokText(event.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (event.organizer.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        MokText("برگزارکننده: ${event.organizer}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                if (onRsvp != null && !isCancelled && !isEnded) {
                    val deadlineClosed = event.registrationDeadlineEpochMs > 0L && nowMs > event.registrationDeadlineEpochMs
                    SocialEventRsvpQuickBar(
                        myRsvpStatus = myRsvpStatus,
                        rsvpSummary = rsvpSummary,
                        isClosed = deadlineClosed || !event.registrationEnabled,
                        onSelectRsvp = onRsvp,
                        accentColor = accentColor
                    )
                }
            }
        }
    }
}
