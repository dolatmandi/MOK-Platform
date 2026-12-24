package com.example.ui.screens

import com.example.ui.cms.MokText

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.data.model.ContactSettings
import com.example.data.model.DebateParticipantRecord
import com.example.data.model.DebateTopicConfig
import com.example.data.model.EventApplicationStatus
import com.example.data.model.EventBannerConfig
import com.example.data.model.EventParticipationRole
import com.example.data.model.EventRegistrationApplication
import com.example.data.model.EventRoleAccessRules
import com.example.data.model.MokEventKey
import com.example.data.model.OunBaManCampaignStatus
import com.example.data.model.OunBaManDashboardSnapshot
import com.example.data.model.OunBaManNeedItem
import com.example.data.model.OunBaManNeedStatus
import com.example.data.model.OunBaManVideoItem
import com.example.data.model.OunBaManViewpoint
import com.example.data.model.PortalAuthSession
import com.example.data.model.UnifiedMembershipUserOverview
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.EventPromoBannerCard
import com.example.ui.components.EventRoleAccessCard
import com.example.ui.components.SharedEventRegistrationDialog
import com.example.ui.components.accentColorForMokEvent
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FreeThinkingDebateEventScreen(
    banner: EventBannerConfig?,
    topicConfig: DebateTopicConfig,
    participants: List<DebateParticipantRecord>,
    applications: List<EventRegistrationApplication>,
    session: PortalAuthSession,
    contactSettings: ContactSettings,
    currentPollVote: String? = null,
    pollAgreeCount: Int = 0,
    pollDisagreeCount: Int = 0,
    onVotePoll: (voteAgree: Boolean) -> Unit = {},
    onSubmitDebateParticipation: (
        chairId: String,
        fullName: String,
        phone: String,
        side: String,
        participationKind: String,
        debaterSubRole: String,
        statement: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onOpenLegacyChairs: () -> Unit,
    onOpenContact: () -> Unit,
    unifiedMembershipOverview: UnifiedMembershipUserOverview = UnifiedMembershipUserOverview(),
    onRequireAuth: () -> Unit = {},
    onSubmitRoleApprovalRequest: (entitlementKey: String, note: String) -> Unit = { _, _ -> },
    onSubmitChairResearcherRequest: (
        firstName: String,
        lastName: String,
        phone: String,
        specialty: String,
        description: String,
        resumeText: String,
        attachments: List<com.example.data.model.RequestAttachment>,
        onResult: (Result<Unit>) -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, cb -> cb(Result.success(Unit)) },
    onUploadRequestAttachment: (
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        kind: String,
        onResult: (Result<com.example.data.model.RequestAttachment>) -> Unit
    ) -> Unit = { _, _, _, _, cb -> cb(Result.failure(IllegalStateException("بارگذاری پیوست در دسترس نیست."))) },
    mediaItems: List<com.example.data.model.MediaItem> = emptyList(),
    onOpenVideo: (String) -> Unit = {},
    onSaveMedia: ((com.example.data.model.MediaItem) -> Unit)? = null,
    onUploadMedia: com.example.ui.components.MediaUploadHandler? = null
) {
    val eventKey = MokEventKey.FREE_THINKING_CHAIRS
    val accent = accentColorForMokEvent(eventKey)
    var activeRole by remember { mutableStateOf<EventParticipationRole?>(null) }
    var showResearcherDialog by remember { mutableStateOf(false) }
    val researcherAccess = remember(session, unifiedMembershipOverview) {
        EventRoleAccessRules.resolve("CHAIR_RESEARCHER", session, unifiedMembershipOverview)
    }
    val chairVideos = remember(mediaItems) {
        mediaItems.filter {
            it.active && (
                it.sourceSection.equals(eventKey.key, ignoreCase = true) ||
                    it.categoryId.equals(eventKey.key, ignoreCase = true)
                )
        }
    }

    val agreeVoters = remember(participants) {
        participants.filter { it.side == "AGREE" && it.participationKind == "VOTER" }
    }
    val opposeVoters = remember(participants) {
        participants.filter { it.side == "OPPOSE" && it.participationKind == "VOTER" }
    }
    val agreeDebaters = remember(participants) {
        participants.filter { it.side == "AGREE" && it.participationKind == "DEBATER" }
    }
    val opposeDebaters = remember(participants) {
        participants.filter { it.side == "OPPOSE" && it.participationKind == "DEBATER" }
    }
    val totalAgreeVotes = pollAgreeCount + agreeVoters.size
    val totalDisagreeVotes = pollDisagreeCount + opposeVoters.size
    val totalPollVotes = totalAgreeVotes + totalDisagreeVotes
    val isCompleted = topicConfig.status.equals("COMPLETED", ignoreCase = true) || topicConfig.winnerSide.isNotBlank()
    val debateApps = remember(applications) { applications.filter { it.eventKey == eventKey.key } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("screen_${eventKey.key}"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (banner?.isSectionEnabled("banner") != false) {
            item {
                EventPromoBannerCard(
                    eventKey = eventKey,
                    banner = banner,
                    accentColor = accent,
                    showExactDescription = true
                )
            }
        }

        // Final Winner Declaration Card (when declared)
        if (isCompleted) {
            item {
                val winnerLabel = when (topicConfig.winnerSide.uppercase()) {
                    "AGREE" -> "برنده مناظره: ${topicConfig.agreeTeamName} (موافق)"
                    "OPPOSE" -> "برنده مناظره: ${topicConfig.opposeTeamName} (مخالف)"
                    else -> "نتیجه داوری نهایی کرسی"
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = GoldLight.copy(alpha = 0.35f),
                    border = BorderStroke(1.5.dp, DeepGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debate_winner_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.EmojiEvents, null, tint = DeepGold)
                            MokText(
                                text = winnerLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        if (topicConfig.finalResultText.isNotBlank()) {
                            MokText(
                                text = topicConfig.finalResultText,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Poll voting options («رای موافق» / «رای مخالف») + Debater team participation
        item {
            val isAgreeVoted = currentPollVote.equals("AGREE", ignoreCase = true)
            val isDisagreeVoted = currentPollVote.equals("DISAGREE", ignoreCase = true)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = WarmWhite,
                border = BorderStroke(1.dp, GoldHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MokText(
                        text = "نظرسنجی و مشارکت در کرسی آزاداندیشی",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "رای موافق یا مخالف خود را در نظرسنجی ثبت کنید، یا به عنوان سخنران و محقق وارد تیم‌های مناظره شوید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onVotePoll(true) },
                            enabled = !isCompleted,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isAgreeVoted) TraditionalJade else TraditionalJade.copy(alpha = 0.14f),
                                contentColor = if (isAgreeVoted) WarmWhite else TraditionalJade
                            ),
                            border = if (isAgreeVoted) null else BorderStroke(1.2.dp, TraditionalJade),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("debate_btn_VOTE_AGREE")
                        ) {
                            Icon(Icons.Default.ThumbUp, contentDescription = "رای موافق", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            MokText(EventParticipationRole.DEBATE_VOTE_AGREE.titleFa, fontWeight = FontWeight.Normal)
                        }

                        Button(
                            onClick = { onVotePoll(false) },
                            enabled = !isCompleted,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDisagreeVoted) StageBurgundy else StageBurgundy.copy(alpha = 0.14f),
                                contentColor = if (isDisagreeVoted) WarmWhite else StageBurgundy
                            ),
                            border = if (isDisagreeVoted) null else BorderStroke(1.2.dp, StageBurgundy),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("debate_btn_VOTE_DISAGREE")
                        ) {
                            Icon(Icons.Default.ThumbDown, contentDescription = "رای مخالف", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            MokText(EventParticipationRole.DEBATE_VOTE_DISAGREE.titleFa, fontWeight = FontWeight.Normal)
                        }
                    }

                    // Live poll counts & bar
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("debate_poll_summary"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(DarkBrown.copy(alpha = 0.1f))
                        ) {
                            if (totalPollVotes > 0) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    if (totalAgreeVotes > 0) {
                                        Box(
                                            modifier = Modifier
                                                .weight(totalAgreeVotes.toFloat())
                                                .fillMaxHeight()
                                                .background(TraditionalJade)
                                        )
                                    }
                                    if (totalDisagreeVotes > 0) {
                                        Box(
                                            modifier = Modifier
                                                .weight(totalDisagreeVotes.toFloat())
                                                .fillMaxHeight()
                                                .background(StageBurgundy)
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MokText(
                                text = com.example.util.JalaliCalendar.toPersianDigits("رای موافق: $totalAgreeVotes"),
                                style = MaterialTheme.typography.labelMedium,
                                color = TraditionalJade,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = com.example.util.JalaliCalendar.toPersianDigits("رای مخالف: $totalDisagreeVotes"),
                                style = MaterialTheme.typography.labelMedium,
                                color = StageBurgundy,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }

                    HorizontalDivider(color = GoldHairline)

                    OutlinedButton(
                        onClick = { activeRole = EventParticipationRole.DEBATER_AGREE },
                        enabled = !isCompleted,
                        border = BorderStroke(1.4.dp, TraditionalJade),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("debate_btn_DEBATER_AGREE")
                    ) {
                        Icon(Icons.Default.RecordVoiceOver, null, tint = TraditionalJade, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        MokText(
                            text = EventParticipationRole.DEBATER_AGREE.actionLabelFa,
                            color = TraditionalJade,
                            fontWeight = FontWeight.Normal
                        )
                    }

                    OutlinedButton(
                        onClick = { activeRole = EventParticipationRole.DEBATER_OPPOSE },
                        enabled = !isCompleted,
                        border = BorderStroke(1.4.dp, StageBurgundy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("debate_btn_DEBATER_OPPOSE")
                    ) {
                        Icon(Icons.Default.RecordVoiceOver, null, tint = StageBurgundy, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        MokText(
                            text = EventParticipationRole.DEBATER_OPPOSE.actionLabelFa,
                            color = StageBurgundy,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }

        // Researcher application card (open to guests & signed-in users without forced login)
        item {
            EventRoleAccessCard(
                roleState = researcherAccess,
                accentColor = MokRoyalNavy,
                requestButtonLabel = "ارسال درخواست",
                guestRequestButtonLabel = "ارسال درخواست",
                allowGuestRequest = true,
                guestMessageOverride = "می‌توانید بدون نیاز به ایجاد حساب کاربری، فرم درخواست همکاری به‌عنوان محقق کرسی آزاداندیشی را تکمیل و ارسال کنید.",
                approvedButtonLabel = "ورود به فعالیت محقق کرسی",
                onActionClick = {
                    if (researcherAccess.allowed) {
                        activeRole = EventParticipationRole.DEBATER_RESEARCHER
                    } else {
                        showResearcherDialog = true
                    }
                }
            )
        }

        // Organized Teams & Supporters card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = WarmWhite,
                border = BorderStroke(1.dp, GoldHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("debate_teams_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MokText(
                        text = "سازمان‌دهی گروه‌های موافق و مخالف",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )

                    DebateSideSummaryBlock(
                        teamTitle = "موافق — ${topicConfig.agreeTeamName}",
                        accentColor = TraditionalJade,
                        debaters = agreeDebaters,
                        votersCount = totalAgreeVotes
                    )

                    HorizontalDivider(color = GoldHairline)

                    DebateSideSummaryBlock(
                        teamTitle = "مخالف — ${topicConfig.opposeTeamName}",
                        accentColor = StageBurgundy,
                        debaters = opposeDebaters,
                        votersCount = totalDisagreeVotes
                    )
                }
            }
        }

        if (banner?.isSectionEnabled("history") != false) {
            eventApplicationsHistoryItems(debateApps)
        }

        if (banner?.isSectionEnabled("videos") != false) {
            item {
                com.example.ui.components.EventVideoHubSection(
                    eventKey = eventKey,
                    videos = chairVideos,
                    session = session,
                    canUpload = session.isAdminSession && session.hasPermission("MEDIA") && onSaveMedia != null,
                    accentColor = accent,
                    onOpenVideo = onOpenVideo,
                    onSaveVideo = onSaveMedia,
                    onUploadMedia = onUploadMedia
                )
            }
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }

    activeRole?.let { role ->
        DebateParticipationModal(
            chairId = topicConfig.chairId,
            role = role,
            session = session,
            onDismiss = { activeRole = null },
            onSubmit = { fullName, phone, subRole, statement ->
                val side = if (role == EventParticipationRole.DEBATE_VOTE_DISAGREE || role == EventParticipationRole.DEBATER_OPPOSE) {
                    "OPPOSE"
                } else "AGREE"
                val kind = when (role) {
                    EventParticipationRole.DEBATER_AMBASSADOR -> "DEBATER"
                    EventParticipationRole.DEBATER_RESEARCHER -> "DEBATER"
                    EventParticipationRole.DEBATER_AGREE,
                    EventParticipationRole.DEBATER_OPPOSE -> "DEBATER"
                    else -> "VOTER"
                }
                val resolvedSubRole = when (role) {
                    EventParticipationRole.DEBATER_AMBASSADOR -> "AMBASSADOR"
                    EventParticipationRole.DEBATER_RESEARCHER -> "RESEARCHER"
                    else -> subRole
                }
                onSubmitDebateParticipation(
                    topicConfig.chairId,
                    fullName,
                    phone,
                    side,
                    kind,
                    resolvedSubRole,
                    statement
                ) {
                    activeRole = null
                }
            }
        )
    }

    if (showResearcherDialog) {
        com.example.ui.components.ChairResearcherApplicationDialog(
            session = session,
            onDismiss = { showResearcherDialog = false },
            onUploadAttachment = onUploadRequestAttachment,
            onSubmit = onSubmitChairResearcherRequest
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DebateSideSummaryBlock(
    teamTitle: String,
    accentColor: androidx.compose.ui.graphics.Color,
    debaters: List<DebateParticipantRecord>,
    votersCount: Int
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MokText(
                text = teamTitle,
                style = MaterialTheme.typography.titleSmall,
                color = accentColor,
                fontWeight = FontWeight.Normal
            )
            Surface(shape = RoundedCornerShape(50), color = accentColor.copy(alpha = 0.12f)) {
                MokText(
                    text = com.example.util.JalaliCalendar.toPersianDigits("$votersCount رأی ثبت‌شده • ${debaters.size} مناظره‌کننده"),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Normal
                )
            }
        }
        if (debaters.isEmpty()) {
            MokText(
                text = "هنوز سخنران یا محققی در این تیم ثبت نشده است.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                debaters.forEach { d ->
                    val roleText = when (d.debaterSubRole.uppercase()) {
                        "RESEARCHER" -> "محقق"
                        "AMBASSADOR" -> "سفیر"
                        else -> "سخنران"
                    }
                    val statusFa = EventApplicationStatus.fromKey(d.statusKey).labelFa
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accentColor.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
                    ) {
                        MokText(
                            text = "${d.fullName} ($roleText • $statusFa)",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DebateParticipationModal(
    chairId: String,
    role: EventParticipationRole,
    session: PortalAuthSession,
    onDismiss: () -> Unit,
    onSubmit: (fullName: String, phone: String, subRole: String, statement: String) -> Unit
) {
    val isDebater = role == EventParticipationRole.DEBATER_AGREE || role == EventParticipationRole.DEBATER_OPPOSE
    var fullName by remember(session.authenticated, session.displayName) {
        mutableStateOf(
            if (session.authenticated) {
                session.displayName.takeIf { it.isNotBlank() && it != "مهمان MOK" }.orEmpty()
            } else ""
        )
    }
    var phone by remember(session.authenticated, session.phone) {
        mutableStateOf(if (session.authenticated) session.phone else "")
    }
    var debaterSubRole by remember { mutableStateOf("SPEAKER") }
    var statement by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MokText(
                    text = MokEventKey.FREE_THINKING_CHAIRS.titleFa,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                MokText(
                    text = role.actionLabelFa,
                    style = MaterialTheme.typography.labelMedium,
                    color = MokRoyalNavy,
                    fontWeight = FontWeight.Normal
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; errorMsg = null },
                    label = { MokText("نام و نام خانوادگی") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debate_modal_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMsg = null },
                    label = { MokText("شماره تماس") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debate_modal_phone_input")
                )
                if (isDebater) {
                    MokText(
                        text = "نقش خود را در تیم مناظره انتخاب کنید:",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = debaterSubRole == "SPEAKER",
                            onClick = { debaterSubRole = "SPEAKER" },
                            label = { MokText("سخنران") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MokRoyalNavy,
                                selectedLabelColor = WarmWhite
                            ),
                            modifier = Modifier.testTag("debate_subrole_speaker")
                        )
                        FilterChip(
                            selected = debaterSubRole == "RESEARCHER",
                            onClick = { debaterSubRole = "RESEARCHER" },
                            label = { MokText("محقق") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MokRoyalNavy,
                                selectedLabelColor = WarmWhite
                            ),
                            modifier = Modifier.testTag("debate_subrole_researcher")
                        )
                    }
                }
                OutlinedTextField(
                    value = statement,
                    onValueChange = { statement = it },
                    label = { MokText(if (isDebater) "خلاصه استدلال یا سوابق پژوهشی" else "دیدگاه کوتاه شما (اختیاری)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debate_modal_statement_input")
                )
                errorMsg?.let { msg ->
                    MokText(msg, color = ErrorRed, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Normal)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fullName.trim().length < 2) {
                        errorMsg = "نام و نام خانوادگی الزامی است."
                        return@Button
                    }
                    if (phone.trim().length < 8) {
                        errorMsg = "شماره تماس معتبر وارد کنید."
                        return@Button
                    }
                    onSubmit(fullName, phone, if (isDebater) debaterSubRole else "", statement)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MokRoyalNavy, contentColor = WarmWhite),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("debate_modal_submit_btn")
            ) {
                MokText("ثبت درخواست", fontWeight = FontWeight.Normal)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                MokText("انصراف", color = TextSecondary)
            }
        }
    )
}

@Composable
fun OunBaManEventScreen(
    banner: EventBannerConfig?,
    viewpoints: List<OunBaManViewpoint>,
    needs: List<OunBaManNeedItem>,
    applications: List<EventRegistrationApplication>,
    session: PortalAuthSession,
    contactSettings: ContactSettings,
    onSubmitViewpoint: (authorName: String, authorPhone: String, title: String, statement: String, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onSubmitLocalShortcoming: (
        authorName: String,
        authorPhone: String,
        title: String,
        description: String,
        requiredSkills: String,
        isBandRequirement: Boolean,
        onSuccess: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, onDone -> onDone() },
    onAcceptResponsibility: (needId: String, fullName: String, phone: String, skillOrPlan: String, note: String, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onNavigateToBand: () -> Unit,
    onOpenContact: () -> Unit,
    snapshot: OunBaManDashboardSnapshot = OunBaManDashboardSnapshot(),
    isLoading: Boolean = false,
    isSubmitting: Boolean = false,
    errorMessage: String? = null,
    isAdmin: Boolean = false,
    onRefresh: () -> Unit = {},
    onClearError: () -> Unit = {},
    onSubmitComment: ((authorName: String, authorPhone: String, title: String, statement: String, onResult: (Boolean, String) -> Unit) -> Unit)? = null,
    onModerateComment: (commentId: String, action: String, replyText: String) -> Unit = { _, _, _ -> },
    onDeleteComment: (commentId: String) -> Unit = {},
    onSaveOpportunity: (OunBaManNeedItem, onResult: (Boolean, String) -> Unit) -> Unit = { _, cb -> cb(true, "") },
    onPatchNeed: (needId: String, statusKey: String?, totalCapacity: Int?) -> Unit = { _, _, _ -> },
    onDeleteOpportunity: (String) -> Unit = {},
    onSaveVideo: (OunBaManVideoItem, onResult: (Boolean, String) -> Unit) -> Unit = { _, cb -> cb(true, "") },
    onPatchVideo: (videoId: String, statusKey: String?, totalCapacity: Int?) -> Unit = { _, _, _ -> },
    onDeleteVideo: (String) -> Unit = {},
    onSubmitParticipation: ((needId: String, videoId: String, applicantName: String, phone: String, city: String, skillOrPlan: String, message: String, onResult: (Boolean, String) -> Unit) -> Unit)? = null,
    onUpdateParticipation: (participationId: String, statusKey: String, adminNotes: String) -> Unit = { _, _, _ -> },
    onDeleteParticipation: (String) -> Unit = {},
    onSubmitCityNeed: ((firstName: String, lastName: String, phone: String, title: String, description: String, proposedSolution: String, onResult: (Boolean, String) -> Unit) -> Unit)? = null,
    onRefreshCityNeeds: () -> Unit = {},
    onUpdateCityNeed: (needId: String, statusKey: String, adminNotes: String, onResult: (Boolean, String) -> Unit) -> Unit = { _, _, _, cb -> cb(true, "") },
    onUploadMediaBytes: ((folder: String, fileName: String, bytes: ByteArray, mimeType: String, onUploaded: (Result<String>) -> Unit) -> Unit)? = null
) {
    val eventKey = MokEventKey.OUN_BA_MAN
    val accent = accentColorForMokEvent(eventKey)
    val listState = rememberLazyListState()

    var showCityNeedDialog by remember { mutableStateOf(false) }
    var showAdminPanel by remember { mutableStateOf(false) }
    var showQuickAdEditor by remember { mutableStateOf(false) }
    var participationTargetNeed by remember { mutableStateOf<OunBaManNeedItem?>(null) }
    var participationTargetVideo by remember { mutableStateOf<OunBaManVideoItem?>(null) }
    var detailTargetNeed by remember { mutableStateOf<OunBaManNeedItem?>(null) }
    var v2SearchQuery by remember { mutableStateOf("") }
    var v2SelectedCategory by remember { mutableStateOf("ALL") }
    var v2SelectedUrgency by remember { mutableStateOf("ALL") }
    var v2SelectedMediaType by remember { mutableStateOf("ALL") }
    var v2SelectedSort by remember { mutableStateOf("newest") }

    LaunchedEffect(session.token) {
        onRefresh()
    }

    val useSnapshot = snapshot.updatedAtMs > 0L
    val allComments by remember(snapshot.comments, viewpoints, useSnapshot, isAdmin) {
        derivedStateOf {
            val base = if (useSnapshot) snapshot.comments else viewpoints
            if (isAdmin) base else base.filterNot { it.isHidden }
        }
    }
    val visibleNeeds by remember(snapshot.needs, needs, useSnapshot, isAdmin) {
        derivedStateOf {
            val base = if (useSnapshot) snapshot.needs else needs
            if (isAdmin) base else base.filter { it.active && !it.isArchived && it.parsedCampaignStatus != OunBaManCampaignStatus.HIDDEN }
        }
    }
    val v2Categories by remember(visibleNeeds) {
        derivedStateOf { visibleNeeds.mapNotNull { it.category.takeIf(String::isNotBlank) }.distinct() }
    }
    val filteredV2Needs by remember(visibleNeeds, v2SearchQuery, v2SelectedCategory, v2SelectedUrgency, v2SelectedMediaType, v2SelectedSort) {
        derivedStateOf {
            val q = v2SearchQuery.trim().lowercase()
            visibleNeeds.filter { item ->
                val matchesQ = q.isEmpty() ||
                    item.title.lowercase().contains(q) ||
                    item.description.lowercase().contains(q) ||
                    item.promoText.lowercase().contains(q) ||
                    item.city.lowercase().contains(q) ||
                    item.category.lowercase().contains(q)
                val matchesCat = v2SelectedCategory == "ALL" || item.category == v2SelectedCategory
                val matchesUrg = v2SelectedUrgency == "ALL" || item.urgencyLevel.equals(v2SelectedUrgency, ignoreCase = true)
                val matchesMedia = when (v2SelectedMediaType) {
                    "IMAGE" -> item.parsedContentType == com.example.data.model.OunBaManContentType.IMAGE ||
                        item.parsedContentType == com.example.data.model.OunBaManContentType.GALLERY
                    "VIDEO" -> item.parsedContentType == com.example.data.model.OunBaManContentType.VIDEO ||
                        item.videoUrl.isNotBlank()
                    "TEXT" -> item.parsedContentType == com.example.data.model.OunBaManContentType.TEXT &&
                        item.videoUrl.isBlank()
                    else -> true
                }
                matchesQ && matchesCat && matchesUrg && matchesMedia
            }.sortedWith(
                when (v2SelectedSort) {
                    "oldest" -> compareBy { it.publishedAtMs.takeIf { ms -> ms > 0L } ?: it.createdAtMs }
                    "most_viewed" -> compareByDescending<OunBaManNeedItem> { it.viewCount }.thenByDescending { it.createdAtMs }
                    "urgent" -> compareByDescending<OunBaManNeedItem> {
                        when (it.parsedUrgencyLevel) {
                            com.example.data.model.OunBaManUrgencyLevel.URGENT -> 4
                            com.example.data.model.OunBaManUrgencyLevel.HIGH -> 3
                            com.example.data.model.OunBaManUrgencyLevel.NORMAL -> 2
                            com.example.data.model.OunBaManUrgencyLevel.LOW -> 1
                        }
                    }.thenByDescending { it.createdAtMs }
                    else -> compareByDescending { it.publishedAtMs.takeIf { ms -> ms > 0L } ?: it.createdAtMs }
                }
            )
        }
    }
    val visibleVideos by remember(snapshot.videos, isAdmin) {
        derivedStateOf {
            if (isAdmin) snapshot.videos
            else snapshot.videos.filter { it.parsedStatus != OunBaManCampaignStatus.HIDDEN }
        }
    }
    val bandNeedsCount by remember(visibleNeeds) {
        derivedStateOf {
            visibleNeeds.count { it.isBandRequirement && it.parsedCampaignStatus != OunBaManCampaignStatus.HIDDEN }
        }
    }
    val eventApps by remember(applications) {
        derivedStateOf { applications.filter { it.eventKey == eventKey.key } }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("screen_${eventKey.key}"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (banner?.isSectionEnabled("banner") != false) {
            item {
                EventPromoBannerCard(
                    eventKey = eventKey,
                    banner = banner,
                    accentColor = accent,
                    showExactDescription = true
                )
            }
        }

        if (isLoading) {
            item {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .testTag("obm_loading_bar"),
                    color = accent,
                    trackColor = accent.copy(alpha = 0.16f)
                )
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ErrorRed.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("obm_error_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MokText(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRed,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = {
                                    onClearError()
                                    onRefresh()
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = ErrorRed)
                                Spacer(Modifier.width(4.dp))
                                MokText("تلاش مجدد", color = ErrorRed)
                            }
                        }
                    }
                }
            }
        }

        // Slim, compact admin bar (replaces bulky management card)
        if (isAdmin) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("obm_admin_summary_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = DeepGold,
                                modifier = Modifier.size(19.dp)
                            )
                            MokText(
                                text = "مدیریت جامع",
                                style = MaterialTheme.typography.titleSmall,
                                color = MokDeepNavy,
                                fontWeight = FontWeight.Bold,
                                cmsRole = com.example.ui.cms.MokCmsTextRole.TITLE
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { showAdminPanel = true },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("obm_open_admin_panel_btn")
                            ) {
                                MokText(
                                    "ورود به پنل",
                                    color = MokDeepNavy,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    cmsRole = com.example.ui.cms.MokCmsTextRole.BUTTON_LABEL
                                )
                            }
                            IconButton(
                                onClick = { showQuickAdEditor = true },
                                modifier = Modifier.testTag("obm_admin_quick_add_btn")
                            ) {
                                Surface(
                                    shape = androidx.compose.foundation.shape.CircleShape,
                                    color = TraditionalJade,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "ثبت سریع آگهی جدید",
                                            tint = WarmWhite,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Unified On Ba Man V2 Ads & Opportunities Listing
        if (banner?.isSectionEnabled("needs") != false) {
            item {
                com.example.ui.components.OunBaManV2CompactToolbar(
                    searchQuery = v2SearchQuery,
                    onSearchChange = { v2SearchQuery = it },
                    categories = v2Categories,
                    selectedCategory = v2SelectedCategory,
                    onSelectCategory = { v2SelectedCategory = it },
                    selectedUrgency = v2SelectedUrgency,
                    onSelectUrgency = { v2SelectedUrgency = it },
                    selectedMediaType = v2SelectedMediaType,
                    onSelectMediaType = { v2SelectedMediaType = it },
                    selectedSort = v2SelectedSort,
                    onSelectSort = { v2SelectedSort = it },
                    isAdmin = isAdmin,
                    onQuickAddAd = { showQuickAdEditor = true },
                    accent = accent
                )
            }

        if (filteredV2Needs.isEmpty() && visibleVideos.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.dp, GoldHairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("oun_ba_man_needs_empty")
                ) {
                    MokText(
                        text = if (visibleNeeds.isEmpty()) {
                            "در حال حاضر نیازمندی فعالی برای مشارکت منتشر نشده است."
                        } else {
                            "موردی مطابق جستجو یا فیلتر انتخاب‌شده یافت نشد."
                        },
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        } else {
            items(
                items = filteredV2Needs.mapIndexed { idx, item -> idx to item },
                key = { (idx, it) -> "need_v2_${idx}_${it.id}" }
            ) { (_, need) ->
                com.example.ui.components.OunBaManV2NeedCard(
                    item = need,
                    accent = accent,
                    isAdmin = isAdmin,
                    onOpenDetail = { detailTargetNeed = it }
                )
            }
        }

        // Preserve legacy published videos inside the unified feed so zero old content is lost
        if (banner?.isSectionEnabled("videos") != false && visibleVideos.isNotEmpty()) {
            items(items = visibleVideos, key = { "video_${it.id}" }) { video ->
                OunBaManVideoCard(
                    video = video,
                    authToken = session.token,
                    onParticipate = { participationTargetVideo = video }
                )
            }
        }

        if (snapshot.participations.isNotEmpty() && !isAdmin) {
            item {
                com.example.ui.components.OunBaManMyRequestsTrackerCard(
                    requests = snapshot.participations,
                    accent = accent
                )
            }
        }

        }

        // 3. City Music Need Submission Banner
        if (banner?.isSectionEnabled("registration") != false) {
            item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = WarmWhite,
                border = BorderStroke(1.3.dp, TraditionalJade.copy(alpha = 0.55f)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("oun_ba_man_city_need_banner")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                colors = listOf(
                                    TraditionalJade.copy(alpha = 0.08f),
                                    GoldAccent.copy(alpha = 0.06f),
                                    WarmWhite
                                )
                            )
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = TraditionalJade.copy(alpha = 0.14f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddCircleOutline,
                                contentDescription = "ثبت نیازمندی موسیقی شهر",
                                tint = TraditionalJade,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MokText(
                                text = "محل قرار دادن کاستی موسیقی شهر از دید شما",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "اگر کاستی یا نیازی در حوزه موسیقی شهر مشاهده می‌کنید، آن را همراه با پیشنهاد خود برای بررسی مدیریت ثبت نمایید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Button(
                        onClick = { showCityNeedDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TraditionalJade,
                            contentColor = WarmWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("oun_ba_man_submit_need_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        MokText(
                            text = banner?.buttonLabelOr("primary_cta", "ثبت نیازمندی") ?: "ثبت نیازمندی",
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }
        }

        if (banner?.isSectionEnabled("history") != false) {
            eventApplicationsHistoryItems(eventApps)
        }

        // 4. Moved to Bottom: Kermanshah Group Music Requirements & Band Connection (light harmonized card)
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = WarmWhite,
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("oun_ba_man_band_connection_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = GoldAccent.copy(alpha = 0.16f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Groups,
                                contentDescription = "اتصال به گروه‌نوازی",
                                tint = DeepGold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            MokText(
                                text = "نیازمندی‌های گروه‌نوازی شهر کرمانشاه",
                                style = MaterialTheme.typography.titleSmall,
                                color = MokDeepNavy,
                                fontWeight = FontWeight.Bold
                            )
                            MokText(
                                text = com.example.util.JalaliCalendar.toPersianDigits("$bandNeedsCount نیاز فعال مرتبط با گروه‌نوازی در پویش اون با من"),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                cmsEditable = false
                            )
                        }
                    }

                    Button(
                        onClick = onNavigateToBand,
                        colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = WarmWhite),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("oun_ba_man_connect_band_btn")
                    ) {
                        Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        MokText("اتصال به گروه‌نوازی", fontWeight = FontWeight.Normal)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }

    if (showCityNeedDialog) {
        OunBaManCityNeedSubmissionDialog(
            session = session,
            submitting = isSubmitting,
            onDismiss = { showCityNeedDialog = false },
            onSubmit = { firstName, lastName, phone, title, description, proposedSolution, onResult ->
                if (onSubmitCityNeed != null) {
                    onSubmitCityNeed(firstName, lastName, phone, title, description, proposedSolution, onResult)
                } else {
                    onResult(false, "سرویس ثبت نیازمندی در حال دسترس نیست.")
                }
            }
        )
    }

    detailTargetNeed?.let { need ->
        com.example.ui.components.OunBaManNeedDetailDialog(
            need = need,
            accent = accent,
            onDismiss = { detailTargetNeed = null },
            onTakeResponsibility = { target ->
                detailTargetNeed = null
                participationTargetNeed = target
            }
        )
    }

    participationTargetNeed?.let { need ->
        OunBaManParticipationDialog(
            targetTitle = need.title,
            targetSubtitle = if (need.city.isNotBlank()) "شهر: ${need.city}" else "مشارکت در نیاز پویش اون با من",
            session = session,
            submitting = isSubmitting,
            onDismiss = { participationTargetNeed = null },
            onSubmit = { applicantName, phone, city, skillOrPlan, message, onResult ->
                if (onSubmitParticipation != null) {
                    onSubmitParticipation(need.id, "", applicantName, phone, city, skillOrPlan, message, onResult)
                } else {
                    onAcceptResponsibility(need.id, applicantName, phone, skillOrPlan, message) {
                        onResult(true, "ثبت شد.")
                    }
                }
            }
        )
    }

    participationTargetVideo?.let { video ->
        OunBaManParticipationDialog(
            targetTitle = video.title,
            targetSubtitle = if (video.linkedNeedTitle.isNotBlank()) "مرتبط با نیاز: ${video.linkedNeedTitle}" else "مشارکت در ویدیوی پویش اون با من",
            session = session,
            submitting = isSubmitting,
            onDismiss = { participationTargetVideo = null },
            onSubmit = { applicantName, phone, city, skillOrPlan, message, onResult ->
                if (onSubmitParticipation != null) {
                    onSubmitParticipation(video.linkedNeedId, video.id, applicantName, phone, city, skillOrPlan, message, onResult)
                } else if (video.linkedNeedId.isNotBlank()) {
                    onAcceptResponsibility(video.linkedNeedId, applicantName, phone, skillOrPlan, message) {
                        onResult(true, "ثبت شد.")
                    }
                } else {
                    onResult(false, "سرویس مشارکت در حال دسترس نیست.")
                }
            }
        )
    }

    if (showQuickAdEditor && isAdmin) {
        com.example.ui.components.OunBaManAdEditorDialog(
            initial = OunBaManNeedItem(),
            availableNeeds = visibleNeeds,
            onUploadMediaBytes = onUploadMediaBytes,
            onDismiss = { showQuickAdEditor = false },
            onSave = { item, cb ->
                onSaveOpportunity(item) { ok, msg ->
                    if (ok) showQuickAdEditor = false
                    cb(ok, msg)
                }
            }
        )
    }

    if (showAdminPanel && isAdmin) {
        AdminOunBaManManagementDialog(
            needs = visibleNeeds,
            videos = visibleVideos,
            comments = allComments,
            participations = snapshot.participations,
            submittedNeeds = snapshot.submittedNeeds,
            onDismiss = { showAdminPanel = false },
            onSaveNeed = onSaveOpportunity,
            onPatchNeed = onPatchNeed,
            onDeleteNeed = onDeleteOpportunity,
            onSaveVideo = onSaveVideo,
            onPatchVideo = onPatchVideo,
            onDeleteVideo = onDeleteVideo,
            onModerateComment = onModerateComment,
            onDeleteComment = onDeleteComment,
            onUpdateParticipation = onUpdateParticipation,
            onDeleteParticipation = onDeleteParticipation,
            onRefreshCityNeeds = onRefreshCityNeeds,
            onUpdateCityNeed = onUpdateCityNeed,
            onUploadMediaBytes = onUploadMediaBytes
        )
    }
}

