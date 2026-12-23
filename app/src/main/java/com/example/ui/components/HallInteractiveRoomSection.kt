package com.example.ui.components

import com.example.ui.cms.MokText

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessage
import com.example.data.model.HallAudienceReactionType
import com.example.data.model.HallMediaConfig
import com.example.data.model.HallUploadedVideo
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.Venue
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import java.util.UUID
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

/**
 * Interactive Hall («تالار») section with:
 * 1. Dedicated Live Video Streaming playback (separate from uploaded videos; honest inactive state when not live)
 * 2. Independent Uploaded Video archive & playback
 * 3. Audience interactive reactions including Persian «جیغ، دست و هورا», hearts, likes, share
 * 4. Independent Hall Chat Room (text + voice messages + reactions)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HallInteractiveRoomSection(
    venue: Venue,
    portalSession: PortalAuthSession,
    hallConfig: HallMediaConfig,
    hallMessages: List<ChatMessage>,
    onRequireAuth: () -> Unit,
    onOpenFullHallChat: (String) -> Unit,
    onPostHallMessage: (roomId: String, messageType: String, text: String, attachmentUrl: String, fileName: String, sizeBytes: Long, durationSec: Int) -> Unit,
    onToggleMessageReaction: (roomId: String, messageId: String, emoji: String) -> Unit,
    onRecordAudienceReaction: (HallAudienceReactionType) -> Unit,
    onSaveHallConfig: (HallMediaConfig) -> Unit,
    onUploadMediaBytes: ((folder: String, fileName: String, bytes: ByteArray, mimeType: String, fallbackDataUri: String, onComplete: (String) -> Unit) -> Unit)? = null
) {
    val context = LocalContext.current
    val hallRoomId = remember(venue.id) { SeedData.hallRoomIdForVenue(venue.id) }
    val isManager = portalSession.canAccessManagementChat

    var activeVideoPlayer by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }
    var showLiveConfigDialog by remember { mutableStateOf(false) }
    var showAddVideoDialog by remember { mutableStateOf(false) }
    var commentText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hall_interactive_room_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. LIVE VIDEO STREAMING CARD (Strictly separate from uploaded videos)
        BetmoLuxuryGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hall_live_stream_card"),
            cardId = "hall_interactive_room_card",
            sectionId = com.example.ui.theme.MokThemeSections.PERFORMANCES,
            shape = RoundedCornerShape(18.dp),
            borderStroke = BorderStroke(
                1.2.dp,
                if (hallConfig.liveStreamActive && hallConfig.liveStreamUrl.isNotBlank()) ErrorRed else GoldAccent
            )
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        Icon(
                            imageVector = Icons.Default.LiveTv,
                            contentDescription = "پخش زنده تالار",
                            tint = if (hallConfig.liveStreamActive && hallConfig.liveStreamUrl.isNotBlank()) ErrorRed else DeepGold,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            MokText(
                                text = "پخش زنده ویدئویی تالار",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = if (hallConfig.liveStreamActive && hallConfig.liveStreamUrl.isNotBlank()) {
                                    hallConfig.liveStreamTitle.ifBlank { "پخش زنده ${venue.name}" }
                                } else {
                                    "وضعیت فعلی: غیرفعال"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hallConfig.liveStreamActive && hallConfig.liveStreamUrl.isNotBlank()) ErrorRed else DarkBrown.copy(alpha = 0.72f)
                            )
                        }
                    }
                    if (isManager) {
                        OutlinedButton(
                            onClick = { showLiveConfigDialog = true },
                            border = BorderStroke(1.dp, DeepGold),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("hall_configure_live_btn")
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null, tint = DeepGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            MokText("تنظیم پخش زنده", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                }

                if (hallConfig.liveStreamActive && hallConfig.liveStreamUrl.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LuxuryBlack,
                        border = BorderStroke(1.dp, ErrorRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                MokText(
                                    text = "● در حال پخش زنده",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ErrorRed,
                                    fontWeight = FontWeight.Normal
                                )
                                MokText(
                                    text = hallConfig.liveStreamTitle.ifBlank { venue.name },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = GoldLight,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            Button(
                                onClick = {
                                    activeVideoPlayer = Triple(
                                        hallConfig.liveStreamTitle.ifBlank { "پخش زنده ${venue.name}" },
                                        hallConfig.liveStreamUrl,
                                        true
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = WarmWhite),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("hall_watch_live_btn")
                            ) {
                                Icon(Icons.Default.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("تماشای زنده", fontWeight = FontWeight.Normal)
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CreamBg,
                        border = BorderStroke(0.8.dp, DeepGold.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hall_live_inactive_notice")
                    ) {
                        MokText(
                            text = "پخش زنده در این تالار در حال حاضر فعال نیست. به‌محض شروع اجرا و ثبت نشانی جریان زنده (HLS / HTTPS) توسط مدیریت، دکمه تماشای زنده در همین بخش فعال می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // 2. INDEPENDENT UPLOADED VIDEOS CARD
        BetmoLuxuryGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hall_uploaded_videos_card"),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        Icon(Icons.Default.VideoLibrary, contentDescription = "ویدئوهای بارگذاری‌شده", tint = DeepGold, modifier = Modifier.size(22.dp))
                        MokText(
                            text = "آرشیو ویدئوهای بارگذاری‌شده تالار (${hallConfig.uploadedVideos.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    if (isManager) {
                        OutlinedButton(
                            onClick = { showAddVideoDialog = true },
                            border = BorderStroke(1.dp, DeepGold),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("hall_add_uploaded_video_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = DeepGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            MokText("افزودن ویدئو", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                }

                if (hallConfig.uploadedVideos.isEmpty()) {
                    MokText(
                        text = "هنوز ویدئوی ضبط‌شده‌ای برای این تالار بارگذاری نشده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.78f),
                        modifier = Modifier.testTag("hall_uploaded_videos_empty")
                    )
                } else {
                    hallConfig.uploadedVideos.forEach { video ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = WarmWhite,
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth().testTag("hall_video_item_${video.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        activeVideoPlayer = Triple(video.title, video.videoUrl, false)
                                    },
                                    modifier = Modifier.size(48.dp).testTag("hall_play_video_${video.id}")
                                ) {
                                    Icon(Icons.Default.PlayCircle, contentDescription = "پخش ویدئو", tint = StageBurgundy, modifier = Modifier.size(34.dp))
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    MokText(
                                        text = video.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (video.durationLabel.isNotBlank()) {
                                        MokText(
                                            text = "مدت: ${video.durationLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeepGold
                                        )
                                    }
                                    if (video.uploadedBy.isNotBlank()) {
                                        MokText(
                                            text = "بارگذاری توسط: ${video.uploadedBy}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DarkBrown.copy(alpha = 0.72f)
                                        )
                                    }
                                }
                                if (isManager) {
                                    IconButton(
                                        onClick = {
                                            val updated = hallConfig.copy(
                                                uploadedVideos = hallConfig.uploadedVideos.filterNot { it.id == video.id }
                                            )
                                            onSaveHallConfig(updated)
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف ویدئو", tint = ErrorRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. AUDIENCE REACTIONS (INCLUDING «جیغ، دست و هورا») & INDEPENDENT HALL CHAT
        BetmoLuxuryGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hall_audience_interaction_card"),
            shape = RoundedCornerShape(18.dp),
            borderStroke = BorderStroke(1.2.dp, GoldAccent)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MokText(
                    text = "واکنش زنده مخاطبان و گفتگوی تالار",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HallAudienceReactionType.entries.forEach { reaction ->
                        val count = hallConfig.reactionCounts[reaction.key] ?: 0
                        val isCheer = reaction == HallAudienceReactionType.CHEER_APPLAUSE
                        Surface(
                            onClick = { onRecordAudienceReaction(reaction) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCheer) StageBurgundy else DarkBrown,
                            border = BorderStroke(1.dp, GoldAccent),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("hall_reaction_${reaction.key}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MokText(reaction.badgeSymbol, style = MaterialTheme.typography.bodyMedium)
                                MokText(
                                    text = reaction.titleFa,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldLight,
                                    fontWeight = FontWeight.Normal
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = GoldAccent.copy(alpha = 0.25f)
                                ) {
                                    MokText(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarmWhite,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val shareText = "تالار ${venue.name} در پلتفرم MOK — پخش زنده، آرشیو ویدئو و گفتگوی زنده مخاطبان"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, venue.name)
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری تالار"))
                            }
                        },
                        border = BorderStroke(1.dp, DeepGold),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("hall_share_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = DeepGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        MokText("اشتراک‌گذاری", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                }

                MusicalRhythmDivider(accentColor = StageBurgundy)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MokText(
                        text = "گفتگوی زنده مخاطبان تالار (${hallMessages.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    TextButton(
                        onClick = { onOpenFullHallChat(hallRoomId) },
                        modifier = Modifier.testTag("hall_open_full_chat_btn")
                    ) {
                        Icon(Icons.Default.Forum, contentDescription = null, tint = DeepGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        MokText("اتاق گفتگوی کامل", color = DeepGold, fontWeight = FontWeight.Normal)
                    }
                }

                if (hallMessages.isEmpty()) {
                    MokText(
                        text = "اولین دیدگاه، تشویق یا پیام صوتی خود را برای مخاطبان این تالار ثبت کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.78f)
                    )
                } else {
                    hallMessages.takeLast(5).forEach { msg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WarmWhite,
                            border = BorderStroke(0.8.dp, DeepGold.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    MokText(msg.senderName, style = MaterialTheme.typography.labelMedium, color = DeepGold, fontWeight = FontWeight.Normal)
                                    MokText(msg.createdAtText, style = MaterialTheme.typography.labelSmall, color = DarkBrown.copy(alpha = 0.6f))
                                }
                                if (msg.text.isNotBlank()) {
                                    MokText(msg.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                                if (msg.attachmentUrl.isNotBlank() && msg.messageType.uppercase() in setOf("VOICE", "AUDIO", "AUDIO_LINK")) {
                                    VoiceMessagePlayerRow(
                                        audioUrl = msg.attachmentUrl,
                                        durationSec = msg.durationSec,
                                        title = msg.attachmentName.ifBlank { "پیام صوتی" }
                                    )
                                }
                                MessageReactionsRow(
                                    messageId = msg.id,
                                    reactions = msg.reactions,
                                    currentUserId = portalSession.userId,
                                    onToggleReaction = { emoji ->
                                        onToggleMessageReaction(hallRoomId, msg.id, emoji)
                                    }
                                )
                            }
                        }
                    }
                }

                if (!portalSession.authenticated) {
                    LuxuryGoldButton(
                        onClick = onRequireAuth,
                        darkStyle = true,
                        modifier = Modifier.fillMaxWidth().testTag("hall_chat_login_btn")
                    ) {
                        MokText("برای ارسال دیدگاه و پیام صوتی وارد شوید", fontWeight = FontWeight.Normal)
                    }
                } else {
                    VoiceMessageRecorderBar(
                        onVoiceRecorded = { fileName, bytes, mime, durationSec ->
                            val fallback = "data:$mime;base64," + android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                            val sendFn: (String) -> Unit = { url ->
                                onPostHallMessage(hallRoomId, "VOICE", "پیام صوتی تالار (${durationSec} ثانیه)", url, fileName, bytes.size.toLong(), durationSec)
                            }
                            if (onUploadMediaBytes != null) {
                                onUploadMediaBytes("hall_voice", fileName, bytes, mime, fallback, sendFn)
                            } else {
                                sendFn(fallback)
                            }
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = commentText,
                            onValueChange = { commentText = it },
                            placeholder = { MokText("دیدگاه یا پیام زنده خود را بنویسید...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("hall_live_comment_input")
                        )
                        Button(
                            onClick = {
                                if (commentText.isNotBlank()) {
                                    onPostHallMessage(hallRoomId, "TEXT", commentText.trim(), "", "", 0L, 0)
                                    commentText = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                            modifier = Modifier.height(52.dp).testTag("hall_live_comment_send_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "ارسال دیدگاه")
                        }
                    }
                }
            }
        }
    }

    activeVideoPlayer?.let { (title, url, isLive) ->
        VideoPlayerDialog(
            title = title,
            videoUrl = url,
            isLiveStream = isLive,
            onDismiss = { activeVideoPlayer = null }
        )
    }

    if (showLiveConfigDialog) {
        var streamUrl by remember(hallConfig) { mutableStateOf(hallConfig.liveStreamUrl) }
        var streamTitle by remember(hallConfig) { mutableStateOf(hallConfig.liveStreamTitle.ifBlank { "پخش زنده ${venue.name}" }) }
        var streamActive by remember(hallConfig) { mutableStateOf(hallConfig.liveStreamActive) }
        AlertDialog(
            onDismissRequest = { showLiveConfigDialog = false },
            containerColor = WarmWhite,
            title = { MokText("تنظیم پخش زنده تالار ${venue.name}", color = TextPrimary, fontWeight = FontWeight.Normal) },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = streamTitle,
                        onValueChange = { streamTitle = it },
                        label = { MokText("عنوان پخش زنده") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = streamUrl,
                        onValueChange = { streamUrl = it },
                        label = { MokText("نشانی جریان زنده (HLS .m3u8 یا HTTPS)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MokText("پخش زنده فعال باشد", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = streamActive, onCheckedChange = { streamActive = it })
                    }
                }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveHallConfig(
                            hallConfig.copy(
                                venueId = venue.id,
                                liveStreamUrl = streamUrl.trim(),
                                liveStreamTitle = streamTitle.trim(),
                                liveStreamActive = streamActive && streamUrl.trim().isNotBlank()
                            )
                        )
                        showLiveConfigDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                ) { MokText("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { showLiveConfigDialog = false }) { MokText("انصراف", color = DeepGold) }
            }
        )
    }

    if (showAddVideoDialog) {
        var vTitle by remember { mutableStateOf("") }
        var vUrl by remember { mutableStateOf("") }
        var vDesc by remember { mutableStateOf("") }
        var vDuration by remember { mutableStateOf("") }
        val hallVideoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                vUrl = uri.toString()
                val mime = context.contentResolver.getType(uri).orEmpty().ifBlank { "video/mp4" }
                val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
                if (bytes != null && bytes.isNotEmpty() && bytes.size <= 8_000_000 && onUploadMediaBytes != null) {
                    onUploadMediaBytes("hall_videos", "hall_${System.currentTimeMillis()}.mp4", bytes, mime, uri.toString()) { uploaded ->
                        vUrl = uploaded
                    }
                }
            }
        }
        AlertDialog(
            onDismissRequest = { showAddVideoDialog = false },
            containerColor = WarmWhite,
            title = { MokText("افزودن ویدئوی ضبط‌شده به تالار", color = TextPrimary, fontWeight = FontWeight.Normal) },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = vTitle, onValueChange = { vTitle = it }, label = { MokText("عنوان ویدئو") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = vUrl, onValueChange = { vUrl = it }, label = { MokText("نشانی ویدئو (HTTPS MP4) یا انتخاب از گالری") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(
                        onClick = { hallVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.VideoLibrary, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        MokText("انتخاب ویدئو از دستگاه")
                    }
                    OutlinedTextField(value = vDesc, onValueChange = { vDesc = it }, label = { MokText("توضیح کوتاه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = vDuration, onValueChange = { vDuration = it }, label = { MokText("مدت زمان (مثلاً 05:30)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (vTitle.isNotBlank() && vUrl.isNotBlank()) {
                            val newItem = HallUploadedVideo(
                                id = "hvid_${UUID.randomUUID().toString().take(8)}",
                                title = vTitle.trim(),
                                videoUrl = vUrl.trim(),
                                durationLabel = vDuration.trim().ifBlank { vDesc.trim() },
                                uploadedBy = portalSession.displayName.ifBlank { portalSession.username },
                                uploadedAtMs = System.currentTimeMillis()
                            )
                            onSaveHallConfig(
                                hallConfig.copy(
                                    venueId = venue.id,
                                    uploadedVideos = listOf(newItem) + hallConfig.uploadedVideos
                                )
                            )
                            showAddVideoDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight)
                ) { MokText("ثبت ویدئو") }
            },
            dismissButton = {
                TextButton(onClick = { showAddVideoDialog = false }) { MokText("انصراف", color = DeepGold) }
            }
        )
    }
}
