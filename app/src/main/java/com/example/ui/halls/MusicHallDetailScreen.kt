package com.example.ui.halls

import com.example.ui.cms.MokText

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.auth.MusicHallsApiClient
import com.example.auth.MusicHallsGuestStore
import com.example.data.model.PortalAuthSession
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.MokProgressiveVideoPlayer
import com.example.ui.theme.CreamBg
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.WarmWhite
import kotlinx.coroutines.launch

@Composable
fun MusicHallDetailScreen(
    hallId: String,
    portalSession: PortalAuthSession,
    onBack: () -> Unit,
    onOpenLive: (hallId: String, liveId: String, isHost: Boolean) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val bearerToken = portalSession.token.takeIf { portalSession.authenticated }.orEmpty()
    var guestIdentity by remember { mutableStateOf(MusicHallsGuestStore.load(context)) }
    val activeGuestToken = guestIdentity?.guestToken.orEmpty()

    var detail by remember(hallId) { mutableStateOf<MusicHallDetailPayload?>(null) }
    var isLoading by remember(hallId) { mutableStateOf(true) }
    var errorMsg by remember(hallId) { mutableStateOf<String?>(null) }
    var playingVideoId by remember { mutableStateOf<String?>(null) }

    // Social sheets & modals
    var commentTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) } // targetType, targetId, title
    var commentsList by remember { mutableStateOf<List<MusicHallComment>>(emptyList()) }
    var commentsLoading by remember { mutableStateOf(false) }
    var commentsError by remember { mutableStateOf<String?>(null) }
    var pendingGuestAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    // Admin dialogs
    var showEditHall by remember { mutableStateOf(false) }
    var showAddEvent by remember { mutableStateOf(false) }
    var showPublishVideo by remember { mutableStateOf(false) }
    var showSchedule by remember { mutableStateOf(false) }
    var showStartLive by remember { mutableStateOf(false) }
    var showAnalytics by remember { mutableStateOf(false) }
    var analyticsData by remember { mutableStateOf<MusicHallAnalytics?>(null) }
    var analyticsLoading by remember { mutableStateOf(false) }
    var dialogSubmitting by remember { mutableStateOf(false) }

    fun reload(trackView: Boolean = false) {
        scope.launch {
            if (detail == null) isLoading = true
            errorMsg = null
            MusicHallsApiClient.getHallDetail(hallId, bearerToken, activeGuestToken, trackView)
                .onSuccess {
                    detail = it
                    isLoading = false
                }
                .onFailure {
                    errorMsg = it.message ?: "خطا در بارگذاری اطلاعات تالار"
                    isLoading = false
                }
        }
    }

    LaunchedEffect(hallId, bearerToken) { reload(trackView = true) }

    fun loadComments(targetType: String, targetId: String) {
        scope.launch {
            commentsLoading = true
            commentsError = null
            MusicHallsApiClient.listComments(hallId, targetType, targetId, bearerToken, activeGuestToken)
                .onSuccess {
                    commentsList = it
                    commentsLoading = false
                }
                .onFailure {
                    commentsError = it.message ?: "بارگذاری دیدگاه‌ها ناموفق بود."
                    commentsLoading = false
                }
        }
    }

    fun requireCommentActor(block: () -> Unit) {
        if (portalSession.authenticated || guestIdentity != null) {
            block()
        } else {
            pendingGuestAction = block
        }
    }

    fun shareVideo(video: MusicHallVideo) {
        val url = video.shareUrl.ifBlank { "${MusicHallsApiClient.baseUrl()}/halls/$hallId/videos/${video.mediaId}" }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, video.title)
            putExtra(Intent.EXTRA_TEXT, "${video.title}\n$url")
        }
        runCatching { context.startActivity(Intent.createChooser(sendIntent, "اشتراک‌گذاری ویدیو")) }
        scope.launch { MusicHallsApiClient.trackVideoMetric(hallId, video.mediaId, "share") }
    }

    fun copyLink(text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("mok_hall_link", text))
        scope.launch { snackbarHostState.showSnackbar("لینک کپی شد.") }
    }

    ProvideLiveHallsTheme(LiveHallsThemeHolder.current) {
        val hallTheme = LocalLiveHallsTheme.current
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Scaffold(
                containerColor = hallTheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                when {
                    isLoading && detail == null -> {
                        CircularProgressIndicator(
                            color = GoldLight,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    errorMsg != null && detail == null -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center).padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MokText(errorMsg.orEmpty(), color = WarmWhite)
                            Button(onClick = { reload(false) }) { MokText("تلاش مجدد") }
                        }
                    }
                    detail != null -> {
                        val d = detail!!
                        val hall = d.hall
                        val canManage = d.canManage || (portalSession.isAdminSession && portalSession.hasPermission("VENUES"))

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("music_hall_detail_list"),
                            contentPadding = PaddingValues(bottom = 36.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Hero Cover Header
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(280.dp)
                                        .background(MokDeepNavy)
                                ) {
                                    if (hall.coverImageUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = hall.coverImageUrl,
                                            contentDescription = hall.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.linearGradient(listOf(MokRoyalNavy, MokMidnight, Color(0xFF422A12)))
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Stadium, null, tint = GoldLight.copy(alpha = 0.4f), modifier = Modifier.size(92.dp))
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color.Black.copy(alpha = 0.55f),
                                                        Color.Transparent,
                                                        MokMidnight
                                                    )
                                                )
                                            )
                                    )
                                    // Top controls
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .statusBarsPadding()
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = onBack,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.42f))
                                                .testTag("music_hall_back_btn")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = WarmWhite)
                                        }
                                        IconButton(
                                            onClick = {
                                                copyLink("${MusicHallsApiClient.baseUrl()}/halls/${hall.hallId}")
                                            },
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.42f))
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = "اشتراک‌گذاری تالار", tint = GoldLight)
                                        }
                                    }

                                    // Bottom hero title & stats
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            MokText(
                                                text = hall.name,
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = WarmWhite,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (hall.isActuallyLive) {
                                                Surface(
                                                    color = LiveBadgeDangerRed,
                                                    shape = RoundedCornerShape(50),
                                                    border = BorderStroke(1.dp, hallTheme.semanticLiveRing)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(7.dp)
                                                                .clip(CircleShape)
                                                                .background(hallTheme.semanticLiveRing)
                                                        )
                                                        MokText("زنده", style = MaterialTheme.typography.labelSmall, color = WarmWhite)
                                                    }
                                                }
                                            } else {
                                                val badgeLabel = hallLifecycleBadgeFa(hall.lifecycleState)
                                                val badgeBg = when (hall.lifecycleState) {
                                                    HallLifecycleState.CANCELLED -> Color(0xFF7F1D1D)
                                                    HallLifecycleState.FINISHED -> Color(0xFF334155)
                                                    HallLifecycleState.COUNTDOWN, HallLifecycleState.SCHEDULED -> hallTheme.surface
                                                    else -> Color(0xFF1F2937)
                                                }
                                                Surface(
                                                    color = badgeBg,
                                                    shape = RoundedCornerShape(50),
                                                    border = BorderStroke(1.dp, hallTheme.border)
                                                ) {
                                                    MokText(
                                                        badgeLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (hall.lifecycleState.isScheduledOrCountdown) hallTheme.primaryAccent else CreamBg,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (hall.displayEventType.isNotBlank()) {
                                            MokText(hall.displayEventType, style = MaterialTheme.typography.bodyMedium, color = hallTheme.secondaryAccent)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Icon(Icons.Default.Visibility, null, tint = GoldLight, modifier = Modifier.size(16.dp))
                                                    MokText(formatCompactCount(hall.viewsCount), color = CreamBg, style = MaterialTheme.typography.labelMedium)
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Icon(Icons.Default.Groups, null, tint = GoldLight, modifier = Modifier.size(16.dp))
                                                    MokText("${hall.followersCount} دنبال‌کننده", color = CreamBg, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                            Button(
                                                onClick = {
                                                    scope.launch {
                                                        MusicHallsApiClient.toggleFollow(hall.hallId, bearerToken, activeGuestToken)
                                                            .onSuccess { (following, count) ->
                                                                detail = d.copy(hall = hall.copy(isFollowing = following, followersCount = count))
                                                            }
                                                            .onFailure {
                                                                snackbarHostState.showSnackbar(it.message ?: "خطا در دنبال کردن")
                                                            }
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (hall.isFollowing) MokRoyalNavy else GoldAccent,
                                                    contentColor = if (hall.isFollowing) GoldLight else MokMidnight
                                                ),
                                                border = if (hall.isFollowing) BorderStroke(1.dp, GoldLight) else null,
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("hall_follow_btn")
                                            ) {
                                                Icon(Icons.Default.NotificationsActive, null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                MokText(if (hall.isFollowing) "دنبال می‌کنید" else "دنبال کردن")
                                            }
                                        }
                                    }
                                }
                            }

                            // Active LIVE Banner (strictly gated on authoritative LIVE state)
                            val activeLive = if (hall.isActuallyLive) hall.activeLive else null
                            if (activeLive != null) {
                                item {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                            .clickable { onOpenLive(hall.hallId, activeLive.liveId, canManage) }
                                            .testTag("hall_active_live_banner"),
                                        shape = RoundedCornerShape(18.dp),
                                        color = hallTheme.cardBackground,
                                        border = BorderStroke(1.5.dp, hallTheme.semanticLiveRing)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(CircleShape)
                                                    .background(LiveBadgeDangerRed),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Videocam, null, tint = WarmWhite)
                                            }
                                            Column(Modifier.weight(1f)) {
                                                MokText("هم‌اکنون در حال پخش زنده", style = MaterialTheme.typography.labelMedium, color = hallTheme.semanticLiveRing)
                                                MokText(activeLive.title, style = MaterialTheme.typography.titleSmall, color = hallTheme.textPrimary)
                                                MokText("${formatPersianCount(activeLive.viewerCount)} بیننده آنلاین", style = MaterialTheme.typography.labelSmall, color = hallTheme.textSecondary)
                                            }
                                            Surface(
                                                color = hallTheme.buttonBackground,
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                MokText(
                                                    "ورود",
                                                    color = hallTheme.buttonText,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else if (hall.lifecycleState.isClosedOrEnded) {
                                item {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                            .testTag("hall_status_notice_banner"),
                                        shape = RoundedCornerShape(16.dp),
                                        color = hallTheme.cardBackground,
                                        border = BorderStroke(1.dp, hallTheme.border)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(Icons.Default.EventBusy, null, tint = hallTheme.primaryAccent)
                                            MokText(
                                                text = hall.closedMessage.ifBlank {
                                                    when (hall.lifecycleState) {
                                                        HallLifecycleState.CANCELLED -> "این مراسم لغو شده است."
                                                        HallLifecycleState.FINISHED -> "پخش زنده این تالار به پایان رسیده است."
                                                        HallLifecycleState.ARCHIVED -> "این تالار آرشیو شده است."
                                                        else -> "این تالار در حال حاضر غیرفعال است."
                                                    }
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = hallTheme.textSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            // Per-hall Countdown Card (never auto-grants live access; re-queries authoritative backend)
                            val activeSchedule = hall.activeSchedule ?: d.schedules.firstOrNull { !it.isUnlocked && it.status.equals("SCHEDULED", true) }
                            if (activeSchedule != null && !hall.isActuallyLive && !hall.lifecycleState.isClosedOrEnded) {
                                item {
                                    MusicHallCountdownCard(
                                        hallName = hall.name,
                                        coverImageUrl = hall.coverImageUrl,
                                        schedule = activeSchedule,
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        onAutoOpened = { _, _ -> reload(false) },
                                        onOpenNowClick = { reload(false) }
                                    )
                                }
                            }

                            // Admin Quick Controls
                            if (canManage) {
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AdminPillButton("ویرایش", Icons.Default.Edit) { showEditHall = true }
                                        AdminPillButton("شروع لایو", Icons.Default.VideoCall, accent = Color(0xFFB31B2C)) { showStartLive = true }
                                        AdminPillButton("انتشار ویدیو", Icons.Default.PlayCircleOutline) { showPublishVideo = true }
                                        AdminPillButton("افزودن برنامه", Icons.Default.CalendarMonth) { showAddEvent = true }
                                        AdminPillButton("زمان‌بندی", Icons.Default.Schedule) { showSchedule = true }
                                        AdminPillButton("آمار و گزارش", Icons.Default.Analytics) {
                                            showAnalytics = true
                                            analyticsLoading = true
                                            scope.launch {
                                                MusicHallsApiClient.fetchAnalytics(bearerToken, hall.hallId)
                                                    .onSuccess { analyticsData = it; analyticsLoading = false }
                                                    .onFailure { analyticsLoading = false }
                                            }
                                        }
                                    }
                                }
                            }

                            // Gallery Carousel (swipeable album with fullscreen viewer; hides counter on single image)
                            if (hall.galleryUrls.isNotEmpty()) {
                                item {
                                    MokText(
                                        text = "گالری تصاویر",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = GoldLight,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                                item {
                                    com.example.ui.components.social.AlbumCarousel(
                                        imageUrls = hall.galleryUrls,
                                        contentDescription = hall.name,
                                        aspectRatio = 16f / 10f,
                                        cornerRadius = 18.dp,
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        testTagPrefix = "hall_gallery_carousel"
                                    )
                                }
                            }

                            // About / History / Contact Info Card
                            item {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    color = MokDeepNavy,
                                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.3f))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        MokText("معرفی و مشخصات تالار", style = MaterialTheme.typography.titleMedium, color = GoldLight)
                                        if (hall.fullDescription.isNotBlank()) {
                                            MokText(hall.fullDescription, style = MaterialTheme.typography.bodyMedium, color = CreamBg, lineHeight = 22.sp)
                                        }
                                        if (hall.history.isNotBlank()) {
                                            MokText("تاریخچه", style = MaterialTheme.typography.labelLarge, color = GoldLight)
                                            MokText(hall.history, style = MaterialTheme.typography.bodySmall, color = CreamBg.copy(alpha = 0.85f), lineHeight = 20.sp)
                                        }
                                        if (hall.musicGenres.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                hall.musicGenres.forEach { g ->
                                                    FilterChip(
                                                        selected = true,
                                                        onClick = {},
                                                        label = { MokText(g) },
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = MokRoyalNavy,
                                                            selectedLabelColor = GoldLight
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                        if (hall.displayLocation.isNotBlank()) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(Icons.Default.LocationOn, null, tint = hallTheme.primaryAccent, modifier = Modifier.size(18.dp))
                                                MokText(hall.displayLocation, style = MaterialTheme.typography.bodySmall, color = hallTheme.textPrimary)
                                            }
                                        }
                                        if (hall.displayTimeRange.isNotBlank()) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(Icons.Default.Schedule, null, tint = hallTheme.primaryAccent, modifier = Modifier.size(18.dp))
                                                MokText(hall.displayTimeRange, style = MaterialTheme.typography.bodySmall, color = hallTheme.textPrimary)
                                            }
                                        }
                                        if (hall.performerName.isNotBlank()) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                if (hall.performerImageUrl.isNotBlank()) {
                                                    AsyncImage(
                                                        model = hall.performerImageUrl,
                                                        contentDescription = hall.performerName,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.size(28.dp).clip(CircleShape)
                                                    )
                                                } else {
                                                    Icon(Icons.Default.Person, null, tint = hallTheme.primaryAccent, modifier = Modifier.size(18.dp))
                                                }
                                                MokText("هنرمند / مجری: ${hall.performerName}", style = MaterialTheme.typography.bodySmall, color = hallTheme.textPrimary)
                                            }
                                        }
                                        if (hall.phone.isNotBlank() || hall.capacity > 0) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                                if (hall.phone.isNotBlank()) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                        Icon(Icons.Default.Phone, null, tint = hallTheme.primaryAccent, modifier = Modifier.size(16.dp))
                                                        MokText(hall.phone, style = MaterialTheme.typography.bodySmall, color = hallTheme.textPrimary)
                                                    }
                                                }
                                                if (hall.capacity > 0) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                        Icon(Icons.Default.Groups, null, tint = hallTheme.primaryAccent, modifier = Modifier.size(16.dp))
                                                        MokText("ظرفیت ${formatPersianCount(hall.capacity)} نفر", style = MaterialTheme.typography.bodySmall, color = hallTheme.textPrimary)
                                                    }
                                                }
                                            }
                                        }
                                        if (hall.externalLinks.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                hall.externalLinks.forEach { link ->
                                                    val safeUrl = link.url.trim()
                                                    if (safeUrl.startsWith("https://") || safeUrl.startsWith("http://")) {
                                                        OutlinedButton(
                                                            onClick = {
                                                                runCatching {
                                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
                                                                }
                                                            },
                                                            border = BorderStroke(1.dp, hallTheme.primaryAccent.copy(alpha = 0.55f)),
                                                            shape = RoundedCornerShape(50),
                                                            modifier = Modifier.heightIn(min = 48.dp)
                                                        ) {
                                                            Icon(Icons.Default.OpenInNew, contentDescription = null, tint = hallTheme.secondaryAccent, modifier = Modifier.size(15.dp))
                                                            Spacer(Modifier.width(4.dp))
                                                            MokText(link.label.ifBlank { "لینک" }, color = hallTheme.secondaryAccent, style = MaterialTheme.typography.labelMedium)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Upcoming Events
                            if (d.events.isNotEmpty()) {
                                item {
                                    MokText(
                                        text = "برنامه‌ها و رویدادهای آینده",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = GoldLight,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                                items(d.events, key = { "ev_${it.eventId}" }) { ev ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                        shape = RoundedCornerShape(16.dp),
                                        color = MokRoyalNavy.copy(alpha = 0.72f),
                                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.28f))
                                    ) {
                                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(58.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MokMidnight),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (ev.promoImageUrl.isNotBlank()) {
                                                    AsyncImage(model = ev.promoImageUrl, contentDescription = ev.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                } else {
                                                    Icon(Icons.Default.CalendarMonth, null, tint = GoldLight)
                                                }
                                            }
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                MokText(ev.title, style = MaterialTheme.typography.titleSmall, color = WarmWhite)
                                                MokText("${ev.eventDate} • ${ev.startTime}${if (ev.endTime.isNotBlank()) " تا ${ev.endTime}" else ""}", style = MaterialTheme.typography.labelSmall, color = GoldLight)
                                                if (ev.description.isNotBlank()) MokText(ev.description, style = MaterialTheme.typography.bodySmall, color = CreamBg.copy(alpha = 0.8f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }

                            // Published Videos (Instagram-Reels style interactions)
                            item {
                                MokText(
                                    text = "ویدیوهای منتشرشده (${d.videos.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = GoldLight,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                            if (d.videos.isEmpty()) {
                                item {
                                    MokText(
                                        text = "هنوز ویدیویی برای این تالار منتشر نشده است.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CreamBg.copy(alpha = 0.65f),
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            } else {
                                items(d.videos, key = { "vid_${it.mediaId}" }) { video ->
                                    HallVideoSocialCard(
                                        video = video,
                                        isPlaying = playingVideoId == video.mediaId,
                                        bearerToken = bearerToken,
                                        onPlayToggle = {
                                            playingVideoId = if (playingVideoId == video.mediaId) null else video.mediaId
                                            scope.launch { MusicHallsApiClient.trackVideoMetric(hall.hallId, video.mediaId, "view") }
                                        },
                                        onLike = {
                                            scope.launch {
                                                MusicHallsApiClient.toggleLike(hall.hallId, "VIDEO", video.mediaId, bearerToken, activeGuestToken)
                                                    .onSuccess { (liked, count) ->
                                                        detail = d.copy(videos = d.videos.map {
                                                            if (it.mediaId == video.mediaId) it.copy(isLiked = liked, likesCount = count) else it
                                                        })
                                                    }
                                            }
                                        },
                                        onDoubleTapLike = {
                                            if (!video.isLiked) {
                                                scope.launch {
                                                    MusicHallsApiClient.toggleLike(hall.hallId, "VIDEO", video.mediaId, bearerToken, activeGuestToken)
                                                        .onSuccess { (liked, count) ->
                                                            detail = d.copy(videos = d.videos.map {
                                                                if (it.mediaId == video.mediaId) it.copy(isLiked = liked, likesCount = count) else it
                                                            })
                                                        }
                                                }
                                            }
                                        },
                                        onComment = {
                                            commentTarget = Triple("VIDEO", video.mediaId, video.title)
                                            loadComments("VIDEO", video.mediaId)
                                        },
                                        onShare = { shareVideo(video) },
                                        onCopyLink = {
                                            copyLink(video.shareUrl.ifBlank { "${MusicHallsApiClient.baseUrl()}/halls/$hallId/videos/${video.mediaId}" })
                                        }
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

    // Comments Bottom Sheet
    val cTarget = commentTarget
    if (cTarget != null) {
        val (tType, tId, tTitle) = cTarget
        MokHallCommentsBottomSheet(
            title = tTitle,
            comments = commentsList,
            isLoading = commentsLoading,
            errorText = commentsError,
            canModerate = detail?.canManage == true || (portalSession.isAdminSession && portalSession.hasPermission("VENUES")),
            currentDisplayName = if (portalSession.authenticated) portalSession.displayName else guestIdentity?.displayName.orEmpty(),
            onDismiss = { commentTarget = null },
            onRefresh = { loadComments(tType, tId) },
            onSubmitComment = { body, parentId, onDone ->
                requireCommentActor {
                    scope.launch {
                        val gTok = guestIdentity?.guestToken.orEmpty()
                        MusicHallsApiClient.postComment(hallId, tType, tId, body, parentId, bearerToken, gTok)
                            .onSuccess { newComment ->
                                commentsList = commentsList + newComment
                                onDone(true)
                                detail?.let { cur ->
                                    detail = cur.copy(videos = cur.videos.map {
                                        if (it.mediaId == tId) it.copy(commentsCount = it.commentsCount + 1) else it
                                    })
                                }
                            }
                            .onFailure {
                                onDone(false)
                                snackbarHostState.showSnackbar(it.message ?: "ارسال دیدگاه ناموفق بود.")
                            }
                    }
                }
            },
            onToggleCommentLike = { c ->
                scope.launch {
                    MusicHallsApiClient.toggleLike(hallId, "COMMENT", c.commentId, bearerToken, activeGuestToken)
                        .onSuccess { (liked, count) ->
                            commentsList = commentsList.map {
                                if (it.commentId == c.commentId) it.copy(isLiked = liked, likesCount = count) else it
                            }
                        }
                }
            },
            onDeleteComment = { c ->
                scope.launch {
                    val isMod = detail?.canManage == true || (portalSession.isAdminSession && portalSession.hasPermission("VENUES"))
                    val res = if (isMod) {
                        MusicHallsApiClient.deleteComment(bearerToken, hallId, c.commentId)
                    } else {
                        MusicHallsApiClient.deleteOwnComment(hallId, c.commentId, bearerToken, activeGuestToken)
                    }
                    res.onSuccess {
                        commentsList = commentsList.filterNot { it.commentId == c.commentId }
                    }.onFailure {
                        snackbarHostState.showSnackbar(it.message ?: "حذف دیدگاه ناموفق بود.")
                    }
                }
            },
            currentAvatarUrl = if (portalSession.authenticated) portalSession.avatarUrl else "",
            onReportComment = { c ->
                scope.launch {
                    MusicHallsApiClient.reportComment(hallId, c.commentId, "محتوای نامناسب", bearerToken, activeGuestToken)
                        .onSuccess { snackbarHostState.showSnackbar("گزارش شما ثبت شد.") }
                }
            },
            onBlockUser = { c ->
                scope.launch {
                    MusicHallsApiClient.setBlock(bearerToken, hallId, commentId = c.commentId, active = true, reason = "مسدودسازی توسط مدیر تالار")
                        .onSuccess { snackbarHostState.showSnackbar("کاربر مسدود شد.") }
                }
            }
        )
    }

    // Guest Identity Modal (shown seamlessly only when an unauthenticated user submits a comment)
    if (pendingGuestAction != null) {
        MokGuestIdentityDialog(
            onDismiss = { pendingGuestAction = null },
            onAuthenticated = { identity ->
                guestIdentity = identity
                val action = pendingGuestAction
                pendingGuestAction = null
                action?.invoke()
            }
        )
    }

    // Admin Dialogs
    if (showEditHall && detail != null) {
        MusicHallEditorDialog(
            initial = detail!!.hall,
            isSubmitting = dialogSubmitting,
            onDismiss = { showEditHall = false },
            onSave = { updated ->
                dialogSubmitting = true
                scope.launch {
                    MusicHallsApiClient.saveHall(bearerToken, updated)
                        .onSuccess { dialogSubmitting = false; showEditHall = false; reload(false) }
                        .onFailure { dialogSubmitting = false; snackbarHostState.showSnackbar(it.message ?: "خطا") }
                }
            }
        )
    }
    if (showAddEvent) {
        MusicHallEventEditorDialog(
            hallId = hallId,
            isSubmitting = dialogSubmitting,
            onDismiss = { showAddEvent = false },
            onSave = { ev ->
                dialogSubmitting = true
                scope.launch {
                    MusicHallsApiClient.saveEvent(bearerToken, hallId, ev)
                        .onSuccess { dialogSubmitting = false; showAddEvent = false; reload(false) }
                        .onFailure { dialogSubmitting = false; snackbarHostState.showSnackbar(it.message ?: "خطا") }
                }
            }
        )
    }
    if (showPublishVideo) {
        MusicHallVideoPublishDialog(
            hallId = hallId,
            isSubmitting = dialogSubmitting,
            onDismiss = { showPublishVideo = false },
            onPublish = { v ->
                dialogSubmitting = true
                scope.launch {
                    MusicHallsApiClient.publishVideo(bearerToken, hallId, v)
                        .onSuccess { dialogSubmitting = false; showPublishVideo = false; reload(false) }
                        .onFailure { dialogSubmitting = false; snackbarHostState.showSnackbar(it.message ?: "خطا") }
                }
            }
        )
    }
    if (showSchedule) {
        MusicHallScheduleDialog(
            hallId = hallId,
            initial = detail?.hall?.activeSchedule,
            isSubmitting = dialogSubmitting,
            onDismiss = { showSchedule = false },
            onSave = { sch ->
                dialogSubmitting = true
                scope.launch {
                    MusicHallsApiClient.saveSchedule(bearerToken, hallId, sch)
                        .onSuccess { dialogSubmitting = false; showSchedule = false; reload(false) }
                        .onFailure { dialogSubmitting = false; snackbarHostState.showSnackbar(it.message ?: "خطا") }
                }
            }
        )
    }
    if (showStartLive && detail != null) {
        MusicHallStartLiveDialog(
            hallName = detail!!.hall.name,
            isSubmitting = dialogSubmitting,
            onDismiss = { showStartLive = false },
            onStart = { title, commentsEnabled ->
                dialogSubmitting = true
                scope.launch {
                    MusicHallsApiClient.startLive(bearerToken, hallId, title, commentsEnabled)
                        .onSuccess { payload ->
                            dialogSubmitting = false
                            showStartLive = false
                            onOpenLive(hallId, payload.live.liveId, true)
                        }
                        .onFailure { dialogSubmitting = false; snackbarHostState.showSnackbar(it.message ?: "شروع لایو ناموفق بود.") }
                }
            }
        )
    }
    if (showAnalytics && detail != null) {
        MusicHallAnalyticsSheet(
            hallName = detail!!.hall.name,
            analytics = analyticsData,
            isLoading = analyticsLoading,
            onDismiss = { showAnalytics = false },
            onRefresh = {
                analyticsLoading = true
                scope.launch {
                    MusicHallsApiClient.fetchAnalytics(bearerToken, hallId)
                        .onSuccess { analyticsData = it; analyticsLoading = false }
                        .onFailure { analyticsLoading = false }
                }
            },
            onDeleteComment = { cid ->
                scope.launch {
                    MusicHallsApiClient.deleteComment(bearerToken, hallId, cid).onSuccess {
                        MusicHallsApiClient.fetchAnalytics(bearerToken, hallId).onSuccess { analyticsData = it }
                    }
                }
            },
            onUnblockActor = { actorKey ->
                scope.launch {
                    MusicHallsApiClient.setBlock(bearerToken, hallId, actorKey = actorKey, active = false).onSuccess {
                        MusicHallsApiClient.fetchAnalytics(bearerToken, hallId).onSuccess { analyticsData = it }
                    }
                }
            }
        )
    }
}

private fun hallLifecycleBadgeFa(state: HallLifecycleState): String = when (state) {
    HallLifecycleState.LIVE -> "زنده"
    HallLifecycleState.COUNTDOWN -> "شمارش معکوس"
    HallLifecycleState.SCHEDULED -> "زمان‌بندی‌شده"
    HallLifecycleState.OPEN -> "آماده و فعال"
    HallLifecycleState.FINISHED -> "پایان‌یافته"
    HallLifecycleState.CANCELLED -> "لغوشده"
    HallLifecycleState.ARCHIVED -> "آرشیوشده"
    HallLifecycleState.INACTIVE -> "غیرفعال"
}

@Composable
private fun AdminPillButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color = MokRoyalNavy,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = WarmWhite),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(50),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Icon(icon, null, modifier = Modifier.size(17.dp), tint = GoldLight)
        Spacer(Modifier.width(5.dp))
        MokText(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun HallVideoSocialCard(
    video: MusicHallVideo,
    isPlaying: Boolean,
    bearerToken: String,
    onPlayToggle: () -> Unit,
    onLike: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onComment: () -> Unit,
    onShare: () -> Unit,
    onCopyLink: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("hall_video_card_${video.mediaId}"),
        shape = RoundedCornerShape(20.dp),
        color = MokDeepNavy,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.32f)),
        shadowElevation = 6.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            DoubleTapHeartBurstOverlay(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black),
                onDoubleTapLike = onDoubleTapLike
            ) {
                if (isPlaying) {
                    MokProgressiveVideoPlayer(
                        videoUrl = video.videoUrl,
                        authToken = bearerToken,
                        autoPlay = true,
                        videoId = video.mediaId.ifBlank { video.catalogMediaId },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(onClick = onPlayToggle)
                    ) {
                        if (video.coverUrl.isNotBlank()) {
                            AsyncImage(
                                model = video.coverUrl,
                                contentDescription = video.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(MokMidnight.copy(alpha = 0.78f))
                                    .border(1.5.dp, MetallicGoldBrush, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.PlayCircleOutline, contentDescription = "پخش ویدیو", tint = GoldLight, modifier = Modifier.size(34.dp))
                            }
                        }
                    }
                }
            }
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                MokText(video.title, style = MaterialTheme.typography.titleSmall, color = WarmWhite, fontWeight = FontWeight.Medium)
                if (video.description.isNotBlank()) {
                    MokText(video.description, style = MaterialTheme.typography.bodySmall, color = CreamBg.copy(alpha = 0.78f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            MokSocialActionBar(
                isLiked = video.isLiked,
                likesCount = video.likesCount,
                commentsCount = video.commentsCount,
                sharesCount = video.sharesCount,
                onLike = onLike,
                onComment = onComment,
                onShare = onShare,
                onCopyLink = onCopyLink,
                darkSurface = true,
                mediaIdTag = video.mediaId
            )
        }
    }
}
