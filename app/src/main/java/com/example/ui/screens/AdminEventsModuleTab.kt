package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.data.model.AdminAuditLog
import com.example.data.model.Campaign
import com.example.data.model.CountdownScope
import com.example.data.model.DebateParticipantRecord
import com.example.data.model.DebateTopicConfig
import com.example.data.model.EventBannerConfig
import com.example.data.model.EventCalendarEntry
import com.example.data.model.EventCategory
import com.example.data.model.EventCountdownTimer
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.EventRegistrationApplication
import com.example.data.model.EventsRedesignSeedData
import com.example.data.model.HomeEventsDisplayConfig
import com.example.data.model.MusicEvent
import com.example.data.model.OrganizationItem
import com.example.data.model.OunBaManNeedItem
import com.example.data.model.OunBaManViewpoint
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.TimerDisplayPlacement
import com.example.data.model.UserRole
import com.example.data.model.Workshop
import com.example.data.model.distinctByNormalizedId
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.MediaUploadHandler
import com.example.ui.components.MediaUploadKind
import com.example.ui.components.PersianDateTimePickerDialog
import com.example.ui.components.UniversalMediaUploadField
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar
import com.example.util.PosterMediaValidator
import com.example.util.PosterValidationResult
import com.example.util.ServerClock
import java.io.File

