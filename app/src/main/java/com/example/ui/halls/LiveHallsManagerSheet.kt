package com.example.ui.halls

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.ui.cms.MokText
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmWhite

/**
 * In-screen manager dialog opened when an authorized manager taps a circular hall
 * in the Live Halls 2.1 discovery row.
 */
@Composable
fun HallCircleManagerSheet(
    hall: MusicHall,
    colors: LiveHallsThemeColors,
    isBusy: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onEditHall: () -> Unit,
    onOpenPublicDetail: () -> Unit,
    onOpenLiveRoomHost: (liveId: String) -> Unit,
    onLifecycleAction: (action: String) -> Unit,
    onScheduleAction: (postpone: Boolean) -> Unit,
    onStartBroadcast: () -> Unit,
    onArchiveHall: () -> Unit
) {
    val isLive = hall.isActuallyLive
    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    var confirmArchive by remember { mutableStateOf(false) }

    val statusLabel = when (hall.lifecycleState) {
        HallLifecycleState.LIVE -> "در حال پخش زنده"
        HallLifecycleState.SCHEDULED -> "زمان‌بندی‌شده"
        HallLifecycleState.COUNTDOWN -> "شمارش معکوس"
        HallLifecycleState.OPEN -> "فعال (آماده پخش)"
        HallLifecycleState.FINISHED -> "پایان‌یافته"
        HallLifecycleState.CANCELLED -> "لغوشده"
        HallLifecycleState.ARCHIVED -> "آرشیوشده"
        HallLifecycleState.INACTIVE -> "غیرفعال"
    }
    val statusColor = when (hall.lifecycleState) {
        HallLifecycleState.LIVE -> colors.semanticLiveRing
        HallLifecycleState.SCHEDULED, HallLifecycleState.COUNTDOWN -> colors.scheduledDot
        HallLifecycleState.OPEN -> colors.primaryAccent
        HallLifecycleState.CANCELLED -> LiveBadgeDangerRed
        else -> colors.textSecondary
    }

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.cardBackground,
                border = BorderStroke(1.dp, if (isLive) colors.semanticLiveRing else colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 24.dp)
                    .testTag("hall_circle_manager_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header with hall avatar & authoritative status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (isLive) 2.5.dp else 1.5.dp,
                                    color = if (isLive) colors.semanticLiveRing else colors.inactiveRing,
                                    shape = CircleShape
                                )
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(colors.surface)
                        ) {
                            AsyncImage(
                                model = hall.coverImageUrl.takeIf { it.isNotBlank() },
                                contentDescription = hall.name,
                                contentScale = ContentScale.Crop,
                                colorFilter = if (isLive) null else grayscaleFilter,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            MokText(
                                text = hall.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = statusColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                            ) {
                                MokText(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            if (hall.displayLocation.isNotBlank()) {
                                MokText(
                                    text = hall.displayLocation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("hall_mgr_close_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "بستن", tint = colors.textSecondary)
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = LiveBadgeDangerRed.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, LiveBadgeDangerRed.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MokText(
                                text = errorMessage,
                                color = LiveBadgeDangerRed,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (isBusy) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                color = colors.primaryAccent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            MokText("در حال اعمال روی سرور...", color = colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    // Primary Broadcast CTA
                    if (isLive) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val activeLiveId = hall.activeLive?.liveId.orEmpty()
                            if (activeLiveId.isNotBlank()) {
                                Button(
                                    onClick = { onOpenLiveRoomHost(activeLiveId) },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.semanticLiveRing,
                                        contentColor = Color(0xFF042218)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        .testTag("hall_mgr_enter_live_host_btn")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    MokText("اتاق پخش (میزبان)", fontWeight = FontWeight.Bold)
                                }
                            }
                            Button(
                                onClick = { onLifecycleAction("FINISH") },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LiveBadgeDangerRed,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    .testTag("hall_mgr_finish_live_btn")
                            ) {
                                Icon(Icons.Default.StopCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("پایان پخش زنده", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Button(
                            onClick = onStartBroadcast,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.semanticLiveRing,
                                contentColor = Color(0xFF042218)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .testTag("hall_mgr_start_live_btn")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            MokText("شروع پخش زنده واقعی", fontWeight = FontWeight.Bold)
                        }
                    }

                    // Activation / Deactivation & Edit
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val canActivate = hall.lifecycleState == HallLifecycleState.INACTIVE ||
                            hall.lifecycleState == HallLifecycleState.FINISHED ||
                            hall.lifecycleState == HallLifecycleState.CANCELLED ||
                            hall.lifecycleState == HallLifecycleState.ARCHIVED
                        ManagerActionTile(
                            label = if (canActivate) "فعال‌سازی تالار" else "غیرفعال‌سازی",
                            icon = if (canActivate) Icons.Default.PowerSettingsNew else Icons.Default.PauseCircleOutline,
                            accent = if (canActivate) colors.primaryAccent else colors.textSecondary,
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f).testTag("hall_mgr_toggle_active_btn"),
                            onClick = { onLifecycleAction(if (canActivate) "ACTIVATE" else "DEACTIVATE") }
                        )
                        ManagerActionTile(
                            label = "ویرایش اطلاعات و کاور",
                            icon = Icons.Default.Edit,
                            accent = colors.primaryAccent,
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f).testTag("hall_mgr_edit_btn"),
                            onClick = onEditHall
                        )
                    }

                    // Scheduling / Postponing / Countdown
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ManagerActionTile(
                            label = if (hall.lifecycleState == HallLifecycleState.SCHEDULED) "تغییر / تعویق زمان" else "زمان‌بندی مراسم",
                            icon = Icons.Default.Schedule,
                            accent = colors.scheduledDot,
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f).testTag("hall_mgr_schedule_btn"),
                            onClick = { onScheduleAction(hall.lifecycleState == HallLifecycleState.SCHEDULED) }
                        )
                        if (!isLive) {
                            ManagerActionTile(
                                label = "شمارش معکوس",
                                icon = Icons.Default.Timer,
                                accent = colors.secondaryAccent,
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f).testTag("hall_mgr_countdown_btn"),
                                onClick = { onLifecycleAction("START_COUNTDOWN") }
                            )
                        }
                    }

                    // Cancel / Public View / Archive
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hall.lifecycleState != HallLifecycleState.CANCELLED) {
                            ManagerActionTile(
                                label = "لغو مراسم",
                                icon = Icons.Default.EventBusy,
                                accent = LiveBadgeDangerRed,
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f).testTag("hall_mgr_cancel_btn"),
                                onClick = { onLifecycleAction("CANCEL") }
                            )
                        }
                        ManagerActionTile(
                            label = "نمای عمومی تالار",
                            icon = Icons.Default.OpenInNew,
                            accent = colors.textPrimary,
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f).testTag("hall_mgr_open_public_btn"),
                            onClick = onOpenPublicDetail
                        )
                    }

                    if (hall.displayTimeRange.isNotBlank() || hall.performerName.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (hall.displayTimeRange.isNotBlank()) {
                                    MokText("زمان: ${toPersianDigits(hall.displayTimeRange)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                if (hall.performerName.isNotBlank()) {
                                    MokText("هنرمند / مجری: ${hall.performerName}", style = MaterialTheme.typography.bodySmall, color = colors.secondaryAccent)
                                }
                                if (hall.phone.isNotBlank()) {
                                    MokText("تلفن: ${toPersianDigits(hall.phone)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                            }
                        }
                    }

                    TextButton(
                        onClick = { confirmArchive = true },
                        enabled = !isBusy,
                        modifier = Modifier.align(Alignment.Start).heightIn(min = 48.dp)
                            .testTag("hall_mgr_archive_btn")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = LiveBadgeDangerRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        MokText("آرشیو / حذف نرم تالار", color = LiveBadgeDangerRed, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

    if (confirmArchive) {
        AlertDialog(
            onDismissRequest = { confirmArchive = false },
            title = { MokText("آرشیو تالار", fontWeight = FontWeight.Bold) },
            text = { MokText("آیا مطمئن هستید که تالار «${hall.name}» بایگانی و از نمایش عمومی خارج شود؟") },
            confirmButton = {
                TextButton(onClick = { confirmArchive = false; onArchiveHall() }) {
                    MokText("تأیید و آرشیو", color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmArchive = false }) {
                    MokText("انصراف")
                }
            }
        )
    }
}

@Composable
private fun ManagerActionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            MokText(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact dialog to SCHEDULE or POSTPONE a hall broadcast using POST /api/admin/halls/:id/lifecycle.
 */
@Composable
fun HallScheduleActionDialog(
    hall: MusicHall,
    isPostpone: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (eventDate: String, startTime: String, endTime: String, reason: String) -> Unit
) {
    var eventDate by remember(hall.hallId) { mutableStateOf(hall.eventDate.ifBlank { "2026-12-30" }) }
    var startTime by remember(hall.hallId) { mutableStateOf(hall.startTime.ifBlank { "20:00" }) }
    var endTime by remember(hall.hallId) { mutableStateOf(hall.endTime) }
    var reason by remember(hall.hallId) { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = {
            MokText(
                if (isPostpone) "تعویق زمان مراسم «${hall.name}»" else "زمان‌بندی مراسم «${hall.name}»",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!localError.isNullOrBlank()) {
                        MokText(localError.orEmpty(), color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(
                        value = eventDate,
                        onValueChange = { eventDate = it; localError = null },
                        label = { MokText("تاریخ میلادی (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = startTime,
                            onValueChange = { startTime = it; localError = null },
                            label = { MokText("شروع (HH:MM)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endTime,
                            onValueChange = { endTime = it },
                            label = { MokText("پایان (اختیاری)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { MokText("توضیح / پیام پیش از شروع (اختیاری)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = WarmWhite),
                onClick = {
                    val d = eventDate.trim()
                    val t = startTime.trim()
                    if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(d)) {
                        localError = "تاریخ باید با قالب YYYY-MM-DD باشد."
                        return@Button
                    }
                    if (!Regex("^\\d{1,2}:\\d{2}$").matches(t)) {
                        localError = "ساعت شروع باید با قالب HH:MM باشد."
                        return@Button
                    }
                    onConfirm(d, t, endTime.trim(), reason.trim())
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                MokText(if (isPostpone) "ثبت تعویق" else "ثبت زمان‌بندی")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy, modifier = Modifier.heightIn(min = 48.dp)) {
                MokText("انصراف")
            }
        }
    )
}

/**
 * Searchable Kermanshah real-venue discovery & registration sheet inside the Halls screen.
 * Checks every suggestion against existing backend halls to prevent duplicates.
 * Always registers newly selected venues with initial status INACTIVE (grayscale).
 */
@Composable
fun KermanshahVenueRegisterSheet(
    existingHalls: List<MusicHall>,
    colors: LiveHallsThemeColors,
    isSubmitting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onRegisterDraft: (MusicHall) -> Unit,
    onEditBeforeRegister: (MusicHall) -> Unit,
    onOpenExistingManager: (MusicHall) -> Unit,
    onAddManualHall: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(searchQuery) { KermanshahVenueDirectory.filterSuggestions(searchQuery) }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.cardBackground,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 28.dp)
                    .testTag("kermanshah_venue_register_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            MokText(
                                "جست‌وجو و ثبت تالارهای واقعی کرمانشاه",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            MokText(
                                "منبع عمومی — تالار جدید به‌صورت «غیرفعال» ثبت می‌شود و فاقد عکس جعلی است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        IconButton(onClick = onDismiss, enabled = !isSubmitting) {
                            Icon(Icons.Default.Close, contentDescription = "بستن", tint = colors.textSecondary)
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { MokText("نام تالار یا محدوده در کرمانشاه...", color = colors.textSecondary) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.primaryAccent) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primaryAccent,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kermanshah_venue_search_input")
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        MokText(errorMessage, color = LiveBadgeDangerRed, style = MaterialTheme.typography.bodySmall)
                    }

                    OutlinedButton(
                        onClick = onAddManualHall,
                        enabled = !isSubmitting,
                        border = BorderStroke(1.dp, colors.primaryAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        MokText("ثبت دستی تالاری که در فهرست نیست", color = colors.primaryAccent)
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.suggestionId }) { item ->
                            val existingMatch = remember(item, existingHalls) {
                                KermanshahVenueDirectory.findMatchingExistingHall(item, existingHalls)
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (existingMatch != null) colors.semanticLiveRing.copy(alpha = 0.55f) else colors.border
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("kermanshah_venue_item_${item.suggestionId}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        MokText(
                                            text = item.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (existingMatch != null) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = colors.semanticLiveRing.copy(alpha = 0.16f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = colors.semanticLiveRing, modifier = Modifier.size(12.dp))
                                                    MokText("ثبت‌شده", fontSize = 10.sp, color = colors.semanticLiveRing, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(14.dp))
                                        MokText(item.address, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }

                                    if (item.phone.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Default.Phone, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(13.dp))
                                            MokText(toPersianDigits(item.phone), style = MaterialTheme.typography.labelSmall, color = colors.secondaryAccent)
                                        }
                                    }

                                    MokText(
                                        text = "${item.suggestedEventType} • منبع: ${item.sourceLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary.copy(alpha = 0.8f)
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (existingMatch != null) {
                                            OutlinedButton(
                                                onClick = { onOpenExistingManager(existingMatch) },
                                                enabled = !isSubmitting,
                                                border = BorderStroke(1.dp, colors.semanticLiveRing),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                            ) {
                                                MokText("مدیریت تالار ثبت‌شده", color = colors.semanticLiveRing)
                                            }
                                        } else {
                                            Button(
                                                onClick = { onRegisterDraft(item.toInactiveHallDraft()) },
                                                enabled = !isSubmitting,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colors.buttonBackground,
                                                    contentColor = colors.buttonText
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) {
                                                MokText("ثبت (غیرفعال)", fontWeight = FontWeight.Bold)
                                            }
                                            OutlinedButton(
                                                onClick = { onEditBeforeRegister(item.toInactiveHallDraft()) },
                                                enabled = !isSubmitting,
                                                border = BorderStroke(1.dp, colors.border),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                MokText("ویرایش و عکس", color = colors.textPrimary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (filtered.isEmpty()) {
                            item {
                                MokText(
                                    "نتیجه‌ای با این عبارت یافت نشد. می‌توانید از دکمه «ثبت دستی تالار» استفاده کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Modal wrapper for the upgraded AdminLiveHallsThemeCard so authorized managers
 * can customize Live Halls appearance directly inside the Halls screen.
 */
@Composable
fun LiveHallsThemeEditorDialog(
    currentTheme: LiveHallsThemeConfig,
    isSaving: Boolean,
    errorMessage: String?,
    scopeTitle: String = "قالب نمایش تالارهای زنده (سراسری)",
    isPerHallScope: Boolean = false,
    onRevertTheme: (() -> Unit)? = null,
    onResetToGlobal: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onSaveTheme: (LiveHallsThemeConfig) -> Unit
) {
    var draftTheme by remember(currentTheme) { mutableStateOf(currentTheme) }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.dp, GoldHairline),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.94f)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Pinned compact header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(WarmWhite)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                tint = DeepGold
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                MokText(
                                    scopeTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                MokText(
                                    if (isPerHallScope) {
                                        "این تنظیم فقط برای همین تالار ذخیره می‌شود و بقیه تالارها را تغییر نمی‌دهد."
                                    } else {
                                        "بیش از ۱۵ تم متمایز با پیش‌نمایش زنده. حلقه سبز «زنده» همیشه ثابت می‌ماند."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MokDeepNavy,
                                modifier = Modifier.testTag("theme_dialog_close_btn")
                            ) {
                                IconButton(onClick = onDismiss, enabled = !isSaving) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "بستن",
                                        tint = WarmWhite
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = GoldHairline)

                        // Independently scrollable theme picker & preview body
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            AdminLiveHallsThemeCard(
                                currentTheme = currentTheme,
                                isSaving = isSaving,
                                errorMessage = errorMessage,
                                scopeTitle = scopeTitle,
                                isPerHallScope = isPerHallScope,
                                onSaveTheme = onSaveTheme,
                                onRevertTheme = onRevertTheme,
                                onResetToGlobal = onResetToGlobal,
                                showHeader = false,
                                showCardChrome = false,
                                showFooterActions = false,
                                onPreviewConfigChange = { draftTheme = it }
                            )
                        }

                        // Sticky always-visible footer above Android navigation bar
                        HorizontalDivider(color = GoldHairline)
                        Surface(
                            color = WarmWhite,
                            shadowElevation = 6.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LiveHallsThemeFooterActions(
                                currentTheme = currentTheme,
                                isSaving = isSaving,
                                isPerHallScope = isPerHallScope,
                                onRevertTheme = onRevertTheme,
                                onResetToGlobal = onResetToGlobal,
                                onSaveClick = { onSaveTheme(draftTheme) },
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
