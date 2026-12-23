package com.example.ui.screens

import com.example.ui.cms.MokText

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.AudioModerationAction
import com.example.data.model.AudioParticipantRole
import com.example.data.model.AudioRoomConnectionState
import com.example.data.model.AudioRoomItem
import com.example.data.model.AudioRoomParticipant
import com.example.data.model.PortalAuthSession
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveAudioRoomScreen(
    room: AudioRoomItem,
    portalSession: PortalAuthSession,
    connectionState: AudioRoomConnectionState,
    speakerphoneOn: Boolean,
    serverWarning: String?,
    onDismissWarning: () -> Unit,
    onToggleHandRaise: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleSpeakerphone: () -> Unit,
    onModerateParticipant: (targetUserId: String, action: AudioModerationAction) -> Unit,
    onLeaveRoom: () -> Unit
) {
    val context = LocalContext.current
    var showEndRoomDialog by remember { mutableStateOf(false) }
    var pendingUnmuteAfterPerm by remember { mutableStateOf(false) }
    var permissionDeniedNotice by remember { mutableStateOf(false) }

    val recordAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNotice = false
            if (pendingUnmuteAfterPerm) {
                pendingUnmuteAfterPerm = false
                onToggleMic()
            }
        } else {
            pendingUnmuteAfterPerm = false
            permissionDeniedNotice = true
        }
    }

    BackHandler { onLeaveRoom() }

    val me = room.participants.firstOrNull { it.userId == portalSession.userId }
    val canModerate = portalSession.isAdminSession ||
        room.ownerUserId == portalSession.userId ||
        me?.roomRole == AudioParticipantRole.OWNER ||
        me?.roomRole == AudioParticipantRole.MODERATOR

    val speakers = room.speakers
    val listeners = room.listeners
    val speakQueue = room.speakQueue

    val audioRoomColors = com.example.ui.theme.rememberMokResolvedColors(
        componentId = "screen_live_audio_room",
        sectionId = com.example.ui.theme.MokThemeSections.PERFORMANCES,
        defaultContainerColor = CreamBg,
        defaultBackgroundColor = CreamBg,
        defaultTitleColor = TextPrimary,
        defaultTextColor = TextPrimary
    )
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .testTag("live_audio_room_screen"),
        containerColor = if (audioRoomColors.hasBackgroundOverride || audioRoomColors.hasSurfaceOverride) audioRoomColors.backgroundColor else CreamBg,
        topBar = {
            Surface(
                color = LuxuryBlack,
                border = BorderStroke(1.2.dp, MetallicGoldBrush),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            MokText(
                                text = room.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "${room.sectionType.persianLabel} • ${room.accessLevel.persianLabel} • ${connectionState.persianLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmWhite.copy(alpha = 0.88f)
                            )
                        }
                        IconButton(
                            onClick = onToggleSpeakerphone,
                            modifier = Modifier.testTag("audio_speakerphone_btn")
                        ) {
                            Icon(
                                imageVector = if (speakerphoneOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.Default.VolumeOff,
                                contentDescription = if (speakerphoneOn) "بلندگو روشن" else "بلندگو خاموش",
                                tint = if (speakerphoneOn) GoldLight else WarmWhite.copy(alpha = 0.6f)
                            )
                        }
                        if (canModerate) {
                            OutlinedButton(
                                onClick = { showEndRoomDialog = true },
                                border = BorderStroke(1.dp, Color(0xFFEF5350)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFCDD2)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("audio_end_room_btn")
                            ) {
                                MokText("پایان جلسه", fontWeight = FontWeight.Normal, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    if (!serverWarning.isNullOrBlank()) {
                        Surface(
                            color = Color(0xFF9C2B2E),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("audio_server_warning_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MokText(
                                    text = serverWarning,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onDismissWarning) {
                                    MokText("بستن", color = GoldLight)
                                }
                            }
                        }
                    }

                    if (permissionDeniedNotice) {
                        Surface(
                            color = FestivalAmber.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("audio_mic_permission_denied_banner")
                        ) {
                            MokText(
                                text = "برای ارسال صدا، مجوز دسترسی به میکروفون (RECORD_AUDIO) لازم است.",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmWhite,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = LuxuryBlack,
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (me?.canSpeak == true) {
                        val micLockedByServer = me.isServerMuted
                        Button(
                            onClick = {
                                if (micLockedByServer) return@Button
                                if (!me.isMicOn) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        permissionDeniedNotice = false
                                        onToggleMic()
                                    } else {
                                        pendingUnmuteAfterPerm = true
                                        recordAudioLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                } else {
                                    onToggleMic()
                                }
                            },
                            enabled = !micLockedByServer,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when {
                                    micLockedByServer -> Color.Gray
                                    me.isMicOn -> TraditionalJade
                                    else -> DeepGold
                                },
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("audio_mic_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (me.isMicOn && !micLockedByServer) Icons.Default.Mic else Icons.Default.MicOff,
                                contentDescription = "کنترل میکروفون"
                            )
                            Spacer(Modifier.width(6.dp))
                            MokText(
                                text = when {
                                    micLockedByServer -> "میکروفون توسط مدیر بسته شده"
                                    me.isMicOn -> "میکروفون روشن (بستن)"
                                    else -> "باز کردن میکروفون"
                                },
                                fontWeight = FontWeight.Normal
                            )
                        }
                    } else {
                        val raised = me?.handRaised == true
                        Button(
                            onClick = onToggleHandRaise,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (raised) FestivalAmber else ClassicalNavy,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("audio_hand_raise_btn")
                        ) {
                            Icon(Icons.Default.PanTool, contentDescription = "درخواست صحبت")
                            Spacer(Modifier.width(6.dp))
                            MokText(
                                text = if (raised) "لغو درخواست صحبت" else "بالا بردن دست (درخواست صحبت)",
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }

                    Button(
                        onClick = onLeaveRoom,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFC62828),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("audio_leave_btn")
                    ) {
                        Icon(Icons.Default.CallEnd, contentDescription = "خروج از اتاق")
                        Spacer(Modifier.width(4.dp))
                        MokText("خروج", fontWeight = FontWeight.Normal)
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (canModerate && speakQueue.isNotEmpty()) {
                item {
                    Surface(
                        color = FestivalAmber.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("audio_speak_queue_card")
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MokText(
                                text = "درخواست‌های صحبت (${speakQueue.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            speakQueue.forEach { reqUser ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MokText(
                                        text = reqUser.displayName.ifBlank { reqUser.userId },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(
                                            onClick = { onModerateParticipant(reqUser.userId, AudioModerationAction.APPROVE_SPEAK) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF1B8E3E),
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("audio_approve_speak_${reqUser.userId}")
                                        ) {
                                            Icon(Icons.Default.Check, contentDescription = "تأیید صحبت")
                                            Spacer(Modifier.width(4.dp))
                                            MokText("تأیید")
                                        }
                                        Button(
                                            onClick = { onModerateParticipant(reqUser.userId, AudioModerationAction.DENY_SPEAK) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFFC62828),
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("audio_deny_speak_${reqUser.userId}")
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "رد صحبت")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("audio_speakers_list_header"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = TraditionalJade)
                    MokText(
                        text = "سخنرانان و مجریان (${speakers.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                }
            }

            if (speakers.isEmpty()) {
                item {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                        MokText(
                            text = "سخنران فعالی روی صحنه نیست.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(speakers, key = { "spk_${it.userId}" }) { spk ->
                    ParticipantAudioRow(
                        participant = spk,
                        isSelf = spk.userId == portalSession.userId,
                        canModerate = canModerate,
                        onModerate = { action -> onModerateParticipant(spk.userId, action) },
                        rowTag = "audio_speaker_row_${spk.userId}"
                    )
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("audio_listeners_list_header"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Hearing, contentDescription = null, tint = ClassicalNavy)
                    MokText(
                        text = "شنوندگان (${listeners.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                }
            }

            if (listeners.isEmpty()) {
                item {
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                        MokText(
                            text = "هنوز شنونده دیگری وارد نشده است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(listeners, key = { "lst_${it.userId}" }) { listener ->
                    ParticipantAudioRow(
                        participant = listener,
                        isSelf = listener.userId == portalSession.userId,
                        canModerate = canModerate,
                        onModerate = { action -> onModerateParticipant(listener.userId, action) },
                        rowTag = "audio_listener_row_${listener.userId}"
                    )
                }
            }
        }
    }

    if (showEndRoomDialog) {
        AlertDialog(
            onDismissRequest = { showEndRoomDialog = false },
            containerColor = WarmWhite,
            title = {
                MokText("پایان دادن به اتاق صوتی؟", color = TextPrimary, fontWeight = FontWeight.Normal)
            },
            text = {
                MokText(
                    text = "با پایان جلسه، اتصال تمام شرکت‌کنندگان بسته شده و اتاق «${room.title}» خاتمه می‌یابد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEndRoomDialog = false
                        onModerateParticipant("", AudioModerationAction.END_ROOM)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828), contentColor = Color.White),
                    modifier = Modifier.testTag("audio_end_room_confirm_btn")
                ) {
                    MokText("پایان جلسه")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndRoomDialog = false }) {
                    MokText("انصراف", color = TextPrimary)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ParticipantAudioRow(
    participant: AudioRoomParticipant,
    isSelf: Boolean,
    canModerate: Boolean,
    onModerate: (AudioModerationAction) -> Unit,
    rowTag: String
) {
    val initial = participant.displayName.trim().firstOrNull()?.toString() ?: "M"
    val isLiveSpeaking = participant.canSpeak && participant.isMicOn && !participant.isServerMuted
    val badgeColor = when {
        participant.roomRole == AudioParticipantRole.OWNER || participant.roomRole == AudioParticipantRole.MODERATOR -> GoldAccent
        isLiveSpeaking -> TraditionalJade
        participant.isServerMuted -> Color(0xFFC62828)
        else -> ClassicalNavy
    }

    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(14.dp),
        borderStroke = BorderStroke(
            width = if (isLiveSpeaking) 1.5.dp else 1.dp,
            color = badgeColor.copy(alpha = if (isLiveSpeaking) 0.8f else 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(rowTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = badgeColor.copy(alpha = 0.16f),
                        shape = CircleShape,
                        border = BorderStroke(1.2.dp, badgeColor),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            MokText(
                                text = initial,
                                style = MaterialTheme.typography.titleMedium,
                                color = badgeColor,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                    Column {
                        MokText(
                            text = buildString {
                                append(participant.displayName.ifBlank { participant.userId })
                                if (isSelf) append(" (شما)")
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = buildString {
                                append(participant.roomRole.persianLabel)
                                if (participant.canSpeak) {
                                    append(
                                        when {
                                            participant.isServerMuted -> " • بسته توسط مدیر"
                                            participant.isMicOn -> " • در حال صحبت"
                                            else -> " • میکروفون خاموش"
                                        }
                                    )
                                } else if (participant.handRaised) {
                                    append(" • دست بالا (در صف صحبت)")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepGold
                        )
                    }
                }

                if (participant.canSpeak) {
                    Icon(
                        imageVector = if (isLiveSpeaking) Icons.Default.Mic else Icons.Default.MicOff,
                        contentDescription = if (isLiveSpeaking) "میکروفون روشن" else "میکروفون خاموش",
                        tint = if (isLiveSpeaking) TraditionalJade else Color(0xFFC62828)
                    )
                } else if (participant.handRaised) {
                    Icon(
                        imageVector = Icons.Default.PanTool,
                        contentDescription = "دست بالا",
                        tint = FestivalAmber
                    )
                }
            }

            if (canModerate && !isSelf && participant.roomRole != AudioParticipantRole.OWNER) {
                HorizontalDivider(color = GoldAccent.copy(alpha = 0.25f))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (participant.canSpeak) {
                        OutlinedButton(
                            onClick = {
                                onModerate(
                                    if (participant.isServerMuted) AudioModerationAction.UNMUTE
                                    else AudioModerationAction.MUTE
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("audio_mute_btn_${participant.userId}")
                        ) {
                            MokText(
                                text = if (participant.isServerMuted) "باز کردن میکروفون" else "بستن میکروفون",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                        OutlinedButton(
                            onClick = { onModerate(AudioModerationAction.REVOKE_SPEAK) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("audio_revoke_speak_${participant.userId}")
                        ) {
                            MokText("لغو اجازه صحبت", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    } else {
                        Button(
                            onClick = { onModerate(AudioModerationAction.APPROVE_SPEAK) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B8E3E), contentColor = Color.White),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("audio_promote_speak_${participant.userId}")
                        ) {
                            MokText("اجازه صحبت", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    OutlinedButton(
                        onClick = { onModerate(AudioModerationAction.KICK) },
                        border = BorderStroke(1.dp, Color(0xFFC62828)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("audio_kick_btn_${participant.userId}")
                    ) {
                        Icon(Icons.Default.PersonRemove, contentDescription = "اخراج", tint = Color(0xFFC62828))
                        Spacer(Modifier.width(4.dp))
                        MokText("اخراج", style = MaterialTheme.typography.labelSmall, color = Color(0xFFC62828))
                    }
                }
            }
        }
    }
}
