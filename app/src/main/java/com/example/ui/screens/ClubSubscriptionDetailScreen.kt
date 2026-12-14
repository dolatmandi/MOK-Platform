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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.School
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AudioRoomAccessLevel
import com.example.data.model.AudioRoomItem
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.ClubSubscriptionConfig
import com.example.data.model.ContactSettings
import com.example.data.model.MokSpaceMappings
import com.example.data.model.MusicEvent
import com.example.data.model.PortalAuthSession
import com.example.data.model.SectionMembershipItem
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SectionType
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.Venue
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LiveAudioRoomsSection
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.clubDrawableForGenre
import com.example.ui.components.venueAccentForType
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar

private const val UNIFIED_CLUB_BUTTON_LABEL =
    "عضویت در کلوب و ورود به گفت‌وگوی اختصاصی اعضای کلوب"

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
    onOpenClubIntro: () -> Unit = {},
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
    sectionMembership: SectionMembershipItem? = null,
    audioRooms: List<AudioRoomItem> = emptyList(),
    onRequestSectionMembership: (note: String) -> Unit = {},
    onJoinAudioRoom: (roomId: String) -> Unit = {},
    onCreateAudioRoom: (title: String, description: String, accessLevel: AudioRoomAccessLevel) -> Unit = { _, _, _ -> }
) {
    var showRequestDialog by remember(venue.id) { mutableStateOf(false) }
    var showStatusInfoDialog by remember(venue.id) { mutableStateOf(false) }
    var requestNote by remember(venue.id) { mutableStateOf("") }
    var requestDialogKind by remember(venue.id) { mutableStateOf<String?>(null) }

    val canonicalClubId = remember(venue.id, venue.name) {
        MokSpaceMappings.resolveGenreClubId(venue.id.ifBlank { venue.name })
    }
    val isTraditionalClub = canonicalClubId == "club_traditional"

    val sectionStatus = sectionMembership?.status
    val legacyEffectiveStatus = currentMembership?.effectiveStatus() ?: "NONE"
    val isSuspendedOrRevoked = sectionStatus == SectionMembershipStatus.SUSPENDED ||
        sectionStatus == SectionMembershipStatus.REVOKED
    val isRejected = sectionStatus == SectionMembershipStatus.REJECTED
    val canResubmitAfterRejection = isRejected && (sectionMembership?.allowResubmit == true)
    val hasLegacyVerifiedActive = currentMembership?.isSubscriptionActive() == true
    val isActiveMember = !isSuspendedOrRevoked && !isRejected &&
        (sectionStatus == SectionMembershipStatus.ACTIVE || hasLegacyVerifiedActive)
    val isPending = !isActiveMember && !isSuspendedOrRevoked && !isRejected &&
        (sectionStatus?.isPendingBucket == true ||
            legacyEffectiveStatus == "PENDING_APPROVAL" ||
            legacyEffectiveStatus == "PENDING_PAYMENT")
    val canAccessChat = isActiveMember || (portalSession.isAdminSession && !portalSession.isRevoked)

    val stageAccent = venueAccentForType(venue.venueType)
    val capacityCount = clubConfig?.capacityCount ?: 0
    val capacityDisplay = when {
        capacityCount > 0 -> "${JalaliCalendar.toPersianDigits(capacityCount.toString())} نفر"
        venue.capacity.isNotBlank() -> venue.capacity
        else -> ""
    }
    val durationDays = (clubConfig?.durationDays ?: 30).coerceIn(1, 365)
    val feeDisplay = clubConfig?.monthlyFeeText?.trim().orEmpty()
    val clubSummary = clubWelcomeForGenre(venue)
    val clubRequests = userRequests.filter {
        it.clubId == venue.id ||
            it.clubTitle == venue.name ||
            MokSpaceMappings.matchesSameClub(it.clubId, venue.id)
    }

    val statusBadgeText = when {
        portalSession.isAdminSession && !portalSession.isRevoked && !isActiveMember -> "دسترسی مدیریتی"
        isActiveMember -> "عضو تأییدشده"
        isPending -> "در انتظار بررسی مدیریت"
        isRejected -> "درخواست ردشده"
        isSuspendedOrRevoked -> "معلق / لغو عضویت"
        else -> "عضویت ثبت نشده"
    }
    val statusBadgeColor = when {
        canAccessChat -> TraditionalJade
        isPending -> FestivalAmber
        isRejected || isSuspendedOrRevoked -> Color(0xFFC62828)
        else -> DeepGold
    }

    val handleUnifiedAction = {
        when {
            canAccessChat -> onOpenClubChat(venue)
            !portalSession.authenticated -> onRequireAuth()
            isPending || isSuspendedOrRevoked -> showStatusInfoDialog = true
            isRejected && !canResubmitAfterRejection -> showStatusInfoDialog = true
            else -> showRequestDialog = true
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(CreamBg)
                .testTag("club_subscription_detail_${venue.id}"),
            contentPadding = PaddingValues(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Clean Club Hero Header
            item {
                BetmoSectionHeroCard(
                    modifier = Modifier.widthIn(max = 760.dp),
                    accentColor = stageAccent,
                    backgroundImageRes = clubDrawableForGenre(venue.genreKey.ifBlank { venue.id })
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
                        text = clubSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmWhite.copy(alpha = 0.94f)
                    )
                }
            }

            // 2. Traditional Club Designated College / Community Notice + «آشنایی با ...»
            if (isTraditionalClub) {
                item {
                    Surface(
                        color = LuxuryBlack,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp)
                            .testTag("traditional_club_restriction_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.School, contentDescription = null, tint = GoldLight)
                                Text(
                                    text = "شرایط اختصاصی عضویت در کلوب سنتی",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = GoldLight,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "عضویت در کلوب سنتی منحصراً ویژه اعضای دانشکده و جامعه موسیقی سنتی موک است. درخواست‌های عضویت توسط مدیریت بررسی و پس از تأیید، دسترسی به گفت‌وگوی اختصاصی فعال می‌شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmWhite.copy(alpha = 0.92f)
                            )
                            OutlinedButton(
                                onClick = onOpenClubIntro,
                                border = BorderStroke(1.dp, GoldLight),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("traditional_club_intro_btn")
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = GoldLight)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "آشنایی با دانشکده و جامعه موسیقی سنتی",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 3. Clean Membership Status, Essential Info & Single Unified RTL Button
            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .testTag("club_membership_card"),
                    shape = RoundedCornerShape(18.dp),
                    borderStroke = BorderStroke(1.2.dp, statusBadgeColor.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "وضعیت عضویت و گفت‌وگوی اختصاصی",
                                style = MaterialTheme.typography.titleMedium,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = statusBadgeColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, statusBadgeColor.copy(alpha = 0.5f)),
                                modifier = Modifier.testTag("club_membership_status_pill")
                            ) {
                                Text(
                                    text = statusBadgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusBadgeColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        // Compact essential metadata (only shown when meaningful)
                        if (capacityDisplay.isNotBlank() || feeDisplay.isNotBlank()) {
                            HorizontalDivider(color = DeepGold.copy(alpha = 0.2f))
                            if (capacityDisplay.isNotBlank()) {
                                SubscriptionInfoRow(
                                    label = "ظرفیت کلوب:",
                                    value = capacityDisplay
                                )
                            }
                            if (feeDisplay.isNotBlank()) {
                                SubscriptionInfoRow(
                                    label = "تعرفه عضویت (${JalaliCalendar.toPersianDigits(durationDays.toString())} روز):",
                                    value = feeDisplay
                                )
                            }
                        }

                        // Status-specific concise guidance
                        when {
                            isActiveMember -> {
                                val expiryText = currentMembership?.takeIf { it.expiresAtEpochMs > 0L }?.let {
                                    " • اعتبار تا ${JalaliCalendar.formatEpochJalaliDate(it.expiresAtEpochMs)}"
                                }.orEmpty()
                                Surface(
                                    color = TraditionalJade.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("club_active_status_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = TraditionalJade)
                                        Text(
                                            text = "عضویت شما در ${venue.name} تأیید شده است و دسترسی مستقیم به گفت‌وگوی اختصاصی فعال می‌باشد$expiryText.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DarkBrown,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            isPending -> {
                                Surface(
                                    color = FestivalAmber.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("club_pending_status_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.HourglassTop, contentDescription = null, tint = DeepGold)
                                        Text(
                                            text = "درخواست عضویت شما ثبت شده و در انتظار بررسی مدیریت است. امکان ثبت درخواست تکراری وجود ندارد و پس از تأیید، دسترسی به گفت‌وگوی اختصاصی باز می‌شود.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DarkBrown
                                        )
                                    }
                                }
                            }

                            isRejected -> {
                                Surface(
                                    color = Color(0xFFC62828).copy(alpha = 0.10f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFFC62828).copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("club_rejected_status_banner")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Block, contentDescription = null, tint = Color(0xFFC62828))
                                            Text(
                                                text = if (canResubmitAfterRejection) {
                                                    "درخواست قبلی شما رد شده است؛ مدیریت اجازه ارسال مجدد درخواست را فعال کرده است."
                                                } else {
                                                    "درخواست عضویت شما توسط مدیریت رد شده است و ارسال مجدد تنها با مجوز مدیریت امکان‌پذیر است."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF7A1C1F),
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (!sectionMembership?.adminNote.isNullOrBlank()) {
                                            Text(
                                                text = "توضیح مدیریت: ${sectionMembership?.adminNote}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DarkBrown
                                            )
                                        }
                                    }
                                }
                            }

                            isSuspendedOrRevoked -> {
                                Surface(
                                    color = Color(0xFFC62828).copy(alpha = 0.10f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFFC62828).copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("club_restricted_status_banner")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "عضویت شما در این کلوب توسط مدیریت معلق یا لغو شده است. برای پیگیری با مدیریت تماس بگیرید.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF7A1C1F),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (!sectionMembership?.adminNote.isNullOrBlank()) {
                                            Text(
                                                text = "توضیح مدیریت: ${sectionMembership?.adminNote}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DarkBrown
                                            )
                                        }
                                    }
                                }
                            }

                            else -> {
                                Text(
                                    text = "برای ورود به گفت‌وگوی اختصاصی ${venue.name}، ابتدا با شرایط مجموعه آشنا شوید و درخواست عضویت خود را ثبت کنید تا پس از بررسی مدیریت فعال شود.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown.copy(alpha = 0.86f)
                                )
                            }
                        }

                        // Non-members on non-traditional clubs also get a clean intro link
                        if (!isActiveMember && !isTraditionalClub) {
                            OutlinedButton(
                                onClick = onOpenClubIntro,
                                border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("club_intro_page_btn")
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = DeepGold)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "آشنایی با مجموعه و تشکل‌های موک",
                                    color = DarkBrown,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        // ONE Prominent, Responsive, Full-Width RTL Unified Action Button
                        Button(
                            onClick = handleUnifiedAction,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (canAccessChat) LuxuryBlack else DeepGold,
                                contentColor = if (canAccessChat) GoldLight else LuxuryBlack
                            ),
                            border = BorderStroke(
                                1.2.dp,
                                if (canAccessChat) GoldAccent else LuxuryBlack.copy(alpha = 0.25f)
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("club_unified_membership_chat_btn")
                        ) {
                            Icon(
                                imageVector = if (canAccessChat) Icons.Default.Forum else Icons.Default.Verified,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = UNIFIED_CLUB_BUTTON_LABEL,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // 4. Approved Member Activity Actions (Execution & Idea requests)
            if (isActiveMember) {
                item {
                    BetmoLuxuryGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp)
                            .testTag("club_active_member_card"),
                        shape = RoundedCornerShape(18.dp),
                        borderStroke = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Verified, contentDescription = null, tint = TraditionalJade)
                                Text(
                                    text = "امکانات اعضای ${venue.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TraditionalJade,
                                    fontWeight = FontWeight.Bold
                                )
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
                                        .heightIn(min = 48.dp)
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
                                    Text("ثبت ایده", color = DarkBrown, fontWeight = FontWeight.SemiBold)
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
                        }
                    }
                }
            }

            // 5. Live Audio Rooms for this Club
            item {
                LiveAudioRoomsSection(
                    sectionType = SectionType.CLUB,
                    sectionId = venue.id,
                    sectionTitle = venue.name,
                    portalSession = portalSession,
                    rooms = audioRooms,
                    currentSectionStatus = sectionMembership?.status,
                    legacySectionActive = hasLegacyVerifiedActive,
                    onRequireAuth = onRequireAuth,
                    onJoinRoom = onJoinAudioRoom,
                    onCreateRoom = onCreateAudioRoom,
                    modifier = Modifier.widthIn(max = 760.dp)
                )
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
    }

    // Membership Request & Introduction Workflow Dialog (Non-member or Eligible Rejected)
    if (showRequestDialog) {
        AlertDialog(
            onDismissRequest = { showRequestDialog = false },
            containerColor = WarmWhite,
            modifier = Modifier.testTag("club_membership_request_dialog"),
            title = {
                Text(
                    text = if (canResubmitAfterRejection) {
                        "ارسال مجدد درخواست عضویت در ${venue.name}"
                    } else {
                        "درخواست عضویت در ${venue.name}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DarkBrown
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isTraditionalClub) {
                            "عضویت در کلوب سنتی ویژه دانشکده و جامعه موسیقی سنتی موک است. درخواست شما برای بررسی مدیریت ارسال می‌شود و صرف ثبت درخواست موجب دسترسی فوری به گفت‌وگو نخواهد شد."
                        } else {
                            "درخواست عضویت شما برای بررسی مدیریت ثبت می‌شود. پس از تأیید مدیریت، دسترسی شما به گفت‌وگوی اختصاصی ${venue.name} به‌صورت خودکار فعال خواهد شد."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown
                    )
                    OutlinedButton(
                        onClick = {
                            showRequestDialog = false
                            onOpenClubIntro()
                        },
                        border = BorderStroke(1.dp, DeepGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("club_dialog_intro_btn")
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = DeepGold)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isTraditionalClub) "آشنایی با دانشکده و کلوب سنتی" else "آشنایی با مجموعه و تشکل‌ها",
                            color = DarkBrown,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    OutlinedTextField(
                        value = requestNote,
                        onValueChange = { requestNote = it },
                        label = { Text("توضیح کوتاه (ساز، سابقه یا رشته — اختیاری)") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("club_membership_request_note_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRequestSectionMembership(requestNote.trim())
                        requestNote = ""
                        showRequestDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LuxuryBlack, contentColor = GoldLight),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("club_membership_request_submit_btn")
                ) {
                    Text("ثبت درخواست عضویت", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRequestDialog = false }) {
                    Text("انصراف", color = DarkBrown)
                }
            }
        )
    }

    // Status Info Dialog (Pending / Rejected-without-resubmit / Suspended-Revoked)
    if (showStatusInfoDialog) {
        AlertDialog(
            onDismissRequest = { showStatusInfoDialog = false },
            containerColor = WarmWhite,
            modifier = Modifier.testTag("club_membership_status_dialog"),
            title = {
                Text(
                    text = "وضعیت درخواست عضویت در ${venue.name}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DarkBrown
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when {
                            isPending -> "درخواست عضویت شما قبلاً ثبت شده و در صف بررسی مدیریت قرار دارد. نیازی به ثبت درخواست مجدد نیست؛ پس از تأیید، از همین دکمه وارد گفت‌وگوی اختصاصی خواهید شد."
                            isRejected -> "درخواست عضویت شما توسط مدیریت رد شده است. بر اساس قوانین مدیریت، امکان ارسال مجدد درخواست در حال حاضر فعال نیست."
                            else -> "دسترسی عضویت شما در این کلوب معلق یا لغو شده است. برای پیگیری با پشتیبانی تماس بگیرید."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown
                    )
                    if (!sectionMembership?.adminNote.isNullOrBlank()) {
                        Text(
                            text = "یادداشت مدیریت: ${sectionMembership?.adminNote}",
                            style = MaterialTheme.typography.labelMedium,
                            color = DeepGold,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showStatusInfoDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = LuxuryBlack, contentColor = GoldLight)
                ) {
                    Text("متوجه شدم", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showStatusInfoDialog = false
                        if (isSuspendedOrRevoked) onOpenContact() else onOpenClubIntro()
                    }
                ) {
                    Text(
                        text = if (isSuspendedOrRevoked) "تماس با پشتیبانی" else "آشنایی با مجموعه",
                        color = DeepGold
                    )
                }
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
    val canonical = MokSpaceMappings.resolveGenreClubId(venue.genreKey.ifBlank { venue.id.ifBlank { venue.name } })
    return when (canonical) {
        "club_traditional" ->
            "کلوب تخصصی موسیقی سنتی، ردیف و دستگاه‌های اصیل ایرانی برای هم‌نوازی و تعامل اعضای تأییدشده."
        "club_pop" ->
            "کلوب تخصصی موسیقی پاپ برای ارتباط خوانندگان، نوازندگان و تنظیم‌کنندگان و هماهنگی اجراهای زنده."
        "club_rock" ->
            "کلوب تخصصی راک و آلترناتیو برای تمرین بندها، تبادل تجربه و هماهنگی اجراهای گروهی."
        "club_classic" ->
            "کلوب تخصصی موسیقی کلاسیک و مجلسی برای رسیتال، آنسامبل و هم‌نوازی اعضای کلوب."
        "club_fusion" ->
            "کلوب تخصصی موسیقی تلفیقی برای هم‌آمیزی سازهای ایرانی و مدرن، بداهه‌پردازی و اجراهای مشترک."
        "club_folk" ->
            "کلوب تخصصی موسیقی محلی، مقامی و نواحی برای پژوهش، هم‌نوازی و اجرای آثار اصیل بومی."
        else ->
            venue.description.ifBlank { "فضای تخصصی تعامل، عضویت و گفت‌وگوی اختصاصی اعضای ${venue.name}." }
    }
}
