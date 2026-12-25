package com.example.ui.datahub

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.auth.UserDataHubApiClient
import com.example.data.model.UserDataHubAuditItem
import com.example.data.model.UserDataHubDashboard
import com.example.data.model.UserDataHubDossier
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
import com.example.util.JalaliCalendar
import com.example.util.UserDataHubExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal val HubObsidianBlack = Color(0xFF04070D)
internal val HubDeepNavy = Color(0xFF0A1629)
internal val HubNavySurface = Color(0xFF0F1F38)
internal val HubNavyElevated = Color(0xFF15294A)
internal val HubWhite = Color(0xFFFFFFFF)
internal val HubSoftWhite = Color(0xFFE9EFF8)
internal val HubMutedText = Color(0xFF9EB3D1)
internal val HubBorderNavy = Color(0xFF23395C)
internal val HubBorderSubtle = Color(0x1FFFFFFF)
internal val HubChartBlue = Color(0xFF4F8CC9)
internal val HubErrorCoral = Color(0xFFFF8A80)
internal val HubBadgeRed = Color(0xFFD94A4A)
internal val HubStatusGreen = Color(0xFF81C784)

/**
 * Unified "User Data at a Glance" (داده‌های کاربران در یک نگاه) hub.
 * Strictly gated to Owner & Admin sessions. Zero financial data anywhere.
 * Every user-facing static text is routed through the global Live Text CMS (`MokText`).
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
    val scope = rememberCoroutineScope()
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
                        shape = RoundedCornerShape(18.dp),
                        color = HubNavySurface,
                        shadowElevation = 6.dp,
                        border = BorderStroke(1.dp, HubErrorCoral.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = HubErrorCoral, modifier = Modifier.size(40.dp))
                            MokText("عدم دسترسی", color = HubWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp, cmsRole = MokCmsTextRole.TITLE)
                            MokText(
                                "این مرکز فقط برای مالک (Owner) و مدیر ارشد (Admin) قابل دسترس است.",
                                color = HubMutedText,
                                fontSize = 13.sp,
                                cmsRole = MokCmsTextRole.DESCRIPTION
                            )
                            Button(
                                onClick = onBack,
                                colors = ButtonDefaults.buttonColors(containerColor = HubWhite, contentColor = HubObsidianBlack),
                                modifier = Modifier.height(48.dp)
                            ) { MokText("بازگشت", cmsRole = MokCmsTextRole.BUTTON_LABEL) }
                        }
                    }
                }
                return@CompositionLocalProvider
            }

            val token = authToken!!
            var activeTab by remember { mutableIntStateOf(0) }
            var timeframe by remember { mutableStateOf(UserDataHubTimeframe.DAYS_30) }
            var dashboard by remember { mutableStateOf<UserDataHubDashboard?>(null) }
            var dashboardLoading by remember { mutableStateOf(false) }
            var dashboardError by remember { mutableStateOf<String?>(null) }

            var usersQuery by remember { mutableStateOf(UserDataHubUsersQuery()) }
            var usersPage by remember { mutableStateOf<UserDataHubUsersPage?>(null) }
            var usersLoading by remember { mutableStateOf(false) }
            var usersError by remember { mutableStateOf<String?>(null) }

            var selectedSectionKey by remember { mutableStateOf("ON_BA_MAN") }
            var selectedEnsemblePillar by remember { mutableStateOf("ALL") }
            var sectionSearch by remember { mutableStateOf("") }
            var sectionPage by remember { mutableStateOf<UserDataHubSectionPage?>(null) }
            var sectionLoading by remember { mutableStateOf(false) }

            var auditItems by remember { mutableStateOf<List<UserDataHubAuditItem>>(emptyList()) }
            var auditLoading by remember { mutableStateOf(false) }

            var showDossier by remember { mutableStateOf(false) }
            var dossierLoading by remember { mutableStateOf(false) }
            var dossierError by remember { mutableStateOf<String?>(null) }
            var activeDossier by remember { mutableStateOf<UserDataHubDossier?>(null) }
            var isExporting by remember { mutableStateOf(false) }

            fun loadDashboard() {
                scope.launch {
                    dashboardLoading = true
                    dashboardError = null
                    UserDataHubApiClient.fetchDashboard(token, timeframe.key)
                        .onSuccess { dashboard = it }
                        .onFailure { dashboardError = it.message ?: "خطا در بارگذاری داشبورد" }
                    dashboardLoading = false
                }
            }

            fun loadUsers(q: UserDataHubUsersQuery = usersQuery) {
                scope.launch {
                    usersLoading = true
                    usersError = null
                    UserDataHubApiClient.fetchUsers(token, q)
                        .onSuccess { usersPage = it }
                        .onFailure { usersError = it.message ?: "خطا در بارگذاری کاربران" }
                    usersLoading = false
                }
            }

            fun loadSection(
                key: String = selectedSectionKey,
                q: String = sectionSearch,
                p: Int = 1,
                pillarId: String = if (key == "ENSEMBLE") selectedEnsemblePillar else "ALL"
            ) {
                scope.launch {
                    sectionLoading = true
                    val effectivePageSize = if (key == "ENSEMBLE") 200 else 30
                    UserDataHubApiClient.fetchSection(
                        token = token,
                        sectionKey = key,
                        search = q,
                        page = p,
                        pageSize = effectivePageSize,
                        pillarId = pillarId
                    )
                        .onSuccess { sectionPage = it }
                        .onFailure { Toast.makeText(context, it.message ?: "خطا در دریافت بخش", Toast.LENGTH_SHORT).show() }
                    sectionLoading = false
                }
            }

            fun loadAudit() {
                scope.launch {
                    auditLoading = true
                    UserDataHubApiClient.fetchAuditLogs(token)
                        .onSuccess { auditItems = it }
                        .onFailure { Toast.makeText(context, it.message ?: "خطا در دریافت گزارش دسترسی", Toast.LENGTH_SHORT).show() }
                    auditLoading = false
                }
            }

            fun openDossier(userId: String) {
                showDossier = true
                dossierLoading = true
                dossierError = null
                activeDossier = null
                scope.launch {
                    UserDataHubApiClient.fetchDossier(token, userId)
                        .onSuccess { activeDossier = it }
                        .onFailure { dossierError = it.message ?: "خطا در دریافت پرونده کاربر" }
                    dossierLoading = false
                }
            }

            fun triggerXlsxExport(scopeKey: String, sectionKey: String = "", userId: String = "") {
                scope.launch {
                    isExporting = true
                    UserDataHubApiClient.exportXlsx(
                        token = token,
                        scope = scopeKey,
                        sectionKey = sectionKey,
                        userId = userId,
                        query = usersQuery,
                        sectionSearch = sectionSearch,
                        sectionPillarId = if (sectionKey == "ENSEMBLE") selectedEnsemblePillar else "ALL"
                    ).onSuccess { binary ->
                        val intentRes = withContext(Dispatchers.IO) {
                            UserDataHubExporter.shareXlsxIntent(context, binary)
                        }
                        intentRes
                            .onSuccess { context.startActivity(it) }
                            .onFailure { Toast.makeText(context, "خطا در ایجاد فایل اکسل", Toast.LENGTH_SHORT).show() }
                    }.onFailure {
                        Toast.makeText(context, it.message ?: "خطا در خروجی اکسل", Toast.LENGTH_SHORT).show()
                    }
                    isExporting = false
                }
            }

            fun triggerPdfExport(scopeKey: String, sectionKey: String = "", userId: String = "") {
                scope.launch {
                    isExporting = true
                    UserDataHubApiClient.fetchPdfData(
                        token = token,
                        scope = scopeKey,
                        sectionKey = sectionKey,
                        userId = userId,
                        query = usersQuery,
                        sectionSearch = sectionSearch,
                        sectionPillarId = if (sectionKey == "ENSEMBLE") selectedEnsemblePillar else "ALL"
                    ).onSuccess { ds ->
                        val intentRes = withContext(Dispatchers.IO) {
                            UserDataHubExporter.sharePdfIntent(context, ds)
                        }
                        intentRes
                            .onSuccess { context.startActivity(it) }
                            .onFailure { Toast.makeText(context, "خطا در ساخت فایل PDF", Toast.LENGTH_SHORT).show() }
                    }.onFailure {
                        Toast.makeText(context, it.message ?: "خطا در دریافت داده‌های PDF", Toast.LENGTH_SHORT).show()
                    }
                    isExporting = false
                }
            }

            LaunchedEffect(timeframe) { loadDashboard() }
            LaunchedEffect(activeTab) {
                when (activeTab) {
                    0 -> if (dashboard == null) loadDashboard()
                    1 -> if (usersPage == null) loadUsers()
                    2 -> if (sectionPage == null || sectionPage?.sectionKey != selectedSectionKey) loadSection()
                    3 -> loadAudit()
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(HubObsidianBlack)
                    .testTag("user_data_hub_screen")
            ) {
                Surface(
                    color = HubDeepNavy,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("user_data_hub_back_btn")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = HubWhite)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            MokText(
                                "داده‌های کاربران در یک نگاه",
                                color = HubWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                cmsRole = MokCmsTextRole.TITLE
                            )
                            MokText(
                                "گزارش‌گیری و پایش یکپارچه (بدون اطلاعات مالی)",
                                color = HubMutedText,
                                fontSize = 11.sp,
                                cmsRole = MokCmsTextRole.SUBTITLE
                            )
                        }
                        IconButton(
                            onClick = {
                                when (activeTab) {
                                    0 -> loadDashboard()
                                    1 -> loadUsers()
                                    2 -> loadSection()
                                    3 -> loadAudit()
                                }
                            },
                            modifier = Modifier.testTag("user_data_hub_refresh_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "بروزرسانی", tint = HubSoftWhite)
                        }
                    }
                }

                val tabs = listOf("داشبورد", "کاربران", "بخش‌ها", "گزارش دسترسی")
                TabRow(
                    selectedTabIndex = activeTab,
                    containerColor = HubDeepNavy,
                    contentColor = HubWhite,
                    indicator = { positions ->
                        SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(positions[activeTab]),
                            color = HubWhite
                        )
                    }
                ) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = activeTab == idx,
                            onClick = { activeTab = idx },
                            text = {
                                MokText(
                                    label,
                                    color = if (activeTab == idx) HubWhite else HubMutedText,
                                    fontSize = 12.sp,
                                    fontWeight = if (activeTab == idx) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    cmsRole = MokCmsTextRole.MENU_LABEL
                                )
                            },
                            modifier = Modifier.testTag("user_data_hub_tab_$idx")
                        )
                    }
                }

                when (activeTab) {
                    0 -> DashboardTabContent(
                        timeframe = timeframe,
                        onTimeframeChange = { timeframe = it },
                        dashboard = dashboard,
                        isLoading = dashboardLoading,
                        error = dashboardError,
                        onSelectSection = { key ->
                            selectedSectionKey = key
                            activeTab = 2
                            loadSection(key, "", 1)
                        },
                        onOpenUsersWithSection = { key ->
                            val next = usersQuery.copy(sectionKey = key, page = 1)
                            usersQuery = next
                            activeTab = 1
                            loadUsers(next)
                        }
                    )
                    1 -> UsersTabContent(
                        query = usersQuery,
                        page = usersPage,
                        isLoading = usersLoading,
                        error = usersError,
                        isExporting = isExporting,
                        onQueryChange = { usersQuery = it },
                        onApplyQuery = { loadUsers(it) },
                        onOpenDossier = { openDossier(it) },
                        onExportXlsx = { triggerXlsxExport("USERS") },
                        onExportPdf = { triggerPdfExport("USERS") }
                    )
                    2 -> SectionsTabContent(
                        modules = dashboard?.moduleBreakdown.orEmpty(),
                        selectedKey = selectedSectionKey,
                        selectedEnsemblePillar = selectedEnsemblePillar,
                        search = sectionSearch,
                        page = sectionPage,
                        isLoading = sectionLoading,
                        isExporting = isExporting,
                        onSelectKey = {
                            selectedSectionKey = it
                            if (it != "ENSEMBLE") selectedEnsemblePillar = "ALL"
                            loadSection(it, sectionSearch, 1, if (it == "ENSEMBLE") selectedEnsemblePillar else "ALL")
                        },
                        onSelectEnsemblePillar = { pillarId ->
                            selectedEnsemblePillar = pillarId
                            loadSection("ENSEMBLE", sectionSearch, 1, pillarId)
                        },
                        onSearchChange = { sectionSearch = it },
                        onSearchSubmit = { loadSection(selectedSectionKey, sectionSearch, 1) },
                        onPageChange = { loadSection(selectedSectionKey, sectionSearch, it) },
                        onOpenDossier = { if (it.isNotBlank()) openDossier(it) },
                        onExportXlsx = { triggerXlsxExport("SECTION", sectionKey = selectedSectionKey) },
                        onExportPdf = { triggerPdfExport("SECTION", sectionKey = selectedSectionKey) }
                    )
                    3 -> AuditTabContent(items = auditItems, isLoading = auditLoading)
                }
            }

            if (showDossier) {
                UserDataHubDossierDialog(
                    dossier = activeDossier,
                    isLoading = dossierLoading,
                    errorMessage = dossierError,
                    isExporting = isExporting,
                    onExportXlsx = { uid -> triggerXlsxExport("DOSSIER", userId = uid) },
                    onExportPdf = { uid -> triggerPdfExport("DOSSIER", userId = uid) },
                    onDismiss = { showDossier = false }
                )
            }
        }
    }
}

@Composable
private fun DashboardTabContent(
    timeframe: UserDataHubTimeframe,
    onTimeframeChange: (UserDataHubTimeframe) -> Unit,
    dashboard: UserDataHubDashboard?,
    isLoading: Boolean,
    error: String?,
    onSelectSection: (String) -> Unit,
    onOpenUsersWithSection: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(UserDataHubTimeframe.entries) { tf ->
                    FilterChip(
                        selected = timeframe == tf,
                        onClick = { onTimeframeChange(tf) },
                        label = { MokText(tf.labelFa, fontSize = 12.sp, cmsRole = MokCmsTextRole.BUTTON_LABEL) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = HubDeepNavy,
                            selectedContainerColor = HubNavyElevated,
                            selectedLabelColor = HubWhite,
                            labelColor = HubMutedText
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = timeframe == tf,
                            borderColor = HubBorderNavy,
                            selectedBorderColor = HubWhite.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        if (isLoading && dashboard == null) {
            item { Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = HubWhite) } }
            return@LazyColumn
        }
        if (!error.isNullOrBlank() && dashboard == null) {
            item { MokText(error, color = HubErrorCoral, fontSize = 13.sp) }
            return@LazyColumn
        }

        dashboard?.let { d ->
            val k = d.kpis
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiTile("کل کاربران", k.totalUsers, Modifier.weight(1f)) { onOpenUsersWithSection("ALL") }
                        KpiTile("کاربران فعال", k.activeUsers, Modifier.weight(1f)) { onOpenUsersWithSection("ALL") }
                        KpiTile("درخواست بررسی‌نشده", k.newUnreviewedRequests, Modifier.weight(1f), highlight = k.newUnreviewedRequests > 0) { onSelectSection("ON_BA_MAN") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiTile("کاربر جدید بازه", k.newUsersInRange, Modifier.weight(1f)) { onOpenUsersWithSection("ALL") }
                        KpiTile("اشتراک فعال", k.activeSubscriptions, Modifier.weight(1f)) { onOpenUsersWithSection("SUBSCRIPTIONS") }
                        KpiTile("اشتراک منقضی", k.expiredSubscriptions, Modifier.weight(1f)) { onOpenUsersWithSection("SUBSCRIPTIONS") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiTile("اون با من", k.onBaManRequests, Modifier.weight(1f)) { onSelectSection("ON_BA_MAN") }
                        KpiTile("اعضای تشکل‌ها", k.orgMembers, Modifier.weight(1f)) { onSelectSection("ORGANIZATIONS") }
                        KpiTile("مشارکت رویدادها", k.eventParticipations, Modifier.weight(1f)) { onSelectSection("EVENTS") }
                    }
                }
            }

            if (d.growthTrend.isNotEmpty()) {
                item { GrowthTrendChart(d.growthTrend) }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Analytics, contentDescription = null, tint = HubWhite, modifier = Modifier.size(18.dp))
                    MokText("دسته‌بندی مستقل ۱۲ بخش MOK", color = HubWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp, cmsRole = MokCmsTextRole.TITLE)
                }
            }

            items(d.moduleBreakdown, key = { it.key }) { mod ->
                ModuleCategoryCard(mod = mod, onClick = { onSelectSection(mod.key) })
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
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
            .height(74.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (highlight) HubNavyElevated else HubNavySurface,
        shadowElevation = if (highlight) 4.dp else 2.dp,
        border = BorderStroke(1.dp, if (highlight) HubWhite.copy(alpha = 0.65f) else HubBorderNavy)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            MokText(value.toString(), color = HubWhite, fontWeight = FontWeight.Bold, fontSize = 18.sp, cmsEditable = false)
            MokText(label, color = if (highlight) HubSoftWhite else HubMutedText, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun GrowthTrendChart(points: List<UserDataHubGrowthPoint>) {
    val maxVal = (points.maxOfOrNull { maxOf(it.newUsers, it.newRequests) } ?: 1).coerceAtLeast(1)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = HubNavySurface,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, HubBorderNavy)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MokText("روند رشد کاربران (سفید) و درخواست‌ها (آبی)", color = HubWhite, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, cmsRole = MokCmsTextRole.TITLE)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                val groupWidth = size.width / points.size.coerceAtLeast(1)
                val barW = (groupWidth * 0.28f).coerceAtLeast(6f)
                points.forEachIndexed { i, pt ->
                    val cx = i * groupWidth + groupWidth / 2f
                    val uH = (pt.newUsers.toFloat() / maxVal) * (size.height - 8f)
                    val rH = (pt.newRequests.toFloat() / maxVal) * (size.height - 8f)
                    drawRoundRect(
                        color = HubWhite,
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
                    MokText(pt.label, color = HubMutedText, fontSize = 9.5.sp, cmsEditable = false)
                }
            }
        }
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
        shape = RoundedCornerShape(14.dp),
        color = HubNavySurface,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, if (mod.unreadCount > 0) HubWhite.copy(alpha = 0.5f) else HubBorderNavy)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MokText(mod.titleFa, color = HubWhite, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, cmsRole = MokCmsTextRole.TITLE)
                if (mod.subtitleFa.isNotBlank()) {
                    MokText(mod.subtitleFa, color = HubMutedText, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, cmsRole = MokCmsTextRole.SUBTITLE)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                    MokText(mod.usersCount.toString(), color = HubSoftWhite, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, cmsEditable = false)
                    MokText("کاربر", color = HubMutedText, fontSize = 11.sp)
                }
                if (mod.unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(HubBadgeRed)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        MokText(mod.unreadCount.toString(), color = HubWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold, cmsEditable = false)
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
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query.search,
                onValueChange = { onQueryChange(query.copy(search = it)) },
                placeholder = {
                    MokText(
                        "جستجو با نام، موبایل یا شناسه کاربر...",
                        fontSize = 12.sp,
                        color = HubMutedText,
                        cmsRole = MokCmsTextRole.PLACEHOLDER
                    )
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = HubWhite,
                    unfocusedBorderColor = HubBorderNavy,
                    focusedContainerColor = HubDeepNavy,
                    unfocusedContainerColor = HubDeepNavy,
                    focusedTextColor = HubWhite,
                    unfocusedTextColor = HubSoftWhite,
                    cursorColor = HubWhite
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("hub_users_search_input")
            )
            Button(
                onClick = { onApplyQuery(query.copy(page = 1)) },
                colors = ButtonDefaults.buttonColors(containerColor = HubWhite, contentColor = HubObsidianBlack),
                modifier = Modifier.height(52.dp).testTag("hub_users_search_btn")
            ) {
                Icon(Icons.Default.Search, contentDescription = "جستجو")
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val sectionChips = listOf("ALL" to "همه بخش‌ها", "ON_BA_MAN" to "اون با من", "ORGANIZATIONS" to "تشکل‌ها", "CLUBS" to "باشگاه‌ها", "GOLDEN_ANGELS" to "فرشتگان طلایی", "EVENTS" to "رویدادها")
            items(sectionChips) { (key, label) ->
                FilterChip(
                    selected = query.sectionKey == key,
                    onClick = {
                        val next = query.copy(sectionKey = key, page = 1)
                        onQueryChange(next)
                        onApplyQuery(next)
                    },
                    label = { MokText(label, fontSize = 11.5.sp, cmsRole = MokCmsTextRole.BUTTON_LABEL) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = HubDeepNavy,
                        selectedContainerColor = HubNavyElevated,
                        selectedLabelColor = HubWhite,
                        labelColor = HubMutedText
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = query.sectionKey == key,
                        borderColor = HubBorderNavy,
                        selectedBorderColor = HubWhite.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.height(48.dp)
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
                    label = { MokText(label, fontSize = 11.5.sp, cmsRole = MokCmsTextRole.BUTTON_LABEL) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = HubDeepNavy,
                        selectedContainerColor = Color(0xFF2E7D32).copy(alpha = 0.35f),
                        selectedLabelColor = Color(0xFFA5D6A7),
                        labelColor = HubMutedText
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = HubBorderNavy,
                        selectedBorderColor = Color(0xFFA5D6A7).copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.height(48.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        ExportBar(
            totalCount = page?.total ?: 0,
            isExporting = isExporting,
            onExportXlsx = onExportXlsx,
            onExportPdf = onExportPdf
        )

        Spacer(Modifier.height(6.dp))

        when {
            isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = HubWhite) }
            !error.isNullOrBlank() -> MokText(error, color = HubErrorCoral, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
            page == null || page.items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                MokText("کاربری با این فیلترها یافت نشد.", color = HubMutedText, fontSize = 13.sp)
            }
            else -> {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
        shape = RoundedCornerShape(14.dp),
        color = HubNavySurface,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, HubBorderNavy)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                MokText(row.displayName, color = HubWhite, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, cmsEditable = false)
                MokText(userDataHubStatusLabelFa(row.accountStatus), color = if (row.accountStatus == "ACTIVE") HubStatusGreen else HubMutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold, cmsEditable = false)
            }
            MokText("${row.phone.ifBlank { "بدون شماره" }} • ${row.city.ifBlank { "بدون شهر" }} • ${row.roleLabel}", color = HubMutedText, fontSize = 11.5.sp, cmsEditable = false)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MokText("اشتراک:", color = HubMutedText, fontSize = 11.sp)
                    MokText(userDataHubStatusLabelFa(row.subscriptionStatus), color = HubSoftWhite, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, cmsEditable = false)
                }
                MokText("اون‌بامن: ${row.onBaManRequestsCount} • رویداد: ${row.eventsCount} • تیکت باز: ${row.openTicketsCount}", color = HubMutedText, fontSize = 11.sp, cmsEditable = false)
            }
        }
    }
}

@Composable
private fun SectionsTabContent(
    modules: List<UserDataHubModuleBreakdown>,
    selectedKey: String,
    selectedEnsemblePillar: String,
    search: String,
    page: UserDataHubSectionPage?,
    isLoading: Boolean,
    isExporting: Boolean,
    onSelectKey: (String) -> Unit,
    onSelectEnsemblePillar: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onPageChange: (Int) -> Unit,
    onOpenDossier: (String) -> Unit,
    onExportXlsx: () -> Unit,
    onExportPdf: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)) {
        if (modules.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(modules, key = { it.key }) { mod ->
                    FilterChip(
                        selected = selectedKey == mod.key,
                        onClick = { onSelectKey(mod.key) },
                        label = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                MokText(mod.titleFa, fontSize = 11.5.sp, cmsRole = MokCmsTextRole.BUTTON_LABEL)
                                if (mod.unreadCount > 0) {
                                    MokText("(${mod.unreadCount})", fontSize = 11.sp, cmsEditable = false)
                                }
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = HubDeepNavy,
                            selectedContainerColor = HubNavyElevated,
                            selectedLabelColor = HubWhite,
                            labelColor = HubMutedText
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedKey == mod.key,
                            borderColor = HubBorderNavy,
                            selectedBorderColor = HubWhite.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = search,
                onValueChange = onSearchChange,
                placeholder = {
                    MokText("جستجو در این بخش...", fontSize = 12.sp, color = HubMutedText, cmsRole = MokCmsTextRole.PLACEHOLDER)
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = HubWhite,
                    unfocusedBorderColor = HubBorderNavy,
                    focusedContainerColor = HubDeepNavy,
                    unfocusedContainerColor = HubDeepNavy,
                    focusedTextColor = HubWhite,
                    unfocusedTextColor = HubSoftWhite,
                    cursorColor = HubWhite
                ),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onSearchSubmit,
                colors = ButtonDefaults.buttonColors(containerColor = HubWhite, contentColor = HubObsidianBlack),
                modifier = Modifier.height(52.dp)
            ) { Icon(Icons.Default.Search, contentDescription = "جستجو") }
        }

        Spacer(Modifier.height(6.dp))
        ExportBar(totalCount = page?.total ?: 0, isExporting = isExporting, onExportXlsx = onExportXlsx, onExportPdf = onExportPdf)
        Spacer(Modifier.height(6.dp))

        when {
            selectedKey == "ENSEMBLE" -> UserDataHubEnsembleContent(
                page = page?.takeIf { it.sectionKey == "ENSEMBLE" },
                selectedPillarFilter = selectedEnsemblePillar,
                isLoading = isLoading,
                onSelectPillarFilter = onSelectEnsemblePillar,
                onOpenDossier = onOpenDossier,
                onPageChange = onPageChange,
                modifier = Modifier.weight(1f)
            )
            isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = HubWhite) }
            page == null || page.items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                MokText("رکوردی در این بخش ثبت نشده است.", color = HubMutedText, fontSize = 13.sp)
            }
            else -> {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(page.items, key = { "${it.kind}_${it.id}" }) { item ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = item.userId.isNotBlank()) { onOpenDossier(item.userId) },
                            shape = RoundedCornerShape(12.dp),
                            color = HubNavySurface,
                            shadowElevation = 2.dp,
                            border = BorderStroke(1.dp, HubBorderNavy)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    MokText(item.title, color = HubWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, cmsEditable = false)
                                    MokText(userDataHubStatusLabelFa(item.status), color = HubSoftWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold, cmsEditable = false)
                                }
                                MokText("${item.userName.ifBlank { "—" }} • ${item.phone.ifBlank { "—" }} • ${item.city.ifBlank { "—" }}", color = HubMutedText, fontSize = 11.sp, cmsEditable = false)
                                if (item.subtitle.isNotBlank()) {
                                    MokText(item.subtitle, color = HubMutedText, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, cmsEditable = false)
                                }
                            }
                        }
                    }
                    if (page.totalPages > 1) {
                        item { PaginationRow(currentPage = page.page, totalPages = page.totalPages, onPage = onPageChange) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditTabContent(items: List<UserDataHubAuditItem>, isLoading: Boolean) {
    when {
        isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = HubWhite) }
        items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            MokText("هنوز گزارشی ثبت نشده است.", color = HubMutedText, fontSize = 13.sp)
        }
        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items, key = { it.id }) { log ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = HubNavySurface,
                        shadowElevation = 2.dp,
                        border = BorderStroke(1.dp, HubBorderNavy),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.History, contentDescription = null, tint = HubWhite, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                MokText(userDataHubActionLabelFa(log.action), color = HubWhite, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, cmsEditable = false)
                                if (log.summary.isNotBlank()) MokText(log.summary, color = HubMutedText, fontSize = 11.5.sp, cmsEditable = false)
                                val dt = log.createdAtIso.takeIf { it.isNotBlank() }?.let { JalaliCalendar.formatIsoDateTimeJalali(it, it.take(16)) } ?: ""
                                MokText("${log.actorName.ifBlank { log.actorRole }} • $dt", color = HubMutedText, fontSize = 10.5.sp, cmsEditable = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportBar(
    totalCount: Int,
    isExporting: Boolean,
    onExportXlsx: () -> Unit,
    onExportPdf: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            MokText(totalCount.toString(), color = HubSoftWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, cmsEditable = false)
            MokText("رکورد", color = HubMutedText, fontSize = 12.sp)
        }
        Button(
            onClick = onExportXlsx,
            enabled = !isExporting,
            colors = ButtonDefaults.buttonColors(containerColor = HubWhite, contentColor = HubObsidianBlack),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.height(48.dp).testTag("hub_export_xlsx_btn")
        ) {
            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            MokText("اکسل", fontWeight = FontWeight.Bold, fontSize = 12.sp, cmsRole = MokCmsTextRole.BUTTON_LABEL)
        }
        OutlinedButton(
            onClick = onExportPdf,
            enabled = !isExporting,
            border = BorderStroke(1.dp, HubWhite.copy(alpha = 0.5f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = HubWhite),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.height(48.dp).testTag("hub_export_pdf_btn")
        ) {
            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            MokText("PDF", fontWeight = FontWeight.Bold, fontSize = 12.sp, cmsRole = MokCmsTextRole.BUTTON_LABEL)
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
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = { onPage((currentPage - 1).coerceAtLeast(1)) },
            enabled = currentPage > 1,
            border = BorderStroke(1.dp, HubBorderNavy),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = HubWhite),
            modifier = Modifier.height(48.dp)
        ) { MokText("صفحه قبل", color = if (currentPage > 1) HubWhite else HubMutedText, fontSize = 12.sp, cmsRole = MokCmsTextRole.BUTTON_LABEL) }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            MokText("صفحه", color = HubMutedText, fontSize = 12.sp)
            MokText(currentPage.toString(), color = HubWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold, cmsEditable = false)
            MokText("از", color = HubMutedText, fontSize = 12.sp)
            MokText(totalPages.toString(), color = HubMutedText, fontSize = 12.sp, cmsEditable = false)
        }
        OutlinedButton(
            onClick = { onPage((currentPage + 1).coerceAtMost(totalPages)) },
            enabled = currentPage < totalPages,
            border = BorderStroke(1.dp, HubBorderNavy),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = HubWhite),
            modifier = Modifier.height(48.dp)
        ) { MokText("صفحه بعد", color = if (currentPage < totalPages) HubWhite else HubMutedText, fontSize = 12.sp, cmsRole = MokCmsTextRole.BUTTON_LABEL) }
    }
}
