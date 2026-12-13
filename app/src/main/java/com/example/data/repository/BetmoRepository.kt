package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.auth.AdminAuthClient
import com.example.auth.BackendHttpException
import com.example.data.model.AccessCheckResult
import com.example.data.model.AngelsStatus
import com.example.data.model.AppUser
import com.example.data.model.Artist
import com.example.data.model.Campaign
import com.example.data.model.CampaignRequirementsCodec
import com.example.data.model.CategoryNode
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.EventCategory
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.ExternalLink
import com.example.data.model.LiaisonContact
import com.example.data.model.MediaItem
import com.example.data.model.MokAccessPolicy
import com.example.data.model.MusicEvent
import com.example.data.model.PortalAuthSession
import com.example.data.model.ProfilePhotoItem
import com.example.data.model.RequestStatusHistoryEntry
import com.example.data.model.SeedData
import com.example.data.model.SmartAccessEngine
import com.example.data.model.SmartMembershipCategory
import com.example.data.model.SmartMembershipSubmission
import com.example.data.model.Store
import com.example.data.model.StudentOnboardingData
import com.example.data.model.UserPosition
import com.example.data.model.UserRequest
import com.example.data.model.UserRequestStatus
import com.example.data.model.UserRole
import com.example.data.model.Venue
import com.example.data.model.Workshop
import com.example.data.model.distinctByNormalizedId
import com.example.data.supabase.SupabaseAuthClient
import com.example.data.supabase.SupabaseConfig
import com.example.data.supabase.SupabaseMappers
import com.example.data.supabase.SupabaseRealtimeEvent
import com.example.data.supabase.SupabaseRestClient
import com.example.util.IdentityValidators
import com.example.util.JalaliCalendar
import com.example.util.PosterMediaValidator
import com.example.util.ProcessedProfileImage
import com.example.util.ServerClock
import com.example.util.UrlUtils
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder

data class BackendSyncResult(
    val synced: Boolean,
    val fromCacheFallback: Boolean,
    val lastSyncedEpochMs: Long = 0L,
    val errorMessage: String? = null,
    val refreshedSession: PortalAuthSession? = null,
    val sessionInvalidated: Boolean = false
)

