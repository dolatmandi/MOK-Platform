package com.example.ui.halls

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.auth.HallApiException
import com.example.auth.MusicHallsApiClient
import com.example.auth.MusicHallsGuestStore
import com.example.data.model.PortalAuthSession
import com.example.ui.cms.MokText
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

/**
 * MOK Live Halls 2.1 public discovery & in-screen manager experience.
 *
 * Strictly loads TWO logically separate datasets independently:
 *  - Section A ("همه تالارها"): ALL non-archived registered halls from GET /api/portal/halls
 *    (or GET /api/admin/halls after server-side role verification) in an Instagram Stories-style
 *    horizontally scrollable RTL circular row.
 *    (LIVE = full color + green glowing ring + "زنده" badge;
 *     SCHEDULED / COUNTDOWN = grayscale + dark ring + small scheduledDot indicator;
 *     INACTIVE / FINISHED / CANCELLED = dynamic grayscale + dark ring.)
 *  - Section B ("در حال برگزاری"): ONLY genuinely broadcasting LIVE halls from
 *    GET /api/portal/halls/live.
 *
 * Management controls (افزودن تالار, ثبت تالار کرمانشاه, تنظیمات ظاهر, and circle management)
 * appear ONLY after the backend returns 200 OK for GET /api/admin/halls using the authenticated
 * bearer token — never based purely on local role flags.
 */
