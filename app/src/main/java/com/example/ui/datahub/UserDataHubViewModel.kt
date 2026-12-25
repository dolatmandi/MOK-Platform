package com.example.ui.datahub

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.UserDataHubApiClient
import com.example.data.model.BandCatalog
import com.example.data.model.UserDataHubAuditItem
import com.example.data.model.UserDataHubDashboard
import com.example.data.model.UserDataHubDossier
import com.example.data.model.UserDataHubEnsembleAgeCounts
import com.example.data.model.UserDataHubEnsembleCategorySummary
import com.example.data.model.UserDataHubEnsemblePillarSummary
import com.example.data.model.UserDataHubEnsembleStats
import com.example.data.model.UserDataHubEnsembleSubCategorySummary
import com.example.data.model.UserDataHubSectionItem
import com.example.data.model.UserDataHubSectionPage
import com.example.data.model.UserDataHubTimeframe
import com.example.data.model.UserDataHubUsersPage
import com.example.data.model.UserDataHubUsersQuery
import com.example.util.JalaliCalendar
import com.example.util.UserDataHubExporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

internal data class UserDataHubEnsemblePrecomputed(
    val stats: UserDataHubEnsembleStats = UserDataHubEnsembleStats(),
    val itemsByPillar: Map<String, List<UserDataHubSectionItem>> = emptyMap(),
    val itemsByPillarCategory: Map<String, List<UserDataHubSectionItem>> = emptyMap(),
    val itemsByPillarCategorySub: Map<String, List<UserDataHubSectionItem>> = emptyMap(),
    val directItemsByPillarCategory: Map<String, List<UserDataHubSectionItem>> = emptyMap(),
    val unassignedItems: List<UserDataHubSectionItem> = emptyList()
)

internal data class UserDataHubUiEvent(
    val toastMessage: String? = null,
    val shareIntent: Intent? = null
)

internal data class UserDataHubUiState(
    val activeDestination: HubDestination = HubDestination.DASHBOARD,
    val timeframe: UserDataHubTimeframe = UserDataHubTimeframe.DAYS_30,
    val dashboard: UserDataHubDashboard? = null,
    val dashboardLoading: Boolean = false,
    val dashboardError: String? = null,
    val dashboardLastFetchMs: Long = 0L,
    val usersQuery: UserDataHubUsersQuery = UserDataHubUsersQuery(),
    val usersPage: UserDataHubUsersPage? = null,
    val usersLoading: Boolean = false,
    val usersError: String? = null,
    val usersLastFetchMs: Long = 0L,
    val expandedSectionKey: String? = null,
    val selectedEnsemblePillar: String = "ALL",
    val sectionSearches: Map<String, String> = emptyMap(),
    val sectionPages: Map<String, UserDataHubSectionPage> = emptyMap(),
    val sectionLoadingMap: Map<String, Boolean> = emptyMap(),
    val sectionLastFetchMap: Map<String, Long> = emptyMap(),
    val ensemblePrecomputed: UserDataHubEnsemblePrecomputed? = null,
    val auditItems: List<UserDataHubAuditItem> = emptyList(),
    val formattedAuditDates: Map<String, String> = emptyMap(),
    val auditLoading: Boolean = false,
    val auditLastFetchMs: Long = 0L,
    val showDossier: Boolean = false,
    val dossierLoading: Boolean = false,
    val dossierError: String? = null,
    val activeDossier: UserDataHubDossier? = null,
    val dossierCreatedAtFormatted: String = "—",
    val dossierLastActiveFormatted: String = "—",
    val isExporting: Boolean = false
)

internal class UserDataHubViewModel : ViewModel() {

    private val _state = MutableStateFlow(UserDataHubUiState())
    val state: StateFlow<UserDataHubUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<UserDataHubUiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UserDataHubUiEvent> = _events.asSharedFlow()

    private var authToken: String = ""
    private var initializedForToken: String = ""

    private var dashboardJob: Job? = null
    private var usersJob: Job? = null
    private val sectionJobs = mutableMapOf<String, Job>()
    private var auditJob: Job? = null
    private var dossierJob: Job? = null
    private var exportJob: Job? = null

    private val dashboardGen = AtomicLong(0L)
    private val usersGen = AtomicLong(0L)
    private val sectionGens = mutableMapOf<String, Long>()
    private val auditGen = AtomicLong(0L)
    private val dossierGen = AtomicLong(0L)
    private val exportInFlight = AtomicBoolean(false)

