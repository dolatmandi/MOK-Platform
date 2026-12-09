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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.ClubSubscriptionConfig
import com.example.data.model.ContactSettings
import com.example.data.model.MediaItem
import com.example.data.model.MusicEvent
import com.example.data.model.PortalAuthSession
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.Venue
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.venueAccentForType
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar

@Composable
fun ClubSubscriptionDetailScreen(
    venue: Venue,
    events: List<MusicEvent> = emptyList(),
    portalSession: PortalAuthSession = PortalAuthSession(),
    clubConfig: ClubSubscriptionConfig? = null,
    currentMembership: SpaceSubscriptionMember? = null,
    userRequests: List<ClubExecutiveRequest> = emptyList(),
    contactSettings: ContactSettings,
    onRequireAuth: () -> Unit = {},
    onOpenClubChat: (Venue) -> Unit = {},
    onSubmitSubscriptionRequest: (paymentReference: String, notes: String) -> Unit = { _, _ -> },
    onSubmitExecutiveRequest: (
        requestKind: String,
        title: String,
        preferredVenueCity: String,
        equipmentNeeds: String,
        needsFilming: Boolean,
        description: String
    ) -> Unit = { _, _, _, _, _, _ -> },
    onOpenEvent: (String) -> Unit = {},
    onOpenContact: () -> Unit = {},
    chatPreviewMessages: List<ChatMessage> = emptyList(),
    clubMediaPreview: List<MediaItem> = emptyList(),
    onOpenVideo: (String) -> Unit = {}
) {
    var showPaymentDialog by remember { mutableStateOf(false) }
    var requestDialogKind by remember { mutableStateOf<String?>(null) } // "EXECUTION" or "MUSIC_IDEA"

    val effectiveStatus = currentMembership?.effectiveStatus() ?: "NONE"
    val isActiveMember = currentMembership?.isSubscriptionActive() == true
    val isPending = effectiveStatus == "PENDING_APPROVAL" || effectiveStatus == "PENDING_PAYMENT"
    val isExpired = effectiveStatus == "EXPIRED"
    val canAccessChat = isActiveMember || portalSession.isAdminSession

    val stageAccent = venueAccentForType(venue.venueType)
    val capacityCount = clubConfig?.capacityCount ?: 0
    val capacityDisplay = if (capacityCount > 0) {
        "${JalaliCalendar.toPersianDigits(capacityCount.toString())} نفر"
    } else {
        "— نفر"
    }
    val durationDays = (clubConfig?.durationDays ?: 30).coerceIn(1, 365)
    val feeDisplay = clubConfig?.monthlyFeeText?.trim()?.ifBlank { "در انتظار اعلام توسط مدیریت" }
        ?: "در انتظار اعلام توسط مدیریت"
    val cardDisplay = clubConfig?.cardNumber?.trim()?.ifBlank { "شماره کارت توسط مدیریت تنظیم می‌شود" }
        ?: "شماره کارت توسط مدیریت تنظیم می‌شود"
    val accountHolderDisplay = clubConfig?.accountHolderName?.trim()?.ifBlank { "تعیین‌شده توسط مدیریت" }
        ?: "تعیین‌شده توسط مدیریت"
    val contactDisplay = clubConfig?.contactMethod?.trim()?.ifBlank {
        contactSettings.primaryPhone.ifBlank { "پشتیبانی سامانه MOK" }
    } ?: contactSettings.primaryPhone.ifBlank { "پشتیبانی سامانه MOK" }

    val clubWelcomeSummary = clubWelcomeForGenre(venue)
    val clubMissionBullets = clubMissionBulletsForGenre(venue)
    val clubRequests = userRequests.filter {
        it.clubId == venue.id || it.clubTitle == venue.name
    }
    val sampleEvents = events.take(3)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .testTag("club_subscription_detail_${venue.id}"),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                modifier = Modifier.widthIn(max = 760.dp),
                accentColor = stageAccent,
                backgroundImageRes = R.drawable.img_venue_hall_stage
            ) {
                BetmoAccentBadge(
                    text = venue.styles.ifBlank { "کلوب تخصصی موسیقی MOK" },
                    accentColor = stageAccent
                )
                Text(
                    text = venue.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "به ${venue.name} خوش آمدید",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite
                )
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .testTag("club_capacity_card"),
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.dp, stageAccent.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Groups, contentDescription = null, tint = stageAccent)
                            Text(
                                text = "ظرفیت اعضای ${venue.name}",
                                style = MaterialTheme.typography.titleSmall,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "ظرفیت قابل پذیرش در هر نشست • تعیین توسط مدیریت",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown.copy(alpha = 0.78f)
                        )
                    }
                    Surface(
                        color = stageAccent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, stageAccent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = capacityDisplay,
                            style = MaterialTheme.typography.titleMedium,
                            color = stageAccent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .testTag("club_mission_card"),
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.dp, DeepGold.copy(alpha = 0.45f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "به ${venue.name} خوش آمدید",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = clubWelcomeSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = DarkBrown.copy(alpha = 0.88f)
                    )
                    HorizontalDivider(color = DeepGold.copy(alpha = 0.25f))
                    Text(
                        text = "رسالت، امکانات و خدمات ${venue.name}",
                        style = MaterialTheme.typography.titleSmall,
                        color = DeepGold,
                        fontWeight = FontWeight.Bold
                    )
                    clubMissionBullets.forEachIndexed { idx, item ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "${JalaliCalendar.toPersianDigits((idx + 1).toString())}.",
                                style = MaterialTheme.typography.labelMedium,
                                color = stageAccent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown
                            )
                        }
                    }

                    Surface(
                        color = FestivalAmber.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "نکته شفافیت اجرایی: ثبت درخواست اجرای زنده، هماهنگی تالار، تجهیزات صوتی و فیلم‌برداری منوط به بررسی تیم اجرایی، ظرفیت برنامه‌ها و توافقات لازم است و اجرای رایگان به‌صورت قطعی تضمین نمی‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        if (!isActiveMember) {
            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .testTag("club_limited_preview_card"),
                    shape = RoundedCornerShape(18.dp),
                    borderStroke = BorderStroke(1.dp, Color(0xFF9C2B2E).copy(alpha = 0.35f))
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "حالت پیش‌نمایش محدود",
                                style = MaterialTheme.typography.titleMedium,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF9C2B2E))
                        }
                        Text(
                            text = "تا پیش از فعال‌سازی اشتراک ماهانه، تنها به پیش‌نمایش محدود این بخش دسترسی دارید:",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown.copy(alpha = 0.85f)
                        )
                        listOf(
                            "خلاصه‌ای از فضای ${venue.name}",
                            "بخشی محدود از گفت‌وگوها (ارسال پیام و فایل پس از فعال‌سازی اشتراک)",
                            "نمونه و خلاصه‌ای از ویدئوهای اجراها",
                            "آشنایی با امکانات و فعالیت‌های کلوب"
                        ).forEach { line ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.PlayCircleOutline, contentDescription = null, tint = DeepGold)
                                Text(line, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                            }
                        }

                        val visiblePreviewMsgs = chatPreviewMessages.filter { it.text.isNotBlank() }.takeLast(2)
                        if (visiblePreviewMsgs.isNotEmpty()) {
                            HorizontalDivider(color = DeepGold.copy(alpha = 0.2f))
                            Text(
                                text = "بریده گفت‌وگوی اخیر اعضا (نمای محدود):",
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepGold,
                                fontWeight = FontWeight.Bold
                            )
                            visiblePreviewMsgs.forEach { previewMsg ->
                                Surface(
                                    color = WarmWhite,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(0.8.dp, DeepGold.copy(alpha = 0.3f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = previewMsg.senderName.ifBlank { "عضو کلوب" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeepGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = previewMsg.text.take(120),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DarkBrown
                                        )
                                    }
                                }
                            }
                        }

                        val visibleVideos = clubMediaPreview.take(2)
                        if (visibleVideos.isNotEmpty()) {
                            HorizontalDivider(color = DeepGold.copy(alpha = 0.2f))
                            Text(
                                text = "نمونه آثار و ویدئوهای معرفی ${venue.name}:",
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepGold,
                                fontWeight = FontWeight.Bold
                            )
                            visibleVideos.forEach { media ->
                                OutlinedButton(
                                    onClick = { onOpenVideo(media.id) },
                                    border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.PlayCircleOutline, contentDescription = null, tint = DeepGold)
                                    Spacer(Modifier.width(6.dp))
                                    Text(media.title, color = DarkBrown)
                                }
                            }
                        }

                        if (sampleEvents.isNotEmpty()) {
                            HorizontalDivider(color = DeepGold.copy(alpha = 0.2f))
                            Text(
                                text = "نمونه‌ای از رویدادها و اجراهای مرتبط:",
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepGold,
                                fontWeight = FontWeight.Bold
                            )
                            sampleEvents.forEach { ev ->
                                OutlinedButton(
                                    onClick = { onOpenEvent(ev.id) },
                                    border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("${ev.title} • ${ev.dateText}", color = DarkBrown)
                                }
                            }
                        }

                        if (canAccessChat) {
                            Button(
                                onClick = { onOpenClubChat(venue) },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("club_admin_enter_chat_btn")
                            ) {
                                Icon(Icons.Default.Forum, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("ورود مدیریتی به اتاق گفت‌وگوی کلوب", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .testTag("club_active_member_card"),
                    shape = RoundedCornerShape(18.dp),
                    borderStroke = BorderStroke(1.2.dp, TraditionalJade.copy(alpha = 0.55f))
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = TraditionalJade)
                            Text(
                                text = "فضای کامل اعضای ${venue.name}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TraditionalJade,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = { onOpenClubChat(venue) },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("club_enter_chat_btn")
                        ) {
                            Icon(Icons.Default.Forum, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("ورود به گفت‌وگوی اختصاصی ${venue.name}", fontWeight = FontWeight.Bold)
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LuxuryGoldButton(
                                onClick = { requestDialogKind = "EXECUTION" },
                                darkStyle = false,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("club_submit_exec_btn")
                            ) {
                                Icon(Icons.Default.AddCircleOutline, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("درخواست اجرا", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { requestDialogKind = "MUSIC_IDEA" },
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("club_submit_idea_btn")
                            ) {
                                Icon(Icons.Default.Lightbulb, contentDescription = null, tint = DeepGold)
                                Spacer(Modifier.width(4.dp))
                                Text("ثبت ایده موسیقی", color = DarkBrown, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (clubRequests.isNotEmpty()) {
                            HorizontalDivider(color = DeepGold.copy(alpha = 0.25f))
                            Text(
                                text = "درخواست‌ها و ایده‌های ثبت‌شده شما",
                                style = MaterialTheme.typography.titleSmall,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("club_requests_tracker")
                            )
                            clubRequests.forEach { req ->
                                Surface(
                                    color = WarmWhite,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.3f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("club_exec_req_${req.id}")
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = req.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = DarkBrown,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Surface(
                                                color = DeepGold.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    text = req.statusTitleFa(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = DarkBrown,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        val kindFa = if (req.requestKind.equals("MUSIC_IDEA", true)) {
                                            "ایده موسیقایی"
                                        } else {
                                            "درخواست برگزاری اجرا و هماهنگی تالار/فیلم‌برداری"
                                        }
                                        Text(kindFa, style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                        if (req.description.isNotBlank()) {
                                            Text(req.description, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                                        }
                                        if (req.adminNote.isNotBlank()) {
                                            Text(
                                                text = "پاسخ مدیریت: ${req.adminNote}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TraditionalJade,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (sampleEvents.isNotEmpty()) {
                            HorizontalDivider(color = DeepGold.copy(alpha = 0.25f))
                            Text(
                                text = "آرشیو اجراها و برنامه‌های ویژه اعضا",
                                style = MaterialTheme.typography.titleSmall,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            sampleEvents.forEach { ev ->
                                OutlinedButton(
                                    onClick = { onOpenEvent(ev.id) },
                                    border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("${ev.title} • ${ev.dateText}", color = DarkBrown)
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
                    .widthIn(max = 760.dp)
                    .testTag("club_subscription_card"),
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.7f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "عضویت ویژه",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "عضویت در ${venue.name}",
                                style = MaterialTheme.typography.titleMedium,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        SpaceMembershipStatusPill(
                            membership = currentMembership,
                            isAdmin = portalSession.isAdminSession,
                            modifier = Modifier.testTag("club_membership_status_pill")
                        )
                    }

                    HorizontalDivider(color = DeepGold.copy(alpha = 0.25f))

                    SubscriptionInfoRow(
                        label = "مبلغ اشتراک ماهانه ($durationDays روز):",
                        value = feeDisplay
                    )
                    SubscriptionInfoRow(
                        label = "شماره کارت جهت واریز:",
                        value = cardDisplay
                    )
                    SubscriptionInfoRow(
                        label = "نام صاحب حساب:",
                        value = accountHolderDisplay
                    )
                    SubscriptionInfoRow(
                        label = "راه ارتباطی / پیگیری:",
                        value = contactDisplay
                    )

                    if (isActiveMember && currentMembership != null) {
                        val expiryText = if (currentMembership.expiresAtEpochMs > 0L) {
                            JalaliCalendar.formatEpochJalaliDate(currentMembership.expiresAtEpochMs)
                        } else {
                            "—"
                        }
                        val remaining = currentMembership.remainingDays()
                        Surface(
                            color = TraditionalJade.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = TraditionalJade)
                                Text(
                                    text = "اشتراک ماهانه فعال است • اعتبار تا $expiryText (${JalaliCalendar.toPersianDigits(remaining.toString())} روز باقی‌مانده)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else if (isPending) {
                        Surface(
                            color = FestivalAmber.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "درخواست عضویت شما ثبت شده و در انتظار تأیید مدیریت است. تا زمان تأیید، حالت پیش‌نمایش محدود فعال خواهد بود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else if (isExpired) {
                        Surface(
                            color = Color(0xFF9C2B2E).copy(alpha = 0.10f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFF9C2B2E).copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "اعتبار اشتراک یک‌ماهه شما به پایان رسیده است. برای بازیابی دسترسی کامل کلوب، اشتراک ماهانه خود را تمدید کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF7A1C1F),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (!isActiveMember) {
                        LuxuryGoldButton(
                            onClick = {
                                if (!portalSession.authenticated) {
                                    onRequireAuth()
                                } else {
                                    showPaymentDialog = true
                                }
                            },
                            darkStyle = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("club_subscribe_btn")
                        ) {
                            Icon(Icons.Default.CreditCard, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    isExpired -> "تمدید اشتراک ماهانه"
                                    isPending -> "ثبت یا ویرایش شماره پیگیری پرداخت"
                                    else -> "پرداخت اشتراک و عضویت"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item {
            BetmoContactFooter(
                contactSettings = contactSettings,
                onOpenContactPage = onOpenContact,
                modifier = Modifier.widthIn(max = 760.dp)
            )
            Spacer(Modifier.height(72.dp))
        }
    }

    if (showPaymentDialog) {
        SpaceSubscriptionPaymentDialog(
            spaceTitle = venue.name,
            monthlyFeeText = feeDisplay,
            cardNumber = cardDisplay,
            accountHolderName = clubConfig?.accountHolderName.orEmpty(),
            contactMethod = contactDisplay,
            durationDays = durationDays,
            onDismiss = { showPaymentDialog = false },
            onSubmit = { ref, note ->
                onSubmitSubscriptionRequest(ref, note)
                showPaymentDialog = false
            }
        )
    }

    requestDialogKind?.let { kind ->
        ClubExecutiveRequestDialog(
            clubTitle = venue.name,
            requestKind = kind,
            onDismiss = { requestDialogKind = null },
            onSubmit = { title, city, equip, filming, desc ->
                onSubmitExecutiveRequest(kind, title, city, equip, filming, desc)
                requestDialogKind = null
            }
        )
    }
}

@Composable
private fun ClubExecutiveRequestDialog(
    clubTitle: String,
    requestKind: String,
    onDismiss: () -> Unit,
    onSubmit: (title: String, city: String, equipment: String, needsFilming: Boolean, description: String) -> Unit
) {
    val isIdea = requestKind.equals("MUSIC_IDEA", ignoreCase = true)
    var title by remember { mutableStateOf("") }
    var preferredCity by remember { mutableStateOf("کرمانشاه") }
    var equipmentNeeds by remember { mutableStateOf("") }
    var needsFilming by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("club_exec_request_dialog"),
        title = {
            Text(
                text = if (isIdea) "ثبت ایده موسیقی در $clubTitle" else "درخواست برگزاری اجرا در $clubTitle",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DarkBrown
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isIdea) {
                    Surface(
                        color = FestivalAmber.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "توجه: هماهنگی تالار، تجهیزات و فیلم‌برداری پس از بررسی تیم اجرایی و در نظر گرفتن ظرفیت و توافقات لازم انجام می‌شود و به‌معنای اجرای رایگان قطعی نیست.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isIdea) "عنوان ایده موسیقایی" else "عنوان برنامه / گروه اجرایی") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("club_exec_title_input")
                )

                if (!isIdea) {
                    OutlinedTextField(
                        value = preferredCity,
                        onValueChange = { preferredCity = it },
                        label = { Text("شهر یا محل پیشنهادی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = equipmentNeeds,
                        onValueChange = { equipmentNeeds = it },
                        label = { Text("نیازهای صوتی / تجهیزاتی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = needsFilming,
                            onCheckedChange = { needsFilming = it }
                        )
                        Text(
                            text = "درخواست بررسی امکان فیلم‌برداری و ضبط اجرا",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("توضیحات کامل و زمان پیشنهادی") },
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("club_exec_desc_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && description.isNotBlank()) {
                        onSubmit(
                            title.trim(),
                            preferredCity.trim(),
                            equipmentNeeds.trim(),
                            needsFilming,
                            description.trim()
                        )
                    }
                },
                enabled = title.isNotBlank() && description.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                modifier = Modifier.testTag("club_exec_submit_confirm")
            ) {
                Text("ثبت درخواست", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = DarkBrown)
            }
        }
    )
}

private fun clubWelcomeForGenre(venue: Venue): String {
    val g = venue.genreKey.lowercase()
    return when {
        g == "traditional" || venue.id.contains("traditional") ->
            "کلوب سنتی بستری تخصصی برای ارتباط، هم‌نوازی، مبادله ردیف و دستگاه‌ها و هماهنگی اجراهای موسیقی ایرانی و مقامی در کرمانشاه است."
        g == "pop" || venue.id.contains("pop") ->
            "کلوب پاپ فضایی پویا برای ارتباط خوانندگان، تنظیم‌کنندگان و نوازندگان پاپ، تولید آثار تازه و برنامه‌ریزی اجراهای صحنه‌ای است."
        g == "rock" || venue.id.contains("rock") ->
            "کلوب راک محفل تخصصی بندها، گیتاریست‌ها، درامرها و علاقه‌مندان راک و تلفیقی برای تمرین گروهی، تبادل تجربه صدابرداری و هماهنگی اجراست."
        g == "classic" || venue.id.contains("classic") ->
            "کلوب کلاسیک محیطی منظم برای نوازندگان سازهای کلاسیک، رسیتال‌های مجلسی، تبادل پارتیتور و آماده‌سازی اجراهای تخصصی است."
        else ->
            "فضای تخصصی گفت‌وگو، تعامل، هم‌نوازی و پیگیری اجراهای هنری در ${venue.name}."
    }
}

private fun clubMissionBulletsForGenre(venue: Venue): List<String> {
    val genreFocus = when (venue.genreKey.lowercase()) {
        "traditional" -> "موسیقی سنتی و مقامی"
        "pop" -> "موسیقی پاپ"
        "rock" -> "موسیقی راک و آلترناتیو"
        "classic" -> "موسیقی کلاسیک و مجلسی"
        else -> venue.styles.ifBlank { venue.name }
    }
    return listOf(
        "ایجاد فضای گفت‌وگوی تخصصی و تعامل مستقیم میان فعالان $genreFocus",
        "هماهنگی تشکیل گروه‌های هم‌نوازی، دوئت‌ها و آنسامبل‌های مرتبط با سبک کلوب",
        "ثبت درخواست برگزاری اجرای زنده و بررسی اجرایی با هماهنگی تیم پشتیبانی کلوب",
        "هماهنگی اولیه مکان و تالار اجرا در چارچوب برنامه‌های تأییدشده و ظرفیت موجود",
        "بررسی نیازهای صوتی، نورپردازی و تجهیزات فنی متناسب با استاندارد $genreFocus",
        "ثبت درخواست بررسی امکان فیلم‌برداری و ضبط اجرا پس از تایید تیم اجرایی",
        "ثبت و همفکری روی ایده‌های تازه موسیقایی، پروژه‌های صحنه‌ای و تک‌نوازی",
        "دسترسی اعضا به آرشیو ویدئوهای منتخب و گزیده اجراهای پیشین کلوب",
        "اطلاع‌رسانی منظم درباره نشست‌ها، کارگاه‌ها و فراخوان‌های تخصصی کلوب",
        "انتقال تجربه تنظیم، صدابرداری، انتخاب رپرتوار و آماده‌سازی اجرا",
        "رصد و پیگیری وضعیت درخواست‌ها با پاسخ شفاف مدیر کلوب و تیم اجرایی"
    )
}
