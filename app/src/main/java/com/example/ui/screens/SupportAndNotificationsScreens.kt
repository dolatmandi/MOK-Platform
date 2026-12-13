package com.example.ui.screens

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
import com.example.data.model.AppNotification
import com.example.data.model.PortalAuthSession
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.notifications.MokPushNotificationManager
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.LuxuryGoldButton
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
import com.example.util.JalaliCalendar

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
                .background(CreamBg)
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
                    Text("تیکت‌های پشتیبانی", style = MaterialTheme.typography.titleLarge, color = DarkBrown, fontWeight = FontWeight.Bold)
                    Text("برای ارسال تیکت متنی یا صوتی و پیگیری پاسخ تیم پشتیبانی MOK وارد حساب کاربری خود شوید.", style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
                    LuxuryGoldButton(onClick = onRequireAuth, darkStyle = true, modifier = Modifier.fillMaxWidth()) {
                        Text("ورود / ثبت‌نام کاربر", fontWeight = FontWeight.Bold)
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
            .background(CreamBg)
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
                Text("تیکت‌های پشتیبانی من", style = MaterialTheme.typography.titleLarge, color = DarkBrown, fontWeight = FontWeight.Bold)
                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier.height(48.dp).testTag("create_ticket_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("تیکت جدید")
                }
            }
        }

        if (tickets.isEmpty()) {
            item {
                BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("هنوز تیکت پشتیبانی ثبت نکرده‌اید.", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                        Text("سؤالات، پیشنهادها یا مسائل عضویت و اجرا را به‌صورت متنی یا صوتی از طریق «تیکت جدید» برای تیم MOK ارسال کنید.", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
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
                            Text(ticket.subject, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) DarkBrown else TraditionalJade.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    ticketStatusPersian(ticket.status),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) GoldLight else TraditionalJade,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        val ticketTime = ticket.createdAtText.ifBlank { ticket.createdAt?.let { JalaliCalendar.formatTimestamp(it) }.orEmpty() }
                        Text(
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
                            Text("گفتگوی تیکت: ${selectedTicket.subject}", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                            if (messagesForSelected.isEmpty()) {
                                Text("در انتظار دریافت پیام‌های این تیکت...", style = MaterialTheme.typography.bodySmall, color = DeepGold)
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
                                                Text(
                                                    text = if (msg.isAdmin) "پشتیبانی MOK (${msg.senderName})" else msg.senderName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (msg.isAdmin) TraditionalJade else DeepGold,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                val msgTime = msg.createdAtText.ifBlank { msg.createdAt?.let { JalaliCalendar.formatTimestamp(it) }.orEmpty() }
                                                if (msgTime.isNotBlank()) {
                                                    Text(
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
                                                Text(msg.body, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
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
                                        label = { Text("پاسخ متنی شما") },
                                        modifier = Modifier.weight(1f).testTag("ticket_reply_text_input")
                                    )
                                    Button(
                                        onClick = {
                                            if (replyBody.isNotBlank()) {
                                                onReplyTicket(selectedTicket.id, replyBody)
                                                replyBody = ""
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                                        modifier = Modifier.height(48.dp).testTag("ticket_reply_send_btn")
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

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = WarmWhite,
            title = { Text("ثبت تیکت پشتیبانی جدید", color = DarkBrown, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("موضوع تیکت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("GENERAL" to "عمومی", "ORG" to "تشکل‌ها", "TECH" to "فنی").forEach { (c, l) ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(l) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("LOW" to "عادی", "NORMAL" to "معمول", "HIGH" to "فوری").forEach { (p, l) ->
                            FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(l) })
                        }
                    }
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("متن پیام (یا توضیح پیام صوتی)") }, minLines = 3, modifier = Modifier.fillMaxWidth())

                    if (onCreateVoiceTicket != null) {
                        HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                        if (attachedVoiceBytes != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = TraditionalJade.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, TraditionalJade),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "پیام صوتی ضمیمه شد (${formatDurationSec(attachedVoiceDuration)})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TraditionalJade,
                                        fontWeight = FontWeight.Bold
                                    )
                                    TextButton(onClick = {
                                        attachedVoiceBytes = null
                                        attachedVoiceDuration = 0
                                    }) {
                                        Text("حذف", color = ErrorRed)
                                    }
                                }
                            }
                        } else {
                            VoiceMessageRecorderBar(
                                enabled = !isVoiceUploading,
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
                Button(onClick = {
                    val voice = attachedVoiceBytes
                    if (subject.isNotBlank() && (body.isNotBlank() || voice != null)) {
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
                    }
                }) { Text("ارسال تیکت") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("انصراف") } }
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
    onLoadMore: () -> Unit = {}
) {
    val context = LocalContext.current
    var pushPermissionGranted by remember {
        mutableStateOf(MokPushNotificationManager.hasNotificationPermission(context))
    }
    var selectedCategoryFilter by remember { mutableStateOf("ALL") }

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
        else notifications.filter { it.category.equals(selectedCategoryFilter, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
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
                        Text(
                            text = "مرکز اعلان‌ها و اطلاعیه‌های MOK",
                            style = MaterialTheme.typography.titleLarge,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        if (unreadCount > 0) {
                            Text(
                                text = "$unreadCount اعلان خوانده‌نشده",
                                style = MaterialTheme.typography.labelSmall,
                                color = ErrorRed,
                                fontWeight = FontWeight.Bold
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
                        Text("خواندن همه", color = TraditionalJade, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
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
                                Text(
                                    text = "فعال‌سازی اعلان‌های فوری موبایل",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "برای دریافت فوری اخبار، رویدادها و پیام‌های مدیریتی روی نوار اعلان گوشی اجازه ارسال اعلان را فعال کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown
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
                            Text("فعال‌سازی", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val filterChoices = listOf(
                    "ALL" to "همه",
                    "NEWS" to "اخبار",
                    "ANNOUNCEMENT" to "اطلاعیه‌های رسمی",
                    "EVENT" to "رویدادها",
                    "PROGRAM" to "برنامه‌های اجرایی",
                    "CALL" to "فراخوان‌ها",
                    "MANAGEMENT" to "پیام‌های مدیریتی"
                )
                filterChoices.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedCategoryFilter == key,
                        onClick = { selectedCategoryFilter = key },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("notif_filter_$key")
                    )
                }
            }
        }

        if (filteredNotifications.isEmpty()) {
            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp).testTag("notifications_empty_state"),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("اعلان جدیدی در این بخش ثبت نشده است.", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                        Text("اطلاعیه‌های رسمی، اخبار، رویدادها، فراخوان‌ها، برنامه‌های اجرایی و پیام‌های مهم مدیریتی MOK در این بخش نمایش داده می‌شوند.", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                    }
                }
            }
        } else {
            items(filteredNotifications, key = { it.id }) { notif ->
                val isRead = notif.isRead || (portalSession.userId.isNotBlank() && portalSession.userId in notif.readBy)
                val catLabel = MokPushNotificationManager.notificationCategoryPersian(notif.category)
                val catColor = when (notif.category.uppercase()) {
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
                        color = if (isRead) GoldAccent.copy(alpha = 0.35f) else ErrorRed.copy(alpha = 0.65f)
                    ),
                    onClick = {
                        if (!isRead) onMarkRead(notif.id)
                        if (notif.routeKey.isNotBlank()) onOpenRoute(notif.routeKey)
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
                                    Text(
                                        text = catLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = catColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                val notifTime = notif.createdAtText.ifBlank { notif.createdAt?.let { JalaliCalendar.formatTimestamp(it) }.orEmpty() }
                                if (notifTime.isNotBlank()) {
                                    Text(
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
                                Text(
                                    text = if (isRead) "خوانده‌شده" else "جدید",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isRead) DarkBrown else WarmWhite,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = notif.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = DarkBrown,
                            fontWeight = if (isRead) FontWeight.SemiBold else FontWeight.Bold
                        )
                        Text(notif.body, style = MaterialTheme.typography.bodySmall, color = DarkBrown)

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
                                    Text("خوانده شد", color = DarkBrown)
                                }
                            }
                            if (notif.routeKey.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        if (!isRead) onMarkRead(notif.id)
                                        onOpenRoute(notif.routeKey)
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("مشاهده صفحه مرتبط", color = ClassicalNavy, fontWeight = FontWeight.Bold)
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
                        Text("بارگذاری اعلان‌های قدیمی‌تر", color = DarkBrown, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

fun ticketStatusPersian(status: String): String = when (status.uppercase()) {
    "OPEN" -> "باز"
    "IN_PROGRESS" -> "در حال بررسی"
    "ANSWERED" -> "پاسخ‌داده‌شده"
    "CLOSED" -> "بسته"
    else -> status
}
