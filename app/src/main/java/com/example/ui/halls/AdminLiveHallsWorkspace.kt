package com.example.ui.halls

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.auth.MusicHallsApiClient
import com.example.ui.cms.MokText
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmWhite
import kotlinx.coroutines.launch

private enum class LiveHallsAdminTab(val label: String) {
    HALLS("تالارها و چرخه حیات"),
    MONITORING("پایش زنده و نظارت"),
    THEME("تم بصری")
}

/**
 * Modular Live Halls 2.0 management section embedded inside the EXISTING MOK Admin Panel.
 * Handles CRUD, lifecycle transitions, live diagnostics/moderation, and scoped theme settings.
 */
fun LazyListScope.adminLiveHallsSection(
    bearerToken: String,
    halls: List<MusicHall>,
    themeConfig: LiveHallsThemeConfig,
    isLoading: Boolean,
    isSavingTheme: Boolean,
    feedback: String,
    selectedMonitoringHallId: String,
    monitoringInfo: HallLiveMonitoringInfo?,
    analyticsInfo: MusicHallAnalytics?,
    onSelectTab: (String) -> Unit,
    activeTabKey: String,
    onRefresh: () -> Unit,
    onCreateHall: () -> Unit,
    onEditHall: (MusicHall) -> Unit,
    onLifecycleAction: (hall: MusicHall, action: String) -> Unit,
    onSelectMonitoringHall: (String) -> Unit,
    onDeleteComment: (hallId: String, commentId: String) -> Unit,
    onUnblockActor: (hallId: String, actorKey: String) -> Unit,
    onSaveTheme: (LiveHallsThemeConfig) -> Unit
) {
    val activeTab = LiveHallsAdminTab.entries.firstOrNull { it.name == activeTabKey } ?: LiveHallsAdminTab.HALLS

    item(key = "live_halls_admin_header") {
        Surface(
            modifier = Modifier.fillMaxWidth().testTag("admin_live_halls_workspace"),
            shape = RoundedCornerShape(18.dp),
            color = WarmWhite,
            border = BorderStroke(1.dp, GoldHairline)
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.LiveTv, contentDescription = null, tint = DeepGold)
                        MokText(
                            "مدیریت تالارهای زنده ۲.۰",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = onRefresh, modifier = Modifier.testTag("admin_live_halls_refresh_btn")) {
                            Icon(Icons.Default.Refresh, contentDescription = "به‌روزرسانی", tint = MokDeepNavy)
                        }
                        if (activeTab == LiveHallsAdminTab.HALLS) {
                            Button(
                                onClick = onCreateHall,
                                colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = WarmWhite),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("admin_create_live_hall_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("تالار جدید")
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiveHallsAdminTab.entries.forEach { tab ->
                        val icon = when (tab) {
                            LiveHallsAdminTab.HALLS -> Icons.Default.Stadium
                            LiveHallsAdminTab.MONITORING -> Icons.Default.MonitorHeart
                            LiveHallsAdminTab.THEME -> Icons.Default.Palette
                        }
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { onSelectTab(tab.name) },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { MokText(tab.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MokDeepNavy,
                                selectedLabelColor = WarmWhite,
                                selectedLeadingIconColor = LiveRingEmerald
                            ),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("admin_live_halls_tab_${tab.name}")
                        )
                    }
                }
                if (feedback.isNotBlank()) {
                    MokText(feedback, style = MaterialTheme.typography.bodySmall, color = DeepGold)
                }
            }
        }
    }

    if (isLoading && halls.isEmpty()) {
        item(key = "live_halls_admin_loading") {
            Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DeepGold)
            }
        }
        return
    }

    when (activeTab) {
        LiveHallsAdminTab.HALLS -> {
            if (halls.isEmpty()) {
                item(key = "live_halls_admin_empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = WarmWhite,
                        border = BorderStroke(1.dp, GoldHairline)
                    ) {
                        MokText(
                            "هنوز تالاری ثبت نشده است. با دکمه «تالار جدید» اولین تالار را ایجاد کنید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(halls, key = { "admin_lh_${it.hallId}" }) { hall ->
                    AdminLiveHallItemCard(
                        hall = hall,
                        onEdit = { onEditHall(hall) },
                        onLifecycleAction = { act -> onLifecycleAction(hall, act) }
                    )
                }
            }
        }

        LiveHallsAdminTab.MONITORING -> {
            item(key = "live_halls_monitoring_panel") {
                AdminLiveHallsMonitoringCard(
                    halls = halls,
                    selectedHallId = selectedMonitoringHallId,
                    monitoring = monitoringInfo,
                    analytics = analyticsInfo,
                    onSelectHall = onSelectMonitoringHall,
                    onDeleteComment = { cid -> onDeleteComment(selectedMonitoringHallId, cid) },
                    onUnblockActor = { key -> onUnblockActor(selectedMonitoringHallId, key) }
                )
            }
        }

        LiveHallsAdminTab.THEME -> {
            item(key = "live_halls_theme_panel") {
                AdminLiveHallsThemeCard(
                    currentTheme = themeConfig,
                    isSaving = isSavingTheme,
                    onSaveTheme = onSaveTheme
                )
            }
        }
    }
}

