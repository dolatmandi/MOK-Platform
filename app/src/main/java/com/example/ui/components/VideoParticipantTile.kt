package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LiveNetworkQuality
import com.example.data.model.LiveRoomParticipant
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite

/**
 * Participant tile for live AUDIO/VIDEO rooms showing speaking halo, role badge,
 * mic/camera state, hand-raise indicator, and network quality dot.
 */
@Composable
fun VideoParticipantTile(
    participant: LiveRoomParticipant,
    isLocal: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        participant.isSpeaking -> TraditionalJade
        participant.handRaised -> GoldAccent
        isLocal -> GoldLight
        else -> GoldAccent.copy(alpha = 0.35f)
    }
    val qualityDotColor = when (participant.networkQuality) {
        LiveNetworkQuality.EXCELLENT -> Color(0xFF4CAF50)
        LiveNetworkQuality.GOOD -> Color(0xFF81C784)
        LiveNetworkQuality.POOR -> Color(0xFFFFB74D)
        LiveNetworkQuality.LOST -> Color(0xFFE57373)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MokMidnight,
        border = BorderStroke(if (participant.isSpeaking) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .testTag("live_participant_tile_${participant.userId}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(MokRoyalNavy, MokDeepNavy)))
                .padding(10.dp)
        ) {
            // Network quality dot
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(qualityDotColor)
            )

            // Role or hand-raise pill
            if (participant.handRaised || participant.roomRole == "OWNER" || participant.roomRole == "MODERATOR") {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (participant.handRaised) GoldAccent else TraditionalJade.copy(alpha = 0.9f),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (participant.handRaised) {
                            Icon(
                                imageVector = Icons.Default.PanTool,
                                contentDescription = "درخواست صحبت",
                                tint = MokMidnight,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        MokText(
                            text = when {
                                participant.handRaised -> "در صف صحبت"
                                participant.roomRole == "OWNER" -> "میزبان"
                                else -> "مدیر"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (participant.handRaised) MokMidnight else WarmWhite
                        )
                    }
                }
            }

            // Center avatar
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(GoldLight.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = participant.displayName,
                    tint = GoldLight,
                    modifier = Modifier.size(28.dp)
                )
            }

            // Bottom name & media badges
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MokText(
                    text = if (isLocal) "${participant.displayName} (شما)" else participant.displayName.ifBlank { "شرکت‌کننده" },
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = if (participant.isMicOn && !participant.isServerMuted) Icons.Default.Mic else Icons.Default.MicOff,
                        contentDescription = if (participant.isMicOn) "میکروفون روشن" else "میکروفون خاموش",
                        tint = if (participant.isMicOn && !participant.isServerMuted) Color(0xFF81C784) else Color(0xFFE57373),
                        modifier = Modifier.size(14.dp)
                    )
                    Icon(
                        imageVector = if (participant.isCameraOn && !participant.isCameraServerDisabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
                        contentDescription = if (participant.isCameraOn) "دوربین روشن" else "دوربین خاموش",
                        tint = if (participant.isCameraOn && !participant.isCameraServerDisabled) Color(0xFF81C784) else GoldLight.copy(alpha = 0.55f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
