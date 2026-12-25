package com.example.ui.datahub

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.outlined.Stadium
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.UserDataHubAuditItem
import com.example.data.model.UserDataHubDashboard
import com.example.data.model.UserDataHubGrowthPoint
import com.example.data.model.UserDataHubModuleBreakdown
import com.example.data.model.UserDataHubSectionPage
import com.example.data.model.UserDataHubTimeframe
import com.example.data.model.UserDataHubUserRow
import com.example.data.model.UserDataHubUsersPage
import com.example.data.model.UserDataHubUsersQuery
import com.example.data.model.isStrictUserDataHubRole
import com.example.data.model.userDataHubActionLabelFa
import com.example.data.model.userDataHubStatusLabelFa
import com.example.ui.cms.MokCmsTextRole
import com.example.ui.cms.MokText
import com.example.ui.cms.ProvideMokScreenScope
import kotlinx.coroutines.delay

// Scoped light-luxury palette strictly for User Data at a Glance (White + Deep Navy + Black + Subtle Gold)
internal val HubObsidianBlack = Color(0xFFFFFFFF)   // Main canvas: crisp white (#FFFFFF)
internal val HubDeepNavy = Color(0xFFF7F8FA)        // Secondary light surface (#F7F8FA)
internal val HubNavySurface = Color(0xFFFFFFFF)     // White cards & panels (#FFFFFF)
internal val HubNavyElevated = Color(0xFF102542)    // Primary navy for selected chips/buttons (#102542)
internal val HubTitleNavy = Color(0xFF09182B)       // Deep navy headings & KPI numbers (#09182B)
internal val HubWhite = Color(0xFF171717)           // Primary dark text on white (#171717)
internal val HubOnNavyWhite = Color(0xFFFFFFFF)     // White text on navy / badge surfaces
internal val HubSoftWhite = Color(0xFF102542)       // Secondary navy text/icons (#102542)
internal val HubMutedText = Color(0xFF454545)       // Readable dark gray secondary text (#454545)
internal val HubBorderNavy = Color(0xFFD0D9E6)      // Subtle navy-tinted hairline border
internal val HubBorderNavyStrong = Color(0xFF102542)// Crisp navy border for unselected chips/buttons
internal val HubBorderSubtle = Color(0xFFE5EAF2)    // Ultra-subtle inner border
internal val HubGoldAccent = Color(0xFFD6A83D)      // Luxury gold accent & subtle borders (#D6A83D)
internal val HubGoldText = Color(0xFF8C6209)        // High-contrast dark gold text on white
internal val HubChartBlue = Color(0xFFD6A83D)       // Chart secondary bar (gold)
internal val HubErrorCoral = Color(0xFFB91C1C)      // Accessible crimson error text on white
internal val HubBadgeRed = Color(0xFFC62828)        // Unread badge bg (with HubOnNavyWhite text)
internal val HubStatusGreen = Color(0xFF047857)     // Accessible emerald status text on white
internal val HubStatusGreenBg = Color(0xFFECFDF5)   // Soft emerald pill bg on white

internal const val AUTO_REFRESH_INTERVAL_MS = 60_000L
internal const val AUTO_REFRESH_STALE_MS = 30_000L

internal enum class HubDestination(val labelFa: String, val icon: ImageVector) {
    DASHBOARD("داشبورد", Icons.Outlined.SpaceDashboard),
    USERS("کاربران", Icons.Outlined.Group),
    SECTIONS("بخش‌ها", Icons.Outlined.GridView),
    REPORT("گزارش", Icons.Outlined.Assessment)
}

private val DefaultHubSections: List<UserDataHubModuleBreakdown> = listOf(
    UserDataHubModuleBreakdown("ON_BA_MAN", "اون با من", "درخواست‌های مشارکت و نیازهای مردمی"),
    UserDataHubModuleBreakdown("ATLAS", "اطلس موسیقی", "نوازندگان و موقعیت‌های ثبت‌شده"),
    UserDataHubModuleBreakdown("GOLDEN_ANGELS", "Golden Angels", "عضویت و فعالیت Golden Angels"),
    UserDataHubModuleBreakdown("AMBASSADORS", "درگاه سفیران", "سفیران و درخواست‌های همکاری"),
    UserDataHubModuleBreakdown("ORGANIZATIONS", "تشکل‌ها", "دانش‌آموزی، دانشجویی، آزاد و موزیسین‌ها"),
    UserDataHubModuleBreakdown("ENSEMBLE", "گروه‌نوازی", "تولیدات گروهی (Water / Crust / Mantle / Core)"),
    UserDataHubModuleBreakdown("CLUBS", "باشگاه‌ها و خانه‌ها", "کلوب‌ها و خانه‌های ساز"),
    UserDataHubModuleBreakdown("SUBSCRIPTIONS", "اشتراک‌ها", "اعتبار، شروع، پایان و تمدید"),
    UserDataHubModuleBreakdown("EVENTS", "رویدادها", "کرسی، مسابقه بی‌برنده، پنجره، شب‌های موسیقی"),
    UserDataHubModuleBreakdown("HALLS", "تالارها و اجراها", "دنبال‌کنندگان، مهمانان و تعاملات"),
    UserDataHubModuleBreakdown("REQUESTS_TICKETS", "درخواست‌ها و پشتیبانی", "تیکت‌ها و پیشنهادهای کاربران"),
    UserDataHubModuleBreakdown("ROOMS_CHAT", "اتاق‌ها و گفتگو", "حضور در اتاق‌های صوتی/ویدیویی")
)