    fun ensureInitialized(token: String) {
        if (token.isBlank()) return
        if (initializedForToken == token) return
        initializedForToken = token
        authToken = token
        loadDashboard(silent = false)
    }

    fun selectDestination(dest: HubDestination) {
        val current = _state.value
        if (current.activeDestination == dest) return
        _state.update { it.copy(activeDestination = dest) }
        val now = System.currentTimeMillis()
        when (dest) {
            HubDestination.DASHBOARD -> {
                if (current.dashboard == null || now - current.dashboardLastFetchMs >= AUTO_REFRESH_STALE_MS) {
                    loadDashboard(silent = current.dashboard != null)
                }
            }
            HubDestination.USERS -> {
                if (current.usersPage == null || now - current.usersLastFetchMs >= AUTO_REFRESH_STALE_MS) {
                    loadUsers(current.usersQuery, silent = current.usersPage != null)
                }
            }
            HubDestination.SECTIONS -> {
                if (current.dashboard == null) loadDashboard(silent = true)
                current.expandedSectionKey?.let { openKey ->
                    if (current.sectionPages[openKey] == null) loadSection(openKey)
                }
            }
            HubDestination.REPORT -> {
                if (current.auditItems.isEmpty() || now - current.auditLastFetchMs >= AUTO_REFRESH_STALE_MS) {
                    loadAudit(silent = current.auditItems.isNotEmpty())
                }
            }
        }
    }

    fun selectTimeframe(tf: UserDataHubTimeframe) {
        val current = _state.value
        if (current.timeframe == tf) return
        _state.update { it.copy(timeframe = tf) }
        loadDashboard(silent = current.dashboard != null)
    }

    fun openSectionFromDashboard(sectionKey: String) {
        _state.update {
            it.copy(
                expandedSectionKey = sectionKey,
                activeDestination = HubDestination.SECTIONS
            )
        }
        loadSection(sectionKey)
    }

    fun openUsersWithSection(sectionKey: String) {
        val next = _state.value.usersQuery.copy(sectionKey = sectionKey, page = 1)
        _state.update {
            it.copy(
                usersQuery = next,
                activeDestination = HubDestination.USERS
            )
        }
        loadUsers(next)
    }

    fun updateUsersQuery(query: UserDataHubUsersQuery) {
        _state.update { it.copy(usersQuery = query) }
    }

    fun toggleSection(key: String) {
        val current = _state.value
        if (current.expandedSectionKey == key) {
            _state.update { it.copy(expandedSectionKey = null) }
        } else {
            _state.update { it.copy(expandedSectionKey = key) }
            if (current.sectionPages[key] == null) {
                loadSection(key)
            }
        }
    }

    fun selectEnsemblePillar(pillarId: String) {
        _state.update { it.copy(selectedEnsemblePillar = pillarId) }
        loadSection(
            key = "ENSEMBLE",
            q = _state.value.sectionSearches["ENSEMBLE"].orEmpty(),
            p = 1,
            pillarId = pillarId
        )
    }

    fun updateSectionSearch(key: String, value: String) {
        _state.update { st ->
            st.copy(sectionSearches = st.sectionSearches + (key to value))
        }
    }

    fun dismissDossier() {
        dossierJob?.cancel()
        dossierGen.incrementAndGet()
        _state.update {
            it.copy(
                showDossier = false,
                dossierLoading = false
            )
        }
    }