@Composable
private fun AdminLiveHallItemCard(
    hall: MusicHall,
    onEdit: () -> Unit,
    onLifecycleAction: (String) -> Unit
) {
    val isLive = hall.isActuallyLive
    val stateLabel = when (hall.lifecycleState) {
        HallLifecycleState.LIVE -> "زنده"
        HallLifecycleState.COUNTDOWN -> "شمارش معکوس"
        HallLifecycleState.SCHEDULED -> "زمان‌بندی‌شده"
        HallLifecycleState.OPEN -> "آماده"
        HallLifecycleState.FINISHED -> "پایان‌یافته"
        HallLifecycleState.CANCELLED -> "لغوشده"
        HallLifecycleState.ARCHIVED -> "آرشیوشده"
        HallLifecycleState.INACTIVE -> "غیرفعال"
    }

    Surface(
        modifier = Modifier.fillMaxWidth().testTag("admin_hall_card_${hall.hallId}"),
        shape = RoundedCornerShape(16.dp),
        color = WarmWhite,
        border = BorderStroke(if (isLive) 1.5.dp else 1.dp, if (isLive) LiveRingEmerald else GoldHairline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MokDeepNavy)
                        .border(2.dp, if (isLive) LiveRingEmerald else Color(0xFFB0B7C3), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (hall.coverImageUrl.isNotBlank()) {
                        AsyncImage(
                            model = hall.coverImageUrl,
                            contentDescription = hall.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                    } else {
                        Icon(Icons.Default.Stadium, contentDescription = null, tint = WarmWhite, modifier = Modifier.size(22.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    MokText(hall.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Medium)
                    val meta = listOf(stateLabel, hall.displayEventType, hall.displayTimeRange).filter { it.isNotBlank() }.joinToString(" • ")
                    MokText(meta, style = MaterialTheme.typography.bodySmall, color = if (isLive) LiveRingEmerald else TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onEdit, modifier = Modifier.testTag("admin_edit_hall_${hall.hallId}")) {
                    Icon(Icons.Default.Edit, contentDescription = "ویرایش تالار", tint = MokDeepNavy)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isLive) {
                    LifecycleChip("شروع لایو", LiveRingEmerald, "admin_lc_start_${hall.hallId}") { onLifecycleAction("START_NOW") }
                    LifecycleChip("شمارش معکوس", DeepGold, "admin_lc_cd_${hall.hallId}") { onLifecycleAction("START_COUNTDOWN") }
                } else {
                    LifecycleChip("پایان پخش", ErrorRed, "admin_lc_finish_${hall.hallId}") { onLifecycleAction("FINISH") }
                }
                if (hall.lifecycleState == HallLifecycleState.INACTIVE || hall.lifecycleState == HallLifecycleState.CANCELLED || hall.lifecycleState == HallLifecycleState.FINISHED) {
                    LifecycleChip("فعال‌سازی", MokDeepNavy, "admin_lc_activate_${hall.hallId}") { onLifecycleAction("ACTIVATE") }
                } else {
                    LifecycleChip("غیرفعال", Color(0xFF475569), "admin_lc_deactivate_${hall.hallId}") { onLifecycleAction("DEACTIVATE") }
                }
                if (hall.lifecycleState != HallLifecycleState.CANCELLED) {
                    LifecycleChip("لغو مراسم", Color(0xFF991B1B), "admin_lc_cancel_${hall.hallId}") { onLifecycleAction("CANCEL") }
                }
            }
        }
    }
}

@Composable
private fun LifecycleChip(label: String, accent: Color, testTag: String, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { MokText(label, style = MaterialTheme.typography.labelSmall, color = accent) },
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        colors = AssistChipDefaults.assistChipColors(containerColor = accent.copy(alpha = 0.08f)),
        modifier = Modifier.heightIn(min = 48.dp).testTag(testTag)
    )
}

@Composable
private fun AdminLiveHallsMonitoringCard(
    halls: List<MusicHall>,
    selectedHallId: String,
    monitoring: HallLiveMonitoringInfo?,
    analytics: MusicHallAnalytics?,
    onSelectHall: (String) -> Unit,
    onDeleteComment: (String) -> Unit,
    onUnblockActor: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("admin_live_monitoring_card"),
        shape = RoundedCornerShape(18.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, GoldHairline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MokText("پایش زنده و مدیریت دیدگاه‌ها", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                halls.forEach { hall ->
                    FilterChip(
                        selected = hall.hallId == selectedHallId,
                        onClick = { onSelectHall(hall.hallId) },
                        label = { MokText(hall.name) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            if (monitoring == null) {
                MokText("یک تالار را برای مشاهده وضعیت پایش انتخاب کنید.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF6F4EF),
                    border = BorderStroke(1.dp, GoldHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MokText("وضعیت تالار: ${monitoring.hallStatus}", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                        MokText("پخش‌کننده متصل: ${if (monitoring.broadcasterConnected) "بله" else "خیر"}", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        MokText("بینندگان زنده: ${formatPersianCount(monitoring.viewerCount)} • سوکت‌های فعال: ${formatPersianCount(monitoring.activeSockets)}", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        MokText("وضعیت LiveKit: ${if (monitoring.liveKitConfigured) "متصل/تنظیم‌شده" else "تنظیم‌نشده (حالت جایگزین)"}", color = if (monitoring.liveKitConfigured) LiveRingEmerald else DeepGold, style = MaterialTheme.typography.bodySmall)
                        MokText("گزارش‌های باز: ${formatPersianCount(monitoring.openReportsCount)} • کاربران مسدود: ${formatPersianCount(monitoring.blockedUsersCount)}", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (monitoring.recentModerationEvents.isNotEmpty()) {
                    MokText("رویدادهای اخیر نظارت", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    monitoring.recentModerationEvents.take(5).forEach { ev ->
                        MokText("• ${ev.action}: ${ev.summary}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }

            if (analytics != null) {
                if (analytics.recentComments.isNotEmpty()) {
                    MokText("آخرین دیدگاه‌ها", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    analytics.recentComments.take(6).forEach { c ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MokText("${c.authorName}: ${c.body}", style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            IconButton(onClick = { onDeleteComment(c.commentId) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "حذف دیدگاه", tint = ErrorRed)
                            }
                        }
                    }
                }
                if (analytics.blocks.any { it.active }) {
                    MokText("کاربران مسدودشده", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    analytics.blocks.filter { it.active }.forEach { b ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Block, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                                MokText(b.displayName.ifBlank { b.actorKey }, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                            IconButton(onClick = { onUnblockActor(b.actorKey) }) {
                                Icon(Icons.Default.LockOpen, contentDescription = "رفع مسدودیت", tint = LiveRingEmerald)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Stateful controller helper so UnifiedAdminCenterWorkspace can wire Live Halls 2.0
 * with minimal code footprint and zero unrelated side effects.
 */
@Composable
fun rememberAdminLiveHallsState(bearerToken: String): AdminLiveHallsController {
    val scope = rememberCoroutineScope()
    val state = remember(bearerToken) { AdminLiveHallsController(bearerToken, scope) }
    LaunchedEffect(bearerToken) {
        state.refreshAll()
    }
    return state
}

class AdminLiveHallsController(
    private val bearerToken: String,
    private val scope: kotlinx.coroutines.CoroutineScope
) {
    var halls by mutableStateOf<List<MusicHall>>(emptyList())
    var themeConfig by mutableStateOf(LiveHallsThemeHolder.current)
    var isLoading by mutableStateOf(false)
    var isSavingTheme by mutableStateOf(false)
    var isSubmittingHall by mutableStateOf(false)
    var feedback by mutableStateOf("")
    var activeTabKey by mutableStateOf("HALLS")
    var editingHall by mutableStateOf<MusicHall?>(null)
    var selectedMonitoringHallId by mutableStateOf("")
    var monitoringInfo by mutableStateOf<HallLiveMonitoringInfo?>(null)
    var analyticsInfo by mutableStateOf<MusicHallAnalytics?>(null)

    fun refreshAll() {
        scope.launch {
            isLoading = true
            MusicHallsApiClient.listHallsWithTheme(token = bearerToken, isAdmin = true)
                .onSuccess { payload ->
                    halls = payload.items
                    themeConfig = payload.theme
                    LiveHallsThemeHolder.current = payload.theme
                    if (selectedMonitoringHallId.isBlank() && payload.items.isNotEmpty()) {
                        selectedMonitoringHallId = payload.items.first().hallId
                    }
                    if (selectedMonitoringHallId.isNotBlank()) {
                        loadMonitoring(selectedMonitoringHallId)
                    }
                }
                .onFailure { feedback = it.message ?: "خطا در بارگذاری تالارها" }
            isLoading = false
        }
    }

    fun loadMonitoring(hallId: String) {
        selectedMonitoringHallId = hallId
        scope.launch {
            MusicHallsApiClient.fetchLiveMonitoring(bearerToken, hallId)
                .onSuccess { monitoringInfo = it }
                .onFailure { feedback = it.message ?: "خطا در پایش زنده" }
            MusicHallsApiClient.fetchAnalytics(bearerToken, hallId)
                .onSuccess { analyticsInfo = it }
        }
    }

    fun saveHall(hall: MusicHall) {
        scope.launch {
            isSubmittingHall = true
            MusicHallsApiClient.saveHall(bearerToken, hall)
                .onSuccess {
                    feedback = "تالار «${it.name}» ذخیره شد."
                    editingHall = null
                    refreshAll()
                }
                .onFailure { feedback = it.message ?: "ذخیره تالار ناموفق بود." }
            isSubmittingHall = false
        }
    }

    fun runLifecycle(hall: MusicHall, action: String) {
        scope.launch {
            MusicHallsApiClient.transitionLifecycle(bearerToken, hall.hallId, action)
                .onSuccess {
                    feedback = "وضعیت «${hall.name}» به‌روزرسانی شد ($action)."
                    refreshAll()
                }
                .onFailure { feedback = it.message ?: "تغییر وضعیت ناموفق بود." }
        }
    }

    fun deleteComment(hallId: String, commentId: String) {
        scope.launch {
            MusicHallsApiClient.deleteComment(bearerToken, hallId, commentId)
                .onSuccess {
                    feedback = "دیدگاه حذف شد."
                    loadMonitoring(hallId)
                }
                .onFailure { feedback = it.message ?: "حذف دیدگاه ناموفق بود." }
        }
    }

    fun unblockActor(hallId: String, actorKey: String) {
        scope.launch {
            MusicHallsApiClient.setBlock(bearerToken, hallId, actorKey = actorKey, active = false)
                .onSuccess {
                    feedback = "مسدودیت کاربر رفع شد."
                    loadMonitoring(hallId)
                }
                .onFailure { feedback = it.message ?: "رفع مسدودیت ناموفق بود." }
        }
    }

    fun saveTheme(next: LiveHallsThemeConfig) {
        scope.launch {
            isSavingTheme = true
            MusicHallsApiClient.saveTheme(bearerToken, next)
                .onSuccess {
                    themeConfig = it
                    LiveHallsThemeHolder.current = it
                    feedback = "تم «${it.labelFa}» ذخیره و همگام‌سازی شد."
                }
                .onFailure { feedback = it.message ?: "ذخیره تم ناموفق بود." }
            isSavingTheme = false
        }
    }
}
