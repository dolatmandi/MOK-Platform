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
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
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
import com.example.ui.components.LiveRoomTransitionOverlay
import com.example.ui.components.LiveTransitionMode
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
    onOpenLive: (hallId: String, liveId: String, isHost: Boolean, skipEntryAnimation: Boolean) -> Unit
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
    var showHallThemeEditor by remember { mutableStateOf(false) }
    var hallThemeSaving by remember { mutableStateOf(false) }
    var hallThemeError by remember { mutableStateOf<String?>(null) }
    var analyticsData by remember { mutableStateOf<MusicHallAnalytics?>(null) }
    var analyticsLoading by remember { mutableStateOf(false) }
    var dialogSubmitting by remember { mutableStateOf(false) }

    // Entry animation gate state (strictly prevents duplicate animation or direct bypass)
    var checkingEntryStatus by remember { mutableStateOf(false) }
    var pendingEntryTarget by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) } // hallId, liveId, isHost
    var notifToggling by remember { mutableStateOf(false) }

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

    fun attemptEnterHall(hallSnapshot: MusicHall, canManage: Boolean) {
        if (checkingEntryStatus || pendingEntryTarget != null) return
        checkingEntryStatus = true
        scope.launch {
            // Step 1: Check authoritative hall active & LIVE status
            val detailResult = MusicHallsApiClient.getHallDetail(hallId, bearerToken, activeGuestToken, trackView = false)
            detailResult
                .onSuccess { freshDetail ->
                    detail = freshDetail
                    val freshHall = freshDetail.hall
                    val live = freshHall.activeLive
                    if (!freshHall.isActuallyLive || live == null) {
                        val msg = freshHall.closedMessage.ifBlank {
                            when (freshHall.lifecycleState) {
                                HallLifecycleState.CANCELLED -> "این مراسم لغو شده است و امکان ورود وجود ندارد."
                                HallLifecycleState.FINISHED -> "پخش زنده این تالار به پایان رسیده است."
                                HallLifecycleState.ARCHIVED -> "این تالار بایگانی شده است."
                                HallLifecycleState.INACTIVE -> "این تالار در حال حاضر غیرفعال است."
                                HallLifecycleState.SCHEDULED, HallLifecycleState.COUNTDOWN ->
                                    "پخش زنده هنوز شروع نشده است. می‌توانید اعلان شروع را فعال کنید."
                                else -> "در حال حاضر پخش زنده‌ای در این تالار فعال نیست."
                            }
                        }
                        snackbarHostState.showSnackbar(msg)
                        checkingEntryStatus = false
                        return@launch
                    }

                    // Step 2: Obtain & verify entry permission (checks block/end status without inflating viewer count)
                    MusicHallsApiClient.joinLive(freshHall.hallId, live.liveId, bearerToken, activeGuestToken)
                        .onSuccess { joinCheck ->
                            if (joinCheck.live.status.equals("ENDED", ignoreCase = true)) {
                                snackbarHostState.showSnackbar("این پخش زنده به پایان رسیده است.")
                            } else {
                                // Hand off the validated payload once so MusicHallLiveScreen avoids a redundant POST /join.
                                HallLiveJoinHandoff.put(freshHall.hallId, live.liveId, canManage, joinCheck)
                                // Step 3: Trigger full custom entry animation before opening Live room
                                pendingEntryTarget = Triple(freshHall.hallId, live.liveId, canManage)
                            }
                        }
                        .onFailure { permErr ->
                            snackbarHostState.showSnackbar(
                                permErr.message ?: "دسترسی ورود به پخش زنده تأیید نشد. دوباره تلاش کنید."
                            )
                        }
                }
                .onFailure { err ->
                    snackbarHostState.showSnackbar(err.message ?: "بررسی وضعیت تالار ناموفق بود. دوباره تلاش کنید.")
                }
            checkingEntryStatus = false
        }
    }

    val effectiveTheme = remember(detail?.hall?.theme, LiveHallsThemeHolder.current) {
        detail?.hall?.theme ?: LiveHallsThemeHolder.current
    }

    CompositionLocalProvider(LocalLiveHallsTheme provides MokHallsLightColors) {
        val hallTheme = LocalLiveHallsTheme.current
        val currentHall = detail?.hall
        val canManageCurrent = detail?.canManage == true ||
            (portalSession.isAdminSession && portalSession.hasPermission("VENUES"))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Scaffold(
                containerColor = hallTheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (currentHall != null && pendingEntryTarget == null) {
                        Surface(
                            color = hallTheme.surface,
                            border = BorderStroke(1.dp, hallTheme.primaryAccent.copy(alpha = 0.55f)),
                            shadowElevation = 6.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val isLiveNow = currentHall.isActuallyLive && currentHall.activeLive != null
                                Button(
                                    onClick = { attemptEnterHall(currentHall, canManageCurrent) },
                                    enabled = !checkingEntryStatus,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isLiveNow) hallTheme.buttonBackground else hallTheme.backgroundSecondary,
                                        contentColor = if (isLiveNow) hallTheme.buttonText else hallTheme.secondaryAccent
                                    ),
                                    border = if (isLiveNow) {
                                        BorderStroke(1.dp, hallTheme.primaryAccent.copy(alpha = 0.85f))
                                    } else {
                                        BorderStroke(1.dp, hallTheme.border)
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("hall_enter_cta_btn")
                                ) {
                                    if (checkingEntryStatus) {
                                        CircularProgressIndicator(
                                            color = if (isLiveNow) hallTheme.buttonText else hallTheme.secondaryAccent,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        MokText("در حال بررسی وضعیت...", fontWeight = FontWeight.Bold)
                                    } else {
                                        Icon(
                                            imageVector = if (isLiveNow) Icons.Default.PlayArrow else Icons.Default.Schedule,
                                            contentDescription = null,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        MokText(
                                            text = if (isLiveNow) "ورود به تالار" else "ورود به تالار (${hallLifecycleBadgeFa(currentHall.lifecycleState)})",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                when {
                    isLoading && detail == null -> {
                        CircularProgressIndicator(
                            color = hallTheme.secondaryAccent,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    errorMsg != null && detail == null -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center).padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MokText(errorMsg.orEmpty(), color = hallTheme.textPrimary)
                            Button(
                                onClick = { reload(false) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = hallTheme.buttonBackground,
                                    contentColor = hallTheme.buttonText
                                ),
                                border = BorderStroke(1.dp, hallTheme.primaryAccent)
                            ) { MokText("تلاش مجدد") }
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
                            contentPadding = PaddingValues(bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Section 1: Hero Identity & Cover Header (supports MOK Signature HTML theme or Motif Canvas)
                            item {
                                val showHtmlHero = effectiveTheme.presetKey.equals("MOK_SIGNATURE", ignoreCase = true) &&
                                    effectiveTheme.mokSignatureEnabled &&
                                    hall.mokSignatureEnabled &&
                                    pendingEntryTarget == null
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(300.dp)
                                        .background(hallTheme.backgroundSecondary)
                                ) {
                                    when {
                                        showHtmlHero -> {
                                            MokSignatureThemeBackground(
                                                respectSystemBars = false,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        hall.coverImageUrl.isNotBlank() -> {
                                            AsyncImage(
                                                model = hall.coverImageUrl,
                                                contentDescription = hall.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        else -> {
                                            ThemeMotifArtCanvas(
                                                motifStyle = effectiveTheme.motifStyle,
                                                colors = hallTheme,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Icon(
                                                Icons.Default.Stadium,
                                                contentDescription = null,
                                                tint = hallTheme.primaryAccent.copy(alpha = 0.28f),
                                                modifier = Modifier
                                                    .size(96.dp)
                                                    .align(Alignment.Center)
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color.Black.copy(alpha = 0.56f),
                                                        Color.Black.copy(alpha = 0.18f),
                                                        Color(0xFF09182B).copy(alpha = 0.90f)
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

                                    // Bottom hero identity, avatar, status badge, intro, follow + notification bell
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(58.dp)
                                                    .clip(CircleShape)
                                                    .border(
                                                        width = if (hall.isActuallyLive) 2.5.dp else 1.5.dp,
                                                        color = if (hall.isActuallyLive) hallTheme.semanticLiveRing else hallTheme.primaryAccent,
                                                        shape = CircleShape
                                                    )
                                                    .padding(2.dp)
                                                    .clip(CircleShape)
                                                    .background(hallTheme.surface),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (hall.coverImageUrl.isNotBlank()) {
                                                    AsyncImage(
                                                        model = hall.coverImageUrl,
                                                        contentDescription = hall.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                                                    )
                                                } else {
                                                    Icon(Icons.Default.Stadium, null, tint = hallTheme.primaryAccent, modifier = Modifier.size(28.dp))
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    MokText(
                                                        text = hall.name,
                                                        style = MaterialTheme.typography.headlineSmall,
                                                        color = WarmWhite,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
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
                                                                MokText("زنده", style = MaterialTheme.typography.labelSmall, color = WarmWhite, fontWeight = FontWeight.Bold)
                                                            }
                                                        }
                                                    } else {
                                                        val badgeLabel = hallLifecycleBadgeFa(hall.lifecycleState)
                                                        val badgeBg = when (hall.lifecycleState) {
                                                            HallLifecycleState.CANCELLED -> Color(0xFF7F1D1D)
                                                            HallLifecycleState.FINISHED -> Color(0xFF334155)
                                                            HallLifecycleState.COUNTDOWN, HallLifecycleState.SCHEDULED -> Color(0xFF102542).copy(alpha = 0.92f)
                                                            else -> Color(0xFF1F2937)
                                                        }
                                                        Surface(
                                                            color = badgeBg,
                                                            shape = RoundedCornerShape(50),
                                                            border = BorderStroke(1.dp, hallTheme.primaryAccent.copy(alpha = 0.65f))
                                                        ) {
                                                            MokText(
                                                                badgeLabel,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (hall.lifecycleState.isScheduledOrCountdown) GoldLight else CreamBg,
                                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                if (hall.introTitle.isNotBlank()) {
                                                    MokText(
                                                        hall.introTitle,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = GoldLight,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                } else if (hall.displayEventType.isNotBlank()) {
                                                    MokText(hall.displayEventType, style = MaterialTheme.typography.bodySmall, color = GoldLight)
                                                }
                                                if (hall.isActuallyLive && hall.activeLive != null) {
                                                    MokText(
                                                        "${formatPersianCount(hall.activeLive.viewerCount)} بیننده آنلاین",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = hallTheme.semanticLiveRing,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                        // Section 3: Follow / Unfollow + Notification Bell Toggle
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Icon(Icons.Default.Visibility, null, tint = hallTheme.primaryAccent, modifier = Modifier.size(16.dp))
                                                    MokText(formatCompactCount(hall.viewsCount), color = CreamBg, style = MaterialTheme.typography.labelMedium)
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Icon(Icons.Default.Groups, null, tint = hallTheme.primaryAccent, modifier = Modifier.size(16.dp))
                                                    MokText("${formatPersianCount(hall.followersCount)} دنبال‌کننده", color = CreamBg, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (hall.isFollowing) {
                                                    IconButton(
                                                        enabled = !notifToggling,
                                                        onClick = {
                                                            notifToggling = true
                                                            val nextEnabled = !hall.notificationsEnabled
                                                            scope.launch {
                                                                MusicHallsApiClient.setFollowNotifications(
                                                                    hallId = hall.hallId,
                                                                    enabled = nextEnabled,
                                                                    token = bearerToken,
                                                                    guestToken = activeGuestToken
                                                                ).onSuccess { (following, enabled) ->
                                                                    detail = d.copy(
                                                                        hall = hall.copy(
                                                                            isFollowing = following,
                                                                            notificationsEnabled = enabled
                                                                        )
                                                                    )
                                                                    snackbarHostState.showSnackbar(
                                                                        if (enabled) "اعلان شروع پخش زنده فعال شد."
                                                                        else "اعلان شروع پخش زنده غیرفعال شد."
                                                                    )
                                                                }.onFailure {
                                                                    snackbarHostState.showSnackbar(it.message ?: "خطا در تغییر تنظیمات اعلان")
                                                                }
                                                                notifToggling = false
                                                            }
                                                        },
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (hall.notificationsEnabled) hallTheme.primaryAccent.copy(alpha = 0.25f)
                                                                else Color(0xFF09182B).copy(alpha = 0.72f)
                                                            )
                                                            .border(
                                                                1.dp,
                                                                if (hall.notificationsEnabled) hallTheme.primaryAccent else Color.White.copy(alpha = 0.35f),
                                                                CircleShape
                                                            )
                                                            .testTag("hall_notification_bell_btn")
                                                    ) {
                                                        Icon(
                                                            imageVector = if (hall.notificationsEnabled) {
                                                                Icons.Default.NotificationsActive
                                                            } else {
                                                                Icons.Default.NotificationsOff
                                                            },
                                                            contentDescription = if (hall.notificationsEnabled) {
                                                                "غیرفعال‌سازی اعلان لایو"
                                                            } else {
                                                                "فعال‌سازی اعلان لایو"
                                                            },
                                                            tint = if (hall.notificationsEnabled) GoldLight else CreamBg
                                                        )
                                                    }
                                                }
                                                Button(
                                                    onClick = {
                                                        scope.launch {
                                                            MusicHallsApiClient.toggleFollow(hall.hallId, bearerToken, activeGuestToken)
                                                                .onSuccess { (following, count) ->
                                                                    detail = d.copy(
                                                                        hall = hall.copy(
                                                                            isFollowing = following,
                                                                            followersCount = count,
                                                                            notificationsEnabled = if (following) true else false
                                                                        )
                                                                    )
                                                                    snackbarHostState.showSnackbar(
                                                                        if (following) "تالار دنبال شد و اعلان شروع لایو فعال است."
                                                                        else "دنبال کردن تالار لغو شد."
                                                                    )
                                                                }
                                                                .onFailure {
                                                                    snackbarHostState.showSnackbar(it.message ?: "خطا در دنبال کردن")
                                                                }
                                                        }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = if (hall.isFollowing) Color(0xFF09182B).copy(alpha = 0.88f) else hallTheme.buttonBackground,
                                                        contentColor = WarmWhite
                                                    ),
                                                    border = BorderStroke(1.dp, hallTheme.primaryAccent.copy(alpha = if (hall.isFollowing) 0.9f else 0.7f)),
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
                            }

                            // Active LIVE Banner (strictly gated on authoritative LIVE state)
                            val activeLive = if (hall.isActuallyLive) hall.activeLive else null
                            if (activeLive != null) {
                                item {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                            .clickable { attemptEnterHall(hall, canManage) }
                                            .testTag("hall_active_live_banner"),
                                        shape = RoundedCornerShape(18.dp),
                                        color = hallTheme.cardBackground,
                                        border = BorderStroke(1.2.dp, Color(0xFF047857)),
                                        shadowElevation = 2.dp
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
                                                MokText("هم‌اکنون در حال پخش زنده", style = MaterialTheme.typography.labelMedium, color = Color(0xFF047857))
                                                MokText(activeLive.title, style = MaterialTheme.typography.titleSmall, color = hallTheme.textPrimary)
                                                MokText("${formatPersianCount(activeLive.viewerCount)} بیننده آنلاین", style = MaterialTheme.typography.labelSmall, color = hallTheme.textSecondary)
                                            }
                                            Surface(
                                                color = hallTheme.buttonBackground,
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, hallTheme.primaryAccent.copy(alpha = 0.7f))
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
                                        AdminPillButton("تم اختصاصی", Icons.Default.Palette) {
                                            hallThemeError = null
                                            showHallThemeEditor = true
                                        }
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

                            // Section 6: Hall Statistics Card (real backend values only)
                            item {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .testTag("hall_stats_card"),
                                    shape = RoundedCornerShape(18.dp),
                                    color = hallTheme.cardBackground,
                                    border = BorderStroke(1.dp, hallTheme.border.copy(alpha = 0.65f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 14.dp, horizontal = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        HallStatTile("دنبال‌کننده", formatPersianCount(hall.followersCount), hallTheme)
                                        HallStatTile("برنامه", formatPersianCount(hall.eventsCount.coerceAtLeast(d.events.size)), hallTheme)
                                        HallStatTile("لایو", formatPersianCount(hall.livesCount), hallTheme)
                                        HallStatTile("بازدید", formatCompactCount(hall.viewsCount), hallTheme)
                                    }
                                }
                            }

                            // Gallery Carousel (swipeable album with fullscreen viewer; hides counter on single image)
                            if (hall.galleryUrls.isNotEmpty()) {
                                item {
                                    MokText(
                                        text = "گالری تصاویر",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = hallTheme.textPrimary,
                                        fontWeight = FontWeight.Bold,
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
                                    color = hallTheme.cardBackground,
                                    border = BorderStroke(1.dp, hallTheme.border)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        MokText("معرفی و مشخصات تالار", style = MaterialTheme.typography.titleMedium, color = hallTheme.secondaryAccent)
                                        if (hall.fullDescription.isNotBlank()) {
                                            MokText(hall.fullDescription, style = MaterialTheme.typography.bodyMedium, color = hallTheme.textPrimary, lineHeight = 22.sp)
                                        }
                                        if (hall.history.isNotBlank()) {
                                            MokText("تاریخچه", style = MaterialTheme.typography.labelLarge, color = hallTheme.secondaryAccent)
                                            MokText(hall.history, style = MaterialTheme.typography.bodySmall, color = hallTheme.textSecondary, lineHeight = 20.sp)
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
                                                        border = FilterChipDefaults.filterChipBorder(
                                                            enabled = true,
                                                            selected = true,
                                                            selectedBorderColor = hallTheme.primaryAccent,
                                                            selectedBorderWidth = 0.8.dp
                                                        ),
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = hallTheme.buttonBackground,
                                                            selectedLabelColor = hallTheme.buttonText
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
                                        if (hall.managerName.isNotBlank()) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(Icons.Default.Person, null, tint = hallTheme.primaryAccent, modifier = Modifier.size(18.dp))
                                                MokText("مدیریت / مسئول: ${hall.managerName}", style = MaterialTheme.typography.bodySmall, color = hallTheme.textPrimary)
                                            }
                                        }
                                        if (hall.createdAt.isNotBlank()) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(Icons.Default.CalendarMonth, null, tint = hallTheme.primaryAccent, modifier = Modifier.size(18.dp))
                                                MokText("تاریخ ثبت در موک: ${toPersianDigits(hall.createdAt.take(10))}", style = MaterialTheme.typography.bodySmall, color = hallTheme.textSecondary)
                                            }
                                        }
                                        if (hall.phone.isNotBlank() || hall.capacity > 0) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                                if (hall.phone.isNotBlank()) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                        Icon(Icons.Default.Phone, null, tint = hallTheme.primaryAccent, modifier = Modifier.size(16.dp))
                                                        MokText(toPersianDigits(hall.phone), style = MaterialTheme.typography.bodySmall, color = hallTheme.textPrimary)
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
                                        color = hallTheme.secondaryAccent,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                                items(d.events, key = { "ev_${it.eventId}" }) { ev ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                        shape = RoundedCornerShape(16.dp),
                                        color = hallTheme.cardBackground,
                                        border = BorderStroke(1.dp, hallTheme.border)
                                    ) {
                                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(58.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(hallTheme.background),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (ev.promoImageUrl.isNotBlank()) {
                                                    AsyncImage(model = ev.promoImageUrl, contentDescription = ev.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                } else {
                                                    Icon(Icons.Default.CalendarMonth, null, tint = hallTheme.primaryAccent)
                                                }
                                            }
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                MokText(ev.title, style = MaterialTheme.typography.titleSmall, color = hallTheme.textPrimary)
                                                MokText("${ev.eventDate} • ${ev.startTime}${if (ev.endTime.isNotBlank()) " تا ${ev.endTime}" else ""}", style = MaterialTheme.typography.labelSmall, color = hallTheme.secondaryAccent)
                                                if (ev.description.isNotBlank()) MokText(ev.description, style = MaterialTheme.typography.bodySmall, color = hallTheme.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                                    color = hallTheme.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                            if (d.videos.isEmpty()) {
                                item {
                                    MokText(
                                        text = "هنوز ویدیویی برای این تالار منتشر نشده است.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = hallTheme.textSecondary,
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

    // Full-screen Custom Entry Animation Overlay (plays start-to-end before navigating to Live)
    val entryTarget = pendingEntryTarget
    if (entryTarget != null) {
        val (targetHallId, targetLiveId, targetIsHost) = entryTarget
        LiveRoomTransitionOverlay(
            mode = LiveTransitionMode.ENTRY,
            hallName = detail?.hall?.name.orEmpty(),
            isConnectionReady = true,
            hasConnectionError = false,
            onCompleted = {
                pendingEntryTarget = null
                onOpenLive(targetHallId, targetLiveId, targetIsHost, true)
            },
            onCancelled = {
                pendingEntryTarget = null
            },
            onErrorExit = {
                pendingEntryTarget = null
                scope.launch {
                    snackbarHostState.showSnackbar("اجرای انیمیشن ورود ناموفق بود. لطفاً دوباره تلاش کنید.")
                }
            }
        )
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
            darkSurface = false,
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
                            // Preserve the authoritative Host (canPublish=true) SFU credentials minted by startLive().
                            HallLiveJoinHandoff.put(hallId, payload.live.liveId, true, payload)
                            onOpenLive(hallId, payload.live.liveId, true, false)
                        }
                        .onFailure { dialogSubmitting = false; snackbarHostState.showSnackbar(it.message ?: "شروع لایو ناموفق بود.") }
                }
            }
        )
    }
    if (showHallThemeEditor && detail != null) {
        val hallRef = detail!!.hall
        val dialogTheme = hallRef.theme ?: LiveHallsThemeHolder.current
        LiveHallsThemeEditorDialog(
            currentTheme = dialogTheme,
            isSaving = hallThemeSaving,
            errorMessage = hallThemeError,
            scopeTitle = "تم اختصاصی «${hallRef.name}»",
            isPerHallScope = true,
            onRevertTheme = {
                if (hallThemeSaving) return@LiveHallsThemeEditorDialog
                hallThemeSaving = true
                hallThemeError = null
                scope.launch {
                    MusicHallsApiClient.saveTheme(
                        token = bearerToken,
                        theme = dialogTheme,
                        hallId = hallId,
                        revert = true
                    ).onSuccess {
                        showHallThemeEditor = false
                        reload(false)
                        snackbarHostState.showSnackbar("تم قبلی تالار بازیابی شد.")
                    }.onFailure { err ->
                        hallThemeError = err.message ?: "بازگشت به تم قبلی ناموفق بود."
                    }
                    hallThemeSaving = false
                }
            },
            onResetToGlobal = {
                if (hallThemeSaving) return@LiveHallsThemeEditorDialog
                hallThemeSaving = true
                hallThemeError = null
                scope.launch {
                    MusicHallsApiClient.saveTheme(
                        token = bearerToken,
                        theme = dialogTheme,
                        hallId = hallId,
                        resetToGlobal = true
                    ).onSuccess {
                        showHallThemeEditor = false
                        reload(false)
                        snackbarHostState.showSnackbar("تم تالار به تم سراسری بازنشانی شد.")
                    }.onFailure { err ->
                        hallThemeError = err.message ?: "بازنشانی تم ناموفق بود."
                    }
                    hallThemeSaving = false
                }
            },
            onDismiss = { showHallThemeEditor = false; hallThemeError = null },
            onSaveTheme = { next ->
                if (hallThemeSaving) return@LiveHallsThemeEditorDialog
                hallThemeSaving = true
                hallThemeError = null
                scope.launch {
                    MusicHallsApiClient.saveTheme(
                        token = bearerToken,
                        theme = next,
                        hallId = hallId,
                        mokSignatureEnabled = next.mokSignatureEnabled
                    ).onSuccess {
                        showHallThemeEditor = false
                        reload(false)
                        snackbarHostState.showSnackbar("تم اختصاصی تالار ذخیره شد.")
                    }.onFailure { err ->
                        hallThemeError = err.message ?: "ذخیره تم اختصاصی ناموفق بود."
                    }
                    hallThemeSaving = false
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
    accent: Color = LocalLiveHallsTheme.current.cardBackground,
    onClick: () -> Unit
) {
    val liveTheme = LocalLiveHallsTheme.current
    val isAccentFill = accent != liveTheme.cardBackground
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = accent,
            contentColor = if (isAccentFill) WarmWhite else liveTheme.textPrimary
        ),
        border = BorderStroke(1.dp, liveTheme.primaryAccent.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(50),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Icon(icon, null, modifier = Modifier.size(17.dp), tint = if (isAccentFill) WarmWhite else liveTheme.secondaryAccent)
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
    val liveTheme = LocalLiveHallsTheme.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("hall_video_card_${video.mediaId}"),
        shape = RoundedCornerShape(20.dp),
        color = liveTheme.cardBackground,
        border = BorderStroke(1.dp, liveTheme.border),
        shadowElevation = 2.dp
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
                                    .background(Color(0xFF09182B).copy(alpha = 0.80f))
                                    .border(1.5.dp, liveTheme.primaryAccent, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.PlayCircleOutline, contentDescription = "پخش ویدیو", tint = WarmWhite, modifier = Modifier.size(34.dp))
                            }
                        }
                    }
                }
            }
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                MokText(video.title, style = MaterialTheme.typography.titleSmall, color = liveTheme.textPrimary, fontWeight = FontWeight.Medium)
                if (video.description.isNotBlank()) {
                    MokText(video.description, style = MaterialTheme.typography.bodySmall, color = liveTheme.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (video.publishedAt.isNotBlank()) {
                    MokText("تاریخ انتشار: ${toPersianDigits(video.publishedAt.take(10))}", style = MaterialTheme.typography.labelSmall, color = liveTheme.textSecondary)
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
                darkSurface = false,
                mediaIdTag = video.mediaId
            )
        }
    }
}

@Composable
private fun HallStatTile(
    label: String,
    value: String,
    colors: LiveHallsThemeColors
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        MokText(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold
        )
        MokText(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary
        )
    }
}
