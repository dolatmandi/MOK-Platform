package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.auth.BargRizanVideoApiClient
import com.example.data.model.BargRizanVideoSort
import com.example.data.model.BargRizanVideoSorter
import com.example.data.model.MediaItem
import com.example.data.model.MokEventKey
import com.example.data.model.PortalAuthSession
import com.example.data.repository.PreferencesRepository
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar
import com.example.util.UrlUtils
import kotlinx.coroutines.launch

private data class EventVideoEngagement(
    val viewCount: Long,
    val likesCount: Int,
    val likedByMe: Boolean,
    val commentsCount: Int = 0,
    val savesCount: Int = 0,
    val savedByMe: Boolean = false,
    val sharesCount: Int = 0
)

val EVENT_VIDEO_PUBLISH_TYPES = listOf(
    "ALL" to "همه انواع",
    "DIRECT_VIDEO" to "ویدیوی مستقیم",
    "APARAT" to "آپارات"
)

fun eventVideoCategoriesFor(eventKey: MokEventKey): List<Pair<String, String>> = when (eventKey) {
    MokEventKey.MUSIC_NIGHTS -> listOf(
        "ALL" to "همه",
        "اجرای زنده" to "اجرای زنده",
        "تکنوازی" to "تکنوازی",
        "گروه‌نوازی" to "گروه‌نوازی",
        "پشت‌صحنه" to "پشت‌صحنه"
    )
    MokEventKey.NO_WINNER_CONTEST -> listOf(
        "ALL" to "همه",
        "اجرای مسابقه" to "اجرای مسابقه",
        "داوری و گفتگو" to "داوری و گفتگو",
        "پشت‌صحنه" to "پشت‌صحنه",
        "برگزیده‌ها" to "برگزیده‌ها"
    )
    MokEventKey.FREE_THINKING_CHAIRS -> listOf(
        "ALL" to "همه",
        "مناظره" to "مناظره",
        "پرسش و پاسخ" to "پرسش و پاسخ",
        "نشست اصلی" to "نشست اصلی",
        "چکیده پژوهش" to "چکیده پژوهش"
    )
    else -> PANJEREH_VIDEO_CATEGORIES
}

/**
 * Returns the default video sort order for each MOK event hub.
 * Free Discussion Forums, Kermanshah Music Nights (Panjereh), and Competition Without a Winner
 * default to newest-to-oldest; other hubs (e.g. MUSIC_NIGHTS) preserve oldest-to-newest.
 */
fun defaultVideoSortForEvent(eventKey: MokEventKey): BargRizanVideoSort = when (eventKey) {
    MokEventKey.FREE_THINKING_CHAIRS,
    MokEventKey.PANJEREH,
    MokEventKey.NO_WINNER_CONTEST -> BargRizanVideoSort.NEWEST
    else -> BargRizanVideoSort.OLDEST
}

/**
 * Compact Barg-Rizan-style video controls & list reused across MOK events
 * (FREE_THINKING_CHAIRS, PANJEREH, NO_WINNER_CONTEST, MUSIC_NIGHTS).
 *
 * Reuses Barg-Rizan's exact small icon controls (MokVideoSearchIconButton, MokVideoSearchBar,
 * BargRizanSortFilterButton) and a matching compact filter dropdown for category/style and
 * content publish type. Defaults follow [defaultVideoSortForEvent] with per-user persistence
 * and real backend likes & views. Never displays empty "no video uploaded" placeholder boxes.
 */
