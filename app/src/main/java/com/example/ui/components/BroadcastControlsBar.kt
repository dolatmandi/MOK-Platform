package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite

/**
 * Bottom broadcast control bar for Live Video/Audio rooms.
 * Enforces 48.dp minimum touch targets on every action button.
 */
@Composable
fun BroadcastControlsBar(
    canPublish: Boolean,
    isVideoRoom: Boolean,
    isMicOn: Boolean,
    isCameraOn: Boolean,
    handRaised: Boolean,
    isServerMuted: Boolean,
    isCameraDisabledByServer: Boolean,
    onToggleMic: () -> Unit,
    onToggleCamera: () -> Unit,
    onSwitchCamera: () -> Unit,
    onToggleSpeakRequest: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MokMidnight.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (canPublish) {
                Surface(
                    shape = CircleShape,
                    color = if (isMicOn && !isServerMuted) TraditionalJade else Color(0xFFB71C1C),
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = onToggleMic,
                        modifier = Modifier.testTag("live_ctrl_mic_btn")
                    ) {
                        Icon(
                            imageVector = if (isMicOn && !isServerMuted) Icons.Default.Mic else Icons.Default.MicOff,
                            contentDescription = if (isMicOn) "قطع میکروفون" else "روشن کردن میکروفون",
                            tint = WarmWhite
                        )
                    }
                }
                if (isVideoRoom) {
                    Surface(
                        shape = CircleShape,
                        color = if (isCameraOn && !isCameraDisabledByServer) TraditionalJade else MokDeepNavy,
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.5f)),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = onToggleCamera,
                            modifier = Modifier.testTag("live_ctrl_camera_btn")
                        ) {
                            Icon(
                                imageVector = if (isCameraOn && !isCameraDisabledByServer) Icons.Default.Videocam else Icons.Default.VideocamOff,
                                contentDescription = if (isCameraOn) "خاموش کردن دوربین" else "روشن کردن دوربین",
                                tint = WarmWhite
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MokDeepNavy,
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.4f)),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = onSwitchCamera,
                            enabled = isCameraOn && !isCameraDisabledByServer,
                            modifier = Modifier.testTag("live_ctrl_switch_cam_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cameraswitch,
                                contentDescription = "تعویض دوربین جلو و عقب",
                                tint = GoldLight
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = if (handRaised) GoldAccent else MokDeepNavy,
                    border = BorderStroke(1.dp, GoldAccent),
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = onToggleSpeakRequest,
                        modifier = Modifier.testTag("live_ctrl_speak_request_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PanTool,
                            contentDescription = if (handRaised) "لغو درخواست صحبت" else "درخواست صحبت",
                            tint = if (handRaised) MokMidnight else GoldLight
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = Color(0xFFD32F2F),
                modifier = Modifier.size(48.dp)
            ) {
                IconButton(
                    onClick = onLeave,
                    modifier = Modifier.testTag("live_ctrl_leave_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "خروج از اتاق زنده",
                        tint = WarmWhite
                    )
                }
            }
        }
    }
}
