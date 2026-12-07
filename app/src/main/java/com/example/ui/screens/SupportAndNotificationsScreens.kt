package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppNotification
import com.example.data.model.PortalAuthSession
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite

@Composable
fun SupportTicketsScreen(
    portalSession: PortalAuthSession,
    tickets: List<SupportTicket>,
    ticketMessages: List<SupportTicketMessage>,
    onRequireAuth: () -> Unit,
    onCreateTicket: (subject: String, category: String, priority: String, initialMessage: String) -> Unit,
    onReplyTicket: (ticketId: String, body: String) -> Unit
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
                    Text("برای ارسال تیکت جدید و پیگیری پاسخ تیم پشتیبانی MOK وارد حساب کاربری خود شوید.", style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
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
                        Text("سؤالات، پیشنهادها یا مسائل عضویت و اجرا را از طریق «تیکت جدید» برای تیم MOK ارسال کنید.", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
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
                        Text("دسته‌بندی: ${ticket.category} • اولویت: ${ticket.priority}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                    }
                }
            }

            if (selectedTicket != null) {
                item {
                    BetmoLuxuryGlassCard(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("گفتگوی تیکت: ${selectedTicket.subject}", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                            if (messagesForSelected.isEmpty()) {
                                Text("در انتظار دریافت پیام‌های این تیکت...", style = MaterialTheme.typography.bodySmall, color = DeepGold)
                            } else {
                                messagesForSelected.forEach { msg ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (msg.isAdmin) TraditionalJade.copy(alpha = 0.12f) else GoldLight.copy(alpha = 0.22f),
                                        border = BorderStroke(0.8.dp, if (msg.isAdmin) TraditionalJade else DeepGold),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(
                                                text = if (msg.isAdmin) "پشتیبانی MOK (${msg.senderName})" else msg.senderName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (msg.isAdmin) TraditionalJade else DeepGold,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(msg.body, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                                        }
                                    }
                                }
                            }
                            if (selectedTicket.status != "CLOSED") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = replyBody,
                                        onValueChange = { replyBody = it },
                                        label = { Text("پاسخ شما") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            if (replyBody.isNotBlank()) {
                                                onReplyTicket(selectedTicket.id, replyBody)
                                                replyBody = ""
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "ارسال پاسخ")
                                    }
                                }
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
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = WarmWhite,
            title = { Text("ثبت تیکت پشتیبانی جدید", color = DarkBrown, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("متن پیام") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (subject.isNotBlank() && body.isNotBlank()) {
                        onCreateTicket(subject, category, priority, body)
                        showCreateDialog = false
                    }
                }) { Text("ارسال تیکت") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("انصراف") } }
        )
    }
}

@Composable
fun NotificationsScreen(
    portalSession: PortalAuthSession,
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onOpenRoute: (String) -> Unit
) {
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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Notifications, contentDescription = null, tint = DeepGold)
                Text("اعلان‌ها و اطلاعیه‌های MOK", style = MaterialTheme.typography.titleLarge, color = DarkBrown, fontWeight = FontWeight.Bold)
            }
        }

        if (notifications.isEmpty()) {
            item {
                BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("اعلان جدیدی ثبت نشده است.", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                        Text("اطلاعیه‌های رویدادها، عضویت تشکل‌ها و پاسخ پشتیبانی در این بخش نمایش داده می‌شوند.", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                    }
                }
            }
        } else {
            items(notifications, key = { it.id }) { notif ->
                val isRead = notif.isRead || portalSession.userId in notif.readBy
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .testTag("notification_card_${notif.id}"),
                    shape = RoundedCornerShape(16.dp),
                    onClick = {
                        if (!isRead) onMarkRead(notif.id)
                        if (notif.routeKey.isNotBlank()) onOpenRoute(notif.routeKey)
                    }
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = notif.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = DarkBrown,
                                fontWeight = if (isRead) FontWeight.SemiBold else FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isRead) GoldLight.copy(alpha = 0.25f) else GoldAccent
                            ) {
                                Text(
                                    text = if (isRead) "خوانده‌شده" else "جدید",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(notif.body, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                        if (!isRead) {
                            OutlinedButton(
                                onClick = { onMarkRead(notif.id) },
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Default.MarkEmailRead, contentDescription = null, tint = DeepGold)
                                Spacer(Modifier.width(6.dp))
                                Text("ثبت به‌عنوان خوانده‌شده", color = DarkBrown)
                            }
                        }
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