@Composable
fun EventVideoHubSection(
    eventKey: MokEventKey,
    videos: List<MediaItem>,
    session: PortalAuthSession = PortalAuthSession(),
    canUpload: Boolean,
    accentColor: Color = accentColorForMokEvent(eventKey),
    onOpenVideo: (String) -> Unit,
    onSaveVideo: ((MediaItem) -> Unit)? = null,
    onUploadMedia: MediaUploadHandler? = null,
    showPublishTypeFilter: Boolean = false,
    showStyleFilter: Boolean = false,
    categories: List<Pair<String, String>> = eventVideoCategoriesFor(eventKey),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsRepo = remember(context) { PreferencesRepository(context.applicationContext) }
    var cachedGuestId by remember(context) { mutableStateOf("") }

    // Enforce admin/management media permission defensively at the component level as well
    val effectiveCanUpload = canUpload &&
        session.isAdminSession &&
        session.hasPermission("MEDIA") &&
        onSaveVideo != null

    suspend fun resolveGuestId(): String {
        if (session.authenticated && session.token.isNotBlank()) return ""
        if (cachedGuestId.length >= 8) return cachedGuestId
        val resolved = runCatching { prefsRepo.getOrCreateGuestEngagementId() }.getOrDefault("")
        if (resolved.isNotBlank()) cachedGuestId = resolved
        return resolved
    }

    val defaultSort = remember(eventKey.key) { defaultVideoSortForEvent(eventKey) }
    val sortAccountScope = remember(session.authenticated, session.userId) {
        if (session.authenticated && session.userId.isNotBlank()) session.userId else "guest"
    }

    var searchExpanded by remember(eventKey.key) { mutableStateOf(false) }
    var searchQuery by remember(eventKey.key) { mutableStateOf("") }
    var selectedCategory by remember(eventKey.key) { mutableStateOf("ALL") }
    var selectedPublishType by remember(eventKey.key) { mutableStateOf("ALL") }
    var selectedSort by remember(eventKey.key, sortAccountScope) { mutableStateOf(defaultSort) }
    var userChangedSort by remember(eventKey.key, sortAccountScope) { mutableStateOf(false) }
    var sortPrefLoaded by remember(eventKey.key, sortAccountScope) { mutableStateOf(false) }
    var filterMenuExpanded by remember(eventKey.key) { mutableStateOf(false) }
    var showUploadDialog by remember(eventKey.key) { mutableStateOf(false) }

    LaunchedEffect(eventKey.key, sortAccountScope) {
        val savedSort = runCatching {
            prefsRepo.getEventVideoSort(eventKey.key, sortAccountScope)
        }.getOrNull()
        if (!userChangedSort && savedSort != null) {
            selectedSort = savedSort
        } else if (!userChangedSort) {
            selectedSort = defaultSort
        }
        sortPrefLoaded = true
    }

    val availableCategories = remember(categories, videos) {
        val base = categories.toMutableList()
        val existingKeys = base.map { it.first.lowercase() }.toMutableSet()
        videos.forEach { v ->
            val tag = v.genreTag.trim()
            if (tag.isNotBlank() && existingKeys.add(tag.lowercase())) {
                base.add(tag to tag)
            }
        }
        base
    }

    val engagementMap = remember(eventKey.key) { mutableStateMapOf<String, EventVideoEngagement>() }
    val remoteLikeInFlight = remember(eventKey.key) { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(
        eventKey.key,
        session.token,
        videos.size,
        sortPrefLoaded,
        selectedSort,
        searchQuery,
        selectedCategory,
        selectedPublishType
    ) {
        if (!sortPrefLoaded) return@LaunchedEffect
        val guestId = resolveGuestId()
        val result = BargRizanVideoApiClient.fetchVideos(
            sort = selectedSort,
            page = 1,
            pageSize = 100,
            videoType = "MEDIA",
            q = searchQuery,
            eventKey = eventKey.key,
            genreTag = if (selectedCategory == "ALL") "" else selectedCategory,
            mediaType = if (selectedPublishType == "ALL") "" else selectedPublishType,
            token = session.token,
            guestId = guestId
        )
        result.getOrNull()?.items?.forEach { remote ->
            engagementMap[remote.id] = EventVideoEngagement(
                viewCount = remote.viewCount,
                likesCount = remote.likesCount,
                likedByMe = remote.likedByMe,
                commentsCount = remote.commentsCount,
                savesCount = remote.savesCount,
                savedByMe = remote.savedByMe,
                sharesCount = remote.sharesCount
            )
        }
    }

    val mergedVideos = remember(videos, engagementMap.toMap()) {
        videos.map { item ->
            val ov = engagementMap[item.id]
            if (ov != null) {
                item.copy(
                    viewCount = maxOf(item.viewCount, ov.viewCount),
                    likesCount = ov.likesCount,
                    likedByMe = ov.likedByMe
                )
            } else item
        }
    }

    val filteredVideos = remember(
        mergedVideos,
        searchQuery,
        selectedCategory,
        selectedPublishType,
        selectedSort
    ) {
        val base = mergedVideos.filter { v ->
            val catMatch = selectedCategory == "ALL" ||
                v.genreTag.equals(selectedCategory, ignoreCase = true) ||
                v.instrumentTag.contains(selectedCategory, ignoreCase = true)
            val typeMatch = selectedPublishType == "ALL" ||
                v.mediaType.equals(selectedPublishType, ignoreCase = true)
            val queryMatch = searchQuery.isBlank() ||
                BargRizanVideoSorter.matchesQuery(
                    searchQuery,
                    v.title,
                    v.description,
                    v.genreTag,
                    v.instrumentTag,
                    v.categoryId
                )
            catMatch && typeMatch && queryMatch
        }
        BargRizanVideoSorter.sortMediaItems(base, selectedSort)
    }

    val hasActiveFilter = selectedCategory != "ALL" || selectedPublishType != "ALL"
    val hasActiveSearchOrFilter = searchQuery.isNotBlank() || hasActiveFilter

    fun handleToggleLike(item: MediaItem) {
        if (remoteLikeInFlight[item.id] == true) return
        val prev = engagementMap[item.id] ?: EventVideoEngagement(
            viewCount = item.viewCount,
            likesCount = item.likesCount,
            likedByMe = item.likedByMe
        )
        val optimisticLiked = !prev.likedByMe
        val optimisticCount = (prev.likesCount + if (optimisticLiked) 1 else -1).coerceAtLeast(0)
        engagementMap[item.id] = prev.copy(likedByMe = optimisticLiked, likesCount = optimisticCount)
        remoteLikeInFlight[item.id] = true

        scope.launch {
            val guestId = resolveGuestId()
            val res = BargRizanVideoApiClient.toggleLike(
                token = session.token,
                videoId = item.id,
                videoType = "MEDIA",
                action = "toggle",
                guestId = guestId
            )
            res.fold(
                onSuccess = { server ->
                    val latest = engagementMap[item.id] ?: prev
                    engagementMap[item.id] = latest.copy(
                        viewCount = maxOf(latest.viewCount, item.viewCount),
                        likesCount = server.likesCount,
                        likedByMe = server.likedByMe
                    )
                },
                onFailure = {
                    engagementMap[item.id] = prev
                }
            )
            remoteLikeInFlight[item.id] = false
        }
    }

    fun handleToggleSave(item: MediaItem) {
        val prev = engagementMap[item.id] ?: EventVideoEngagement(
            viewCount = item.viewCount,
            likesCount = item.likesCount,
            likedByMe = item.likedByMe,
            commentsCount = item.commentsCount
        )
        val optimisticSaved = !prev.savedByMe
        val optimisticCount = (prev.savesCount + if (optimisticSaved) 1 else -1).coerceAtLeast(0)
        engagementMap[item.id] = prev.copy(savedByMe = optimisticSaved, savesCount = optimisticCount)

        scope.launch {
            val guestId = resolveGuestId()
            BargRizanVideoApiClient.toggleSave(
                token = session.token,
                videoId = item.id,
                videoType = "MEDIA",
                action = "toggle",
                guestId = guestId
            ).fold(
                onSuccess = { server ->
                    val latest = engagementMap[item.id] ?: prev
                    engagementMap[item.id] = latest.copy(
                        savedByMe = server.savedByMe,
                        savesCount = server.savesCount
                    )
                },
                onFailure = {
                    engagementMap[item.id] = prev
                }
            )
        }
    }

    fun handleShareVideo(item: MediaItem) {
        val shareUrl = "https://mok.app/video?section=${eventKey.key.lowercase()}&type=MEDIA&id=${item.id}"
        shareMokVideoLink(
            context = context,
            title = item.title,
            shareUrl = shareUrl
        )
        scope.launch {
            BargRizanVideoApiClient.recordShare(videoId = item.id, videoType = "MEDIA")
                .onSuccess { server ->
                    val latest = engagementMap[item.id] ?: EventVideoEngagement(
                        viewCount = item.viewCount,
                        likesCount = item.likesCount,
                        likedByMe = item.likedByMe,
                        commentsCount = item.commentsCount
                    )
                    engagementMap[item.id] = latest.copy(sharesCount = server.sharesCount)
                }
        }
    }

    fun handleOpenVideo(item: MediaItem) {
        onOpenVideo(item.id)
        scope.launch {
            val guestId = resolveGuestId()
            val res = BargRizanVideoApiClient.recordView(
                token = session.token,
                videoId = item.id,
                videoType = "MEDIA",
                watchedMs = 5500L,
                durationMs = 15000L,
                percentWatched = 36.0,
                guestId = guestId
            )
            res.getOrNull()?.let { viewRes ->
                val cur = engagementMap[item.id]
                engagementMap[item.id] = EventVideoEngagement(
                    viewCount = maxOf(cur?.viewCount ?: item.viewCount, viewRes.viewCount),
                    likesCount = cur?.likesCount ?: item.likesCount,
                    likedByMe = cur?.likedByMe ?: item.likedByMe
                )
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("event_video_hub_${eventKey.key}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Ultra-compact Barg-Rizan-style icon toolbar (no large archive header or category bars)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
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
                    darkSurface = false,
                    testTagName = "event_video_search_toggle_${eventKey.key}",
                    contentDescriptionText = "جست‌وجو در ویدیوهای ${eventKey.titleFa}"
                )

                // Compact category / style / publish-type dropdown matching Barg-Rizan's badge button
                Box {
                    IconButton(
                        onClick = { filterMenuExpanded = true },
                        modifier = Modifier
                            .testTag("event_video_filter_btn_${eventKey.key}")
                            .semantics {
                                contentDescription = "فیلتر دسته‌بندی ویدیوهای ${eventKey.titleFa}"
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (hasActiveFilter) DeepGold.copy(alpha = 0.16f)
                                    else WarmWhite.copy(alpha = 0.9f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (hasActiveFilter) DeepGold else GoldAccent.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = if (hasActiveFilter) DeepGold else TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            if (hasActiveFilter) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(5.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(DeepGold)
                                )
                            }
                        }
                    }

                    DropdownMenu(
                        expanded = filterMenuExpanded,
                        onDismissRequest = { filterMenuExpanded = false },
                        containerColor = MokDeepNavy,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .width(236.dp)
                            .testTag("event_video_filter_menu_${eventKey.key}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (showPublishTypeFilter) {
                                Text(
                                    text = "نوع انتشار محتوا",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = GoldLight,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                )
                                HorizontalDivider(color = GoldAccent.copy(alpha = 0.25f))
                                EVENT_VIDEO_PUBLISH_TYPES.forEach { (key, label) ->
                                    CompactFilterMenuRow(
                                        label = label,
                                        selected = selectedPublishType == key,
                                        testTagName = "event_video_type_${eventKey.key}_$key",
                                        onClick = {
                                            selectedPublishType = key
                                            filterMenuExpanded = false
                                        }
                                    )
                                }
                                HorizontalDivider(
                                    color = GoldAccent.copy(alpha = 0.25f),
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }

                            Text(
                                text = if (showStyleFilter) "سبک ویدیو" else "دسته‌بندی",
                                style = MaterialTheme.typography.labelLarge,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                            HorizontalDivider(color = GoldAccent.copy(alpha = 0.25f))
                            availableCategories.forEach { (key, label) ->
                                CompactFilterMenuRow(
                                    label = label,
                                    selected = selectedCategory == key,
                                    testTagName = "event_video_cat_${eventKey.key}_$key",
                                    onClick = {
                                        selectedCategory = key
                                        filterMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Reuse Barg-Rizan's exact sort menu component with per-event default & persistence
                BargRizanSortFilterButton(
                    selectedSort = selectedSort,
                    defaultSort = defaultSort,
                    onSelectSort = { chosen ->
                        userChangedSort = true
                        selectedSort = chosen
                        scope.launch {
                            runCatching {
                                prefsRepo.saveEventVideoSort(eventKey.key, chosen, sortAccountScope)
                            }
                        }
                    }
                )
            }

            // Upload action strictly restricted to authorized management/admin users with MEDIA permission
            if (effectiveCanUpload) {
                IconButton(
                    onClick = { showUploadDialog = true },
                    modifier = Modifier
                        .testTag("event_upload_video_btn_${eventKey.key}")
                        .semantics {
                            contentDescription = "بارگذاری ویدیو در ${eventKey.titleFa}"
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentColor)
                            .border(1.dp, GoldAccent.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = WarmWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (searchExpanded || searchQuery.isNotBlank()) {
            MokVideoSearchBar(
                visible = true,
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "جست‌وجو در عنوان، توضیحات یا برچسب...",
                darkSurface = false,
                testTagPrefix = "event_video_search_${eventKey.key}"
            )
        }

        if (filteredVideos.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                filteredVideos.forEach { item ->
                    val eng = engagementMap[item.id]
                    EventVideoCard(
                        item = item,
                        eventKey = eventKey,
                        accentColor = accentColor,
                        savedByMe = eng?.savedByMe ?: false,
                        savesCount = eng?.savesCount ?: 0,
                        sharesCount = eng?.sharesCount ?: 0,
                        commentsCount = eng?.commentsCount ?: item.commentsCount,
                        onOpen = { handleOpenVideo(item) },
                        onToggleLike = { handleToggleLike(item) },
                        onToggleSave = { handleToggleSave(item) },
                        onShare = { handleShareVideo(item) }
                    )
                }
            }
        } else if (hasActiveSearchOrFilter) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "نتیجه‌ای یافت نشد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                TextButton(
                    onClick = {
                        searchQuery = ""
                        selectedCategory = "ALL"
                        selectedPublishType = "ALL"
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("پاک کردن فیلتر", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                }
            }
        }
    }

    if (showUploadDialog && effectiveCanUpload) {
        EventVideoUploadDialog(
            eventKey = eventKey,
            accentColor = accentColor,
            categories = availableCategories,
            onDismiss = { showUploadDialog = false },
            onUploadMedia = onUploadMedia,
            onSave = { media ->
                onSaveVideo.invoke(media)
                showUploadDialog = false
            }
        )
    }
}

@Composable
private fun CompactFilterMenuRow(
    label: String,
    selected: Boolean,
    testTagName: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) GoldAccent.copy(alpha = 0.20f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(testTagName)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) GoldLight else WarmWhite,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "انتخاب‌شده",
                    tint = GoldLight,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun EventVideoCard(
    item: MediaItem,
    eventKey: MokEventKey,
    accentColor: Color,
    savedByMe: Boolean = false,
    savesCount: Int = 0,
    sharesCount: Int = 0,
    commentsCount: Int = item.commentsCount,
    onOpen: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleSave: () -> Unit = {},
    onShare: () -> Unit = {}
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, GoldHairline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("event_video_card_${eventKey.key}_${item.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(114.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MokMidnight),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.thumbnailUrl.isNotBlank()) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(MokMidnight.copy(alpha = 0.14f), MokMidnight.copy(alpha = 0.56f))
                                )
                            )
                    )
                    Surface(shape = CircleShape, color = GoldAccent.copy(alpha = 0.92f)) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "پخش ویدیو",
                            tint = LuxuryBlack,
                            modifier = Modifier
                                .padding(4.dp)
                                .size(22.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.description.isNotBlank()) {
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (item.genreTag.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = TraditionalJade.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = item.genreTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = TraditionalJade,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = GoldHairline.copy(alpha = 0.5f))
            BargRizanVideoEngagementBar(
                viewCount = item.viewCount,
                likesCount = item.likesCount,
                commentsCount = commentsCount,
                likedByMe = item.likedByMe,
                savedByMe = savedByMe,
                savesCount = savesCount,
                sharesCount = sharesCount,
                onToggleLike = onToggleLike,
                onFocusComments = onOpen,
                onShare = onShare,
                onToggleSave = onToggleSave,
                darkSurface = false,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventVideoUploadDialog(
    eventKey: MokEventKey,
    accentColor: Color,
    categories: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onUploadMedia: MediaUploadHandler?,
    onSave: (MediaItem) -> Unit
) {
    val usableCategories = remember(categories) { categories.drop(1).ifEmpty { listOf("اجرای زنده" to "اجرای زنده") } }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var sourceUrl by remember { mutableStateOf("") }
    var thumbnailUrl by remember { mutableStateOf("") }
    var tagsText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(usableCategories.first().first) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = WarmWhite,
                border = BorderStroke(1.2.dp, MetallicGoldBrush),
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 560.dp)
                    .testTag("event_video_upload_dialog_${eventKey.key}")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(accentColor)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "بارگذاری ویدیو در ${eventKey.titleFa}",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmWhite,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "بستن", tint = WarmWhite)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it; errorMsg = null },
                            label = { Text("عنوان ویدیو") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("توضیحات") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = tagsText,
                            onValueChange = { tagsText = it },
                            label = { Text("برچسب / ساز (اختیاری)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            usableCategories.forEach { (key, label) ->
                                FilterChip(
                                    selected = category == key,
                                    onClick = { category = key },
                                    label = { Text(label) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        if (onUploadMedia != null) {
                            UniversalMediaUploadField(
                                label = "فایل ویدیو یا لینک آپارات",
                                value = sourceUrl,
                                onValueChange = { sourceUrl = it; errorMsg = null },
                                kind = MediaUploadKind.VIDEO_OR_APARAT,
                                folder = "${eventKey.key.lowercase()}_videos",
                                onUpload = onUploadMedia,
                                testTagPrefix = "event_video_src_${eventKey.key}"
                            )
                            UniversalMediaUploadField(
                                label = "تصویر کاور (اختیاری)",
                                value = thumbnailUrl,
                                onValueChange = { thumbnailUrl = it },
                                kind = MediaUploadKind.IMAGE,
                                folder = "${eventKey.key.lowercase()}_thumbs",
                                onUpload = onUploadMedia,
                                testTagPrefix = "event_video_thumb_${eventKey.key}"
                            )
                        } else {
                            OutlinedTextField(
                                value = sourceUrl,
                                onValueChange = { sourceUrl = it; errorMsg = null },
                                label = { Text("لینک ویدیو یا آپارات") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (errorMsg != null) {
                            Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .weight(0.7f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("انصراف", color = DeepGold)
                            }
                            Button(
                                onClick = {
                                    val t = title.trim()
                                    val s = sourceUrl.trim()
                                    when {
                                        t.length < 2 -> errorMsg = "عنوان ویدیو را وارد کنید."
                                        s.isBlank() -> errorMsg = "لینک یا فایل ویدیو را انتخاب کنید."
                                        else -> {
                                            val isAparat = s.contains("aparat.com", ignoreCase = true)
                                            onSave(
                                                MediaItem(
                                                    id = "${eventKey.key.lowercase()}_vid_${System.currentTimeMillis()}",
                                                    title = t,
                                                    description = description.trim(),
                                                    mediaType = if (isAparat) "APARAT" else "DIRECT_VIDEO",
                                                    sourceUrl = s,
                                                    embedUrl = if (isAparat) UrlUtils.toAparatEmbedUrl(s) else s,
                                                    thumbnailUrl = thumbnailUrl.trim(),
                                                    categoryId = eventKey.key,
                                                    sourceSection = eventKey.key,
                                                    genreTag = category,
                                                    instrumentTag = tagsText.trim(),
                                                    publishedAtMs = System.currentTimeMillis(),
                                                    approved = true,
                                                    active = true
                                                )
                                            )
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentColor,
                                    contentColor = WarmWhite
                                ),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .heightIn(min = 48.dp)
                                    .testTag("event_video_save_btn_${eventKey.key}")
                            ) {
                                Text("ثبت و انتشار ویدیو")
                            }
                        }
                    }
                }
            }
        }
    }
}
