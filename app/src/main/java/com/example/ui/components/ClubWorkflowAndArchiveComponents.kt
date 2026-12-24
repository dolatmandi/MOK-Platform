package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.BargRizanVideoSorter
import com.example.data.model.BargRizanVideoSourceType
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.ClubPerformanceWorkflow
import com.example.data.model.MediaItem
import com.example.data.model.SpaceArchiveComment
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.JalaliCalendar

@Composable
fun ClubNineStageRequestCard(
    request: ClubExecutiveRequest,
    accentColor: Color,
    onOpenPublishedVideo: (String) -> Unit = {}
) {
    val activeStep = request.stageNumber()
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("club_exec_req_${request.id}")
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
                MokText(
                    text = request.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )
                BetmoAccentBadge(
                    text = request.statusTitleFa(),
                    accentColor = when (request.status.uppercase()) {
                        "REJECTED" -> ErrorRed
                        "FILMED_PUBLISHED", "FEEDBACK_OPEN", "APPROVED", "PERFORMED" -> TraditionalJade
                        else -> accentColor
                    }
                )
            }
            if (request.ensembleName.isNotBlank() || request.groupMembersSummary.isNotBlank()) {
                MokText(
                    text = buildString {
                        if (request.ensembleName.isNotBlank()) append("گروه: ${request.ensembleName}")
                        if (request.ensembleName.isNotBlank() && request.groupMembersSummary.isNotBlank()) append(" • ")
                        if (request.groupMembersSummary.isNotBlank()) append("اعضا: ${request.groupMembersSummary}")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor
                )
            }
            MokText(
                text = request.description,
                style = MaterialTheme.typography.bodySmall,
                color = DarkBrown.copy(alpha = 0.85f)
            )
            // Compact 9-stage MOK execution progress view
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("club_request_pipeline_${request.id}"),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MokText(
                    text = "فرآیند ۹ مرحله‌ای اجرا و پشتیبانی MOK",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepGold,
                    fontWeight = FontWeight.Normal
                )
                ClubPerformanceWorkflow.nineStages.forEach { stage ->
                    val completed = activeStep > 0 && activeStep >= stage.stepNumber
                    val isCurrent = activeStep == stage.stepNumber
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = when {
                                request.status.equals("REJECTED", true) -> DarkBrown.copy(alpha = 0.25f)
                                completed -> TraditionalJade
                                else -> DarkBrown.copy(alpha = 0.22f)
                            },
                            modifier = Modifier.size(14.dp)
                        )
                        MokText(
                            text = stage.labelFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCurrent) accentColor else if (completed) DarkBrown else DarkBrown.copy(alpha = 0.52f),
                            fontWeight = if (isCurrent || completed) FontWeight.Normal else FontWeight.Normal
                        )
                    }
                }
            }
            if (request.trainingSupportNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ParchmentCream.copy(alpha = 0.8f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MokText(
                        text = "آموزش و آماده‌سازی MOK: ${request.trainingSupportNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
            if (request.hallAssignment.isNotBlank() || request.scheduledDateTimeText.isNotBlank() || request.equipmentNeeds.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ClassicalNavy.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (request.hallAssignment.isNotBlank()) {
                            MokText("تالار اجرا: ${request.hallAssignment}", style = MaterialTheme.typography.labelSmall, color = ClassicalNavy, fontWeight = FontWeight.Normal)
                        }
                        if (request.scheduledDateTimeText.isNotBlank()) {
                            MokText("زمان اجرا: ${request.scheduledDateTimeText}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                        if (request.equipmentNeeds.isNotBlank()) {
                            MokText("تجهیزات هماهنگ‌شده: ${request.equipmentNeeds}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                }
            }
            if (request.adminNote.isNotBlank()) {
                MokText(
                    text = "پاسخ مدیریت: ${request.adminNote}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TraditionalJade,
                    fontWeight = FontWeight.Normal
                )
            }
            if (request.publishedVideoMediaId.isNotBlank()) {
                OutlinedButton(
                    onClick = { onOpenPublishedVideo(request.publishedVideoMediaId) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                ) {
                    Icon(Icons.Default.PlayCircleOutline, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    MokText("مشاهده فیلم منتشرشده این اجرا در آرشیو کلوب")
                }
            }
        }
    }
}

@Composable
fun ClubTrainingAndLogisticsCards(
    requests: List<ClubExecutiveRequest>,
    accentColor: Color
) {
    val activeTrainingNotes = requests.mapNotNull { r ->
        r.trainingSupportNote.takeIf { it.isNotBlank() }?.let { "${r.title}: $it" }
    }
    val activeHallLogistics = requests.filter {
        it.hallAssignment.isNotBlank() || it.scheduledDateTimeText.isNotBlank() || it.equipmentNeeds.isNotBlank()
    }

    BetmoLuxuryGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("club_training_support_card"),
        borderStroke = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.School, contentDescription = null, tint = TraditionalJade)
                MokText(
                    text = "۷. آموزش و پشتیبانی تیم MOK",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            }
            MokText(
                text = "گروه‌های تشکیل‌شده پس از تأیید درخواست اجرا، از مشاوره تنظیم، تمرین گروهی با مربیان منتخب و آماده‌سازی صحنه‌ای MOK بهره‌مند می‌شوند.",
                style = MaterialTheme.typography.bodySmall,
                color = DarkBrown.copy(alpha = 0.88f)
            )
            if (activeTrainingNotes.isNotEmpty()) {
                activeTrainingNotes.forEach { line ->
                    MokText("• $line", style = MaterialTheme.typography.labelMedium, color = TraditionalJade, fontWeight = FontWeight.Normal)
                }
            }
        }
    }

    BetmoLuxuryGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("club_equipment_hall_card"),
        borderStroke = BorderStroke(1.dp, ClassicalNavy.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Build, contentDescription = null, tint = ClassicalNavy)
                MokText(
                    text = "۸. هماهنگی تالار و تجهیزات",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            }
            MokText(
                text = "تأمین سیستم صوت، تجهیزات صحنه، تخصیص تالار اجرا و زمان‌بندی فیلم‌برداری رسمی اجراها توسط دبیرخانه فنی MOK انجام می‌شود.",
                style = MaterialTheme.typography.bodySmall,
                color = DarkBrown.copy(alpha = 0.88f)
            )
            if (activeHallLogistics.isNotEmpty()) {
                activeHallLogistics.forEach { req ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ParchmentCream.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            MokText(req.title, style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Normal)
                            if (req.hallAssignment.isNotBlank()) MokText("تالار: ${req.hallAssignment}", style = MaterialTheme.typography.bodySmall, color = ClassicalNavy)
                            if (req.scheduledDateTimeText.isNotBlank()) MokText("زمان: ${req.scheduledDateTimeText}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            if (req.equipmentNeeds.isNotBlank()) MokText("تجهیزات: ${req.equipmentNeeds}", style = MaterialTheme.typography.bodySmall, color = DarkBrown.copy(alpha = 0.8f))
                        }
                    }
                }
            }
        }
    }
}