private fun hubSectionIcon(key: String): ImageVector = when (key.uppercase()) {
    "ON_BA_MAN" -> Icons.Outlined.VolunteerActivism
    "ATLAS" -> Icons.Outlined.Map
    "GOLDEN_ANGELS" -> Icons.Outlined.StarOutline
    "AMBASSADORS" -> Icons.Outlined.Campaign
    "ORGANIZATIONS" -> Icons.Outlined.Groups
    "ENSEMBLE" -> Icons.Outlined.MusicNote
    "CLUBS" -> Icons.Outlined.HomeWork
    "SUBSCRIPTIONS" -> Icons.Outlined.Verified
    "EVENTS" -> Icons.Outlined.Event
    "HALLS" -> Icons.Outlined.Stadium
    "REQUESTS_TICKETS" -> Icons.Outlined.SupportAgent
    "ROOMS_CHAT" -> Icons.Outlined.Forum
    else -> Icons.Outlined.GridView
}

/**
 * Unified "User Data at a Glance" (داده‌های کاربران در یک نگاه) hub.
 * Compact, mobile-first executive dashboard with Navy/Petrol/White/Subtle-Gold palette,
 * list navigation menu, minimal timeframe filter menu, smart background auto-refresh,
 * and collapsible category cards with on-demand dedicated search.
 */
