package com.example.ui.halls

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.auth.MusicHallsApiClient
import com.example.auth.MusicHallsGuestStore
import com.example.data.model.PortalAuthSession
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmWhite
import kotlinx.coroutines.launch

/**
 * Self-contained stateful hub rendered inside the existing `HALL` tab of PerformancesScreen.
 * Preserves existing Venue cards below so zero legacy data disappears.
 */
@Composable
fun MusicHallsHubBlock(
    portalSession: PortalAuthSession,
    onOpenHall: (hallId: String) -> Unit,
    onOpenLive: (hallId: String, liveId: String, isHost: Boolean) -> Unit,
    canManageVenues: Boolean = false,
    onAddVenue: (() -> Unit)? = null,
    onOpenLiveVideoRooms: (() -> Unit)? = null,
    onUploadMediaFile: ((folder: String, fileName: String, bytes: ByteArray, mimeType: String, onUploaded: (String) -> Unit) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bearerToken = portalSession.token.takeIf { portalSession.authenticated }.orEmpty()
    val guestToken = remember { MusicHallsGuestStore.load(context)?.guestToken.orEmpty() }
    val canManage = portalSession.isAdminSession && (portalSession.hasPermission("VENUES") || canManageVenues)

    var halls by remember { mutableStateOf<List<MusicHall>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    fun loadHalls(q: String = searchQuery) {
        scope.launch {
            isLoading = true
            MusicHallsApiClient.listHalls(bearerToken, guestToken, isAdmin = canManage, query = q)
                .onSuccess {
                    halls = it
                    isLoading = false
                    statusNotice = null
                }
                .onFailure {
                    isLoading = false
                    statusNotice = it.message
                }
        }
    }

    LaunchedEffect(bearerToken, canManage) { loadHalls("") }

    val filtered = remember(halls, searchQuery) {
        if (searchQuery.isBlank()) halls
        else halls.filter {
            it.name.contains(searchQuery, true) ||
                it.introTitle.contains(searchQuery, true) ||
                it.musicGenres.any { g -> g.contains(searchQuery, true) }
        }
    }
    val liveHalls = remember(filtered) { filtered.filter { it.hasActiveLive && it.activeLive != null } }
    val scheduledHalls = remember(filtered) {
        filtered.filter { it.activeSchedule != null && !it.activeSchedule.isUnlocked && it.activeSchedule.status.equals("SCHEDULED", true) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("music_halls_hub_block"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Unified Comprehensive Hall & Event Management Panel (replaces the two separate boxes)
        if (canManage || onOpenLiveVideoRooms != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MokMidnight,
                border = BorderStroke(1.2.dp, MetallicGoldBrush),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("unified_halls_management_panel")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            MokText(
                                text = "مدیریت جامع تالارها و رویدادها",
                                style = MaterialTheme.typography.titleSmall,
                                color = GoldLight,
                                fontWeight = FontWeight.Medium
                            )
                            MokText(
                                text = if (canManage) {
                                    "ایجاد تالار تخصصی (ویدیو، لایو و شمارش معکوس)، مدیریت مکان‌های اجرا و اتاق‌های لایو"
                                } else {
                                    "دسترسی سریع به پخش‌های زنده تصویری و صوتی تالارها"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = CreamBg.copy(alpha = 0.78f)
                            )
                        }
                        Icon(Icons.Default.Stadium, contentDescription = null, tint = GoldLight)
                    }
                    if (halls.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF4CAF50).copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, Color(0xFF81C784).copy(alpha = 0.55f))
                            ) {
                                MokText(
                                    text = "زنده: ${liveHalls.size}",
                                    color = Color(0xFFA5D6A7),
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = GoldAccent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.5f))
                            ) {
                                MokText(
                                    text = "زمان‌بندی‌شده: ${scheduledHalls.size}",
                                    color = GoldLight,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = CreamBg.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, CreamBg.copy(alpha = 0.35f))
                            ) {
                                MokText(
                                    text = "کل تالارها: ${halls.size}",
                                    color = CreamBg,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    if (canManage) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showCreateDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = MokMidnight),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("music_halls_add_hall_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("تالار تخصصی", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                            if (onAddVenue != null) {
                                androidx.compose.material3.OutlinedButton(
                                    onClick = onAddVenue,
                                    border = BorderStroke(1.dp, GoldLight),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("performances_admin_add_hall_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = GoldLight, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    MokText("مکان اجرا / تالار", color = GoldLight, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                }
                            }
                        }
                    }
                    if (onOpenLiveVideoRooms != null) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = onOpenLiveVideoRooms,
                            border = BorderStroke(1.dp, Color(0xFF4CAF50)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("open_live_video_rooms_hub_btn")
                        ) {
                            Icon(Icons.Default.Videocam, contentDescription = null, tint = Color(0xFF81C784), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            MokText("ورود به اتاق‌های لایو تصویری و صوتی", color = Color(0xFFA5D6A7), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Search Bar
        if (halls.isNotEmpty() || searchQuery.isNotBlank()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { MokText("جستجو در تالارها یا سبک موسیقی...", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = DeepGold) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DeepGold,
                    unfocusedBorderColor = GoldHairline,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = WarmWhite,
                    unfocusedContainerColor = WarmWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("music_halls_search_input")
            )
        }

        // Active Lives Horizontal Strip
        if (liveHalls.isNotEmpty()) {
            MokText(
                text = "پخش‌های زنده در حال اجرا",
                style = MaterialTheme.typography.titleSmall,
                color = Color(0xFFB31B2C),
                fontWeight = FontWeight.Medium
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                items(liveHalls, key = { "live_${it.hallId}" }) { h ->
                    val live = h.activeLive!!
                    Surface(
                        modifier = Modifier
                            .width(236.dp)
                            .clickable { onOpenLive(h.hallId, live.liveId, canManage) }
                            .testTag("hub_live_card_${h.hallId}"),
                        shape = RoundedCornerShape(18.dp),
                        color = MokMidnight,
                        border = BorderStroke(1.2.dp, Color(0xFFFF5252))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFD32F2F)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Videocam, null, tint = WarmWhite)
                            }
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.RadioButtonChecked, null, tint = Color(0xFFFF5252), modifier = Modifier.size(12.dp))
                                    MokText("LIVE • ${live.viewerCount}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF8A80))
                                }
                                MokText(h.name, style = MaterialTheme.typography.labelLarge, color = WarmWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                MokText(live.title, style = MaterialTheme.typography.bodySmall, color = CreamBg.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // Countdown Scheduled Halls
        scheduledHalls.take(2).forEach { h ->
            h.activeSchedule?.let { sch ->
                MusicHallCountdownCard(
                    hallName = h.name,
                    coverImageUrl = h.coverImageUrl,
                    schedule = sch,
                    onAutoOpened = { _, _ -> loadHalls() },
                    onOpenNowClick = { onOpenHall(h.hallId) }
                )
            }
        }

        if (isLoading && halls.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DeepGold, modifier = Modifier.size(28.dp))
            }
        } else if (filtered.isNotEmpty()) {
            MokText(
                text = "تالارهای تعاملی و تجربه زنده",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Medium
            )
            filtered.forEach { hall ->
                MusicHallHubCard(hall = hall, onClick = { onOpenHall(hall.hallId) })
            }
        } else if (!statusNotice.isNullOrBlank()) {
            Surface(
                color = MokDeepNavy.copy(alpha = 0.08f),
                shape = RoundedCornerShape(12.dp)
            ) {
                MokText(
                    text = "اتصال به لیست تالارهای تخصصی در حال حاضر ممکن نیست.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }

    if (showCreateDialog) {
        MusicHallEditorDialog(
            isSubmitting = isSubmitting,
            onUploadMediaFile = onUploadMediaFile,
            onDismiss = { showCreateDialog = false },
            onSave = { newHall ->
                isSubmitting = true
                scope.launch {
                    MusicHallsApiClient.saveHall(bearerToken, newHall)
                        .onSuccess { created ->
                            isSubmitting = false
                            showCreateDialog = false
                            loadHalls("")
                            onOpenHall(created.hallId)
                        }
                        .onFailure {
                            isSubmitting = false
                            statusNotice = it.message
                        }
                }
            }
        )
    }
}

@Composable
private fun MusicHallHubCard(
    hall: MusicHall,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("music_hall_card_${hall.hallId}"),
        shape = RoundedCornerShape(20.dp),
        color = MokMidnight,
        border = BorderStroke(1.dp, MetallicGoldBrush),
        shadowElevation = 6.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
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
                            .background(Brush.linearGradient(listOf(MokRoyalNavy, MokMidnight))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Stadium, null, tint = GoldLight.copy(alpha = 0.4f), modifier = Modifier.size(56.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, MokMidnight.copy(alpha = 0.88f))))
                )
                if (hall.hasActiveLive) {
                    Surface(
                        color = Color(0xFFD32F2F),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        MokText("LIVE", style = MaterialTheme.typography.labelSmall, color = WarmWhite, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    MokText(hall.name, style = MaterialTheme.typography.titleMedium, color = WarmWhite, fontWeight = FontWeight.Medium)
                    if (hall.introTitle.isNotBlank()) {
                        MokText(hall.introTitle, style = MaterialTheme.typography.bodySmall, color = GoldLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Default.Visibility, null, tint = GoldLight, modifier = Modifier.size(15.dp))
                        MokText(formatCompactCount(hall.viewsCount), color = CreamBg, style = MaterialTheme.typography.labelSmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Default.Groups, null, tint = GoldLight, modifier = Modifier.size(15.dp))
                        MokText(hall.followersCount.toString(), color = CreamBg, style = MaterialTheme.typography.labelSmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Default.PlayCircleOutline, null, tint = GoldLight, modifier = Modifier.size(15.dp))
                        MokText("${hall.videosCount} ویدیو", color = CreamBg, style = MaterialTheme.typography.labelSmall)
                    }
                }
                MokText("ورود به تالار", style = MaterialTheme.typography.labelMedium, color = GoldLight)
            }
        }
    }
}
