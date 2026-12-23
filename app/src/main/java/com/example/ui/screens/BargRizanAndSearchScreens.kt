package com.example.ui.screens

import com.example.ui.cms.MokText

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.model.BargRizanVideoCommentItem
import com.example.data.model.BargRizanVideoSort
import com.example.data.model.BargRizanVideoSorter
import com.example.data.model.BargRizanVideoSourceType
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
import com.example.ui.components.BargRizanSortFilterButton
import com.example.ui.components.BargRizanVideoCommentsSection
import com.example.ui.components.BargRizanVideoEngagementBar
import com.example.ui.components.BargRizanVideoStatsRow
import com.example.ui.components.MokVideoSearchBar
import com.example.ui.components.MokVideoSearchIconButton
import com.example.ui.components.shareMokVideoLink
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
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar
import com.example.util.UrlUtils
import kotlinx.coroutines.delay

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
    isProfileComplete: Boolean = false,
    onOpenAuth: (Boolean) -> Unit = {},
    onOpenProfile: () -> Unit = {},
    archiveVideos: List<BargRizanArchiveVideo> = emptyList(),
    onOpenInAppUrl: (String, String) -> Unit = { _, _ -> },
    portalSession: PortalAuthSession = PortalAuthSession(),
    onSaveMedia: ((MediaItem) -> Unit)? = null,
    onDeleteMedia: ((String) -> Unit)? = null,
    onUploadMedia: MediaUploadHandler? = null,
    onDeleteUploadedMedia: ((String) -> Unit)? = null,
    selectedSort: BargRizanVideoSort = BargRizanVideoSort.NEWEST,
    hasMoreVideos: Boolean = false,
    onSelectSort: (BargRizanVideoSort) -> Unit = {},
    onLoadMoreVideos: () -> Unit = {},
    onRecordVideoView: (videoId: String, videoType: String, watchedMs: Long, durationMs: Long, percentWatched: Double) -> Unit = { _, _, _, _, _ -> },
    onToggleVideoLike: (videoId: String, videoType: String) -> Unit = { _, _ -> },
    onToggleVideoSave: (videoId: String, videoType: String) -> Unit = { _, _ -> },
    onRecordVideoShare: (videoId: String, videoType: String) -> Unit = { _, _ -> },
    onLoadVideoComments: (videoId: String, videoType: String, onResult: (Result<List<BargRizanVideoCommentItem>>) -> Unit) -> Unit = { _, _, cb -> cb(Result.success(emptyList())) },
    onAddVideoComment: (videoId: String, videoType: String, body: String, parentCommentId: String, onResult: (Result<BargRizanVideoCommentItem>) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onDeleteVideoComment: (videoId: String, videoType: String, commentId: String, onResult: (Result<Int>) -> Unit) -> Unit = { _, _, _, _ -> }
) {
    val context = LocalContext.current
    val effectiveProfileComplete = isProfileComplete || BargRizanVideoSorter.isProfileCompleteForComment(portalSession)
    var activeDirectVideoId by remember { mutableStateOf<String?>(null) }
    var editingMediaDialog by remember { mutableStateOf<Pair<Boolean, MediaItem?>>(false to null) }
    var deletingMediaTarget by remember { mutableStateOf<MediaItem?>(null) }
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val canManageMedia = portalSession.isAdminSession && portalSession.hasPermission("MEDIA")

    val visibleArchiveVideos = remember(archiveVideos, isEditor, selectedSort, searchQuery) {
        val base = archiveVideos.filter { it.published || isEditor }
        val filtered = if (searchQuery.isBlank()) base else base.filter {
            BargRizanVideoSorter.matchesQuery(searchQuery, it.title, it.description, it.coverUrl)
        }
        BargRizanVideoSorter.sortArchiveVideos(filtered, selectedSort)
    }
    val approvedMedia = remember(mediaItems, isEditor, selectedSort, searchQuery) {
        val base = mediaItems.filter { it.approved || isEditor }
        val filtered = if (searchQuery.isBlank()) base else base.filter {
            BargRizanVideoSorter.matchesQuery(
                searchQuery,
                it.title,
                it.description,
                it.instrumentTag,
                it.genreTag,
                it.categoryId
            )
        }
        BargRizanVideoSorter.sortMediaItems(filtered, selectedSort)
    }
    val activeDirectVideo = remember(activeDirectVideoId, archiveVideos) {
        activeDirectVideoId?.let { id -> archiveVideos.firstOrNull { it.id == id } }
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
                item(key = "barg_hero_card") {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        BetmoSectionHeroCard(
                            accentColor = StageBurgundy,
                            backgroundImageRes = R.drawable.bg_autumn_forest_mok_poster
                        ) {
                            BetmoAccentBadge(text = "آرشیو ویدئویی MOK", accentColor = StageBurgundy)
                            MokText(
                                text = "برگ\u200Cریزان",
                                style = MaterialTheme.typography.headlineSmall,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.testTag("barg_rizan_hero_title")
                            )
                            MokText(
                                text = "اجراهای ما در پلتفرم MOK",
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmWhite,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.testTag("barg_rizan_hero_subtitle")
                            )
                            MokText(
                                text = "ویدئوهای برگزیده و آرشیو اجراهای رسمی هنرمندان، گروه‌ها و برنامه‌های جامعه موسیقی کرمانشاه.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmWhite.copy(alpha = 0.88f)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            MokVideoSearchIconButton(
                                isExpanded = searchExpanded,
                                hasActiveQuery = searchQuery.isNotBlank(),
                                onClick = {
                                    searchExpanded = !searchExpanded
                                    if (!searchExpanded && searchQuery.isNotBlank()) searchQuery = ""
                                },
                                darkSurface = true,
                                testTagName = "barg_rizan_search_toggle_btn",
                                contentDescriptionText = "جست‌وجو در ویدئوهای برگ\u200Cریزان"
                            )
                            BargRizanSortFilterButton(
                                selectedSort = selectedSort,
                                onSelectSort = onSelectSort
                            )
                        }
                    }
                }

                if (searchExpanded || searchQuery.isNotBlank()) {
                    item(key = "barg_search_bar") {
                        MokVideoSearchBar(
                            visible = true,
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = "جست‌وجو بر اساس عنوان، موضوع یا کلیدواژه...",
                            darkSurface = true,
                            testTagPrefix = "barg_rizan_search"
                        )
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
                        if (searchQuery.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MokMidnight.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("barg_rizan_search_empty_state")
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    MokText(
                                        text = "ویدئویی با عبارت «${searchQuery.trim()}» در برگ\u200Cریزان یافت نشد.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = WarmWhite,
                                        fontWeight = FontWeight.Normal
                                    )
                                    OutlinedButton(
                                        onClick = { searchQuery = "" },
                                        border = BorderStroke(1.dp, GoldLight),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("barg_rizan_search_empty_clear_btn")
                                    ) {
                                        MokText("پاک کردن جست‌وجو", color = GoldLight)
                                    }
                                }
                            }
                        } else {
                            BetmoEmptyStateCard(
                                title = "هنوز ویدئویی در آرشیو برگ\u200Cریزان منتشر نشده است.",
                                subtitle = "ویدئوهای اجرا پس از بارگذاری و انتشار توسط مدیریت در این بخش نمایش داده می‌شوند.",
                                isEditor = isEditor,
                                onOpenAdmin = onOpenAdmin,
                                onContactSupport = onOpenContact
                            )
                        }
                    }
                }

                if (visibleArchiveVideos.isNotEmpty()) {
                    val archiveRows = visibleArchiveVideos.chunked(columns)
                    items(
                        count = archiveRows.size,
                        key = { idx -> "arch_row_${archiveRows[idx].joinToString("_") { it.id }}" }
                    ) { rowIdx ->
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
                                                activeDirectVideoId = video.id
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
                    items(
                        count = rows.size,
                        key = { idx -> "media_row_${rows[idx].joinToString("_") { it.id }}" }
                    ) { rowIdx ->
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

                if (hasMoreVideos) {
                    item(key = "barg_load_more_btn") {
                        OutlinedButton(
                            onClick = onLoadMoreVideos,
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("barg_rizan_load_more_btn")
                        ) {
                            MokText("بارگذاری ویدیوهای بیشتر", color = GoldLight, fontWeight = FontWeight.Normal)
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
        val archiveType = BargRizanVideoSourceType.ARCHIVE.apiKey
        var viewReported by remember(playing.id) { mutableStateOf(false) }
        var videoComments by remember(playing.id) { mutableStateOf<List<BargRizanVideoCommentItem>>(emptyList()) }
        var commentsLoading by remember(playing.id) { mutableStateOf(true) }

        LaunchedEffect(playing.id, isAuthenticated) {
            commentsLoading = true
            onLoadVideoComments(playing.id, archiveType) { res ->
                commentsLoading = false
                res.onSuccess { videoComments = it }
            }
        }

        Dialog(onDismissRequest = { activeDirectVideoId = null }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            com.example.ui.components.MokSafeDialogInsetsFrame(
                scrimAlpha = 0.50f,
                onDismissRequest = { activeDirectVideoId = null },
                outerHorizontalPadding = 16.dp,
                outerVerticalPadding = 12.dp
            ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = LuxuryBlack,
                border = BorderStroke(1.2.dp, MetallicGoldBrush),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MokText(
                        text = playing.title.ifBlank { "پخش ویدئوی برگ\u200Cریزان" },
                        style = MaterialTheme.typography.titleSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal
                    )
                    InlineNativeVideoPlayer(
                        videoUrl = playing.videoUrl.trim(),
                        onWatchProgress = { watchedMs, durationMs, percentWatched ->
                            if (!viewReported && (
                                    watchedMs >= BargRizanVideoSorter.MIN_WATCH_MS ||
                                        (durationMs > 0L && percentWatched >= BargRizanVideoSorter.MIN_WATCH_PERCENT)
                                    )
                            ) {
                                viewReported = true
                                onRecordVideoView(playing.id, archiveType, watchedMs, durationMs, percentWatched)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    )
                    BargRizanVideoEngagementBar(
                        viewCount = playing.viewCount,
                        likesCount = playing.likesCount,
                        commentsCount = playing.commentsCount,
                        likedByMe = playing.likedByMe,
                        savesCount = playing.savesCount,
                        savedByMe = playing.savedByMe,
                        sharesCount = playing.sharesCount,
                        darkSurface = true,
                        onToggleLike = { onToggleVideoLike(playing.id, archiveType) },
                        onToggleSave = { onToggleVideoSave(playing.id, archiveType) },
                        onShare = {
                            val link = BargRizanVideoSorter.buildShareUrl(
                                section = "barg_rizan",
                                videoType = archiveType,
                                videoId = playing.id
                            )
                            shareMokVideoLink(context, playing.title, link)
                            onRecordVideoShare(playing.id, archiveType)
                        }
                    )
                    if (playing.description.isNotBlank()) {
                        MokText(
                            text = playing.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmWhite.copy(alpha = 0.88f)
                        )
                    }
                    BargRizanVideoCommentsSection(
                        comments = videoComments,
                        isLoading = commentsLoading,
                        isAuthenticated = isAuthenticated,
                        isProfileComplete = effectiveProfileComplete,
                        darkSurface = true,
                        onRequireAuth = { onOpenAuth(false) },
                        onOpenProfile = onOpenProfile,
                        onSubmitComment = { body, parentCommentId, onDone ->
                            onAddVideoComment(playing.id, archiveType, body, parentCommentId) { res ->
                                res.onSuccess { added ->
                                    videoComments = listOf(added) + videoComments
                                    onDone(true)
                                }.onFailure { onDone(false) }
                            }
                        },
                        onDeleteComment = { commentId ->
                            onDeleteVideoComment(playing.id, archiveType, commentId) { res ->
                                res.onSuccess {
                                    videoComments = videoComments.filterNot { it.id == commentId }
                                }
                            }
                        }
                    )
                    OutlinedButton(
                        onClick = { activeDirectVideoId = null },
                        border = BorderStroke(1.dp, GoldLight),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        MokText("بستن پخش‌کننده", color = GoldLight)
                    }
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
                        MokText(
                            text = "پیش‌نویس",
                            color = TextPrimary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MokText(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (video.description.isNotBlank()) {
                    MokText(
                        text = video.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BargRizanVideoStatsRow(
                    viewCount = video.viewCount,
                    likesCount = video.likesCount,
                    commentsCount = video.commentsCount,
                    likedByMe = video.likedByMe,
                    modifier = Modifier.padding(top = 4.dp)
                )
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
                        MokText(
                            text = JalaliCalendar.toPersianDigits(media.duration),
                            color = GoldLight,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MokText(
                    text = media.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOf(media.instrumentTag, media.genreTag).filter { it.isNotBlank() }.joinToString(" • ")
                if (meta.isNotBlank()) {
                    MokText(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = TraditionalJade,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (media.description.isNotBlank()) {
                    MokText(
                        text = media.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BargRizanVideoStatsRow(
                    viewCount = media.viewCount,
                    likesCount = media.likesCount,
                    commentsCount = media.commentsCount,
                    likedByMe = media.likedByMe,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
fun VideoPlayerScreen(
    media: MediaItem?,
    contactSettings: ContactSettings,
    onOpenContact: () -> Unit,
    isAuthenticated: Boolean = false,
    isProfileComplete: Boolean = isAuthenticated,
    onRequireAuth: () -> Unit = {},
    onOpenProfile: () -> Unit = onRequireAuth,
    onRecordView: (videoId: String, videoType: String, watchedMs: Long, durationMs: Long, percentWatched: Double) -> Unit = { _, _, _, _, _ -> },
    onToggleLike: (videoId: String, videoType: String) -> Unit = { _, _ -> },
    onToggleSave: (videoId: String, videoType: String) -> Unit = { _, _ -> },
    onRecordShare: (videoId: String, videoType: String) -> Unit = { _, _ -> },
    onLoadComments: (videoId: String, videoType: String, onResult: (Result<List<BargRizanVideoCommentItem>>) -> Unit) -> Unit = { _, _, cb -> cb(Result.success(emptyList())) },
    onAddComment: (videoId: String, videoType: String, body: String, parentCommentId: String, onResult: (Result<BargRizanVideoCommentItem>) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onDeleteComment: (videoId: String, videoType: String, commentId: String, onResult: (Result<Int>) -> Unit) -> Unit = { _, _, _, _ -> }
) {
    val context = LocalContext.current
    if (media == null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            MokText("ویدئو یافت نشد.", style = MaterialTheme.typography.titleMedium)
        }
        return
    }

    val mediaTypeKey = BargRizanVideoSourceType.MEDIA.apiKey
    val isAudio = media.mediaType.equals("AUDIO", ignoreCase = true)
    val isImage = media.mediaType.equals("IMAGE", ignoreCase = true) || media.mediaType.equals("BANNER", ignoreCase = true)
    val rawSource = media.sourceUrl.trim()
    val isAparat = rawSource.contains("aparat.com", ignoreCase = true) || media.embedUrl.contains("aparat.com", ignoreCase = true)
    val isDirectVideo = isDirectUploadedOrStreamVideoUrl(rawSource, media.mediaType)
    val embedUrl = media.embedUrl.ifBlank { UrlUtils.toAparatEmbedUrl(rawSource) }
    val watchUrl = rawSource.ifBlank { embedUrl }
    var embedFailed by remember { mutableStateOf(false) }
    var viewReported by remember(media.id) { mutableStateOf(false) }
    var videoComments by remember(media.id) { mutableStateOf<List<BargRizanVideoCommentItem>>(emptyList()) }
    var commentsLoading by remember(media.id) { mutableStateOf(true) }

    LaunchedEffect(media.id, isAuthenticated) {
        commentsLoading = true
        onLoadComments(media.id, mediaTypeKey) { res ->
            commentsLoading = false
            res.onSuccess { videoComments = it }
        }
    }

    // For non-direct web embeds (e.g. Aparat), count a real view for both guests and members after sustained viewing.
    LaunchedEffect(media.id, isDirectVideo, isImage, embedFailed) {
        if (isDirectVideo || isImage || embedFailed || viewReported) return@LaunchedEffect
        delay(BargRizanVideoSorter.MIN_WATCH_MS + 1_000L)
        if (!viewReported) {
            viewReported = true
            onRecordView(media.id, mediaTypeKey, BargRizanVideoSorter.MIN_WATCH_MS + 1_000L, 0L, 0.0)
        }
    }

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
                                    MokText(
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
                                onWatchProgress = { watchedMs, durationMs, percentWatched ->
                                    if (!viewReported && (
                                            watchedMs >= BargRizanVideoSorter.MIN_WATCH_MS ||
                                                (durationMs > 0L && percentWatched >= BargRizanVideoSorter.MIN_WATCH_PERCENT)
                                            )
                                    ) {
                                        viewReported = true
                                        onRecordView(media.id, mediaTypeKey, watchedMs, durationMs, percentWatched)
                                    }
                                },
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
                                MokText(
                                    text = "پخش داخلی این ویدئو در دسترس نیست یا توسط آپارات محدود شده است.",
                                    color = WarmWhite,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Button(
                                    onClick = { UrlUtils.openExternalBrowser(context, watchUrl) },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = LuxuryBlack)
                                ) {
                                    MokText(stringResource(R.string.btmo_watch_aparat))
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
                    MokText(media.title, style = MaterialTheme.typography.headlineSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    if (media.duration.isNotBlank()) {
                        MokText("مدت زمان: ${JalaliCalendar.toPersianDigits(media.duration)}", style = MaterialTheme.typography.labelMedium, color = DeepGold)
                    }
                    BargRizanVideoEngagementBar(
                        viewCount = media.viewCount,
                        likesCount = media.likesCount,
                        commentsCount = media.commentsCount,
                        likedByMe = media.likedByMe,
                        savesCount = media.savesCount,
                        savedByMe = media.savedByMe,
                        sharesCount = media.sharesCount,
                        onToggleLike = { onToggleLike(media.id, mediaTypeKey) },
                        onToggleSave = { onToggleSave(media.id, mediaTypeKey) },
                        onShare = {
                            val link = BargRizanVideoSorter.buildShareUrl(
                                section = "barg_rizan",
                                videoType = mediaTypeKey,
                                videoId = media.id
                            )
                            shareMokVideoLink(context, media.title, link)
                            onRecordShare(media.id, mediaTypeKey)
                        }
                    )
                    if (media.description.isNotBlank()) {
                        MokText(media.description, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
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
                            MokText(stringResource(R.string.btmo_watch_aparat), color = TextPrimary)
                        }
                    }
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(18.dp)) {
                BargRizanVideoCommentsSection(
                    comments = videoComments,
                    isLoading = commentsLoading,
                    isAuthenticated = isAuthenticated,
                    isProfileComplete = isProfileComplete,
                    onRequireAuth = onRequireAuth,
                    onOpenProfile = onOpenProfile,
                    onSubmitComment = { body, parentCommentId, onDone ->
                        onAddComment(media.id, mediaTypeKey, body, parentCommentId) { res ->
                            res.onSuccess { added ->
                                videoComments = listOf(added) + videoComments
                                onDone(true)
                            }.onFailure { onDone(false) }
                        }
                    },
                    onDeleteComment = { commentId ->
                        onDeleteComment(media.id, mediaTypeKey, commentId) { res ->
                            res.onSuccess {
                                videoComments = videoComments.filterNot { it.id == commentId }
                            }
                        }
                    },
                    modifier = Modifier.padding(16.dp)
                )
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
                MokText("جستجوی یکپارچه در جهان موسیقی MOK", style = MaterialTheme.typography.titleMedium, color = GoldLight, fontWeight = FontWeight.Normal)
                MokText("جستجو میان هنرمندان، خانه‌ها، کلوب‌ها، برنامه‌ها، تالارها و آثار برگ\u200Cریزان", style = MaterialTheme.typography.bodySmall, color = WarmWhite.copy(alpha = 0.85f))
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = DeepGold) },
                placeholder = { MokText("جستجو در هنرمندان، دسته‌بندی‌ها، برنامه‌ها، کارگاه‌ها، ویدئوها، نمایشگاه‌ها و تالارها...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input")
            )
        }

        if (q.isBlank()) {
            item {
                MokText(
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
                    MokText("نتیجه‌ای برای «$q» یافت نشد.", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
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
                SearchResultItem("نمایشگاه موسیقی", s.name) { onOpenStore(s.id) }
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
            MokText(typeLabel, style = MaterialTheme.typography.labelSmall, color = DeepGold, fontWeight = FontWeight.Normal)
            MokText(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
    }
}
