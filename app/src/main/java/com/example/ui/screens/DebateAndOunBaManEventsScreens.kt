package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.model.OunBaManNeedItem
import com.example.data.model.OunBaManNeedStatus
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
    onSubmitRoleApprovalRequest: (entitlementKey: String, note: String) -> Unit = { _, _ -> }
) {
    val eventKey = MokEventKey.FREE_THINKING_CHAIRS
    val accent = accentColorForMokEvent(eventKey)
    var activeRole by remember { mutableStateOf<EventParticipationRole?>(null) }
    val viewerAccess = remember(session, unifiedMembershipOverview) {
        EventRoleAccessRules.resolve("CHAIR_VOTER", session, unifiedMembershipOverview)
    }
    val ambassadorAccess = remember(session, unifiedMembershipOverview) {
        EventRoleAccessRules.resolve("CHAIR_AMBASSADOR", session, unifiedMembershipOverview)
    }
    val researcherAccess = remember(session, unifiedMembershipOverview) {
        EventRoleAccessRules.resolve("CHAIR_RESEARCHER", session, unifiedMembershipOverview)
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
        item {
            EventPromoBannerCard(
                eventKey = eventKey,
                banner = banner,
                accentColor = accent,
                showExactDescription = true
            )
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
                            Text(
                                text = winnerLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        if (topicConfig.finalResultText.isNotBlank()) {
                            Text(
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
                    Text(
                        text = "نظرسنجی و مشارکت در کرسی آزاداندیشی",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    Text(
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
                            Text(EventParticipationRole.DEBATE_VOTE_AGREE.titleFa, fontWeight = FontWeight.Normal)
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
                            Text(EventParticipationRole.DEBATE_VOTE_DISAGREE.titleFa, fontWeight = FontWeight.Normal)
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
                            Text(
                                text = com.example.util.JalaliCalendar.toPersianDigits("رای موافق: $totalAgreeVotes"),
                                style = MaterialTheme.typography.labelMedium,
                                color = TraditionalJade,
                                fontWeight = FontWeight.Normal
                            )
                            Text(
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
                        Text(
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
                        Text(
                            text = EventParticipationRole.DEBATER_OPPOSE.actionLabelFa,
                            color = StageBurgundy,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }

        // Explicit open vs expert-approval-required role status cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EventRoleAccessCard(
                    roleState = viewerAccess,
                    accentColor = accent,
                    openButtonLabel = "حضور و رأی آزاد (بدون نیاز به ثبت‌نام)",
                    onActionClick = { /* Already open for guests & members */ }
                )
                EventRoleAccessCard(
                    roleState = ambassadorAccess,
                    accentColor = TraditionalJade,
                    requestButtonLabel = "ثبت درخواست سفیر کرسی آزاداندیشی",
                    approvedButtonLabel = "ورود به فعالیت سفیر کرسی",
                    onActionClick = {
                        when {
                            !session.authenticated -> onRequireAuth()
                            ambassadorAccess.allowed -> activeRole = EventParticipationRole.DEBATER_AMBASSADOR
                            else -> onSubmitRoleApprovalRequest("CHAIR_AMBASSADOR", "درخواست نقش سفیر کرسی آزاداندیشی")
                        }
                    }
                )
                EventRoleAccessCard(
                    roleState = researcherAccess,
                    accentColor = MokRoyalNavy,
                    requestButtonLabel = "ثبت درخواست محقق کرسی آزاداندیشی",
                    approvedButtonLabel = "ورود به فعالیت محقق کرسی",
                    onActionClick = {
                        when {
                            !session.authenticated -> onRequireAuth()
                            researcherAccess.allowed -> activeRole = EventParticipationRole.DEBATER_RESEARCHER
                            else -> onSubmitRoleApprovalRequest("CHAIR_RESEARCHER", "درخواست نقش محقق کرسی آزاداندیشی")
                        }
                    }
                )
            }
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
                    Text(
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

        eventApplicationsHistoryItems(debateApps)

        item {
            OutlinedButton(
                onClick = onOpenLegacyChairs,
                border = BorderStroke(1.dp, MokRoyalNavy),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("debate_open_chairs_sessions_btn")
            ) {
                Text("مشاهده بایگانی و فهرست نشست‌های کرسی‌های آزاداندیشی", color = MokRoyalNavy, fontWeight = FontWeight.Normal)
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
            Text(
                text = teamTitle,
                style = MaterialTheme.typography.titleSmall,
                color = accentColor,
                fontWeight = FontWeight.Normal
            )
            Surface(shape = RoundedCornerShape(50), color = accentColor.copy(alpha = 0.12f)) {
                Text(
                    text = com.example.util.JalaliCalendar.toPersianDigits("$votersCount رأی ثبت‌شده • ${debaters.size} مناظره‌کننده"),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Normal
                )
            }
        }
        if (debaters.isEmpty()) {
            Text(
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
                        Text(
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
    var fullName by remember(session) { mutableStateOf(session.displayName) }
    var phone by remember(session) { mutableStateOf(session.phone) }
    var debaterSubRole by remember { mutableStateOf("SPEAKER") }
    var statement by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = MokEventKey.FREE_THINKING_CHAIRS.titleFa,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                Text(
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
                    label = { Text("نام و نام خانوادگی") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debate_modal_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMsg = null },
                    label = { Text("شماره تماس") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debate_modal_phone_input")
                )
                if (isDebater) {
                    Text(
                        text = "نقش خود را در تیم مناظره انتخاب کنید:",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = debaterSubRole == "SPEAKER",
                            onClick = { debaterSubRole = "SPEAKER" },
                            label = { Text("سخنران") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MokRoyalNavy,
                                selectedLabelColor = WarmWhite
                            ),
                            modifier = Modifier.testTag("debate_subrole_speaker")
                        )
                        FilterChip(
                            selected = debaterSubRole == "RESEARCHER",
                            onClick = { debaterSubRole = "RESEARCHER" },
                            label = { Text("محقق") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MokRoyalNavy,
                                selectedLabelColor = WarmWhite
                            ),
                            modifier = Modifier.testTag("debate_subrole_researcher")
                        )
                        FilterChip(
                            selected = debaterSubRole == "AMBASSADOR",
                            onClick = { debaterSubRole = "AMBASSADOR" },
                            label = { Text("سفیر کرسی") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TraditionalJade,
                                selectedLabelColor = WarmWhite
                            ),
                            modifier = Modifier.testTag("debate_subrole_ambassador")
                        )
                    }
                }
                OutlinedTextField(
                    value = statement,
                    onValueChange = { statement = it },
                    label = { Text(if (isDebater) "خلاصه استدلال یا سوابق پژوهشی" else "دیدگاه کوتاه شما (اختیاری)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debate_modal_statement_input")
                )
                errorMsg?.let { msg ->
                    Text(msg, color = ErrorRed, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Normal)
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
                Text("ثبت درخواست", fontWeight = FontWeight.Normal)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف", color = TextSecondary)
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
    onSubmitViewpoint: (authorName: String, authorPhone: String, title: String, statement: String, onSuccess: () -> Unit) -> Unit,
    onSubmitLocalShortcoming: (
        authorName: String,
        authorPhone: String,
        title: String,
        description: String,
        requiredSkills: String,
        isBandRequirement: Boolean,
        onSuccess: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, onDone -> onDone() },
    onAcceptResponsibility: (needId: String, fullName: String, phone: String, skillOrPlan: String, note: String, onSuccess: () -> Unit) -> Unit,
    onNavigateToBand: () -> Unit,
    onOpenContact: () -> Unit
) {
    val eventKey = MokEventKey.OUN_BA_MAN
    val accent = accentColorForMokEvent(eventKey)
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var selectedNeedForResponsibility by remember { mutableStateOf<OunBaManNeedItem?>(null) }
    var showAddViewpointDialog by remember { mutableStateOf(false) }
    var showAddShortcomingDialog by remember { mutableStateOf(false) }

    val bandNeeds by remember(needs) { derivedStateOf { needs.filter { it.isBandRequirement && it.active } } }
    val generalNeeds by remember(needs) { derivedStateOf { needs.filter { it.active } } }
    val eventApps by remember(applications) { derivedStateOf { applications.filter { it.eventKey == eventKey.key } } }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("screen_${eventKey.key}"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            EventPromoBannerCard(
                eventKey = eventKey,
                banner = banner,
                accentColor = accent,
                showExactDescription = true
            )
        }

        // Campaign Entry Icon-Action («ورود به پویش اون با من»)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = WarmWhite,
                border = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("oun_ba_man_entry_action_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "مشارکت فعال در پویش اون با من",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    Button(
                        onClick = {
                            coroutineScope.launch { listState.animateScrollToItem(4) }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = WarmWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("oun_ba_man_enter_campaign_btn")
                    ) {
                        Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("ورود به پویش اون با من", fontWeight = FontWeight.Normal)
                    }
                }
            }
        }

        // Dedicated Band Connection CTA + Kermanshah Band Needs Highlight («اتصال به گروه‌نوازی»)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MokDeepNavy,
                border = BorderStroke(1.4.dp, GoldAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("oun_ba_man_band_connection_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = GoldAccent.copy(alpha = 0.22f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Groups,
                                contentDescription = "اتصال به گروه‌نوازی",
                                tint = GoldLight,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "نیازمندی‌های گروه‌نوازی شهر کرمانشاه",
                                style = MaterialTheme.typography.titleSmall,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal
                            )
                            Text(
                                text = com.example.util.JalaliCalendar.toPersianDigits("${bandNeeds.size} نیاز فعال مرتبط با گروه‌نوازی در پویش اون با من"),
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmWhite.copy(alpha = 0.88f)
                            )
                        }
                    }

                    Button(
                        onClick = onNavigateToBand,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = LuxuryBlack),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("oun_ba_man_connect_band_btn")
                    ) {
                        Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("اتصال به گروه‌نوازی", fontWeight = FontWeight.Normal)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Dedicated Viewpoint Area («محل قرارگیری دیدگاه»)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = WarmWhite,
                border = BorderStroke(1.2.dp, TraditionalJade.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("oun_ba_man_viewpoint_section")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Forum, null, tint = TraditionalJade)
                            Text(
                                text = "دیدگاه‌های مشارکت‌کنندگان",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        OutlinedButton(
                            onClick = { showAddViewpointDialog = true },
                            border = BorderStroke(1.dp, TraditionalJade),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("oun_ba_man_add_viewpoint_btn")
                        ) {
                            Icon(Icons.Default.AddComment, null, tint = TraditionalJade, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ثبت دیدگاه", color = TraditionalJade, fontWeight = FontWeight.Normal)
                        }
                    }

                    if (viewpoints.isEmpty()) {
                        Text(
                            text = "هنوز دیدگاهی ثبت نشده است. اولین دیدگاه درباره نیازهای موسیقی کرمانشاه را بنویسید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    } else {
                        viewpoints.forEach { vp ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CreamBg,
                                border = BorderStroke(1.dp, GoldHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = vp.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                    Text(
                                        text = vp.statement,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "ارسال‌کننده: ${vp.authorName} ${if (vp.createdAtText.isNotBlank()) "• ${vp.createdAtText}" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dedicated user shortcoming submission area («محل قرار دادن کاستی موسیقی شهر از دید شما»)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = WarmWhite,
                border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("oun_ba_man_local_shortcoming_section")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = DeepGold)
                        Text(
                            text = "محل قرار دادن کاستی موسیقی شهر از دید شما",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    Text(
                        text = "اگر کاستی یا نیازی در فضای موسیقی کرمانشاه می‌بینید، اینجا ثبت کنید تا افراد توانمند با دکمه «اون با من» مسئولیت جبران و برطرف‌کردن آن را بپذیرند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Button(
                        onClick = { showAddShortcomingDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MokRoyalNavy,
                            contentColor = WarmWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("oun_ba_man_add_shortcoming_btn")
                    ) {
                        Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("ثبت کاستی موسیقی شهر", fontWeight = FontWeight.Normal)
                    }
                }
            }
        }

        item {
            Text(
                text = "کاستی‌ها و نیازهای موسیقی کرمانشاه",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
        }

        if (generalNeeds.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = WarmWhite,
                    border = BorderStroke(1.dp, GoldHairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("oun_ba_man_needs_empty")
                ) {
                    Text(
                        text = "در حال حاضر موردی ثبت نشده است. می‌توانید کاستی‌ها یا نیازهای موسیقی کرمانشاه را در بخش بالا ثبت کنید.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        items(
            items = generalNeeds,
            key = { it.id }
        ) { need ->
            val status = OunBaManNeedStatus.fromKey(need.statusKey)
            val isTaken = status != OunBaManNeedStatus.OPEN
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = WarmWhite,
                border = BorderStroke(
                    1.2.dp,
                    if (need.isBandRequirement) GoldAccent else TraditionalJade.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("oun_ba_man_need_card_${need.id}")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (need.isBandRequirement) {
                            BetmoAccentBadge(text = "نیازمندی گروه‌نوازی", accentColor = FestivalAmber, lightText = false)
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isTaken) SuccessGreen.copy(alpha = 0.14f) else TraditionalJade.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = status.labelFa,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isTaken) SuccessGreen else TraditionalJade,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }

                    Text(
                        text = need.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    if (need.description.isNotBlank()) {
                        Text(
                            text = need.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                    if (need.requiredSkills.isNotBlank()) {
                        Text(
                            text = "توانمندی مورد نیاز: ${need.requiredSkills}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MokRoyalNavy,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    if (need.participationRequirements.isNotBlank()) {
                        Text(
                            text = "شرایط مشارکت: ${need.participationRequirements}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    if (need.responsibleName.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ParchmentCream,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "مسئول داوطلب: ${need.responsibleName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                    }

                    if (need.adminNotes.isNotBlank()) {
                        Text(
                            text = "پیگیری مدیریت: ${need.adminNotes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepGold
                        )
                    }

                    Button(
                        onClick = { selectedNeedForResponsibility = need },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TraditionalJade,
                            contentColor = WarmWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("oun_ba_man_accept_btn_${need.id}")
                    ) {
                        Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isTaken) "اون با من (اعلام همکاری تکمیلی)" else "اون با من",
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }

        eventApplicationsHistoryItems(eventApps)

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }

    selectedNeedForResponsibility?.let { need ->
        SharedEventRegistrationDialog(
            eventKey = eventKey,
            role = EventParticipationRole.OUN_BA_MAN_COMMITMENT,
            session = session,
            relatedNeedId = need.id,
            relatedNeedTitle = need.title,
            onDismiss = { selectedNeedForResponsibility = null },
            onSubmit = { app ->
                onAcceptResponsibility(
                    need.id,
                    app.applicantName,
                    app.phone,
                    app.instrumentOrSkill,
                    app.notes
                ) {
                    selectedNeedForResponsibility = null
                }
            }
        )
    }

    if (showAddViewpointDialog) {
        var authorName by remember(session) { mutableStateOf(session.displayName) }
        var authorPhone by remember(session) { mutableStateOf(session.phone) }
        var title by remember { mutableStateOf("") }
        var statement by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddViewpointDialog = false },
            containerColor = WarmWhite,
            title = {
                Text(
                    text = "ثبت دیدگاه در «پویش اون با من»",
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = authorName,
                        onValueChange = { authorName = it; errorMsg = null },
                        label = { Text("نام و نام خانوادگی") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("obm_vp_name_input")
                    )
                    OutlinedTextField(
                        value = authorPhone,
                        onValueChange = { authorPhone = it },
                        label = { Text("شماره تماس (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; errorMsg = null },
                        label = { Text("عنوان دیدگاه یا کاستی") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("obm_vp_title_input")
                    )
                    OutlinedTextField(
                        value = statement,
                        onValueChange = { statement = it; errorMsg = null },
                        label = { Text("شرح کامل دیدگاه یا پیشنهاد برای کرمانشاه") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("obm_vp_statement_input")
                    )
                    errorMsg?.let { msg ->
                        Text(msg, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            authorName.trim().length < 2 -> errorMsg = "نام خود را وارد کنید."
                            title.trim().length < 3 -> errorMsg = "عنوان دیدگاه را وارد کنید."
                            statement.trim().length < 5 -> errorMsg = "متن دیدگاه باید حداقل ۵ کاراکتر باشد."
                            else -> onSubmitViewpoint(authorName, authorPhone, title, statement) {
                                showAddViewpointDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("obm_vp_submit_btn")
                ) {
                    Text("ثبت دیدگاه", fontWeight = FontWeight.Normal)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAddViewpointDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("انصراف", color = TextSecondary)
                }
            }
        )
    }

    if (showAddShortcomingDialog) {
        var authorName by remember(session) { mutableStateOf(session.displayName) }
        var authorPhone by remember(session) { mutableStateOf(session.phone) }
        var title by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var requiredSkills by remember { mutableStateOf("") }
        var isBandRequirement by remember { mutableStateOf(false) }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddShortcomingDialog = false },
            containerColor = WarmWhite,
            title = {
                Text(
                    text = "محل قرار دادن کاستی موسیقی شهر از دید شما",
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = authorName,
                        onValueChange = { authorName = it; errorMsg = null },
                        label = { Text("نام و نام خانوادگی") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("obm_shortcoming_name_input")
                    )
                    OutlinedTextField(
                        value = authorPhone,
                        onValueChange = { authorPhone = it },
                        label = { Text("شماره تماس (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("obm_shortcoming_phone_input")
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; errorMsg = null },
                        label = { Text("عنوان کاستی موسیقی شهر") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("obm_shortcoming_title_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it; errorMsg = null },
                        label = { Text("شرح کاستی و پیشنهاد جبران آن") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("obm_shortcoming_desc_input")
                    )
                    OutlinedTextField(
                        value = requiredSkills,
                        onValueChange = { requiredSkills = it },
                        label = { Text("توانمندی یا امکانات مورد نیاز (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("obm_shortcoming_skills_input")
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Checkbox(
                            checked = isBandRequirement,
                            onCheckedChange = { isBandRequirement = it },
                            modifier = Modifier.testTag("obm_shortcoming_band_checkbox")
                        )
                        Text(
                            text = "مرتبط با نیازهای گروه‌نوازی شهر",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                    errorMsg?.let { msg ->
                        Text(msg, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            authorName.trim().length < 2 -> errorMsg = "نام خود را وارد کنید."
                            title.trim().length < 3 -> errorMsg = "عنوان کاستی را وارد کنید."
                            description.trim().length < 5 -> errorMsg = "شرح کاستی باید حداقل ۵ کاراکتر باشد."
                            else -> onSubmitLocalShortcoming(
                                authorName,
                                authorPhone,
                                title,
                                description,
                                requiredSkills,
                                isBandRequirement
                            ) {
                                showAddShortcomingDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MokRoyalNavy, contentColor = WarmWhite),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("obm_shortcoming_submit_btn")
                ) {
                    Text("ثبت کاستی در پویش", fontWeight = FontWeight.Normal)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAddShortcomingDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("انصراف", color = TextSecondary)
                }
            }
        )
    }
}