    fun loadDashboard(silent: Boolean = false) {
        val token = authToken.ifBlank { return }
        val timeframeKey = _state.value.timeframe.key
        val reqId = dashboardGen.incrementAndGet()
        dashboardJob?.cancel()
        dashboardJob = viewModelScope.launch {
            _state.update { st ->
                st.copy(
                    dashboardLoading = if (!silent || st.dashboard == null) true else st.dashboardLoading,
                    dashboardError = if (!silent) null else st.dashboardError
                )
            }
            try {
                val res = UserDataHubApiClient.fetchDashboard(token, timeframeKey)
                if (dashboardGen.get() != reqId) return@launch
                res.onSuccess { data ->
                    _state.update {
                        it.copy(
                            dashboard = data,
                            dashboardError = null,
                            dashboardLastFetchMs = System.currentTimeMillis(),
                            dashboardLoading = false
                        )
                    }
                }.onFailure { err ->
                    _state.update { st ->
                        st.copy(
                            dashboardError = if (!silent || st.dashboard == null) {
                                err.message ?: "خطا در بارگذاری داشبورد"
                            } else st.dashboardError,
                            dashboardLoading = false
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            }
        }
    }

    fun loadUsers(query: UserDataHubUsersQuery = _state.value.usersQuery, silent: Boolean = false) {
        val token = authToken.ifBlank { return }
        val reqId = usersGen.incrementAndGet()
        usersJob?.cancel()
        usersJob = viewModelScope.launch {
            _state.update { st ->
                st.copy(
                    usersLoading = if (!silent || st.usersPage == null) true else st.usersLoading,
                    usersError = if (!silent) null else st.usersError
                )
            }
            try {
                val res = UserDataHubApiClient.fetchUsers(token, query)
                if (usersGen.get() != reqId) return@launch
                res.onSuccess { page ->
                    _state.update {
                        it.copy(
                            usersPage = page,
                            usersError = null,
                            usersLastFetchMs = System.currentTimeMillis(),
                            usersLoading = false
                        )
                    }
                }.onFailure { err ->
                    _state.update { st ->
                        st.copy(
                            usersError = if (!silent || st.usersPage == null) {
                                err.message ?: "خطا در بارگذاری کاربران"
                            } else st.usersError,
                            usersLoading = false
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            }
        }
    }

    fun loadSection(
        key: String,
        q: String = _state.value.sectionSearches[key].orEmpty(),
        p: Int = 1,
        pillarId: String = if (key == "ENSEMBLE") _state.value.selectedEnsemblePillar else "ALL",
        silent: Boolean = false
    ) {
        val token = authToken.ifBlank { return }
        val reqId = (sectionGens[key] ?: 0L) + 1L
        sectionGens[key] = reqId
        sectionJobs[key]?.cancel()
        sectionJobs[key] = viewModelScope.launch {
            _state.update { st ->
                val showSpinner = !silent || st.sectionPages[key] == null
                st.copy(
                    sectionLoadingMap = if (showSpinner) st.sectionLoadingMap + (key to true) else st.sectionLoadingMap
                )
            }
            try {
                val effectivePageSize = if (key == "ENSEMBLE") 200 else 30
                val res = UserDataHubApiClient.fetchSection(
                    token = token,
                    sectionKey = key,
                    search = q,
                    page = p,
                    pageSize = effectivePageSize,
                    pillarId = pillarId
                )
                if (sectionGens[key] != reqId) return@launch
                res.onSuccess { page ->
                    val precomputed = if (key == "ENSEMBLE") {
                        withContext(Dispatchers.Default) {
                            computeEnsemblePrecomputed(page)
                        }
                    } else null
                    if (sectionGens[key] != reqId) return@launch
                    val now = System.currentTimeMillis()
                    _state.update { st ->
                        st.copy(
                            sectionPages = st.sectionPages + (key to page),
                            sectionLastFetchMap = st.sectionLastFetchMap + (key to now),
                            sectionLoadingMap = st.sectionLoadingMap + (key to false),
                            ensemblePrecomputed = if (key == "ENSEMBLE") precomputed else st.ensemblePrecomputed
                        )
                    }
                }.onFailure { err ->
                    _state.update { st ->
                        st.copy(sectionLoadingMap = st.sectionLoadingMap + (key to false))
                    }
                    if (!silent) {
                        _events.tryEmit(UserDataHubUiEvent(toastMessage = err.message ?: "خطا در دریافت بخش"))
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            }
        }
    }

    fun loadAudit(silent: Boolean = false) {
        val token = authToken.ifBlank { return }
        val reqId = auditGen.incrementAndGet()
        auditJob?.cancel()
        auditJob = viewModelScope.launch {
            _state.update { st ->
                st.copy(auditLoading = if (!silent || st.auditItems.isEmpty()) true else st.auditLoading)
            }
            try {
                val res = UserDataHubApiClient.fetchAuditLogs(token)
                if (auditGen.get() != reqId) return@launch
                res.onSuccess { items ->
                    val formattedDates = withContext(Dispatchers.Default) {
                        buildMap(items.size) {
                            items.forEach { log ->
                                put(
                                    log.id,
                                    log.createdAtIso.takeIf { it.isNotBlank() }?.let {
                                        JalaliCalendar.formatIsoDateTimeJalali(it, it.take(16))
                                    }.orEmpty()
                                )
                            }
                        }
                    }
                    if (auditGen.get() != reqId) return@launch
                    _state.update {
                        it.copy(
                            auditItems = items,
                            formattedAuditDates = formattedDates,
                            auditLastFetchMs = System.currentTimeMillis(),
                            auditLoading = false
                        )
                    }
                }.onFailure { err ->
                    _state.update { it.copy(auditLoading = false) }
                    if (!silent) {
                        _events.tryEmit(UserDataHubUiEvent(toastMessage = err.message ?: "خطا در دریافت گزارش"))
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            }
        }
    }

    fun refreshActiveIfStale(maxAgeMs: Long = AUTO_REFRESH_STALE_MS, silent: Boolean = true) {
        val st = _state.value
        if (st.isExporting || st.showDossier || authToken.isBlank()) return
        val now = System.currentTimeMillis()
        when (st.activeDestination) {
            HubDestination.DASHBOARD -> {
                if (!st.dashboardLoading && now - st.dashboardLastFetchMs >= maxAgeMs) {
                    loadDashboard(silent = silent)
                }
            }
            HubDestination.USERS -> {
                if (!st.usersLoading && now - st.usersLastFetchMs >= maxAgeMs) {
                    loadUsers(st.usersQuery, silent = silent)
                }
            }
            HubDestination.SECTIONS -> {
                val openKey = st.expandedSectionKey
                if (!st.dashboardLoading && now - st.dashboardLastFetchMs >= maxAgeMs) {
                    loadDashboard(silent = true)
                }
                if (openKey != null &&
                    st.sectionLoadingMap[openKey] != true &&
                    now - (st.sectionLastFetchMap[openKey] ?: 0L) >= maxAgeMs
                ) {
                    loadSection(key = openKey, silent = silent)
                }
            }
            HubDestination.REPORT -> {
                if (!st.auditLoading && now - st.auditLastFetchMs >= maxAgeMs) {
                    loadAudit(silent = silent)
                }
            }
        }
    }

    fun openDossier(userId: String) {
        val token = authToken.ifBlank { return }
        if (userId.isBlank()) return
        val reqId = dossierGen.incrementAndGet()
        dossierJob?.cancel()
        _state.update {
            it.copy(
                showDossier = true,
                dossierLoading = true,
                dossierError = null,
                activeDossier = null,
                dossierCreatedAtFormatted = "—",
                dossierLastActiveFormatted = "—"
            )
        }
        dossierJob = viewModelScope.launch {
            try {
                val res = UserDataHubApiClient.fetchDossier(token, userId)
                if (dossierGen.get() != reqId) return@launch
                res.onSuccess { dossier ->
                    val (createdFmt, lastActiveFmt) = withContext(Dispatchers.Default) {
                        val created = dossier.summary.createdAt.takeIf { it.isNotBlank() }?.let {
                            JalaliCalendar.formatIsoDateTimeJalali(it, it.take(10))
                        } ?: "—"
                        val active = dossier.summary.lastActiveAt.takeIf { it.isNotBlank() }?.let {
                            JalaliCalendar.formatIsoDateTimeJalali(it, it.take(10))
                        } ?: "—"
                        created to active
                    }
                    if (dossierGen.get() != reqId) return@launch
                    _state.update {
                        it.copy(
                            activeDossier = dossier,
                            dossierCreatedAtFormatted = createdFmt,
                            dossierLastActiveFormatted = lastActiveFmt,
                            dossierLoading = false
                        )
                    }
                }.onFailure { err ->
                    _state.update {
                        it.copy(
                            dossierError = err.message ?: "خطا در دریافت پرونده کاربر",
                            dossierLoading = false
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            }
        }
    }

    fun triggerXlsxExport(
        appContext: Context,
        scopeKey: String,
        sectionKey: String = "",
        userId: String = ""
    ) {
        val token = authToken.ifBlank { return }
        if (!exportInFlight.compareAndSet(false, true)) return
        val st = _state.value
        val ctx = appContext.applicationContext
        _state.update { it.copy(isExporting = true) }
        exportJob = viewModelScope.launch {
            try {
                val binaryRes = UserDataHubApiClient.exportXlsx(
                    token = token,
                    scope = scopeKey,
                    sectionKey = sectionKey,
                    userId = userId,
                    query = st.usersQuery,
                    sectionSearch = st.sectionSearches[sectionKey].orEmpty(),
                    sectionPillarId = if (sectionKey == "ENSEMBLE") st.selectedEnsemblePillar else "ALL"
                )
                binaryRes.onSuccess { binary ->
                    val intentRes = withContext(Dispatchers.IO) {
                        UserDataHubExporter.shareXlsxIntent(ctx, binary)
                    }
                    intentRes
                        .onSuccess { _events.tryEmit(UserDataHubUiEvent(shareIntent = it)) }
                        .onFailure { _events.tryEmit(UserDataHubUiEvent(toastMessage = "خطا در ایجاد فایل اکسل")) }
                }.onFailure { err ->
                    _events.tryEmit(UserDataHubUiEvent(toastMessage = err.message ?: "خطا در خروجی اکسل"))
                }
            } catch (ce: CancellationException) {
                throw ce
            } finally {
                exportInFlight.set(false)
                _state.update { it.copy(isExporting = false) }
            }
        }
    }

    fun triggerPdfExport(
        appContext: Context,
        scopeKey: String,
        sectionKey: String = "",
        userId: String = ""
    ) {
        val token = authToken.ifBlank { return }
        if (!exportInFlight.compareAndSet(false, true)) return
        val st = _state.value
        val ctx = appContext.applicationContext
        _state.update { it.copy(isExporting = true) }
        exportJob = viewModelScope.launch {
            try {
                val dataRes = UserDataHubApiClient.fetchPdfData(
                    token = token,
                    scope = scopeKey,
                    sectionKey = sectionKey,
                    userId = userId,
                    query = st.usersQuery,
                    sectionSearch = st.sectionSearches[sectionKey].orEmpty(),
                    sectionPillarId = if (sectionKey == "ENSEMBLE") st.selectedEnsemblePillar else "ALL"
                )
                dataRes.onSuccess { ds ->
                    val intentRes = UserDataHubExporter.sharePdfIntentAsync(ctx, ds)
                    intentRes
                        .onSuccess { _events.tryEmit(UserDataHubUiEvent(shareIntent = it)) }
                        .onFailure { _events.tryEmit(UserDataHubUiEvent(toastMessage = "خطا در ساخت فایل PDF")) }
                }.onFailure { err ->
                    _events.tryEmit(UserDataHubUiEvent(toastMessage = err.message ?: "خطا در دریافت داده‌های PDF"))
                }
            } catch (ce: CancellationException) {
                throw ce
            } finally {
                exportInFlight.set(false)
                _state.update { it.copy(isExporting = false) }
            }
        }
    }

    override fun onCleared() {
        dashboardJob?.cancel()
        usersJob?.cancel()
        sectionJobs.values.forEach { it.cancel() }
        sectionJobs.clear()
        auditJob?.cancel()
        dossierJob?.cancel()
        exportJob?.cancel()
        exportInFlight.set(false)
        super.onCleared()
    }
}

internal fun computeEnsemblePrecomputed(page: UserDataHubSectionPage?): UserDataHubEnsemblePrecomputed {
    val allItems = page?.items.orEmpty()
    val byPillar = HashMap<String, MutableList<UserDataHubSectionItem>>()
    val byPillarCat = HashMap<String, MutableList<UserDataHubSectionItem>>()
    val byPillarCatSub = HashMap<String, MutableList<UserDataHubSectionItem>>()
    val directByPillarCat = HashMap<String, MutableList<UserDataHubSectionItem>>()
    val unassigned = ArrayList<UserDataHubSectionItem>()

    for (item in allItems) {
        val pKey = item.pillarId.trim().uppercase()
        if (pKey.isBlank()) {
            unassigned.add(item)
            continue
        }
        byPillar.getOrPut(pKey) { ArrayList() }.add(item)
        val cKey = item.categoryId.trim().uppercase()
        if (cKey.isNotBlank()) {
            val pcKey = "${pKey}_$cKey"
            byPillarCat.getOrPut(pcKey) { ArrayList() }.add(item)
            val sKey = item.subCategoryId.trim().uppercase()
            if (sKey.isNotBlank()) {
                byPillarCatSub.getOrPut("${pcKey}_$sKey") { ArrayList() }.add(item)
            } else {
                directByPillarCat.getOrPut(pcKey) { ArrayList() }.add(item)
            }
        }
    }

    val serverStats = page?.ensembleHierarchy?.takeIf { it.pillars.isNotEmpty() }
    val resolvedStats = serverStats ?: buildFallbackEnsembleStats(
        allItems = allItems,
        byPillar = byPillar,
        byPillarCat = byPillarCat,
        byPillarCatSub = byPillarCatSub,
        unassigned = unassigned
    )
    return UserDataHubEnsemblePrecomputed(
        stats = resolvedStats,
        itemsByPillar = byPillar,
        itemsByPillarCategory = byPillarCat,
        itemsByPillarCategorySub = byPillarCatSub,
        directItemsByPillarCategory = directByPillarCat,
        unassignedItems = unassigned
    )
}

private fun buildFallbackEnsembleStats(
    allItems: List<UserDataHubSectionItem>,
    byPillar: Map<String, List<UserDataHubSectionItem>>,
    byPillarCat: Map<String, List<UserDataHubSectionItem>>,
    byPillarCatSub: Map<String, List<UserDataHubSectionItem>>,
    unassigned: List<UserDataHubSectionItem>
): UserDataHubEnsembleStats {
    fun summarizeAge(list: List<UserDataHubSectionItem>): UserDataHubEnsembleAgeCounts {
        var child = 0
        var teen = 0
        var adult = 0
        for (it in list) {
            when (it.ageGroupKey.trim().uppercase()) {
                "CHILD" -> child++
                "TEEN" -> teen++
                "ADULT" -> adult++
            }
        }
        return UserDataHubEnsembleAgeCounts(child = child, teen = teen, adult = adult)
    }

    fun countStatusAndUsers(list: List<UserDataHubSectionItem>): Triple<Int, Int, Int> {
        var pending = 0
        var active = 0
        val users = HashSet<String>(list.size)
        for (it in list) {
            val s = it.status.trim().uppercase()
            if (s.isEmpty() || s == "NEW" || s == "PENDING" || s == "PENDING_REVIEW" ||
                s == "PENDING_APPROVAL" || s == "OPEN" || s == "REVIEWING" || s == "UNDER_REVIEW"
            ) pending++
            if (s == "ACTIVE" || s == "APPROVED") active++
            if (it.userId.isNotBlank()) users.add(it.userId)
        }
        return Triple(pending, active, users.size)
    }

    val pillars = BandCatalog.pillars.map { pNode ->
        val pKey = pNode.id.name.uppercase()
        val pItems = byPillar[pKey].orEmpty()
        val (pPending, pActive, pUsers) = countStatusAndUsers(pItems)
        val cats = pNode.categories.map { cNode ->
            val pcKey = "${pKey}_${cNode.id.uppercase()}"
            val cItems = byPillarCat[pcKey].orEmpty()
            val (cPending, cActive, cUsers) = countStatusAndUsers(cItems)
            val subs = cNode.subCategories.map { sNode ->
                val pcsKey = "${pcKey}_${sNode.id.uppercase()}"
                val sItems = byPillarCatSub[pcsKey].orEmpty()
                val (sPending, sActive, sUsers) = countStatusAndUsers(sItems)
                UserDataHubEnsembleSubCategorySummary(
                    id = sNode.id,
                    titleFa = sNode.title,
                    totalCount = sItems.size,
                    pendingCount = sPending,
                    activeCount = sActive,
                    uniqueUsersCount = sUsers,
                    ageCounts = summarizeAge(sItems)
                )
            }
            UserDataHubEnsembleCategorySummary(
                id = cNode.id,
                titleFa = cNode.title,
                totalCount = cItems.size,
                pendingCount = cPending,
                activeCount = cActive,
                uniqueUsersCount = cUsers,
                ageCounts = summarizeAge(cItems),
                subCategories = subs
            )
        }
        UserDataHubEnsemblePillarSummary(
            id = pNode.id.name,
            title = pNode.title,
            subtitleFa = pNode.subtitleFa,
            totalCount = pItems.size,
            pendingCount = pPending,
            activeCount = pActive,
            uniqueUsersCount = pUsers,
            categories = cats
        )
    }

    val (allPending, allActive, allUsers) = countStatusAndUsers(allItems)
    val (uPending, uActive, uUsers) = countStatusAndUsers(unassigned)
    return UserDataHubEnsembleStats(
        totalCount = allItems.size,
        pendingCount = allPending,
        activeCount = allActive,
        uniqueUsersCount = allUsers,
        unassignedCount = unassigned.size,
        unassignedPendingCount = uPending,
        unassignedActiveCount = uActive,
        unassignedUniqueUsersCount = uUsers,
        pillars = pillars
    )
}
