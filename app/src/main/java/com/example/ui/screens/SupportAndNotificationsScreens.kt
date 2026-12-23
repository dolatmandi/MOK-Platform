package com.example.ui.screens

import com.example.ui.cms.MokText

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.example.BuildConfig
import com.example.data.model.AppNotification
import com.example.data.model.PortalAuthSession
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.notifications.MokPushNotificationManager
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MokDropdownOption
import com.example.ui.components.MokStandardDropdown
import com.example.ui.components.VoiceMessagePlayerRow
import com.example.ui.components.VoiceMessageRecorderBar
import com.example.ui.components.formatDurationSec
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar
import com.example.util.UrlUtils

@Composable
fun SupportTicketsScreen(
    portalSession: PortalAuthSession,
    tickets: List<SupportTicket>,
    ticketMessages: List<SupportTicketMessage>,
    onRequireAuth: () -> Unit,
    onCreateTicket: (subject: String, category: String, priority: String, initialMessage: String) -> Unit,
    onReplyTicket: (ticketId: String, body: String) -> Unit,
    isVoiceUploading: Boolean = false,
    onReplyTicketVoice: (ticketId: String, bytes: ByteArray, durationSec: Int, fileName: String) -> Unit = { _, _, _, _ -> },
    onCreateVoiceTicket: ((subject: String, category: String, priority: String, initialMessage: String, voiceBytes: ByteArray, fileName: String, durationSec: Int) -> Unit)? = null
) {
    if (!portalSession.authenticated) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(com.example.ui.theme.mokScreenBackgroundFallback())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.widthIn(max = 520.dp)) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.SupportAgent, contentDescription = null, tint = DeepGold)
                    MokText("تیکت‌های پشتیبانی", style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Normal)
                    MokText("برای ارسال تیکت متنی یا صوتی و پیگیری پاسخ تیم پشتیبانی MOK وارد حساب کاربری خود شوید.", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    LuxuryGoldButton(onClick = onRequireAuth, darkStyle = true, modifier = Modifier.fillMaxWidth()) {
                        MokText("ورود / ثبت‌نام کاربر", fontWeight = FontWeight.Normal)
                    }
                }
            }
        }
        return
    }

    var selectedTicketId by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var replyBody by remember { mutableStateOf("") }

    val selectedTicket = tickets.firstOrNull { it.id == selectedTicketId } ?: tickets.firstOrNull()
    val messagesForSelected = if (selectedTicket != null) {
        ticketMessages.filter { it.ticketId == selectedTicket.id }
    } else emptyList()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("support_tickets_screen"),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    text = "تیکت‌های پشتیبانی من",
                    contentKey = "support.hub.title",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier.height(48.dp).testTag("create_ticket_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    MokText(
                        text = "تیکت جدید",
                        contentKey = "support.btn.new_ticket"
                    )
                }
            }
        }

        if (tickets.isEmpty()) {
            item {
                BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MokText("هنوز تیکت پشتیبانی ثبت نکرده‌اید.", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                        MokText("سؤالات، پیشنهادها یا مسائل عضویت و اجرا را به‌صورت متنی یا صوتی از طریق «تیکت جدید» برای تیم MOK ارسال کنید.", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }
            }
        } else {
            items(tickets, key = { it.id }) { ticket ->
                val isSelected = selectedTicket?.id == ticket.id
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .testTag("ticket_card_${ticket.id}"),
                    shape = RoundedCornerShape(16.dp),
                    onClick = { selectedTicketId = ticket.id }
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MokText(ticket.subject, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) DarkBrown else TraditionalJade.copy(alpha = 0.16f)
                            ) {
                                MokText(
                                    ticketStatusPersian(ticket.status),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) GoldLight else TraditionalJade,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        val ticketTime = ticket.createdAtText.ifBlank { ticket.createdAt?.let { JalaliCalendar.formatTimestamp(it) }.orEmpty() }
                        MokText(
                            "دسته‌بندی: ${ticket.category} • اولویت: ${ticket.priority}${if (ticketTime.isNotBlank()) " • $ticketTime" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepGold
                        )
                    }
                }
            }

            if (selectedTicket != null) {
                item {
                    BetmoLuxuryGlassCard(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp).testTag("ticket_thread_card_${selectedTicket.id}"),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            MokText("گفتگوی تیکت: ${selectedTicket.subject}", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                            if (messagesForSelected.isEmpty()) {
                                MokText("در انتظار دریافت پیام‌های این تیکت...", style = MaterialTheme.typography.bodySmall, color = DeepGold)
                            } else {
                                messagesForSelected.forEach { msg ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (msg.isAdmin) TraditionalJade.copy(alpha = 0.12f) else GoldLight.copy(alpha = 0.22f),
                                        border = BorderStroke(0.8.dp, if (msg.isAdmin) TraditionalJade else DeepGold),
                                        modifier = Modifier.fillMaxWidth().testTag("ticket_msg_${msg.id}")
                                    ) {
                                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                MokText(
                                                    text = if (msg.isAdmin) "پشتیبانی MOK (${msg.senderName})" else msg.senderName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (msg.isAdmin) TraditionalJade else DeepGold,
                                                    fontWeight = FontWeight.Normal
                                                )
                                                val msgTime = msg.createdAtText.ifBlank { msg.createdAt?.let { JalaliCalendar.formatTimestamp(it) }.orEmpty() }
                                                if (msgTime.isNotBlank()) {
                                                    MokText(
                                                        text = msgTime,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = DarkBrown.copy(alpha = 0.65f)
                                                    )
                                                }
                                            }
                                            if (msg.isVoiceMessage && msg.audioUrl.isNotBlank()) {
                                                VoiceMessagePlayerRow(
                                                    audioUrl = msg.audioUrl,
                                                    durationSec = msg.durationSec,
                                                    title = if (msg.isAdmin) "پاسخ صوتی پشتیبانی" else "پیام صوتی کاربر",
                                                    authToken = portalSession.token,
                                                    modifier = Modifier.testTag("ticket_voice_player_${msg.id}")
                                                )
                                            }
                                            if (msg.body.isNotBlank() && (!msg.isVoiceMessage || msg.body != "پیام صوتی")) {
                                                MokText(msg.body, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                            }
                                        }
                                    }
                                }
                            }
                            if (selectedTicket.status != "CLOSED") {
                                HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = replyBody,
                                        onValueChange = { replyBody = it },
                                        label = { MokText("پاسخ متنی شما") },
                                        modifier = Modifier.weight(1f).testTag("ticket_reply_text_input")
                                    )
                                    Button(
                                        onClick = {
                                            val trimmed = replyBody.trim()
                                            if (trimmed.isNotEmpty() && !isVoiceUploading) {
                                                onReplyTicket(selectedTicket.id, trimmed)
                                                replyBody = ""
                                            }
                                        },
                                        enabled = replyBody.isNotBlank() && !isVoiceUploading,
                                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("ticket_reply_send_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "ارسال پاسخ")
                                    }
                                }
                                VoiceMessageRecorderBar(
                                    enabled = true,
                                    requirePreviewBeforeSend = true,
                                    isUploading = isVoiceUploading,
                                    buttonLabel = "ضبط و ارسال پیام صوتی",
                                    onVoiceRecorded = { fileName, bytes, _, durationSec ->
                                        onReplyTicketVoice(selectedTicket.id, bytes, durationSec, fileName)
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("user_ticket_voice_recorder")
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }

    if (showCreateDialog) {
        var subject by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("GENERAL") }
        var priority by remember { mutableStateOf("NORMAL") }
        var body by remember { mutableStateOf("") }
        var attachedVoiceBytes by remember { mutableStateOf<ByteArray?>(null) }
        var attachedVoiceName by remember { mutableStateOf("voice_ticket.m4a") }
        var attachedVoiceDuration by remember { mutableIntStateOf(0) }
        var isSubmittingTicket by remember { mutableStateOf(false) }

        val canSubmitTicket = subject.isNotBlank() && (body.isNotBlank() || attachedVoiceBytes != null) && !isSubmittingTicket && !isVoiceUploading

        val contactPreview = buildString {
            if (portalSession.displayName.isNotBlank()) append(portalSession.displayName)
            if (portalSession.phone.isNotBlank()) {
                if (isNotEmpty()) append(" • ")
                append(JalaliCalendar.toPersianDigits(portalSession.phone))
            }
            if (portalSession.resolvedCity.isNotBlank()) {
                if (isNotEmpty()) append(" • ")
                append(portalSession.resolvedCity)
            }
        }

        AlertDialog(
            onDismissRequest = { if (!isSubmittingTicket) showCreateDialog = false },
            containerColor = WarmWhite,
            title = { MokText("ثبت تیکت پشتیبانی جدید", color = TextPrimary, fontWeight = FontWeight.Normal) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (contactPreview.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = GoldLight.copy(alpha = 0.25f),
                            border = BorderStroke(0.8.dp, DeepGold.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MokText(
                                text = "فرستنده (برگرفته از پروفایل فعلی): $contactPreview",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { MokText("موضوع تیکت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("GENERAL" to "عمومی", "ORG" to "تشکل‌ها", "TECH" to "فنی").forEach { (c, l) ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { MokText(l) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("LOW" to "عادی", "NORMAL" to "معمول", "HIGH" to "فوری").forEach { (p, l) ->
                            FilterChip(selected = priority == p, onClick = { priority = p }, label = { MokText(l) })
                        }
                    }
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { MokText("متن پیام (یا توضیح پیام صوتی)") }, minLines = 3, modifier = Modifier.fillMaxWidth())

                    if (onCreateVoiceTicket != null) {
                        HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                        if (attachedVoiceBytes != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = TraditionalJade.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, TraditionalJade),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MokText(
                                        text = "پیام صوتی ضمیمه شد (${JalaliCalendar.toPersianDigits(formatDurationSec(attachedVoiceDuration))})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TraditionalJade,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            attachedVoiceBytes = null
                                            attachedVoiceDuration = 0
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        MokText("حذف", color = ErrorRed, fontWeight = FontWeight.Normal)
                                    }
                                }
                            }
                        } else {
                            VoiceMessageRecorderBar(
                                enabled = !isVoiceUploading && !isSubmittingTicket,
                                requirePreviewBeforeSend = true,
                                isUploading = isVoiceUploading,
                                buttonLabel = "افزودن پیام صوتی به تیکت (اختیاری)",
                                onVoiceRecorded = { fname, bytes, _, dur ->
                                    attachedVoiceBytes = bytes
                                    attachedVoiceName = fname
                                    attachedVoiceDuration = dur
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = canSubmitTicket,
                    onClick = {
                        if (!canSubmitTicket) return@Button
                        isSubmittingTicket = true
                        val voice = attachedVoiceBytes
                        if (voice != null && onCreateVoiceTicket != null) {
                            onCreateVoiceTicket(
                                subject.trim(),
                                category,
                                priority,
                                body.trim().ifBlank { "پیام صوتی" },
                                voice,
                                attachedVoiceName,
                                attachedVoiceDuration
                            )
                        } else {
                            onCreateTicket(subject.trim(), category, priority, body.trim())
                        }
                        showCreateDialog = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { MokText("ارسال تیکت") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCreateDialog = false },
                    enabled = !isSubmittingTicket,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { MokText("انصراف") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationsScreen(
    portalSession: PortalAuthSession,
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onOpenRoute: (String) -> Unit,
    onMarkAllRead: () -> Unit = {},
    hasMore: Boolean = false,
    onLoadMore: () -> Unit = {},
    notificationsEnabled: Boolean = true,
    onToggleNotificationsEnabled: (Boolean) -> Unit = {},
    onOpenUpdateDetails: ((AppNotification) -> Unit)? = null
) {
    val context = LocalContext.current
    var pushPermissionGranted by remember {
        mutableStateOf(MokPushNotificationManager.hasNotificationPermission(context))
    }
    var selectedCategoryFilter by remember { mutableStateOf("ALL") }
    var internalUpdateDetails by remember { mutableStateOf<AppNotification?>(null) }

    val openUpdateDetails: (AppNotification) -> Unit = { notif ->
        if (onOpenUpdateDetails != null) {
            onOpenUpdateDetails(notif)
        } else {
            internalUpdateDetails = notif
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        pushPermissionGranted = granted
    }

    val unreadCount = notifications.count { n ->
        !n.isRead && (portalSession.userId.isBlank() || portalSession.userId !in n.readBy)
    }
    val filteredNotifications = remember(notifications, selectedCategoryFilter) {
        if (selectedCategoryFilter == "ALL") notifications
        else if (selectedCategoryFilter == "APP_UPDATE") notifications.filter { it.isAppUpdate }
        else notifications.filter { it.category.equals(selectedCategoryFilter, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("notifications_screen"),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = null, tint = DeepGold)
                    Column {
                        MokText(
                            text = "مرکز اعلان‌ها و اطلاعیه‌های MOK",
                            contentKey = "notifs.hub.title",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        if (unreadCount > 0) {
                            MokText(
                                text = "$unreadCount اعلان خوانده‌نشده",
                                style = MaterialTheme.typography.labelSmall,
                                color = ErrorRed,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
                if (unreadCount > 0) {
                    OutlinedButton(
                        onClick = onMarkAllRead,
                        border = BorderStroke(1.dp, TraditionalJade),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("mark_all_notifications_read_btn")
                    ) {
                        Icon(Icons.Default.DoneAll, contentDescription = null, tint = TraditionalJade, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        MokText("خواندن همه", color = TraditionalJade, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal)
                    }
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !pushPermissionGranted) {
            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp).testTag("push_permission_banner"),
                    shape = RoundedCornerShape(16.dp),
                    borderStroke = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = ErrorRed)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                MokText(
                                    text = "فعال‌سازی اعلان‌های فوری موبایل",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                MokText(
                                    text = "برای دریافت فوری اخبار، رویدادها و پیام‌های مدیریتی روی نوار اعلان گوشی اجازه ارسال اعلان را فعال کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = WarmWhite),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("enable_push_notifications_btn")
                        ) {
                            MokText("فعال‌سازی", fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        MokText(
                            text = "دریافت اعلان‌های نوار گوشی و هشدارهای نسخه جدید",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = if (notificationsEnabled) "اعلان‌های فوری و اطلاعیه‌های به‌روزرسانی فعال است." else "اعلان‌های نوار وضعیت غیرفعال شده است (اعلان‌ها همچنان در این لیست قابل مشاهده‌اند).",
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkBrown.copy(alpha = 0.72f)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = notificationsEnabled,
                        onCheckedChange = onToggleNotificationsEnabled,
                        modifier = Modifier.testTag("notifications_enabled_switch")
                    )
                }
            }
        }

        item {
            val filterOptions = remember(notifications) {
                listOf(
                    MokDropdownOption(
                        value = "ALL",
                        label = "همه",
                        count = notifications.size,
                        testTag = "notif_filter_ALL"
                    ),
                    MokDropdownOption(
                        value = "APP_UPDATE",
                        label = "به‌روزرسانی برنامه",
                        count = notifications.count { it.isAppUpdate },
                        badgeColor = TraditionalJade,
                        testTag = "notif_filter_APP_UPDATE"
                    ),
                    MokDropdownOption(
                        value = "NEWS",
                        label = "اخبار",
                        count = notifications.count { it.category.equals("NEWS", ignoreCase = true) },
                        badgeColor = ClassicalNavy,
                        testTag = "notif_filter_NEWS"
                    ),
                    MokDropdownOption(
                        value = "ANNOUNCEMENT",
                        label = "اطلاعیه‌های رسمی",
                        count = notifications.count { it.category.equals("ANNOUNCEMENT", ignoreCase = true) },
                        badgeColor = DeepGold,
                        testTag = "notif_filter_ANNOUNCEMENT"
                    ),
                    MokDropdownOption(
                        value = "EVENT",
                        label = "رویدادها",
                        count = notifications.count { it.category.equals("EVENT", ignoreCase = true) || it.category.equals("EVENTS", ignoreCase = true) },
                        badgeColor = StageBurgundy,
                        testTag = "notif_filter_EVENT"
                    ),
                    MokDropdownOption(
                        value = "PROGRAM",
                        label = "برنامه‌های اجرایی",
                        count = notifications.count { it.category.equals("PROGRAM", ignoreCase = true) || it.category.equals("PROGRAMS", ignoreCase = true) },
                        badgeColor = TraditionalJade,
                        testTag = "notif_filter_PROGRAM"
                    ),
                    MokDropdownOption(
                        value = "CALL",
                        label = "فراخوان‌ها",
                        count = notifications.count { it.category.equals("CALL", ignoreCase = true) || it.category.equals("CALLS", ignoreCase = true) },
                        badgeColor = FestivalAmber,
                        testTag = "notif_filter_CALL"
                    ),
                    MokDropdownOption(
                        value = "MANAGEMENT",
                        label = "پیام‌های مدیریتی",
                        count = notifications.count { it.category.equals("MANAGEMENT", ignoreCase = true) || it.category.equals("IMPORTANT", ignoreCase = true) },
                        badgeColor = ErrorRed,
                        testTag = "notif_filter_MANAGEMENT"
                    )
                )
            }
            MokStandardDropdown(
                label = "دسته‌بندی اعلانات",
                options = filterOptions,
                selectedValue = selectedCategoryFilter,
                onSelect = { selectedCategoryFilter = it },
                modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                testTag = "notif_filter_dropdown"
            )
        }

        if (filteredNotifications.isEmpty()) {
            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp).testTag("notifications_empty_state"),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MokText(
                            text = "اعلان جدیدی در این بخش ثبت نشده است.",
                            contentKey = "notifs.empty.text",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText("اطلاعیه‌های رسمی، اخبار، رویدادها، فراخوان‌ها، برنامه‌های اجرایی، به‌روزرسانی‌های برنامه و پیام‌های مهم مدیریتی MOK در این بخش نمایش داده می‌شوند.", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }
            }
        } else {
            items(filteredNotifications, key = { it.id }) { notif ->
                val isRead = notif.isRead || (portalSession.userId.isNotBlank() && portalSession.userId in notif.readBy)
                val catLabel = MokPushNotificationManager.notificationCategoryPersian(notif.category)
                val catColor = when (notif.category.uppercase()) {
                    "APP_UPDATE", "UPDATE" -> TraditionalJade
                    "NEWS" -> ClassicalNavy
                    "EVENT", "EVENTS" -> StageBurgundy
                    "PROGRAM", "PROGRAMS" -> TraditionalJade
                    "CALL", "CALLS" -> FestivalAmber
                    "MANAGEMENT", "IMPORTANT" -> ErrorRed
                    else -> DeepGold
                }

                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .testTag("notification_card_${notif.id}"),
                    shape = RoundedCornerShape(16.dp),
                    borderStroke = BorderStroke(
                        width = if (isRead) 0.9.dp else 1.4.dp,
                        color = if (isRead) GoldAccent.copy(alpha = 0.35f) else if (notif.isAppUpdate) TraditionalJade else ErrorRed.copy(alpha = 0.65f)
                    ),
                    onClick = {
                        if (!isRead) onMarkRead(notif.id)
                        if (notif.isAppUpdate) {
                            openUpdateDetails(notif)
                        } else if (notif.routeKey.isNotBlank()) {
                            onOpenRoute(notif.routeKey)
                        }
                    }
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                if (!isRead) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(ErrorRed)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = catColor.copy(alpha = 0.14f)
                                ) {
                                    MokText(
                                        text = catLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = catColor,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                val rawTime = notif.publishedAtText.ifBlank { notif.createdAtText }
                                val notifTime = if (rawTime.isNotBlank()) {
                                    JalaliCalendar.formatIsoDateTimeJalali(rawTime, rawTime)
                                } else {
                                    notif.createdAt?.let { JalaliCalendar.formatTimestamp(it) }.orEmpty()
                                }
                                if (notifTime.isNotBlank()) {
                                    MokText(
                                        text = notifTime,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DarkBrown.copy(alpha = 0.65f)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isRead) GoldLight.copy(alpha = 0.25f) else ErrorRed
                            ) {
                                MokText(
                                    text = if (isRead) "خوانده‌شده" else "جدید",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isRead) DarkBrown else WarmWhite,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (notif.isAppUpdate && (notif.targetVersionName.isNotBlank() || notif.targetVersionCode > 0)) {
                            val verParts = buildList {
                                if (notif.targetVersionName.isNotBlank()) add("نسخه ${JalaliCalendar.toPersianDigits(notif.targetVersionName)}")
                                if (notif.targetVersionCode > 0) add("کد انتشار ${JalaliCalendar.toPersianDigits(notif.targetVersionCode.toString())}")
                            }.joinToString(" • ")
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = TraditionalJade.copy(alpha = 0.12f)
                            ) {
                                MokText(
                                    text = verParts,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TraditionalJade,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        MokText(
                            text = notif.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = if (isRead) FontWeight.Normal else FontWeight.Normal
                        )
                        MokText(notif.body, style = MaterialTheme.typography.bodySmall, color = TextPrimary)

                        if (notif.imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = notif.imageUrl,
                                contentDescription = notif.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!isRead) {
                                OutlinedButton(
                                    onClick = { onMarkRead(notif.id) },
                                    border = BorderStroke(1.dp, DeepGold),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.MarkEmailRead, contentDescription = null, tint = DeepGold)
                                    Spacer(Modifier.width(6.dp))
                                    MokText("خوانده شد", color = TextPrimary)
                                }
                            }
                            if (notif.isAppUpdate) {
                                Button(
                                    onClick = {
                                        if (!isRead) onMarkRead(notif.id)
                                        openUpdateDetails(notif)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("notif_update_details_btn_${notif.id}")
                                ) {
                                    Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    MokText(
                                        text = notif.actionLabel.ifBlank { "مشاهده جزئیات به‌روزرسانی" },
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            } else if (notif.routeKey.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        if (!isRead) onMarkRead(notif.id)
                                        onOpenRoute(notif.routeKey)
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    MokText("مشاهده صفحه مرتبط", color = ClassicalNavy, fontWeight = FontWeight.Normal)
                                }
                            }
                        }
                    }
                }
            }

            if (hasMore && notifications.size >= 15) {
                item {
                    OutlinedButton(
                        onClick = onLoadMore,
                        border = BorderStroke(1.dp, DeepGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp)
                            .height(48.dp)
                            .testTag("load_more_notifications_btn")
                    ) {
                        Icon(Icons.Default.ExpandMore, contentDescription = null, tint = DeepGold)
                        Spacer(Modifier.width(6.dp))
                        MokText("بارگذاری اعلان‌های قدیمی‌تر", color = TextPrimary, fontWeight = FontWeight.Normal)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }

    internalUpdateDetails?.let { selected ->
        AppUpdateDetailsDialog(
            notification = selected,
            onDismiss = { internalUpdateDetails = null },
            onOpenRoute = { rKey ->
                internalUpdateDetails = null
                onOpenRoute(rKey)
            }
        )
    }
}

@Composable
fun AppUpdateDetailsDialog(
    notification: AppNotification,
    onDismiss: () -> Unit,
    onOpenRoute: (String) -> Unit
) {
    val context = LocalContext.current
    val installedVersionName = BuildConfig.VERSION_NAME
    val installedVersionCode = BuildConfig.VERSION_CODE
    val hasDownloadUrl = notification.downloadUrl.isNotBlank() &&
        UrlUtils.isSafeUpdateDownloadUrl(notification.downloadUrl)
    val hasExtraRoute = notification.routeKey.isNotBlank() &&
        !notification.routeKey.equals("APP_UPDATE", ignoreCase = true) &&
        !notification.routeKey.equals("HOME", ignoreCase = true) &&
        !notification.routeKey.equals("NOTIFICATIONS", ignoreCase = true)

    val rawPublished = notification.publishedAtText.ifBlank { notification.createdAtText }
    val formattedPublished = if (rawPublished.isNotBlank()) {
        JalaliCalendar.formatIsoDateTimeJalali(rawPublished, rawPublished)
    } else {
        notification.createdAt?.let { JalaliCalendar.formatTimestamp(it) }.orEmpty()
    }

    val isNewerAvailable = notification.targetVersionCode > installedVersionCode
    val isUpToDate = notification.targetVersionCode in 1..installedVersionCode

    val updateDialogColors = com.example.ui.theme.rememberMokResolvedColors(
        componentId = "dialog_app_update",
        sectionId = com.example.ui.theme.MokThemeSections.ACCESS,
        defaultContainerColor = WarmWhite,
        defaultTitleColor = TextPrimary,
        defaultSubtitleColor = TraditionalJade,
        defaultTextColor = TextPrimary,
        defaultIconColor = TraditionalJade
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (updateDialogColors.hasSurfaceOverride || updateDialogColors.hasBackgroundOverride) updateDialogColors.containerColor else WarmWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("app_update_details_dialog")
            ) {
                Icon(
                    Icons.Default.SystemUpdate,
                    contentDescription = null,
                    tint = if (updateDialogColors.hasIconOverride) updateDialogColors.iconTintColor else TraditionalJade
                )
                Column {
                    MokText(
                        text = notification.title.ifBlank { "اطلاعیه به‌روزرسانی MOK" },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (updateDialogColors.hasTitleOverride || updateDialogColors.hasSurfaceOverride) updateDialogColors.titleColor else DarkBrown,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "به‌روزرسانی رسمی پلتفرم MOK",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (updateDialogColors.hasSubtitleOverride || updateDialogColors.hasSurfaceOverride) updateDialogColors.subtitleColor else TraditionalJade,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TraditionalJade.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MokText(
                            text = "نسخه نصب‌شده فعلی: ${JalaliCalendar.toPersianDigits(installedVersionName)} (کد ${JalaliCalendar.toPersianDigits(installedVersionCode.toString())})",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                        if (notification.targetVersionName.isNotBlank() || notification.targetVersionCode > 0) {
                            val targetNameDisplay = notification.targetVersionName.ifBlank { "جدید" }
                            val targetCodeDisplay = if (notification.targetVersionCode > 0) {
                                " (کد ${JalaliCalendar.toPersianDigits(notification.targetVersionCode.toString())})"
                            } else {
                                ""
                            }
                            MokText(
                                text = "نسخه معرفی‌شده: ${JalaliCalendar.toPersianDigits(targetNameDisplay)}$targetCodeDisplay",
                                style = MaterialTheme.typography.labelMedium,
                                color = TraditionalJade,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        if (isNewerAvailable) {
                            MokText(
                                text = "نسخه جدیدتر برای دریافت و نصب روی نسخه فعلی آماده است (اطلاعات و حساب شما حفظ می‌شود).",
                                style = MaterialTheme.typography.labelSmall,
                                color = ClassicalNavy,
                                fontWeight = FontWeight.Normal
                            )
                        } else if (isUpToDate) {
                            MokText(
                                text = "شما هم‌اکنون از آخرین نسخه معرفی‌شده استفاده می‌کنید.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TraditionalJade,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        if (formattedPublished.isNotBlank()) {
                            MokText(
                                text = "زمان انتشار: $formattedPublished",
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown.copy(alpha = 0.72f)
                            )
                        }
                    }
                }

                if (notification.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = notification.imageUrl,
                        contentDescription = notification.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                MokText(
                    text = notification.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )

                if (hasDownloadUrl) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GoldLight.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MokText(
                            text = "برای نصب ایمن روی نسخه فعلی، فایل APK جدید را دانلود کرده و پس از پایان دانلود از نوار اعلان یا پوشه Downloads باز و نصب را تأیید کنید.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (hasDownloadUrl) {
                Button(
                    onClick = {
                        UrlUtils.downloadAppUpdate(
                            context = context,
                            rawUrl = notification.downloadUrl,
                            title = notification.title,
                            versionName = notification.targetVersionName
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("app_update_download_btn")
                ) {
                    Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    MokText(notification.actionLabel.ifBlank { "دریافت نسخه جدید" }, fontWeight = FontWeight.Normal)
                }
            } else if (hasExtraRoute) {
                Button(
                    onClick = { onOpenRoute(notification.routeKey) },
                    colors = ButtonDefaults.buttonColors(containerColor = ClassicalNavy, contentColor = WarmWhite),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("app_update_route_btn")
                ) {
                    MokText(notification.actionLabel.ifBlank { "مشاهده بخش مرتبط" }, fontWeight = FontWeight.Normal)
                }
            } else {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    MokText("متوجه شدم", color = TextPrimary, fontWeight = FontWeight.Normal)
                }
            }
        },
        dismissButton = {
            if (hasDownloadUrl && hasExtraRoute) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = { onOpenRoute(notification.routeKey) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("app_update_route_btn")
                    ) {
                        MokText("صفحه مرتبط", color = ClassicalNavy)
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        MokText("بستن", color = TextPrimary)
                    }
                }
            } else if (hasDownloadUrl || hasExtraRoute) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    MokText("بستن", color = TextPrimary)
                }
            }
        }
    )
}

fun ticketStatusPersian(status: String): String = when (status.uppercase()) {
    "OPEN", "NEW" -> "باز"
    "IN_PROGRESS" -> "در حال بررسی"
    "PENDING", "WAITING" -> "در انتظار"
    "ANSWERED" -> "پاسخ‌داده‌شده"
    "CLOSED" -> "بسته"
    else -> status
}