@Composable
fun MusicHallsHubBlock(
    portalSession: PortalAuthSession,
    onOpenHall: (String) -> Unit,
    onOpenLive: (hallId: String, liveId: String, isHost: Boolean) -> Unit,
    onUploadMediaFile: ((folder: String, fileName: String, bytes: ByteArray, mimeType: String, onUploaded: (String) -> Unit) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val guestIdentity = remember { MusicHallsGuestStore.load(context) }

    // Section A: Complete registered hall catalog
    var catalogHalls by remember { mutableStateOf<List<MusicHall>>(emptyList()) }
    var catalogLoading by remember { mutableStateOf(true) }
    var catalogError by remember { mutableStateOf("") }

    // Section B: Authoritative live-only broadcasts
    var liveHalls by remember { mutableStateOf<List<MusicHall>>(emptyList()) }
    var liveFeedError by remember { mutableStateOf("") }
    var liveFeedLoaded by remember { mutableStateOf(false) }

    // Server-verified management state (false until backend verifies bearer token)
    var isVerifiedManager by remember(portalSession.token, portalSession.authenticated) { mutableStateOf(false) }
    var managerModeEnabled by remember { mutableStateOf(true) }
    var managerFeedback by remember { mutableStateOf("") }
    var managerError by remember { mutableStateOf<String?>(null) }

    // Management modal states
    var managingHall by remember { mutableStateOf<MusicHall?>(null) }
    var editingHallDraft by remember { mutableStateOf<MusicHall?>(null) }
    var schedulingTarget by remember { mutableStateOf<Pair<MusicHall, Boolean>?>(null) } // hall to isPostpone
    var showKermanshahSheet by remember { mutableStateOf(false) }
    var showThemeEditor by remember { mutableStateOf(false) }
    var isSubmittingMutation by remember { mutableStateOf(false) }
    var isSavingTheme by remember { mutableStateOf(false) }
    var editorServerError by remember { mutableStateOf<String?>(null) }
    var themeServerError by remember { mutableStateOf<String?>(null) }

    var themeConfig by remember { mutableStateOf(LiveHallsThemeHolder.current) }
    var busyHallId by remember { mutableStateOf<String?>(null) }

    val bearerToken = portalSession.token.takeIf { portalSession.authenticated }.orEmpty()
    val guestToken = guestIdentity?.guestToken.orEmpty()

    fun formatApiError(err: Throwable, fallback: String): String {
        return when (err) {
            is HallApiException -> {
                if (err.statusCode == 404) {
                    "${err.message} (HTTP 404: ${err.endpointPath})"
                } else {
                    "${err.message} (HTTP ${err.statusCode})"
                }
            }
            else -> err.message?.takeIf { it.isNotBlank() } ?: fallback
        }
    }

    fun reloadAll() {
        scope.launch {
            if (catalogHalls.isEmpty()) catalogLoading = true
            catalogError = ""
            liveFeedError = ""

            val catalogDeferred = async {
                MusicHallsApiClient.listHallsWithTheme(
                    token = bearerToken,
                    guestToken = guestToken,
                    isAdmin = false
                )
            }
            val liveDeferred = async {
                MusicHallsApiClient.listLiveHalls(
                    token = bearerToken,
                    guestToken = guestToken
                )
            }
            // Server-side authorization verification for management mode
            val adminVerifyDeferred = if (bearerToken.isNotBlank()) {
                async {
                    MusicHallsApiClient.listHallsWithTheme(
                        token = bearerToken,
                        isAdmin = true
                    )
                }
            } else null

            val catalogResult = catalogDeferred.await()
            val adminResult = adminVerifyDeferred?.await()

            if (adminResult != null && adminResult.isSuccess) {
                isVerifiedManager = true
                val adminPayload = adminResult.getOrThrow()
                catalogHalls = adminPayload.items
                themeConfig = adminPayload.theme
                LiveHallsThemeHolder.current = adminPayload.theme
                // Refresh currently opened manager sheet with fresh authoritative data
                managingHall?.let { open ->
                    managingHall = adminPayload.items.firstOrNull { it.hallId == open.hallId }
                }
            } else {
                if (adminVerifyDeferred != null) {
                    isVerifiedManager = false
                }
                catalogResult.onSuccess { payload ->
                    catalogHalls = payload.items
                    themeConfig = payload.theme
                    LiveHallsThemeHolder.current = payload.theme
                }.onFailure { err ->
                    catalogError = formatApiError(err, "دریافت فهرست تالارها ناموفق بود.")
                }
            }
            catalogLoading = false

            // Handle Section B independently — failures NEVER hide Section A
            val liveResult = liveDeferred.await()
            liveResult.onSuccess { liveList ->
                liveHalls = liveList
                liveFeedLoaded = true
            }.onFailure { err ->
                if (err is HallApiException && err.statusCode == 404 && (catalogResult.isSuccess || adminResult?.isSuccess == true)) {
                    liveHalls = catalogHalls.filter { it.isActuallyLive }
                    liveFeedLoaded = true
                } else {
                    liveFeedLoaded = true
                    if (catalogResult.isSuccess || adminResult?.isSuccess == true) {
                        liveFeedError = formatApiError(err, "دریافت پخش‌های زنده ناموفق بود.")
                    }
                }
            }
        }
    }

    LaunchedEffect(bearerToken) {
        reloadAll()
    }

    // Real-time WebSocket sync — refreshes both datasets independently on updates/reconnect
    DisposableEffect(Unit) {
        val wsClient = LiveHallsDiscoveryWsClient(
            onRefreshNeeded = { reloadAll() },
            onThemeUpdated = { updated ->
                themeConfig = updated
            },
            onViewerSummary = { hallId, liveId, count ->
                liveHalls = liveHalls.map { h ->
                    val al = h.activeLive
                    if (h.hallId == hallId && al != null && al.liveId == liveId) {
                        h.copy(activeLive = al.copy(viewerCount = count))
                    } else {
                        h
                    }
                }
                catalogHalls = catalogHalls.map { h ->
                    val al = h.activeLive
                    if (h.hallId == hallId && al != null && al.liveId == liveId) {
                        h.copy(activeLive = al.copy(viewerCount = count))
                    } else {
                        h
                    }
                }
            }
        )
        wsClient.connect()
        onDispose { wsClient.dispose() }
    }

    val liveHallIds = remember(liveHalls) { liveHalls.map { it.hallId }.toSet() }
    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    // Manager mutation helpers (always backed by authoritative backend endpoints)
    fun saveHallToBackend(draft: MusicHall, closeEditorOnSuccess: Boolean = true, closeDirectoryOnSuccess: Boolean = false) {
        if (isSubmittingMutation || !isVerifiedManager || bearerToken.isBlank()) return
        isSubmittingMutation = true
        editorServerError = null
        managerError = null
        scope.launch {
            MusicHallsApiClient.saveHall(bearerToken, draft)
                .onSuccess { saved ->
                    val msg = if (draft.hallId.isBlank()) {
                        "تالار «${saved.name}» با وضعیت ${saved.status} ثبت شد."
                    } else {
                        "تغییرات تالار «${saved.name}» ذخیره شد."
                    }
                    managerFeedback = msg
                    if (closeEditorOnSuccess) editingHallDraft = null
                    if (closeDirectoryOnSuccess) showKermanshahSheet = false
                    managingHall = managingHall?.takeIf { it.hallId == saved.hallId }?.let { saved } ?: managingHall
                    reloadAll()
                }
                .onFailure { err ->
                    val msg = formatApiError(err, "ذخیره تالار ناموفق بود.")
                    editorServerError = msg
                    managerError = msg
                }
            isSubmittingMutation = false
        }
    }

    fun runLifecycleAction(
        hall: MusicHall,
        action: String,
        reason: String = "",
        eventDate: String = "",
        startTime: String = "",
        endTime: String = ""
    ) {
        if (isSubmittingMutation || !isVerifiedManager || bearerToken.isBlank()) return
        isSubmittingMutation = true
        managerError = null
        scope.launch {
            MusicHallsApiClient.transitionLifecycle(
                token = bearerToken,
                hallId = hall.hallId,
                action = action,
                reason = reason,
                eventDate = eventDate,
                startTime = startTime,
                endTime = endTime
            ).onSuccess { updated ->
                managingHall = updated
                schedulingTarget = null
                managerFeedback = "وضعیت «${updated.name}» از سرور به‌روزرسانی شد (${updated.status})."
                reloadAll()
            }.onFailure { err ->
                managerError = formatApiError(err, "تغییر وضعیت تالار ناموفق بود.")
            }
            isSubmittingMutation = false
        }
    }

    fun startRealBroadcast(hall: MusicHall) {
        if (isSubmittingMutation || !isVerifiedManager || bearerToken.isBlank()) return
        isSubmittingMutation = true
        managerError = null
        scope.launch {
            MusicHallsApiClient.startLive(
                token = bearerToken,
                hallId = hall.hallId,
                title = hall.name,
                commentsEnabled = true
            ).onSuccess { joinPayload ->
                managingHall = null
                managerFeedback = "پخش زنده «${hall.name}» با تأیید سرور آغاز شد."
                reloadAll()
                HallLiveJoinHandoff.put(hall.hallId, joinPayload.live.liveId, true, joinPayload)
                onOpenLive(hall.hallId, joinPayload.live.liveId, true)
            }.onFailure { err ->
                managerError = formatApiError(err, "شروع پخش زنده ناموفق بود.")
            }
            isSubmittingMutation = false
        }
    }

    fun archiveHall(hall: MusicHall) {
        if (isSubmittingMutation || !isVerifiedManager || bearerToken.isBlank()) return
        isSubmittingMutation = true
        managerError = null
        scope.launch {
            MusicHallsApiClient.deleteHall(bearerToken, hall.hallId)
                .onSuccess {
                    managingHall = null
                    managerFeedback = "تالار «${hall.name}» آرشیو شد."
                    reloadAll()
                }
                .onFailure { err ->
                    managerError = formatApiError(err, "آرشیو تالار ناموفق بود.")
                }
            isSubmittingMutation = false
        }
    }

    // Always route normal user taps to the dedicated Hall Public View first.
    // Entry into Live happens ONLY via the prominent «ورود به تالار» button after full entry animation.
    fun handleHallTap(hall: MusicHall, enterLivePreferred: Boolean, fromCircle: Boolean) {
        if (fromCircle && isVerifiedManager && managerModeEnabled) {
            managerError = null
            managingHall = hall
            return
        }
        if (busyHallId != null) return
        busyHallId = hall.hallId
        scope.launch {
            MusicHallsApiClient.getHallDetail(
                hallId = hall.hallId,
                token = bearerToken,
                guestToken = guestToken,
                trackView = false
            ).onSuccess { detail ->
                val fresh = detail.hall
                catalogHalls = catalogHalls.map { if (it.hallId == fresh.hallId) fresh else it }
                if (!fresh.isActuallyLive) {
                    liveHalls = liveHalls.filterNot { it.hallId == fresh.hallId }
                }
                onOpenHall(fresh.hallId)
            }.onFailure {
                // Still open the public hall view so the screen can retry or display authoritative status.
                onOpenHall(hall.hallId)
            }
            busyHallId = null
        }
    }

    CompositionLocalProvider(LocalLiveHallsTheme provides MokHallsLightColors) {
        val colors = LocalLiveHallsTheme.current
        val adminColors = themeConfig.colors
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .testTag("live_halls_v2_hub"),
                contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // ── SERVER-VERIFIED MANAGER BAR (Hidden from ordinary users; keeps admin preset colors) ──
                if (isVerifiedManager) {
                    item(key = "live_halls_manager_toolbar") {
                        LiveHallsManagerToolbar(
                            colors = adminColors,
                            managerModeEnabled = managerModeEnabled,
                            feedback = managerFeedback,
                            onToggleMode = { managerModeEnabled = !managerModeEnabled },
                            onAddHall = {
                                editorServerError = null
                                editingHallDraft = MusicHall(status = HallLifecycleState.INACTIVE.name)
                            },
                            onOpenKermanshahDirectory = {
                                managerError = null
                                showKermanshahSheet = true
                            },
                            onOpenThemeEditor = {
                                themeServerError = null
                                showThemeEditor = true
                            },
                            onRefresh = ::reloadAll
                        )
                    }
                }

                // ── SECTION A: ALL registered halls (horizontally scrollable circular row) ──
                item(key = "live_halls_catalog_section") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(colors.primaryAccent)
                                )
                                MokText(
                                    text = "همه تالارها",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (isVerifiedManager && managerModeEnabled) {
                                MokText(
                                    text = "برای مدیریت روی هر تالار ضربه بزنید",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.secondaryAccent
                                )
                            }
                        }

                        when {
                            catalogLoading && catalogHalls.isEmpty() -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(104.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = colors.secondaryAccent,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            catalogError.isNotBlank() && catalogHalls.isEmpty() -> {
                                CompactApiErrorRow(
                                    message = catalogError,
                                    colors = colors,
                                    onRetry = ::reloadAll
                                )
                            }
                            catalogHalls.isNotEmpty() -> {
                                LazyRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("live_halls_circle_row"),
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(catalogHalls, key = { it.hallId }) { hall ->
                                        val isLive = hall.isActuallyLive &&
                                            (if (liveFeedLoaded && liveFeedError.isBlank()) liveHallIds.contains(hall.hallId) else true)
                                        HallDiscoveryCircleItem(
                                            hall = hall,
                                            isLive = isLive,
                                            colors = colors,
                                            grayscaleFilter = grayscaleFilter,
                                            isLoading = busyHallId == hall.hallId,
                                            onClick = {
                                                handleHallTap(hall, enterLivePreferred = isLive, fromCircle = true)
                                            }
                                        )
                                    }
                                }
                            }
                            else -> {
                                MokText(
                                    text = if (isVerifiedManager) {
                                        "هنوز تالاری ثبت نشده است. با «افزودن تالار» یا «ثبت تالار کرمانشاه» شروع کنید."
                                    } else {
                                        "هنوز تالاری در سرور ثبت نشده است."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }

                // ── SECTION B HEADER: "در حال برگزاری" + compact active count pill ──
                item(key = "live_halls_active_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("live_halls_active_section"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(colors.semanticLiveRing)
                            )
                            MokText(
                                text = "در حال برگزاری",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.backgroundSecondary,
                            border = BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.5f))
                        ) {
                            MokText(
                                text = "${toPersianDigits(liveHalls.size.toString())} تالار فعال",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // ── SECTION B CONTENT: Strictly live-only broadcasts (or compact empty state) ──
                if (liveFeedError.isNotBlank() && liveHalls.isEmpty()) {
                    item(key = "live_halls_live_error") {
                        CompactApiErrorRow(
                            message = liveFeedError,
                            colors = colors,
                            onRetry = ::reloadAll
                        )
                    }
                } else if (!catalogLoading && liveHalls.isEmpty()) {
                    item(key = "live_halls_empty") {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            CompactLiveEmptyState(colors = colors)
                        }
                    }
                } else {
                    items(liveHalls, key = { "live_card_${it.hallId}" }) { hall ->
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            LiveHallActiveCard(
                                hall = hall,
                                colors = colors,
                                isEntering = busyHallId == hall.hallId,
                                onEnter = { handleHallTap(hall, enterLivePreferred = true, fromCircle = false) }
                            )
                        }
                    }
                }
            }
        }

        // ── IN-SCREEN MANAGER DIALOGS ──
        if (isVerifiedManager) {
            managingHall?.let { selected ->
                HallCircleManagerSheet(
                    hall = selected,
                    colors = adminColors,
                    isBusy = isSubmittingMutation,
                    errorMessage = managerError,
                    onDismiss = { managingHall = null; managerError = null },
                    onEditHall = {
                        editorServerError = null
                        editingHallDraft = selected
                    },
                    onOpenPublicDetail = {
                        managingHall = null
                        onOpenHall(selected.hallId)
                    },
                    onOpenLiveRoomHost = { liveId ->
                        managingHall = null
                        onOpenLive(selected.hallId, liveId, true)
                    },
                    onLifecycleAction = { act -> runLifecycleAction(selected, act) },
                    onScheduleAction = { isPostpone -> schedulingTarget = selected to isPostpone },
                    onStartBroadcast = { startRealBroadcast(selected) },
                    onArchiveHall = { archiveHall(selected) }
                )
            }

            schedulingTarget?.let { (hall, isPostpone) ->
                HallScheduleActionDialog(
                    hall = hall,
                    isPostpone = isPostpone,
                    isBusy = isSubmittingMutation,
                    onDismiss = { schedulingTarget = null },
                    onConfirm = { date, start, end, reason ->
                        runLifecycleAction(
                            hall = hall,
                            action = if (isPostpone) "POSTPONE" else "SCHEDULE",
                            reason = reason,
                            eventDate = date,
                            startTime = start,
                            endTime = end
                        )
                    }
                )
            }

            editingHallDraft?.let { draft ->
                AdminLiveHallsEditorDialog(
                    initial = draft,
                    isSubmitting = isSubmittingMutation,
                    serverError = editorServerError,
                    onUploadMediaFile = onUploadMediaFile,
                    onDismiss = { editingHallDraft = null; editorServerError = null },
                    onSave = { updated -> saveHallToBackend(updated, closeEditorOnSuccess = true) }
                )
            }

            if (showKermanshahSheet) {
                KermanshahVenueRegisterSheet(
                    existingHalls = catalogHalls,
                    colors = adminColors,
                    isSubmitting = isSubmittingMutation,
                    errorMessage = managerError,
                    onDismiss = { showKermanshahSheet = false; managerError = null },
                    onRegisterDraft = { draft ->
                        saveHallToBackend(draft, closeEditorOnSuccess = false, closeDirectoryOnSuccess = true)
                    },
                    onEditBeforeRegister = { draft ->
                        showKermanshahSheet = false
                        editorServerError = null
                        editingHallDraft = draft
                    },
                    onOpenExistingManager = { existing ->
                        showKermanshahSheet = false
                        managerError = null
                        managingHall = existing
                    },
                    onAddManualHall = {
                        showKermanshahSheet = false
                        editorServerError = null
                        editingHallDraft = MusicHall(status = HallLifecycleState.INACTIVE.name)
                    }
                )
            }

            if (showThemeEditor) {
                LiveHallsThemeEditorDialog(
                    currentTheme = themeConfig,
                    isSaving = isSavingTheme,
                    errorMessage = themeServerError,
                    scopeTitle = "قالب نمایش تالارهای زنده (سراسری)",
                    isPerHallScope = false,
                    onRevertTheme = {
                        if (isSavingTheme) return@LiveHallsThemeEditorDialog
                        isSavingTheme = true
                        themeServerError = null
                        scope.launch {
                            MusicHallsApiClient.saveTheme(
                                token = bearerToken,
                                theme = themeConfig,
                                revert = true
                            ).onSuccess { saved ->
                                themeConfig = saved
                                LiveHallsThemeHolder.current = saved
                                showThemeEditor = false
                                managerFeedback = "قالب قبلی «${saved.labelFa}» بازیابی شد."
                                reloadAll()
                            }.onFailure { err ->
                                themeServerError = formatApiError(err, "بازگشت به قالب قبلی ناموفق بود.")
                            }
                            isSavingTheme = false
                        }
                    },
                    onDismiss = { showThemeEditor = false; themeServerError = null },
                    onSaveTheme = { next ->
                        if (isSavingTheme) return@LiveHallsThemeEditorDialog
                        isSavingTheme = true
                        themeServerError = null
                        scope.launch {
                            MusicHallsApiClient.saveTheme(
                                token = bearerToken,
                                theme = next,
                                mokSignatureEnabled = next.mokSignatureEnabled
                            ).onSuccess { saved ->
                                themeConfig = saved
                                LiveHallsThemeHolder.current = saved
                                showThemeEditor = false
                                managerFeedback = "قالب «${saved.labelFa}» ذخیره و همگام‌سازی شد."
                                reloadAll()
                            }.onFailure { err ->
                                themeServerError = formatApiError(err, "ذخیره قالب ناموفق بود.")
                            }
                            isSavingTheme = false
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun LiveHallsManagerToolbar(
    colors: LiveHallsThemeColors,
    managerModeEnabled: Boolean,
    feedback: String,
    onToggleMode: () -> Unit,
    onAddHall: () -> Unit,
    onOpenKermanshahDirectory: () -> Unit,
    onOpenThemeEditor: () -> Unit,
    onRefresh: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("live_halls_manager_toolbar")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = colors.primaryAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    MokText(
                        text = "مدیریت تالارها (تأیید‌شده از سرور)",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                FilterChip(
                    selected = managerModeEnabled,
                    onClick = onToggleMode,
                    label = {
                        MokText(
                            if (managerModeEnabled) "حالت مدیریت" else "نمای کاربر",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.primaryAccent.copy(alpha = 0.22f),
                        selectedLabelColor = colors.secondaryAccent
                    ),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("live_halls_manager_mode_toggle")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAddHall,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.buttonBackground,
                        contentColor = colors.buttonText
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("live_halls_add_hall_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    MokText("افزودن تالار", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenKermanshahDirectory)
                        .testTag("live_halls_kermanshah_register_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(16.dp))
                        MokText("ثبت تالار کرمانشاه", color = colors.textPrimary, style = MaterialTheme.typography.labelMedium)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenThemeEditor)
                        .testTag("live_halls_theme_settings_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = colors.secondaryAccent, modifier = Modifier.size(16.dp))
                        MokText("تنظیمات ظاهر تالارها", color = colors.textPrimary, style = MaterialTheme.typography.labelMedium)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onRefresh)
                        .testTag("live_halls_mgr_refresh_btn")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "به‌روزرسانی", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (feedback.isNotBlank()) {
                MokText(
                    text = feedback,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.semanticLiveRing
                )
            }
        }
    }
}

@Composable
private fun HallCoverAvatarImage(
    imageUrl: String,
    contentDescription: String,
    colorFilter: ColorFilter?,
    alpha: Float,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val request = remember(context, imageUrl) {
        ImageRequest.Builder(context)
            .data(imageUrl.trim().takeIf { it.isNotBlank() })
            .crossfade(true)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .placeholder(R.drawable.img_venue_hall_stage)
            .error(R.drawable.img_venue_hall_stage)
            .fallback(R.drawable.img_venue_hall_stage)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        colorFilter = colorFilter,
        modifier = modifier
            .fillMaxSize()
            .clip(CircleShape)
            .alpha(alpha)
    )
}

@Composable
private fun HallDiscoveryCircleItem(
    hall: MusicHall,
    isLive: Boolean,
    colors: LiveHallsThemeColors,
    grayscaleFilter: ColorFilter,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    val isScheduledOrCountdown = !isLive && hall.lifecycleState.isScheduledOrCountdown
    val infiniteTransition = rememberInfiniteTransition(label = "live_ring_pulse_${hall.hallId}")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    Column(
        modifier = Modifier
            .widthIn(min = 78.dp, max = 88.dp)
            .clickable(enabled = !isLoading, onClick = onClick)
            .padding(vertical = 2.dp)
            .testTag("hall_circle_${hall.hallId}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier.size(82.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isLive) {
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    colors.semanticLiveRing.copy(alpha = glowAlpha * 0.58f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (isLive) 2.5.dp else 1.5.dp,
                        color = if (isLive) colors.semanticLiveRing else colors.inactiveRing,
                        shape = CircleShape
                    )
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(colors.surface),
                contentAlignment = Alignment.Center
            ) {
                HallCoverAvatarImage(
                    imageUrl = hall.coverImageUrl,
                    contentDescription = hall.name,
                    colorFilter = if (isLive) null else grayscaleFilter,
                    alpha = if (isLive) 1f else 0.82f
                )
                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = if (isLive) colors.semanticLiveRing else colors.primaryAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (isLive) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF047857),
                    border = BorderStroke(1.5.dp, colors.background),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 1.dp)
                ) {
                    MokText(
                        text = "زنده",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
                    )
                }
            } else if (isScheduledOrCountdown) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = (-2).dp)
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(colors.scheduledDot)
                        .border(1.5.dp, colors.background, CircleShape)
                )
            }
        }

        MokText(
            text = hall.name,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
            color = if (isLive) colors.textPrimary else colors.textSecondary,
            fontWeight = if (isLive) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun LiveHallActiveCard(
    hall: MusicHall,
    colors: LiveHallsThemeColors,
    isEntering: Boolean,
    onEnter: () -> Unit
) {
    val viewerCount = hall.activeLive?.viewerCount ?: 0
    val subtitle = hall.displayEventType
    val timeRange = hall.displayTimeRange
    val locationText = hall.displayLocation
    val description = hall.fullDescription.ifBlank { hall.introTitle }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = !isEntering, onClick = onEnter)
            .testTag("live_hall_card_${hall.hallId}"),
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.5f)),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(colors.primaryAccent)
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(86.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        colors.semanticLiveRing.copy(alpha = 0.4f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, colors.semanticLiveRing, CircleShape)
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(colors.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        HallCoverAvatarImage(
                            imageUrl = hall.coverImageUrl,
                            contentDescription = hall.name,
                            colorFilter = null,
                            alpha = 1f
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF047857),
                        border = BorderStroke(1.5.dp, colors.cardBackground),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                            MokText(
                                text = "زنده",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    MokText(
                        text = hall.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (subtitle.isNotBlank()) {
                        MokText(
                            text = "$subtitle • پخش زنده",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (timeRange.isNotBlank()) {
                        MokText(
                            text = toPersianDigits(timeRange),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (locationText.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            MokText(
                                text = locationText,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (hall.performerName.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = colors.primaryAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            MokText(
                                text = hall.performerName,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (description.isNotBlank()) {
                        MokText(
                            text = description,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(2.dp))

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFFECFDF5),
                        border = BorderStroke(0.8.dp, Color(0xFF047857).copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Visibility,
                                contentDescription = "تعداد بینندگان",
                                tint = Color(0xFF047857),
                                modifier = Modifier.size(13.dp)
                            )
                            MokText(
                                text = "${formatPersianCount(viewerCount)} بیننده",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF047857),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Button(
                    onClick = onEnter,
                    enabled = !isEntering,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.buttonBackground,
                        contentColor = colors.buttonText
                    ),
                    border = BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("enter_live_hall_btn_${hall.hallId}")
                ) {
                    if (isEntering) {
                        CircularProgressIndicator(
                            color = colors.buttonText,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(colors.semanticLiveRing)
                            )
                            MokText(
                                text = "ورود به تالار",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.buttonText,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactLiveEmptyState(colors: LiveHallsThemeColors) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_halls_empty_state"),
        shape = RoundedCornerShape(14.dp),
        color = colors.backgroundSecondary,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.VideocamOff,
                contentDescription = null,
                tint = colors.secondaryAccent.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp)
            )
            MokText(
                text = "در حال حاضر هیچ پخش زنده‌ای فعال نیست.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CompactApiErrorRow(
    message: String,
    colors: LiveHallsThemeColors,
    onRetry: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("live_halls_error_row"),
        shape = RoundedCornerShape(12.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, Color(0xFFB91C1C).copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MokText(
                text = message,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onRetry,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "تلاش مجدد", tint = colors.secondaryAccent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                MokText("تلاش مجدد", color = colors.secondaryAccent, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

internal fun toPersianDigits(input: String): String {
    val persian = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    val sb = StringBuilder(input.length)
    for (ch in input) {
        if (ch in '0'..'9') sb.append(persian[ch - '0']) else sb.append(ch)
    }
    return sb.toString()
}

internal fun formatPersianCount(count: Int): String {
    val safe = count.coerceAtLeast(0)
    val formatted = "%,d".format(java.util.Locale.US, safe)
    return toPersianDigits(formatted)
}