@Composable
fun UserDataHubScreen(
    authToken: String?,
    role: String,
    isAdminSession: Boolean,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val authorized = isStrictUserDataHubRole(role, isAdminSession) && !authToken.isNullOrBlank()

    ProvideMokScreenScope("user_data_hub") {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            if (!authorized) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(HubObsidianBlack)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = HubNavySurface,
                        shadowElevation = 4.dp,
                        border = BorderStroke(0.8.dp, HubErrorCoral.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = HubErrorCoral, modifier = Modifier.size(32.dp))
                            MokText("عدم دسترسی", color = HubTitleNavy, fontWeight = FontWeight.Bold, fontSize = 15.sp, cmsRole = MokCmsTextRole.TITLE)
                            MokText(
                                "این مرکز فقط برای مالک (Owner) و مدیر ارشد (Admin) قابل دسترس است.",
                                color = HubMutedText,
                                fontSize = 12.5.sp,
                                cmsRole = MokCmsTextRole.DESCRIPTION
                            )
                            Button(
                                onClick = onBack,
                                colors = ButtonDefaults.buttonColors(containerColor = HubNavyElevated, contentColor = HubOnNavyWhite),
                                border = BorderStroke(1.dp, HubGoldAccent),
                                modifier = Modifier.height(48.dp)
                            ) { MokText("بازگشت", color = HubOnNavyWhite, cmsRole = MokCmsTextRole.BUTTON_LABEL) }
                        }
                    }
                }
                return@CompositionLocalProvider
            }

            val token = authToken!!
            val hubVm: UserDataHubViewModel = viewModel()
            val uiState by hubVm.state.collectAsStateWithLifecycle()

            LaunchedEffect(token) {
                hubVm.ensureInitialized(token)
            }

            LaunchedEffect(hubVm, context) {
                hubVm.events.collect { ev ->
                    ev.toastMessage?.takeIf { it.isNotBlank() }?.let { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                    ev.shareIntent?.let { intent ->
                        runCatching { context.startActivity(intent) }
                            .onFailure {
                                Toast.makeText(context, "برنامه‌ای برای باز کردن یا اشتراک‌گذاری این فایل یافت نشد.", Toast.LENGTH_SHORT).show()
                            }
                    }
                }
            }

            val activeDestination = uiState.activeDestination
            val timeframe = uiState.timeframe
            val dashboard = uiState.dashboard
            val dashboardLoading = uiState.dashboardLoading
            val dashboardError = uiState.dashboardError
            val usersQuery = uiState.usersQuery
            val usersPage = uiState.usersPage
            val usersLoading = uiState.usersLoading
            val usersError = uiState.usersError
            val expandedSectionKey = uiState.expandedSectionKey
            val selectedEnsemblePillar = uiState.selectedEnsemblePillar
            val sectionSearches = uiState.sectionSearches
            val sectionPages = uiState.sectionPages
            val sectionLoadingMap = uiState.sectionLoadingMap
            val ensemblePrecomputed = uiState.ensemblePrecomputed
            val auditItems = uiState.auditItems
            val formattedAuditDates = uiState.formattedAuditDates
            val auditLoading = uiState.auditLoading
            val showDossier = uiState.showDossier
            val dossierLoading = uiState.dossierLoading
            val dossierError = uiState.dossierError
            val activeDossier = uiState.activeDossier
            val isExporting = uiState.isExporting

            var showNavMenu by remember { mutableStateOf(false) }
            var showTimeframeMenu by remember { mutableStateOf(false) }

            // Smart lifecycle-aware silent auto-refresh (pauses in background, avoids duplicate initial requests)
            LaunchedEffect(lifecycleOwner, hubVm) {
                lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    while (true) {
                        delay(AUTO_REFRESH_INTERVAL_MS)
                        hubVm.refreshActiveIfStale(maxAgeMs = AUTO_REFRESH_STALE_MS, silent = true)
                    }
                }
            }

            DisposableEffect(lifecycleOwner, hubVm) {
                var skipInitialResume = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        if (skipInitialResume) {
                            skipInitialResume = false
                        } else {
                            hubVm.refreshActiveIfStale(maxAgeMs = AUTO_REFRESH_STALE_MS, silent = true)
                        }
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(HubObsidianBlack)
                    .testTag("user_data_hub_screen")
            ) {
                // Clean, minimal header: Back + Title + Timeframe Filter Icon + List Menu Icon
                Surface(
                    color = HubSurfaceWhite(),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("user_data_hub_back_btn")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "بازگشت",
                                    tint = HubTitleNavy,
                                    modifier = Modifier.size(21.dp)
                                )
                            }

                            MokText(
                                "داده‌های کاربران در یک نگاه",
                                color = HubTitleNavy,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                cmsRole = MokCmsTextRole.TITLE,
                                modifier = Modifier.weight(1f)
                            )

                            // Compact Timeframe Filter icon with dropdown menu
                            Box {
                                IconButton(
                                    onClick = { showTimeframeMenu = true },
                                    modifier = Modifier.testTag("user_data_hub_timeframe_btn")
                                ) {
                                    Box(contentAlignment = Alignment.TopEnd) {
                                        Icon(
                                            Icons.Outlined.FilterList,
                                            contentDescription = "فیلتر بازه زمانی",
                                            tint = if (timeframe != UserDataHubTimeframe.DAYS_30) HubGoldText else HubSoftWhite,
                                            modifier = Modifier.size(21.dp)
                                        )
                                        if (timeframe != UserDataHubTimeframe.DAYS_30) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(HubGoldAccent)
                                            )
                                        }
                                    }
                                }
                                DropdownMenu(
                                    expanded = showTimeframeMenu,
                                    onDismissRequest = { showTimeframeMenu = false },
                                    modifier = Modifier
                                        .background(HubNavySurface)
                                        .border(0.9.dp, HubGoldAccent.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                        .testTag("user_data_hub_timeframe_menu")
                                ) {
                                    UserDataHubTimeframe.entries.forEach { tf ->
                                        val isSelected = timeframe == tf
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    MokText(
                                                        tf.labelFa,
                                                        color = if (isSelected) HubTitleNavy else HubWhite,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                        cmsRole = MokCmsTextRole.BUTTON_LABEL
                                                    )
                                                    if (isSelected) {
                                                        Spacer(Modifier.width(12.dp))
                                                        Icon(
                                                            Icons.Default.Check,
                                                            contentDescription = null,
                                                            tint = HubGoldText,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            },
                                            onClick = {
                                                hubVm.selectTimeframe(tf)
                                                showTimeframeMenu = false
                                            },
                                            modifier = Modifier.testTag("user_data_hub_tf_${tf.key}")
                                        )
                                    }
                                }
                            }

                            // Compact 4-section List Navigation menu button
                            Box {
                                IconButton(
                                    onClick = { showNavMenu = true },
                                    modifier = Modifier.testTag("user_data_hub_nav_menu_btn")
                                ) {
                                    Icon(
                                        Icons.Outlined.Menu,
                                        contentDescription = "منوی بخش‌ها",
                                        tint = HubSoftWhite,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                HubDestinationMenu(
                                    expanded = showNavMenu,
                                    selected = activeDestination,
                                    onDismiss = { showNavMenu = false },
                                    onSelect = { dest ->
                                        hubVm.selectDestination(dest)
                                        showNavMenu = false
                                    }
                                )
                            }
                        }

                        HorizontalDivider(color = HubGoldAccent.copy(alpha = 0.55f), thickness = 0.9.dp)

                        // Slim active-section selector strip (compact, zero bulky tabs)
                        var showInlineNavMenu by remember { mutableStateOf(false) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(HubDeepNavy)
                                .padding(horizontal = 12.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box {
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showInlineNavMenu = true }
                                        .padding(horizontal = 4.dp, vertical = 6.dp)
                                        .testTag("user_data_hub_active_dest_btn"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        activeDestination.icon,
                                        contentDescription = null,
                                        tint = HubGoldText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    MokText(
                                        activeDestination.labelFa,
                                        color = HubTitleNavy,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        cmsRole = MokCmsTextRole.MENU_LABEL
                                    )
                                    Icon(
                                        Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = "تغییر نما",
                                        tint = HubSoftWhite,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                HubDestinationMenu(
                                    expanded = showInlineNavMenu,
                                    selected = activeDestination,
                                    onDismiss = { showInlineNavMenu = false },
                                    onSelect = { dest ->
                                        hubVm.selectDestination(dest)
                                        showInlineNavMenu = false
                                    }
                                )
                            }

                            val contextPillText = when (activeDestination) {
                                HubDestination.DASHBOARD -> timeframe.labelFa
                                HubDestination.USERS -> "${usersPage?.total ?: 0} کاربر"
                                HubDestination.SECTIONS -> "${dashboard?.moduleBreakdown?.size ?: DefaultHubSections.size} بخش"
                                HubDestination.REPORT -> "${auditItems.size} رویداد"
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = HubNavySurface,
                                border = BorderStroke(0.8.dp, HubGoldAccent.copy(alpha = 0.55f))
                            ) {
                                MokText(
                                    contextPillText,
                                    color = HubTitleNavy,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    cmsEditable = false
                                )
                            }
                        }
                    }
                }

                if (isExporting) {
                    LinearProgressIndicator(
                        color = HubGoldAccent,
                        trackColor = HubDeepNavy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .testTag("hub_export_progress")
                    )
                }

                when (activeDestination) {
                    HubDestination.DASHBOARD -> DashboardTabContent(
                        dashboard = dashboard,
                        isLoading = dashboardLoading,
                        error = dashboardError,
                        onSelectSection = { key -> hubVm.openSectionFromDashboard(key) },
                        onOpenUsersWithSection = { key -> hubVm.openUsersWithSection(key) }
                    )
                    HubDestination.USERS -> UsersTabContent(
                        query = usersQuery,
                        page = usersPage,
                        isLoading = usersLoading,
                        error = usersError,
                        isExporting = isExporting,
                        onQueryChange = { hubVm.updateUsersQuery(it) },
                        onApplyQuery = { hubVm.loadUsers(it) },
                        onOpenDossier = { hubVm.openDossier(it) },
                        onExportXlsx = { hubVm.triggerXlsxExport(context, "USERS") },
                        onExportPdf = { hubVm.triggerPdfExport(context, "USERS") }
                    )
                    HubDestination.SECTIONS -> SectionsTabContent(
                        modules = dashboard?.moduleBreakdown?.takeIf { it.isNotEmpty() } ?: DefaultHubSections,
                        expandedKey = expandedSectionKey,
                        selectedEnsemblePillar = selectedEnsemblePillar,
                        sectionSearches = sectionSearches,
                        sectionPages = sectionPages,
                        sectionLoadingMap = sectionLoadingMap,
                        ensemblePrecomputed = ensemblePrecomputed,
                        isExporting = isExporting,
                        onToggleSection = { key -> hubVm.toggleSection(key) },
                        onSelectEnsemblePillar = { pillarId -> hubVm.selectEnsemblePillar(pillarId) },
                        onSearchChange = { key, value -> hubVm.updateSectionSearch(key, value) },
                        onSearchSubmit = { key -> hubVm.loadSection(key, sectionSearches[key].orEmpty(), 1) },
                        onPageChange = { key, pageNum -> hubVm.loadSection(key, sectionSearches[key].orEmpty(), pageNum) },
                        onOpenDossier = { if (it.isNotBlank()) hubVm.openDossier(it) },
                        onExportXlsx = { key -> hubVm.triggerXlsxExport(context, "SECTION", sectionKey = key) },
                        onExportPdf = { key -> hubVm.triggerPdfExport(context, "SECTION", sectionKey = key) }
                    )
                    HubDestination.REPORT -> AuditTabContent(
                        items = auditItems,
                        formattedDates = formattedAuditDates,
                        isLoading = auditLoading
                    )
                }
            }

            if (showDossier) {
                UserDataHubDossierDialog(
                    dossier = activeDossier,
                    isLoading = dossierLoading,
                    errorMessage = dossierError,
                    isExporting = isExporting,
                    onExportXlsx = { uid -> hubVm.triggerXlsxExport(context, "DOSSIER", userId = uid) },
                    onExportPdf = { uid -> hubVm.triggerPdfExport(context, "DOSSIER", userId = uid) },
                    onDismiss = { hubVm.dismissDossier() },
                    createdAtFormatted = uiState.dossierCreatedAtFormatted,
                    lastActiveFormatted = uiState.dossierLastActiveFormatted
                )
            }
        }
    }
}

