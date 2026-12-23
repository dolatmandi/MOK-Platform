package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ChairRegistration
import com.example.data.model.ContactSettings
import com.example.data.model.FreeThinkingChair
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.GlobalAdminAddButton
import com.example.ui.components.GlobalAdminCardActionsRow
import com.example.ui.components.GlobalAdminDeleteConfirmDialog
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.cms.MokCmsVisibilityBox
import com.example.ui.cms.mokCmsText
import com.example.ui.theme.TextPrimary
import kotlin.math.roundToInt

private data class ChairFormModalState(
    val chairId: String,
    val chairTitle: String,
    val registrationKind: String // ATTENDEE, SPEAKER, SUPPORTER, TOPIC_PROPOSAL
)

@Composable
fun FreeThinkingChairsScreen(
    chairs: List<FreeThinkingChair>,
    registrations: List<ChairRegistration>,
    portalSession: PortalAuthSession,
    contactSettings: ContactSettings,
    onSubmitRegistration: (
        chairId: String,
        chairTitle: String,
        fullName: String,
        phone: String,
        registrationKind: String,
        proposedTopic: String,
        notes: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onOpenContact: () -> Unit = {},
    userPollVotes: Map<String, String> = emptyMap(),
    onVoteChair: (chairId: String, voteAgree: Boolean) -> Unit = { _, _ -> },
    organizations: List<OrganizationItem> = emptyList(),
    onUploadSpeakerPhoto: ((fileName: String, bytes: ByteArray, mime: String, fallbackUrl: String, onUploaded: (String) -> Unit) -> Unit)? = null,
    onSaveChair: ((FreeThinkingChair) -> Unit)? = null,
    onDeleteChair: ((String) -> Unit)? = null
) {
    val activeChairs = remember(chairs) {
        chairs.filter { it.active }.sortedBy { it.sortOrder }
    }
    var modalState by remember { mutableStateOf<ChairFormModalState?>(null) }
    var editingChairDialog by remember { mutableStateOf<Pair<Boolean, FreeThinkingChair?>>(false to null) }
    var deletingChairTarget by remember { mutableStateOf<FreeThinkingChair?>(null) }
    val canManageChairs = portalSession.isAdminSession && portalSession.hasPermission("CHAIRS")
    val lockedOrgId = if (portalSession.role.isOrgManager) portalSession.managedOrganizationId else ""

    val myRegistrations = remember(registrations, portalSession.userId, portalSession.phone) {
        if (portalSession.isAdminSession) {
            registrations
        } else {
            val uid = portalSession.userId.trim()
            val phone = portalSession.phone.trim()
            registrations.filter { reg ->
                (uid.isNotBlank() && reg.userId == uid) ||
                    (phone.isNotBlank() && reg.phone.trim() == phone) ||
                    reg.userId == "guest" ||
                    reg.userId == "visitor"
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback()),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("chairs_screen_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                MokCmsVisibilityBox(
                    componentId = "chairs_hero_card",
                    titleFa = "کارت معرفی کرسی‌های آزاداندیشی"
                ) {
                    BetmoSectionHeroCard(
                        accentColor = ClassicalNavy,
                        backgroundImageRes = R.drawable.img_hero_music_world
                    ) {
                        BetmoAccentBadge(
                            text = mokCmsText("chairs.hero.badge", "گفتگو و هم‌اندیشی جامعه موسیقی"),
                            accentColor = ClassicalNavy
                        )
                        MokText(
                            text = mokCmsText("chairs.hero.title", "کرسی‌های آزاداندیشی موسیقی کرمانشاه"),
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldLight,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = mokCmsText(
                                "chairs.hero.desc",
                                "موضوعات هر کرسی توسط تیم مدیریت MOK تعیین و نمایش داده می‌شود. پس از انتشار موضوع، می‌توانید در نظرسنجی شرکت کرده و به‌عنوان شرکت‌کننده (تماشاگر) یا سخنران ثبت‌نام کنید."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmWhite.copy(alpha = 0.92f)
                        )
                        Spacer(Modifier.height(4.dp))
                        MokCmsVisibilityBox(
                            componentId = "chairs_propose_topic_btn",
                            titleFa = "دکمه پیشنهاد موضوع کرسی"
                        ) {
                            LuxuryGoldButton(
                                onClick = {
                                    modalState = ChairFormModalState(
                                        chairId = "",
                                        chairTitle = "پیشنهاد موضوع کرسی جدید",
                                        registrationKind = "TOPIC_PROPOSAL"
                                    )
                                },
                                darkStyle = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chairs_propose_topic_btn")
                            ) {
                                Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = LuxuryBlack)
                                Spacer(Modifier.width(8.dp))
                                MokText(
                                    mokCmsText("chairs.hero.cta_btn", "پیشنهاد موضوع جدید برای کرسی"),
                                    fontWeight = FontWeight.Normal,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            if (canManageChairs && onSaveChair != null) {
                item(key = "chairs_admin_add_banner") {
                    GlobalAdminAddButton(
                        label = "مدیریت سریع کرسی‌های آزاداندیشی",
                        testTagName = "chairs_admin_add_btn",
                        onClick = { editingChairDialog = true to null }
                    )
                }
            }

            if (activeChairs.isEmpty()) {
                item {
                    MokCmsVisibilityBox(
                        componentId = "chairs_empty_state",
                        titleFa = "کارت پیام خالی کرسی‌های آزاداندیشی"
                    ) {
                        BetmoLuxuryGlassCard(
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chairs_empty_state")
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                MokText(
                                    text = mokCmsText(
                                        "chairs.empty.title",
                                        "موضوعات کرسی‌های آزاداندیشی توسط تیم مدیریت MOK تعیین و نمایش داده می‌شوند؛ در حال حاضر موضوعی بارگذاری نشده است."
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                MokText(
                                    text = mokCmsText(
                                        "chairs.empty.desc",
                                        "به‌محض ثبت موضوع از سوی مدیریت MOK، امکان نظرسنجی و ثبت‌نام در این بخش فعال خواهد شد."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DeepGold
                                )
                            }
                        }
                    }
                }
            } else {
                items(activeChairs, key = { it.id }) { chair ->
                    val currentVote = userPollVotes[chair.id]?.uppercase().orEmpty()
                    val totalVotes = chair.agreeCount + chair.disagreeCount
                    val agreePct = if (totalVotes > 0) ((chair.agreeCount * 100f) / totalVotes).roundToInt() else 0
                    val disagreePct = if (totalVotes > 0) 100 - agreePct else 0
                    val canManageThisChair = canManageChairs && (
                        lockedOrgId.isBlank() ||
                            chair.organizationId.equals(lockedOrgId, ignoreCase = true)
                        )

                    BetmoLuxuryGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chair_card_${chair.id}"),
                        shape = RoundedCornerShape(18.dp),
                        borderStroke = BorderStroke(1.2.dp, ClassicalNavy.copy(alpha = 0.35f))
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
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Forum, contentDescription = null, tint = ClassicalNavy)
                                    MokText(
                                        text = chair.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = TraditionalJade.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.5f))
                                ) {
                                    MokText(
                                        text = chairStatusLabelFa(chair.status),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TraditionalJade,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (chair.topic.isNotBlank()) {
                                MokText(
                                    text = "موضوع کرسی: ${chair.topic}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DeepGold,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            if (chair.description.isNotBlank()) {
                                MokText(chair.description, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                            if (chair.dateText.isNotBlank() || chair.timeText.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Schedule, contentDescription = null, tint = FestivalAmber, modifier = Modifier.size(16.dp))
                                    MokText(
                                        text = listOf(chair.dateText, chair.timeText).filter { it.isNotBlank() }.joinToString(" • "),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                            if (chair.location.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = DeepGold, modifier = Modifier.size(16.dp))
                                    MokText("مکان: ${chair.location}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                            }
                            if (chair.moderatorName.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = ClassicalNavy, modifier = Modifier.size(16.dp))
                                    MokText(
                                        text = "دبیر کرسی: ${chair.moderatorName} (ظرفیت ${chair.capacity} نفر)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DarkBrown.copy(alpha = 0.85f)
                                    )
                                }
                            }

                            // Side-by-side speaker banners
                            if (chair.speakers.isNotEmpty()) {
                                MokText(
                                    text = "سخنرانان نشست:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                LazyRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("chair_speakers_row_${chair.id}"),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(chair.speakers, key = { it.id.ifBlank { it.name } }) { speaker ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = WarmWhite,
                                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                                            modifier = Modifier
                                                .width(164.dp)
                                                .testTag("chair_speaker_banner_${speaker.id.ifBlank { speaker.name }}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                if (speaker.photoUrl.isNotBlank()) {
                                                    AsyncImage(
                                                        model = speaker.photoUrl,
                                                        contentDescription = speaker.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(88.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                    )
                                                } else {
                                                    Surface(
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = ClassicalNavy.copy(alpha = 0.12f),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(88.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Default.Person,
                                                                contentDescription = speaker.name,
                                                                tint = ClassicalNavy,
                                                                modifier = Modifier.size(36.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                MokText(
                                                    text = speaker.name,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = TextPrimary,
                                                    fontWeight = FontWeight.Normal,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (speaker.info.isNotBlank()) {
                                                    MokText(
                                                        text = speaker.info,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = DeepGold,
                                                        maxLines = 3,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Poll section: موافقم / مخالفم + chart & percentages
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = WarmWhite,
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chair_poll_section_${chair.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.BarChart, contentDescription = null, tint = ClassicalNavy, modifier = Modifier.size(18.dp))
                                        MokText(
                                            text = "نظرسنجی موضوع کرسی",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Normal
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val isAgreeSelected = currentVote == "AGREE"
                                        val isDisagreeSelected = currentVote == "DISAGREE"
                                        Button(
                                            onClick = { onVoteChair(chair.id, true) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isAgreeSelected) TraditionalJade else TraditionalJade.copy(alpha = 0.14f),
                                                contentColor = if (isAgreeSelected) WarmWhite else TraditionalJade
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("chair_poll_agree_btn_${chair.id}")
                                        ) {
                                            Icon(Icons.Default.ThumbUp, contentDescription = "رای موافق", modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            MokText("رای موافق", fontWeight = FontWeight.Normal)
                                        }
                                        Button(
                                            onClick = { onVoteChair(chair.id, false) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isDisagreeSelected) ErrorRed else ErrorRed.copy(alpha = 0.14f),
                                                contentColor = if (isDisagreeSelected) WarmWhite else ErrorRed
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("chair_poll_disagree_btn_${chair.id}")
                                        ) {
                                            Icon(Icons.Default.ThumbDown, contentDescription = "رای مخالف", modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            MokText("رای مخالف", fontWeight = FontWeight.Normal)
                                        }
                                    }

                                    // Visual percentage chart
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("chair_poll_chart_${chair.id}"),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(14.dp)
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(DarkBrown.copy(alpha = 0.1f))
                                        ) {
                                            if (totalVotes > 0) {
                                                Row(modifier = Modifier.fillMaxSize()) {
                                                    if (chair.agreeCount > 0) {
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(chair.agreeCount.toFloat())
                                                                .fillMaxHeight()
                                                                .background(TraditionalJade)
                                                        )
                                                    }
                                                    if (chair.disagreeCount > 0) {
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(chair.disagreeCount.toFloat())
                                                                .fillMaxHeight()
                                                                .background(ErrorRed)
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
                                                text = "رای موافق: $agreePct٪ (${chair.agreeCount} رأی)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TraditionalJade,
                                                fontWeight = FontWeight.Normal
                                            )
                                            MokText(
                                                text = "رای مخالف: $disagreePct٪ (${chair.disagreeCount} رأی)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ErrorRed,
                                                fontWeight = FontWeight.Normal
                                            )
                                        }
                                    }

                                    // Users who choose مخالفم can register as شرکت‌کننده, موافق, or سخنران
                                    if (currentVote == "DISAGREE") {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = CreamBg,
                                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.45f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("chair_disagree_roles_${chair.id}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                MokText(
                                                    text = "می‌توانید دیدگاه خود را در مناظره مطرح کنید؛ نقش حضور خود را انتخاب و ثبت‌نام کنید:",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = TextPrimary,
                                                    fontWeight = FontWeight.Normal
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            modalState = ChairFormModalState(
                                                                chairId = chair.id,
                                                                chairTitle = chair.title,
                                                                registrationKind = "ATTENDEE"
                                                            )
                                                        },
                                                        border = BorderStroke(1.dp, ClassicalNavy),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("chair_disagree_participant_btn_${chair.id}")
                                                    ) {
                                                        MokText("شرکت‌کننده", color = ClassicalNavy, fontWeight = FontWeight.Normal, maxLines = 1)
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            modalState = ChairFormModalState(
                                                                chairId = chair.id,
                                                                chairTitle = chair.title,
                                                                registrationKind = "SUPPORTER"
                                                            )
                                                        },
                                                        border = BorderStroke(1.dp, TraditionalJade),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("chair_disagree_supporter_btn_${chair.id}")
                                                    ) {
                                                        MokText("موافق", color = TraditionalJade, fontWeight = FontWeight.Normal, maxLines = 1)
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            modalState = ChairFormModalState(
                                                                chairId = chair.id,
                                                                chairTitle = chair.title,
                                                                registrationKind = "SPEAKER"
                                                            )
                                                        },
                                                        border = BorderStroke(1.dp, DeepGold),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("chair_disagree_speaker_btn_${chair.id}")
                                                    ) {
                                                        MokText("سخنران", color = DeepGold, fontWeight = FontWeight.Normal, maxLines = 1)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            MusicalRhythmDivider(accentColor = ClassicalNavy)

                            // Two required registration icons per topic
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LuxuryGoldButton(
                                    onClick = {
                                        modalState = ChairFormModalState(
                                            chairId = chair.id,
                                            chairTitle = chair.title,
                                            registrationKind = "ATTENDEE"
                                        )
                                    },
                                    darkStyle = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("chair_attendee_btn_${chair.id}")
                                ) {
                                    Icon(Icons.Default.EventSeat, contentDescription = null, tint = GoldLight, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    MokText("ثبت‌نام به‌عنوان شرکت‌کننده (تماشاگر)", fontWeight = FontWeight.Normal)
                                }
                                OutlinedButton(
                                    onClick = {
                                        modalState = ChairFormModalState(
                                            chairId = chair.id,
                                            chairTitle = chair.title,
                                            registrationKind = "SPEAKER"
                                        )
                                    },
                                    border = BorderStroke(1.2.dp, ClassicalNavy),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("chair_speaker_btn_${chair.id}")
                                ) {
                                    Icon(Icons.Default.Mic, contentDescription = null, tint = ClassicalNavy, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    MokText("ثبت‌نام به‌عنوان سخنران", color = ClassicalNavy, fontWeight = FontWeight.Normal)
                                }
                            }
                            if (canManageThisChair && onSaveChair != null) {
                                GlobalAdminCardActionsRow(
                                    onEdit = { editingChairDialog = true to chair },
                                    onDelete = onDeleteChair?.let { { deletingChairTarget = chair } },
                                    editTag = "chairs_admin_edit_${chair.id}",
                                    deleteTag = "chairs_admin_delete_${chair.id}"
                                )
                            }
                        }
                    }
                }
            }

            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chairs_my_registrations_card"),
                    shape = RoundedCornerShape(18.dp),
                    borderStroke = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MokText(
                            text = "سوابق ثبت‌نام و پیشنهادهای من (${myRegistrations.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        if (myRegistrations.isEmpty()) {
                            MokText(
                                text = "هنوز ثبت‌نام حضوری، درخواست سخنرانی یا پیشنهاد موضوعی ثبت نکرده‌اید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown.copy(alpha = 0.75f)
                            )
                        } else {
                            myRegistrations.forEach { reg ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = WarmWhite,
                                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("chair_reg_row_${reg.id}")
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            MokText(
                                                text = reg.chairTitle.ifBlank { reg.proposedTopic.ifBlank { "درخواست کرسی" } },
                                                style = MaterialTheme.typography.labelLarge,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Normal,
                                                modifier = Modifier.weight(1f)
                                            )
                                            MokText(
                                                text = chairRegStatusFa(reg.status),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = when (reg.status.uppercase()) {
                                                    "APPROVED" -> TraditionalJade
                                                    "REJECTED" -> ErrorRed
                                                    else -> DeepGold
                                                },
                                                fontWeight = FontWeight.Normal
                                            )
                                        }
                                        MokText(
                                            text = "نوع: ${chairRegKindFa(reg.registrationKind)} • ${reg.fullName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeepGold
                                        )
                                        if (reg.proposedTopic.isNotBlank()) {
                                            MokText("موضوع: ${reg.proposedTopic}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                        }
                                        if (reg.adminNote.isNotBlank()) {
                                            MokText(
                                                text = "پاسخ مدیریت: ${reg.adminNote}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TraditionalJade,
                                                fontWeight = FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom recording & judges notice
            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chairs_bottom_recording_notice"),
                    shape = RoundedCornerShape(16.dp),
                    borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = "ضبط ویدئویی مناظره",
                            tint = ClassicalNavy
                        )
                        MokText(
                            text = "این مناظره با حضور داوران و متخصصان این حوزه ضبط شده و ویدیوی آن برای تماشاچیان بارگذاری خواهد شد.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }

            item {
                BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
            }
        }
    }

    val activeModal = modalState
    if (activeModal != null) {
        ChairRegistrationDialog(
            state = activeModal,
            defaultName = portalSession.displayName.takeIf { portalSession.authenticated }.orEmpty(),
            defaultPhone = portalSession.phone,
            onDismiss = { modalState = null },
            onSubmit = { fullName, phone, topic, notes ->
                onSubmitRegistration(
                    activeModal.chairId,
                    activeModal.chairTitle,
                    fullName,
                    phone,
                    activeModal.registrationKind,
                    topic,
                    notes
                ) {
                    modalState = null
                }
            }
        )
    }

    if (editingChairDialog.first && canManageChairs && onSaveChair != null) {
        FreeThinkingChairEditDialog(
            initial = editingChairDialog.second,
            organizations = organizations,
            lockedOrganizationId = lockedOrgId,
            onUploadSpeakerPhoto = onUploadSpeakerPhoto,
            onDismiss = { editingChairDialog = false to null },
            onSave = { chair ->
                val scopedChair = if (lockedOrgId.isNotBlank()) {
                    chair.copy(organizationId = lockedOrgId)
                } else chair
                onSaveChair(scopedChair)
                editingChairDialog = false to null
            }
        )
    }

    deletingChairTarget?.let { target ->
        if (canManageChairs && onDeleteChair != null) {
            GlobalAdminDeleteConfirmDialog(
                itemTitle = target.title,
                confirmTag = "chairs_admin_confirm_delete_btn",
                onConfirm = {
                    onDeleteChair(target.id)
                    deletingChairTarget = null
                },
                onDismiss = { deletingChairTarget = null }
            )
        }
    }
}

@Composable
private fun ChairRegistrationDialog(
    state: ChairFormModalState,
    defaultName: String,
    defaultPhone: String,
    onDismiss: () -> Unit,
    onSubmit: (fullName: String, phone: String, proposedTopic: String, notes: String) -> Unit
) {
    val sessionProfile = com.example.ui.components.LocalPortalSession.current
    val resolvedName = defaultName.ifBlank { sessionProfile.displayName }
    val resolvedPhone = defaultPhone.ifBlank { sessionProfile.phone }
    var fullName by remember(state, resolvedName) { mutableStateOf(resolvedName) }
    var phone by remember(state, resolvedPhone) { mutableStateOf(resolvedPhone) }
    var proposedTopic by remember(state) { mutableStateOf("") }
    var notes by remember(state) { mutableStateOf("") }
    var errorText by remember(state) { mutableStateOf<String?>(null) }

    val needsTopic = state.registrationKind == "SPEAKER" || state.registrationKind == "TOPIC_PROPOSAL"
    val titleText = when (state.registrationKind) {
        "SPEAKER" -> "ثبت‌نام به‌عنوان سخنران: ${state.chairTitle}"
        "SUPPORTER" -> "ثبت‌نام به‌عنوان موافق: ${state.chairTitle}"
        "TOPIC_PROPOSAL" -> "پیشنهاد موضوع کرسی آزاداندیشی"
        else -> "ثبت‌نام به‌عنوان شرکت‌کننده (تماشاگر): ${state.chairTitle}"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = {
            MokText(titleText, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MokText(
                    text = if (resolvedName.isNotBlank() || resolvedPhone.isNotBlank()) {
                        "اطلاعات تماس شما از پروفایل به‌صورت خودکار جای‌گذاری شد؛ تغییرات این فرم پروفایل اصلی را تغییر نمی‌دهد."
                    } else {
                        "در صورت نبود اطلاعات در پروفایل، فقط مشخصات لازم برای این نشست را وارد کنید."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepGold,
                    fontWeight = FontWeight.Normal
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; errorText = null },
                    label = { MokText("نام و نام خانوادگی") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chair_form_name")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorText = null },
                    label = { MokText("شماره تماس (مثال: 09181234567)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chair_form_phone")
                )
                if (needsTopic) {
                    OutlinedTextField(
                        value = proposedTopic,
                        onValueChange = { proposedTopic = it; errorText = null },
                        label = { MokText(if (state.registrationKind == "TOPIC_PROPOSAL") "عنوان موضوع پیشنهادی" else "محور سخنرانی شما") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chair_form_topic")
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { MokText("توضیحات تکمیلی (اختیاری)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chair_form_notes")
                )
                if (!errorText.isNullOrBlank()) {
                    MokText(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        fullName.trim().length < 2 ->
                            errorText = "نام و نام خانوادگی معتبر وارد کنید."
                        phone.trim().length < 8 ->
                            errorText = "شماره تماس معتبر وارد کنید."
                        needsTopic && proposedTopic.trim().length < 4 ->
                            errorText = "موضوع پیشنهادی باید حداقل ۴ کاراکتر باشد."
                        else -> onSubmit(fullName.trim(), phone.trim(), proposedTopic.trim(), notes.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                modifier = Modifier.testTag("chair_form_submit")
            ) {
                MokText("ارسال ثبت‌نام", fontWeight = FontWeight.Normal)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                MokText("انصراف", color = DeepGold)
            }
        }
    )
}

private fun chairStatusLabelFa(raw: String): String = when (raw.uppercase()) {
    "OPEN" -> "در حال ثبت‌نام"
    "UPCOMING" -> "در پیش رو"
    "COMPLETED" -> "برگزار شده"
    "CANCELLED" -> "لغو شده"
    else -> raw.ifBlank { "فعال" }
}

private fun chairRegKindFa(raw: String): String = when (raw.uppercase()) {
    "SPEAKER" -> "سخنران"
    "SUPPORTER" -> "موافق"
    "TOPIC_PROPOSAL" -> "پیشنهاد موضوع"
    else -> "شرکت‌کننده (تماشاگر)"
}

private fun chairRegStatusFa(raw: String): String = when (raw.uppercase()) {
    "APPROVED" -> "تأیید شده"
    "REJECTED" -> "رد شده"
    else -> "در انتظار بررسی"
}