enum class AdminEventsSubView(val key: String, val titleFa: String) {
    ALL_EVENTS("ALL_EVENTS", "فهرست تمام رویدادها"),
    SIX_EVENTS("SIX_EVENTS", "شش رویداد و بنرها"),
    CALENDAR("CALENDAR", "تقویم شمسی رویدادها"),
    CAMPAIGN_OUN_BA_MAN("CAMPAIGN_OUN_BA_MAN", "پویش آن با من"),
    DEBATE_AND_CAMPAIGN("DEBATE_AND_CAMPAIGN", "کرسی مناظره و آن با من"),
    APPLICATIONS("APPLICATIONS", "درخواست‌های شش رویداد"),
    COUNTDOWNS("COUNTDOWNS", "مدیریت شمارش معکوس"),
    POSTERS("POSTERS", "پوستر و تصاویر"),
    HOME_DISPLAY("HOME_DISPLAY", "نمایش صفحه اصلی"),
    CATEGORIES("CATEGORIES", "تنظیمات و دسته‌بندی‌ها"),
    AUDIT_LOGS("AUDIT_LOGS", "تاریخچه تغییرات")
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.adminEventsModuleSection(
    portalSession: PortalAuthSession,
    activeSubView: AdminEventsSubView,
    onSelectSubView: (AdminEventsSubView) -> Unit,
    events: List<MusicEvent>,
    workshops: List<Workshop>,
    timers: List<EventCountdownTimer>,
    eventCategories: List<EventCategory>,
    organizations: List<OrganizationItem>,
    homeConfig: HomeEventsDisplayConfig,
    auditLogs: List<AdminAuditLog>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedCategoryFilter: String,
    onCategoryFilterChange: (String) -> Unit,
    selectedTimeFilter: String,
    onTimeFilterChange: (String) -> Unit,
    selectedStatusFilter: String,
    onStatusFilterChange: (String) -> Unit,
    onOpenCreateEvent: () -> Unit,
    onEditEvent: (MusicEvent) -> Unit,
    onCloneEvent: (String) -> Unit,
    onUpdateEventStatus: (String, String) -> Unit,
    onReorderEvents: (List<String>) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onOpenCreateWorkshop: () -> Unit,
    onEditWorkshop: (Workshop) -> Unit,
    onDeleteWorkshop: (String) -> Unit,
    onOpenCreateTimer: () -> Unit,
    onEditTimer: (EventCountdownTimer) -> Unit,
    onSaveTimer: (EventCountdownTimer) -> Unit,
    onDeleteTimer: (String) -> Unit,
    onUpdateEventPoster: (eventId: String, posterUrl: String) -> Unit,
    onUploadEventPosterBytes: (eventId: String, fileName: String, bytes: ByteArray, mime: String, localFallbackUrl: String, onUploaded: (String) -> Unit) -> Unit,
    onSaveEvent: (MusicEvent) -> Unit,
    onSaveHomeConfig: (HomeEventsDisplayConfig) -> Unit,
    onSaveCategory: (EventCategory) -> Unit,
    onToggleCategoryActive: (String, Boolean) -> Unit,
    onRefreshAuditLogs: () -> Unit,
    eventBannerConfigs: List<EventBannerConfig> = EventsRedesignSeedData.defaultBannerConfigs,
    eventCalendarEntries: List<EventCalendarEntry> = EventsRedesignSeedData.defaultCalendarEntries,
    debateTopicConfig: DebateTopicConfig = EventsRedesignSeedData.defaultDebateTopic,
    debateParticipants: List<DebateParticipantRecord> = emptyList(),
    ounBaManNeeds: List<OunBaManNeedItem> = EventsRedesignSeedData.defaultOunBaManNeeds,
    ounBaManViewpoints: List<OunBaManViewpoint> = EventsRedesignSeedData.defaultOunBaManViewpoints,
    eventRegistrations: List<EventRegistrationApplication> = emptyList(),
    adminAppEventFilter: String = "ALL",
    onAdminAppEventFilterChange: (String) -> Unit = {},
    adminAppStatusFilter: String = "ALL",
    onAdminAppStatusFilterChange: (String) -> Unit = {},
    onSaveEventBanner: (EventBannerConfig) -> Unit = {},
    onUploadSixEventMediaBytes: (folder: String, fileName: String, bytes: ByteArray, mime: String, onUploaded: (String) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onSaveCalendarEntry: (EventCalendarEntry) -> Unit = {},
    onDeleteCalendarEntry: (String) -> Unit = {},
    onSaveDebateTopic: (DebateTopicConfig) -> Unit = {},
    onUpdateDebateParticipant: (id: String, statusKey: String, side: String, subRole: String, teamName: String, note: String) -> Unit = { _, _, _, _, _, _ -> },
    onDeclareDebateWinner: (winnerSide: String, finalResultText: String) -> Unit = { _, _ -> },
    onSaveOunBaManNeed: (OunBaManNeedItem) -> Unit = {},
    onDeleteOunBaManNeed: (String) -> Unit = {},
    onUpdateOunBaManProgress: (needId: String, statusKey: String, adminNotes: String) -> Unit = { _, _, _ -> },
    onToggleOunBaManViewpointApproved: (viewpointId: String, approved: Boolean) -> Unit = { _, _ -> },
    submittedCityNeeds: List<com.example.data.model.OunBaManSubmittedNeedItem> = emptyList(),
    onRefreshCityNeeds: () -> Unit = {},
    onUpdateCityNeed: (needId: String, statusKey: String, adminNotes: String, onResult: (Boolean, String) -> Unit) -> Unit = { _, _, _, cb -> cb(true, "") },
    onUpdateEventRegistrationStatus: (applicationId: String, statusKey: String, adminNotes: String) -> Unit = { _, _, _ -> }
) {
    val isOwner = portalSession.role == UserRole.OWNER
    val canCreateEvents = portalSession.hasPermission("EVENTS_CREATE")
    val canEditEvents = portalSession.hasPermission("EVENTS_EDIT")
    val canPublishEvents = portalSession.hasPermission("EVENTS_PUBLISH")
    val canManagePosters = portalSession.hasPermission("EVENTS_POSTERS")
    val canDeleteEvents = portalSession.hasPermission("EVENTS_DELETE")
    val canManageTimers = portalSession.hasPermission("TIMERS")

    val uniqueEvents = events.distinctByNormalizedId { it.id }
        .sortedWith(compareBy<MusicEvent>({ it.priorityOrder }, { it.startEpochMs.takeIf { s -> s > 0L } ?: Long.MAX_VALUE }))
    val uniqueCategories = eventCategories.distinctByNormalizedId { it.id }.sortedBy { it.sortOrder }
    val uniqueWorkshops = workshops.distinctByNormalizedId { it.id }

    // Top Header + Primary Create Event Button
    item {
        BetmoLuxuryGlassCard(
            shape = RoundedCornerShape(18.dp),
            borderStroke = BorderStroke(1.3.dp, GoldAccent.copy(alpha = 0.65f))
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MokText(
                    text = "مدیریت رویدادها و شمارش معکوس",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                MokText(
                    text = "مدیریت یکپارچه تعریف رویداد، تقویم شمسی، پوستر، شمارش معکوس، نمایش در صفحه اصلی و تاریخچه تغییرات",
                    style = MaterialTheme.typography.bodySmall,
                    color = DeepGold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (canCreateEvents) {
                        Button(
                            onClick = onOpenCreateEvent,
                            colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                            modifier = Modifier
                                .weight(1.35f)
                                .heightIn(min = 48.dp)
                                .testTag("admin_create_event_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = GoldLight)
                            Spacer(Modifier.width(6.dp))
                            MokText("+ ایجاد رویداد جدید", fontWeight = FontWeight.Normal)
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenCreateWorkshop,
                        border = BorderStroke(1.2.dp, DarkBrown),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_create_workshop_btn")
                    ) {
                        MokText("کارگاه جدید", color = TextPrimary, fontWeight = FontWeight.Normal)
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AdminEventsSubView.entries.forEach { sub ->
                        FilterChip(
                            selected = activeSubView == sub,
                            onClick = { onSelectSubView(sub) },
                            label = { MokText(sub.titleFa, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MokDeepNavy,
                                selectedLabelColor = GoldLight
                            ),
                            modifier = Modifier.testTag("admin_events_subview_${sub.key}")
                        )
                    }
                }
            }
        }
    }

    when (activeSubView) {
        AdminEventsSubView.ALL_EVENTS -> {
            val nowMs = ServerClock.nowMs()
            item {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "جستجو") },
                            label = { MokText("جستجو در رویدادها (عنوان، شهر، محل، برگزارکننده)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_events_search_input")
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("ALL" to "همه زمان‌ها", "UPCOMING" to "پیش‌رو", "ONGOING" to "در حال برگزاری", "PAST" to "پایان‌یافته").forEach { (key, lbl) ->
                                FilterChip(
                                    selected = selectedTimeFilter == key,
                                    onClick = { onTimeFilterChange(key) },
                                    label = { MokText(lbl, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilterChip(
                                selected = selectedStatusFilter == "ALL",
                                onClick = { onStatusFilterChange("ALL") },
                                label = { MokText("همه وضعیت‌ها", style = MaterialTheme.typography.labelSmall) }
                            )
                            EventLifecycleStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = selectedStatusFilter == st.key,
                                    onClick = { onStatusFilterChange(st.key) },
                                    label = { MokText(st.titleFa, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilterChip(
                                selected = selectedCategoryFilter == "ALL",
                                onClick = { onCategoryFilterChange("ALL") },
                                label = { MokText("همه دسته‌ها", style = MaterialTheme.typography.labelSmall) }
                            )
                            uniqueCategories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategoryFilter == cat.id,
                                    onClick = { onCategoryFilterChange(cat.id) },
                                    label = { MokText(cat.title, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }

            val filteredEvents = uniqueEvents.filter { ev ->
                val matchesQuery = searchQuery.isBlank() ||
                    ev.title.contains(searchQuery, ignoreCase = true) ||
                    ev.city.contains(searchQuery, ignoreCase = true) ||
                    ev.location.contains(searchQuery, ignoreCase = true) ||
                    ev.organizer.contains(searchQuery, ignoreCase = true)
                val matchesCategory = selectedCategoryFilter == "ALL" || ev.categoryId == selectedCategoryFilter
                val effStatus = ev.effectiveLifecycleStatus(nowMs)
                val matchesStatus = selectedStatusFilter == "ALL" || effStatus.key == selectedStatusFilter
                val matchesTime = when (selectedTimeFilter) {
                    "UPCOMING" -> ev.startEpochMs > nowMs && effStatus != EventLifecycleStatus.ENDED && effStatus != EventLifecycleStatus.ARCHIVED
                    "ONGOING" -> effStatus == EventLifecycleStatus.ONGOING
                    "PAST" -> effStatus == EventLifecycleStatus.ENDED || (ev.endEpochMs > 0L && ev.endEpochMs < nowMs)
                    else -> true
                }
                matchesQuery && matchesCategory && matchesStatus && matchesTime
            }

            if (filteredEvents.isEmpty()) {
                item {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                        MokText(
                            text = "هیچ رویدادی با فیلترهای انتخابی یافت نشد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                itemsIndexed(filteredEvents, key = { idx, ev -> "adm_mod_ev_${ev.id.ifBlank { idx.toString() }}" }) { idx, ev ->
                    val effStatus = ev.effectiveLifecycleStatus(nowMs)
                    val catTitle = uniqueCategories.firstOrNull { it.id == ev.categoryId }?.title ?: ev.categoryId
                    val linkedTimer = timers.firstOrNull { it.eventId == ev.id }
                    BetmoLuxuryGlassCard(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("admin_event_card_${ev.id}")
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (ev.imageUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = ev.imageUrl,
                                        contentDescription = ev.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    MokText(ev.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                                    MokText(
                                        text = "$catTitle • ${effStatus.titleFa}${if (ev.featuredOnHome) " • ویژه خانه" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (effStatus == EventLifecycleStatus.CANCELLED) StageBurgundy else DeepGold,
                                        fontWeight = FontWeight.Normal
                                    )
                                    MokText(
                                        text = "${ev.resolvedDateText()} ${ev.resolvedTimeText()} • ${ev.location.ifBlank { ev.city }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                    if (linkedTimer != null) {
                                        val rem = linkedTimer.remainingAt(nowMs)
                                        MokText(
                                            text = if (!linkedTimer.active) "شمارش معکوس متصل: غیرفعال"
                                            else if (rem.isExpired) "شمارش معکوس متصل: سررسید رسیده"
                                            else "شمارش معکوس متصل: ${JalaliCalendar.toPersianDigits("${rem.days} روز و ${rem.hours} ساعت")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TraditionalJade
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (canEditEvents) {
                                    IconButton(
                                        enabled = idx > 0,
                                        onClick = {
                                            val ids = uniqueEvents.map { it.id }.toMutableList()
                                            val curIdx = ids.indexOf(ev.id)
                                            if (curIdx > 0) {
                                                ids.removeAt(curIdx)
                                                ids.add(curIdx - 1, ev.id)
                                                onReorderEvents(ids)
                                            }
                                        },
                                        modifier = Modifier.testTag("admin_ev_up_${ev.id}")
                                    ) { Icon(Icons.Default.ArrowUpward, contentDescription = "افزایش اولویت", tint = DarkBrown) }

                                    IconButton(
                                        enabled = idx < filteredEvents.lastIndex,
                                        onClick = {
                                            val ids = uniqueEvents.map { it.id }.toMutableList()
                                            val curIdx = ids.indexOf(ev.id)
                                            if (curIdx >= 0 && curIdx < ids.lastIndex) {
                                                ids.removeAt(curIdx)
                                                ids.add(curIdx + 1, ev.id)
                                                onReorderEvents(ids)
                                            }
                                        },
                                        modifier = Modifier.testTag("admin_ev_down_${ev.id}")
                                    ) { Icon(Icons.Default.ArrowDownward, contentDescription = "کاهش اولویت", tint = DarkBrown) }

                                    IconButton(
                                        onClick = { onEditEvent(ev) },
                                        modifier = Modifier.testTag("admin_ev_edit_${ev.id}")
                                    ) { Icon(Icons.Default.Edit, contentDescription = "ویرایش رویداد", tint = DarkBrown) }
                                }
                                if (canCreateEvents) {
                                    IconButton(
                                        onClick = { onCloneEvent(ev.id) },
                                        modifier = Modifier.testTag("admin_ev_clone_${ev.id}")
                                    ) { Icon(Icons.Default.ContentCopy, contentDescription = "تکثیر رویداد", tint = DeepGold) }
                                }
                                if (canDeleteEvents) {
                                    IconButton(
                                        onClick = { onDeleteEvent(ev.id) },
                                        modifier = Modifier.testTag("admin_ev_delete_${ev.id}")
                                    ) { Icon(Icons.Default.Delete, contentDescription = "حذف رویداد", tint = MaterialTheme.colorScheme.error) }
                                }
                            }

                            if (canPublishEvents) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(
                                        EventLifecycleStatus.PUBLISHED,
                                        EventLifecycleStatus.CANCELLED,
                                        EventLifecycleStatus.ARCHIVED
                                    ).forEach { targetSt ->
                                        FilterChip(
                                            selected = effStatus == targetSt,
                                            onClick = { onUpdateEventStatus(ev.id, targetSt.key) },
                                            label = { MokText(targetSt.titleFa, style = MaterialTheme.typography.labelSmall) },
                                            modifier = Modifier.testTag("admin_ev_status_${ev.id}_${targetSt.key}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Preserve Workshops list under Events section
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = GoldAccent.copy(alpha = 0.45f))
                MokText(
                    text = "کارگاه‌های آموزشی متصل و مستقل (${uniqueWorkshops.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            }
            itemsIndexed(uniqueWorkshops, key = { idx, ws -> "adm_ws_${ws.id.ifBlank { idx.toString() }}" }) { _, ws ->
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            MokText("کارگاه: ${ws.title}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                            MokText("${ws.displayTypeOrPriceLabel()} | مدرس: ${ws.instructor}", style = MaterialTheme.typography.bodySmall, color = DeepGold)
                        }
                        IconButton(onClick = { onEditWorkshop(ws) }) { Icon(Icons.Default.Edit, contentDescription = "ویرایش کارگاه", tint = DarkBrown) }
                        IconButton(onClick = { onDeleteWorkshop(ws.id) }) { Icon(Icons.Default.Delete, contentDescription = "حذف کارگاه", tint = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }

        AdminEventsSubView.COUNTDOWNS -> {
            item {
                if (canManageTimers) {
                    Button(
                        onClick = onOpenCreateTimer,
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("admin_add_timer_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = GoldLight)
                        Spacer(Modifier.width(8.dp))
                        MokText("افزودن شمارش معکوس رویداد جدید", fontWeight = FontWeight.Normal)
                    }
                } else {
                    MokText("دسترسی مدیریت شمارش معکوس برای این حساب فعال نیست.", color = StageBurgundy)
                }
            }
            val nowMs = ServerClock.nowMs()
            itemsIndexed(timers, key = { idx, t -> "adm_timer_${t.id.ifBlank { idx.toString() }}" }) { _, timer ->
                val linkedEv = uniqueEvents.firstOrNull { it.id == timer.eventId }
                val rem = timer.remainingAt(nowMs)
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Timer, contentDescription = null, tint = DeepGold)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                MokText(timer.resolvedTitle(), style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                MokText(
                                    text = buildString {
                                        append(timer.effectivePlacement.titleFa)
                                        if (linkedEv != null) append(" • متصل به: ${linkedEv.title}")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepGold
                                )
                                MokText(
                                    text = if (!timer.active) "غیرفعال"
                                    else if (rem.isExpired) "سررسید گذشته: ${timer.expiredMessage}"
                                    else "باقی‌مانده: ${JalaliCalendar.toPersianDigits("${rem.days} روز، ${rem.hours} ساعت، ${rem.minutes} دقیقه")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (!timer.active || rem.isExpired) StageBurgundy else TraditionalJade
                                )
                            }
                            if (canManageTimers) {
                                Switch(
                                    checked = timer.active,
                                    onCheckedChange = { checked -> onSaveTimer(timer.copy(active = checked)) }
                                )
                                IconButton(
                                    onClick = { onEditTimer(timer) },
                                    modifier = Modifier.testTag("admin_edit_timer_${timer.id}")
                                ) { Icon(Icons.Default.Edit, contentDescription = "ویرایش تایمر", tint = DarkBrown) }
                                IconButton(
                                    onClick = { onDeleteTimer(timer.id) },
                                    modifier = Modifier.testTag("admin_delete_timer_${timer.id}")
                                ) { Icon(Icons.Default.Delete, contentDescription = "حذف تایمر", tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }

        AdminEventsSubView.POSTERS -> {
            item {
                MokText(
                    text = "مدیریت پوستر و گالری تصاویر رویدادها (بدون نیاز به حذف رویداد)",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            }
            itemsIndexed(uniqueEvents, key = { idx, ev -> "adm_poster_${ev.id.ifBlank { idx.toString() }}" }) { _, ev ->
                PosterManagementCard(
                    event = ev,
                    canEditPoster = canManagePosters,
                    onUpdatePosterUrl = { newUrl -> onUpdateEventPoster(ev.id, newUrl) },
                    onUploadPosterBytes = onUploadEventPosterBytes,
                    onSaveEvent = onSaveEvent
                )
            }
        }

        AdminEventsSubView.HOME_DISPLAY -> {
            item {
                if (!isOwner) {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                        MokText(
                            text = "تنظیمات نمایش رویدادها در صفحه اصلی فقط توسط مالک سامانه (OWNER) قابل تغییر است.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StageBurgundy,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    HomeDisplayConfigEditorCard(
                        config = homeConfig,
                        events = uniqueEvents,
                        onSave = onSaveHomeConfig
                    )
                }
            }
        }

        AdminEventsSubView.CATEGORIES -> {
            item {
                if (!isOwner) {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                        MokText(
                            text = "مدیریت دسته‌بندی‌های رویداد فقط در اختیار مالک سامانه (OWNER) است.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StageBurgundy,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    EventCategoriesManagerCard(
                        categories = uniqueCategories,
                        onSaveCategory = onSaveCategory,
                        onToggleActive = onToggleCategoryActive
                    )
                }
            }
        }

        AdminEventsSubView.AUDIT_LOGS -> {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MokText(
                        text = "تاریخچه تغییرات رویدادها و شمارش معکوس",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    IconButton(onClick = onRefreshAuditLogs) {
                        Icon(Icons.Default.Refresh, contentDescription = "به‌روزرسانی تاریخچه", tint = DarkBrown)
                    }
                }
            }
            val eventLogs = auditLogs.filter {
                val tt = it.targetType.lowercase()
                val at = it.actionType.uppercase()
                tt in setOf("events", "event_countdown_timers", "event_categories", "mok_events_display_config") ||
                    at.contains("EVENT") || at.contains("TIMER")
            }
            if (eventLogs.isEmpty()) {
                item {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                        MokText(
                            text = "هنوز رخداد تغییری برای رویدادها یا شمارش معکوس ثبت نشده است.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                    itemsIndexed(eventLogs, key = { idx, log -> "ev_log_${log.id.ifBlank { idx.toString() }}" }) { _, log ->
                        BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                MokText("${log.actionType} • ${log.actorUsername} (${log.actorRole})", style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                                MokText(log.summary, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                if (log.createdAt.isNotBlank()) {
                                    MokText(log.createdAt, style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                }
                            }
                        }
                    }
                }
            }

            AdminEventsSubView.SIX_EVENTS -> adminSixEventsBannersSection(
                bannerConfigs = eventBannerConfigs,
                onSaveBanner = onSaveEventBanner,
                onUploadImageBytes = onUploadSixEventMediaBytes
            )

            AdminEventsSubView.CALENDAR -> adminSixEventsCalendarSection(
                calendarEntries = eventCalendarEntries,
                onSaveEntry = onSaveCalendarEntry,
                onDeleteEntry = onDeleteCalendarEntry
            )

            AdminEventsSubView.CAMPAIGN_OUN_BA_MAN -> adminOunBaManCampaignSection(
                ounBaManNeeds = ounBaManNeeds,
                ounBaManViewpoints = ounBaManViewpoints,
                onSaveOunBaManNeed = onSaveOunBaManNeed,
                onDeleteOunBaManNeed = onDeleteOunBaManNeed,
                onUpdateOunBaManProgress = onUpdateOunBaManProgress,
                onToggleViewpointApproved = onToggleOunBaManViewpointApproved,
                submittedCityNeeds = submittedCityNeeds,
                onRefreshCityNeeds = onRefreshCityNeeds,
                onUpdateCityNeed = onUpdateCityNeed
            )

            AdminEventsSubView.DEBATE_AND_CAMPAIGN -> adminDebateAndOunBaManSection(
                debateTopic = debateTopicConfig,
                debateParticipants = debateParticipants,
                ounBaManNeeds = ounBaManNeeds,
                ounBaManViewpoints = ounBaManViewpoints,
                onSaveDebateTopic = onSaveDebateTopic,
                onUpdateDebateParticipant = onUpdateDebateParticipant,
                onDeclareDebateWinner = onDeclareDebateWinner,
                onSaveOunBaManNeed = onSaveOunBaManNeed,
                onDeleteOunBaManNeed = onDeleteOunBaManNeed,
                onUpdateOunBaManProgress = onUpdateOunBaManProgress,
                onToggleViewpointApproved = onToggleOunBaManViewpointApproved,
                submittedCityNeeds = submittedCityNeeds,
                onRefreshCityNeeds = onRefreshCityNeeds,
                onUpdateCityNeed = onUpdateCityNeed
            )

            AdminEventsSubView.APPLICATIONS -> adminEventApplicationsSection(
                applications = eventRegistrations,
                selectedEventFilter = adminAppEventFilter,
                onEventFilterChange = onAdminAppEventFilterChange,
                selectedStatusFilter = adminAppStatusFilter,
                onStatusFilterChange = onAdminAppStatusFilterChange,
                onUpdateApplicationStatus = onUpdateEventRegistrationStatus
            )
        }
    }

@Composable
private fun PosterManagementCard(
    event: MusicEvent,
    canEditPoster: Boolean,
    onUpdatePosterUrl: (String) -> Unit,
    onUploadPosterBytes: (eventId: String, fileName: String, bytes: ByteArray, mime: String, localFallbackUrl: String, onUploaded: (String) -> Unit) -> Unit,
    onSaveEvent: (MusicEvent) -> Unit
) {
    val context = LocalContext.current
    var feedback by remember(event.id) { mutableStateOf<String?>(null) }
    var galleryInput by remember(event.id) { mutableStateOf("") }

    val posterPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            when (val res = PosterMediaValidator.validateAndSaveLocalPoster(context, uri, event.id.ifBlank { "ev" })) {
                is PosterValidationResult.Invalid -> feedback = res.message
                is PosterValidationResult.Valid -> {
                    val filePath = res.storedUrlOrPath.removePrefix("file://")
                    val bytes = runCatching { File(filePath).readBytes() }.getOrNull()
                    if (bytes != null) {
                        onUploadPosterBytes(
                            event.id.ifBlank { "ev_${System.currentTimeMillis()}" },
                            "poster_${event.id.ifBlank { "ev" }}.jpg",
                            bytes,
                            res.mimeType,
                            res.storedUrlOrPath
                        ) { uploadedUrl ->
                            onUpdatePosterUrl(uploadedUrl)
                            feedback = "پوستر رویداد ثبت شد."
                        }
                    } else {
                        onUpdatePosterUrl(res.storedUrlOrPath)
                        feedback = "پوستر در حافظه برنامه ذخیره شد."
                    }
                }
            }
        }
    }

    BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MokText(event.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
            if (event.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = event.imageUrl,
                    contentDescription = "پوستر ${event.title}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CreamBg,
                    modifier = Modifier.fillMaxWidth().height(72.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, tint = DeepGold)
                        Spacer(Modifier.width(6.dp))
                        MokText("پوستری ثبت نشده است", style = MaterialTheme.typography.bodySmall, color = DeepGold)
                    }
                }
            }

            if (canEditPoster) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { posterPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        MokText(if (event.imageUrl.isBlank()) "انتخاب پوستر" else "تعویض پوستر", fontWeight = FontWeight.Normal)
                    }
                    if (event.imageUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                onUpdatePosterUrl("")
                                feedback = "پوستر حذف شد."
                            },
                            border = BorderStroke(1.dp, StageBurgundy),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            MokText("حذف پوستر", color = StageBurgundy)
                        }
                    }
                }

                MokText("گالری تصاویر تکمیلی (${event.galleryImages.size})", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = galleryInput,
                        onValueChange = { galleryInput = it },
                        label = { MokText("نشانی تصویر گالری (https://...)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val clean = galleryInput.trim()
                            if (clean.isNotBlank() && PosterMediaValidator.isSafePosterUrl(clean)) {
                                onSaveEvent(event.copy(galleryImages = (event.galleryImages + clean).distinct()))
                                galleryInput = ""
                                feedback = "تصویر به گالری افزوده شد."
                            } else {
                                feedback = "نشانی تصویر معتبر نیست."
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { MokText("افزودن") }
                }
            }

            feedback?.let {
                MokText(it, style = MaterialTheme.typography.labelSmall, color = TraditionalJade)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeDisplayConfigEditorCard(
    config: HomeEventsDisplayConfig,
    events: List<MusicEvent>,
    onSave: (HomeEventsDisplayConfig) -> Unit
) {
    var showHomeWidget by remember(config) { mutableStateOf(config.showHomeWidget) }
    var primaryEventId by remember(config) { mutableStateOf(config.primaryEventId) }
    var showPoster by remember(config) { mutableStateOf(config.showPoster) }
    var showShortDescription by remember(config) { mutableStateOf(config.showShortDescription) }
    var showLocation by remember(config) { mutableStateOf(config.showLocation) }
    var showTicketButton by remember(config) { mutableStateOf(config.showTicketButton) }
    var showRegistrationButton by remember(config) { mutableStateOf(config.showRegistrationButton) }
    var showDetailsButton by remember(config) { mutableStateOf(config.showDetailsButton) }
    var blockOrder by remember(config) {
        mutableStateOf(
            config.infoBlockOrder.ifEmpty { listOf("POSTER", "COUNTDOWN", "DESCRIPTION", "LOCATION", "ACTIONS") }
        )
    }

    val blockLabels = mapOf(
        "POSTER" to "پوستر رویداد",
        "COUNTDOWN" to "شمارش معکوس",
        "DESCRIPTION" to "توضیح کوتاه",
        "LOCATION" to "مکان و تاریخ",
        "ACTIONS" to "دکمه‌های بلیت / ثبت‌نام / جزئیات"
    )

    BetmoLuxuryGlassCard(shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MokText("تنظیمات ویجت «اطلاعیه‌ها و رویدادها» در صفحه اصلی", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                MokText("نمایش ویجت رویدادها در صفحه اصلی", color = TextPrimary, fontWeight = FontWeight.Normal)
                Switch(
                    checked = showHomeWidget,
                    onCheckedChange = { showHomeWidget = it },
                    modifier = Modifier.testTag("home_config_toggle_widget")
                )
            }
            MokText("رویداد اصلی صفحه اول:", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = primaryEventId.isBlank(),
                    onClick = { primaryEventId = "" },
                    label = { MokText("خودکار (نزدیک‌ترین رویداد فعال)", style = MaterialTheme.typography.labelSmall) }
                )
                events.forEach { ev ->
                    FilterChip(
                        selected = primaryEventId == ev.id,
                        onClick = { primaryEventId = ev.id },
                        label = { MokText(ev.title, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                    )
                }
            }
            HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
            MokText("اجزای قابل نمایش:", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            listOf(
                Triple("نمایش پوستر", showPoster) { v: Boolean -> showPoster = v },
                Triple("نمایش توضیح کوتاه", showShortDescription) { v: Boolean -> showShortDescription = v },
                Triple("نمایش مکان برگزاری", showLocation) { v: Boolean -> showLocation = v },
                Triple("نمایش دکمه بلیت", showTicketButton) { v: Boolean -> showTicketButton = v },
                Triple("نمایش دکمه ثبت‌نام", showRegistrationButton) { v: Boolean -> showRegistrationButton = v },
                Triple("نمایش دکمه مشاهده جزئیات", showDetailsButton) { v: Boolean -> showDetailsButton = v }
            ).forEach { (label, checked, setter) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = checked, onCheckedChange = setter)
                    MokText(label, color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                }
            }

            HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
            MokText("ترتیب نمایش بخش‌های کارت در صفحه اصلی:", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            blockOrder.forEachIndexed { idx, key ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CreamBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MokText("${JalaliCalendar.toPersianDigits((idx + 1).toString())}. ${blockLabels[key] ?: key}", modifier = Modifier.weight(1f), color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                        IconButton(
                            enabled = idx > 0,
                            onClick = {
                                val next = blockOrder.toMutableList()
                                next.removeAt(idx)
                                next.add(idx - 1, key)
                                blockOrder = next
                            }
                        ) { Icon(Icons.Default.ArrowUpward, contentDescription = "بالا") }
                        IconButton(
                            enabled = idx < blockOrder.lastIndex,
                            onClick = {
                                val next = blockOrder.toMutableList()
                                next.removeAt(idx)
                                next.add(idx + 1, key)
                                blockOrder = next
                            }
                        ) { Icon(Icons.Default.ArrowDownward, contentDescription = "پایین") }
                    }
                }
            }

            Button(
                onClick = {
                    onSave(
                        HomeEventsDisplayConfig(
                            showHomeWidget = showHomeWidget,
                            primaryEventId = primaryEventId,
                            showPoster = showPoster,
                            showShortDescription = showShortDescription,
                            showLocation = showLocation,
                            showTicketButton = showTicketButton,
                            showRegistrationButton = showRegistrationButton,
                            showDetailsButton = showDetailsButton,
                            infoBlockOrder = blockOrder
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_save_home_events_config_btn")
            ) {
                MokText("ذخیره تنظیمات صفحه اصلی", fontWeight = FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun EventCategoriesManagerCard(
    categories: List<EventCategory>,
    onSaveCategory: (EventCategory) -> Unit,
    onToggleActive: (String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var editingCat by remember { mutableStateOf<EventCategory?>(null) }

    BetmoLuxuryGlassCard(shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MokText("دسته‌بندی‌های رویداد (${categories.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { MokText(if (editingCat == null) "عنوان دسته‌بندی جدید" else "ویرایش عنوان دسته‌بندی") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { MokText("توضیح کوتاه دسته‌بندی") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            val base = editingCat
                            val cleanSlug = title.trim().lowercase().replace(Regex("\\s+"), "-")
                            onSaveCategory(
                                EventCategory(
                                    id = base?.id ?: "cat_${System.currentTimeMillis()}",
                                    title = title.trim(),
                                    slug = base?.slug?.ifBlank { cleanSlug } ?: cleanSlug,
                                    description = description.trim(),
                                    iconKey = base?.iconKey ?: "event",
                                    sortOrder = base?.sortOrder ?: (categories.maxOfOrNull { it.sortOrder } ?: 0L) + 1L,
                                    active = base?.active ?: true
                                )
                            )
                            title = ""
                            description = ""
                            editingCat = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    MokText(if (editingCat == null) "افزودن دسته‌بندی" else "به‌روزرسانی دسته", fontWeight = FontWeight.Normal)
                }
                if (editingCat != null) {
                    OutlinedButton(
                        onClick = {
                            editingCat = null
                            title = ""
                            description = ""
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { MokText("لغو") }
                }
            }

            HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
            categories.forEach { cat ->
                Surface(shape = RoundedCornerShape(12.dp), color = CreamBg, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            MokText(cat.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                            if (cat.description.isNotBlank()) {
                                MokText(cat.description, style = MaterialTheme.typography.labelSmall, color = DeepGold)
                            }
                        }
                        IconButton(onClick = {
                            editingCat = cat
                            title = cat.title
                            description = cat.description
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "ویرایش دسته", tint = DarkBrown)
                        }
                        Switch(
                            checked = cat.active,
                            onCheckedChange = { onToggleActive(cat.id, it) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullEventEditDialog(
    initial: MusicEvent?,
    initialLinkedTimer: EventCountdownTimer?,
    categories: List<EventCategory>,
    organizations: List<OrganizationItem>,
    onUploadPosterBytes: (eventId: String, fileName: String, bytes: ByteArray, mime: String, localFallbackUrl: String, onUploaded: (String) -> Unit) -> Unit,
    onUploadMedia: MediaUploadHandler? = null,
    onDeleteMedia: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (MusicEvent, EventCountdownTimer?) -> Unit
) {
    val context = LocalContext.current
    val resolvedId = remember(initial) { initial?.id?.ifBlank { "event_${System.currentTimeMillis()}" } ?: "event_${System.currentTimeMillis()}" }

    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var subtitle by remember(initial) { mutableStateOf(initial?.subtitle ?: "") }
    var shortDescription by remember(initial) { mutableStateOf(initial?.shortDescription ?: "") }
    var description by remember(initial) { mutableStateOf(initial?.description ?: "") }
    var categoryId by remember(initial) {
        mutableStateOf(initial?.categoryId?.ifBlank { categories.firstOrNull()?.id ?: "cat_music_nights" } ?: "cat_music_nights")
    }
    var organizer by remember(initial) { mutableStateOf(initial?.organizer ?: "") }
    var organizationId by remember(initial) { mutableStateOf(initial?.organizationId ?: "") }

    val defaultStart = remember(initial) {
        initial?.startEpochMs?.takeIf { it > 0L } ?: (ServerClock.nowMs() + 7L * 86_400_000L)
    }
    var startEpochMs by remember(initial) { mutableLongStateOf(defaultStart) }
    var endEpochMs by remember(initial) { mutableLongStateOf(initial?.endEpochMs ?: 0L) }
    var publishAtEpochMs by remember(initial) { mutableLongStateOf(initial?.publishAtEpochMs ?: 0L) }
    var timezoneId by remember(initial) { mutableStateOf(initial?.timezoneId?.ifBlank { "Asia/Tehran" } ?: "Asia/Tehran") }
    var dateText by remember(initial) {
        mutableStateOf(initial?.dateText?.ifBlank { JalaliCalendar.formatEpochJalaliDate(defaultStart, timezoneId) } ?: JalaliCalendar.formatEpochJalaliDate(defaultStart, timezoneId))
    }
    var timeText by remember(initial) {
        mutableStateOf(initial?.timeText?.ifBlank { JalaliCalendar.formatEpochJalaliTime(defaultStart, timezoneId) } ?: JalaliCalendar.formatEpochJalaliTime(defaultStart, timezoneId))
    }
    var status by remember(initial) { mutableStateOf(initial?.status?.ifBlank { EventLifecycleStatus.PUBLISHED.key } ?: EventLifecycleStatus.PUBLISHED.key) }

    var location by remember(initial) { mutableStateOf(initial?.location ?: "") }
    var city by remember(initial) { mutableStateOf(initial?.city?.ifBlank { "کرمانشاه" } ?: "کرمانشاه") }
    var fullAddress by remember(initial) { mutableStateOf(initial?.fullAddress ?: "") }
    var venueNotes by remember(initial) { mutableStateOf(initial?.venueNotes ?: "") }
    var mapUrl by remember(initial) { mutableStateOf(initial?.mapUrl ?: "") }

    var artistsSummary by remember(initial) { mutableStateOf(initial?.artistsSummary ?: "") }
    var organizerPhone by remember(initial) { mutableStateOf(initial?.organizerPhone ?: "") }
    var supportPhone by remember(initial) { mutableStateOf(initial?.supportPhone ?: "") }
    var registrationLink by remember(initial) { mutableStateOf(initial?.registrationLink ?: "") }
    var ticketUrl by remember(initial) { mutableStateOf(initial?.ticketUrl ?: "") }
    var websiteUrl by remember(initial) { mutableStateOf(initial?.websiteUrl ?: "") }
    var videoLink by remember(initial) { mutableStateOf(initial?.videoLink ?: "") }
    var capacityText by remember(initial) { mutableStateOf(initial?.capacityText ?: "") }
    var attendanceConditions by remember(initial) { mutableStateOf(initial?.attendanceConditions ?: "") }
    var participantFormHint by remember(initial) { mutableStateOf(initial?.participantFormHint ?: "") }
    var spectatorFormHint by remember(initial) { mutableStateOf(initial?.spectatorFormHint ?: "") }
    var registrationEnabled by remember(initial) { mutableStateOf(initial?.registrationEnabled ?: true) }
    var priorityOrderText by remember(initial) { mutableStateOf((initial?.priorityOrder ?: 1L).toString()) }
    var featuredOnHome by remember(initial) { mutableStateOf(initial?.featuredOnHome ?: false) }

    var imageUrl by remember(initial) { mutableStateOf(initial?.imageUrl ?: "") }
    var galleryImages by remember(initial) { mutableStateOf(initial?.galleryImages ?: emptyList()) }
    var galleryInput by remember { mutableStateOf("") }
    var posterFeedback by remember { mutableStateOf<String?>(null) }

    // Linked Countdown configuration
    var enableCountdown by remember(initialLinkedTimer) { mutableStateOf(initialLinkedTimer != null) }
    var timerPlacement by remember(initialLinkedTimer) {
        mutableStateOf(initialLinkedTimer?.displayPlacement ?: TimerDisplayPlacement.HOME_AND_EVENT.key)
    }
    var timerShowDays by remember(initialLinkedTimer) { mutableStateOf(initialLinkedTimer?.showDays ?: true) }
    var timerShowHours by remember(initialLinkedTimer) { mutableStateOf(initialLinkedTimer?.showHours ?: true) }
    var timerShowMinutes by remember(initialLinkedTimer) { mutableStateOf(initialLinkedTimer?.showMinutes ?: true) }
    var timerShowSeconds by remember(initialLinkedTimer) { mutableStateOf(initialLinkedTimer?.showSeconds ?: true) }
    var timerExpiredMsg by remember(initialLinkedTimer) {
        mutableStateOf(initialLinkedTimer?.expiredMessage ?: "این رویداد هم‌اکنون در حال برگزاری یا به پایان رسیده است.")
    }
    var timerCancelledMsg by remember(initialLinkedTimer) {
        mutableStateOf(initialLinkedTimer?.cancelledMessage ?: "این رویداد توسط برگزارکننده لغو شده است.")
    }

    var pickerTarget by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val posterPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            when (val res = PosterMediaValidator.validateAndSaveLocalPoster(context, uri, resolvedId)) {
                is PosterValidationResult.Invalid -> posterFeedback = res.message
                is PosterValidationResult.Valid -> {
                    val filePath = res.storedUrlOrPath.removePrefix("file://")
                    val bytes = runCatching { File(filePath).readBytes() }.getOrNull()
                    if (bytes != null) {
                        onUploadPosterBytes(
                            resolvedId,
                            "poster_${resolvedId}.jpg",
                            bytes,
                            res.mimeType,
                            res.storedUrlOrPath
                        ) { uploadedUrl ->
                            imageUrl = uploadedUrl
                            posterFeedback = "پوستر با موفقیت بارگذاری و ثبت شد."
                        }
                    } else {
                        imageUrl = res.storedUrlOrPath
                        posterFeedback = "پوستر انتخاب و در حافظه ذخیره شد."
                    }
                }
            }
        }
    }

    val usableCategories = categories.ifEmpty { SeedData.defaultEventCategories }
        .filter { it.active || it.id == categoryId }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = {
            MokText(
                text = if (initial == null) "ایجاد رویداد جدید MOK" else "ویرایش رویداد: ${initial.title}",
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MokText("۱. اطلاعات پایه", style = MaterialTheme.typography.labelLarge, color = DeepGold, fontWeight = FontWeight.Normal)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { MokText("عنوان رویداد *") },
                    modifier = Modifier.fillMaxWidth().testTag("event_title_input")
                )
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { MokText("زیرعنوان (Subtitle)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = shortDescription, onValueChange = { shortDescription = it }, label = { MokText("توضیح کوتاه (برای کارت و صفحه اول)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { MokText("توضیحات کامل رویداد") }, minLines = 3, modifier = Modifier.fillMaxWidth())

                MokText("دسته‌بندی رویداد:", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    usableCategories.forEach { cat ->
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = { categoryId = cat.id },
                            label = { MokText(cat.title, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(value = organizer, onValueChange = { organizer = it }, label = { MokText("نام برگزارکننده / دبیرخانه") }, modifier = Modifier.fillMaxWidth())
                if (organizations.isNotEmpty()) {
                    MokText("تشکل میزبان (اختیاری):", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = organizationId.isBlank(),
                            onClick = { organizationId = "" },
                            label = { MokText("عمومی MOK", style = MaterialTheme.typography.labelSmall) }
                        )
                        organizations.take(6).forEach { org ->
                            FilterChip(
                                selected = organizationId == org.id,
                                onClick = { organizationId = org.id },
                                label = { MokText(org.shortTitle.ifBlank { org.name }, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                MokText("۲. زمان‌بندی شمسی و وضعیت انتشار", style = MaterialTheme.typography.labelLarge, color = DeepGold, fontWeight = FontWeight.Normal)
                Button(
                    onClick = { pickerTarget = "START" },
                    colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("event_pick_start_datetime_btn")
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = GoldLight)
                    Spacer(Modifier.width(6.dp))
                    MokText("زمان شروع (شمسی): $dateText • $timeText")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { pickerTarget = "END" },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        val endLabel = if (endEpochMs > 0L) JalaliCalendar.formatEpochJalaliDate(endEpochMs, timezoneId) else "تنظیم پایان"
                        MokText(endLabel, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                    OutlinedButton(
                        onClick = { pickerTarget = "PUBLISH" },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        val pubLabel = if (publishAtEpochMs > 0L) JalaliCalendar.formatEpochJalaliDate(publishAtEpochMs, timezoneId) else "انتشار زمان‌بندی"
                        MokText(pubLabel, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    EventLifecycleStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st.key,
                            onClick = { status = st.key },
                            label = { MokText(st.titleFa, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("event_status_chip_${st.key}")
                        )
                    }
                }

                HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                MokText("۳. مکان برگزاری و نشانی", style = MaterialTheme.typography.labelLarge, color = DeepGold, fontWeight = FontWeight.Normal)
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { MokText("نام تالار / مکان") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { MokText("شهر") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = fullAddress, onValueChange = { fullAddress = it }, label = { MokText("نشانی دقیق") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = venueNotes, onValueChange = { venueNotes = it }, label = { MokText("یادداشت‌های دسترسی و پذیرش") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mapUrl, onValueChange = { mapUrl = it }, label = { MokText("لینک نقشه (https://...)") }, modifier = Modifier.fillMaxWidth())

                HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                MokText("۴. ارتباط، بلیت و ثبت‌نام", style = MaterialTheme.typography.labelLarge, color = DeepGold, fontWeight = FontWeight.Normal)
                OutlinedTextField(value = artistsSummary, onValueChange = { artistsSummary = it }, label = { MokText("هنرمندان و بخش‌های شرکت‌کننده") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = organizerPhone, onValueChange = { organizerPhone = it }, label = { MokText("تلفن برگزارکننده") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = supportPhone, onValueChange = { supportPhone = it }, label = { MokText("تلفن پشتیبانی") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ticketUrl, onValueChange = { ticketUrl = it }, label = { MokText("لینک تهیه بلیت (https://...)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = registrationLink, onValueChange = { registrationLink = it }, label = { MokText("لینک ثبت‌نام خارجی (https://...)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = websiteUrl, onValueChange = { websiteUrl = it }, label = { MokText("وب‌سایت رویداد (https://...)") }, modifier = Modifier.fillMaxWidth())
                UniversalMediaUploadField(
                    label = "ویدئوی معرفی رویداد",
                    value = videoLink,
                    onValueChange = { videoLink = it },
                    kind = MediaUploadKind.VIDEO_OR_APARAT,
                    folder = "events-video",
                    primaryButtonLabel = "بارگذاری ویدئو از دستگاه",
                    optionalUrlLabel = "یا لینک ویدئو / آپارات (اختیاری)",
                    onUpload = onUploadMedia,
                    onDeleteRemote = onDeleteMedia,
                    testTagPrefix = "full_event_video"
                )
                OutlinedTextField(value = capacityText, onValueChange = { capacityText = it }, label = { MokText("ظرفیت پذیرش") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = attendanceConditions, onValueChange = { attendanceConditions = it }, label = { MokText("شرایط حضور") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = participantFormHint, onValueChange = { participantFormHint = it }, label = { MokText("راهنمای فرم شرکت‌کننده") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = spectatorFormHint, onValueChange = { spectatorFormHint = it }, label = { MokText("راهنمای فرم تماشاگر") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = priorityOrderText,
                        onValueChange = { priorityOrderText = it.filter(Char::isDigit) },
                        label = { MokText("اولویت نمایش") },
                        modifier = Modifier.weight(1f)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = featuredOnHome, onCheckedChange = { featuredOnHome = it })
                            MokText("ویژه خانه", style = MaterialTheme.typography.labelSmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = registrationEnabled, onCheckedChange = { registrationEnabled = it })
                            MokText("ثبت‌نام باز", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                MokText("۵. پوستر و گالری تصاویر", style = MaterialTheme.typography.labelLarge, color = DeepGold, fontWeight = FontWeight.Normal)
                if (imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = title.ifBlank { "پوستر رویداد" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(12.dp))
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { posterPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { MokText(if (imageUrl.isBlank()) "انتخاب پوستر از گالری" else "تعویض پوستر") }
                    if (imageUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = { imageUrl = "" },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { MokText("حذف") }
                    }
                }
                OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { MokText("یا نشانی پوستر (https://...)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = galleryInput,
                        onValueChange = { galleryInput = it },
                        label = { MokText("افزودن تصویر گالری (https://...)") },
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val clean = galleryInput.trim()
                            if (clean.isNotBlank() && PosterMediaValidator.isSafePosterUrl(clean)) {
                                galleryImages = (galleryImages + clean).distinct()
                                galleryInput = ""
                            } else {
                                posterFeedback = "نشانی تصویر گالری نامعتبر است."
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { MokText("+") }
                }
                if (galleryImages.isNotEmpty()) {
                    MokText("تعداد تصاویر گالری: ${galleryImages.size}", style = MaterialTheme.typography.labelSmall, color = TraditionalJade)
                }
                posterFeedback?.let { MokText(it, style = MaterialTheme.typography.labelSmall, color = DeepGold) }

                HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                MokText("۶. شمارش معکوس متصل به این رویداد", style = MaterialTheme.typography.labelLarge, color = DeepGold, fontWeight = FontWeight.Normal)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    MokText("فعال‌سازی هم‌زمان شمارش معکوس برای این رویداد", style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
                    Switch(
                        checked = enableCountdown,
                        onCheckedChange = { enableCountdown = it },
                        modifier = Modifier.testTag("event_enable_countdown_switch")
                    )
                }
                if (enableCountdown) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TimerDisplayPlacement.entries.forEach { pl ->
                            FilterChip(
                                selected = timerPlacement == pl.key,
                                onClick = { timerPlacement = pl.key },
                                label = { MokText(pl.titleFa, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(selected = timerShowDays, onClick = { timerShowDays = !timerShowDays }, label = { MokText("روز") }, modifier = Modifier.weight(1f))
                        FilterChip(selected = timerShowHours, onClick = { timerShowHours = !timerShowHours }, label = { MokText("ساعت") }, modifier = Modifier.weight(1f))
                        FilterChip(selected = timerShowMinutes, onClick = { timerShowMinutes = !timerShowMinutes }, label = { MokText("دقیقه") }, modifier = Modifier.weight(1f))
                        FilterChip(selected = timerShowSeconds, onClick = { timerShowSeconds = !timerShowSeconds }, label = { MokText("ثانیه") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = timerExpiredMsg, onValueChange = { timerExpiredMsg = it }, label = { MokText("پیام پس از سررسید رویداد") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = timerCancelledMsg, onValueChange = { timerCancelledMsg = it }, label = { MokText("پیام در صورت لغو رویداد") }, modifier = Modifier.fillMaxWidth())
                }

                validationError?.let {
                    MokText(it, style = MaterialTheme.typography.labelMedium, color = StageBurgundy, fontWeight = FontWeight.Normal)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isBlank()) {
                        validationError = "عنوان رویداد الزامی است."
                        return@Button
                    }
                    val urlsToCheck = listOf(mapUrl, ticketUrl, registrationLink, websiteUrl, videoLink)
                    if (urlsToCheck.any { !PosterMediaValidator.isSafeOptionalWebUrl(it) }) {
                        validationError = "لطفاً لینک‌ها را فقط با پیشوند معتبر http یا https وارد کنید."
                        return@Button
                    }
                    if (!PosterMediaValidator.isSafePosterUrl(imageUrl)) {
                        validationError = "نشانی پوستر معتبر نیست."
                        return@Button
                    }
                    if (endEpochMs > 0L && endEpochMs < startEpochMs) {
                        validationError = "زمان پایان رویداد نمی‌تواند پیش از زمان شروع باشد."
                        return@Button
                    }

                    val eventModel = MusicEvent(
                        id = resolvedId,
                        title = cleanTitle,
                        description = description.trim(),
                        location = location.trim(),
                        dateText = dateText.trim(),
                        timeText = timeText.trim(),
                        artistsSummary = artistsSummary.trim(),
                        imageUrl = imageUrl.trim(),
                        registrationLink = registrationLink.trim(),
                        videoLink = videoLink.trim(),
                        participantFormHint = participantFormHint.trim(),
                        spectatorFormHint = spectatorFormHint.trim(),
                        status = status,
                        subtitle = subtitle.trim(),
                        shortDescription = shortDescription.trim(),
                        categoryId = categoryId,
                        organizer = organizer.trim(),
                        organizationId = organizationId.trim(),
                        startEpochMs = startEpochMs,
                        endEpochMs = endEpochMs,
                        publishAtEpochMs = publishAtEpochMs,
                        timezoneId = timezoneId,
                        city = city.trim(),
                        fullAddress = fullAddress.trim(),
                        venueNotes = venueNotes.trim(),
                        mapUrl = mapUrl.trim(),
                        organizerPhone = organizerPhone.trim(),
                        supportPhone = supportPhone.trim(),
                        ticketUrl = ticketUrl.trim(),
                        websiteUrl = websiteUrl.trim(),
                        capacityText = capacityText.trim(),
                        attendanceConditions = attendanceConditions.trim(),
                        registrationEnabled = registrationEnabled,
                        galleryImages = galleryImages,
                        priorityOrder = priorityOrderText.toLongOrNull() ?: 1L,
                        featuredOnHome = featuredOnHome,
                        createdBy = initial?.createdBy.orEmpty()
                    )

                    val linkedTimerModel = if (enableCountdown) {
                        EventCountdownTimer(
                            id = initialLinkedTimer?.id ?: "timer_${resolvedId}",
                            title = cleanTitle,
                            eventDateText = dateText.trim(),
                            eventTimeText = timeText.trim(),
                            targetEpochMs = startEpochMs,
                            description = shortDescription.ifBlank { description }.trim(),
                            location = location.trim(),
                            contactPhone = organizerPhone.ifBlank { supportPhone }.trim(),
                            ticketUrl = ticketUrl.trim(),
                            categoryScope = CountdownScope.ALL.key,
                            active = initialLinkedTimer?.active ?: true,
                            sortOrder = initialLinkedTimer?.sortOrder ?: (priorityOrderText.toLongOrNull() ?: 1L),
                            eventId = resolvedId,
                            displayTitle = cleanTitle,
                            subText = shortDescription.trim(),
                            posterUrl = imageUrl.trim(),
                            registrationUrl = registrationLink.trim(),
                            displayStartEpochMs = initialLinkedTimer?.displayStartEpochMs ?: 0L,
                            showDays = timerShowDays,
                            showHours = timerShowHours,
                            showMinutes = timerShowMinutes,
                            showSeconds = timerShowSeconds,
                            expiredMessage = timerExpiredMsg.trim(),
                            cancelledMessage = timerCancelledMsg.trim(),
                            displayPlacement = timerPlacement
                        )
                    } else {
                        null
                    }
                    onSave(eventModel, linkedTimerModel)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                modifier = Modifier.heightIn(min = 48.dp).testTag("event_save_full_btn")
            ) {
                MokText("ذخیره کامل رویداد", fontWeight = FontWeight.Normal)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                MokText("انصراف", color = DeepGold)
            }
        }
    )

    pickerTarget?.let { target ->
        val seedEpoch = when (target) {
            "END" -> if (endEpochMs > 0L) endEpochMs else startEpochMs + 2L * 3_600_000L
            "PUBLISH" -> if (publishAtEpochMs > 0L) publishAtEpochMs else ServerClock.nowMs() + 3_600_000L
            else -> startEpochMs
        }
        PersianDateTimePickerDialog(
            title = when (target) {
                "END" -> "تاریخ و ساعت پایان رویداد"
                "PUBLISH" -> "زمان انتشار زمان‌بندی‌شده"
                else -> "تاریخ و ساعت شروع رویداد"
            },
            initialEpochMs = seedEpoch,
            initialTimeZoneId = timezoneId,
            onDismiss = { pickerTarget = null },
            onConfirm = { epochMs, jDate, jTime, tz ->
                timezoneId = tz
                when (target) {
                    "END" -> endEpochMs = epochMs
                    "PUBLISH" -> publishAtEpochMs = epochMs
                    else -> {
                        startEpochMs = epochMs
                        dateText = jDate
                        timeText = jTime
                    }
                }
                pickerTarget = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExtendedTimerEditDialog(
    initial: EventCountdownTimer?,
    events: List<MusicEvent>,
    campaigns: List<Campaign> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (EventCountdownTimer) -> Unit
) {
    var linkedEventId by remember(initial) { mutableStateOf(initial?.eventId?.takeUnless { it.startsWith("campaign:", ignoreCase = true) } ?: "") }
    var linkedCampaignId by remember(initial) { mutableStateOf(initial?.resolvedCampaignId() ?: "") }
    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var displayTitle by remember(initial) { mutableStateOf(initial?.displayTitle ?: "") }
    var subText by remember(initial) { mutableStateOf(initial?.subText ?: "") }
    var eventDateText by remember(initial) { mutableStateOf(initial?.eventDateText ?: "۲۵ اسفند ۱۴۰۴") }
    var eventTimeText by remember(initial) { mutableStateOf(initial?.eventTimeText ?: "۱۹:۰۰") }
    var description by remember(initial) { mutableStateOf(initial?.description ?: "") }
    var location by remember(initial) { mutableStateOf(initial?.location ?: "") }
    var contactPhone by remember(initial) { mutableStateOf(initial?.contactPhone ?: "+989183596901") }
    var ticketUrl by remember(initial) { mutableStateOf(initial?.ticketUrl ?: "") }
    var registrationUrl by remember(initial) { mutableStateOf(initial?.registrationUrl ?: "") }
    var categoryScope by remember(initial) { mutableStateOf(CountdownScope.fromRaw(initial?.categoryScope).key) }
    var displayPlacement by remember(initial) { mutableStateOf(initial?.effectivePlacement?.key ?: TimerDisplayPlacement.HOME_AND_EVENT.key) }
    var showDays by remember(initial) { mutableStateOf(initial?.showDays ?: true) }
    var showHours by remember(initial) { mutableStateOf(initial?.showHours ?: true) }
    var showMinutes by remember(initial) { mutableStateOf(initial?.showMinutes ?: true) }
    var showSeconds by remember(initial) { mutableStateOf(initial?.showSeconds ?: true) }
    var expiredMessage by remember(initial) {
        mutableStateOf(initial?.expiredMessage ?: "این رویداد هم‌اکنون در حال برگزاری یا به پایان رسیده است.")
    }
    var cancelledMessage by remember(initial) {
        mutableStateOf(initial?.cancelledMessage ?: "این رویداد توسط برگزارکننده لغو شده است.")
    }
    var active by remember(initial) { mutableStateOf(initial?.active ?: true) }
    var targetEpochMs by remember(initial) {
        mutableLongStateOf(initial?.targetEpochMs?.takeIf { it > 0L } ?: (ServerClock.nowMs() + 3L * 86_400_000L))
    }
    var displayStartEpochMs by remember(initial) { mutableLongStateOf(initial?.displayStartEpochMs ?: 0L) }
    var pickerMode by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = {
            MokText(
                text = if (initial == null) "افزودن شمارش معکوس رویداد" else "ویرایش شمارش معکوس",
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (events.isNotEmpty()) {
                    MokText("اتصال به رویداد (اختیاری):", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = linkedEventId.isBlank() && linkedCampaignId.isBlank(),
                            onClick = {
                                linkedEventId = ""
                                linkedCampaignId = ""
                            },
                            label = { MokText("تایمر مستقل", style = MaterialTheme.typography.labelSmall) }
                        )
                        events.forEach { ev ->
                            FilterChip(
                                selected = linkedEventId == ev.id,
                                onClick = {
                                    linkedEventId = ev.id
                                    linkedCampaignId = ""
                                    if (title.isBlank()) title = ev.title
                                    if (displayTitle.isBlank()) displayTitle = ev.title
                                    if (ev.startEpochMs > 0L) {
                                        targetEpochMs = ev.startEpochMs
                                        eventDateText = ev.resolvedDateText()
                                        eventTimeText = ev.resolvedTimeText()
                                    }
                                    if (location.isBlank()) location = ev.location
                                    if (ticketUrl.isBlank()) ticketUrl = ev.ticketUrl
                                    if (registrationUrl.isBlank()) registrationUrl = ev.registrationLink
                                },
                                label = { MokText(ev.title, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                            )
                        }
                    }
                }
                if (campaigns.isNotEmpty()) {
                    MokText("یا اتصال به پویش فعال (نوار بالای برنامه):", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        campaigns.filter { it.isActiveCampaign }.forEach { camp ->
                            FilterChip(
                                selected = linkedCampaignId == camp.id,
                                onClick = {
                                    linkedCampaignId = camp.id
                                    linkedEventId = ""
                                    categoryScope = CountdownScope.CAMPAIGNS.key
                                    if (title.isBlank()) title = camp.title
                                    if (displayTitle.isBlank()) displayTitle = camp.title
                                    if (subText.isBlank()) subText = camp.summary
                                },
                                label = { MokText(camp.title, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                modifier = Modifier.testTag("timer_campaign_chip_${camp.id}")
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { MokText("عنوان رویداد / تایمر *") },
                    modifier = Modifier.fillMaxWidth().testTag("timer_title_input")
                )
                OutlinedTextField(value = displayTitle, onValueChange = { displayTitle = it }, label = { MokText("تیتر نمایشی در ویجت") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subText, onValueChange = { subText = it }, label = { MokText("زیرمتن کوتاه ویجت") }, modifier = Modifier.fillMaxWidth())

                Button(
                    onClick = { pickerMode = "TARGET" },
                    colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = GoldLight)
                    Spacer(Modifier.width(6.dp))
                    MokText("زمان هدف (شمسی): $eventDateText • $eventTimeText")
                }

                OutlinedButton(
                    onClick = { pickerMode = "DISPLAY_START" },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    MokText(
                        if (displayStartEpochMs > 0L)
                            "شروع نمایش تایمر: ${JalaliCalendar.formatEpochJalaliDate(displayStartEpochMs)}"
                        else "تنظیم زمان شروع نمایش تایمر (اختیاری)"
                    )
                }

                MokText("محل نمایش:", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TimerDisplayPlacement.entries.forEach { pl ->
                        FilterChip(
                            selected = displayPlacement == pl.key,
                            onClick = { displayPlacement = pl.key },
                            label = { MokText(pl.titleFa, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                MokText("بخش‌های نمایشی ساعت:", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(selected = showDays, onClick = { showDays = !showDays }, label = { MokText("روز") }, modifier = Modifier.weight(1f))
                    FilterChip(selected = showHours, onClick = { showHours = !showHours }, label = { MokText("ساعت") }, modifier = Modifier.weight(1f))
                    FilterChip(selected = showMinutes, onClick = { showMinutes = !showMinutes }, label = { MokText("دقیقه") }, modifier = Modifier.weight(1f))
                    FilterChip(selected = showSeconds, onClick = { showSeconds = !showSeconds }, label = { MokText("ثانیه") }, modifier = Modifier.weight(1f))
                }

                MokText("بخش نمایش در برنامه:", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CountdownScope.entries.forEach { sc ->
                        FilterChip(
                            selected = categoryScope == sc.key,
                            onClick = { categoryScope = sc.key },
                            label = { MokText(sc.titleFa, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(value = location, onValueChange = { location = it }, label = { MokText("مکان برگزاری") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contactPhone, onValueChange = { contactPhone = it }, label = { MokText("شماره تماس هماهنگی") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ticketUrl, onValueChange = { ticketUrl = it }, label = { MokText("لینک تهیه بلیت (https://...)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = registrationUrl, onValueChange = { registrationUrl = it }, label = { MokText("لینک ثبت‌نام (https://...)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = expiredMessage, onValueChange = { expiredMessage = it }, label = { MokText("پیام پایان شمارش") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = cancelledMessage, onValueChange = { cancelledMessage = it }, label = { MokText("پیام لغو رویداد") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { MokText("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    MokText("فعال و قابل نمایش")
                }
                errorMsg?.let { MokText(it, color = StageBurgundy, style = MaterialTheme.typography.labelSmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        errorMsg = "عنوان تایمر الزامی است."
                        return@Button
                    }
                    if (!PosterMediaValidator.isSafeOptionalWebUrl(ticketUrl) || !PosterMediaValidator.isSafeOptionalWebUrl(registrationUrl)) {
                        errorMsg = "لینک بلیت یا ثبت‌نام باید با http یا https آغاز شود."
                        return@Button
                    }
                    val linkedPoster = events.firstOrNull { it.id == linkedEventId }?.imageUrl.orEmpty()
                    val effectiveEventId = if (linkedCampaignId.isNotBlank()) "campaign:${linkedCampaignId.trim()}" else linkedEventId.trim()
                    onSave(
                        EventCountdownTimer(
                            id = initial?.id ?: "",
                            title = title.trim(),
                            eventDateText = eventDateText.trim(),
                            eventTimeText = eventTimeText.trim(),
                            targetEpochMs = targetEpochMs,
                            description = description.trim(),
                            location = location.trim(),
                            contactPhone = contactPhone.trim(),
                            ticketUrl = ticketUrl.trim(),
                            categoryScope = categoryScope,
                            active = active,
                            sortOrder = initial?.sortOrder ?: 1L,
                            eventId = effectiveEventId,
                            displayTitle = displayTitle.trim(),
                            subText = subText.trim(),
                            posterUrl = initial?.posterUrl?.ifBlank { linkedPoster } ?: linkedPoster,
                            registrationUrl = registrationUrl.trim(),
                            displayStartEpochMs = displayStartEpochMs,
                            showDays = showDays,
                            showHours = showHours,
                            showMinutes = showMinutes,
                            showSeconds = showSeconds,
                            expiredMessage = expiredMessage.trim(),
                            cancelledMessage = cancelledMessage.trim(),
                            displayPlacement = displayPlacement,
                            campaignId = linkedCampaignId.trim()
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
                modifier = Modifier.heightIn(min = 48.dp).testTag("timer_save_btn")
            ) {
                MokText("ذخیره تایمر", fontWeight = FontWeight.Normal)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                MokText("انصراف", color = DeepGold)
            }
        }
    )

    pickerMode?.let { mode ->
        PersianDateTimePickerDialog(
            title = if (mode == "DISPLAY_START") "انتخاب زمان شروع نمایش تایمر" else "انتخاب تاریخ و ساعت هدف شمارش معکوس",
            initialEpochMs = if (mode == "DISPLAY_START") displayStartEpochMs else targetEpochMs,
            onDismiss = { pickerMode = null },
            onConfirm = { epoch, jDate, jTime, _ ->
                if (mode == "DISPLAY_START") {
                    displayStartEpochMs = epoch
                } else {
                    targetEpochMs = epoch
                    eventDateText = jDate
                    eventTimeText = jTime
                }
                pickerMode = null
            }
        )
    }
}