@Composable
private fun HubDestinationMenu(
    expanded: Boolean,
    selected: HubDestination,
    onDismiss: () -> Unit,
    onSelect: (HubDestination) -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier
            .background(HubNavySurface)
            .border(0.9.dp, HubGoldAccent.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            .testTag("user_data_hub_nav_dropdown")
    ) {
        HubDestination.entries.forEach { dest ->
            val isSelected = selected == dest
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        dest.icon,
                        contentDescription = null,
                        tint = if (isSelected) HubGoldText else HubSoftWhite,
                        modifier = Modifier.size(18.dp)
                    )
                },
                text = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MokText(
                            dest.labelFa,
                            color = if (isSelected) HubTitleNavy else HubWhite,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            cmsRole = MokCmsTextRole.MENU_LABEL
                        )
                        if (isSelected) {
                            Spacer(Modifier.width(12.dp))
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = HubGoldText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                },
                onClick = { onSelect(dest) },
                modifier = Modifier.testTag("user_data_hub_menu_${dest.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun DashboardTabContent(
    dashboard: UserDataHubDashboard?,
    isLoading: Boolean,
    error: String?,
    onSelectSection: (String) -> Unit,
    onOpenUsersWithSection: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (isLoading && dashboard == null) {
            item {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = HubGoldAccent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            return@LazyColumn
        }
        if (!error.isNullOrBlank() && dashboard == null) {
            item { MokText(error, color = HubErrorCoral, fontSize = 12.5.sp) }
            return@LazyColumn
        }

        dashboard?.let { d ->
            val k = d.kpis
            item {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        KpiTile("کل کاربران", k.totalUsers, Modifier.weight(1f)) { onOpenUsersWithSection("ALL") }
                        KpiTile("کاربران فعال", k.activeUsers, Modifier.weight(1f)) { onOpenUsersWithSection("ALL") }
                        KpiTile("بررسی‌نشده", k.newUnreviewedRequests, Modifier.weight(1f), highlight = k.newUnreviewedRequests > 0) { onSelectSection("ON_BA_MAN") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        KpiTile("کاربر جدید", k.newUsersInRange, Modifier.weight(1f)) { onOpenUsersWithSection("ALL") }
                        KpiTile("اشتراک فعال", k.activeSubscriptions, Modifier.weight(1f)) { onOpenUsersWithSection("SUBSCRIPTIONS") }
                        KpiTile("منقضی", k.expiredSubscriptions, Modifier.weight(1f)) { onOpenUsersWithSection("SUBSCRIPTIONS") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        KpiTile("اون با من", k.onBaManRequests, Modifier.weight(1f)) { onSelectSection("ON_BA_MAN") }
                        KpiTile("تشکل‌ها", k.orgMembers, Modifier.weight(1f)) { onSelectSection("ORGANIZATIONS") }
                        KpiTile("رویدادها", k.eventParticipations, Modifier.weight(1f)) { onSelectSection("EVENTS") }
                    }
                }
            }

            if (d.growthTrend.isNotEmpty()) {
                item { GrowthTrendChart(d.growthTrend) }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 3.dp, height = 14.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(HubGoldAccent)
                    )
                    MokText(
                        "بخش‌های MOK",
                        color = HubTitleNavy,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        cmsRole = MokCmsTextRole.TITLE
                    )
                }
            }

            items(d.moduleBreakdown, key = { it.key }) { mod ->
                ModuleCategoryCard(mod = mod, onClick = { onSelectSection(mod.key) })
            }
        }
        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: Int,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(64.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = HubNavySurface,
        shadowElevation = 1.dp,
        border = BorderStroke(
            width = if (highlight) 1.dp else 0.8.dp,
            color = if (highlight) HubGoldAccent else HubBorderNavyStrong.copy(alpha = 0.24f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            MokText(
                value.toString(),
                color = if (highlight) HubGoldText else HubTitleNavy,
                fontWeight = FontWeight.Bold,
                fontSize = 16.5.sp,
                cmsEditable = false
            )
            MokText(
                label,
                color = HubMutedText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GrowthTrendChart(points: List<UserDataHubGrowthPoint>) {
    val maxVal = (points.maxOfOrNull { maxOf(it.newUsers, it.newRequests) } ?: 1).coerceAtLeast(1)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = HubNavySurface,
        shadowElevation = 1.dp,
        border = BorderStroke(0.8.dp, HubBorderNavyStrong.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    "روند رشد",
                    color = HubTitleNavy,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    cmsRole = MokCmsTextRole.TITLE
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    LegendDot("کاربران", HubNavyElevated)
                    LegendDot("درخواست‌ها", HubChartBlue)
                }
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                val groupWidth = size.width / points.size.coerceAtLeast(1)
                val barW = (groupWidth * 0.25f).coerceAtLeast(5f)
                points.forEachIndexed { i, pt ->
                    val cx = i * groupWidth + groupWidth / 2f
                    val uH = (pt.newUsers.toFloat() / maxVal) * (size.height - 6f)
                    val rH = (pt.newRequests.toFloat() / maxVal) * (size.height - 6f)
                    drawRoundRect(
                        color = HubNavyElevated,
                        topLeft = Offset(cx - barW - 2f, size.height - uH),
                        size = Size(barW, uH.coerceAtLeast(2f)),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = HubChartBlue,
                        topLeft = Offset(cx + 2f, size.height - rH),
                        size = Size(barW, rH.coerceAtLeast(2f)),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                points.forEach { pt ->
                    MokText(pt.label, color = HubMutedText, fontSize = 9.sp, cmsEditable = false)
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        MokText(label, color = HubMutedText, fontSize = 9.5.sp, cmsEditable = false)
    }
}

@Composable
private fun ModuleCategoryCard(
    mod: UserDataHubModuleBreakdown,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("hub_section_card_${mod.key}"),
        shape = RoundedCornerShape(11.dp),
        color = HubNavySurface,
        shadowElevation = 1.dp,
        border = BorderStroke(
            0.8.dp,
            if (mod.unreadCount > 0) HubGoldAccent else HubBorderNavyStrong.copy(alpha = 0.22f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(HubDeepNavy)
                    .border(0.6.dp, HubGoldAccent.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = hubSectionIcon(mod.key),
                    contentDescription = mod.titleFa,
                    tint = HubGoldText,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                MokText(
                    mod.titleFa,
                    color = HubTitleNavy,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    cmsRole = MokCmsTextRole.TITLE
                )
                if (mod.subtitleFa.isNotBlank()) {
                    MokText(
                        mod.subtitleFa,
                        color = HubMutedText,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        cmsRole = MokCmsTextRole.SUBTITLE
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MokText(
                    "${mod.usersCount} کاربر",
                    color = HubSoftWhite,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    cmsEditable = false
                )
                if (mod.unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(HubBadgeRed)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        MokText(mod.unreadCount.toString(), color = HubOnNavyWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold, cmsEditable = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun UsersTabContent(
    query: UserDataHubUsersQuery,
    page: UserDataHubUsersPage?,
    isLoading: Boolean,
    error: String?,
    isExporting: Boolean,
    onQueryChange: (UserDataHubUsersQuery) -> Unit,
    onApplyQuery: (UserDataHubUsersQuery) -> Unit,
    onOpenDossier: (String) -> Unit,
    onExportXlsx: () -> Unit,
    onExportPdf: () -> Unit
) {
    var showSearchTools by remember {
        mutableStateOf(
            query.search.isNotBlank() || query.sectionKey != "ALL" || query.subscriptionStatus != "ALL"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Compact header action strip with on-demand search/filter toggle + Export buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText((page?.total ?: 0).toString(), color = HubTitleNavy, fontSize = 13.sp, fontWeight = FontWeight.Bold, cmsEditable = false)
                MokText("کاربر", color = HubMutedText, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
            }
            IconButton(
                onClick = { showSearchTools = !showSearchTools },
                modifier = Modifier.testTag("hub_users_toggle_search_btn")
            ) {
                Icon(
                    if (showSearchTools) Icons.Default.Close else Icons.Default.Search,
                    contentDescription = if (showSearchTools) "بستن جستجو" else "جستجو و فیلتر",
                    tint = if (showSearchTools) HubGoldText else HubSoftWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
            CompactExportButtons(
                isExporting = isExporting,
                onExportXlsx = onExportXlsx,
                onExportPdf = onExportPdf
            )
        }

        AnimatedVisibility(
            visible = showSearchTools,
            enter = expandVertically(tween(200)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)) {
                CompactSearchRow(
                    value = query.search,
                    placeholder = "جستجو با نام، موبایل یا شناسه...",
                    inputTag = "hub_users_search_input",
                    buttonTag = "hub_users_search_btn",
                    onValueChange = { onQueryChange(query.copy(search = it)) },
                    onSearch = { onApplyQuery(query.copy(page = 1)) }
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val sectionChips = listOf(
                        "ALL" to "همه",
                        "ON_BA_MAN" to "اون با من",
                        "ORGANIZATIONS" to "تشکل‌ها",
                        "ENSEMBLE" to "گروه‌نوازی",
                        "CLUBS" to "باشگاه‌ها",
                        "GOLDEN_ANGELS" to "Golden Angels",
                        "EVENTS" to "رویدادها"
                    )
                    items(sectionChips) { (key, label) ->
                        val selected = query.sectionKey == key
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val next = query.copy(sectionKey = key, page = 1)
                                onQueryChange(next)
                                onApplyQuery(next)
                            },
                            label = {
                                MokText(
                                    label,
                                    fontSize = 11.sp,
                                    color = if (selected) HubOnNavyWhite else HubSoftWhite,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    cmsRole = MokCmsTextRole.BUTTON_LABEL
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = HubNavySurface,
                                selectedContainerColor = HubNavyElevated,
                                selectedLabelColor = HubOnNavyWhite,
                                labelColor = HubSoftWhite
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = HubBorderNavyStrong.copy(alpha = 0.5f),
                                selectedBorderColor = HubGoldAccent,
                                borderWidth = 0.8.dp,
                                selectedBorderWidth = 1.dp
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    val subChips = listOf("ACTIVE" to "اشتراک فعال", "EXPIRED" to "اشتراک منقضی")
                    items(subChips) { (key, label) ->
                        val isSelected = query.subscriptionStatus == key
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                val next = query.copy(subscriptionStatus = if (isSelected) "ALL" else key, page = 1)
                                onQueryChange(next)
                                onApplyQuery(next)
                            },
                            label = {
                                MokText(
                                    label,
                                    fontSize = 11.sp,
                                    color = if (isSelected) HubStatusGreen else HubSoftWhite,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    cmsRole = MokCmsTextRole.BUTTON_LABEL
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = HubNavySurface,
                                selectedContainerColor = HubStatusGreenBg,
                                selectedLabelColor = HubStatusGreen,
                                labelColor = HubSoftWhite
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = HubBorderNavyStrong.copy(alpha = 0.5f),
                                selectedBorderColor = HubStatusGreen,
                                borderWidth = 0.8.dp,
                                selectedBorderWidth = 1.dp
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        when {
            isLoading && page == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = HubGoldAccent, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
            }
            !error.isNullOrBlank() && page == null -> MokText(error, color = HubErrorCoral, fontSize = 12.5.sp, modifier = Modifier.padding(12.dp))
            page == null || page.items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                MokText("کاربری با این فیلترها یافت نشد.", color = HubMutedText, fontSize = 12.5.sp)
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    contentPadding = PaddingValues(bottom = 14.dp)
                ) {
                    items(page.items, key = { it.userId }) { row ->
                        UserHubRowCard(row = row, onClick = { onOpenDossier(row.userId) })
                    }
                    if (page.totalPages > 1) {
                        item {
                            PaginationRow(
                                currentPage = page.page,
                                totalPages = page.totalPages,
                                onPage = { p ->
                                    val next = query.copy(page = p)
                                    onQueryChange(next)
                                    onApplyQuery(next)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserHubRowCard(row: UserDataHubUserRow, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("hub_user_row_${row.userId}"),
        shape = RoundedCornerShape(11.dp),
        color = HubNavySurface,
        shadowElevation = 1.dp,
        border = BorderStroke(0.8.dp, HubBorderNavyStrong.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                MokText(row.displayName, color = HubTitleNavy, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, cmsEditable = false)
                MokText(userDataHubStatusLabelFa(row.accountStatus), color = if (row.accountStatus == "ACTIVE") HubStatusGreen else HubMutedText, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, cmsEditable = false)
            }
            MokText("${row.phone.ifBlank { "بدون شماره" }} • ${row.city.ifBlank { "بدون شهر" }} • ${row.roleLabel}", color = HubMutedText, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, cmsEditable = false)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MokText("اشتراک: ${userDataHubStatusLabelFa(row.subscriptionStatus)}", color = HubSoftWhite, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, cmsEditable = false)
                MokText("اون‌بامن: ${row.onBaManRequestsCount} • رویداد: ${row.eventsCount} • تیکت: ${row.openTicketsCount}", color = HubMutedText, fontSize = 10.sp, cmsEditable = false)
            }
        }
    }
}

/**
 * Collapsible accordion list of all 12 MOK categories.
 * Initial state shows ONLY compact category cards (NO persistent search bar or bulky chip row).
 * Tapping a card smoothly expands its dedicated search box, export buttons, and nested details/hierarchy.
 */
@Composable
private fun SectionsTabContent(
    modules: List<UserDataHubModuleBreakdown>,
    expandedKey: String?,
    selectedEnsemblePillar: String,
    sectionSearches: Map<String, String>,
    sectionPages: Map<String, UserDataHubSectionPage>,
    sectionLoadingMap: Map<String, Boolean>,
    ensemblePrecomputed: UserDataHubEnsemblePrecomputed?,
    isExporting: Boolean,
    onToggleSection: (String) -> Unit,
    onSelectEnsemblePillar: (String) -> Unit,
    onSearchChange: (String, String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onPageChange: (String, Int) -> Unit,
    onOpenDossier: (String) -> Unit,
    onExportXlsx: (String) -> Unit,
    onExportPdf: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("hub_sections_accordion_list"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        modules.forEach { mod ->
            val isExpanded = expandedKey == mod.key
            val currentSearch = sectionSearches[mod.key].orEmpty()
            val currentPage = sectionPages[mod.key]
            val isLoading = sectionLoadingMap[mod.key] == true

            item(key = "section_hdr_${mod.key}") {

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hub_category_card_${mod.key}"),
                shape = RoundedCornerShape(12.dp),
                color = HubNavySurface,
                shadowElevation = 1.dp,
                border = BorderStroke(
                    width = if (isExpanded) 1.dp else 0.8.dp,
                    color = if (isExpanded) HubGoldAccent else HubBorderNavyStrong.copy(alpha = 0.22f)
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Compact category header row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onToggleSection(mod.key) }
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(HubDeepNavy)
                                .border(0.6.dp, HubGoldAccent.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = hubSectionIcon(mod.key),
                                contentDescription = mod.titleFa,
                                tint = HubGoldText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                MokText(
                                    mod.titleFa,
                                    color = HubTitleNavy,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    cmsRole = MokCmsTextRole.TITLE
                                )
                                if (mod.key == "ENSEMBLE") {
                                    MokText(
                                        "(ENSEMBLE)",
                                        color = HubMutedText,
                                        fontSize = 9.5.sp,
                                        cmsEditable = false
                                    )
                                }
                            }
                            if (mod.subtitleFa.isNotBlank()) {
                                MokText(
                                    mod.subtitleFa,
                                    color = HubMutedText,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    cmsRole = MokCmsTextRole.SUBTITLE
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val totalText = if (currentPage != null) "${currentPage.total} رکورد" else "${mod.usersCount} کاربر"
                            MokText(totalText, color = HubSoftWhite, fontSize = 10.sp, fontWeight = FontWeight.Medium, cmsEditable = false)
                            if (mod.unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(HubBadgeRed)
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                ) {
                                    MokText(mod.unreadCount.toString(), color = HubOnNavyWhite, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, cmsEditable = false)
                                }
                            }
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (isExpanded) "بستن" else "باز کردن",
                                tint = if (isExpanded) HubGoldText else HubSoftWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Expanded panel: dedicated search bar + export buttons + subcategories/records
                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically(tween(220)) + fadeIn(tween(190)),
                        exit = shrinkVertically(tween(190)) + fadeOut(tween(140))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(HubDeepNavy)
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Dedicated search bar (visible ONLY when expanded!)
                            CompactSearchRow(
                                value = currentSearch,
                                placeholder = "جستجو در ${mod.titleFa}...",
                                inputTag = "hub_section_search_input_${mod.key}",
                                buttonTag = "hub_section_search_btn_${mod.key}",
                                onValueChange = { onSearchChange(mod.key, it) },
                                onSearch = { onSearchSubmit(mod.key) }
                            )

                            // Compact record count + XLSX / PDF row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MokText(
                                    "${currentPage?.total ?: 0} رکورد",
                                    color = HubMutedText,
                                    fontSize = 11.sp,
                                    cmsEditable = false
                                )
                                CompactExportButtons(
                                    isExporting = isExporting,
                                    onExportXlsx = { onExportXlsx(mod.key) },
                                    onExportPdf = { onExportPdf(mod.key) }
                                )
                            }

                            if (mod.key == "ENSEMBLE") {
                                UserDataHubEnsembleContent(
                                    page = currentPage,
                                    selectedPillarFilter = selectedEnsemblePillar,
                                    isLoading = isLoading,
                                    onSelectPillarFilter = onSelectEnsemblePillar,
                                    onOpenDossier = onOpenDossier,
                                    onPageChange = { onPageChange(mod.key, it) },
                                    precomputed = ensemblePrecomputed
                                )
                            } else {
                                when {
                                    isLoading && currentPage == null -> Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .height(80.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = HubGoldAccent,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    currentPage == null || currentPage.items.isEmpty() -> MokText(
                                        "رکوردی در این بخش ثبت نشده است.",
                                        color = HubMutedText,
                                        fontSize = 11.5.sp,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }

            if (isExpanded && mod.key != "ENSEMBLE" && currentPage != null && currentPage.items.isNotEmpty()) {
                itemsIndexed(
                    items = currentPage.items,
                    key = { index, item -> "${mod.key}_row_${index}_${item.id}_${item.userId}" }
                ) { _, item ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .heightIn(min = 48.dp)
                            .clickable(enabled = item.userId.isNotBlank()) { onOpenDossier(item.userId) },
                        shape = RoundedCornerShape(9.dp),
                        color = HubNavySurface,
                        border = BorderStroke(0.6.dp, HubBorderNavy)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MokText(
                                    item.title,
                                    color = HubWhite,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    cmsEditable = false
                                )
                                Spacer(Modifier.width(6.dp))
                                MokText(
                                    userDataHubStatusLabelFa(item.status),
                                    color = if (item.status.equals("ACTIVE", true) || item.status.equals("APPROVED", true)) HubStatusGreen else HubGoldText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    cmsEditable = false
                                )
                            }
                            MokText(
                                "${item.userName.ifBlank { "—" }} • ${item.phone.ifBlank { "—" }} • ${item.city.ifBlank { "—" }}",
                                color = HubMutedText,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                cmsEditable = false
                            )
                            if (item.subtitle.isNotBlank()) {
                                MokText(
                                    item.subtitle,
                                    color = HubMutedText,
                                    fontSize = 10.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    cmsEditable = false
                                )
                            }
                        }
                    }
                }
                if (currentPage.totalPages > 1) {
                    item(key = "${mod.key}_pager") {
                        Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                            PaginationRow(
                                currentPage = currentPage.page,
                                totalPages = currentPage.totalPages,
                                onPage = { onPageChange(mod.key, it) }
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun CompactSearchRow(
    value: String,
    placeholder: String,
    inputTag: String,
    buttonTag: String,
    onValueChange: (String) -> Unit,
    onSearch: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                MokText(
                    placeholder,
                    fontSize = 11.5.sp,
                    color = HubMutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    cmsRole = MokCmsTextRole.PLACEHOLDER
                )
            },
            trailingIcon = if (value.isNotEmpty()) {
                {
                    IconButton(onClick = {
                        onValueChange("")
                        onSearch()
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "پاک کردن", tint = HubMutedText, modifier = Modifier.size(16.dp))
                    }
                }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = HubSoftWhite,
                unfocusedBorderColor = HubBorderNavyStrong.copy(alpha = 0.35f),
                focusedContainerColor = HubNavySurface,
                unfocusedContainerColor = HubNavySurface,
                focusedTextColor = HubWhite,
                unfocusedTextColor = HubWhite,
                cursorColor = HubSoftWhite
            ),
            modifier = Modifier
                .weight(1f)
                .testTag(inputTag)
        )
        Surface(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onSearch)
                .testTag(buttonTag),
            shape = RoundedCornerShape(10.dp),
            color = HubNavyElevated,
            border = BorderStroke(1.dp, HubGoldAccent)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Search, contentDescription = "جستجو", tint = HubGoldAccent, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun CompactExportButtons(
    isExporting: Boolean,
    onExportXlsx: () -> Unit,
    onExportPdf: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(
            onClick = onExportXlsx,
            enabled = !isExporting,
            border = BorderStroke(1.dp, HubGoldAccent),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = HubNavyElevated,
                contentColor = HubOnNavyWhite
            ),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            shape = RoundedCornerShape(9.dp),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("hub_export_xlsx_btn")
        ) {
            Icon(Icons.Outlined.TableChart, contentDescription = null, tint = HubGoldAccent, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            MokText("اکسل", color = HubOnNavyWhite, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, cmsRole = MokCmsTextRole.BUTTON_LABEL)
        }
        OutlinedButton(
            onClick = onExportPdf,
            enabled = !isExporting,
            border = BorderStroke(0.9.dp, HubBorderNavyStrong),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = HubNavySurface,
                contentColor = HubSoftWhite
            ),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            shape = RoundedCornerShape(9.dp),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("hub_export_pdf_btn")
        ) {
            Icon(Icons.Outlined.Description, contentDescription = null, tint = HubSoftWhite, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            MokText("PDF", color = HubSoftWhite, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, cmsRole = MokCmsTextRole.BUTTON_LABEL)
        }
    }
}

@Composable
private fun AuditTabContent(
    items: List<UserDataHubAuditItem>,
    formattedDates: Map<String, String>,
    isLoading: Boolean
) {
    when {
        isLoading && items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = HubGoldAccent, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
        }
        items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            MokText("هنوز گزارشی ثبت نشده است.", color = HubMutedText, fontSize = 12.5.sp)
        }
        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(items, key = { it.id }) { log ->
                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = HubNavySurface,
                        shadowElevation = 1.dp,
                        border = BorderStroke(0.8.dp, HubBorderNavyStrong.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(HubDeepNavy)
                                    .border(0.6.dp, HubGoldAccent.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.History, contentDescription = null, tint = HubGoldText, modifier = Modifier.size(16.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                MokText(userDataHubActionLabelFa(log.action), color = HubTitleNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp, cmsEditable = false)
                                if (log.summary.isNotBlank()) MokText(log.summary, color = HubWhite, fontSize = 11.sp, cmsEditable = false)
                                val dt = formattedDates[log.id].orEmpty()
                                MokText("${log.actorName.ifBlank { log.actorRole }} • $dt", color = HubMutedText, fontSize = 10.sp, cmsEditable = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PaginationRow(
    currentPage: Int,
    totalPages: Int,
    onPage: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = { onPage((currentPage - 1).coerceAtLeast(1)) },
            enabled = currentPage > 1,
            border = BorderStroke(0.9.dp, if (currentPage > 1) HubBorderNavyStrong else HubBorderNavy),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = HubNavySurface,
                contentColor = HubSoftWhite
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            modifier = Modifier.heightIn(min = 48.dp)
        ) { MokText("صفحه قبل", color = if (currentPage > 1) HubSoftWhite else HubMutedText.copy(alpha = 0.55f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium, cmsRole = MokCmsTextRole.BUTTON_LABEL) }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            MokText("صفحه", color = HubMutedText, fontSize = 11.sp)
            MokText(currentPage.toString(), color = HubGoldText, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, cmsEditable = false)
            MokText("از", color = HubMutedText, fontSize = 11.sp)
            MokText(totalPages.toString(), color = HubTitleNavy, fontSize = 11.sp, fontWeight = FontWeight.Medium, cmsEditable = false)
        }
        OutlinedButton(
            onClick = { onPage((currentPage + 1).coerceAtMost(totalPages)) },
            enabled = currentPage < totalPages,
            border = BorderStroke(0.9.dp, if (currentPage < totalPages) HubBorderNavyStrong else HubBorderNavy),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = HubNavySurface,
                contentColor = HubSoftWhite
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            modifier = Modifier.heightIn(min = 48.dp)
        ) { MokText("صفحه بعد", color = if (currentPage < totalPages) HubSoftWhite else HubMutedText.copy(alpha = 0.55f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium, cmsRole = MokCmsTextRole.BUTTON_LABEL) }
    }
}

private fun HubSurfaceWhite(): Color = HubNavySurface
