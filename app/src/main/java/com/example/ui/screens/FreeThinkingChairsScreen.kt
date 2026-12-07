package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChairRegistration
import com.example.data.model.ContactSettings
import com.example.data.model.FreeThinkingChair
import com.example.data.model.PortalAuthSession
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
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

private data class ChairFormModalState(
    val chairId: String,
    val chairTitle: String,
    val registrationKind: String // ATTENDEE, SPEAKER, TOPIC_PROPOSAL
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
    onOpenContact: () -> Unit = {}
) {
    val activeChairs = remember(chairs) {
        chairs.filter { it.active }.sortedBy { it.sortOrder }
    }
    var modalState by remember { mutableStateOf<ChairFormModalState?>(null) }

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
            .background(CreamBg),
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
                BetmoSectionHeroCard(
                    accentColor = ClassicalNavy,
                    backgroundImageRes = R.drawable.img_hero_music_world
                ) {
                    BetmoAccentBadge(text = "گفتگو و هم‌اندیشی جامعه موسیقی", accentColor = ClassicalNavy)
                    Text(
                        text = "کرسی‌های آزاداندیشی موسیقی کرمانشاه",
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "فضای آزاد گفتگوی هنرمندان، دانش‌آموزان، دانشجویان و دغدغه‌مندان موسیقی استان کرمانشاه برای طرح ایده، سخنرانی یا حضور شنونده.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmWhite.copy(alpha = 0.92f)
                    )
                    Spacer(Modifier.height(4.dp))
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
                        Text("پیشنهاد موضوع جدید برای کرسی", fontWeight = FontWeight.Bold, color = LuxuryBlack)
                    }
                }
            }

            if (activeChairs.isEmpty()) {
                item {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "در حال حاضر نشست فعالی در لیست کرسی‌ها منتشر نشده است.",
                                style = MaterialTheme.typography.titleSmall,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "می‌توانید از دکمه بالا موضوع پیشنهادی خود را ثبت کنید تا توسط تیم مدیریت بررسی و زمان‌بندی شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DeepGold
                            )
                        }
                    }
                }
            } else {
                items(activeChairs, key = { it.id }) { chair ->
                    BetmoLuxuryGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chair_card_${chair.id}"),
                        shape = RoundedCornerShape(18.dp),
                        borderStroke = BorderStroke(1.2.dp, ClassicalNavy.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    Text(
                                        text = chair.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = DarkBrown,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = TraditionalJade.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = chairStatusLabelFa(chair.status),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TraditionalJade,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (chair.topic.isNotBlank()) {
                                Text(
                                    text = "محور گفتگو: ${chair.topic}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DeepGold,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (chair.description.isNotBlank()) {
                                Text(chair.description, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                            }
                            if (chair.dateText.isNotBlank() || chair.timeText.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Schedule, contentDescription = null, tint = FestivalAmber, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = listOf(chair.dateText, chair.timeText).filter { it.isNotBlank() }.joinToString(" • "),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DarkBrown,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            if (chair.location.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = DeepGold, modifier = Modifier.size(16.dp))
                                    Text("مکان: ${chair.location}", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                                }
                            }
                            if (chair.moderatorName.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = ClassicalNavy, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "دبیر کرسی: ${chair.moderatorName} (ظرفیت ${chair.capacity} نفر)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DarkBrown.copy(alpha = 0.85f)
                                    )
                                }
                            }

                            MusicalRhythmDivider(accentColor = ClassicalNavy)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                        .weight(1f)
                                        .testTag("chair_attendee_btn_${chair.id}")
                                ) {
                                    Icon(Icons.Default.EventSeat, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ثبت‌نام حضوری", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                if (chair.allowSpeakerProposal) {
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
                                            .weight(1f)
                                            .heightIn(min = 50.dp)
                                            .testTag("chair_speaker_btn_${chair.id}")
                                    ) {
                                        Icon(Icons.Default.Mic, contentDescription = null, tint = ClassicalNavy, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("درخواست سخنرانی", color = ClassicalNavy, fontWeight = FontWeight.Bold, maxLines = 1)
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
                        .testTag("chairs_my_registrations_card"),
                    shape = RoundedCornerShape(18.dp),
                    borderStroke = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "سوابق ثبت‌نام و پیشنهادهای من (${myRegistrations.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        if (myRegistrations.isEmpty()) {
                            Text(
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
                                            Text(
                                                text = reg.chairTitle.ifBlank { reg.proposedTopic.ifBlank { "درخواست کرسی" } },
                                                style = MaterialTheme.typography.labelLarge,
                                                color = DarkBrown,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = chairRegStatusFa(reg.status),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = when (reg.status.uppercase()) {
                                                    "APPROVED" -> TraditionalJade
                                                    "REJECTED" -> ErrorRed
                                                    else -> DeepGold
                                                },
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = "نوع: ${chairRegKindFa(reg.registrationKind)} • ${reg.fullName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeepGold
                                        )
                                        if (reg.proposedTopic.isNotBlank()) {
                                            Text("موضوع: ${reg.proposedTopic}", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                                        }
                                        if (reg.adminNote.isNotBlank()) {
                                            Text(
                                                text = "پاسخ مدیریت: ${reg.adminNote}",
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
}

@Composable
private fun ChairRegistrationDialog(
    state: ChairFormModalState,
    defaultName: String,
    defaultPhone: String,
    onDismiss: () -> Unit,
    onSubmit: (fullName: String, phone: String, proposedTopic: String, notes: String) -> Unit
) {
    var fullName by remember(state) { mutableStateOf(defaultName) }
    var phone by remember(state) { mutableStateOf(defaultPhone) }
    var proposedTopic by remember(state) { mutableStateOf("") }
    var notes by remember(state) { mutableStateOf("") }
    var errorText by remember(state) { mutableStateOf<String?>(null) }

    val needsTopic = state.registrationKind != "ATTENDEE"
    val titleText = when (state.registrationKind) {
        "SPEAKER" -> "درخواست سخنرانی: ${state.chairTitle}"
        "TOPIC_PROPOSAL" -> "پیشنهاد موضوع کرسی آزاداندیشی"
        else -> "ثبت‌نام حضوری: ${state.chairTitle}"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = {
            Text(titleText, style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; errorText = null },
                    label = { Text("نام و نام خانوادگی") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chair_form_name")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorText = null },
                    label = { Text("شماره تماس (مثال: 09181234567)") },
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
                        label = { Text(if (state.registrationKind == "TOPIC_PROPOSAL") "عنوان موضوع پیشنهادی" else "محور سخنرانی شما") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chair_form_topic")
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("توضیحات تکمیلی (اختیاری)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chair_form_notes")
                )
                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed,
                        fontWeight = FontWeight.SemiBold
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
                Text("ارسال ثبت‌نام", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = DeepGold)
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
    "SPEAKER" -> "درخواست سخنرانی"
    "TOPIC_PROPOSAL" -> "پیشنهاد موضوع"
    else -> "ثبت‌نام حضوری"
}

private fun chairRegStatusFa(raw: String): String = when (raw.uppercase()) {
    "APPROVED" -> "تأیید شده"
    "REJECTED" -> "رد شده"
    else -> "در انتظار بررسی"
}
