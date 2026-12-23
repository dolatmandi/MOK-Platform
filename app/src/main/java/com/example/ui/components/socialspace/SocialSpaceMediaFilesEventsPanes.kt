package com.example.ui.components.socialspace

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ClubPublicProgram
import com.example.data.model.EventCountdownTimer
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.MusicEvent
import com.example.data.model.SocialEventDetailPayload
import com.example.data.model.SocialEventRsvpStatus
import com.example.data.model.SocialEventRsvpSummary
import com.example.data.model.SocialEventTimeBucket
import com.example.data.model.SocialSpaceMediaEntry
import com.example.data.model.Workshop
import com.example.ui.components.socialevents.SocialEventCard
import com.example.ui.components.socialevents.SocialEventsJalaliCalendarCard
import com.example.ui.components.socialevents.rememberTickingNowMs

@Composable
fun SocialSpaceMediaPane(
    mediaItems: List<SocialSpaceMediaEntry>,
    canUpload: Boolean,
    palette: SocialSpacePalette,
    onUploadClick: () -> Unit,
    onOpenImage: (List<String>, Int) -> Unit,
    onPlayVideo: (title: String, url: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val imageUrls = mediaItems.filter { it.kind == "IMAGE" }.map { it.url }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("social_space_media_pane"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (canUpload) {
            Button(
                onClick = onUploadClick,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.activeBlue, contentColor = palette.onActiveBlue)
            ) {
                Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                MokText("افزودن تصویر یا ویدئو", fontWeight = FontWeight.Normal)
            }
        }

        if (mediaItems.isEmpty()) {
            SocialSpaceEmptyCard(
                icon = Icons.Default.PermMedia,
                title = "تصویر یا ویدئویی موجود نیست",
                subtitle = "تصاویر و ویدئوهای اشتراک‌گذاری‌شده در گفتگوها، اطلاعیه‌ها و محتوای مجموعه اینجا جمع‌آوری می‌شوند.",
                palette = palette
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val cols = when {
                    maxWidth >= 720.dp -> 4
                    maxWidth >= 460.dp -> 3
                    else -> 2
                }
                val rows = mediaItems.chunked(cols)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { item ->
                                val isVideo = item.kind == "VIDEO"
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.subtleSurface)
                                        .clickable {
                                            if (isVideo) {
                                                onPlayVideo(item.title, item.url)
                                            } else {
                                                val idx = imageUrls.indexOf(item.url).coerceAtLeast(0)
                                                onOpenImage(imageUrls.ifEmpty { listOf(item.url) }, idx)
                                            }
                                        }
                                ) {
                                    AsyncImage(
                                        model = item.thumbnailUrl.ifBlank { item.url },
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (isVideo) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.62f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = "پخش ویدئو", tint = Color.White, modifier = Modifier.size(26.dp))
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .fillMaxWidth()
                                            .background(Color.Black.copy(alpha = 0.45f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        MokText(
                                            text = item.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            repeat(cols - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SocialSpaceFilesPane(
    fileItems: List<SocialSpaceMediaEntry>,
    canUpload: Boolean,
    palette: SocialSpacePalette,
    onUploadClick: () -> Unit,
    onOpenFile: (url: String, title: String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("social_space_files_pane"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (canUpload) {
            Button(
                onClick = onUploadClick,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.activeBlue, contentColor = palette.onActiveBlue)
            ) {
                Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                MokText("افزودن فایل یا سند", fontWeight = FontWeight.Normal)
            }
        }

        if (fileItems.isEmpty()) {
            SocialSpaceEmptyCard(
                icon = Icons.Default.Description,
                title = "فایل یا سندی ثبت نشده است",
                subtitle = "فایل‌های PDF، صوتی، نت‌ها و اسناد اشتراک‌گذاری‌شده در این بخش نگهداری می‌شوند.",
                palette = palette
            )
        } else {
            fileItems.forEach { file ->
                val isPdf = file.mimeType.contains("pdf", true) || file.url.endsWith(".pdf", true)
                val isAudio = file.kind == "AUDIO" || file.mimeType.startsWith("audio/", true)
                val sourceLabel = when (file.source.uppercase()) {
                    "CHAT" -> "گفتگو"
                    "ANNOUNCEMENT" -> "اطلاعیه"
                    "EXCLUSIVE" -> "اختصاصی"
                    else -> "مجموعه"
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .clickable { onOpenFile(file.url, file.fileName.ifBlank { file.title }) },
                    shape = RoundedCornerShape(16.dp),
                    color = palette.cardBackground,
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.activeBlueContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    isPdf -> Icons.Default.PictureAsPdf
                                    isAudio -> Icons.Default.AudioFile
                                    else -> Icons.Default.Description
                                },
                                contentDescription = null,
                                tint = palette.activeBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            MokText(
                                text = file.fileName.ifBlank { file.title },
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val meta = listOfNotNull(
                                sourceLabel,
                                formatFileSizeFa(file.sizeBytes).takeIf { it.isNotBlank() },
                                file.uploaderName.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            MokText(meta, style = MaterialTheme.typography.labelSmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Default.Download, contentDescription = "دریافت فایل", tint = palette.activeBlue, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SocialSpaceEventsPane(
    events: List<MusicEvent>,
    workshops: List<Workshop>,
    programs: List<ClubPublicProgram>,
    palette: SocialSpacePalette,
    onOpenEvent: (MusicEvent) -> Unit,
    onOpenWorkshop: (Workshop) -> Unit,
    modifier: Modifier = Modifier,
    eventTimers: List<EventCountdownTimer> = emptyList(),
    eventDetailsById: Map<String, SocialEventDetailPayload> = emptyMap(),
    canCreateEvent: Boolean = false,
    onCreateEventClick: (() -> Unit)? = null,
    onRsvpEvent: ((MusicEvent, SocialEventRsvpStatus) -> Unit)? = null,
    overrideNowMs: Long? = null
) {
    val nowMs = rememberTickingNowMs(overrideNowMs)
    var selectedBucket by remember { mutableStateOf(SocialEventTimeBucket.UPCOMING) }

    val filteredEvents = remember(events, selectedBucket, nowMs) {
        when (selectedBucket) {
            SocialEventTimeBucket.NEARBY -> events.filter { ev ->
                val st = ev.effectiveLifecycleStatus(nowMs)
                st != EventLifecycleStatus.ENDED &&
                    st != EventLifecycleStatus.ARCHIVED &&
                    st != EventLifecycleStatus.CANCELLED &&
                    (ev.startEpochMs == 0L || ev.startEpochMs <= nowMs + 14L * 24L * 60L * 60L * 1000L)
            }.sortedBy { if (it.startEpochMs > 0L) it.startEpochMs else Long.MAX_VALUE }
            SocialEventTimeBucket.UPCOMING -> events.filter { ev ->
                val st = ev.effectiveLifecycleStatus(nowMs)
                st != EventLifecycleStatus.ENDED && st != EventLifecycleStatus.ARCHIVED
            }.sortedBy { if (it.startEpochMs > 0L) it.startEpochMs else Long.MAX_VALUE }
            SocialEventTimeBucket.PAST -> events.filter { ev ->
                val st = ev.effectiveLifecycleStatus(nowMs)
                st == EventLifecycleStatus.ENDED || st == EventLifecycleStatus.ARCHIVED
            }.sortedByDescending { it.startEpochMs }
            SocialEventTimeBucket.CALENDAR -> events
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("social_space_events_pane"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MokText(
                text = "رویدادها و تقویم اجتماعی",
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary,
                fontWeight = FontWeight.Normal
            )
            if (canCreateEvent && onCreateEventClick != null) {
                androidx.compose.material3.Button(
                    onClick = onCreateEventClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("social_space_create_event_button")
                ) {
                    MokText("ایجاد رویداد جدید", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (events.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SocialEventTimeBucket.entries.forEach { bucket ->
                    androidx.compose.material3.FilterChip(
                        selected = selectedBucket == bucket,
                        onClick = { selectedBucket = bucket },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("events_bucket_${bucket.key.lowercase()}"),
                        label = { MokText(bucket.labelFa, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        if (events.isEmpty() && workshops.isEmpty() && programs.isEmpty()) {
            SocialSpaceEmptyCard(
                icon = Icons.Default.Event,
                title = "رویداد یا برنامه‌ای ثبت نشده است",
                subtitle = "برنامه‌ها، کارگاه‌ها و رویدادهای مرتبط با این مجموعه در اینجا نمایش داده می‌شوند.",
                palette = palette
            )
            return
        }

        if (programs.isNotEmpty()) {
            MokText("برنامه‌های عمومی مجموعه", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, fontWeight = FontWeight.Normal)
            programs.forEach { prog ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = palette.cardBackground,
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MokText(prog.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, fontWeight = FontWeight.Normal)
                        if (prog.dateTimeText.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = palette.activeBlue, modifier = Modifier.size(16.dp))
                                MokText(prog.dateTimeText, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        }
                        if (prog.location.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(16.dp))
                                MokText(prog.location, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                            }
                        }
                        if (prog.description.isNotBlank()) {
                            MokText(prog.description, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        }
                    }
                }
            }
        }

        if (events.isNotEmpty()) {
            if (selectedBucket == SocialEventTimeBucket.CALENDAR) {
                SocialEventsJalaliCalendarCard(
                    events = events,
                    accentColor = palette.activeBlue,
                    onSelectEvent = onOpenEvent,
                    overrideNowMs = nowMs,
                    detailsByEventId = eventDetailsById,
                    timers = eventTimers,
                    onRsvp = onRsvpEvent
                )
            } else if (filteredEvents.isEmpty()) {
                SocialSpaceEmptyCard(
                    icon = Icons.Default.Event,
                    title = "موردی در بخش «${selectedBucket.labelFa}» وجود ندارد",
                    subtitle = "می‌توانید سایر فیلترها یا نمای تقویم را بررسی کنید.",
                    palette = palette
                )
            } else {
                filteredEvents.forEach { ev ->
                    val detail = eventDetailsById[ev.id]
                    val linkedTimer = detail?.linkedTimer ?: eventTimers.firstOrNull { it.eventId == ev.id }
                    SocialEventCard(
                        event = ev,
                        linkedTimer = linkedTimer,
                        rsvpSummary = detail?.rsvpSummary ?: SocialEventRsvpSummary(maxCapacity = ev.maxCapacity),
                        myRsvpStatus = detail?.myRsvpStatus.orEmpty(),
                        accentColor = palette.activeBlue,
                        nowMs = nowMs,
                        onClick = { onOpenEvent(ev) },
                        onRsvp = onRsvpEvent?.let { cb -> { status -> cb(ev, status) } }
                    )
                }
            }
        }

        if (workshops.isNotEmpty()) {
            MokText("کارگاه‌ها", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, fontWeight = FontWeight.Normal)
            workshops.forEach { ws ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenWorkshop(ws) },
                    shape = RoundedCornerShape(16.dp),
                    color = palette.cardBackground,
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.subtleSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.School, contentDescription = null, tint = palette.activeBlue)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            MokText(ws.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, fontWeight = FontWeight.Normal)
                            if (ws.instructor.isNotBlank()) {
                                MokText("مدرس: ${ws.instructor}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                            if (ws.dateText.isNotBlank()) {
                                MokText(formatPersianDigits(ws.dateText), style = MaterialTheme.typography.labelSmall, color = palette.activeBlue)
                            }
                        }
                    }
                }
            }
        }
    }
}