fun LazyListScope.clubVideoArchiveAndCommentsSection(
    clubId: String,
    clubTitle: String,
    archiveVideos: List<MediaItem>,
    comments: List<SpaceArchiveComment>,
    currentUserId: String,
    isAdmin: Boolean,
    accentColor: Color,
    onOpenVideo: (String) -> Unit,
    onAddComment: (mediaId: String, body: String, parentCommentId: String) -> Unit,
    onToggleLikeComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit
) {
    item(key = "club_archive_header_$clubId") {
        BetmoLuxuryGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .testTag("club_archive_videos_section"),
            borderStroke = BorderStroke(1.dp, DeepGold.copy(alpha = 0.35f))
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = DeepGold)
                        MokText(
                            text = "۹ و ۱۰. آرشیو فیلم اجراهای کلوب و نظرات کاربران",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    BetmoAccentBadge(
                        text = JalaliCalendar.toPersianDigits("${archiveVideos.size} ویدئو"),
                        accentColor = DeepGold
                    )
                }
                if (archiveVideos.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ParchmentCream.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("club_archive_empty_state")
                    ) {
                        MokText(
                            text = "هنوز فیلم اجرای تأییدشده‌ای برای «$clubTitle» منتشر نشده است. پس از برگزاری و تدوین اجراهای گروهی کلوب، فیلم‌ها در همین بخش منتشر می‌شوند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown.copy(alpha = 0.85f),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }

    archiveVideos.forEach { video ->
        val videoComments = comments.filter { it.mediaId == video.id }
        val topLevel = videoComments.filter { it.parentCommentId.isBlank() }
        item(key = "club_archive_vid_${video.id}") {
            Box(modifier = Modifier.widthIn(max = 760.dp)) {
                ClubArchiveVideoHeaderCard(
                    video = video,
                    commentsCount = videoComments.size,
                    accentColor = accentColor,
                    onOpenVideo = { onOpenVideo(video.id) }
                )
            }
        }
        topLevel.forEach { comment ->
            item(key = "club_archive_comment_${comment.id}") {
                val isLiked = currentUserId.isNotBlank() && currentUserId in comment.likedByUserIds
                val replies = videoComments.filter { it.parentCommentId == comment.id }
                Box(modifier = Modifier.widthIn(max = 760.dp)) {
                    ClubArchiveSingleCommentRow(
                        videoId = video.id,
                        comment = comment,
                        replies = replies,
                        currentUserId = currentUserId,
                        isLiked = isLiked,
                        isAdmin = isAdmin,
                        accentColor = accentColor,
                        onToggleLikeComment = onToggleLikeComment,
                        onDeleteComment = onDeleteComment,
                        onSubmitReply = { replyBody -> onAddComment(video.id, replyBody, comment.id) }
                    )
                }
            }
        }
        item(key = "club_archive_composer_${video.id}") {
            Box(modifier = Modifier.widthIn(max = 760.dp)) {
                ClubArchiveCommentComposerCard(
                    videoId = video.id,
                    accentColor = accentColor,
                    onSubmit = { body -> onAddComment(video.id, body, "") }
                )
            }
        }
    }
}

@Composable
private fun ClubArchiveVideoHeaderCard(
    video: MediaItem,
    commentsCount: Int,
    accentColor: Color,
    onOpenVideo: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("club_archive_video_card_${video.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                if (video.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = video.thumbnailUrl,
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(145.dp)
                    )
                } else {
                    Image(
                        painter = painterResource(id = clubHeroDrawableForKey(video.genreTag.ifBlank { video.categoryId })),
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(145.dp)
                    )
                }
            }
            MokText(
                text = video.title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            if (video.description.isNotBlank()) {
                MokText(
                    text = video.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBrown.copy(alpha = 0.85f)
                )
            }
            Button(
                onClick = onOpenVideo,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = WarmWhite),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("club_archive_watch_btn_${video.id}")
            ) {
                Icon(Icons.Default.PlayCircleOutline, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                MokText("تماشای فیلم اجرا", fontWeight = FontWeight.Normal)
            }
            MokText(
                text = "نظرات و بازخورد کاربران (${JalaliCalendar.toPersianDigits(commentsCount.toString())})",
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

@Composable
private fun ClubArchiveSingleCommentRow(
    videoId: String,
    comment: SpaceArchiveComment,
    replies: List<SpaceArchiveComment>,
    currentUserId: String,
    isLiked: Boolean,
    isAdmin: Boolean,
    accentColor: Color,
    onToggleLikeComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit,
    onSubmitReply: (String) -> Unit
) {
    var showReplyInput by remember(comment.id) { mutableStateOf(false) }
    var replyDraft by remember(comment.id) { mutableStateOf("") }
    val heartScale = remember(comment.id) { Animatable(1f) }
    var prevLiked by remember(comment.id) { mutableStateOf(isLiked) }
    LaunchedEffect(isLiked) {
        if (isLiked && !prevLiked) {
            heartScale.snapTo(0.72f)
            heartScale.animateTo(1.28f, spring(dampingRatio = 0.40f, stiffness = Spring.StiffnessMedium))
            heartScale.animateTo(1f, spring(dampingRatio = 0.6f))
        }
        prevLiked = isLiked
    }

    val activeHeart = Color(0xFFFF304F)
    val replyCanSend = replyDraft.trim().length >= 2
    val replySendBg by animateColorAsState(
        targetValue = if (replyCanSend) accentColor else accentColor.copy(alpha = 0.16f),
        animationSpec = tween(180),
        label = "archive_reply_send_bg"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CreamBg,
        border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.22f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("archive_comment_card_${comment.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(accentColor.copy(alpha = 0.22f), WarmWhite)))
                            .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        MokText(
                            text = comment.userName.trim().take(1).ifBlank { "ک" },
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column {
                        MokText(
                            text = comment.userName,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        MokText(
                            text = comment.createdAtText,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                if (isAdmin) {
                    TextButton(
                        onClick = { onDeleteComment(comment.id) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        MokText("حذف", color = ErrorRed, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            MokText(
                text = comment.body,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isLiked) activeHeart.copy(alpha = 0.12f) else WarmWhite,
                    border = BorderStroke(0.8.dp, if (isLiked) activeHeart.copy(alpha = 0.45f) else accentColor.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onToggleLikeComment(comment.id) }
                        .testTag("archive_comment_like_${comment.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "پسندیدن نظر",
                            tint = if (isLiked) activeHeart else DarkBrown.copy(alpha = 0.72f),
                            modifier = Modifier
                                .size(16.dp)
                                .graphicsLayer {
                                    scaleX = heartScale.value
                                    scaleY = heartScale.value
                                }
                        )
                        Spacer(Modifier.width(5.dp))
                        MokText(
                            text = JalaliCalendar.toPersianDigits("${comment.likedByUserIds.size}"),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLiked) activeHeart else TextPrimary,
                            fontWeight = if (isLiked) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = WarmWhite,
                    border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { showReplyInput = !showReplyInput }
                        .testTag("archive_comment_reply_${comment.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Reply,
                            contentDescription = "پاسخ",
                            tint = accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        MokText("پاسخ", style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Medium)
                    }
                }
            }
            if (showReplyInput) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = replyDraft,
                        onValueChange = { replyDraft = it },
                        placeholder = { MokText("پاسخ به ${comment.userName}...") },
                        singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = WarmWhite,
                            unfocusedContainerColor = WarmWhite,
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = accentColor.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier.weight(1f).testTag("archive_reply_input_${comment.id}")
                    )
                    Surface(
                        shape = CircleShape,
                        color = replySendBg,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = replyCanSend) {
                                val clean = replyDraft.trim()
                                if (clean.length >= 2) {
                                    onSubmitReply(clean)
                                    replyDraft = ""
                                    showReplyInput = false
                                }
                            }
                            .testTag("archive_reply_submit_${comment.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "ارسال پاسخ",
                                tint = if (replyCanSend) WarmWhite else accentColor.copy(alpha = 0.55f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
            if (replies.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, top = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .heightIn(min = 32.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.42f))
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        replies.forEach { reply ->
                            val replyLiked = currentUserId.isNotBlank() && currentUserId in reply.likedByUserIds
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = WarmWhite,
                                border = BorderStroke(0.7.dp, accentColor.copy(alpha = 0.18f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("archive_reply_card_${reply.id}")
                            ) {
                                Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(ClassicalNavy.copy(alpha = 0.12f))
                                                    .border(0.8.dp, ClassicalNavy.copy(alpha = 0.35f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                MokText(
                                                    text = reply.userName.trim().take(1).ifBlank { "ک" },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ClassicalNavy,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            MokText(
                                                text = "${reply.userName} • ${reply.createdAtText}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ClassicalNavy,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (replyLiked) activeHeart.copy(alpha = 0.12f) else Color.Transparent)
                                                .clickable { onToggleLikeComment(reply.id) }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                                .testTag("archive_comment_like_${reply.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (replyLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                contentDescription = "پسندیدن پاسخ",
                                                tint = if (replyLiked) activeHeart else DarkBrown.copy(alpha = 0.65f),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(3.dp))
                                            MokText(
                                                text = JalaliCalendar.toPersianDigits("${reply.likedByUserIds.size}"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (replyLiked) activeHeart else TextSecondary
                                            )
                                        }
                                    }
                                    MokText(
                                        text = reply.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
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

@Composable
private fun ClubArchiveCommentComposerCard(
    videoId: String,
    accentColor: Color,
    onSubmit: (String) -> Unit
) {
    var commentDraft by remember(videoId) { mutableStateOf("") }
    val canSend = commentDraft.trim().length >= 2
    val sendBg by animateColorAsState(
        targetValue = if (canSend) accentColor else accentColor.copy(alpha = 0.16f),
        animationSpec = tween(180),
        label = "archive_comment_send_bg"
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = commentDraft,
            onValueChange = { commentDraft = it },
            placeholder = { MokText("نظر یا بازخورد خود درباره این اجرا را بنویسید...") },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = WarmWhite,
                unfocusedContainerColor = WarmWhite,
                focusedBorderColor = accentColor,
                unfocusedBorderColor = accentColor.copy(alpha = 0.30f)
            ),
            modifier = Modifier
                .weight(1f)
                .testTag("archive_comment_input_$videoId")
        )
        Surface(
            shape = CircleShape,
            color = sendBg,
            shadowElevation = if (canSend) 3.dp else 0.dp,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .clip(CircleShape)
                .clickable(enabled = canSend) {
                    val clean = commentDraft.trim()
                    if (clean.length >= 2) {
                        onSubmit(clean)
                        commentDraft = ""
                    }
                }
                .testTag("archive_comment_submit_$videoId")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = "ارسال نظر",
                    tint = if (canSend) WarmWhite else accentColor.copy(alpha = 0.55f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun ClubVideoArchiveAndCommentsSection(
    clubId: String,
    clubTitle: String,
    archiveVideos: List<MediaItem>,
    comments: List<SpaceArchiveComment>,
    currentUserId: String,
    isAdmin: Boolean,
    accentColor: Color,
    onOpenVideo: (String) -> Unit,
    onAddComment: (mediaId: String, body: String, parentCommentId: String) -> Unit,
    onToggleLikeComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit,
    isAuthenticated: Boolean = currentUserId.isNotBlank(),
    isProfileComplete: Boolean = currentUserId.isNotBlank(),
    onOpenProfile: () -> Unit = {}
) {
    BetmoLuxuryGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("club_archive_videos_section"),
        borderStroke = BorderStroke(1.dp, DeepGold.copy(alpha = 0.35f))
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = DeepGold)
                    MokText(
                        text = "۹ و ۱۰. آرشیو فیلم اجراهای کلوب و نظرات کاربران",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                }
                BetmoAccentBadge(
                    text = JalaliCalendar.toPersianDigits("${archiveVideos.size} ویدئو"),
                    accentColor = DeepGold
                )
            }

            if (archiveVideos.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ParchmentCream.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("club_archive_empty_state")
                ) {
                    MokText(
                        text = "هنوز فیلم اجرای تأییدشده‌ای برای «$clubTitle» منتشر نشده است. پس از برگزاری و تدوین اجراهای گروهی کلوب، فیلم‌ها در همین بخش منتشر می‌شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.85f),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                archiveVideos.forEach { video ->
                    ClubArchiveVideoCard(
                        clubId = clubId,
                        video = video,
                        videoComments = comments.filter { it.mediaId == video.id },
                        currentUserId = currentUserId,
                        isAdmin = isAdmin,
                        accentColor = accentColor,
                        isAuthenticated = isAuthenticated,
                        isProfileComplete = isProfileComplete,
                        onOpenVideo = { onOpenVideo(video.id) },
                        onOpenProfile = onOpenProfile,
                        onAddComment = { body, parentId -> onAddComment(video.id, body, parentId) },
                        onToggleLikeComment = onToggleLikeComment,
                        onDeleteComment = onDeleteComment
                    )
                }
            }
        }
    }
}

@Composable
private fun ClubArchiveVideoCard(
    clubId: String,
    video: MediaItem,
    videoComments: List<SpaceArchiveComment>,
    currentUserId: String,
    isAdmin: Boolean,
    accentColor: Color,
    isAuthenticated: Boolean,
    isProfileComplete: Boolean,
    onOpenVideo: () -> Unit,
    onOpenProfile: () -> Unit,
    onAddComment: (body: String, parentCommentId: String) -> Unit,
    onToggleLikeComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit
) {
    val context = LocalContext.current
    var commentDraft by remember(video.id) { mutableStateOf("") }
    var replyingTo by remember(video.id) { mutableStateOf<SpaceArchiveComment?>(null) }
    val canComment = isAuthenticated && isProfileComplete

    val topLevel = videoComments.filter { it.parentCommentId.isBlank() }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("club_archive_video_card_${video.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                if (video.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = video.thumbnailUrl,
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(145.dp)
                    )
                } else {
                    Image(
                        painter = painterResource(id = clubHeroDrawableForKey(video.genreTag.ifBlank { video.categoryId })),
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(145.dp)
                    )
                }
            }
            MokText(
                text = video.title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            if (video.description.isNotBlank()) {
                MokText(
                    text = video.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBrown.copy(alpha = 0.85f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onOpenVideo,
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = WarmWhite),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("club_archive_watch_btn_${video.id}")
                ) {
                    Icon(Icons.Default.PlayCircleOutline, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    MokText("تماشای فیلم اجرا", fontWeight = FontWeight.Normal)
                }
                OutlinedButton(
                    onClick = {
                        val link = BargRizanVideoSorter.buildShareUrl(
                            section = if (clubId.isNotBlank()) "clubs" else "barg_rizan",
                            videoType = BargRizanVideoSourceType.MEDIA.apiKey,
                            videoId = video.id
                        )
                        shareMokVideoLink(context, video.title, link)
                    },
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("club_archive_share_btn_${video.id}")
                ) {
                    Icon(Icons.Default.Share, contentDescription = "اشتراک‌گذاری ویدئو", tint = accentColor, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    MokText("اشتراک", color = accentColor, fontWeight = FontWeight.Normal)
                }
            }

            HorizontalDivider(color = DeepGold.copy(alpha = 0.22f))
            MokText(
                text = "نظرات و بازخورد کاربران (${JalaliCalendar.toPersianDigits(videoComments.size.toString())})",
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )

            topLevel.forEach { comment ->
                val isLiked = currentUserId.isNotBlank() && currentUserId in comment.likedByUserIds
                val replies = videoComments.filter { it.parentCommentId == comment.id }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CreamBg,
                    border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("archive_comment_card_${comment.id}")
                ) {
                    val activeHeart = Color(0xFFFF304F)
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(accentColor.copy(alpha = 0.22f), WarmWhite)))
                                        .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MokText(
                                        text = comment.userName.trim().take(1).ifBlank { "ک" },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accentColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column {
                                    MokText(
                                        text = comment.userName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    MokText(
                                        text = comment.createdAtText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            if (isAdmin) {
                                TextButton(
                                    onClick = { onDeleteComment(comment.id) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    MokText("حذف", color = ErrorRed, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        MokText(
                            text = comment.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isLiked) activeHeart.copy(alpha = 0.12f) else WarmWhite,
                                border = BorderStroke(0.8.dp, if (isLiked) activeHeart.copy(alpha = 0.45f) else accentColor.copy(alpha = 0.2f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { onToggleLikeComment(comment.id) }
                                    .testTag("archive_comment_like_${comment.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = "پسندیدن نظر",
                                        tint = if (isLiked) activeHeart else DarkBrown.copy(alpha = 0.72f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    MokText(
                                        text = JalaliCalendar.toPersianDigits("${comment.likedByUserIds.size}"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isLiked) activeHeart else TextPrimary,
                                        fontWeight = if (isLiked) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = WarmWhite,
                                border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.22f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { replyingTo = comment }
                                    .testTag("archive_comment_reply_${comment.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = "پاسخ", tint = accentColor, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    MokText("پاسخ", style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Medium)
                                }
                            }
                        }

                        if (replies.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, top = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .heightIn(min = 30.dp)
                                        .clip(CircleShape)
                                        .background(TraditionalJade.copy(alpha = 0.45f))
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    replies.forEach { reply ->
                                        val replyLiked = currentUserId.isNotBlank() && currentUserId in reply.likedByUserIds
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = WarmWhite,
                                            border = BorderStroke(0.8.dp, DeepGold.copy(alpha = 0.18f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("archive_reply_card_${reply.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(TraditionalJade.copy(alpha = 0.14f))
                                                        .border(0.9.dp, TraditionalJade.copy(alpha = 0.4f), CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    MokText(
                                                        text = reply.userName.trim().take(1).ifBlank { "ک" },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TraditionalJade,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    MokText(
                                                        text = "پاسخ ${reply.userName}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TraditionalJade,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    MokText(reply.body, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                                }
                                                IconButton(
                                                    onClick = { onToggleLikeComment(reply.id) },
                                                    modifier = Modifier.testTag("archive_comment_like_${reply.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = if (replyLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                        contentDescription = "پسندیدن پاسخ",
                                                        tint = if (replyLiked) activeHeart else DarkBrown.copy(alpha = 0.65f),
                                                        modifier = Modifier.size(17.dp)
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
            }

            if (canComment) {
                replyingTo?.let { target ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ParchmentCream,
                        border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Reply,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(15.dp)
                            )
                            MokText(
                                text = "در حال پاسخ به ${target.userName}: ${target.body}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { replyingTo = null }) {
                                Icon(Icons.Default.Close, contentDescription = "لغو پاسخ", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                val canSend = commentDraft.trim().length >= 2
                val sendBg by animateColorAsState(
                    targetValue = if (canSend) accentColor else accentColor.copy(alpha = 0.16f),
                    animationSpec = tween(180),
                    label = "archive_inline_send_bg"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = commentDraft,
                        onValueChange = { commentDraft = it },
                        label = { MokText(if (replyingTo != null) "پاسخ خود را بنویسید..." else "نظر خود درباره اجرا را بنویسید...") },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = WarmWhite,
                            unfocusedContainerColor = WarmWhite,
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = accentColor.copy(alpha = 0.30f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("archive_comment_input_${video.id}")
                    )
                    Surface(
                        shape = CircleShape,
                        color = sendBg,
                        shadowElevation = if (canSend) 3.dp else 0.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = canSend) {
                                if (commentDraft.trim().length >= 2) {
                                    onAddComment(commentDraft, replyingTo?.id.orEmpty())
                                    commentDraft = ""
                                    replyingTo = null
                                }
                            }
                            .testTag("archive_comment_submit_${video.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "ارسال نظر",
                                tint = if (canSend) WarmWhite else accentColor.copy(alpha = 0.55f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ParchmentCream,
                    border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("archive_comment_profile_gate_${video.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MokText(
                            text = BargRizanVideoSorter.COMMENT_PROFILE_INCOMPLETE_MESSAGE,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        Button(
                            onClick = onOpenProfile,
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = WarmWhite),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("archive_comment_complete_profile_btn_${video.id}")
                        ) {
                            MokText("تکمیل پروفایل", fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }
        }
    }
}