class BetmoRepository(
    private val db: FirebaseFirestore?,
    cacheDirectory: File? = null
) {
    constructor(context: Context) : this(
        db = resolveFirestoreOrNull(context),
        cacheDirectory = context.applicationContext.filesDir
    )

    private val offlineCacheStore: PortalOfflineCacheStore? =
        cacheDirectory?.let { PortalOfflineCacheStore.forDirectory(it) }

    val community: BtmoCommunityRepository = BtmoCommunityRepository(db)

    private val localCategories = MutableStateFlow(SeedData.allInitialCategories)
    private val localPages = MutableStateFlow<List<CmsPage>>(emptyList())
    private val localMedia = MutableStateFlow(SeedData.defaultMediaItems)
    private val localExternalLinks = MutableStateFlow<List<ExternalLink>>(emptyList())
    private val localEvents = MutableStateFlow(SeedData.defaultEvents)
    private val localEventCategories = MutableStateFlow(SeedData.defaultEventCategories)
    private val localWorkshops = MutableStateFlow(SeedData.defaultWorkshops)
    private val localArtists = MutableStateFlow<List<Artist>>(emptyList())
    private val localVenues = MutableStateFlow(SeedData.defaultVenues)
    private val localCampaigns = MutableStateFlow<List<Campaign>>(emptyList())
    private val localStores = MutableStateFlow<List<Store>>(emptyList())
    private val localContactSettings = MutableStateFlow(SeedData.defaultContactSettings)
    private val localRequests = MutableStateFlow<List<UserRequest>>(emptyList())

    fun hasOfflineCache(): Boolean = offlineCacheStore?.hasCachedSnapshot() == true

    fun hydrateFromOfflineCache(): Pair<Boolean, Long> {
        val snapshot = offlineCacheStore?.readSnapshot() ?: return false to 0L
        val applied = runCatching {
            applyPortalSyncPayload(snapshot.payload)
            true
        }.getOrDefault(false)
        return if (applied) true to snapshot.savedAtEpochMs else false to 0L
    }

    fun applyPortalSyncPayload(root: JSONObject) {
        val serverNow = root.optLong("serverNowMs", 0L)
        if (serverNow > 0L) ServerClock.syncFromServerEpoch(serverNow)
        root.optJSONObject("portalConfig")?.let { cfgObj ->
            val bundle = AdminAuthClient.parsePortalConfigBundle(cfgObj)
            bundle.eventCategories?.takeIf { it.isNotEmpty() }?.let { cats ->
                localEventCategories.value = cats.distinctByNormalizedId { it.id }
            }
            community.applyPortalConfigBundle(bundle)
        }
        root.optJSONObject("collections")?.let { cols ->
            cols.optJSONArray("categories")?.let { arr ->
                val mapped = SupabaseMappers.mapCategories(arr)
                if (mapped.isNotEmpty()) localCategories.value = mapped.distinctByNormalizedId { it.id }
            }
            cols.optJSONArray("pages")?.let { arr ->
                val mapped = SupabaseMappers.mapPages(arr)
                if (mapped.isNotEmpty()) localPages.value = mapped.distinctByNormalizedId { it.id }
            }
            cols.optJSONArray("media")?.let { arr ->
                val mapped = SupabaseMappers.mapMediaItems(arr)
                if (mapped.isNotEmpty()) localMedia.value = mapped.distinctByNormalizedId { it.id }
            }
            cols.optJSONArray("external_links")?.let { arr ->
                val mapped = SupabaseMappers.mapExternalLinks(arr)
                if (mapped.isNotEmpty()) localExternalLinks.value = mapped.distinctByNormalizedId { it.id }
            }
            cols.optJSONArray("events")?.let { arr ->
                val mapped = SupabaseMappers.mapEvents(arr)
                if (mapped.isNotEmpty()) localEvents.value = mapped.distinctByNormalizedId { it.id }
            }
            cols.optJSONArray("event_categories")?.let { arr ->
                val mapped = SupabaseMappers.mapEventCategories(arr)
                if (mapped.isNotEmpty()) localEventCategories.value = mapped.distinctByNormalizedId { it.id }
            }
            cols.optJSONArray("workshops")?.let { arr ->
                val mapped = SupabaseMappers.mapWorkshops(arr)
                if (mapped.isNotEmpty()) localWorkshops.value = mapped.distinctByNormalizedId { it.id }
            }
            cols.optJSONArray("artists")?.let { arr ->
                val mapped = SupabaseMappers.mapArtists(arr)
                if (mapped.isNotEmpty()) localArtists.value = mapped.distinctByNormalizedId { it.id }
            }
            cols.optJSONArray("venues")?.let { arr ->
                val mapped = SupabaseMappers.mapVenues(arr)
                if (mapped.isNotEmpty()) localVenues.value = mapped.distinctByNormalizedId { it.id }
            }
            cols.optJSONArray("campaigns")?.let { arr ->
                val mapped = SupabaseMappers.mapCampaigns(arr)
                if (mapped.isNotEmpty()) localCampaigns.value = mapped.distinctByNormalizedId { it.id }
            }
            cols.optJSONArray("stores")?.let { arr ->
                val mapped = SupabaseMappers.mapStores(arr)
                if (mapped.isNotEmpty()) localStores.value = mapped.distinctByNormalizedId { it.id }
            }
            val contactArr = cols.optJSONArray("contact_settings")
                ?: cols.optJSONObject("contact_settings")?.let { JSONArray().put(it) }
            if (contactArr != null) {
                SupabaseMappers.mapContactSettings(contactArr)?.let { settings ->
                    localContactSettings.value = settings
                }
            }
            community.applyPortalSyncCollections(cols)
        }
    }

    suspend fun synchronizeWithBackend(
        session: PortalAuthSession = PortalAuthSession(),
        overrideBaseUrl: String? = null
    ): BackendSyncResult {
        var refreshedSession: PortalAuthSession? = null
        var sessionInvalidated = false
        if (session.authenticated && session.token.isNotBlank() && AdminAuthClient.isConfigured(overrideBaseUrl)) {
            val sessionRes = AdminAuthClient.fetchCurrentSession(session.token, overrideBaseUrl)
            sessionRes.onSuccess { fresh ->
                if (fresh.isRevoked) {
                    sessionInvalidated = true
                } else {
                    // Merge defensively so partial or older backend responses never downgrade
                    // an active user/admin/owner session or strip its persisted token/profile.
                    val mergedToken = fresh.token.ifBlank { session.token }
                    val mergedSupabaseJwt = fresh.supabaseJwt.ifBlank { session.supabaseJwt }
                    val preserveStaffPrivileges = session.isAdminSession &&
                        session.phoneVerified &&
                        !fresh.isRevoked &&
                        fresh.role == UserRole.USER &&
                        fresh.phone.isNotBlank() &&
                        fresh.phone == session.phone
                    refreshedSession = fresh.copy(
                        authenticated = true,
                        userId = fresh.userId.ifBlank { session.userId },
                        phone = fresh.phone.ifBlank { session.phone },
                        phoneVerified = fresh.phoneVerified || session.phoneVerified,
                        firstName = fresh.firstName.ifBlank { session.firstName },
                        lastName = fresh.lastName.ifBlank { session.lastName },
                        displayName = fresh.displayName.ifBlank { session.displayName },
                        username = fresh.username.ifBlank { session.username },
                        audience = if (preserveStaffPrivileges) session.audience else fresh.audience,
                        role = if (preserveStaffPrivileges) session.role else fresh.role,
                        roleLabel = if (preserveStaffPrivileges) session.roleLabel else fresh.roleLabel,
                        permissions = if (preserveStaffPrivileges) session.permissions else fresh.permissions.ifEmpty { session.permissions },
                        managedOrganizationId = fresh.managedOrganizationId.ifBlank { session.managedOrganizationId },
                        organizationId = fresh.organizationId.ifBlank { session.organizationId },
                        token = mergedToken,
                        supabaseJwt = mergedSupabaseJwt,
                        isRevoked = false
                    )
                }
            }.onFailure { err ->
                // NEVER log out users/admins/owners on network errors, timeouts, 5xx, 404,
                // or non-revocation errors during periodic background sync.
                // Only invalidate when the server explicitly confirms session/account revocation.
                val explicitRevocationCodes = setOf(
                    "SESSION_REVOKED",
                    "ADMIN_REVOKED",
                    "ACCOUNT_REVOKED",
                    "USER_REVOKED"
                )
                if (err is BackendHttpException &&
                    (err.statusCode == 401 || err.statusCode == 403) &&
                    err.errorCode.uppercase() in explicitRevocationCodes
                ) {
                    sessionInvalidated = true
                }
            }
        }
        val activeSession = when {
            sessionInvalidated -> PortalAuthSession()
            refreshedSession != null -> refreshedSession!!
            else -> session
        }

        if (AdminAuthClient.isConfigured(overrideBaseUrl)) {
            val syncRes = AdminAuthClient.fetchPortalSync(
                token = activeSession.token.takeIf { activeSession.authenticated && it.isNotBlank() },
                overrideBaseUrl = overrideBaseUrl
            )
            if (syncRes.isSuccess) {
                val json = syncRes.getOrThrow()
                applyPortalSyncPayload(json)
                val savedAt = json.optLong("serverNowMs", 0L).takeIf { it > 0L } ?: System.currentTimeMillis()
                offlineCacheStore?.writeSnapshot(json, savedAt)
                runCatching { refreshFromSupabase(activeSession) }
                return BackendSyncResult(
                    synced = true,
                    fromCacheFallback = false,
                    lastSyncedEpochMs = savedAt,
                    refreshedSession = refreshedSession,
                    sessionInvalidated = sessionInvalidated
                )
            }
            val syncErr = syncRes.exceptionOrNull()
            // Backward compatibility if remote node instance does not yet expose /api/portal/sync (404)
            if (syncErr is BackendHttpException && syncErr.statusCode == 404) {
                val cfgRes = AdminAuthClient.fetchFullPortalConfig(overrideBaseUrl)
                if (cfgRes.isSuccess) {
                    val bundle = cfgRes.getOrThrow()
                    bundle.eventCategories?.takeIf { it.isNotEmpty() }?.let { cats ->
                        localEventCategories.value = cats.distinctByNormalizedId { it.id }
                    }
                    community.applyPortalConfigBundle(bundle)
                    runCatching { refreshFromSupabase(activeSession) }
                    val nowMs = ServerClock.nowMs().takeIf { it > 0L } ?: System.currentTimeMillis()
                    return BackendSyncResult(
                        synced = true,
                        fromCacheFallback = false,
                        lastSyncedEpochMs = nowMs,
                        refreshedSession = refreshedSession,
                        sessionInvalidated = sessionInvalidated
                    )
                }
            }

            // Network/server error -> do NOT report sync success, hydrate from offline cache if present
            val (hasCache, cachedAt) = hydrateFromOfflineCache()
            return BackendSyncResult(
                synced = false,
                fromCacheFallback = hasCache,
                lastSyncedEpochMs = cachedAt,
                errorMessage = syncErr?.localizedMessage ?: "اتصال به سرور برقرار نشد.",
                refreshedSession = refreshedSession,
                sessionInvalidated = sessionInvalidated
            )
        }

        // Only if primary backend URL is explicitly disabled (e.g. unit test with NOT_CONFIGURED), fall back gracefully
        val (hasCache, cachedAt) = hydrateFromOfflineCache()
        return BackendSyncResult(
            synced = false,
            fromCacheFallback = hasCache,
            lastSyncedEpochMs = cachedAt,
            errorMessage = "نشانی سرور تنظیم نشده است.",
            refreshedSession = refreshedSession,
            sessionInvalidated = sessionInvalidated
        )
    }

    suspend fun refreshServerClock() {
        val jwt = null
        if (AdminAuthClient.isConfigured()) {
            AdminAuthClient.fetchServerTime()
        }
        if (SupabaseConfig.isSupabaseConfigured()) {
            SupabaseRestClient.fetchServerTime(jwt = jwt)
        }
    }

    suspend fun refreshFromSupabase(session: PortalAuthSession = PortalAuthSession()) {
        if (AdminAuthClient.isConfigured()) {
            AdminAuthClient.fetchServerTime()
            AdminAuthClient.fetchFullPortalConfig().onSuccess { bundle ->
                bundle.eventCategories?.takeIf { it.isNotEmpty() }?.let { cats ->
                    localEventCategories.value = cats.distinctByNormalizedId { it.id }
                }
            }
            if (session.authenticated && session.isAdminSession && !session.mustChangePassword && session.token.isNotBlank()) {
                AdminAuthClient.listRequests(session.token).onSuccess { list ->
                    if (list.isNotEmpty()) localRequests.value = list.distinctByNormalizedId { it.id }
                }
            }
        }
        if (SupabaseConfig.isSupabaseConfigured()) {
            val jwt = session.supabaseJwt.takeIf { SupabaseConfig.isValidJwt(it) }
            SupabaseRestClient.fetchServerTime(jwt = jwt)
            SupabaseRestClient.fetchAllPublicCatalogs(jwt = jwt).onSuccess { snap ->
                community.applySupabaseCatalogs(snap)
                if (snap.categories.isNotEmpty()) localCategories.value = snap.categories.distinctByNormalizedId { it.id }
                if (snap.pages.isNotEmpty()) localPages.value = snap.pages.distinctByNormalizedId { it.id }
                if (snap.mediaItems.isNotEmpty()) localMedia.value = snap.mediaItems.distinctByNormalizedId { it.id }
                if (snap.externalLinks.isNotEmpty()) localExternalLinks.value = snap.externalLinks.distinctByNormalizedId { it.id }
                if (snap.events.isNotEmpty()) localEvents.value = snap.events.distinctByNormalizedId { it.id }
                if (snap.eventCategories.isNotEmpty()) localEventCategories.value = snap.eventCategories.distinctByNormalizedId { it.id }
                if (snap.workshops.isNotEmpty()) localWorkshops.value = snap.workshops.distinctByNormalizedId { it.id }
                if (snap.artists.isNotEmpty()) localArtists.value = snap.artists.distinctByNormalizedId { it.id }
                if (snap.venues.isNotEmpty()) localVenues.value = snap.venues.distinctByNormalizedId { it.id }
                if (snap.campaigns.isNotEmpty()) localCampaigns.value = snap.campaigns.distinctByNormalizedId { it.id }
                if (snap.stores.isNotEmpty()) localStores.value = snap.stores.distinctByNormalizedId { it.id }
                if (snap.contactSettings != null) localContactSettings.value = snap.contactSettings
            }
            if (session.authenticated && jwt != null) {
                SupabaseRestClient.fetchUserRequests(
                    jwt = jwt,
                    userId = if (session.isAdminSession) null else session.userId
                ).onSuccess { list ->
                    if (list.isNotEmpty()) localRequests.value = list.distinctByNormalizedId { it.id }
                }
            }
        }
        community.refreshOrgMemberships(session)
        community.refreshPortalExpansionData(session)
    }

    fun applyRealtimeEvent(event: SupabaseRealtimeEvent, session: PortalAuthSession) {
        val isDelete = event.eventType.equals("DELETE", ignoreCase = true)
        val record = event.record
        val deletedId = event.oldRecord.optString("id").ifBlank { record.optString("id") }
        when (event.table) {
            "events" -> {
                if (isDelete && deletedId.isNotBlank()) {
                    localEvents.value = localEvents.value.filterNot { it.id == deletedId }
                } else {
                    SupabaseMappers.mapEvents(org.json.JSONArray().put(record)).firstOrNull()?.let { ev ->
                        if (ev.id.isNotBlank()) localEvents.upsertLocal(ev.id, { it.id }, ev)
                    }
                }
            }
            "event_categories" -> {
                if (isDelete && deletedId.isNotBlank()) {
                    localEventCategories.value = localEventCategories.value.filterNot { it.id == deletedId }
                } else {
                    SupabaseMappers.mapEventCategories(org.json.JSONArray().put(record)).firstOrNull()?.let { cat ->
                        if (cat.id.isNotBlank()) localEventCategories.upsertLocal(cat.id, { it.id }, cat)
                    }
                }
            }
            "btmo_system_state" -> {
                if (record.optString("key") == "mok_event_categories") {
                    val v = record.optJSONObject("value")
                    val cats = SupabaseMappers.mapEventCategoriesFromConfig(v)
                    if (cats.isNotEmpty()) localEventCategories.value = cats.distinctByNormalizedId { it.id }
                }
                community.applyRealtimeEvent(event, session)
            }
            else -> community.applyRealtimeEvent(event, session)
        }
    }

    suspend fun fetchUserHouseAndClubsFromSupabase(session: PortalAuthSession): Pair<String?, Set<String>> {
        if (!session.authenticated || session.userId.isBlank() ||
            !SupabaseConfig.isSupabaseConfigured() || !SupabaseConfig.isValidJwt(session.supabaseJwt)
        ) {
            return null to emptySet()
        }
        val encUserId = URLEncoder.encode(session.userId, "UTF-8")
        val remoteHouseId = SupabaseRestClient.fetchTable(
            table = "btmo_users",
            selectQuery = "?select=primary_house_id&id=eq.$encUserId&limit=1",
            jwt = session.supabaseJwt
        ).getOrNull()
            ?.optJSONObject(0)
            ?.optString("primary_house_id", "")
            ?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }

        val clubArr = SupabaseRestClient.fetchTable(
            table = "user_club_memberships",
            selectQuery = "?select=club_id&user_id=eq.$encUserId",
            jwt = session.supabaseJwt
        ).getOrNull()
        val clubIds = buildSet {
            if (clubArr != null) {
                for (i in 0 until clubArr.length()) {
                    val cid = clubArr.optJSONObject(i)?.optString("club_id", "").orEmpty().trim()
                    if (cid.isNotBlank() && !cid.equals("null", ignoreCase = true)) add(cid)
                }
            }
        }
        return remoteHouseId to clubIds
    }

    suspend fun syncPrimaryHouseToSupabase(session: PortalAuthSession, houseId: String): Result<Unit> {
        if (!session.authenticated || session.userId.isBlank() ||
            !SupabaseConfig.isSupabaseConfigured() || !SupabaseConfig.isValidJwt(session.supabaseJwt)
        ) {
            return Result.success(Unit)
        }
        val patch = JSONObject().apply {
            if (houseId.isBlank()) put("primary_house_id", JSONObject.NULL)
            else put("primary_house_id", houseId.trim())
        }
        return SupabaseRestClient.patchRows(
            table = "btmo_users",
            filterQuery = "?id=eq.${URLEncoder.encode(session.userId, "UTF-8")}",
            patch = patch,
            jwt = session.supabaseJwt
        ).map { }
    }

    suspend fun syncClubMembershipToSupabase(
        session: PortalAuthSession,
        clubId: String,
        joined: Boolean
    ): Result<Unit> {
        if (!session.authenticated || session.userId.isBlank() || clubId.isBlank() ||
            !SupabaseConfig.isSupabaseConfigured() || !SupabaseConfig.isValidJwt(session.supabaseJwt)
        ) {
            return Result.success(Unit)
        }
        return if (joined) {
            SupabaseRestClient.insertRow(
                table = "user_club_memberships",
                row = JSONObject().apply {
                    put("user_id", session.userId)
                    put("club_id", clubId.trim())
                },
                jwt = session.supabaseJwt,
                upsertConflictColumn = "user_id,club_id"
            ).map { }
        } else {
            SupabaseRestClient.deleteRows(
                table = "user_club_memberships",
                filterQuery = "?user_id=eq.${URLEncoder.encode(session.userId, "UTF-8")}&club_id=eq.${URLEncoder.encode(clubId.trim(), "UTF-8")}",
                jwt = session.supabaseJwt
            )
        }
    }

    private fun <T> observeCatalogQuery(
        path: String,
        query: Query?,
        clazz: Class<T>,
        localFallback: MutableStateFlow<List<T>>? = null
    ): Flow<List<T>> {
        if (query == null) {
            return localFallback ?: flowOf(emptyList())
        }
        val remoteFlow = flow {
            emitAll(
                query.snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        emit(emptyList())
                    }
            )
        }
        return if (localFallback != null) {
            combine(remoteFlow, localFallback) { remote, local ->
                if (remote.isNotEmpty()) remote else local
            }
        } else {
            remoteFlow
        }
    }

    fun observeCategories(isEditor: Boolean): Flow<List<CategoryNode>> {
        val query = db?.let { firestore ->
            if (isEditor) firestore.collection("categories")
            else firestore.collection("categories").whereEqualTo("active", true)
        }
        return observeCatalogQuery("categories", query, CategoryNode::class.java, localCategories)
            .map { list ->
                list.distinctByNormalizedId { item -> item.id }.map { cat ->
                    if (cat.title.contains("آرک موسیقی")) {
                        cat.copy(title = cat.title.replace("آرک موسیقی", "ARC MUSIC"))
                    } else cat
                }
            }
    }

    fun observePages(isEditor: Boolean): Flow<List<CmsPage>> {
        val query = db?.let { firestore ->
            if (isEditor) firestore.collection("pages")
            else firestore.collection("pages").whereEqualTo("status", "PUBLISHED")
        }
        return observeCatalogQuery("pages", query, CmsPage::class.java, localPages)
            .map { it.distinctByNormalizedId { item -> item.id } }
    }

    fun observeMedia(isEditor: Boolean): Flow<List<MediaItem>> {
        val query = db?.let { firestore ->
            if (isEditor) firestore.collection("media")
            else firestore.collection("media").whereEqualTo("active", true).whereEqualTo("approved", true)
        }
        return observeCatalogQuery("media", query, MediaItem::class.java, localMedia)
            .map { list ->
                (if (isEditor) list else list.filter { it.active && it.approved })
                    .distinctByNormalizedId { it.id }
            }
    }

    fun observeExternalLinks(isEditor: Boolean): Flow<List<ExternalLink>> {
        val query = db?.let { firestore ->
            if (isEditor) firestore.collection("external_links")
            else firestore.collection("external_links").whereEqualTo("active", true)
        }
        return observeCatalogQuery("external_links", query, ExternalLink::class.java, localExternalLinks)
            .map { it.distinctByNormalizedId { item -> item.id } }
    }

    fun observeEvents(isEditor: Boolean): Flow<List<MusicEvent>> {
        val query = db?.collection("events")
        return observeCatalogQuery("events", query, MusicEvent::class.java, localEvents)
            .map { list ->
                val nowMs = ServerClock.nowMs()
                list.distinctByNormalizedId { item -> item.id }
                    .filter { ev -> isEditor || ev.isVisibleToPublic(nowMs) }
                    .sortedWith(compareBy<MusicEvent> { it.priorityOrder }.thenBy { it.startEpochMs })
            }
    }

    fun observeEventCategories(isEditor: Boolean): Flow<List<EventCategory>> {
        return localEventCategories.map { list ->
            list.distinctByNormalizedId { it.id }
                .filter { isEditor || it.active }
                .sortedBy { it.sortOrder }
        }
    }

    fun observeWorkshops(isEditor: Boolean): Flow<List<Workshop>> {
        val query = db?.let { firestore ->
            if (isEditor) firestore.collection("workshops")
            else firestore.collection("workshops").whereEqualTo("active", true)
        }
        return observeCatalogQuery("workshops", query, Workshop::class.java, localWorkshops)
            .map { it.distinctByNormalizedId { item -> item.id } }
    }

    fun observeArtists(isEditor: Boolean): Flow<List<Artist>> {
        val query = db?.let { firestore ->
            if (isEditor) firestore.collection("artists")
            else firestore.collection("artists").whereEqualTo("active", true)
        }
        return observeCatalogQuery("artists", query, Artist::class.java, localArtists)
            .map { it.distinctByNormalizedId { item -> item.id } }
    }

    fun observeVenues(isEditor: Boolean): Flow<List<Venue>> {
        val query = db?.let { firestore ->
            if (isEditor) firestore.collection("venues")
            else firestore.collection("venues").whereEqualTo("active", true)
        }
        return observeCatalogQuery("venues", query, Venue::class.java, localVenues)
            .map { it.distinctByNormalizedId { item -> item.id } }
    }

    fun observeCampaigns(isEditor: Boolean): Flow<List<Campaign>> {
        val query = db?.collection("campaigns")
        return observeCatalogQuery("campaigns", query, Campaign::class.java, localCampaigns)
            .map { list ->
                list.distinctByNormalizedId { it.id }.map { c ->
                    if (c.requirements.isEmpty() && c.conditions.contains("[MOK_REQ]")) {
                        val (cleanCond, reqs, venues) = CampaignRequirementsCodec.decodeFromConditions(c.conditions)
                        c.copy(conditions = cleanCond, requirements = reqs, linkedVenueNames = venues)
                    } else c
                }
            }
    }

    fun observeStores(isEditor: Boolean): Flow<List<Store>> {
        val query = db?.let { firestore ->
            if (isEditor) firestore.collection("stores")
            else firestore.collection("stores").whereEqualTo("active", true)
        }
        return observeCatalogQuery("stores", query, Store::class.java, localStores)
            .map { it.distinctByNormalizedId { item -> item.id } }
    }

    fun observeContactSettings(): Flow<ContactSettings> {
        val firestore = db ?: return localContactSettings
        val docRef = firestore.collection("contact_settings").document("default")
        val remote = flow {
            emitAll(
                docRef.snapshots()
                    .map { snap ->
                        snap.toObject(ContactSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val ex = firestoreError ?: (error as? Exception)
                        if (ex != null) {
                            handleFirestoreError(ex, OperationType.GET, docRef.path)
                        }
                        emit(null)
                    }
            )
        }
        return combine(remote, localContactSettings) { r, l -> r ?: l }
    }

    fun observeRequests(session: PortalAuthSession): Flow<List<UserRequest>> {
        if (!session.authenticated) return flowOf(emptyList())
        val query = db?.let { firestore ->
            when {
                session.isAdminSession -> firestore.collection("requests")
                session.role == UserRole.AMBASSADOR -> firestore.collection("requests").whereEqualTo("ambassadorId", session.userId)
                else -> firestore.collection("requests").whereEqualTo("userId", session.userId)
            }
        }
        return combine(
            observeCatalogQuery("requests", query, UserRequest::class.java, localRequests),
            localRequests
        ) { observed, local ->
            val byId = LinkedHashMap<String, UserRequest>()
            observed.forEach { r -> if (r.id.isNotBlank()) byId[r.id] = r }
            local.forEach { l ->
                if (l.id.isNotBlank()) {
                    val existingRemote = byId[l.id]
                    val useLocal = existingRemote == null ||
                        l.statusHistory.size > existingRemote.statusHistory.size ||
                        (l.updatedAt?.seconds ?: 0L) >= (existingRemote.updatedAt?.seconds ?: 0L)
                    if (useLocal) byId[l.id] = l
                }
            }
            val merged = byId.values.toList()
            if (session.isAdminSession) merged
            else merged.filter { it.userId == session.userId || it.ambassadorId == session.userId }
        }
    }

    fun observeAllUsers(isOwner: Boolean): Flow<List<AppUser>> = community.observeManagedUsers(isOwner)

    private fun requireAdminSession(session: PortalAuthSession, permission: String? = null) {
        check(session.isAdminSession && !session.isRevoked) { "دسترسی مدیریتی معتبر لازم است." }
        check(!session.mustChangePassword) { "ابتدا باید رمز اولیه مدیر تغییر یابد." }
        if (permission != null && session.role != UserRole.OWNER) {
            check(session.hasPermission(permission)) { "دسترسی به این بخش برای حساب شما مجاز نیست." }
        }
    }

    private fun shouldUseDirectSupabase(session: PortalAuthSession): Boolean =
        !(AdminAuthClient.isConfigured() && session.token.isNotBlank()) &&
            SupabaseConfig.isSupabaseConfigured() &&
            SupabaseConfig.isValidJwt(session.supabaseJwt)

    private fun <T> MutableStateFlow<List<T>>.upsertLocal(id: String, idOf: (T) -> String, item: T) {
        val targetId = id.trim()
        val updated = value.toMutableList()
        val idx = updated.indexOfFirst { idOf(it).trim() == targetId }
        if (idx >= 0) updated[idx] = item else updated.add(item)
        value = updated.distinctByNormalizedId(idOf)
    }

    suspend fun seedInitialStructureIfNeeded(session: PortalAuthSession): Result<Unit> {
        return try {
            requireAdminSession(session)
            check(session.role == UserRole.OWNER) { "فقط مالک می‌تواند ساختار اولیه را همگام‌سازی کند." }
            val firestore = db ?: return Result.success(Unit)
            val contactRef = firestore.collection("contact_settings").document("default")
            val contactSnap = contactRef.get().await()
            if (!contactSnap.exists()) {
                val c = SeedData.defaultContactSettings
                contactRef.set(
                    mapOf(
                        "academyName" to c.academyName,
                        "teacherName" to c.teacherName,
                        "primaryPhone" to c.primaryPhone,
                        "supportText" to c.supportText,
                        "aboutText" to c.aboutText,
                        "workingHours" to c.workingHours,
                        "address" to c.address,
                        "socialLinks" to c.socialLinks,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val existingCats = firestore.collection("categories").limit(1).get().await()
            if (existingCats.isEmpty) {
                val batch = firestore.batch()
                SeedData.allInitialCategories.forEach { cat ->
                    val ref = firestore.collection("categories").document(cat.id)
                    batch.set(
                        ref,
                        mapOf(
                            "parentId" to cat.parentId,
                            "sectionType" to cat.sectionType,
                            "title" to cat.title,
                            "slug" to cat.slug,
                            "description" to cat.description,
                            "imageUrl" to cat.imageUrl,
                            "sortOrder" to cat.sortOrder,
                            "active" to cat.active,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed", session.userId)
            Result.failure(e)
        }
    }

    // --- USER & CONTACT SETTINGS ---

    suspend fun saveContactSettings(session: PortalAuthSession, settings: ContactSettings): Result<Unit> {
        val path = "contact_settings/default"
        return try {
            requireAdminSession(session)
            check(session.role == UserRole.OWNER || session.role == UserRole.ADMIN) {
                "فقط مالک یا مدیر ارشد مجاز به تغییر تنظیمات تماس است."
            }
            require(settings.academyName.isNotBlank()) { "نام پلتفرم الزامی است." }
            require(settings.primaryPhone.isNotBlank()) { "شماره تماس اصلی الزامی است." }
            val clean = settings.copy(
                academyName = settings.academyName.trim().take(160),
                teacherName = settings.teacherName.trim().take(120),
                primaryPhone = settings.primaryPhone.trim().take(40),
                supportText = settings.supportText.trim().take(1000),
                aboutText = settings.aboutText.trim().take(4000),
                workingHours = settings.workingHours.trim().take(300),
                address = settings.address.trim().take(400),
                socialLinks = settings.socialLinks.trim().take(1000)
            )
            localContactSettings.value = clean
            if (shouldUseDirectSupabase(session)) {
                val row = SupabaseRestClient.toSnakeCaseRow(
                    docId = "default",
                    fields = mapOf(
                        "academyName" to clean.academyName,
                        "teacherName" to clean.teacherName,
                        "primaryPhone" to clean.primaryPhone,
                        "supportText" to clean.supportText,
                        "aboutText" to clean.aboutText,
                        "workingHours" to clean.workingHours,
                        "address" to clean.address,
                        "socialLinks" to clean.socialLinks
                    )
                )
                SupabaseRestClient.insertRow(
                    table = "contact_settings",
                    row = row,
                    jwt = session.supabaseJwt,
                    upsertConflictColumn = "id"
                ).getOrThrow()
            }
            runCatching {
                db?.collection("contact_settings")?.document("default")?.set(
                    mapOf(
                        "academyName" to clean.academyName,
                        "teacherName" to clean.teacherName,
                        "primaryPhone" to clean.primaryPhone,
                        "supportText" to clean.supportText,
                        "aboutText" to clean.aboutText,
                        "workingHours" to clean.workingHours,
                        "address" to clean.address,
                        "socialLinks" to clean.socialLinks,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )?.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path, session.userId)
            Result.failure(e)
        }
    }

    // --- REQUESTS (INCLUDES ORG, EVENT PARTICIPANT/SPECTATOR, ANGELS, ATLAS, AMBASSADOR REFERRAL) ---

    suspend fun submitRequest(
        session: PortalAuthSession,
        userName: String,
        phone: String,
        requestType: String,
        targetTitle: String,
        description: String,
        organizationId: String = "",
        participantRole: String = "",
        instrument: String = "",
        ambassadorId: String = "",
        ambassadorName: String = "",
        workshop: Workshop? = null,
        campaign: Campaign? = null
    ): Result<Unit> {
        return try {
            require(userName.trim().isNotEmpty()) { "نام و نام خانوادگی الزامی است." }
            require(phone.trim().length >= 3) { "شماره تماس معتبر وارد کنید." }
            require(description.trim().isNotEmpty()) { "متن پیام یا درخواست الزامی است." }
            if (!session.authenticated) {
                return Result.failure(
                    IllegalStateException("برای ارسال پیام و ثبت درخواست، ابتدا با شماره موبایل خود وارد شوید.")
                )
            }
            val normalizedType = requestType.trim().uppercase()
            val normalizedRole = participantRole.trim().uppercase()
            val accessResult: AccessCheckResult = when {
                normalizedType == "EVENT_PARTICIPANT" || normalizedRole == "PARTICIPANT" ->
                    MokAccessPolicy.canJoinEventAsParticipant(session)
                normalizedType == "EVENT_SPECTATOR" || normalizedRole == "SPECTATOR" ->
                    MokAccessPolicy.canJoinEventAsSpectator(session)
                normalizedType == "WORKSHOP" || normalizedType == "WORKSHOP_REG" -> {
                    val matchedWs = workshop ?: localWorkshops.value.firstOrNull {
                        it.title.trim().equals(targetTitle.trim(), ignoreCase = true)
                    }
                    if (matchedWs != null) MokAccessPolicy.canJoinWorkshop(session, matchedWs)
                    else AccessCheckResult.Allowed
                }
                normalizedType == "CAMPAIGN" || normalizedType == "CAMPAIGN_REG" -> {
                    val matchedCamp = campaign ?: localCampaigns.value.firstOrNull {
                        it.title.trim().equals(targetTitle.trim(), ignoreCase = true)
                    }
                    if (matchedCamp != null) MokAccessPolicy.canJoinCampaign(session, matchedCamp)
                    else AccessCheckResult.Allowed
                }
                else -> AccessCheckResult.Allowed
            }
            if (accessResult is AccessCheckResult.Denied) {
                return Result.failure(IllegalStateException(accessResult.message))
            }
            if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
                val res = if (requestType == "AMBASSADOR_REFERRAL") {
                    AdminAuthClient.submitAmbassadorReferral(
                        token = session.token,
                        candidateName = userName,
                        candidatePhone = phone,
                        organizationId = organizationId,
                        instrument = instrument,
                        notes = description
                    ).map { Unit }
                } else {
                    AdminAuthClient.submitPortalRequest(
                        token = session.token,
                        userName = userName,
                        phone = phone,
                        requestType = requestType,
                        targetTitle = targetTitle,
                        description = description,
                        organizationId = organizationId,
                        participantRole = participantRole,
                        instrument = instrument
                    ).map { Unit }
                }
                if (res.isFailure) return res
            }
            val id = "req_${System.currentTimeMillis()}"
            val req = UserRequest(
                id = id,
                userId = session.userId,
                userName = userName.trim().take(120),
                phone = phone.trim().take(40),
                requestType = requestType,
                targetTitle = targetTitle.trim().take(160),
                description = description.trim().take(4000),
                organizationId = organizationId.trim().take(128),
                participantRole = participantRole.trim().take(60),
                instrument = instrument.trim().take(120),
                ambassadorId = ambassadorId.ifBlank {
                    if (requestType == "AMBASSADOR_REFERRAL") session.userId else ""
                }.take(128),
                ambassadorName = ambassadorName.ifBlank {
                    if (requestType == "AMBASSADOR_REFERRAL") session.displayName else ""
                }.take(120),
                status = "NEW",
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            localRequests.upsertLocal(id, { it.id }, req)
            if (shouldUseDirectSupabase(session)) {
                val sqlType = normalizeSqlRequestType(normalizedType)
                val fkOrgId = if (sqlType == "AMBASSADOR_LIAISON") "" else req.organizationId
                val row = SupabaseRestClient.toSnakeCaseRow(
                    docId = id,
                    fields = mapOf(
                        "userId" to req.userId,
                        "userName" to req.userName,
                        "phone" to req.phone,
                        "requestType" to sqlType,
                        "targetTitle" to req.targetTitle,
                        "description" to req.description,
                        "organizationId" to fkOrgId,
                        "participantRole" to req.participantRole,
                        "instrument" to req.instrument,
                        "ambassadorId" to req.ambassadorId,
                        "ambassadorName" to req.ambassadorName,
                        "status" to "NEW"
                    )
                )
                SupabaseRestClient.insertRow(
                    table = "user_requests",
                    row = row,
                    jwt = session.supabaseJwt
                ).getOrThrow()
            }
            runCatching {
                val firestore = db ?: return@runCatching
                val map = mutableMapOf<String, Any>(
                    "userId" to req.userId,
                    "userName" to req.userName,
                    "phone" to req.phone,
                    "requestType" to req.requestType,
                    "targetTitle" to req.targetTitle,
                    "description" to req.description,
                    "status" to "NEW",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (req.organizationId.isNotBlank()) map["organizationId"] = req.organizationId
                if (req.participantRole.isNotBlank()) map["participantRole"] = req.participantRole
                if (req.instrument.isNotBlank()) map["instrument"] = req.instrument
                if (req.ambassadorId.isNotBlank()) map["ambassadorId"] = req.ambassadorId
                if (req.ambassadorName.isNotBlank()) map["ambassadorName"] = req.ambassadorName
                withTimeoutOrNull(1200L) {
                    firestore.collection("requests").document(id).set(map).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "requests", session.userId)
            Result.failure(e)
        }
    }

    suspend fun submitAmbassadorApplicationWithLiaisons(
        session: PortalAuthSession,
        fullName: String,
        phone: String,
        orgName: String,
        orgType: String,
        schoolOrOrgName: String,
        liaisons: List<LiaisonContact>,
        notes: String = ""
    ): Result<Unit> {
        val cleanName = fullName.trim()
        val cleanOrgName = orgName.trim()
        val cleanOrgType = orgType.trim()
        val cleanSchoolOrOrg = schoolOrOrgName.trim()
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("نام و نام خانوادگی سفیر الزامی است."))
        if (cleanOrgName.isEmpty()) return Result.failure(IllegalArgumentException("نام تشکل الزامی است."))
        if (cleanSchoolOrOrg.isEmpty()) return Result.failure(IllegalArgumentException("نام مدرسه یا سازمان الزامی است."))
        val validLiaisons = liaisons.filter { it.fullName.isNotBlank() }
        val liaisonsBlock = if (validLiaisons.isEmpty()) {
            "رابطی ثبت نشده است"
        } else {
            validLiaisons.mapIndexed { idx, l ->
                "${idx + 1}. ${l.fullName.trim()} | پایه: ${l.gradeLevel.ifBlank { "-" }} | کلاس: ${l.className.ifBlank { "-" }} | سمت: ${l.responsibility.ifBlank { "-" }}"
            }.joinToString("\n")
        }
        val summary = buildString {
            appendLine("درخواست رسمی سفیر MOK")
            appendLine("نوع تشکل: ${cleanOrgType.ifBlank { "دانش‌آموزی" }}")
            appendLine("نام تشکل: $cleanOrgName")
            appendLine("نام مدرسه / سازمان: $cleanSchoolOrOrg")
            appendLine("تعداد رابطین معرفی‌شده: ${validLiaisons.size}")
            appendLine("--- رابطین ---")
            append(liaisonsBlock)
            if (notes.isNotBlank()) {
                appendLine()
                append("توضیحات: ${notes.trim()}")
            }
        }
        return submitRequest(
            session = session,
            userName = cleanName,
            phone = phone,
            requestType = "AMBASSADOR_LIAISON",
            targetTitle = "سفیر و رابطین: $cleanOrgName",
            description = summary,
            organizationId = cleanOrgName,
            participantRole = cleanOrgType,
            instrument = cleanSchoolOrOrg
        )
    }

    suspend fun updateRequestStatus(
        session: PortalAuthSession,
        requestId: String,
        status: String,
        reviewNotes: String = "",
        assignedTo: String = ""
    ): Result<Unit> = updateRequestStatusDetailed(session, requestId, status, reviewNotes, assignedTo).map { Unit }

    suspend fun updateRequestStatusDetailed(
        session: PortalAuthSession,
        requestId: String,
        status: String,
        reviewNotes: String = "",
        assignedTo: String = ""
    ): Result<UserRequest> {
        val path = "requests/$requestId"
        return try {
            requireAdminSession(session, "REQUESTS")
            require(requestId.isNotBlank())
            val normalizedStatus = status.trim().uppercase()
            require(normalizedStatus in UserRequestStatus.allowedStatuses) { "وضعیت درخواست معتبر نیست." }
            val cleanNotes = reviewNotes.trim().take(1500)
            val cleanAssignee = assignedTo.trim().take(120)
            val existing = localRequests.value.firstOrNull { it.id == requestId }
            val updated: UserRequest = if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
                val remote = AdminAuthClient.updateRequestStatus(
                    token = session.token,
                    requestId = requestId,
                    status = normalizedStatus,
                    reviewNotes = cleanNotes,
                    assignedTo = cleanAssignee
                ).getOrThrow()
                remote.copy(
                    createdAt = existing?.createdAt ?: remote.createdAt ?: Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            } else {
                val nowIso = java.time.Instant.now().toString()
                val adminActor = session.username.ifBlank { session.displayName.ifBlank { session.userId } }
                val codeGenerated = normalizedStatus == UserRequestStatus.APPROVED
                val generatedCode = if (codeGenerated) {
                    (100000 + java.security.SecureRandom().nextInt(900000)).toString()
                } else ""
                val clearCode = normalizedStatus in setOf(
                    UserRequestStatus.REJECTED,
                    UserRequestStatus.SUSPENDED,
                    UserRequestStatus.NEW
                )
                val nextCode = when {
                    codeGenerated -> generatedCode
                    clearCode -> ""
                    else -> existing?.oneTimeCode.orEmpty()
                }
                val historyEntry = RequestStatusHistoryEntry(
                    fromStatus = existing?.status.orEmpty(),
                    toStatus = normalizedStatus,
                    adminId = adminActor,
                    adminRole = session.role.backendValue,
                    timestamp = nowIso,
                    codeGenerated = codeGenerated,
                    note = cleanNotes
                )
                val nextHistory = (existing?.statusHistory ?: emptyList()) + historyEntry
                if (shouldUseDirectSupabase(session)) {
                    val historyArr = org.json.JSONArray().apply {
                        nextHistory.forEach { h ->
                            put(JSONObject().apply {
                                put("fromStatus", h.fromStatus)
                                put("toStatus", h.toStatus)
                                put("adminId", h.adminId)
                                put("adminRole", h.adminRole)
                                put("timestamp", h.timestamp)
                                put("codeGenerated", h.codeGenerated)
                                put("note", h.note)
                            })
                        }
                    }
                    val patch = JSONObject().put("status", normalizedStatus).apply {
                        if (cleanNotes.isNotBlank()) put("review_notes", cleanNotes)
                        if (cleanAssignee.isNotBlank()) put("assigned_to", cleanAssignee)
                        if (codeGenerated) {
                            put("one_time_code", nextCode)
                            put("code_generated_at", nowIso)
                            put("code_used_at", JSONObject.NULL)
                        } else if (clearCode) {
                            put("one_time_code", "")
                            put("code_generated_at", JSONObject.NULL)
                            put("code_used_at", JSONObject.NULL)
                        }
                        put("reviewed_by", adminActor)
                        put("reviewed_at", nowIso)
                        put("status_history", historyArr)
                    }
                    SupabaseRestClient.patchRows(
                        table = "user_requests",
                        filterQuery = "?id=eq.${URLEncoder.encode(requestId, "UTF-8")}",
                        patch = patch,
                        jwt = session.supabaseJwt
                    ).getOrThrow()
                }
                val localUpdated = (existing ?: UserRequest(id = requestId)).copy(
                    status = normalizedStatus,
                    reviewNotes = if (cleanNotes.isNotBlank()) cleanNotes else existing?.reviewNotes.orEmpty(),
                    assignedTo = if (cleanAssignee.isNotBlank()) cleanAssignee else existing?.assignedTo.orEmpty(),
                    oneTimeCode = nextCode,
                    codeGeneratedAt = if (codeGenerated) nowIso else if (clearCode) "" else existing?.codeGeneratedAt.orEmpty(),
                    codeUsedAt = if (codeGenerated || clearCode) "" else existing?.codeUsedAt.orEmpty(),
                    reviewedByAdminId = adminActor,
                    reviewedAt = nowIso,
                    statusHistory = nextHistory,
                    updatedAt = Timestamp.now()
                )
                localRequests.upsertLocal(requestId, { it.id }, localUpdated)
                runCatching {
                    val firestore = db ?: return@runCatching
                    val updates = mutableMapOf<String, Any>(
                        "status" to normalizedStatus,
                        "reviewedByAdminId" to adminActor,
                        "reviewedAt" to nowIso,
                        "statusHistory" to nextHistory.map { h ->
                            mapOf(
                                "fromStatus" to h.fromStatus,
                                "toStatus" to h.toStatus,
                                "adminId" to h.adminId,
                                "adminRole" to h.adminRole,
                                "timestamp" to h.timestamp,
                                "codeGenerated" to h.codeGenerated,
                                "note" to h.note
                            )
                        },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (cleanNotes.isNotBlank()) updates["reviewNotes"] = cleanNotes
                    if (cleanAssignee.isNotBlank()) updates["assignedTo"] = cleanAssignee
                    if (codeGenerated || clearCode) updates["oneTimeCode"] = nextCode
                    withTimeoutOrNull(300L) {
                        firestore.collection("requests").document(requestId).update(updates).await()
                    }
                }
                localUpdated
            }
            localRequests.upsertLocal(requestId, { it.id }, updated)
            community.recordLocalAudit(
                session = session,
                actionType = "REQUEST_STATUS_CHANGE",
                targetType = "user_requests",
                targetId = requestId,
                summary = "تغییر وضعیت درخواست ${updated.phone.ifBlank { requestId }} به ${UserRequestStatus.labelFa(normalizedStatus)}" +
                    if (updated.oneTimeCode.isNotBlank() && normalizedStatus == UserRequestStatus.APPROVED) " (کد ۶ رقمی صادر شد)" else ""
            )
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path, session.userId)
            Result.failure(e)
        }
    }

    // --- CMS HELPERS ---

    private suspend fun upsertBackendOrFirestore(
        session: PortalAuthSession,
        collection: String,
        docId: String,
        permission: String,
        fields: Map<String, Any>,
        createOnly: Boolean
    ): Result<Unit> {
        val path = "$collection/$docId"
        return try {
            requireAdminSession(session, permission)
            if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
                val json = JSONObject().apply {
                    if (docId.isNotBlank()) put("id", docId)
                    fields.forEach { (k, v) -> put(k, v) }
                }
                val backendRes = AdminAuthClient.upsertCmsItem(session.token, collection, json)
                if (backendRes.isFailure) return backendRes.map { }
            } else if (shouldUseDirectSupabase(session)) {
                val resolvedId = docId.ifBlank { "${collection.take(4)}_${System.currentTimeMillis()}" }
                val row = SupabaseRestClient.toSnakeCaseRow(resolvedId, fields)
                SupabaseRestClient.insertRow(
                    table = collection,
                    row = row,
                    jwt = session.supabaseJwt,
                    upsertConflictColumn = "id"
                ).getOrThrow()
            }
            runCatching {
                val firestore = db ?: return@runCatching
                withTimeoutOrNull(2_500L) {
                    val docRef = if (docId.isBlank()) firestore.collection(collection).document()
                    else firestore.collection(collection).document(docId)
                    val baseMap = fields.toMutableMap()
                    baseMap["updatedAt"] = FieldValue.serverTimestamp()
                    if (createOnly) {
                        baseMap["createdAt"] = FieldValue.serverTimestamp()
                        docRef.set(baseMap).await()
                    } else {
                        val snap = docRef.get().await()
                        if (!snap.exists()) {
                            baseMap["createdAt"] = FieldValue.serverTimestamp()
                            docRef.set(baseMap).await()
                        } else {
                            docRef.update(baseMap).await()
                        }
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path, session.userId)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(session: PortalAuthSession, collection: String, id: String): Result<Unit> {
        val path = "$collection/$id"
        return try {
            val requiredPerm = when (collection) {
                "events" -> "EVENTS_DELETE"
                "workshops" -> "EVENTS"
                "artists" -> "ARTISTS"
                "venues", "stores" -> "VENUES"
                "campaigns", "external_links" -> "CAMPAIGNS"
                "media" -> "MEDIA"
                else -> null
            }
            requireAdminSession(session, requiredPerm)
            require(id.isNotBlank())
            if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
                AdminAuthClient.deleteCmsItem(session.token, collection, id).getOrThrow()
            } else if (shouldUseDirectSupabase(session)) {
                SupabaseRestClient.deleteRows(
                    table = collection,
                    filterQuery = "?id=eq.${URLEncoder.encode(id, "UTF-8")}",
                    jwt = session.supabaseJwt
                ).getOrThrow()
            }
            when (collection) {
                "categories" -> localCategories.value = localCategories.value.filterNot { it.id == id }
                "pages" -> localPages.value = localPages.value.filterNot { it.id == id }
                "media" -> localMedia.value = localMedia.value.filterNot { it.id == id }
                "external_links" -> localExternalLinks.value = localExternalLinks.value.filterNot { it.id == id }
                "events" -> {
                    localEvents.value = localEvents.value.filterNot { it.id == id }
                    community.recordLocalAudit(session, "DELETE_EVENT", "events", id, "حذف رویداد $id")
                }
                "workshops" -> localWorkshops.value = localWorkshops.value.filterNot { it.id == id }
                "artists" -> localArtists.value = localArtists.value.filterNot { it.id == id }
                "venues" -> localVenues.value = localVenues.value.filterNot { it.id == id }
                "campaigns" -> localCampaigns.value = localCampaigns.value.filterNot { it.id == id }
                "stores" -> localStores.value = localStores.value.filterNot { it.id == id }
            }
            runCatching { db?.collection(collection)?.document(id)?.delete()?.await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path, session.userId)
            Result.failure(e)
        }
    }

    suspend fun saveCategory(session: PortalAuthSession, category: CategoryNode): Result<Unit> {
        if (category.title.trim().isEmpty()) return Result.failure(IllegalArgumentException("عنوان دسته الزامی است."))
        val id = category.id.ifBlank { "cat_${System.currentTimeMillis()}" }
        val slug = category.slug.trim().ifBlank { id }
        val clean = category.copy(id = id, slug = slug)
        localCategories.upsertLocal(id, { it.id }, clean)
        return upsertBackendOrFirestore(
            session = session,
            collection = "categories",
            docId = id,
            permission = "PAGES",
            createOnly = category.id.isBlank(),
            fields = mapOf(
                "parentId" to clean.parentId.trim().take(128),
                "sectionType" to clean.sectionType.trim().take(40).ifBlank { "CUSTOM" },
                "title" to clean.title.trim().take(120),
                "slug" to clean.slug.take(120),
                "description" to clean.description.trim().take(2000),
                "imageUrl" to clean.imageUrl.trim().take(500),
                "sortOrder" to clean.sortOrder.coerceIn(0L, 10000L),
                "active" to clean.active
            )
        )
    }

    suspend fun savePage(session: PortalAuthSession, page: CmsPage): Result<Unit> {
        if (page.title.trim().isEmpty()) return Result.failure(IllegalArgumentException("عنوان صفحه الزامی است."))
        if (page.categoryId.trim().isEmpty()) return Result.failure(IllegalArgumentException("بخش مرتبط الزامی است."))
        val id = page.id.ifBlank { "page_${System.currentTimeMillis()}" }
        val clean = page.copy(id = id)
        localPages.upsertLocal(id, { it.id }, clean)
        return upsertBackendOrFirestore(
            session = session,
            collection = "pages",
            docId = id,
            permission = "PAGES",
            createOnly = page.id.isBlank(),
            fields = mapOf(
                "categoryId" to clean.categoryId.trim().take(128),
                "title" to clean.title.trim().take(160),
                "content" to clean.content.trim().take(10000),
                "coverImage" to clean.coverImage.trim().take(500),
                "status" to clean.status.ifBlank { "PUBLISHED" },
                "sortOrder" to clean.sortOrder.coerceIn(0L, 10000L)
            )
        )
    }

    suspend fun saveMedia(session: PortalAuthSession, media: MediaItem): Result<Unit> {
        if (media.title.trim().isEmpty()) return Result.failure(IllegalArgumentException("عنوان ویدئو یا رسانه الزامی است."))
        val id = media.id.ifBlank { "media_${System.currentTimeMillis()}" }
        val resolvedEmbed = if (media.embedUrl.isNotBlank()) media.embedUrl.trim()
        else UrlUtils.toAparatEmbedUrl(media.sourceUrl)
        val clean = media.copy(id = id, embedUrl = resolvedEmbed)
        localMedia.upsertLocal(id, { it.id }, clean)
        return upsertBackendOrFirestore(
            session = session,
            collection = "media",
            docId = id,
            permission = "MEDIA",
            createOnly = media.id.isBlank(),
            fields = mapOf(
                "title" to clean.title.trim().take(160),
                "description" to clean.description.trim().take(3000),
                "mediaType" to clean.mediaType.ifBlank { "APARAT" },
                "sourceUrl" to clean.sourceUrl.trim().take(500),
                "embedUrl" to clean.embedUrl.take(500),
                "thumbnailUrl" to clean.thumbnailUrl.trim().take(500),
                "duration" to clean.duration.trim().take(30),
                "categoryId" to clean.categoryId.trim().take(128),
                "sourceSection" to clean.sourceSection.trim().take(80),
                "instrumentTag" to clean.instrumentTag.trim().take(80),
                "genreTag" to clean.genreTag.trim().take(80),
                "viewCount" to clean.viewCount.coerceAtLeast(0L),
                "approved" to clean.approved,
                "featured" to clean.featured,
                "active" to clean.active,
                "sortOrder" to clean.sortOrder.coerceIn(0L, 10000L)
            )
        )
    }

    suspend fun reorderMedia(
        session: PortalAuthSession,
        orderedIds: List<String>
    ): Result<Unit> {
        val err = runCatching { requireAdminSession(session, "MEDIA") }.exceptionOrNull()
        if (err != null) return Result.failure(err)
        val byId = localMedia.value.associateBy { it.id }
        orderedIds.forEachIndexed { idx, id ->
            val media = byId[id] ?: return@forEachIndexed
            val updated = media.copy(sortOrder = (idx + 1).toLong())
            localMedia.upsertLocal(id, { it.id }, updated)
            runCatching {
                upsertBackendOrFirestore(
                    session = session,
                    collection = "media",
                    docId = id,
                    permission = "MEDIA",
                    createOnly = false,
                    fields = mapOf("sortOrder" to updated.sortOrder)
                )
            }
        }
        return Result.success(Unit)
    }

    suspend fun uploadMediaAssetBytes(
        session: PortalAuthSession,
        mediaId: String,
        assetKind: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        localFallbackUrl: String
    ): Result<String> {
        val err = runCatching { requireAdminSession(session, "MEDIA") }.exceptionOrNull()
        if (err != null) return Result.failure(err)
        val folder = if (assetKind.equals("VIDEO", ignoreCase = true)) "media_videos" else "media_covers"
        val resolvedUrl = if (SupabaseConfig.isSupabaseConfigured() && SupabaseConfig.isValidJwt(session.supabaseJwt)) {
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._\\-]"), "_").ifBlank { "asset.bin" }
            val objectPath = "$folder/${mediaId.ifBlank { "media" }}_${System.currentTimeMillis()}_$safeName"
            SupabaseRestClient.uploadDocumentOrImage(
                objectPath = objectPath,
                bytes = bytes,
                mimeType = mimeType,
                jwt = session.supabaseJwt
            ).getOrElse { localFallbackUrl }
        } else {
            localFallbackUrl
        }
        return if (resolvedUrl.isBlank()) {
            Result.failure(IllegalArgumentException("نشانی فایل رسانه معتبر نیست."))
        } else {
            Result.success(resolvedUrl)
        }
    }

    suspend fun saveExternalLink(session: PortalAuthSession, link: ExternalLink): Result<Unit> {
        if (link.title.trim().isEmpty()) return Result.failure(IllegalArgumentException("عنوان لینک الزامی است."))
        if (link.url.trim().isEmpty()) return Result.failure(IllegalArgumentException("نشانی URL الزامی است."))
        val id = link.id.ifBlank { "link_${System.currentTimeMillis()}" }
        val clean = link.copy(id = id)
        localExternalLinks.upsertLocal(id, { it.id }, clean)
        return upsertBackendOrFirestore(
            session = session,
            collection = "external_links",
            docId = id,
            permission = "CAMPAIGNS",
            createOnly = link.id.isBlank(),
            fields = mapOf(
                "title" to clean.title.trim().take(160),
                "url" to clean.url.trim().take(800),
                "linkType" to clean.linkType.ifBlank { "WEBSITE" },
                "description" to clean.description.trim().take(1000),
                "categoryId" to clean.categoryId.trim().take(128),
                "imageUrl" to clean.imageUrl.trim().take(500),
                "openMode" to clean.openMode.ifBlank { "IN_APP" },
                "publishDate" to clean.publishDate.trim().take(40),
                "expiresAt" to clean.expiresAt.trim().take(40),
                "active" to clean.active
            )
        )
    }

    private fun eventFieldsMap(clean: MusicEvent): Map<String, Any> = buildMap {
        put("title", clean.title)
        put("description", clean.description)
        put("location", clean.location)
        put("dateText", clean.dateText)
        put("timeText", clean.timeText)
        put("artistsSummary", clean.artistsSummary)
        put("imageUrl", clean.imageUrl)
        put("registrationLink", clean.registrationLink)
        put("videoLink", clean.videoLink)
        put("participantFormHint", clean.participantFormHint)
        put("spectatorFormHint", clean.spectatorFormHint)
        put("status", clean.status)
        put("subtitle", clean.subtitle)
        put("shortDescription", clean.shortDescription)
        put("categoryId", clean.categoryId)
        put("organizer", clean.organizer)
        put("organizationId", clean.organizationId)
        put("startEpochMs", clean.startEpochMs)
        put("endEpochMs", clean.endEpochMs)
        put("publishAtEpochMs", clean.publishAtEpochMs)
        put("timezoneId", clean.timezoneId)
        put("city", clean.city)
        put("fullAddress", clean.fullAddress)
        put("venueNotes", clean.venueNotes)
        put("mapUrl", clean.mapUrl)
        put("organizerPhone", clean.organizerPhone)
        put("supportPhone", clean.supportPhone)
        put("ticketUrl", clean.ticketUrl)
        put("websiteUrl", clean.websiteUrl)
        put("capacityText", clean.capacityText)
        put("attendanceConditions", clean.attendanceConditions)
        put("registrationEnabled", clean.registrationEnabled)
        put("galleryImages", clean.galleryImages)
        put("priorityOrder", clean.priorityOrder)
        put("featuredOnHome", clean.featuredOnHome)
        put("createdBy", clean.createdBy)
        put("updatedBy", clean.updatedBy)
    }

    suspend fun saveEvent(session: PortalAuthSession, event: MusicEvent): Result<Unit> {
        if (event.title.trim().isEmpty()) {
            return Result.failure(IllegalArgumentException("عنوان رویداد الزامی است."))
        }
        val id = event.id.ifBlank { "event_${System.currentTimeMillis()}" }
        val existing = localEvents.value.firstOrNull { it.id == id }
        val isNew = event.id.isBlank() || existing == null
        val normalizedStatus = EventLifecycleStatus.fromRaw(event.status).key

        val permError = runCatching {
            requireAdminSession(session, null)
            if (session.role != UserRole.OWNER) {
                when {
                    isNew -> check(session.hasPermission("EVENTS_CREATE")) {
                        "دسترسی ایجاد رویداد جدید برای حساب شما فعال نیست."
                    }
                    normalizedStatus == EventLifecycleStatus.ARCHIVED.key &&
                        existing?.status != EventLifecycleStatus.ARCHIVED.key -> check(session.hasPermission("EVENTS_DELETE")) {
                        "برای بایگانی یا حذف رویداد، دسترسی مربوطه لازم است."
                    }
                    existing != null &&
                        EventLifecycleStatus.fromRaw(existing.status).key != normalizedStatus -> check(
                        session.hasPermission("EVENTS_PUBLISH") || session.hasPermission("EVENTS_EDIT")
                    ) {
                        "برای تغییر وضعیت انتشار یا لغو رویداد، دسترسی انتشار لازم است."
                    }
                    else -> check(session.hasPermission("EVENTS_EDIT")) {
                        "دسترسی ویرایش رویداد برای حساب شما فعال نیست."
                    }
                }
            }
        }.exceptionOrNull()
        if (permError != null) return Result.failure(permError)

        if (!PosterMediaValidator.isSafePosterUrl(event.imageUrl)) {
            return Result.failure(IllegalArgumentException("نشانی پوستر رویداد معتبر یا ایمن نیست."))
        }
        if (event.galleryImages.any { !PosterMediaValidator.isSafePosterUrl(it) }) {
            return Result.failure(IllegalArgumentException("یکی از تصاویر گالری رویداد معتبر یا ایمن نیست."))
        }
        val linksToCheck = listOf(
            event.registrationLink to "لینک ثبت‌نام",
            event.ticketUrl to "لینک خرید بلیت",
            event.websiteUrl to "نشانی وب‌سایت",
            event.mapUrl to "لینک نقشه مکان",
            event.videoLink to "لینک ویدئو"
        )
        for ((url, label) in linksToCheck) {
            if (!PosterMediaValidator.isSafeOptionalWebUrl(url)) {
                return Result.failure(IllegalArgumentException("$label باید با http یا https آغاز شود."))
            }
        }
        if (event.startEpochMs > 0L && event.endEpochMs > 0L && event.endEpochMs < event.startEpochMs) {
            return Result.failure(IllegalArgumentException("زمان پایان رویداد نمی‌تواند پیش از زمان شروع باشد."))
        }

        val tz = event.timezoneId.trim().ifBlank { "Asia/Tehran" }
        val derivedDate = if (event.startEpochMs > 0L &&
            (event.dateText.isBlank() || (existing != null && existing.startEpochMs != event.startEpochMs))
        ) {
            JalaliCalendar.formatEpochJalaliDate(event.startEpochMs, tz)
        } else {
            event.dateText.trim()
        }
        val derivedTime = if (event.startEpochMs > 0L &&
            (event.timeText.isBlank() || (existing != null && existing.startEpochMs != event.startEpochMs))
        ) {
            JalaliCalendar.formatEpochJalaliTime(event.startEpochMs, tz)
        } else {
            event.timeText.trim()
        }

        val actor = session.username.ifBlank { session.displayName.ifBlank { session.userId } }
        val clean = event.copy(
            id = id,
            title = event.title.trim().take(180),
            subtitle = event.subtitle.trim().take(240),
            shortDescription = event.shortDescription.trim().take(600),
            description = event.description.trim().take(6000),
            categoryId = event.categoryId.trim().ifBlank { "cat_music_nights" }.take(128),
            organizer = event.organizer.trim().take(200),
            organizationId = event.organizationId.trim().take(128),
            location = event.location.trim().take(300),
            city = event.city.trim().ifBlank { "کرمانشاه" }.take(100),
            fullAddress = event.fullAddress.trim().take(500),
            venueNotes = event.venueNotes.trim().take(600),
            mapUrl = event.mapUrl.trim().take(800),
            dateText = derivedDate.take(80),
            timeText = derivedTime.take(40),
            timezoneId = tz.take(64),
            artistsSummary = event.artistsSummary.trim().take(500),
            imageUrl = event.imageUrl.trim().take(800),
            galleryImages = event.galleryImages.map { it.trim().take(800) }.filter { it.isNotEmpty() }.distinct().take(10),
            registrationLink = event.registrationLink.trim().take(800),
            ticketUrl = event.ticketUrl.trim().take(800),
            websiteUrl = event.websiteUrl.trim().take(800),
            videoLink = event.videoLink.trim().take(800),
            organizerPhone = event.organizerPhone.trim().take(60),
            supportPhone = event.supportPhone.trim().take(60),
            capacityText = event.capacityText.trim().take(100),
            attendanceConditions = event.attendanceConditions.trim().take(2000),
            participantFormHint = event.participantFormHint.trim().take(1000),
            spectatorFormHint = event.spectatorFormHint.trim().take(1000),
            status = normalizedStatus,
            priorityOrder = event.priorityOrder.coerceIn(0L, 10000L),
            createdBy = existing?.createdBy?.ifBlank { actor } ?: event.createdBy.ifBlank { actor },
            updatedBy = actor
        )
        localEvents.upsertLocal(id, { it.id }, clean)
        val savePerm = if (isNew) "EVENTS_CREATE" else "EVENTS_EDIT"
        val res = upsertBackendOrFirestore(
            session = session,
            collection = "events",
            docId = id,
            permission = savePerm,
            createOnly = isNew,
            fields = eventFieldsMap(clean)
        )
        if (res.isSuccess) {
            community.syncTimersForEvent(clean, session)
            val actionType = when {
                isNew -> "CREATE_EVENT"
                normalizedStatus == EventLifecycleStatus.ARCHIVED.key -> "ARCHIVE_EVENT"
                existing != null && EventLifecycleStatus.fromRaw(existing.status).key != normalizedStatus ->
                    "PUBLISH_OR_STATUS_EVENT"
                existing != null && (existing.startEpochMs != clean.startEpochMs ||
                    existing.endEpochMs != clean.endEpochMs ||
                    existing.dateText != clean.dateText ||
                    existing.timeText != clean.timeText) -> "CHANGE_EVENT_SCHEDULE"
                else -> "UPDATE_EVENT"
            }
            community.recordLocalAudit(
                session = session,
                actionType = actionType,
                targetType = "events",
                targetId = id,
                summary = "$actionType: ${clean.title} (${clean.dateText} ${clean.timeText})"
            )
        }
        return res
    }

    suspend fun cloneEvent(session: PortalAuthSession, sourceEventId: String): Result<MusicEvent> {
        val err = runCatching { requireAdminSession(session, "EVENTS_CREATE") }.exceptionOrNull()
        if (err != null) return Result.failure(err)
        val source = localEvents.value.firstOrNull { it.id == sourceEventId }
            ?: return Result.failure(IllegalArgumentException("رویداد مبدا برای تکثیر یافت نشد."))
        val copyId = "event_${System.currentTimeMillis()}"
        val actor = session.username.ifBlank { session.displayName.ifBlank { session.userId } }
        val cloned = source.copy(
            id = copyId,
            title = "${source.title} (نسخه کپی)".take(180),
            status = EventLifecycleStatus.DRAFT.key,
            featuredOnHome = false,
            priorityOrder = (localEvents.value.maxOfOrNull { it.priorityOrder } ?: 0L) + 1L,
            createdBy = actor,
            updatedBy = actor
        )
        val res = saveEvent(session, cloned)
        return res.map { cloned }
    }

    suspend fun updateEventStatus(
        session: PortalAuthSession,
        eventId: String,
        newStatus: String
    ): Result<Unit> {
        val normalized = EventLifecycleStatus.fromRaw(newStatus).key
        val requiredPerm = if (normalized == EventLifecycleStatus.ARCHIVED.key) "EVENTS_DELETE" else "EVENTS_PUBLISH"
        val err = runCatching { requireAdminSession(session, requiredPerm) }.exceptionOrNull()
        if (err != null) return Result.failure(err)
        val existing = localEvents.value.firstOrNull { it.id == eventId }
            ?: return Result.failure(IllegalArgumentException("رویداد یافت نشد."))
        return saveEvent(session, existing.copy(status = normalized))
    }

    suspend fun reorderEvents(
        session: PortalAuthSession,
        orderedIds: List<String>
    ): Result<Unit> {
        val err = runCatching { requireAdminSession(session, "EVENTS_EDIT") }.exceptionOrNull()
        if (err != null) return Result.failure(err)
        val byId = localEvents.value.associateBy { it.id }
        orderedIds.forEachIndexed { idx, id ->
            val ev = byId[id] ?: return@forEachIndexed
            val updated = ev.copy(priorityOrder = (idx + 1).toLong())
            localEvents.upsertLocal(id, { it.id }, updated)
            runCatching {
                upsertBackendOrFirestore(
                    session = session,
                    collection = "events",
                    docId = id,
                    permission = "EVENTS_EDIT",
                    createOnly = false,
                    fields = mapOf("priorityOrder" to updated.priorityOrder)
                )
            }
        }
        community.recordLocalAudit(session, "REORDER_EVENTS", "events", orderedIds.firstOrNull().orEmpty(), "تغییر اولویت نمایش رویدادها")
        return Result.success(Unit)
    }

    suspend fun updateEventPoster(
        session: PortalAuthSession,
        eventId: String,
        posterUrl: String
    ): Result<Unit> {
        val err = runCatching {
            requireAdminSession(session, null)
            if (session.role != UserRole.OWNER &&
                !session.hasPermission("EVENTS_POSTERS") &&
                !session.hasPermission("EVENTS_EDIT") &&
                !session.hasPermission("EVENTS")
            ) {
                error("دسترسی مدیریت پوستر رویداد برای حساب شما مجاز نیست.")
            }
        }.exceptionOrNull()
        if (err != null) return Result.failure(err)
        if (!PosterMediaValidator.isSafePosterUrl(posterUrl)) {
            return Result.failure(IllegalArgumentException("فرمت یا نشانی پوستر مجاز نیست."))
        }
        val existing = localEvents.value.firstOrNull { it.id == eventId }
            ?: return Result.failure(IllegalArgumentException("رویداد یافت نشد."))
        val updated = existing.copy(
            imageUrl = posterUrl.trim().take(800),
            updatedBy = session.username.ifBlank { session.displayName.ifBlank { session.userId } }
        )
        localEvents.upsertLocal(eventId, { it.id }, updated)
        val res = upsertBackendOrFirestore(
            session = session,
            collection = "events",
            docId = eventId,
            permission = if (session.hasPermission("EVENTS_POSTERS")) "EVENTS_POSTERS" else "EVENTS_EDIT",
            createOnly = false,
            fields = mapOf("imageUrl" to updated.imageUrl, "updatedBy" to updated.updatedBy)
        )
        if (res.isSuccess) {
            community.syncTimersForEvent(updated, session)
            community.recordLocalAudit(
                session = session,
                actionType = "UPDATE_EVENT_POSTER",
                targetType = "events",
                targetId = eventId,
                summary = if (updated.imageUrl.isBlank()) "حذف پوستر رویداد ${updated.title}" else "به‌روزرسانی پوستر رویداد ${updated.title}"
            )
        }
        return res
    }

    suspend fun uploadEventPosterBytes(
        session: PortalAuthSession,
        eventId: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        localFallbackUrl: String
    ): Result<String> {
        val err = runCatching {
            requireAdminSession(session, null)
            if (session.role != UserRole.OWNER &&
                !session.hasPermission("EVENTS_POSTERS") &&
                !session.hasPermission("EVENTS_EDIT") &&
                !session.hasPermission("EVENTS")
            ) {
                error("دسترسی بارگذاری پوستر رویداد برای حساب شما مجاز نیست.")
            }
        }.exceptionOrNull()
        if (err != null) return Result.failure(err)

        val resolvedUrl = if (SupabaseConfig.isSupabaseConfigured() && SupabaseConfig.isValidJwt(session.supabaseJwt)) {
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._\\-]"), "_").ifBlank { "poster.jpg" }
            val objectPath = "event_posters/${eventId.ifBlank { "ev" }}_${System.currentTimeMillis()}_$safeName"
            SupabaseRestClient.uploadDocumentOrImage(
                objectPath = objectPath,
                bytes = bytes,
                mimeType = mimeType,
                jwt = session.supabaseJwt
            ).getOrElse { localFallbackUrl }
        } else {
            localFallbackUrl
        }

        if (!PosterMediaValidator.isSafePosterUrl(resolvedUrl)) {
            return Result.failure(IllegalArgumentException("نشانی نهایی پوستر نامعتبر است."))
        }
        if (eventId.isNotBlank() && localEvents.value.any { it.id == eventId }) {
            updateEventPoster(session, eventId, resolvedUrl).onFailure { return Result.failure(it) }
        }
        return Result.success(resolvedUrl)
    }

    suspend fun saveEventCategory(session: PortalAuthSession, category: EventCategory): Result<Unit> {
        val err = runCatching {
            requireAdminSession(session)
            check(session.role == UserRole.OWNER) { "فقط مالک سامانه مجاز به مدیریت دسته‌بندی‌های رویداد است." }
        }.exceptionOrNull()
        if (err != null) return Result.failure(err)
        if (category.title.trim().isEmpty()) {
            return Result.failure(IllegalArgumentException("عنوان دسته‌بندی رویداد الزامی است."))
        }
        val id = category.id.ifBlank { "evcat_${System.currentTimeMillis()}" }
        val clean = category.copy(
            id = id,
            title = category.title.trim().take(120),
            slug = category.slug.trim().ifBlank { id }.take(100),
            description = category.description.trim().take(600),
            iconKey = category.iconKey.trim().ifBlank { "event" }.take(40),
            sortOrder = category.sortOrder.coerceIn(0L, 1000L)
        )
        localEventCategories.upsertLocal(id, { it.id }, clean)
        val sortedAll = localEventCategories.value.sortedBy { it.sortOrder }
        localEventCategories.value = sortedAll

        val encodedCfg = SupabaseMappers.encodeEventCategoriesForConfig(sortedAll)
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.savePortalConfig(session.token, "mok_event_categories", encodedCfg)
        }
        if (shouldUseDirectSupabase(session)) {
            runCatching {
                SupabaseRestClient.insertRow(
                    table = "event_categories",
                    row = SupabaseRestClient.toSnakeCaseRow(
                        docId = id,
                        fields = mapOf(
                            "title" to clean.title,
                            "slug" to clean.slug,
                            "description" to clean.description,
                            "iconKey" to clean.iconKey,
                            "sortOrder" to clean.sortOrder,
                            "active" to clean.active
                        )
                    ),
                    jwt = session.supabaseJwt,
                    upsertConflictColumn = "id"
                )
            }
        }
        community.recordLocalAudit(
            session = session,
            actionType = "UPDATE_EVENT_CATEGORIES",
            targetType = "event_categories",
            targetId = id,
            summary = "ثبت یا ویرایش دسته‌بندی رویداد: ${clean.title}"
        )
        return Result.success(Unit)
    }

    suspend fun toggleEventCategoryActive(
        session: PortalAuthSession,
        categoryId: String,
        active: Boolean
    ): Result<Unit> {
        val existing = localEventCategories.value.firstOrNull { it.id == categoryId }
            ?: return Result.failure(IllegalArgumentException("دسته‌بندی یافت نشد."))
        return saveEventCategory(session, existing.copy(active = active))
    }

    suspend fun saveWorkshop(session: PortalAuthSession, workshop: Workshop): Result<Unit> {
        if (workshop.title.trim().isEmpty()) return Result.failure(IllegalArgumentException("عنوان کارگاه الزامی است."))
        val id = workshop.id.ifBlank { "ws_${System.currentTimeMillis()}" }
        val clean = workshop.copy(id = id)
        localWorkshops.upsertLocal(id, { it.id }, clean)
        return upsertBackendOrFirestore(
            session = session,
            collection = "workshops",
            docId = id,
            permission = "EVENTS",
            createOnly = workshop.id.isBlank(),
            fields = mapOf(
                "title" to clean.title.trim().take(160),
                "instructor" to clean.instructor.trim().take(120),
                "free" to clean.free,
                "priceText" to clean.priceText.trim().take(80),
                "dateText" to clean.dateText.trim().take(60),
                "timeText" to clean.timeText.trim().take(40),
                "location" to clean.location.trim().take(300),
                "conditions" to clean.conditions.trim().take(1500),
                "description" to clean.description.trim().take(4000),
                "imageUrl" to clean.imageUrl.trim().take(500),
                "registrationLink" to clean.registrationLink.trim().take(800),
                "linkedEventId" to clean.linkedEventId.trim().take(128),
                "capacity" to clean.capacity.trim().take(80),
                "categoryKey" to clean.categoryKey.trim().take(80),
                "active" to clean.active
            )
        )
    }

    suspend fun saveArtist(session: PortalAuthSession, artist: Artist): Result<Unit> {
        if (artist.name.trim().isEmpty()) return Result.failure(IllegalArgumentException("نام هنرمند الزامی است."))
        if (artist.instrument.trim().isEmpty()) return Result.failure(IllegalArgumentException("ساز یا تخصص الزامی است."))
        if (artist.categoryId.trim().isEmpty()) return Result.failure(IllegalArgumentException("دسته‌بندی هنرمند الزامی است."))
        val id = artist.id.ifBlank { "artist_${System.currentTimeMillis()}" }
        val clean = artist.copy(id = id)
        localArtists.upsertLocal(id, { it.id }, clean)
        return upsertBackendOrFirestore(
            session = session,
            collection = "artists",
            docId = id,
            permission = "ARTISTS",
            createOnly = artist.id.isBlank(),
            fields = mapOf(
                "categoryId" to clean.categoryId.trim().take(128),
                "name" to clean.name.trim().take(120),
                "instrument" to clean.instrument.trim().take(120),
                "biography" to clean.biography.trim().take(4000),
                "resume" to clean.resume.trim().take(3000),
                "imageUrl" to clean.imageUrl.trim().take(500),
                "aparatLink" to clean.aparatLink.trim().take(800),
                "socialLinks" to clean.socialLinks.trim().take(800),
                "contactInfo" to clean.contactInfo.trim().take(300),
                "active" to clean.active
            )
        )
    }

    suspend fun saveVenue(session: PortalAuthSession, venue: Venue): Result<Unit> {
        if (venue.name.trim().isEmpty()) return Result.failure(IllegalArgumentException("نام مکان الزامی است."))
        val id = venue.id.ifBlank { "venue_${System.currentTimeMillis()}" }
        val clean = venue.copy(id = id)
        localVenues.upsertLocal(id, { it.id }, clean)
        return upsertBackendOrFirestore(
            session = session,
            collection = "venues",
            docId = id,
            permission = "VENUES",
            createOnly = venue.id.isBlank(),
            fields = mapOf(
                "venueType" to clean.venueType.ifBlank { "HALL" },
                "genreKey" to clean.genreKey.trim().take(80).ifBlank { "intro" },
                "name" to clean.name.trim().take(160),
                "activityType" to clean.activityType.trim().take(160),
                "address" to clean.address.trim().take(400),
                "phone" to clean.phone.trim().take(40),
                "capacity" to clean.capacity.trim().take(60),
                "styles" to clean.styles.trim().take(300),
                "upcomingPrograms" to clean.upcomingPrograms.trim().take(2000),
                "description" to clean.description.trim().take(4000),
                "imageUrl" to clean.imageUrl.trim().take(500),
                "registrationLink" to clean.registrationLink.trim().take(800),
                "reservationLink" to clean.reservationLink.trim().take(800),
                "active" to clean.active
            )
        )
    }

    suspend fun saveCampaign(session: PortalAuthSession, campaign: Campaign): Result<Unit> {
        if (campaign.title.trim().isEmpty()) return Result.failure(IllegalArgumentException("عنوان پویش الزامی است."))
        val id = campaign.id.ifBlank { "camp_${System.currentTimeMillis()}" }
        val cleanConditions = CampaignRequirementsCodec.stripEncodedBlock(campaign.conditions).trim().take(1500)
        val encodedConditions = CampaignRequirementsCodec.encodeIntoConditions(
            cleanConditions = cleanConditions,
            requirements = campaign.requirements,
            linkedVenueNames = campaign.linkedVenueNames
        ).take(3500)
        val clean = campaign.copy(id = id, conditions = cleanConditions)
        localCampaigns.upsertLocal(id, { it.id }, clean)
        return upsertBackendOrFirestore(
            session = session,
            collection = "campaigns",
            docId = id,
            permission = "CAMPAIGNS",
            createOnly = campaign.id.isBlank(),
            fields = mapOf(
                "title" to clean.title.trim().take(160),
                "colorCategory" to clean.colorCategory.ifBlank { "RED" },
                "ounBaMan" to clean.ounBaMan,
                "summary" to clean.summary.trim().take(500),
                "description" to clean.description.trim().take(4000),
                "goals" to clean.goals.trim().take(2000),
                "conditions" to encodedConditions,
                "imageUrl" to clean.imageUrl.trim().take(500),
                "startDate" to clean.startDate.trim().take(60),
                "endDate" to clean.endDate.trim().take(60),
                "registrationLink" to clean.registrationLink.trim().take(800),
                "participationLink" to clean.participationLink.trim().take(800),
                "contactInfo" to clean.contactInfo.trim().take(300),
                "status" to clean.status.ifBlank { "ACTIVE" }
            )
        )
    }

    suspend fun saveStore(session: PortalAuthSession, store: Store): Result<Unit> {
        if (store.name.trim().isEmpty()) return Result.failure(IllegalArgumentException("نام فروشگاه الزامی است."))
        val id = store.id.ifBlank { "store_${System.currentTimeMillis()}" }
        val clean = store.copy(id = id)
        localStores.upsertLocal(id, { it.id }, clean)
        return upsertBackendOrFirestore(
            session = session,
            collection = "stores",
            docId = id,
            permission = "VENUES",
            createOnly = store.id.isBlank(),
            fields = mapOf(
                "name" to clean.name.trim().take(160),
                "description" to clean.description.trim().take(4000),
                "logoUrl" to clean.logoUrl.trim().take(500),
                "imageUrl" to clean.imageUrl.trim().take(500),
                "address" to clean.address.trim().take(400),
                "phone" to clean.phone.trim().take(40),
                "products" to clean.products.trim().take(2000),
                "services" to clean.services.trim().take(2000),
                "website" to clean.website.trim().take(500),
                "socialLinks" to clean.socialLinks.trim().take(800),
                "active" to clean.active
            )
        )
    }

    private fun normalizeLatinDigits(raw: String): String =
        raw.map { ch ->
            when (ch) {
                in '۰'..'۹' -> ('0' + (ch - '۰'))
                in '٠'..'٩' -> ('0' + (ch - '٠'))
                else -> ch
            }
        }.joinToString("")

    suspend fun updateOwnProfile(
        session: PortalAuthSession,
        firstName: String,
        lastName: String,
        ageGroup: String,
        primaryInstrument: String,
        goalSummary: String,
        profileMeta: Map<String, String> = emptyMap(),
        phone: String? = null,
        nationalId: String? = null,
        position: UserPosition? = null,
        organizationId: String? = null,
        role: UserRole? = null,
        angelsStatus: AngelsStatus? = null,
        avatarUrl: String? = null
    ): Result<PortalAuthSession> {
        if (!session.authenticated || session.isRevoked) {
            return Result.failure(IllegalStateException("ابتدا وارد حساب کاربری خود شوید."))
        }
        if (session.isAdminSession && session.mustChangePassword) {
            return Result.failure(IllegalStateException("ابتدا باید رمز عبور اولیه مدیر تغییر یابد."))
        }
        val cleanFirst = firstName.trim()
        val cleanLast = lastName.trim()
        if (cleanFirst.length < 2 || (!session.isAdminSession && cleanLast.length < 2)) {
            return Result.failure(IllegalArgumentException("نام و نام خانوادگی معتبر وارد کنید."))
        }

        val cleanNationalId = IdentityValidators.normalizeNationalId(
            nationalId ?: profileMeta["nationalId"] ?: session.resolvedNationalId
        )
        if (!session.isAdminSession && !IdentityValidators.isValidIranianNationalId(cleanNationalId)) {
            return Result.failure(IllegalArgumentException("کد ملی معتبر ۱۰ رقمی الزامی است."))
        }
        if (cleanNationalId.isNotEmpty() && !IdentityValidators.isValidIranianNationalId(cleanNationalId)) {
            return Result.failure(IllegalArgumentException("کد ملی واردشده نامعتبر است."))
        }

        val rawPhoneCandidate = phone ?: session.phone
        val cleanPhone = IdentityValidators.normalizeIranianMobile(rawPhoneCandidate)
        if (!session.isAdminSession && cleanPhone == null) {
            return Result.failure(IllegalArgumentException("شماره موبایل معتبر ۱۱ رقمی (با 09) الزامی است."))
        }
        if (phone != null && phone.isNotBlank() && cleanPhone == null) {
            return Result.failure(IllegalArgumentException("شماره تماس باید ۱۱ رقم و با 09 شروع شود."))
        }

        if (!session.isAdminSession) {
            if (role != null && role != session.role) {
                return Result.failure(SecurityException("تغییر سطح کاربری فقط توسط مدیر مجاز است."))
            }
            if (angelsStatus != null && angelsStatus != session.angelsStatus) {
                return Result.failure(SecurityException("تغییر وضعیت عضویت انجلز فقط توسط مدیر مجاز است."))
            }
        } else if (role == UserRole.OWNER && !session.isOwner) {
            return Result.failure(SecurityException("فقط مالک می‌تواند سطح کاربری مالک را تنظیم کند."))
        }

        val mergedMeta = session.profileMeta.toMutableMap().apply {
            putAll(profileMeta)
            remove("nationalId")
            remove("national_id")
            if (avatarUrl != null) {
                val cleanAv = avatarUrl.trim()
                if (cleanAv.isNotEmpty()) put("avatarUrl", cleanAv)
                else {
                    remove("avatarUrl")
                    remove("avatar_url")
                }
            }
        }
        val resolvedAvatar = mergedMeta["avatarUrl"].orEmpty()
            .ifBlank { session.resolvedAvatarUrl }
        val resolvedOrgId = organizationId?.trim() ?: session.organizationId
        val resolvedRole = if (session.isAdminSession && role != null && (session.isOwner || role != UserRole.OWNER)) role else session.role
        val resolvedAngels = if (session.isAdminSession && angelsStatus != null) angelsStatus else session.angelsStatus
        val finalPhone = cleanPhone ?: session.phone
        val missing = IdentityValidators.computeMissingIdentityFields(
            firstName = cleanFirst,
            lastName = cleanLast,
            phone = finalPhone,
            nationalId = cleanNationalId,
            isAdminSession = session.isAdminSession
        )
        val localUpdatedSession = session.copy(
            firstName = cleanFirst,
            lastName = cleanLast,
            displayName = "$cleanFirst $cleanLast".trim().ifBlank { session.displayName },
            displayTitle = if (session.isAdminSession) "$cleanFirst $cleanLast".trim().ifBlank { session.displayTitle } else session.displayTitle,
            phone = finalPhone,
            position = position ?: session.position,
            organizationId = resolvedOrgId,
            managedOrganizationId = if (session.isAdminSession) resolvedOrgId else session.managedOrganizationId,
            role = resolvedRole,
            roleLabel = resolvedRole.persianLabel,
            angelsStatus = resolvedAngels,
            ageGroup = ageGroup.trim(),
            primaryInstrument = primaryInstrument.trim(),
            goalSummary = goalSummary.trim(),
            profileMeta = mergedMeta,
            avatarUrl = resolvedAvatar,
            nationalId = cleanNationalId,
            identityComplete = missing.isEmpty(),
            missingIdentityFields = missing
        )

        return if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val remote = AdminAuthClient.updateOwnProfile(
                token = session.token,
                firstName = cleanFirst,
                lastName = cleanLast,
                ageGroup = ageGroup,
                primaryInstrument = primaryInstrument,
                goalSummary = goalSummary,
                profileMeta = mergedMeta,
                phone = finalPhone.takeIf { it.isNotBlank() },
                nationalId = cleanNationalId.takeIf { it.isNotBlank() },
                position = position?.key,
                organizationId = organizationId,
                role = if (session.isAdminSession) resolvedRole.backendValue else null,
                angelsStatus = if (session.isAdminSession) resolvedAngels.key else null
            )
            remote.fold(
                onSuccess = { updated ->
                    Result.success(
                        updated.copy(
                            avatarUrl = updated.resolvedAvatarUrl.ifBlank { resolvedAvatar },
                            nationalId = updated.resolvedNationalId.ifBlank { cleanNationalId },
                            profilePhotos = if (updated.profilePhotos.isNotEmpty()) updated.profilePhotos else session.profilePhotos
                        )
                    )
                },
                onFailure = { err ->
                    val httpErr = err as? BackendHttpException
                    val isLegacyUserRequired = session.isAdminSession && (
                        httpErr?.errorCode.equals("USER_REQUIRED", ignoreCase = true) ||
                            (httpErr?.statusCode == 400 && (httpErr.message?.contains("فقط برای حساب کاربری") == true || httpErr.message?.contains("فقط از طریق حساب کاربری") == true))
                        )
                    if (isLegacyUserRequired) {
                        // Persist admin profile via portal config fallback when remote backend is on an older build.
                        runCatching {
                            val profileObj = org.json.JSONObject().apply {
                                put("username", session.username.ifBlank { session.userId })
                                put("firstName", cleanFirst)
                                put("lastName", cleanLast)
                                put("phone", localUpdatedSession.phone)
                                put("position", localUpdatedSession.position.key)
                                put("organizationId", resolvedOrgId)
                                put("role", resolvedRole.backendValue)
                                put("angelsStatus", resolvedAngels.key)
                                put("ageGroup", localUpdatedSession.ageGroup)
                                put("primaryInstrument", localUpdatedSession.primaryInstrument)
                                put("goalSummary", localUpdatedSession.goalSummary)
                                put("avatarUrl", resolvedAvatar)
                                put("profileMeta", org.json.JSONObject(mergedMeta))
                            }
                            AdminAuthClient.savePortalConfig(
                                token = session.token,
                                key = "mok_admin_profiles",
                                value = org.json.JSONObject().put(session.username.ifBlank { session.userId }, profileObj)
                            )
                        }
                        Result.success(localUpdatedSession)
                    } else {
                        Result.failure(err)
                    }
                }
            )
        } else if (!session.isAdminSession && SupabaseConfig.isSupabaseConfigured() && SupabaseConfig.isValidJwt(session.supabaseJwt)) {
            SupabaseAuthClient.updateOwnProfile(
                session = session,
                firstName = cleanFirst,
                lastName = cleanLast,
                ageGroup = ageGroup,
                primaryInstrument = primaryInstrument,
                goalSummary = goalSummary,
                profileMeta = mergedMeta,
                phone = cleanPhone,
                nationalId = cleanNationalId,
                position = position?.key,
                organizationId = organizationId
            ).map { updated -> updated.copy(avatarUrl = resolvedAvatar) }
        } else {
            Result.success(localUpdatedSession)
        }
    }

    suspend fun adminUpdateUserProfile(
        session: PortalAuthSession,
        targetUserIdOrPhone: String,
        firstName: String,
        lastName: String,
        phone: String? = null,
        nationalId: String? = null,
        position: UserPosition? = null,
        organizationId: String? = null,
        role: UserRole? = null,
        angelsStatus: AngelsStatus? = null,
        ageGroup: String? = null,
        primaryInstrument: String? = null,
        goalSummary: String? = null
    ): Result<PortalAuthSession> {
        return try {
            requireAdminSession(session, "USERS")
            val cleanNationalId = nationalId?.let { IdentityValidators.normalizeNationalId(it) }
            if (cleanNationalId != null && cleanNationalId.isNotEmpty() && !IdentityValidators.isValidIranianNationalId(cleanNationalId)) {
                return Result.failure(IllegalArgumentException("کد ملی باید دقیقاً ۱۰ رقم معتبر باشد."))
            }
            val cleanPhone = phone?.let {
                if (it.isBlank()) "" else IdentityValidators.normalizeIranianMobile(it)
                    ?: return Result.failure(IllegalArgumentException("شماره تماس باید ۱۱ رقم و با 09 شروع شود."))
            }
            val updatedSession = if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
                AdminAuthClient.adminUpdateUserProfile(
                    token = session.token,
                    targetUserIdOrPhone = targetUserIdOrPhone,
                    firstName = firstName,
                    lastName = lastName,
                    phone = cleanPhone,
                    nationalId = cleanNationalId,
                    position = position?.key,
                    organizationId = organizationId,
                    role = role?.backendValue,
                    angelsStatus = angelsStatus?.key,
                    ageGroup = ageGroup,
                    primaryInstrument = primaryInstrument,
                    goalSummary = goalSummary
                ).getOrThrow()
            } else {
                community.updateUserRoleAndAngels(
                    session = session,
                    targetUserId = targetUserIdOrPhone,
                    newRole = role,
                    newAngelsStatus = angelsStatus,
                    managedOrganizationId = organizationId
                ).getOrThrow()
                PortalAuthSession(
                    authenticated = true,
                    userId = targetUserIdOrPhone,
                    firstName = firstName.trim(),
                    lastName = lastName.trim(),
                    displayName = "$firstName $lastName".trim(),
                    phone = cleanPhone.orEmpty(),
                    position = position ?: UserPosition.PUBLIC,
                    organizationId = organizationId.orEmpty(),
                    role = role ?: UserRole.USER,
                    roleLabel = (role ?: UserRole.USER).persianLabel,
                    angelsStatus = angelsStatus ?: AngelsStatus.NONE,
                    nationalId = cleanNationalId.orEmpty()
                )
            }
            community.refreshPortalExpansionData(session)
            Result.success(updatedSession)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchOwnProfilePhotos(session: PortalAuthSession): Result<AdminAuthClient.ProfilePhotosResult> {
        if (!session.authenticated || session.token.isBlank()) {
            return Result.success(
                AdminAuthClient.ProfilePhotosResult(
                    photos = session.profilePhotos,
                    avatarUrl = session.resolvedAvatarUrl
                )
            )
        }
        return if (AdminAuthClient.isConfigured()) {
            AdminAuthClient.fetchProfilePhotos(token = session.token, userIdOrMe = "me")
        } else {
            Result.success(
                AdminAuthClient.ProfilePhotosResult(
                    photos = session.profilePhotos,
                    avatarUrl = session.resolvedAvatarUrl
                )
            )
        }
    }

    suspend fun addOwnProfilePhoto(
        session: PortalAuthSession,
        fileName: String,
        processed: ProcessedProfileImage,
        setAsPrimary: Boolean
    ): Result<AdminAuthClient.ProfilePhotosResult> {
        if (!session.authenticated) {
            return Result.failure(IllegalStateException("ابتدا وارد حساب کاربری خود شوید."))
        }
        if (session.profilePhotos.size >= 5) {
            return Result.failure(IllegalArgumentException("حداکثر ۵ تصویر پروفایل برای هر حساب مجاز است."))
        }
        return if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.addProfilePhoto(
                token = session.token,
                fileName = fileName,
                mimeType = processed.mimeType,
                fullBase64 = processed.fullBase64,
                thumbBase64 = processed.thumbBase64,
                thumbMimeType = processed.thumbMimeType,
                width = processed.width,
                height = processed.height,
                setAsPrimary = setAsPrimary
            )
        } else {
            val shouldBePrimary = setAsPrimary || session.profilePhotos.isEmpty()
            val newPhoto = ProfilePhotoItem(
                id = "local_photo_${System.currentTimeMillis()}",
                userId = session.userId,
                imageUrl = processed.fullDataUri,
                thumbnailUrl = "data:image/jpeg;base64,${processed.thumbBase64}",
                mimeType = processed.mimeType,
                width = processed.width,
                height = processed.height,
                sizeBytes = processed.fullBytes.size.toLong(),
                sortOrder = session.profilePhotos.size,
                isPrimary = shouldBePrimary
            )
            val updatedList = if (shouldBePrimary) {
                session.profilePhotos.map { it.copy(isPrimary = false) } + newPhoto
            } else {
                session.profilePhotos + newPhoto
            }
            Result.success(
                AdminAuthClient.ProfilePhotosResult(
                    photos = updatedList,
                    avatarUrl = updatedList.firstOrNull { it.isPrimary }?.imageUrl ?: newPhoto.imageUrl
                )
            )
        }
    }

    suspend fun replaceOwnProfilePhoto(
        session: PortalAuthSession,
        photoId: String,
        fileName: String,
        processed: ProcessedProfileImage
    ): Result<AdminAuthClient.ProfilePhotosResult> {
        if (!session.authenticated) {
            return Result.failure(IllegalStateException("ابتدا وارد حساب کاربری خود شوید."))
        }
        return if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.replaceProfilePhoto(
                token = session.token,
                photoId = photoId,
                fileName = fileName,
                mimeType = processed.mimeType,
                fullBase64 = processed.fullBase64,
                thumbBase64 = processed.thumbBase64,
                thumbMimeType = processed.thumbMimeType,
                width = processed.width,
                height = processed.height
            )
        } else {
            val updatedList = session.profilePhotos.map { item ->
                if (item.id == photoId) {
                    item.copy(
                        imageUrl = processed.fullDataUri,
                        thumbnailUrl = "data:image/jpeg;base64,${processed.thumbBase64}",
                        width = processed.width,
                        height = processed.height,
                        sizeBytes = processed.fullBytes.size.toLong()
                    )
                } else item
            }
            Result.success(
                AdminAuthClient.ProfilePhotosResult(
                    photos = updatedList,
                    avatarUrl = updatedList.firstOrNull { it.isPrimary }?.imageUrl ?: session.resolvedAvatarUrl
                )
            )
        }
    }

    suspend fun setPrimaryOwnProfilePhoto(
        session: PortalAuthSession,
        photoId: String
    ): Result<AdminAuthClient.ProfilePhotosResult> {
        if (!session.authenticated) {
            return Result.failure(IllegalStateException("ابتدا وارد حساب کاربری خود شوید."))
        }
        return if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.setPrimaryProfilePhoto(token = session.token, photoId = photoId)
        } else {
            val updatedList = session.profilePhotos.map { it.copy(isPrimary = it.id == photoId) }
            Result.success(
                AdminAuthClient.ProfilePhotosResult(
                    photos = updatedList,
                    avatarUrl = updatedList.firstOrNull { it.isPrimary }?.imageUrl ?: session.resolvedAvatarUrl
                )
            )
        }
    }

    suspend fun deleteOwnProfilePhoto(
        session: PortalAuthSession,
        photoId: String
    ): Result<AdminAuthClient.ProfilePhotosResult> {
        if (!session.authenticated) {
            return Result.failure(IllegalStateException("ابتدا وارد حساب کاربری خود شوید."))
        }
        return if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.deleteProfilePhoto(token = session.token, photoId = photoId)
        } else {
            val remaining = session.profilePhotos.filterNot { it.id == photoId }
                .mapIndexed { idx, item -> item.copy(sortOrder = idx) }
            val adjusted = if (remaining.isNotEmpty() && remaining.none { it.isPrimary }) {
                remaining.mapIndexed { idx, item -> item.copy(isPrimary = idx == 0) }
            } else {
                remaining
            }
            Result.success(
                AdminAuthClient.ProfilePhotosResult(
                    photos = adjusted,
                    avatarUrl = adjusted.firstOrNull { it.isPrimary }?.imageUrl.orEmpty()
                )
            )
        }
    }

    suspend fun submitStudentOnboarding(
        session: PortalAuthSession,
        data: StudentOnboardingData,
        isPartial: Boolean
    ): Result<PortalAuthSession> {
        val cleanFirst = data.firstName.trim()
        val cleanLast = data.lastName.trim()
        val cleanPhone = data.phone.trim().ifBlank { session.phone.trim() }
        if (cleanFirst.isEmpty() || cleanLast.isEmpty()) {
            return Result.failure(IllegalArgumentException("نام و نام خانوادگی دانش‌آموز الزامی است."))
        }
        val statusLabel = if (isPartial) "ناقص / در انتظار تکمیل" else "تکمیل‌شده"
        val updatedMeta = session.profileMeta.toMutableMap().apply {
            put("student_onboarding_status", if (isPartial) "PARTIAL" else "COMPLETED")
            put("student_grade", data.gradeLevel.trim())
            put("student_school", data.schoolName.trim())
            put("student_knows_music", when (data.knowsMusic) {
                true -> "YES"
                false -> "NO"
                null -> "UNSET"
            })
            if (data.specialtyInstrument.isNotBlank()) put("student_instrument", data.specialtyInstrument.trim())
            if (data.wantsToLearn != null) put("student_wants_to_learn", if (data.wantsToLearn) "YES" else "NO")
            if (cleanPhone.isNotBlank()) put("student_phone", cleanPhone)
            if (data.wantsAmbassador != null) put("student_ambassador_interest", if (data.wantsAmbassador) "YES" else "NO")
            put("student_completed_at", data.completedAtText.ifBlank { "هم‌اکنون" })
        }
        val nextRole = when {
            session.isAdminSession -> session.role
            session.role == UserRole.AMBASSADOR -> session.role
            else -> UserRole.STUDENT
        }
        val fullName = "$cleanFirst $cleanLast".trim()
        val goalDesc = buildString {
            appendLine("وضعیت ثبت‌نام دانش‌آموزی: $statusLabel")
            appendLine("پایه تحصیلی: ${data.gradeLevel.ifBlank { "-" }}")
            appendLine("مدرسه: ${data.schoolName.ifBlank { "-" }}")
            appendLine("آشنایی با موسیقی: ${when (data.knowsMusic) { true -> "بله"; false -> "خیر"; null -> "نامشخص" }}")
            if (data.specialtyInstrument.isNotBlank()) appendLine("ساز تخصصی/مورد علاقه: ${data.specialtyInstrument}")
            if (data.wantsToLearn != null) appendLine("علاقه به یادگیری: ${if (data.wantsToLearn) "بله" else "خیر"}")
            if (data.wantsAmbassador != null) append("علاقه به سفیر مدرسه: ${if (data.wantsAmbassador) "بله" else "خیر"}")
        }.trim()

        val id = "req_stu_${System.currentTimeMillis()}"
        val req = UserRequest(
            id = id,
            userId = session.userId.ifBlank { "student_$cleanPhone" },
            userName = fullName,
            phone = cleanPhone.ifBlank { "ثبت‌نام دانش‌آموزی" },
            requestType = "STUDENT_ONBOARDING",
            targetTitle = "ثبت‌نام هوشمند دانش‌آموز (${data.schoolName.ifBlank { "MOK" }})",
            description = goalDesc,
            participantRole = if (isPartial) "STUDENT_PARTIAL" else "STUDENT_COMPLETE",
            instrument = data.specialtyInstrument.trim(),
            status = if (isPartial) "NEEDS_INFO" else "NEW",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        localRequests.upsertLocal(id, { it.id }, req)

        val updatedSession = if (session.authenticated && !session.isAdminSession) {
            val remoteRes = updateOwnProfile(
                session = session,
                firstName = cleanFirst,
                lastName = cleanLast,
                ageGroup = data.gradeLevel.ifBlank { session.ageGroup },
                primaryInstrument = data.specialtyInstrument.ifBlank { session.primaryInstrument },
                goalSummary = goalDesc.take(400),
                profileMeta = updatedMeta
            ).getOrElse { session }
            if (shouldUseDirectSupabase(session)) {
                runCatching {
                    SupabaseRestClient.insertRow(
                        table = "user_requests",
                        row = SupabaseRestClient.toSnakeCaseRow(
                            docId = id,
                            fields = mapOf(
                                "userId" to req.userId,
                                "userName" to req.userName,
                                "phone" to req.phone,
                                "requestType" to "STUDENT_ONBOARDING",
                                "targetTitle" to req.targetTitle,
                                "description" to req.description,
                                "participantRole" to req.participantRole,
                                "instrument" to req.instrument,
                                "status" to req.status
                            )
                        ),
                        jwt = session.supabaseJwt
                    )
                }
            }
            remoteRes.copy(
                firstName = cleanFirst,
                lastName = cleanLast,
                displayName = fullName,
                phone = cleanPhone.ifBlank { remoteRes.phone },
                role = nextRole,
                roleLabel = nextRole.persianLabel,
                studentVerified = !isPartial,
                profileMeta = updatedMeta
            )
        } else {
            session.copy(
                firstName = cleanFirst,
                lastName = cleanLast,
                displayName = fullName.ifBlank { session.displayName },
                phone = cleanPhone.ifBlank { session.phone },
                role = nextRole,
                roleLabel = nextRole.persianLabel,
                studentVerified = !isPartial,
                ageGroup = data.gradeLevel.ifBlank { session.ageGroup },
                primaryInstrument = data.specialtyInstrument.ifBlank { session.primaryInstrument },
                goalSummary = goalDesc.take(400),
                profileMeta = updatedMeta
            )
        }
        return Result.success(updatedSession)
    }

    suspend fun submitSmartMembership(
        session: PortalAuthSession,
        submission: SmartMembershipSubmission
    ): Result<Pair<PortalAuthSession, SmartMembershipSubmission>> {
        val demo = submission.demographics
        val validationError = demo.validateForCategory(submission.category)
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }

        val nowMs = ServerClock.nowMs()
        val nowTs = Timestamp.now()
        val submittedAtText = JalaliCalendar.formatTimestamp(nowTs)
        val evaluation = SmartAccessEngine.evaluate(submission.answers)
        val cleanPhone = demo.normalizedPhone()
        val cleanAge = demo.normalizedAge()
        val resolvedUserId = session.userId.ifBlank { "smart_$cleanPhone" }
        val normalizedSubmission = submission.copy(
            userId = resolvedUserId,
            demographics = demo.copy(
                firstName = demo.firstName.trim(),
                lastName = demo.lastName.trim(),
                phone = cleanPhone,
                age = cleanAge,
                gender = demo.gender.trim(),
                schoolGrade = demo.schoolGrade.trim(),
                degreeLevel = demo.degreeLevel.trim(),
                studyMajor = demo.studyMajor.trim(),
                universityName = demo.universityName.trim(),
                educationLevel = demo.educationLevel.trim()
            ),
            instrumentName = submission.instrumentName.trim(),
            musicStyle = submission.musicStyle.trim(),
            activatedSections = evaluation.activatedSections,
            submittedAtText = submittedAtText,
            submittedAtEpochMs = nowMs,
            membershipStatus = submission.membershipStatus.ifBlank { "ACTIVE" }
        )

        val updatedMeta = SmartAccessEngine.mergeIntoProfileMeta(
            existingMeta = session.profileMeta,
            submission = normalizedSubmission
        )
        val adminReport = SmartAccessEngine.buildAdminSummaryDescription(normalizedSubmission)
        val id = "req_smart_${normalizedSubmission.category.key.lowercase()}_$nowMs"
        val req = UserRequest(
            id = id,
            userId = resolvedUserId,
            userName = normalizedSubmission.demographics.fullName,
            phone = cleanPhone,
            requestType = "SMART_MEMBERSHIP",
            targetTitle = "پروفایل هوشمند عضویت • ${normalizedSubmission.category.titleFa}",
            description = adminReport,
            participantRole = "SMART_MEMBERSHIP_${normalizedSubmission.category.key}",
            instrument = normalizedSubmission.instrumentAndStyleSummary,
            organizationId = normalizedSubmission.category.organizationId,
            status = "NEW",
            createdAt = nowTs,
            updatedAt = nowTs
        )
        localRequests.upsertLocal(id, { it.id }, req)

        val ageGroupLabel = when (normalizedSubmission.category) {
            SmartMembershipCategory.STUDENT -> normalizedSubmission.demographics.schoolGrade
            SmartMembershipCategory.UNIVERSITY -> normalizedSubmission.demographics.degreeLevel
            else -> "${normalizedSubmission.demographics.age} سال"
        }.ifBlank { session.ageGroup }

        val primaryInstrumentLabel = normalizedSubmission.instrumentAndStyleSummary
            .ifBlank { session.primaryInstrument }

        // Persist into Supabase/AdminAuth backend without auto-registering user into any club or portal
        val updatedSession = if (session.authenticated && !session.isAdminSession) {
            val remoteRes = updateOwnProfile(
                session = session,
                firstName = normalizedSubmission.demographics.firstName,
                lastName = normalizedSubmission.demographics.lastName,
                ageGroup = ageGroupLabel,
                primaryInstrument = primaryInstrumentLabel,
                goalSummary = adminReport.take(400),
                profileMeta = updatedMeta
            ).getOrElse { session }

            if (shouldUseDirectSupabase(session)) {
                runCatching {
                    SupabaseRestClient.insertRow(
                        table = "user_requests",
                        row = SupabaseRestClient.toSnakeCaseRow(
                            docId = id,
                            fields = mapOf(
                                "userId" to req.userId,
                                "userName" to req.userName,
                                "phone" to req.phone,
                                "requestType" to normalizeSqlRequestType(req.requestType),
                                "targetTitle" to req.targetTitle,
                                "description" to req.description,
                                "participantRole" to req.participantRole,
                                "instrument" to req.instrument,
                                "organizationId" to req.organizationId,
                                "status" to req.status
                            )
                        ),
                        jwt = session.supabaseJwt
                    )
                }
            }
            remoteRes.copy(
                firstName = normalizedSubmission.demographics.firstName,
                lastName = normalizedSubmission.demographics.lastName,
                displayName = normalizedSubmission.demographics.fullName,
                phone = cleanPhone.ifBlank { remoteRes.phone },
                ageGroup = ageGroupLabel,
                primaryInstrument = primaryInstrumentLabel,
                goalSummary = adminReport.take(400),
                profileMeta = updatedMeta
            )
        } else {
            if (SupabaseConfig.isSupabaseConfigured() && SupabaseConfig.isValidJwt(session.supabaseJwt)) {
                runCatching {
                    SupabaseRestClient.insertRow(
                        table = "user_requests",
                        row = SupabaseRestClient.toSnakeCaseRow(
                            docId = id,
                            fields = mapOf(
                                "userId" to req.userId,
                                "userName" to req.userName,
                                "phone" to req.phone,
                                "requestType" to normalizeSqlRequestType(req.requestType),
                                "targetTitle" to req.targetTitle,
                                "description" to req.description,
                                "participantRole" to req.participantRole,
                                "instrument" to req.instrument,
                                "organizationId" to req.organizationId,
                                "status" to req.status
                            )
                        ),
                        jwt = session.supabaseJwt
                    )
                }
            }
            session.copy(
                firstName = normalizedSubmission.demographics.firstName.ifBlank { session.firstName },
                lastName = normalizedSubmission.demographics.lastName.ifBlank { session.lastName },
                displayName = normalizedSubmission.demographics.fullName.ifBlank { session.displayName },
                phone = cleanPhone.ifBlank { session.phone },
                ageGroup = ageGroupLabel,
                primaryInstrument = primaryInstrumentLabel,
                goalSummary = adminReport.take(400),
                profileMeta = updatedMeta
            )
        }

        // Also mirror request to Firestore if initialized for admin visibility
        db?.let { firestore ->
            runCatching {
                firestore.collection("user_requests").document(id).set(
                    mapOf(
                        "userId" to req.userId,
                        "userName" to req.userName,
                        "phone" to req.phone,
                        "requestType" to req.requestType,
                        "targetTitle" to req.targetTitle,
                        "description" to req.description,
                        "participantRole" to req.participantRole,
                        "instrument" to req.instrument,
                        "organizationId" to req.organizationId,
                        "status" to req.status,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }

        return Result.success(updatedSession to normalizedSubmission)
    }

    fun applyRecoveredRequests(restored: List<UserRequest>) {
        if (restored.isNotEmpty()) {
            localRequests.value = (restored + localRequests.value)
                .distinctByNormalizedId { it.id }
        }
    }

    companion object {
        private fun resolveFirestoreOrNull(context: Context): FirebaseFirestore? {
            val appCtx = context.applicationContext
            if (FirebaseApp.getApps(appCtx).isEmpty()) return null
            return runCatching {
                FirebaseFirestore.getInstance(appCtx.getString(R.string.firestore_database_id))
            }.getOrNull()
        }

        val allowedSqlRequestTypes: Set<String> = setOf(
            "CONTACT", "MEMBERSHIP", "TALENT_PLAN", "ARC_MUSIC",
            "ATLAS", "ANGELS", "SKILL_CENTER",
            "EVENT_PARTICIPANT", "EVENT_SPECTATOR",
            "AMBASSADOR_REFERRAL", "AMBASSADOR_LIAISON", "AMBASSADOR_APPLICATION",
            "WORKSHOP", "CAMPAIGN", "CREATE_ORGANIZATION", "SUGGESTION",
            "POSITION_SPECIALIZED", "POSITION_ATLAS",
            "MUSIC_SERVICE", "BAND_PATH", "MUSIC_CLINIC",
            "STUDENT_ONBOARDING", "CHAIR_ATTENDEE", "CHAIR_SPEAKER", "CHAIR_TOPIC_PROPOSAL",
            "GENERAL"
        )

        fun normalizeSqlRequestType(rawType: String): String {
            val upper = rawType.trim().uppercase()
            val mapped = when (upper) {
                "CLUB_MEMBERSHIP", "SMART_MEMBERSHIP" -> "MEMBERSHIP"
                "WORKSHOP_REG" -> "WORKSHOP"
                "CAMPAIGN_REG" -> "CAMPAIGN"
                "ORG_ATLAS_JOIN" -> "ATLAS"
                "ORG_ANGELS_JOIN" -> "ANGELS"
                else -> upper
            }
            return if (mapped in allowedSqlRequestTypes) mapped else "GENERAL"
        }
    }
}

