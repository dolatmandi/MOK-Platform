package com.example.ui.screens

import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Artist
import com.example.data.model.BargRizanArchiveVideo
import com.example.data.model.BargRizanComment
import com.example.data.model.BargRizanEmoji
import com.example.data.model.BargRizanMonthlyEntry
import com.example.data.model.Campaign
import com.example.data.model.CategoryNode
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.MediaItem
import com.example.data.model.MusicEvent
import com.example.data.model.PortalAuthSession
import com.example.data.model.ProductItem
import com.example.data.model.Store
import com.example.data.model.Venue
import com.example.data.model.Workshop
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoEmptyStateCard
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.GlobalAdminAddButton
import com.example.ui.components.GlobalAdminCardActionsRow
import com.example.ui.components.GlobalAdminDeleteConfirmDialog
import com.example.ui.components.InlineNativeVideoPlayer
import com.example.ui.components.LoopingVideoBackground
import com.example.ui.components.MediaUploadHandler
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.SafeWebView
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.components.VoiceMessagePlayerRow
import com.example.ui.components.isDirectUploadedOrStreamVideoUrl
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar
import com.example.util.UrlUtils

@Composable
fun BargRizanScreen(
    mediaItems: List<MediaItem>,
    categories: List<CategoryNode>,
    contactSettings: ContactSettings,
    isEditor: Boolean,
    onOpenVideo: (String) -> Unit,
    onOpenContact: () -> Unit,
    onOpenAdmin: () -> Unit,
    products: List<ProductItem> = emptyList(),
    onOpenProduct: (String) -> Unit = {},
    monthlyEntries: List<BargRizanMonthlyEntry> = emptyList(),
    comments: List<BargRizanComment> = emptyList(),
    likedEntryIds: Set<String> = emptySet(),
    userReactions: Map<String, Set<String>> = emptyMap(),
    currentUserName: String = "",
    onToggleLike: (String) -> Unit = {},
    onToggleEmoji: (String, BargRizanEmoji) -> Unit = { _, _ -> },
    onAddComment: (entryId: String, body: String) -> Unit = { _, _ -> },
    onSubmitChallenger: (
        performerName: String,
        title: String,
        organizationTitle: String,
        genreOrInstrument: String,
        videoUrl: String,
        note: String
    ) -> Unit = { _, _, _, _, _, _ -> },
    isAuthenticated: Boolean = false,
    onOpenAuth: (Boolean) -> Unit = {},
    onOpenProfile: () -> Unit = {},
    archiveVideos: List<BargRizanArchiveVideo> = emptyList(),
    onOpenInAppUrl: (String, String) -> Unit = { _, _ -> },
    portalSession: PortalAuthSession = PortalAuthSession(),
    onSaveMedia: ((MediaItem) -> Unit)? = null,
    onDeleteMedia: ((String) -> Unit)? = null,
    onUploadMedia: MediaUploadHandler? = null,
    onDeleteUploadedMedia: ((String) -> Unit)? = null
) {
    var activeDirectVideo by remember { mutableStateOf<BargRizanArchiveVideo?>(null) }
    var editingMediaDialog by remember { mutableStateOf<Pair<Boolean, MediaItem?>>(false to null) }
    var deletingMediaTarget by remember { mutableStateOf<MediaItem?>(null) }
    val canManageMedia = portalSession.isAdminSession && portalSession.hasPermission("MEDIA")

    val visibleArchiveVideos = remember(archiveVideos, isEditor) {
        archiveVideos
            .filter { it.published || isEditor }
            .sortedBy { it.sortOrder }
    }
    val approvedMedia = remember(mediaItems, isEditor) {
        mediaItems.filter { it.approved || isEditor }
    }

    LoopingVideoBackground(
        videoResId = R.raw.bg_autumn_forest_mok,
        fallbackImageRes = R.drawable.bg_autumn_forest_mok_poster,
        contentDescription = "پس‌زمینه جنگل پاییزی برگ\u200Cریزان MOK",
        testTagName = "barg_rizan_forest_video_bg",
        videoAlpha = 0.92f,
        scrimBrush = Brush.verticalGradient(
            listOf(
                MokMidnight.copy(alpha = 0.56f),
                MokDeepNavy.copy(alpha = 0.44f),
                MokMidnight.copy(alpha = 0.72f)
            )
        )
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val columns = if (maxWidth >= 720.dp) 3 else 2

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("barg_rizan_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    BetmoSectionHeroCard(
                        accentColor = StageBurgundy,
                        backgroundImageRes = R.drawable.bg_autumn_forest_mok_poster
                    ) {
                        BetmoAccentBadge(text = "آرشیو ویدئویی MOK", accentColor = StageBurgundy)
                        Text(
                            text = "برگ\u200Cریزان",
                            style = MaterialTheme.typography.headlineSmall,
                            color = GoldLight,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("barg_rizan_hero_title")
                        )
                        Text(
                            text = "اجراهای ما در پلتفرم MOK",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmWhite,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("barg_rizan_hero_subtitle")
                        )
                        Text(
                            text = "ویدئوهای برگزیده و آرشیو اجراهای رسمی هنرمندان، گروه‌ها و برنامه‌های جامعه موسیقی کرمانشاه.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmWhite.copy(alpha = 0.88f)
                        )
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MokMidnight.copy(alpha = 0.84f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = GoldLight)
                            Text(
                                text = "ویدئوهای منتخب آرشیو برگ\u200Cریزان",
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldLight,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (canManageMedia && onSaveMedia != null) {
                    item(key = "barg_admin_add_media_banner") {
                        GlobalAdminAddButton(
                            label = "مدیریت سریع آثار و رسانه‌های برگ\u200Cریزان",
                            testTagName = "barg_admin_add_media_btn",
                            onClick = { editingMediaDialog = true to null }
                        )
                    }
                }

                if (visibleArchiveVideos.isEmpty() && approvedMedia.isEmpty()) {
                    item {
                        BetmoEmptyStateCard(
                            title = "هنوز ویدئویی در آرشیو برگ\u200Cریزان منتشر نشده است.",
                            subtitle = "ویدئوهای اجرا پس از بارگذاری و انتشار توسط مدیریت در این بخش نمایش داده می‌شوند.",
                            isEditor = isEditor,
                            onOpenAdmin = onOpenAdmin,
                            onContactSupport = onOpenContact
                        )
                    }
                }

                if (visibleArchiveVideos.isNotEmpty()) {
                    val archiveRows = visibleArchiveVideos.chunked(columns)
                    items(archiveRows.size) { rowIdx ->
                        val rowItems = archiveRows[rowIdx]
                        StaggeredLuxuryReveal(index = rowIdx) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { video ->
                                    ArchiveVideoCard(
                                        video = video,
                                        onClick = {
                                            val url = video.videoUrl.trim()
                                            if (isDirectUploadedOrStreamVideoUrl(url)) {
                                                activeDirectVideo = video
                                            } else if (UrlUtils.isSafeWebUrl(url)) {
                                                onOpenInAppUrl(video.title.ifBlank { "برگ\u200Cریزان" }, url)
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                if (approvedMedia.isNotEmpty()) {
                    val rows = approvedMedia.chunked(columns)
                    items(rows.size) { rowIdx ->
                        val rowItems = rows[rowIdx]
                        StaggeredLuxuryReveal(index = rowIdx) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { media ->
                                    Column(modifier = Modifier.weight(1f)) {
                                        VideoCard(
                                            media = media,
                                            onClick = { onOpenVideo(media.id) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        if (canManageMedia && onSaveMedia != null) {
                                            GlobalAdminCardActionsRow(
                                                onEdit = { editingMediaDialog = true to media },
                                                onDelete = onDeleteMedia?.let { { deletingMediaTarget = media } },
                                                editTag = "barg_admin_edit_media_${media.id}",
                                                deleteTag = "barg_admin_delete_media_${media.id}"
                                            )
                                        }
                                    }
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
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
    }

    activeDirectVideo?.let { playing ->
        Dialog(onDismissRequest = { activeDirectVideo = null }) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = LuxuryBlack,
                border = BorderStroke(1.2.dp, MetallicGoldBrush),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = playing.title.ifBlank { "پخش ویدئوی برگ\u200Cریزان" },
                        style = MaterialTheme.typography.titleSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    InlineNativeVideoPlayer(
                        videoUrl = playing.videoUrl.trim(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    )
                    if (playing.description.isNotBlank()) {
                        Text(
                            text = playing.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmWhite.copy(alpha = 0.88f)
                        )
                    }
                    OutlinedButton(
                        onClick = { activeDirectVideo = null },
                        border = BorderStroke(1.dp, GoldLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("بستن پخش‌کننده", color = GoldLight)
                    }
                }
            }
        }
    }

    if (editingMediaDialog.first && canManageMedia && onSaveMedia != null) {
        MediaEditDialog(
            initial = editingMediaDialog.second,
            onDismiss = { editingMediaDialog = false to null },
            categories = categories,
            onUploadMedia = onUploadMedia,
            onDeleteMedia = onDeleteUploadedMedia,
            onSave = { media ->
                onSaveMedia(media)
                editingMediaDialog = false to null
            }
        )
    }

    deletingMediaTarget?.let { target ->
        if (canManageMedia && onDeleteMedia != null) {
            GlobalAdminDeleteConfirmDialog(
                itemTitle = target.title,
                confirmTag = "barg_admin_confirm_delete_media_btn",
                onConfirm = {
                    onDeleteMedia(target.id)
                    deletingMediaTarget = null
                },
                onDismiss = { deletingMediaTarget = null }
            )
        }
    }
}

@Composable
private fun ArchiveVideoCard(
    video: BargRizanArchiveVideo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BetmoLuxuryGlassCard(
        modifier = modifier.testTag("barg_archive_video_${video.id}"),
        shape = RoundedCornerShape(18.dp),
        borderStroke = BorderStroke(1.dp, DeepGold.copy(alpha = 0.34f)),
        onClick = onClick
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .background(LuxuryBlack),
                contentAlignment = Alignment.Center
            ) {
                if (video.coverUrl.isNotBlank()) {
                    AsyncImage(
                        model = video.coverUrl,
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_venue_hall_stage),
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().alpha(0.55f)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = LuxuryBlack.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, GoldLight)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = "پخش",
                        tint = GoldLight,
                        modifier = Modifier.padding(4.dp).size(34.dp)
                    )
                }
                if (!video.published) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = GoldAccent
                    ) {
                        Text(
                            text = "پیش‌نویس",
                            color = LuxuryBlack,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (video.description.isNotBlank()) {
                    Text(
                        text = video.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoCard(
    media: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BetmoLuxuryGlassCard(
        modifier = modifier.testTag("video_card_${media.id}"),
        shape = RoundedCornerShape(18.dp),
        borderStroke = BorderStroke(1.dp, DeepGold.copy(alpha = 0.28f)),
        onClick = onClick
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .background(LuxuryBlack),
                contentAlignment = Alignment.Center
            ) {
                if (media.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = media.thumbnailUrl,
                        contentDescription = media.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_venue_hall_stage),
                        contentDescription = media.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().alpha(0.55f)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = LuxuryBlack.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, GoldLight)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = "پخش",
                        tint = GoldLight,
                        modifier = Modifier.padding(4.dp).size(34.dp)
                    )
                }
                if (media.duration.isNotBlank()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = LuxuryBlack.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = JalaliCalendar.toPersianDigits(media.duration),
                            color = GoldLight,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = media.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOf(media.instrumentTag, media.genreTag).filter { it.isNotBlank() }.joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = TraditionalJade,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (media.description.isNotBlank()) {
                    Text(
                        text = media.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun VideoPlayerScreen(
    media: MediaItem?,
    contactSettings: ContactSettings,
    onOpenContact: () -> Unit
) {
    val context = LocalContext.current
    if (media == null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("ویدئو یافت نشد.", style = MaterialTheme.typography.titleMedium)
        }
        return
    }

    val isAudio = media.mediaType.equals("AUDIO", ignoreCase = true)
    val isImage = media.mediaType.equals("IMAGE", ignoreCase = true) || media.mediaType.equals("BANNER", ignoreCase = true)
    val rawSource = media.sourceUrl.trim()
    val isAparat = rawSource.contains("aparat.com", ignoreCase = true) || media.embedUrl.contains("aparat.com", ignoreCase = true)
    val isDirectVideo = isDirectUploadedOrStreamVideoUrl(rawSource, media.mediaType)
    val embedUrl = media.embedUrl.ifBlank { UrlUtils.toAparatEmbedUrl(rawSource) }
    val watchUrl = rawSource.ifBlank { embedUrl }
    var embedFailed by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback()),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                BetmoLuxuryGlassCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 840.dp),
                    shape = RoundedCornerShape(20.dp),
                    containerColor = LuxuryBlack,
                    borderStroke = BorderStroke(1.4.dp, MetallicGoldBrush)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isAudio) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Icon(Icons.Default.PlayCircle, contentDescription = "فایل صوتی", tint = GoldLight, modifier = Modifier.size(40.dp))
                                if (watchUrl.isNotBlank()) {
                                    VoiceMessagePlayerRow(
                                        audioUrl = watchUrl,
                                        title = media.title.ifBlank { "پخش فایل صوتی" }
                                    )
                                } else {
                                    Text(
                                        text = "نشانی فایل صوتی پس از بارگذاری رسمی توسط مدیریت فعال می‌شود.",
                                        color = WarmWhite,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        } else if (isImage && watchUrl.isNotBlank()) {
                            AsyncImage(
                                model = watchUrl,
                                contentDescription = media.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (isDirectVideo) {
                            InlineNativeVideoPlayer(
                                videoUrl = watchUrl,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("barg_native_video_player")
                            )
                        } else if (UrlUtils.isSafeWebUrl(embedUrl) && !embedFailed) {
                            SafeWebView(
                                url = embedUrl,
                                onPageError = { embedFailed = true },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    text = "پخش داخلی این ویدئو در دسترس نیست یا توسط آپارات محدود شده است.",
                                    color = WarmWhite,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Button(
                                    onClick = { UrlUtils.openExternalBrowser(context, watchUrl) },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = LuxuryBlack)
                                ) {
                                    Text(stringResource(R.string.btmo_watch_aparat))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(media.title, style = MaterialTheme.typography.headlineSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                    if (media.duration.isNotBlank()) {
                        Text("مدت زمان: ${JalaliCalendar.toPersianDigits(media.duration)}", style = MaterialTheme.typography.labelMedium, color = DeepGold)
                    }
                    if (media.description.isNotBlank()) {
                        Text(media.description, style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
                    }
                    if (isAparat && UrlUtils.isSafeWebUrl(watchUrl)) {
                        OutlinedButton(
                            onClick = { UrlUtils.openExternalBrowser(context, watchUrl) },
                            border = BorderStroke(1.dp, DeepGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("watch_on_aparat_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = DeepGold)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.btmo_watch_aparat), color = DarkBrown)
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

@Composable
fun GlobalSearchScreen(
    categories: List<CategoryNode>,
    artists: List<Artist>,
    events: List<MusicEvent>,
    workshops: List<Workshop>,
    mediaItems: List<MediaItem>,
    stores: List<Store>,
    venues: List<Venue>,
    campaigns: List<Campaign>,
    pages: List<CmsPage>,
    onOpenArtist: (String) -> Unit,
    onOpenCategory: (CategoryNode) -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenStore: (String) -> Unit,
    onOpenVenue: (String) -> Unit,
    onOpenCampaign: (String) -> Unit,
    onOpenPrograms: () -> Unit,
    products: List<ProductItem> = emptyList(),
    onOpenProduct: (String) -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    val q = query.trim()

    val matchedCategories = if (q.isBlank()) emptyList() else categories.filter { it.title.contains(q, true) || it.description.contains(q, true) }
    val matchedArtists = if (q.isBlank()) emptyList() else artists.filter { it.name.contains(q, true) || it.instrument.contains(q, true) }
    val matchedEvents = if (q.isBlank()) emptyList() else events.filter { it.title.contains(q, true) || it.description.contains(q, true) }
    val matchedWorkshops = if (q.isBlank()) emptyList() else workshops.filter { it.title.contains(q, true) || it.instructor.contains(q, true) }
    val matchedMedia = if (q.isBlank()) emptyList() else mediaItems.filter { it.approved && (it.title.contains(q, true) || it.description.contains(q, true)) }
    val matchedStores = if (q.isBlank()) emptyList() else stores.filter { it.name.contains(q, true) || it.products.contains(q, true) }
    val matchedVenues = if (q.isBlank()) emptyList() else venues.filter { it.name.contains(q, true) || it.styles.contains(q, true) }
    val matchedCampaigns = if (q.isBlank()) emptyList() else campaigns.filter { it.title.contains(q, true) || it.summary.contains(q, true) }
    val matchedPages = if (q.isBlank()) emptyList() else pages.filter { it.title.contains(q, true) || it.content.contains(q, true) }
    val matchedProducts = if (q.isBlank()) emptyList() else products.filter {
        it.active && it.published && (it.title.contains(q, true) || it.description.contains(q, true) || it.categoryTitle.contains(q, true))
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback()),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            BetmoSectionHeroCard(accentColor = ClassicalNavy) {
                Text("جستجوی یکپارچه در جهان موسیقی MOK", style = MaterialTheme.typography.titleMedium, color = GoldLight, fontWeight = FontWeight.Bold)
                Text("جستجو میان هنرمندان، خانه‌ها، کلوب‌ها، برنامه‌ها، تالارها و آثار برگ\u200Cریزان", style = MaterialTheme.typography.bodySmall, color = WarmWhite.copy(alpha = 0.85f))
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = DeepGold) },
                placeholder = { Text("جستجو در هنرمندان، دسته‌بندی‌ها، برنامه‌ها، کارگاه‌ها، ویدئوها، فروشگاه‌ها و تالارها...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input")
            )
        }

        if (q.isBlank()) {
            item {
                Text(
                    text = "عبارت مورد نظر خود را برای جستجوی یکپارچه در تمام بخش‌های MOK وارد کنید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        } else {
            val total = matchedCategories.size + matchedArtists.size + matchedEvents.size +
                matchedWorkshops.size + matchedMedia.size + matchedStores.size +
                matchedVenues.size + matchedCampaigns.size + matchedPages.size + matchedProducts.size
            if (total == 0) {
                item {
                    Text("نتیجه‌ای برای «$q» یافت نشد.", style = MaterialTheme.typography.titleMedium, color = DarkBrown)
                }
            }
            items(matchedProducts) { p ->
                SearchResultItem("محصول / خدمت • ${p.priceText}", p.title) { onOpenProduct(p.id) }
            }
            items(matchedCategories) { c ->
                SearchResultItem("دسته‌بندی", c.title) { onOpenCategory(c) }
            }
            items(matchedArtists) { a ->
                SearchResultItem("هنرمند • ${a.instrument}", a.name) { onOpenArtist(a.id) }
            }
            items(matchedMedia) { m ->
                SearchResultItem("برگ\u200Cریزان / ویدئو", m.title) { onOpenVideo(m.id) }
            }
            items(matchedEvents) { e ->
                SearchResultItem("شب موسیقی / رویداد", e.title) { onOpenPrograms() }
            }
            items(matchedWorkshops) { w ->
                SearchResultItem("کارگاه", w.title) { onOpenPrograms() }
            }
            items(matchedStores) { s ->
                SearchResultItem("فروشگاه", s.name) { onOpenStore(s.id) }
            }
            items(matchedVenues) { v ->
                SearchResultItem("مکان اجرا", v.name) { onOpenVenue(v.id) }
            }
            items(matchedCampaigns) { camp ->
                SearchResultItem("پویش", camp.title) { onOpenCampaign(camp.id) }
            }
            items(matchedPages) { p ->
                SearchResultItem("صفحه", p.title) { }
            }
        }
    }
}

@Composable
private fun SearchResultItem(typeLabel: String, title: String, onClick: () -> Unit) {
    BetmoLuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        onClick = onClick
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(typeLabel, style = MaterialTheme.typography.labelSmall, color = DeepGold, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.titleMedium, color = DarkBrown)
        }
    }
}
