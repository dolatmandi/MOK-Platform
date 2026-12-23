package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.data.model.AudioRoomAccessLevel
import com.example.data.model.AudioRoomItem
import com.example.data.model.AudioRoomStatus
import com.example.data.model.PortalAuthSession
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SectionType
import com.example.data.model.UserRole
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveAudioRoomsSection(
    sectionType: SectionType,
    sectionId: String,
    sectionTitle: String,
    portalSession: PortalAuthSession,
    rooms: List<AudioRoomItem>,
    currentSectionStatus: SectionMembershipStatus?,
    legacySectionActive: Boolean = false,
    onRequireAuth: () -> Unit,
    onJoinRoom: (roomId: String) -> Unit,
    onCreateRoom: (
        title: String,
        description: String,
        accessLevel: AudioRoomAccessLevel
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var roomTitle by remember { mutableStateOf("") }
    var roomDescription by remember { mutableStateOf("") }
    var selectedAccess by remember { mutableStateOf(AudioRoomAccessLevel.PUBLIC) }
    var localAccessWarning by remember { mutableStateOf<String?>(null) }

    val sectionRooms = remember(rooms, sectionType, sectionId) {
        rooms.filter {
            it.sectionType == sectionType &&
                (it.sectionId.isBlank() || it.sectionId == sectionId) &&
                it.status == AudioRoomStatus.ACTIVE
        }
    }

    val canCreateRoom = portalSession.authenticated && !portalSession.isRevoked && (
        portalSession.isAdminSession ||
            portalSession.role == UserRole.AMBASSADOR ||
            (portalSession.role == UserRole.ORG_MANAGER &&
                sectionType == SectionType.ORGANIZATION &&
                (portalSession.managedOrganizationId.isBlank() || portalSession.managedOrganizationId == sectionId))
        )

    val isMemberActive = currentSectionStatus == SectionMembershipStatus.ACTIVE ||
        (legacySectionActive && currentSectionStatus != SectionMembershipStatus.SUSPENDED && currentSectionStatus != SectionMembershipStatus.REVOKED)

    BetmoLuxuryGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_audio_rooms_section_${sectionType.wireValue}_$sectionId"),
        cardId = "audio_rooms_strip_card",
        sectionId = com.example.ui.theme.MokThemeSections.PERFORMANCES,
        shape = RoundedCornerShape(18.dp),
        borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, tint = TraditionalJade)
                    Column {
                        MokText(
                            text = "اتاق‌های کنفرانس صوتی زنده",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = "${sectionType.persianLabel} «${sectionTitle.ifBlank { sectionId }}»",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepGold
                        )
                    }
                }
                if (canCreateRoom) {
                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LuxuryBlack,
                            contentColor = GoldLight
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("audio_room_create_btn_${sectionType.wireValue}")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "ایجاد اتاق صوتی")
                        Spacer(Modifier.width(4.dp))
                        MokText("ایجاد اتاق زنده", fontWeight = FontWeight.Normal, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (!localAccessWarning.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("audio_room_access_warning")
                ) {
                    MokText(
                        text = localAccessWarning.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (sectionRooms.isEmpty()) {
                MokText(
                    text = "در حال حاضر جلسه صوتی زنده‌ای در این بخش فعال نیست.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBrown.copy(alpha = 0.8f)
                )
            } else {
                sectionRooms.forEach { room ->
                    val accessBlockedReason = when {
                        !portalSession.authenticated -> null
                        portalSession.isAdminSession -> null
                        room.accessLevel == AudioRoomAccessLevel.ADMINISTRATIVE ->
                            "این اتاق صرفاً برای مدیران مجاز است."
                        room.accessLevel == AudioRoomAccessLevel.PRIVATE && currentSectionStatus == SectionMembershipStatus.SUSPENDED ->
                            "عضویت شما در این بخش موقتاً معلق است و امکان ورود به اتاق خصوصی وجود ندارد."
                        room.accessLevel == AudioRoomAccessLevel.PRIVATE && currentSectionStatus == SectionMembershipStatus.REVOKED ->
                            "عضویت شما در این بخش لغو شده است."
                        room.accessLevel == AudioRoomAccessLevel.PRIVATE && !isMemberActive ->
                            "ورود به اتاق خصوصی نیازمند عضویت فعال و تأییدشده در همین ${sectionType.persianLabel} است."
                        else -> null
                    }
                    val accessColor = when (room.accessLevel) {
                        AudioRoomAccessLevel.PUBLIC -> TraditionalJade
                        AudioRoomAccessLevel.PRIVATE -> ClassicalNavy
                        AudioRoomAccessLevel.ADMINISTRATIVE -> Color(0xFF8C1D24)
                    }

                    Surface(
                        color = WarmWhite,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accessColor.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("audio_room_card_${room.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = accessColor)
                                    MokText(
                                        text = room.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                                Surface(
                                    color = accessColor.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    MokText(
                                        text = room.accessLevel.persianLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accessColor,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            if (room.description.isNotBlank()) {
                                MokText(
                                    text = room.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown.copy(alpha = 0.85f)
                                )
                            }

                            MokText(
                                text = "میزبان: ${room.ownerName.ifBlank { "مدیریت" }} • سخنرانان: ${room.speakersCount} • شنوندگان: ${room.listenersCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold
                            )

                            if (accessBlockedReason != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = FestivalAmber)
                                    MokText(
                                        text = accessBlockedReason,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF7A1C1F)
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    if (!portalSession.authenticated) {
                                        onRequireAuth()
                                    } else if (accessBlockedReason != null) {
                                        localAccessWarning = accessBlockedReason
                                    } else {
                                        localAccessWarning = null
                                        onJoinRoom(room.id)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (accessBlockedReason != null) Color.Gray else TraditionalJade,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("audio_room_join_btn_${room.id}")
                            ) {
                                MokText(
                                    text = if (!portalSession.authenticated) {
                                        "ورود به حساب و پیوستن به اتاق صوتی"
                                    } else if (accessBlockedReason != null) {
                                        "دسترسی محدود به اعضای مجاز"
                                    } else {
                                        "پیوستن به اتاق صوتی زنده"
                                    },
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = WarmWhite,
            modifier = Modifier.testTag("audio_room_create_dialog"),
            title = {
                MokText(
                    text = "راه‌اندازی اتاق صوتی زنده",
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MokText(
                        text = "بخش مرتبط: ${sectionType.persianLabel} «$sectionTitle»",
                        style = MaterialTheme.typography.labelMedium,
                        color = DeepGold
                    )
                    OutlinedTextField(
                        value = roomTitle,
                        onValueChange = { roomTitle = it },
                        label = { MokText("عنوان نشست یا جلسه صوتی") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("audio_room_title_input")
                    )
                    OutlinedTextField(
                        value = roomDescription,
                        onValueChange = { roomDescription = it },
                        label = { MokText("توضیح یا موضوع جلسه (اختیاری)") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("audio_room_desc_input")
                    )
                    MokText(
                        text = "سطح دسترسی اتاق:",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AudioRoomAccessLevel.entries.forEach { level ->
                            FilterChip(
                                selected = selectedAccess == level,
                                onClick = { selectedAccess = level },
                                label = { MokText(level.persianLabel, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("audio_room_access_${level.wireValue}")
                            )
                        }
                    }
                }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (roomTitle.trim().length >= 2) {
                            onCreateRoom(roomTitle.trim(), roomDescription.trim(), selectedAccess)
                            roomTitle = ""
                            roomDescription = ""
                            showCreateDialog = false
                        }
                    },
                    enabled = roomTitle.trim().length >= 2,
                    colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = Color.White),
                    modifier = Modifier.testTag("audio_room_create_confirm_btn")
                ) {
                    MokText("شروع اتاق صوتی", fontWeight = FontWeight.Normal)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    MokText("انصراف", color = TextPrimary)
                }
            }
        )
    }
}
