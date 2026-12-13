package com.example.data.repository

import com.example.auth.AdminAuthClient
import com.example.data.model.AccessCheckResult
import com.example.data.model.AdminAuditLog
import com.example.data.model.AngelsColorGroup
import com.example.data.model.AngelsStatus
import com.example.data.model.AppNotification
import com.example.data.model.AppUser
import com.example.data.model.BargRizanArchiveVideo
import com.example.data.model.BargRizanComment
import com.example.data.model.BargRizanMonthlyEntry
import com.example.data.model.BlockedUser
import com.example.data.model.BtmoShowcaseConfig
import com.example.data.model.ChairMetaConfig
import com.example.data.model.ChairRegistration
import com.example.data.model.ChairSpeaker
import com.example.data.model.ChatMessage
import com.example.data.model.ChatReport
import com.example.data.model.ChatRoom
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.ClubPublicProgram
import com.example.data.model.ClubSubscriptionConfig
import com.example.data.model.CountdownScope
import com.example.data.model.DebateParticipantRecord
import com.example.data.model.DebateTopicConfig
import com.example.data.model.ElevatorFloor
import com.example.data.model.EventApplicationStatus
import com.example.data.model.EventBannerConfig
import com.example.data.model.EventCalendarEntry
import com.example.data.model.EventCategory
import com.example.data.model.EventParticipationRole
import com.example.data.model.EventRegistrationApplication
import com.example.data.model.EventsRedesignSeedData
import com.example.data.model.EventCountdownTimer
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.FreeThinkingChair
import com.example.data.model.GenreClub
import com.example.data.model.GroupProductionRequest
import com.example.data.model.HomeEventsDisplayConfig
import com.example.data.model.HouseSubscriptionConfig
import com.example.data.model.InstrumentHouse
import com.example.data.model.InternalBanner
import com.example.data.model.ManagedHallBanner
import com.example.data.model.MokAccessPolicy
import com.example.data.model.MokEventKey
import com.example.data.model.MusicClinicProblemAxis
import com.example.data.model.MusicEvent
import com.example.data.model.NewsCategory
import com.example.data.model.NewsComment
import com.example.data.model.NewsPost
import com.example.data.model.NewsSeedData
import com.example.data.model.NotableMember
import com.example.data.model.NotableMemberSector
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.OunBaManConfig
import com.example.data.model.OunBaManNeedItem
import com.example.data.model.OunBaManNeedStatus
import com.example.data.model.OunBaManViewpoint
import com.example.data.model.PortalAuthSession
import com.example.data.model.PositionConfig
import com.example.data.model.ProductItem
import com.example.data.model.RegistrationFormConfig
import com.example.data.model.SeedData
import com.example.data.model.SocialLinkItem
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.SuggestionCategory
import com.example.data.model.SuggestionItem
import com.example.data.model.SuggestionStatus
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.data.model.TimerDisplayPlacement
import com.example.data.model.UserPosition
import com.example.data.model.UserRole
import com.example.data.model.distinctByNormalizedId
import com.example.data.model.normalizeOunBaManHeroTitle
import com.example.data.supabase.SupabaseCatalogSnapshot
import com.example.data.supabase.SupabaseConfig
import com.example.data.supabase.SupabaseMappers
import com.example.data.supabase.SupabaseRealtimeEvent
import com.example.data.supabase.SupabaseRestClient
import com.example.util.JalaliCalendar
import com.example.util.PosterMediaValidator
import com.example.util.ServerClock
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

class BtmoCommunityRepository(
    private val db: FirebaseFirestore?
) {
    private val localOrganizations = MutableStateFlow(SeedData.defaultOrganizations)
    private val localFloors = MutableStateFlow(SeedData.defaultFloors)
    private val localPositions = MutableStateFlow(SeedData.defaultPositions)
    private val localSocialLinks = MutableStateFlow(SeedData.defaultSocialLinks)
    private val localHouses = MutableStateFlow(SeedData.defaultHouses)
    private val localClubs = MutableStateFlow(SeedData.defaultClubs)
    private val localProducts = MutableStateFlow(SeedData.defaultProducts)
    private val localChatRooms = MutableStateFlow(SeedData.defaultChatRooms)
    private val localChatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val localChatReports = MutableStateFlow<List<ChatReport>>(emptyList())
    private val localBlockedUsers = MutableStateFlow<List<BlockedUser>>(emptyList())
    private val localRuleAcceptedUserIds = MutableStateFlow<Set<String>>(emptySet())
    private val localGroupProductions = MutableStateFlow<List<GroupProductionRequest>>(emptyList())
    private val localUsers = MutableStateFlow<List<AppUser>>(emptyList())
    private val localOrgMemberships = MutableStateFlow<List<OrganizationMembershipItem>>(emptyList())
    private val localTickets = MutableStateFlow<List<SupportTicket>>(emptyList())
    private val localTicketMessages = MutableStateFlow<List<SupportTicketMessage>>(emptyList())
    private val localNotifications = MutableStateFlow<List<AppNotification>>(emptyList())
    private val localOunBaManConfig = MutableStateFlow(SeedData.defaultOunBaManConfig)
    private val localRegFormConfig = MutableStateFlow(SeedData.defaultRegistrationFormConfig)
    private val localNewsPosts = MutableStateFlow(NewsSeedData.defaultNewsPosts)
    private val localNewsComments = MutableStateFlow<List<NewsComment>>(emptyList())
    private val localInternalBanners = MutableStateFlow(SeedData.defaultInternalBanners)
    private val localBargRizanEntries = MutableStateFlow(SeedData.defaultBargRizanEntries)
    private val localBargRizanComments = MutableStateFlow(SeedData.defaultBargRizanComments)
    private val localNotableMembers = MutableStateFlow<List<NotableMember>>(emptyList())
    private val localSuggestions = MutableStateFlow<List<SuggestionItem>>(emptyList())
    private val localEventTimers = MutableStateFlow(SeedData.defaultEventCountdownTimers)
    private val localHomeEventsDisplayConfig = MutableStateFlow(SeedData.defaultHomeEventsDisplayConfig)
    private val localFreeThinkingChairs = MutableStateFlow(SeedData.defaultFreeThinkingChairs)
    private val localChairMeta = MutableStateFlow<List<ChairMetaConfig>>(emptyList())
    private val localChairRegistrations = MutableStateFlow<List<ChairRegistration>>(emptyList())
    private val localClubPublicPrograms = MutableStateFlow(SeedData.defaultClubPublicPrograms)
    private val localMusicClinicProblems = MutableStateFlow(SeedData.defaultMusicClinicProblems)
    private val localHouseSubscriptionConfigs = MutableStateFlow(SeedData.defaultHouseSubscriptionConfigs)
    private val localClubSubscriptionConfigs = MutableStateFlow(SeedData.defaultClubSubscriptionConfigs)
    private val localSpaceMemberships = MutableStateFlow<List<SpaceSubscriptionMember>>(emptyList())
    private val localClubExecutiveRequests = MutableStateFlow<List<ClubExecutiveRequest>>(emptyList())
    private val localManagedHallBanners = MutableStateFlow(SeedData.defaultManagedHallBanners)
    private val localBtmoShowcaseConfig = MutableStateFlow(SeedData.defaultBtmoShowcaseConfig)
    private val localBargRizanVideos = MutableStateFlow(SeedData.defaultBargRizanVideos)
    private val localAuditLogs = MutableStateFlow<List<AdminAuditLog>>(emptyList())
    private val localEventBannerConfigs = MutableStateFlow(EventsRedesignSeedData.defaultBannerConfigs)
    private val localEventCalendarEntries = MutableStateFlow(EventsRedesignSeedData.defaultCalendarEntries)
    private val localDebateTopicConfig = MutableStateFlow(EventsRedesignSeedData.defaultDebateTopic)
    private val localDebateParticipants = MutableStateFlow<List<DebateParticipantRecord>>(emptyList())
    private val localOunBaManViewpoints = MutableStateFlow(EventsRedesignSeedData.defaultOunBaManViewpoints)
    private val localOunBaManNeeds = MutableStateFlow(EventsRedesignSeedData.defaultOunBaManNeeds)
    private val localEventRegistrations = MutableStateFlow<List<EventRegistrationApplication>>(emptyList())
    private val localCardThemeConfig = MutableStateFlow(com.example.ui.theme.MokCardThemeConfig())
    private val localChatModeration = MutableStateFlow(com.example.data.model.ChatModerationState())
    private val localOnlinePresence = MutableStateFlow<List<com.example.data.model.OnlinePresenceUser>>(emptyList())
    private val localHallMediaConfigs = MutableStateFlow<Map<String, com.example.data.model.HallMediaConfig>>(emptyMap())
    private val localTeamForumAuthorizedUserIds = MutableStateFlow<Set<String>>(emptySet())
    private val localChatRoomHasMore = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    private fun <T> observeWithFallback(
        path: String,
        query: Query?,
        clazz: Class<T>,
        localFlow: MutableStateFlow<List<T>>
    ): Flow<List<T>> {
        if (query == null) return localFlow
        val remoteFlow: Flow<List<T>> = flow {
            emitAll(
                query.snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                    .catchQuietly(path)
            )
        }
        return combine(remoteFlow, localFlow) { remote, local ->
            if (remote.isNotEmpty()) remote else local
        }
    }

    private fun <T> Flow<List<T>>.catchQuietly(path: String): Flow<List<T>> = flow {
        try {
            collect { emit(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val firestoreError = generateSequence(e as Throwable) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError != null) {
                handleFirestoreError(firestoreError, OperationType.LIST, path)
            }
            emit(emptyList())
        }
    }

    internal fun normalizeOrganizationId(rawOrgId: String): String {
        val clean = rawOrgId.trim()
        return when (clean) {
            "org_independent", "org_external_musicians" -> "org_musicians"
            else -> clean
        }
    }

    private fun normalizeOrganizationItem(org: OrganizationItem): OrganizationItem {
        val normalizedId = normalizeOrganizationId(org.id)
        val normalizedSector = org.resolvedSectorKey()
        val consolidatedName = if (normalizedId == "org_musicians" && (org.name.isBlank() || org.name.trim() == "تشکل نوازندگان")) {
            "تشکل نوازندگان و موزیسین‌های خارج از مجموعه"
        } else {
            org.name
        }
        return org.copy(
            id = normalizedId,
            name = consolidatedName,
            sectorKey = normalizedSector
        )
    }

    internal fun deduplicateOrgMemberships(list: List<OrganizationMembershipItem>): List<OrganizationMembershipItem> {
        val priority = mapOf("APPROVED" to 3, "PENDING" to 2, "REJECTED" to 1)
        val merged = linkedMapOf<String, OrganizationMembershipItem>()
        list.forEach { raw ->
            val normalizedOrgId = normalizeOrganizationId(raw.organizationId)
            val candidate = raw.copy(organizationId = normalizedOrgId)
            val key = "${candidate.userId.trim()}|${normalizedOrgId}|${candidate.trackKey.trim().uppercase()}|${candidate.subUnit.trim()}"
            val prev = merged[key]
            if (prev == null) {
                merged[key] = candidate
            } else {
                val prevPrio = priority[prev.status.trim().uppercase()] ?: 0
                val candPrio = priority[candidate.status.trim().uppercase()] ?: 0
                if (candPrio > prevPrio) merged[key] = candidate
            }
        }
        return merged.values.toList()
    }

    fun observeOrganizations(isEditor: Boolean): Flow<List<OrganizationItem>> {
        val query = if (isEditor) db?.collection("organizations")
        else db?.collection("organizations")?.whereEqualTo("active", true)
        return observeWithFallback("organizations", query, OrganizationItem::class.java, localOrganizations)
            .map { list ->
                list.map(::normalizeOrganizationItem)
                    .distinctByNormalizedId { it.id }
                    .filter { isEditor || it.active }
                    .sortedBy { it.sortOrder }
            }
    }

    fun observeFloors(isEditor: Boolean): Flow<List<ElevatorFloor>> {
        val query = if (isEditor) db?.collection("floors")
        else db?.collection("floors")?.whereEqualTo("active", true)
        return observeWithFallback("floors", query, ElevatorFloor::class.java, localFloors)
            .map { list -> list.filter { isEditor || it.active }.sortedBy { it.floorNumber } }
    }

    fun observePositions(isEditor: Boolean): Flow<List<PositionConfig>> {
        val query = if (isEditor) db?.collection("positions_config")
        else db?.collection("positions_config")?.whereEqualTo("active", true)
        return observeWithFallback("positions_config", query, PositionConfig::class.java, localPositions)
            .map { list -> list.filter { isEditor || it.active }.sortedBy { it.sortOrder } }
    }

    fun observeSocialLinks(isEditor: Boolean): Flow<List<SocialLinkItem>> {
        val query = if (isEditor) db?.collection("social_links")
        else db?.collection("social_links")?.whereEqualTo("active", true)
        return observeWithFallback("social_links", query, SocialLinkItem::class.java, localSocialLinks)
            .map { list -> list.filter { isEditor || it.active }.sortedBy { it.sortOrder } }
    }

    fun observeHouses(isEditor: Boolean): Flow<List<InstrumentHouse>> {
        val query = if (isEditor) db?.collection("houses")
        else db?.collection("houses")?.whereEqualTo("active", true)
        return observeWithFallback("houses", query, InstrumentHouse::class.java, localHouses)
            .map { list -> list.filter { isEditor || it.active }.sortedBy { it.sortOrder } }
    }

    fun observeClubs(isEditor: Boolean): Flow<List<GenreClub>> {
        val query = if (isEditor) db?.collection("clubs")
        else db?.collection("clubs")?.whereEqualTo("active", true)
        return observeWithFallback("clubs", query, GenreClub::class.java, localClubs)
            .map { list -> list.filter { isEditor || it.active }.sortedBy { it.sortOrder } }
    }

    fun observeChatRooms(session: PortalAuthSession): Flow<List<ChatRoom>> {
        if (!session.authenticated) return localChatRooms.map { rooms ->
            rooms.filter { it.active && (it.roomType == "HOUSE" || it.roomType == "CLUB" || it.roomType == "HALL") }
        }
        val query = if (session.canAccessManagementChat) db?.collection("chat_rooms")
        else db?.collection("chat_rooms")?.whereEqualTo("active", true)
        return combine(
            observeWithFallback("chat_rooms", query, ChatRoom::class.java, localChatRooms),
            localChatModeration,
            localTeamForumAuthorizedUserIds
        ) { rooms, mod, teamForumIds ->
            val canAccessTeamForum = MokAccessPolicy.canAccessTeamForum(session, teamForumIds) is AccessCheckResult.Allowed
            var merged = rooms
            if (session.canAccessManagementChat && merged.none { it.id == SeedData.MANAGEMENT_CHAT_ROOM_ID }) {
                merged = listOf(SeedData.defaultChatRooms.first { it.id == SeedData.MANAGEMENT_CHAT_ROOM_ID }) + merged
            }
            if (canAccessTeamForum && merged.none { it.id == SeedData.TEAM_FORUM_ROOM_ID }) {
                merged = listOf(SeedData.defaultChatRooms.first { it.id == SeedData.TEAM_FORUM_ROOM_ID }) + merged
            }
            merged.map { r ->
                if (mod.isRoomDisabled(r.id)) r.copy(active = false) else r
            }.filter { room ->
                when (room.roomType.trim().uppercase()) {
                    "MANAGEMENT" -> session.canAccessManagementChat
                    "TEAM_FORUM" -> canAccessTeamForum
                    "HOUSE", "CLUB", "HALL" -> session.canAccessManagementChat || room.active
                    else -> session.canAccessManagementChat || session.userId in room.memberIds || room.createdBy == session.userId
                }
            }
        }
    }

    fun observeChatMessages(session: PortalAuthSession): Flow<List<ChatMessage>> {
        if (!session.authenticated) return MutableStateFlow(emptyList())
        return combine(
            observeWithFallback("chat_messages", db?.collection("chat_messages"), ChatMessage::class.java, localChatMessages),
            localChatModeration,
            localTeamForumAuthorizedUserIds
        ) { messages, mod, teamForumIds ->
            val canAccessTeamForum = MokAccessPolicy.canAccessTeamForum(session, teamForumIds) is AccessCheckResult.Allowed
            messages
                .filter { it.id !in mod.deletedMessageIds }
                .filter { msg ->
                    (msg.roomId != SeedData.MANAGEMENT_CHAT_ROOM_ID || session.canAccessManagementChat) &&
                        (msg.roomId != SeedData.TEAM_FORUM_ROOM_ID || canAccessTeamForum)
                }
                .map { msg ->
                    val mergedReactions = mod.messageReactions[msg.id]
                    if (mergedReactions != null) msg.copy(reactions = mergedReactions) else msg
                }
        }
    }

    fun observeTeamForumAuthorizedUserIds(): Flow<Set<String>> = localTeamForumAuthorizedUserIds

    fun observeChatRoomHasMore(): Flow<Map<String, Boolean>> = localChatRoomHasMore

    fun observeChatModerationState(): Flow<com.example.data.model.ChatModerationState> = localChatModeration

    fun observeOnlinePresence(): Flow<List<com.example.data.model.OnlinePresenceUser>> = localOnlinePresence

    fun observeHallMediaConfigs(): Flow<Map<String, com.example.data.model.HallMediaConfig>> = localHallMediaConfigs

    fun observeChatReports(session: PortalAuthSession): Flow<List<ChatReport>> {
        if (!session.authenticated) return MutableStateFlow(emptyList())
        val query = if (session.isAdminSession) db?.collection("chat_reports")
        else db?.collection("chat_reports")?.whereEqualTo("reporterId", session.userId)
        return observeWithFallback("chat_reports", query, ChatReport::class.java, localChatReports)
    }

    fun observeBlockedUsers(session: PortalAuthSession): Flow<List<BlockedUser>> {
        if (!session.authenticated) return MutableStateFlow(emptyList())
        val query = db?.collection("blocked_users")?.whereEqualTo("blockerId", session.userId)
        return observeWithFallback("blocked_users", query, BlockedUser::class.java, localBlockedUsers)
            .map { list -> list.filter { it.blockerId == session.userId } }
    }

    fun observeGroupProductions(session: PortalAuthSession): Flow<List<GroupProductionRequest>> {
        if (!session.authenticated) return MutableStateFlow(emptyList())
        val query = if (session.isAdminSession) db?.collection("group_productions")
        else db?.collection("group_productions")?.whereEqualTo("userId", session.userId)
        return observeWithFallback("group_productions", query, GroupProductionRequest::class.java, localGroupProductions)
    }

    fun observeManagedUsers(isAdminOrOwner: Boolean): Flow<List<AppUser>> {
        if (!isAdminOrOwner) return MutableStateFlow(emptyList())
        return observeWithFallback("users", db?.collection("users"), AppUser::class.java, localUsers)
    }

    private fun normalizePhoneForCompare(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw.trim()) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
            .replace(" ", "")
            .replace("-", "")
            .replace(Regex("^\\+98"), "0")
            .replace(Regex("^0098"), "0")
    }

    fun observeOrgMemberships(session: PortalAuthSession): Flow<List<OrganizationMembershipItem>> {
        if (!session.authenticated) return MutableStateFlow(emptyList())
        return localOrgMemberships.map { list ->
            val deduped = deduplicateOrgMemberships(list)
            val sessionPhone = normalizePhoneForCompare(session.phone)
            if (session.isAdminSession) deduped
            else deduped.filter {
                it.userId == session.userId ||
                    (sessionPhone.isNotBlank() && normalizePhoneForCompare(it.userPhone) == sessionPhone)
            }
        }
    }

    fun observeProducts(isEditor: Boolean): Flow<List<ProductItem>> {
        val query = if (isEditor) db?.collection("products")
        else db?.collection("products")?.whereEqualTo("active", true)
        return observeWithFallback("products", query, ProductItem::class.java, localProducts)
            .map { list -> list.filter { isEditor || (it.active && it.published) }.sortedBy { it.sortOrder } }
    }

    fun observeTickets(session: PortalAuthSession): Flow<List<SupportTicket>> {
        if (!session.authenticated) return flowOf(emptyList())
        return localTickets.map { list ->
            if (session.isAdminSession) list else list.filter { it.userId == session.userId }
        }
    }

    fun observeTicketMessages(session: PortalAuthSession): Flow<List<SupportTicketMessage>> {
        if (!session.authenticated) return flowOf(emptyList())
        return localTicketMessages
    }

    fun observeNotifications(session: PortalAuthSession): Flow<List<AppNotification>> =
        combine(localNotifications, localOrgMemberships) { list, memberships ->
            val actorId = if (session.isAdminSession && session.username.isNotBlank()) {
                "admin:${session.username}"
            } else {
                session.userId
            }
            val approvedOrgIds = buildSet {
                if (session.organizationId.isNotBlank()) add(session.organizationId)
                if (session.managedOrganizationId.isNotBlank()) add(session.managedOrganizationId)
                memberships
                    .filter { it.userId == session.userId && it.status.equals("APPROVED", ignoreCase = true) }
                    .forEach { if (it.organizationId.isNotBlank()) add(it.organizationId) }
            }
            val nowMs = System.currentTimeMillis()
            list.filter { n ->
                if (session.isAdminSession) return@filter true
                if (n.status.equals("DRAFT", ignoreCase = true)) return@filter false
                if (n.scheduledAt.isNotBlank()) {
                    val scheduledMs = com.example.util.JalaliCalendar.parseIsoEpochMs(n.scheduledAt)
                    if (scheduledMs != null && scheduledMs > nowMs) return@filter false
                }
                val userOk = n.targetUserId.isBlank() || n.targetUserId == session.userId || n.targetUserId == actorId
                val roleOk = n.targetRole.isBlank() || n.targetRole.equals(session.role.backendValue, ignoreCase = true)
                val orgOk = n.targetOrganizationId.isBlank() || n.targetOrganizationId in approvedOrgIds
                userOk && roleOk && orgOk
            }
        }

    fun observeOunBaManConfig(): Flow<OunBaManConfig> = localOunBaManConfig

    fun observeRegistrationFormConfig(): Flow<RegistrationFormConfig> = localRegFormConfig

    fun observeNewsPosts(isEditor: Boolean): Flow<List<NewsPost>> {
        val query = if (isEditor) db?.collection("news_posts")
        else db?.collection("news_posts")?.whereEqualTo("published", true)
        return observeWithFallback("news_posts", query, NewsPost::class.java, localNewsPosts)
            .map { list ->
                list.filter { isEditor || it.published }
                    .sortedWith(compareByDescending<NewsPost> { it.pinned }.thenBy { it.sortOrder }.thenByDescending { it.createdAt?.seconds ?: 0L })
            }
    }

    fun observeNewsComments(): Flow<List<NewsComment>> =
        observeWithFallback("news_comments", db?.collection("news_comments"), NewsComment::class.java, localNewsComments)

    fun observeInternalBanners(isEditor: Boolean): Flow<List<InternalBanner>> =
        localInternalBanners.map { list ->
            list.filter { isEditor || it.active }.sortedBy { it.sortOrder }
        }

    fun observeBargRizanEntries(isEditor: Boolean): Flow<List<BargRizanMonthlyEntry>> =
        localBargRizanEntries.map { list ->
            if (isEditor) list else list.filter { it.status == "APPROVED" }
        }

    fun observeBargRizanComments(): Flow<List<BargRizanComment>> = localBargRizanComments

    fun observeNotableMembers(isEditor: Boolean): Flow<List<NotableMember>> {
        val query = if (isEditor) db?.collection("notable_members")
        else db?.collection("notable_members")?.whereEqualTo("published", true)
        return observeWithFallback("notable_members", query, NotableMember::class.java, localNotableMembers)
            .map { list ->
                list.filter { isEditor || it.published }
                    .sortedWith(compareByDescending<NotableMember> { it.featured }.thenBy { it.sortOrder }.thenBy { it.fullName })
            }
    }

    fun observeSuggestions(session: PortalAuthSession): Flow<List<SuggestionItem>> {
        val query = if (session.isAdminSession) {
            db?.collection("suggestions")
        } else {
            db?.collection("suggestions")?.whereEqualTo("isPublicFeatured", true)
        }
        return observeWithFallback("suggestions", query, SuggestionItem::class.java, localSuggestions)
            .map { list ->
                list.filter { item ->
                    session.isAdminSession ||
                        (session.authenticated && item.userId == session.userId) ||
                        item.isPublicFeatured
                }.sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
    }

    fun observeEventTimers(isEditor: Boolean): Flow<List<EventCountdownTimer>> {
        val query = if (isEditor) db?.collection("event_countdown_timers")
        else db?.collection("event_countdown_timers")?.whereEqualTo("active", true)
        return observeWithFallback("event_countdown_timers", query, EventCountdownTimer::class.java, localEventTimers)
            .map { list ->
                list.filter { isEditor || it.active }
                    .distinctByNormalizedId { it.id }
                    .sortedBy { it.sortOrder }
            }
    }

    fun observeHomeEventsDisplayConfig(): Flow<HomeEventsDisplayConfig> = localHomeEventsDisplayConfig

    fun observeChairMetaConfigs(): Flow<List<ChairMetaConfig>> = localChairMeta

    fun observeFreeThinkingChairs(isEditor: Boolean): Flow<List<FreeThinkingChair>> {
        val query = if (isEditor) db?.collection("free_thinking_chairs")
        else db?.collection("free_thinking_chairs")?.whereEqualTo("active", true)
        return combine(
            observeWithFallback("free_thinking_chairs", query, FreeThinkingChair::class.java, localFreeThinkingChairs),
            localChairMeta
        ) { list, metaList ->
            val metaById = metaList.associateBy { it.chairId.trim() }
            list.filter { isEditor || it.active }
                .distinctByNormalizedId { it.id }
                .map { chair ->
                    val meta = metaById[chair.id.trim()]
                    if (meta != null) {
                        chair.copy(
                            speakers = meta.speakers,
                            agreeCount = meta.agreeCount,
                            disagreeCount = meta.disagreeCount
                        )
                    } else {
                        chair
                    }
                }
                .sortedBy { it.sortOrder }
        }
    }

    fun observeChairRegistrations(session: PortalAuthSession): Flow<List<ChairRegistration>> {
        if (!session.authenticated && localChairRegistrations.value.isEmpty()) {
            return localChairRegistrations
        }
        return localChairRegistrations.map { list ->
            if (session.isAdminSession && !session.isRevoked) list
            else list.filter { it.userId == session.userId || (session.phone.isNotBlank() && it.phone == session.phone) }
        }
    }

    fun observeClubPublicPrograms(isEditor: Boolean): Flow<List<ClubPublicProgram>> =
        localClubPublicPrograms.map { list ->
            list.filter { isEditor || it.active }
                .distinctByNormalizedId { it.id }
                .sortedBy { it.sortOrder }
        }

    fun observeMusicClinicProblems(isEditor: Boolean): Flow<List<MusicClinicProblemAxis>> =
        localMusicClinicProblems.map { list ->
            list.filter { isEditor || it.active }
                .distinctByNormalizedId { it.id }
                .sortedBy { it.sortOrder }
        }

    fun observeHouseSubscriptionConfigs(): Flow<List<HouseSubscriptionConfig>> =
        localHouseSubscriptionConfigs.map { list -> list.distinctByNormalizedId { it.houseId } }

    fun observeClubSubscriptionConfigs(): Flow<List<ClubSubscriptionConfig>> =
        localClubSubscriptionConfigs.map { list -> list.distinctByNormalizedId { it.clubId } }

    fun observeSpaceMemberships(session: PortalAuthSession): Flow<List<SpaceSubscriptionMember>> =
        localSpaceMemberships.map { list ->
            val distinct = list.distinctByNormalizedId { it.id }
            val sessionPhone = normalizePhoneForCompare(session.phone)
            if (session.isAdminSession && !session.isRevoked) distinct
            else if (!session.authenticated) emptyList()
            else distinct.filter {
                it.userId == session.userId ||
                    (sessionPhone.isNotBlank() && normalizePhoneForCompare(it.phone) == sessionPhone)
            }
        }

    fun observeClubExecutiveRequests(session: PortalAuthSession): Flow<List<ClubExecutiveRequest>> =
        localClubExecutiveRequests.map { list ->
            val distinct = list.distinctByNormalizedId { it.id }
            if (session.isAdminSession && !session.isRevoked) distinct
            else if (!session.authenticated) emptyList()
            else distinct.filter {
                it.userId == session.userId || (session.phone.isNotBlank() && it.phone == session.phone)
            }
        }

    fun observeManagedHallBanners(isEditor: Boolean): Flow<List<ManagedHallBanner>> =
        localManagedHallBanners.map { list ->
            list.filter { isEditor || it.active }
                .distinctByNormalizedId { it.id }
                .sortedBy { it.sortOrder }
        }

    fun observeBtmoShowcaseConfig(): Flow<BtmoShowcaseConfig> = localBtmoShowcaseConfig

    fun observeCardThemeConfig(): Flow<com.example.ui.theme.MokCardThemeConfig> = localCardThemeConfig

    fun applyLocalCardThemeConfig(config: com.example.ui.theme.MokCardThemeConfig) {
        if (config.updatedAtEpochMs >= localCardThemeConfig.value.updatedAtEpochMs) {
            localCardThemeConfig.value = config
        }
    }

    fun observeBargRizanArchiveVideos(isEditor: Boolean): Flow<List<BargRizanArchiveVideo>> =
        localBargRizanVideos.map { list ->
            list.filter { isEditor || it.published }
                .distinctByNormalizedId { it.id }
                .sortedBy { it.sortOrder }
        }

    fun observeAuditLogs(session: PortalAuthSession): Flow<List<AdminAuditLog>> {
        if (!session.isAdminSession || session.role != UserRole.OWNER || session.isRevoked) {
            return flowOf(emptyList())
        }
        return localAuditLogs
    }

    fun observeEventBannerConfigs(isEditor: Boolean): Flow<List<EventBannerConfig>> =
        localEventBannerConfigs.map { list ->
            val byKey = list.associateBy { it.eventKey.uppercase() }
            MokEventKey.entries.mapNotNull { key ->
                val found = byKey[key.key]
                    ?: EventsRedesignSeedData.defaultBannerConfigs.firstOrNull { it.eventKey == key.key }
                    ?: EventBannerConfig(eventKey = key.key)
                if (isEditor || found.active) found else null
            }
        }

    fun observeEventCalendarEntries(isEditor: Boolean): Flow<List<EventCalendarEntry>> =
        localEventCalendarEntries.map { list ->
            list.filter { isEditor || it.active }
                .distinctByNormalizedId { it.id }
                .sortedWith(compareBy<EventCalendarEntry> { it.jalaliYear }.thenBy { it.jalaliMonth }.thenBy { it.jalaliDay })
        }

    fun observeDebateTopicConfig(): Flow<DebateTopicConfig> = localDebateTopicConfig

    fun observeDebateParticipants(session: PortalAuthSession): Flow<List<DebateParticipantRecord>> =
        localDebateParticipants.map { list ->
            list.distinctByNormalizedId { it.id }
                .filter { p ->
                    val isAdmin = session.isAdminSession && !session.isRevoked
                    if (isAdmin) true
                    else p.statusKey == EventApplicationStatus.APPROVED.key ||
                        (session.authenticated && p.userId == session.userId)
                }
        }

    fun observeOunBaManViewpoints(isEditor: Boolean): Flow<List<OunBaManViewpoint>> =
        localOunBaManViewpoints.map { list ->
            list.filter { isEditor || it.approved }
                .distinctByNormalizedId { it.id }
        }

    fun observeOunBaManNeeds(isEditor: Boolean): Flow<List<OunBaManNeedItem>> =
        localOunBaManNeeds.map { list ->
            list.filter { isEditor || it.active }
                .distinctByNormalizedId { it.id }
                .sortedBy { it.sortOrder }
        }

    fun observeEventRegistrations(session: PortalAuthSession): Flow<List<EventRegistrationApplication>> =
        localEventRegistrations.map { list ->
            val distinct = list.distinctByNormalizedId { it.id }
                .sortedByDescending { it.createdAtEpochMs }
            if (session.isAdminSession && !session.isRevoked) {
                distinct
            } else if (!session.authenticated) {
                distinct
            } else {
                distinct.filter {
                    it.applicantUserId == session.userId ||
                        (session.phone.isNotBlank() && it.phone == session.phone) ||
                        it.applicantUserId.isBlank()
                }
            }
        }

    fun applySupabaseCatalogs(snapshot: SupabaseCatalogSnapshot) {
        if (snapshot.organizations.isNotEmpty()) localOrganizations.value = snapshot.organizations.distinctByNormalizedId { it.id }
        if (snapshot.houses.isNotEmpty()) localHouses.value = snapshot.houses.distinctByNormalizedId { it.id }
        if (snapshot.clubs.isNotEmpty()) localClubs.value = snapshot.clubs.distinctByNormalizedId { it.id }
        if (snapshot.floors.isNotEmpty()) localFloors.value = snapshot.floors.distinctByNormalizedId { it.id }
        if (snapshot.positions.isNotEmpty()) localPositions.value = snapshot.positions.distinctByNormalizedId { it.id }
        if (snapshot.socialLinks.isNotEmpty()) localSocialLinks.value = snapshot.socialLinks.distinctByNormalizedId { it.id }
        if (snapshot.products.isNotEmpty()) localProducts.value = snapshot.products.distinctByNormalizedId { it.id }
        if (snapshot.chatRooms.isNotEmpty()) localChatRooms.value = snapshot.chatRooms.distinctByNormalizedId { it.id }
        if (snapshot.newsPosts.isNotEmpty()) localNewsPosts.value = snapshot.newsPosts.distinctByNormalizedId { it.id }
        if (snapshot.newsComments.isNotEmpty()) localNewsComments.value = snapshot.newsComments.distinctByNormalizedId { it.id }
        if (snapshot.internalBanners.isNotEmpty()) localInternalBanners.value = snapshot.internalBanners.distinctByNormalizedId { it.id }
        if (snapshot.bargRizanEntries.isNotEmpty()) localBargRizanEntries.value = snapshot.bargRizanEntries.distinctByNormalizedId { it.id }
        if (snapshot.bargRizanComments.isNotEmpty()) localBargRizanComments.value = snapshot.bargRizanComments.distinctByNormalizedId { it.id }
        if (snapshot.ounBaManConfig != null) {
            localOunBaManConfig.value = snapshot.ounBaManConfig.copy(
                heroTitle = normalizeOunBaManHeroTitle(snapshot.ounBaManConfig.heroTitle)
            )
        }
        if (snapshot.registrationFormConfig != null) localRegFormConfig.value = snapshot.registrationFormConfig
        if (snapshot.notableMembers.isNotEmpty()) localNotableMembers.value = snapshot.notableMembers.distinctByNormalizedId { it.id }
        if (snapshot.publicSuggestions.isNotEmpty()) {
            val existingById = localSuggestions.value.associateBy { it.id.trim() }.toMutableMap()
            snapshot.publicSuggestions.distinctByNormalizedId { it.id }.forEach { s ->
                existingById[s.id.trim()] = s
            }
            localSuggestions.value = existingById.values.toList()
        }
        if (snapshot.eventCountdownTimers.isNotEmpty()) {
            localEventTimers.value = snapshot.eventCountdownTimers.distinctByNormalizedId { it.id }
        }
        if (snapshot.homeEventsDisplayConfig != null) {
            localHomeEventsDisplayConfig.value = snapshot.homeEventsDisplayConfig
        }
        if (snapshot.freeThinkingChairs.isNotEmpty()) {
            localFreeThinkingChairs.value = snapshot.freeThinkingChairs.distinctByNormalizedId { it.id }
        }
        if (snapshot.chairMetaConfigs.isNotEmpty()) {
            localChairMeta.value = snapshot.chairMetaConfigs.distinctByNormalizedId { it.chairId }
        }
        if (snapshot.clubPublicPrograms.isNotEmpty()) {
            localClubPublicPrograms.value = snapshot.clubPublicPrograms.distinctByNormalizedId { it.id }
        }
        if (snapshot.clinicProblems.isNotEmpty()) {
            localMusicClinicProblems.value = normalizeMusicClinicProblems(snapshot.clinicProblems)
        }
        if (snapshot.houseSubscriptionConfigs.isNotEmpty()) {
            localHouseSubscriptionConfigs.value = snapshot.houseSubscriptionConfigs.distinctByNormalizedId { it.houseId }
        }
        if (snapshot.clubSubscriptionConfigs.isNotEmpty()) {
            localClubSubscriptionConfigs.value = snapshot.clubSubscriptionConfigs.distinctByNormalizedId { it.clubId }
        }
        if (snapshot.spaceMemberships.isNotEmpty()) {
            localSpaceMemberships.value = snapshot.spaceMemberships.distinctByNormalizedId { it.id }
        }
        if (snapshot.clubExecutiveRequests.isNotEmpty()) {
            localClubExecutiveRequests.value = snapshot.clubExecutiveRequests.distinctByNormalizedId { it.id }
        }
        if (snapshot.managedHallBanners.isNotEmpty()) {
            localManagedHallBanners.value = snapshot.managedHallBanners.distinctByNormalizedId { it.id }
        }
        if (snapshot.btmoShowcaseConfig != null) {
            localBtmoShowcaseConfig.value = snapshot.btmoShowcaseConfig
        }
        if (snapshot.bargRizanArchiveVideos.isNotEmpty()) {
            localBargRizanVideos.value = snapshot.bargRizanArchiveVideos.distinctByNormalizedId { it.id }
        }
        snapshot.eventBannerConfigs?.takeIf { it.isNotEmpty() }?.let { banners ->
            localEventBannerConfigs.value = mergeBannerConfigsWithDefaults(banners)
        }
        snapshot.eventCalendarEntries?.let { entries ->
            localEventCalendarEntries.value = entries.distinctByNormalizedId { it.id }
        }
        snapshot.debateTopicConfig?.let { cfg ->
            localDebateTopicConfig.value = cfg
        }
        snapshot.debateParticipants?.let { participants ->
            localDebateParticipants.value = participants.distinctByNormalizedId { it.id }
        }
        snapshot.ounBaManViewpoints?.let { viewpoints ->
            localOunBaManViewpoints.value = viewpoints.distinctByNormalizedId { it.id }
        }
        snapshot.ounBaManNeeds?.let { needs ->
            localOunBaManNeeds.value = needs.distinctByNormalizedId { it.id }
        }
        snapshot.eventRegistrations?.let { regs ->
            localEventRegistrations.value = regs.distinctByNormalizedId { it.id }
        }
    }

    fun applyRealtimeEvent(event: SupabaseRealtimeEvent, session: PortalAuthSession) {
        val isDelete = event.eventType.equals("DELETE", ignoreCase = true)
        val record = event.record
        val deletedId = event.oldRecord.optString("id").ifBlank { record.optString("id") }
        when (event.table) {
            "chat_messages" -> {
                if (isDelete && deletedId.isNotBlank()) {
                    localChatMessages.value = localChatMessages.value.filterNot { it.id == deletedId }
                } else {
                    SupabaseMappers.mapChatMessages(JSONArray().put(record)).firstOrNull()?.let { msg ->
                        if (msg.id.isNotBlank()) localChatMessages.upsertLocal(msg.id, { it.id }, msg)
                    }
                }
            }
            "notifications" -> {
                if (isDelete && deletedId.isNotBlank()) {
                    localNotifications.value = localNotifications.value.filterNot { it.id == deletedId }
                } else {
                    SupabaseMappers.mapNotifications(JSONArray().put(record)).firstOrNull()?.let { item ->
                        if (item.id.isNotBlank()) localNotifications.upsertLocal(item.id, { it.id }, item)
                    }
                }
            }
            "support_tickets" -> {
                if (isDelete && deletedId.isNotBlank()) {
                    localTickets.value = localTickets.value.filterNot { it.id == deletedId }
                } else {
                    SupabaseMappers.mapTickets(JSONArray().put(record)).firstOrNull()?.let { ticket ->
                        if (ticket.id.isNotBlank()) localTickets.upsertLocal(ticket.id, { it.id }, ticket)
                    }
                }
            }
            "support_ticket_messages" -> {
                if (isDelete && deletedId.isNotBlank()) {
                    localTicketMessages.value = localTicketMessages.value.filterNot { it.id == deletedId }
                } else {
                    SupabaseMappers.mapTicketMessages(JSONArray().put(record)).firstOrNull()?.let { msg ->
                        if (msg.id.isNotBlank()) localTicketMessages.upsertLocal(msg.id, { it.id }, msg)
                    }
                }
            }
            "news_posts" -> {
                if (isDelete && deletedId.isNotBlank()) {
                    localNewsPosts.value = localNewsPosts.value.filterNot { it.id == deletedId }
                } else {
                    SupabaseMappers.mapNewsPosts(JSONArray().put(record)).firstOrNull()?.let { post ->
                        if (post.id.isNotBlank()) localNewsPosts.upsertLocal(post.id, { it.id }, post)
                    }
                }
            }
            "news_comments" -> {
                if (isDelete && deletedId.isNotBlank()) {
                    localNewsComments.value = localNewsComments.value.filterNot { it.id == deletedId }
                } else {
                    SupabaseMappers.mapNewsComments(JSONArray().put(record)).firstOrNull()?.let { comment ->
                        if (comment.id.isNotBlank()) localNewsComments.upsertLocal(comment.id, { it.id }, comment)
                    }
                }
            }
            "suggestions" -> {
                if (isDelete && deletedId.isNotBlank()) {
                    localSuggestions.value = localSuggestions.value.filterNot { it.id == deletedId }
                } else {
                    SupabaseMappers.mapSuggestionsTable(JSONArray().put(record)).firstOrNull()?.let { item ->
                        val visible = session.isAdminSession ||
                            item.isPublicFeatured ||
                            (session.authenticated && item.userId == session.userId)
                        if (visible && item.id.isNotBlank()) {
                            localSuggestions.upsertLocal(item.id, { it.id }, item)
                        }
                    }
                }
            }
            "event_countdown_timers" -> {
                if (isDelete && deletedId.isNotBlank()) {
                    localEventTimers.value = localEventTimers.value.filterNot { it.id == deletedId }
                } else {
                    SupabaseMappers.mapEventCountdownTimers(JSONArray().put(record)).firstOrNull()?.let { timer ->
                        if (timer.id.isNotBlank()) localEventTimers.upsertLocal(timer.id, { it.id }, timer)
                    }
                }
            }
            "btmo_system_state" -> {
                val stateKey = record.optString("key")
                val stateVal = record.optJSONObject("value")
                if (stateKey == "mok_events_display_config" && stateVal != null) {
                    SupabaseMappers.mapHomeEventsDisplayConfig(stateVal)?.let { cfg ->
                        localHomeEventsDisplayConfig.value = cfg
                    }
                } else if (stateKey == "oun_ba_man_config" && stateVal != null) {
                    SupabaseMappers.mapOunBaManConfig(stateVal)?.let { cfg ->
                        localOunBaManConfig.value = cfg.copy(heroTitle = normalizeOunBaManHeroTitle(cfg.heroTitle))
                    }
                } else if (stateKey == "registration_form_config" && stateVal != null) {
                    SupabaseMappers.mapRegistrationFormConfig(stateVal)?.let { cfg ->
                        localRegFormConfig.value = cfg
                    }
                } else if (stateKey == "mok_club_public_programs" && stateVal != null) {
                    localClubPublicPrograms.value = SupabaseMappers.mapClubPublicPrograms(stateVal)
                } else if (stateKey == "mok_clinic_problems" && stateVal != null) {
                    val mapped = SupabaseMappers.mapMusicClinicProblems(stateVal)
                    if (mapped.isNotEmpty()) localMusicClinicProblems.value = normalizeMusicClinicProblems(mapped)
                } else if (stateKey == "mok_house_subscriptions" && stateVal != null) {
                    val mapped = SupabaseMappers.mapHouseSubscriptionConfigs(stateVal)
                    if (mapped.isNotEmpty()) localHouseSubscriptionConfigs.value = mapped
                } else if (stateKey == "mok_club_subscriptions" && stateVal != null) {
                    val mapped = SupabaseMappers.mapClubSubscriptionConfigs(stateVal)
                    if (mapped.isNotEmpty()) localClubSubscriptionConfigs.value = mapped
                } else if (stateKey == "mok_space_memberships" && stateVal != null) {
                    localSpaceMemberships.value = SupabaseMappers.mapSpaceMemberships(stateVal)
                } else if (stateKey == "mok_club_executive_requests" && stateVal != null) {
                    localClubExecutiveRequests.value = SupabaseMappers.mapClubExecutiveRequests(stateVal)
                } else if (stateKey == "mok_managed_halls" && stateVal != null) {
                    localManagedHallBanners.value = SupabaseMappers.mapManagedHallBanners(stateVal)
                } else if (stateKey == "mok_btmo_showcase" && stateVal != null) {
                    SupabaseMappers.mapBtmoShowcaseConfig(stateVal)?.let { localBtmoShowcaseConfig.value = it }
                } else if (stateKey == "mok_barg_rizan_videos" && stateVal != null) {
                    localBargRizanVideos.value = SupabaseMappers.mapBargRizanArchiveVideos(stateVal)
                } else if (stateKey == "mok_chairs_meta" && stateVal != null) {
                    localChairMeta.value = SupabaseMappers.mapChairMetaConfigs(stateVal)
                } else if (stateKey == "mok_events_banners" && stateVal != null) {
                    val mapped = SupabaseMappers.mapEventBannerConfigs(stateVal)
                    if (mapped.isNotEmpty()) localEventBannerConfigs.value = mergeBannerConfigsWithDefaults(mapped)
                } else if (stateKey == "mok_event_calendar_entries" && stateVal != null) {
                    localEventCalendarEntries.value = SupabaseMappers.mapEventCalendarEntries(stateVal)
                } else if (stateKey == "mok_debate_topic_config" && stateVal != null) {
                    SupabaseMappers.mapDebateTopicConfig(stateVal)?.let { localDebateTopicConfig.value = it }
                } else if (stateKey == "mok_debate_participants" && stateVal != null) {
                    localDebateParticipants.value = SupabaseMappers.mapDebateParticipants(stateVal)
                } else if (stateKey == "mok_oun_ba_man_viewpoints" && stateVal != null) {
                    localOunBaManViewpoints.value = SupabaseMappers.mapOunBaManViewpoints(stateVal)
                } else if (stateKey == "mok_oun_ba_man_needs" && stateVal != null) {
                    localOunBaManNeeds.value = SupabaseMappers.mapOunBaManNeeds(stateVal)
                } else if (stateKey == "mok_event_registrations" && stateVal != null) {
                    localEventRegistrations.value = SupabaseMappers.mapEventRegistrations(stateVal)
                }
            }
            "free_thinking_chairs" -> {
                if (isDelete && deletedId.isNotBlank()) {
                    localFreeThinkingChairs.value = localFreeThinkingChairs.value.filterNot { it.id == deletedId }
                } else {
                    SupabaseMappers.mapFreeThinkingChairs(JSONArray().put(record)).firstOrNull()?.let { chair ->
                        if (chair.id.isNotBlank()) localFreeThinkingChairs.upsertLocal(chair.id, { it.id }, chair)
                    }
                }
            }
            "chair_registrations" -> {
                if (isDelete && deletedId.isNotBlank()) {
                    localChairRegistrations.value = localChairRegistrations.value.filterNot { it.id == deletedId }
                } else {
                    SupabaseMappers.mapChairRegistrations(JSONArray().put(record)).firstOrNull()?.let { reg ->
                        if (reg.id.isNotBlank()) localChairRegistrations.upsertLocal(reg.id, { it.id }, reg)
                    }
                }
            }
        }
    }

    private fun shouldUseDirectSupabase(session: PortalAuthSession): Boolean =
        !(AdminAuthClient.isConfigured() && session.token.isNotBlank()) &&
            SupabaseConfig.isSupabaseConfigured() &&
            SupabaseConfig.isValidJwt(session.supabaseJwt)

    suspend fun refreshAuditLogs(session: PortalAuthSession) {
        if (!session.isAdminSession || session.mustChangePassword || session.role != UserRole.OWNER || session.isRevoked) return
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.listAuditLogs(session.token).onSuccess { logs ->
                if (logs.isNotEmpty()) localAuditLogs.value = logs
            }
        }
        val jwt = session.supabaseJwt
        if (SupabaseConfig.isSupabaseConfigured() && SupabaseConfig.isValidJwt(jwt)) {
            SupabaseRestClient.fetchAdminAuditLogs(jwt).onSuccess { logs ->
                if (logs.isNotEmpty()) localAuditLogs.value = logs
            }
        }
    }

    fun applyPortalConfigBundle(bundle: AdminAuthClient.PortalConfigBundle) {
        if (bundle.ounBaMan != null) {
            localOunBaManConfig.value = bundle.ounBaMan.copy(
                heroTitle = normalizeOunBaManHeroTitle(bundle.ounBaMan.heroTitle)
            )
        }
        if (bundle.registrationForm != null) localRegFormConfig.value = bundle.registrationForm
        if (bundle.homeEventsDisplayConfig != null) localHomeEventsDisplayConfig.value = bundle.homeEventsDisplayConfig
        if (bundle.clubPublicPrograms != null) {
            localClubPublicPrograms.value = bundle.clubPublicPrograms.distinctByNormalizedId { it.id }
        }
        if (!bundle.clinicProblems.isNullOrEmpty()) {
            localMusicClinicProblems.value = normalizeMusicClinicProblems(bundle.clinicProblems)
        }
        if (!bundle.houseSubscriptionConfigs.isNullOrEmpty()) {
            localHouseSubscriptionConfigs.value = bundle.houseSubscriptionConfigs.distinctByNormalizedId { it.houseId }
        }
        if (!bundle.clubSubscriptionConfigs.isNullOrEmpty()) {
            localClubSubscriptionConfigs.value = bundle.clubSubscriptionConfigs.distinctByNormalizedId { it.clubId }
        }
        if (bundle.spaceMemberships != null) {
            localSpaceMemberships.value = bundle.spaceMemberships.distinctByNormalizedId { it.id }
        }
        if (bundle.clubExecutiveRequests != null) {
            localClubExecutiveRequests.value = bundle.clubExecutiveRequests.distinctByNormalizedId { it.id }
        }
        if (bundle.managedHallBanners != null) {
            localManagedHallBanners.value = bundle.managedHallBanners.distinctByNormalizedId { it.id }
        }
        if (bundle.btmoShowcaseConfig != null) {
            localBtmoShowcaseConfig.value = bundle.btmoShowcaseConfig
        }
        if (bundle.bargRizanArchiveVideos != null) {
            localBargRizanVideos.value = bundle.bargRizanArchiveVideos.distinctByNormalizedId { it.id }
        }
        if (bundle.chairMetaConfigs != null) {
            localChairMeta.value = bundle.chairMetaConfigs.distinctByNormalizedId { it.chairId }
        }
        bundle.eventBannerConfigs?.takeIf { it.isNotEmpty() }?.let { banners ->
            localEventBannerConfigs.value = mergeBannerConfigsWithDefaults(banners)
        }
        bundle.eventCalendarEntries?.let { entries ->
            localEventCalendarEntries.value = entries.distinctByNormalizedId { it.id }
        }
        bundle.debateTopicConfig?.let { cfg ->
            localDebateTopicConfig.value = cfg
        }
        bundle.debateParticipants?.let { participants ->
            localDebateParticipants.value = participants.distinctByNormalizedId { it.id }
        }
        bundle.ounBaManViewpoints?.let { viewpoints ->
            localOunBaManViewpoints.value = viewpoints.distinctByNormalizedId { it.id }
        }
        bundle.ounBaManNeeds?.let { needs ->
            localOunBaManNeeds.value = needs.distinctByNormalizedId { it.id }
        }
        bundle.eventRegistrations?.let { regs ->
            localEventRegistrations.value = regs.distinctByNormalizedId { it.id }
        }
        bundle.cardThemeConfig?.let { remoteTheme ->
            val currentLocal = localCardThemeConfig.value
            if (remoteTheme.updatedAtEpochMs >= currentLocal.updatedAtEpochMs) {
                localCardThemeConfig.value = remoteTheme
            }
        }
    }

    fun applyPortalSyncCollections(collections: JSONObject) {
        collections.optJSONArray("organizations")?.let { arr ->
            val mapped = SupabaseMappers.mapOrganizations(arr)
            if (mapped.isNotEmpty()) localOrganizations.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("floors")?.let { arr ->
            val mapped = SupabaseMappers.mapFloors(arr)
            if (mapped.isNotEmpty()) localFloors.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("positions_config")?.let { arr ->
            val mapped = SupabaseMappers.mapPositions(arr)
            if (mapped.isNotEmpty()) localPositions.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("social_links")?.let { arr ->
            val mapped = SupabaseMappers.mapSocialLinks(arr)
            if (mapped.isNotEmpty()) localSocialLinks.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("houses")?.let { arr ->
            val mapped = SupabaseMappers.mapHouses(arr)
            if (mapped.isNotEmpty()) localHouses.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("clubs")?.let { arr ->
            val mapped = SupabaseMappers.mapClubs(arr)
            if (mapped.isNotEmpty()) localClubs.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("products")?.let { arr ->
            val mapped = SupabaseMappers.mapProducts(arr)
            if (mapped.isNotEmpty()) localProducts.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("news_posts")?.let { arr ->
            val mapped = SupabaseMappers.mapNewsPosts(arr)
            if (mapped.isNotEmpty()) localNewsPosts.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("internal_banners")?.let { arr ->
            val mapped = SupabaseMappers.mapInternalBanners(arr)
            if (mapped.isNotEmpty()) localInternalBanners.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("barg_rizan_entries")?.let { arr ->
            val mapped = SupabaseMappers.mapBargRizanEntries(arr)
            if (mapped.isNotEmpty()) localBargRizanEntries.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("notable_members")?.let { arr ->
            val mapped = SupabaseMappers.mapNotableMembersTable(arr)
            if (mapped.isNotEmpty()) localNotableMembers.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("event_countdown_timers")?.let { arr ->
            val mapped = SupabaseMappers.mapEventCountdownTimers(arr)
            if (mapped.isNotEmpty()) localEventTimers.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("free_thinking_chairs")?.let { arr ->
            val mapped = SupabaseMappers.mapFreeThinkingChairs(arr)
            if (mapped.isNotEmpty()) localFreeThinkingChairs.value = mapped.distinctByNormalizedId { it.id }
        }
    }

    suspend fun refreshPortalExpansionData(session: PortalAuthSession) {
        if (AdminAuthClient.isConfigured()) {
            AdminAuthClient.fetchFullPortalConfig().onSuccess { bundle ->
                applyPortalConfigBundle(bundle)
            }
            if (session.authenticated && session.token.isNotBlank()) {
                AdminAuthClient.listTickets(session.token).onSuccess { (tickets, msgs) ->
                    localTickets.value = tickets
                    localTicketMessages.value = msgs
                }
                AdminAuthClient.listNotifications(session.token).onSuccess { list ->
                    localNotifications.value = list
                }
                AdminAuthClient.listChairRegistrations(session.token).onSuccess { regs ->
                    if (regs.isNotEmpty()) localChairRegistrations.value = regs
                }
                val canViewUsers = session.isAdminSession && !session.mustChangePassword && !session.isRevoked &&
                    (session.role == UserRole.OWNER || session.role == UserRole.ADMIN || session.hasPermission("USERS"))
                if (canViewUsers) {
                    AdminAuthClient.listUsers(session.token).onSuccess { users ->
                        if (users.isNotEmpty()) localUsers.value = users
                    }
                }
                if (session.isAdminSession && !session.mustChangePassword && session.role == UserRole.OWNER) {
                    AdminAuthClient.listAuditLogs(session.token).onSuccess { logs ->
                        if (logs.isNotEmpty()) localAuditLogs.value = logs
                    }
                }
            }
        }
        val jwt = session.supabaseJwt
        if (session.authenticated && SupabaseConfig.isSupabaseConfigured() && SupabaseConfig.isValidJwt(jwt)) {
            if (!AdminAuthClient.isConfigured() || session.token.isBlank()) {
                SupabaseRestClient.fetchSupportTickets(jwt).onSuccess { localTickets.value = it }
                SupabaseRestClient.fetchSupportTicketMessages(jwt).onSuccess { localTicketMessages.value = it }
                SupabaseRestClient.fetchNotifications(jwt).onSuccess { localNotifications.value = it }
                SupabaseRestClient.fetchChairRegistrations(jwt).onSuccess { regs ->
                    if (regs.isNotEmpty()) localChairRegistrations.value = regs
                }
                val canViewUsers = session.isAdminSession && !session.mustChangePassword && !session.isRevoked &&
                    (session.role == UserRole.OWNER || session.role == UserRole.ADMIN || session.hasPermission("USERS"))
                if (canViewUsers) {
                    SupabaseRestClient.fetchManagedUsers(jwt).onSuccess { users ->
                        if (users.isNotEmpty()) localUsers.value = users
                    }
                }
                if (session.isAdminSession && !session.mustChangePassword && session.role == UserRole.OWNER) {
                    SupabaseRestClient.fetchAdminAuditLogs(jwt).onSuccess { logs ->
                        if (logs.isNotEmpty()) localAuditLogs.value = logs
                    }
                }
            }
            SupabaseRestClient.fetchChatMessages(jwt).onSuccess { list ->
                if (list.isNotEmpty()) localChatMessages.value = list
            }
            SupabaseRestClient.fetchChatReports(jwt).onSuccess { list ->
                if (list.isNotEmpty()) localChatReports.value = list
            }
            SupabaseRestClient.fetchBlockedUsers(jwt, blockerId = session.userId).onSuccess {
                localBlockedUsers.value = it
            }
            SupabaseRestClient.fetchGroupProductions(jwt).onSuccess { list ->
                if (list.isNotEmpty()) localGroupProductions.value = list
            }
            SupabaseRestClient.fetchSuggestionsForSession(jwt).onSuccess { list ->
                if (list.isNotEmpty()) {
                    val existingById = localSuggestions.value.associateBy { it.id }.toMutableMap()
                    list.forEach { s -> existingById[s.id] = s }
                    localSuggestions.value = existingById.values.toList()
                }
            }
        }
    }

    suspend fun refreshOrgMemberships(session: PortalAuthSession) {
        if (!session.authenticated) {
            localOrgMemberships.value = emptyList()
            return
        }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.listMemberships(session.token).onSuccess { list ->
                localOrgMemberships.value = list
                return
            }
        }
        if (SupabaseConfig.isSupabaseConfigured() && SupabaseConfig.isValidJwt(session.supabaseJwt)) {
            SupabaseRestClient.fetchMemberships(
                jwt = session.supabaseJwt,
                userId = if (session.isAdminSession) null else session.userId
            ).onSuccess { list ->
                localOrgMemberships.value = list
            }
        }
    }

    suspend fun requestOrgMembership(
        session: PortalAuthSession,
        organizationId: String,
        trackKey: String = "PUBLIC",
        subUnit: String = ""
    ): Result<OrganizationMembershipItem> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) {
            "برای عضویت در تشکل، لطفاً حساب کاربری خود را ایجاد کنید."
        }
        val cleanOrgId = normalizeOrganizationId(organizationId)
        require(cleanOrgId.isNotEmpty()) { "تشکل معتبر انتخاب نشده است." }
        val cleanTrack = trackKey.trim().ifBlank { "PUBLIC" }
        val cleanSubUnit = subUnit.trim().take(120)

        val existingLocal = deduplicateOrgMemberships(localOrgMemberships.value).firstOrNull {
            it.userId == session.userId &&
                normalizeOrganizationId(it.organizationId) == cleanOrgId &&
                it.trackKey.equals(cleanTrack, ignoreCase = true) &&
                it.subUnit.trim() == cleanSubUnit
        }
        if (existingLocal != null) {
            return@runCatching existingLocal
        }

        val item = if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.requestOrgMembership(session.token, cleanOrgId, cleanTrack, cleanSubUnit).getOrThrow()
                .copy(organizationId = cleanOrgId)
        } else {
            val memId = "mem_${session.userId}_${cleanOrgId}_${cleanTrack}_${cleanSubUnit}"
            if (shouldUseDirectSupabase(session)) {
                SupabaseRestClient.insertRow(
                    table = "user_organization_memberships",
                    row = JSONObject().apply {
                        put("id", memId)
                        put("user_id", session.userId)
                        put("organization_id", cleanOrgId)
                        put("track_key", cleanTrack)
                        put("sub_unit", cleanSubUnit)
                        put("status", "PENDING")
                    },
                    jwt = session.supabaseJwt,
                    upsertConflictColumn = "id"
                ).getOrThrow()
            }
            OrganizationMembershipItem(
                id = memId,
                userId = session.userId,
                organizationId = cleanOrgId,
                trackKey = cleanTrack,
                subUnit = cleanSubUnit,
                status = "PENDING",
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
        val localKeyFn: (OrganizationMembershipItem) -> String = {
            "${it.userId.trim()}|${normalizeOrganizationId(it.organizationId)}|${it.trackKey.trim().uppercase()}|${it.subUnit.trim()}"
        }
        localOrgMemberships.upsertLocal(localKeyFn(item), localKeyFn, item)
        item
    }

    suspend fun updateOrgMembershipStatus(
        session: PortalAuthSession,
        membershipId: String,
        status: String
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "REQUESTS")
        require(status in listOf("PENDING", "APPROVED", "REJECTED")) { "وضعیت عضویت نامعتبر است." }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.updateMembershipStatus(session.token, membershipId, status).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.patchRows(
                table = "user_organization_memberships",
                filterQuery = "?id=eq.${URLEncoder.encode(membershipId, "UTF-8")}",
                patch = JSONObject().put("status", status),
                jwt = session.supabaseJwt
            ).getOrThrow()
        }
        val existing = localOrgMemberships.value.firstOrNull { it.id == membershipId }
        if (existing != null) {
            localOrgMemberships.upsertLocal(membershipId, { it.id }, existing.copy(status = status, updatedAt = Timestamp.now()))
        }
    }

    fun hasAcceptedChatRulesLocal(userId: String): Boolean = userId in localRuleAcceptedUserIds.value

    fun seedUserSnapshotForOfflineManagement(session: PortalAuthSession) {
        if (!session.authenticated || session.userId.isBlank()) return
        val current = localUsers.value.toMutableList()
        if (current.none { it.userId == session.userId || it.id == session.userId }) {
            current.add(
                AppUser(
                    id = session.userId,
                    userId = session.userId,
                    name = session.displayName.ifBlank { session.phone },
                    phone = session.phone,
                    role = session.role.backendValue,
                    angelsStatus = session.angelsStatus.key,
                    organizationId = session.organizationId,
                    position = session.position.key,
                    permissions = session.permissions.joinToString(","),
                    managedOrganizationId = session.managedOrganizationId,
                    displayTitle = session.displayTitle,
                    isRevoked = session.isRevoked
                )
            )
            localUsers.value = current
        }
    }

    private fun requireAdminSession(session: PortalAuthSession, permission: String? = null) {
        check(session.isAdminSession && !session.isRevoked) { "دسترسی مدیریتی معتبر لازم است." }
        check(!session.mustChangePassword) { "ابتدا باید رمز اولیه مدیر تغییر یابد." }
        if (permission != null && session.role != UserRole.OWNER) {
            check(session.hasPermission(permission)) { "دسترسی به این بخش برای حساب شما مجاز نیست." }
        }
    }

    private fun requireOrgManagerScope(session: PortalAuthSession, targetOrgId: String) {
        if (session.role.isOrgManager && session.managedOrganizationId.isNotBlank() &&
            targetOrgId.isNotBlank() && !targetOrgId.equals(session.managedOrganizationId, ignoreCase = true)
        ) {
            error("مدیر تشکل فقط مجاز به مدیریت تشکل منتسب به حساب خود است.")
        }
    }

    internal fun recordLocalAudit(
        session: PortalAuthSession,
        actionType: String,
        targetType: String,
        targetId: String,
        summary: String
    ) {
        val log = AdminAuditLog(
            id = "log_${System.currentTimeMillis()}_${localAuditLogs.value.size}",
            actorUsername = session.username.ifBlank { session.displayName.ifBlank { session.userId } },
            actorRole = session.role.backendValue,
            actionType = actionType,
            targetType = targetType,
            targetId = targetId,
            summary = summary,
            createdAt = "هم‌اکنون"
        )
        localAuditLogs.value = listOf(log) + localAuditLogs.value.take(99)
    }

    private fun <T> MutableStateFlow<List<T>>.upsertLocal(id: String, idOf: (T) -> String, item: T) {
        val updated = value.toMutableList()
        val idx = updated.indexOfFirst { idOf(it) == id }
        if (idx >= 0) updated[idx] = item else updated.add(item)
        value = updated
    }

    suspend fun saveOrganization(session: PortalAuthSession, org: OrganizationItem): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        requireOrgManagerScope(session, org.id)
        require(org.name.trim().isNotEmpty()) { "نام تشکل الزامی است." }
        val id = org.id.ifBlank { "org_${System.currentTimeMillis()}" }
        val clean = org.copy(
            id = id,
            name = org.name.trim().take(160),
            shortTitle = org.shortTitle.ifBlank { org.name }.trim().take(100),
            categoryType = org.categoryType.ifBlank { "انجمن" }.trim().take(80),
            description = org.description.trim().take(4000),
            services = org.services.trim().take(2000),
            activities = org.activities.trim().take(2000),
            contactInfo = org.contactInfo.trim().take(400),
            membershipLink = org.membershipLink.trim().take(800),
            imageUrl = org.imageUrl.trim().take(500),
            sectorKey = org.resolvedSectorKey()
        )
        localOrganizations.upsertLocal(id, { it.id }, clean)
        syncToBackendAndFirestore(
            session, "organizations", id,
            mapOf(
                "name" to clean.name,
                "shortTitle" to clean.shortTitle,
                "categoryType" to clean.categoryType,
                "description" to clean.description,
                "services" to clean.services,
                "activities" to clean.activities,
                "contactInfo" to clean.contactInfo,
                "membershipLink" to clean.membershipLink,
                "imageUrl" to clean.imageUrl,
                "sectorKey" to clean.sectorKey,
                "sortOrder" to clean.sortOrder.coerceIn(0L, 10000L),
                "active" to clean.active
            ),
            isNew = org.id.isBlank()
        )
    }

    suspend fun deleteOrganization(session: PortalAuthSession, id: String): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        requireOrgManagerScope(session, id)
        require(id.isNotBlank())
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.deleteCmsItem(session.token, "organizations", id).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.deleteRows("organizations", "?id=eq.${URLEncoder.encode(id, "UTF-8")}", session.supabaseJwt).getOrThrow()
        }
        localOrganizations.value = localOrganizations.value.filterNot { it.id == id }
        runCatching { db?.collection("organizations")?.document(id)?.delete()?.await() }
    }

    suspend fun saveFloor(session: PortalAuthSession, floor: ElevatorFloor): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        require(floor.title.trim().isNotEmpty()) { "عنوان طبقه الزامی است." }
        require(floor.routeKey.trim().isNotEmpty()) { "مسیر طبقه الزامی است." }
        val id = floor.id.ifBlank { "floor_${System.currentTimeMillis()}" }
        val clean = floor.copy(
            id = id,
            floorNumber = floor.floorNumber.coerceIn(-5L, 100L),
            title = floor.title.trim().take(160),
            sectionName = floor.sectionName.ifBlank { floor.title }.trim().take(120),
            intro = floor.intro.trim().take(2000),
            services = floor.services.trim().take(2000),
            audience = floor.audience.trim().take(300),
            routeKey = floor.routeKey.trim().take(80)
        )
        localFloors.upsertLocal(id, { it.id }, clean)
        syncToBackendAndFirestore(
            session, "floors", id,
            mapOf(
                "floorNumber" to clean.floorNumber,
                "title" to clean.title,
                "sectionName" to clean.sectionName,
                "intro" to clean.intro,
                "services" to clean.services,
                "audience" to clean.audience,
                "routeKey" to clean.routeKey,
                "sortOrder" to clean.sortOrder.coerceIn(0L, 10000L),
                "active" to clean.active
            ),
            isNew = floor.id.isBlank()
        )
    }

    suspend fun savePositionConfig(session: PortalAuthSession, pos: PositionConfig): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        require(pos.title.trim().isNotEmpty()) { "عنوان جایگاه الزامی است." }
        val id = pos.id.ifBlank { "pos_${pos.positionKey.lowercase()}" }
        val clean = pos.copy(
            id = id,
            title = pos.title.trim().take(160),
            subtitle = pos.subtitle.trim().take(300),
            intro = pos.intro.trim().take(4000),
            conditions = pos.conditions.trim().take(3000),
            services = pos.services.trim().take(3000)
        )
        localPositions.upsertLocal(id, { it.id }, clean)
        syncToBackendAndFirestore(
            session, "positions_config", id,
            mapOf(
                "positionKey" to clean.positionKey,
                "title" to clean.title,
                "subtitle" to clean.subtitle,
                "intro" to clean.intro,
                "conditions" to clean.conditions,
                "services" to clean.services,
                "imageUrl" to clean.imageUrl,
                "sortOrder" to clean.sortOrder.coerceIn(0L, 10000L),
                "active" to clean.active
            ),
            isNew = pos.id.isBlank()
        )
    }

    suspend fun saveSocialLink(session: PortalAuthSession, link: SocialLinkItem): Result<Unit> = runCatching {
        requireAdminSession(session)
        check(session.role == UserRole.OWNER || session.role == UserRole.ADMIN) {
            "فقط مدیر ارشد یا مالک مجاز به مدیریت لینک شبکه‌های اجتماعی است."
        }
        require(link.platform.trim().isNotEmpty()) { "نام پلتفرم الزامی است." }
        require(link.title.trim().isNotEmpty()) { "عنوان لینک الزامی است." }
        require(link.url.trim().startsWith("http")) { "نشانی معتبر با http یا https وارد کنید." }
        val id = link.id.ifBlank { "soc_${System.currentTimeMillis()}" }
        val clean = link.copy(
            id = id,
            platform = link.platform.trim().take(80),
            title = link.title.trim().take(160),
            url = link.url.trim().take(800)
        )
        localSocialLinks.upsertLocal(id, { it.id }, clean)
        syncToBackendAndFirestore(
            session, "social_links", id,
            mapOf(
                "platform" to clean.platform,
                "title" to clean.title,
                "url" to clean.url,
                "iconKey" to clean.iconKey.ifBlank { "link" },
                "sortOrder" to clean.sortOrder.coerceIn(0L, 10000L),
                "active" to clean.active
            ),
            isNew = link.id.isBlank()
        )
    }

    suspend fun deleteSocialLink(session: PortalAuthSession, id: String): Result<Unit> = runCatching {
        requireAdminSession(session)
        check(session.role == UserRole.OWNER || session.role == UserRole.ADMIN)
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.deleteCmsItem(session.token, "social_links", id).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.deleteRows("social_links", "?id=eq.${URLEncoder.encode(id, "UTF-8")}", session.supabaseJwt).getOrThrow()
        }
        localSocialLinks.value = localSocialLinks.value.filterNot { it.id == id }
        runCatching { db?.collection("social_links")?.document(id)?.delete()?.await() }
    }

    suspend fun saveHouse(session: PortalAuthSession, house: InstrumentHouse): Result<Unit> = runCatching {
        requireAdminSession(session, "ARTISTS")
        require(house.name.trim().isNotEmpty() && house.instrumentName.trim().isNotEmpty()) { "نام خانه و ساز الزامی است." }
        val id = house.id.ifBlank { "house_${System.currentTimeMillis()}" }
        val clean = house.copy(id = id, name = house.name.trim().take(160), instrumentName = house.instrumentName.trim().take(120))
        localHouses.upsertLocal(id, { it.id }, clean)
        syncToBackendAndFirestore(
            session, "houses", id,
            mapOf(
                "name" to clean.name,
                "instrumentName" to clean.instrumentName,
                "description" to clean.description.trim().take(4000),
                "internalSpaceNote" to clean.internalSpaceNote.trim().take(2000),
                "coordinatorInfo" to clean.coordinatorInfo.trim().take(400),
                "imageUrl" to clean.imageUrl.trim().take(500),
                "sortOrder" to clean.sortOrder.coerceIn(0L, 10000L),
                "active" to clean.active
            ),
            isNew = house.id.isBlank()
        )
    }

    suspend fun saveClub(session: PortalAuthSession, club: GenreClub): Result<Unit> = runCatching {
        requireAdminSession(session, "ARTISTS")
        require(club.name.trim().isNotEmpty() && club.genreName.trim().isNotEmpty()) { "نام کلوب و سبک الزامی است." }
        val id = club.id.ifBlank { "club_${System.currentTimeMillis()}" }
        val clean = club.copy(id = id, name = club.name.trim().take(160), genreName = club.genreName.trim().take(120))
        localClubs.upsertLocal(id, { it.id }, clean)
        syncToBackendAndFirestore(
            session, "clubs", id,
            mapOf(
                "name" to clean.name,
                "genreName" to clean.genreName,
                "description" to clean.description.trim().take(4000),
                "internalSpaceNote" to clean.internalSpaceNote.trim().take(2000),
                "coordinatorInfo" to clean.coordinatorInfo.trim().take(400),
                "imageUrl" to clean.imageUrl.trim().take(500),
                "sortOrder" to clean.sortOrder.coerceIn(0L, 10000L),
                "active" to clean.active
            ),
            isNew = club.id.isBlank()
        )
    }

    suspend fun acceptChatRules(session: PortalAuthSession): Result<Unit> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) { "برای پذیرش قوانین گفتگو ابتدا وارد شوید." }
        localRuleAcceptedUserIds.value = localRuleAcceptedUserIds.value + session.userId
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.acceptChatRules(session.token).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.patchRows(
                table = "btmo_users",
                filterQuery = "?id=eq.${URLEncoder.encode(session.userId, "UTF-8")}",
                patch = JSONObject().put("chat_rules_accepted", true),
                jwt = session.supabaseJwt
            )
            SupabaseRestClient.insertRow(
                table = "user_rule_consents",
                row = JSONObject().apply {
                    put("user_id", session.userId)
                    put("rules_version", 1)
                    put("accepted", true)
                },
                jwt = session.supabaseJwt,
                upsertConflictColumn = "user_id"
            )
        }
        runCatching {
            db?.collection("user_rule_consents")?.document(session.userId)?.set(
                mapOf(
                    "userId" to session.userId,
                    "rulesVersion" to 1,
                    "accepted" to true,
                    "acceptedAt" to FieldValue.serverTimestamp()
                )
            )?.await()
        }
    }

    suspend fun createChatRoom(
        session: PortalAuthSession,
        title: String,
        roomType: String,
        scopeKey: String,
        memberIds: List<String> = emptyList(),
        description: String = ""
    ): Result<ChatRoom> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) { "برای ایجاد اتاق گفتگو وارد حساب شوید." }
        val cleanType = roomType.trim().uppercase()
        val access = if (cleanType == "HOUSE" || cleanType == "CLUB") {
            MokAccessPolicy.canAccessSubscribedSpaceChat(
                session = session,
                room = ChatRoom(title = title, roomType = cleanType, scopeKey = scopeKey),
                spaceMemberships = localSpaceMemberships.value
            )
        } else {
            MokAccessPolicy.canAccessClubChat(session, roomType)
        }
        if (access is AccessCheckResult.Denied) {
            error(access.message)
        }
        require(title.trim().isNotEmpty()) { "عنوان گفتگو الزامی است." }
        val cleanMembers = (listOf(session.userId) + memberIds.map { it.trim() }.filter { it.isNotBlank() }).distinct()
        val room = if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.createChatRoom(
                token = session.token,
                title = title.trim(),
                roomType = roomType,
                scopeKey = scopeKey.trim(),
                memberIds = cleanMembers,
                description = description.trim()
            ).getOrThrow().copy(memberIds = cleanMembers)
        } else {
            val id = "room_${System.currentTimeMillis()}"
            val candidate = ChatRoom(
                id = id,
                title = title.trim().take(160),
                roomType = roomType,
                scopeKey = scopeKey.trim().take(128),
                description = description.trim().take(500),
                memberIds = cleanMembers,
                createdBy = session.userId,
                active = true,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            if (shouldUseDirectSupabase(session)) {
                SupabaseRestClient.insertRow(
                    table = "chat_rooms",
                    row = JSONObject().apply {
                        put("id", id)
                        put("title", candidate.title)
                        put("room_type", candidate.roomType)
                        put("scope_key", candidate.scopeKey)
                        put("description", candidate.description)
                        put("member_ids", JSONArray(cleanMembers))
                        put("created_by", session.userId)
                        put("allow_media", true)
                        put("active", true)
                    },
                    jwt = session.supabaseJwt
                ).getOrThrow()
            }
            candidate
        }
        val roomId = room.id.ifBlank { "room_${System.currentTimeMillis()}" }
        val finalRoom = room.copy(id = roomId)
        localChatRooms.upsertLocal(roomId, { it.id }, finalRoom)
        runCatching {
            db?.collection("chat_rooms")?.document(roomId)?.set(
                mapOf(
                    "title" to finalRoom.title,
                    "roomType" to finalRoom.roomType,
                    "scopeKey" to finalRoom.scopeKey,
                    "description" to finalRoom.description,
                    "memberIds" to finalRoom.memberIds,
                    "createdBy" to finalRoom.createdBy,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )?.await()
        }
        finalRoom
    }

    suspend fun manageChatRoomMembers(
        session: PortalAuthSession,
        roomId: String,
        addUserId: String = "",
        removeUserId: String = ""
    ): Result<Unit> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) { "ابتدا وارد حساب شوید." }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.manageChatRoomMembers(session.token, roomId, addUserId, removeUserId).getOrThrow()
        }
        val existing = localChatRooms.value.firstOrNull { it.id == roomId } ?: return@runCatching
        val updatedMembers = existing.memberIds.toMutableSet()
        if (addUserId.isNotBlank()) updatedMembers.add(addUserId.trim())
        if (removeUserId.isNotBlank()) updatedMembers.remove(removeUserId.trim())
        val updatedList = updatedMembers.toList()
        if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.patchRows(
                table = "chat_rooms",
                filterQuery = "?id=eq.${URLEncoder.encode(roomId, "UTF-8")}",
                patch = JSONObject().put("member_ids", JSONArray(updatedList)),
                jwt = session.supabaseJwt
            ).getOrThrow()
        }
        localChatRooms.upsertLocal(roomId, { it.id }, existing.copy(memberIds = updatedList))
    }

    suspend fun markChatMessagesRead(session: PortalAuthSession, roomId: String): Result<Unit> = runCatching {
        if (!session.authenticated || session.userId.isBlank() || roomId.isBlank()) return@runCatching
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.markChatMessagesRead(session.token, roomId)
        }
        localChatMessages.value = localChatMessages.value.map { m ->
            if (m.roomId == roomId && session.userId !in m.readBy) {
                m.copy(readBy = m.readBy + session.userId)
            } else m
        }
    }

    suspend fun postChatMessage(
        session: PortalAuthSession,
        roomId: String,
        messageType: String,
        text: String,
        attachmentUrl: String = "",
        replyToId: String = "",
        replyPreview: String = "",
        attachmentName: String = "",
        attachmentSizeBytes: Long = 0L,
        attachmentMime: String = "",
        durationSec: Int = 0
    ): Result<Unit> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) { "برای ارسال پیام وارد شوید." }
        val cleanRoomId = roomId.trim()
        require(cleanRoomId.isNotBlank()) { "اتاق گفتگو مشخص نشده است." }
        if (cleanRoomId == SeedData.MANAGEMENT_CHAT_ROOM_ID) {
            val mgmtCheck = MokAccessPolicy.canAccessManagementChat(session)
            if (mgmtCheck is AccessCheckResult.Denied) error(mgmtCheck.message)
        }
        if (cleanRoomId == SeedData.TEAM_FORUM_ROOM_ID) {
            val teamCheck = MokAccessPolicy.canAccessTeamForum(session, localTeamForumAuthorizedUserIds.value)
            if (teamCheck is AccessCheckResult.Denied) error(teamCheck.message)
        }
        val room = localChatRooms.value.firstOrNull { it.id == cleanRoomId }
            ?: if (cleanRoomId.startsWith("room_hall_")) {
                ChatRoom(id = cleanRoomId, title = "گفتگوی زنده تالار", roomType = "HALL", scopeKey = cleanRoomId.removePrefix("room_hall_"), active = true)
            } else null
        if (room != null) {
            val sendAccess = MokAccessPolicy.canSendInRoom(
                session = session,
                room = room,
                spaceMemberships = localSpaceMemberships.value,
                moderationState = localChatModeration.value,
                teamForumAuthorizedUserIds = localTeamForumAuthorizedUserIds.value
            )
            if (sendAccess is AccessCheckResult.Denied) {
                error(sendAccess.message)
            }
        }
        val isTeamForumAllowed = cleanRoomId == SeedData.TEAM_FORUM_ROOM_ID &&
            MokAccessPolicy.canAccessTeamForum(session, localTeamForumAuthorizedUserIds.value) is AccessCheckResult.Allowed
        check(session.chatRulesAccepted || hasAcceptedChatRulesLocal(session.userId) || session.canAccessManagementChat || isTeamForumAllowed || room?.roomType == "HALL") {
            "ابتدا باید قوانین ۷گانه گفتگو را بپذیرید."
        }
        require(text.trim().isNotEmpty() || attachmentUrl.trim().isNotEmpty()) { "متن یا پیوست پیام نمی‌تواند خالی باشد." }
        val id = "msg_${System.currentTimeMillis()}_${(100..999).random()}"
        val msg = ChatMessage(
            id = id,
            roomId = cleanRoomId,
            senderId = session.userId,
            senderName = session.displayName.ifBlank { session.phone.ifBlank { "کاربر عضو" } },
            senderRole = session.role.backendValue,
            messageType = messageType,
            text = text.trim().take(2000),
            attachmentUrl = attachmentUrl.trim().take(2500),
            replyToId = replyToId.trim().take(128),
            replyPreview = replyPreview.trim().take(180),
            attachmentName = attachmentName.trim().take(200),
            attachmentSizeBytes = attachmentSizeBytes.coerceAtLeast(0L),
            attachmentMime = attachmentMime.trim().take(120),
            readBy = listOf(session.userId),
            durationSec = durationSec.coerceAtLeast(0),
            deliveryStatus = "SENT",
            createdAt = Timestamp.now()
        )
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val remote = AdminAuthClient.postChatMessage(
                token = session.token,
                roomId = cleanRoomId,
                messageType = messageType,
                text = text,
                attachmentUrl = attachmentUrl,
                replyToId = replyToId,
                replyPreview = replyPreview,
                attachmentName = attachmentName,
                attachmentSizeBytes = attachmentSizeBytes,
                attachmentMime = attachmentMime,
                durationSec = durationSec
            )
            if (remote.isFailure) {
                val err = remote.exceptionOrNull()
                val httpErr = err as? com.example.auth.BackendHttpException
                // Enforce backend authorization denials (403/401) strictly; only allow optimistic local echo if room is a new Hall/Management/TeamForum room not yet seeded on older remote server.
                if (httpErr != null && httpErr.statusCode in listOf(401, 403)) {
                    throw httpErr
                }
                if (cleanRoomId != SeedData.MANAGEMENT_CHAT_ROOM_ID && cleanRoomId != SeedData.TEAM_FORUM_ROOM_ID && !cleanRoomId.startsWith("room_hall_")) {
                    remote.getOrThrow()
                }
            }
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.insertRow(
                table = "chat_messages",
                row = JSONObject().apply {
                    put("id", id)
                    put("room_id", msg.roomId)
                    put("sender_id", msg.senderId)
                    put("sender_name", msg.senderName)
                    put("sender_role", msg.senderRole)
                    put("message_type", msg.messageType)
                    put("text", msg.text)
                    put("attachment_url", msg.attachmentUrl)
                    put("reply_to_id", msg.replyToId)
                    put("reply_preview", msg.replyPreview)
                    put("attachment_name", msg.attachmentName)
                    put("attachment_size_bytes", msg.attachmentSizeBytes)
                    put("attachment_mime", msg.attachmentMime)
                    put("read_by", JSONArray(msg.readBy))
                },
                jwt = session.supabaseJwt
            ).getOrThrow()
        }
        localChatMessages.upsertLocal(id, { it.id }, msg)
        runCatching {
            db?.collection("chat_messages")?.document(id)?.set(
                mapOf(
                    "roomId" to msg.roomId,
                    "senderId" to msg.senderId,
                    "senderName" to msg.senderName,
                    "senderRole" to msg.senderRole,
                    "messageType" to msg.messageType,
                    "text" to msg.text,
                    "attachmentUrl" to msg.attachmentUrl,
                    "replyToId" to msg.replyToId,
                    "replyPreview" to msg.replyPreview,
                    "attachmentName" to msg.attachmentName,
                    "attachmentSizeBytes" to msg.attachmentSizeBytes,
                    "attachmentMime" to msg.attachmentMime,
                    "readBy" to msg.readBy,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )?.await()
        }
    }

    suspend fun reportChatViolation(
        session: PortalAuthSession,
        roomId: String,
        messageId: String,
        reportedUserId: String,
        reportedUserName: String,
        reason: String
    ): Result<Unit> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) { "برای ثبت گزارش تخلف وارد شوید." }
        require(reason.trim().length >= 3) { "توضیح گزارش تخلف باید حداقل ۳ کاراکتر باشد." }
        val id = "rep_${System.currentTimeMillis()}"
        val report = ChatReport(
            id = id,
            reporterId = session.userId,
            reporterName = session.displayName.ifBlank { "عضو" },
            roomId = roomId,
            messageId = messageId,
            reportedUserId = reportedUserId,
            reportedUserName = reportedUserName.ifBlank { reportedUserId },
            reason = reason.trim().take(1000),
            status = "NEW",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.reportChatViolation(session.token, roomId, messageId, reportedUserId, reason).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.insertRow(
                table = "chat_reports",
                row = JSONObject().apply {
                    put("id", id)
                    put("reporter_id", report.reporterId)
                    put("reporter_name", report.reporterName)
                    put("room_id", report.roomId)
                    put("message_id", report.messageId)
                    put("reported_user_id", report.reportedUserId)
                    put("reported_user_name", report.reportedUserName)
                    put("reason", report.reason)
                    put("status", "NEW")
                },
                jwt = session.supabaseJwt
            ).getOrThrow()
        }
        localChatReports.upsertLocal(id, { it.id }, report)
        runCatching {
            db?.collection("chat_reports")?.document(id)?.set(
                mapOf(
                    "reporterId" to report.reporterId,
                    "reporterName" to report.reporterName,
                    "roomId" to report.roomId,
                    "messageId" to report.messageId,
                    "reportedUserId" to report.reportedUserId,
                    "reportedUserName" to report.reportedUserName,
                    "reason" to report.reason,
                    "status" to "NEW",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )?.await()
        }
    }

    suspend fun updateChatReportStatus(session: PortalAuthSession, reportId: String, status: String): Result<Unit> = runCatching {
        requireAdminSession(session, "REQUESTS")
        require(status in listOf("NEW", "REVIEWED", "RESOLVED", "DISMISSED"))
        if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.patchRows(
                table = "chat_reports",
                filterQuery = "?id=eq.${URLEncoder.encode(reportId, "UTF-8")}",
                patch = JSONObject().put("status", status),
                jwt = session.supabaseJwt
            ).getOrThrow()
        }
        val existing = localChatReports.value.firstOrNull { it.id == reportId }
        if (existing != null) {
            localChatReports.upsertLocal(reportId, { it.id }, existing.copy(status = status, updatedAt = Timestamp.now()))
        }
        runCatching {
            db?.collection("chat_reports")?.document(reportId)?.update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            )?.await()
        }
    }

    suspend fun blockChatUser(session: PortalAuthSession, targetUserId: String, targetUserName: String): Result<Unit> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) { "ابتدا وارد حساب کاربری شوید." }
        require(targetUserId.isNotBlank() && targetUserId != session.userId) { "کاربر معتبر برای مسدودسازی انتخاب کنید." }
        val id = "${session.userId}_$targetUserId"
        val blocked = BlockedUser(id, session.userId, targetUserId, targetUserName.ifBlank { targetUserId }, Timestamp.now())
        if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.insertRow(
                table = "blocked_users",
                row = JSONObject().apply {
                    put("id", id)
                    put("blocker_id", session.userId)
                    put("blocked_user_id", targetUserId)
                    put("blocked_user_name", blocked.blockedUserName)
                },
                jwt = session.supabaseJwt,
                upsertConflictColumn = "id"
            ).getOrThrow()
        }
        localBlockedUsers.upsertLocal(id, { it.id }, blocked)
        runCatching {
            db?.collection("blocked_users")?.document(id)?.set(
                mapOf(
                    "blockerId" to session.userId,
                    "blockedUserId" to targetUserId,
                    "blockedUserName" to blocked.blockedUserName,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )?.await()
        }
    }

    suspend fun unblockChatUser(session: PortalAuthSession, targetUserId: String): Result<Unit> = runCatching {
        check(session.authenticated)
        val id = "${session.userId}_$targetUserId"
        if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.deleteRows(
                table = "blocked_users",
                filterQuery = "?id=eq.${URLEncoder.encode(id, "UTF-8")}",
                jwt = session.supabaseJwt
            ).getOrThrow()
        }
        localBlockedUsers.value = localBlockedUsers.value.filterNot { it.id == id }
        runCatching { db?.collection("blocked_users")?.document(id)?.delete()?.await() }
    }

    suspend fun submitGroupProduction(
        session: PortalAuthSession,
        title: String,
        membersSummary: String,
        organizationId: String,
        organizationTitle: String,
        activityType: String,
        genre: String,
        neededInstruments: String,
        projectDetails: String,
        rehearsalVenue: String
    ): Result<Unit> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) { "برای ثبت درخواست تولید اثر گروهی ابتدا وارد شوید." }
        require(title.trim().isNotEmpty()) { "عنوان اثر یا پروژه الزامی است." }
        require(membersSummary.trim().isNotEmpty()) { "اعضای گروه را مشخص کنید." }
        require(organizationId.trim().isNotEmpty()) { "انتخاب تشکل مرتبط برای نظارت الزامی است." }
        require(projectDetails.trim().isNotEmpty()) { "توضیحات پروژه را وارد کنید." }
        val id = "prod_${System.currentTimeMillis()}"
        val prod = GroupProductionRequest(
            id = id,
            userId = session.userId,
            title = title.trim().take(160),
            membersSummary = membersSummary.trim().take(1000),
            organizationId = organizationId.trim().take(128),
            organizationTitle = organizationTitle.trim().take(160),
            activityType = activityType.trim().ifBlank { "تولید گروهی" }.take(120),
            genre = genre.trim().ifBlank { "عمومی" }.take(120),
            neededInstruments = neededInstruments.trim().take(500),
            projectDetails = projectDetails.trim().take(3000),
            rehearsalVenue = rehearsalVenue.trim().take(300),
            status = "PENDING",
            adminNote = "",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.submitGroupProduction(
                session.token, title, membersSummary, organizationId, organizationTitle,
                activityType, genre, neededInstruments, projectDetails, rehearsalVenue
            ).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.insertRow(
                table = "group_productions",
                row = JSONObject().apply {
                    put("id", id)
                    put("user_id", prod.userId)
                    put("title", prod.title)
                    put("members_summary", prod.membersSummary)
                    put("organization_id", prod.organizationId)
                    put("organization_title", prod.organizationTitle)
                    put("activity_type", prod.activityType)
                    put("genre", prod.genre)
                    put("needed_instruments", prod.neededInstruments)
                    put("project_details", prod.projectDetails)
                    put("rehearsal_venue", prod.rehearsalVenue)
                    put("status", "PENDING")
                    put("admin_note", "")
                },
                jwt = session.supabaseJwt
            ).getOrThrow()
        }
        localGroupProductions.upsertLocal(id, { it.id }, prod)
        runCatching {
            db?.collection("group_productions")?.document(id)?.set(
                mapOf(
                    "userId" to prod.userId,
                    "title" to prod.title,
                    "membersSummary" to prod.membersSummary,
                    "organizationId" to prod.organizationId,
                    "organizationTitle" to prod.organizationTitle,
                    "activityType" to prod.activityType,
                    "genre" to prod.genre,
                    "neededInstruments" to prod.neededInstruments,
                    "projectDetails" to prod.projectDetails,
                    "rehearsalVenue" to prod.rehearsalVenue,
                    "status" to "PENDING",
                    "adminNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )?.await()
        }
    }

    suspend fun updateGroupProductionStatus(
        session: PortalAuthSession,
        prodId: String,
        status: String,
        adminNote: String
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "REQUESTS")
        require(status in listOf("PENDING", "APPROVED", "REJECTED", "COMPLETED"))
        if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.patchRows(
                table = "group_productions",
                filterQuery = "?id=eq.${URLEncoder.encode(prodId, "UTF-8")}",
                patch = JSONObject().apply {
                    put("status", status)
                    put("admin_note", adminNote.trim().take(1000))
                },
                jwt = session.supabaseJwt
            ).getOrThrow()
        }
        val existing = localGroupProductions.value.firstOrNull { it.id == prodId }
        if (existing != null) {
            localGroupProductions.upsertLocal(
                prodId, { it.id },
                existing.copy(status = status, adminNote = adminNote.trim(), updatedAt = Timestamp.now())
            )
        }
        runCatching {
            db?.collection("group_productions")?.document(prodId)?.update(
                mapOf("status" to status, "adminNote" to adminNote.trim().take(1000), "updatedAt" to FieldValue.serverTimestamp())
            )?.await()
        }
    }

    suspend fun updateUserRoleAndAngels(
        session: PortalAuthSession,
        targetUserId: String,
        newRole: UserRole? = null,
        newAngelsStatus: AngelsStatus? = null,
        newColorGroup: AngelsColorGroup? = null,
        managedOrganizationId: String? = null,
        displayTitle: String? = null,
        isRevoked: Boolean? = null
    ): Result<Unit> = runCatching {
        requireAdminSession(session)
        val canManageUsers = session.role == UserRole.OWNER || session.role == UserRole.ADMIN || session.hasPermission("USERS")
        check(canManageUsers) {
            "فقط مالک یا مدیر دارای دسترسی کاربران مجاز به تغییر نقش یا تأیید انجلز است."
        }
        val existing = localUsers.value.firstOrNull { it.userId == targetUserId || it.id == targetUserId }
            ?: AppUser(id = targetUserId, userId = targetUserId, name = targetUserId)
        val existingRole = UserRole.fromRaw(existing.role)
        if (existingRole == UserRole.OWNER && session.role != UserRole.OWNER) {
            error("تغییر حساب مالک مجاز نیست.")
        }
        if (newRole != null && newRole in setOf(UserRole.OWNER, UserRole.ADMIN, UserRole.ORG_MANAGER) && session.role != UserRole.OWNER) {
            error("تخصیص نقش‌های مدیریتی ارشد یا مدیر تشکل فقط توسط مالک انجام می‌شود.")
        }
        val resolvedOrgId = managedOrganizationId?.trim() ?: existing.managedOrganizationId
        val resolvedTitle = displayTitle?.trim() ?: existing.displayTitle
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            if (newRole != null || managedOrganizationId != null || displayTitle != null) {
                AdminAuthClient.setUserRole(
                    token = session.token,
                    userId = targetUserId,
                    role = (newRole ?: existingRole).backendValue,
                    managedOrganizationId = resolvedOrgId,
                    displayTitle = resolvedTitle
                ).getOrThrow()
            }
            if (newAngelsStatus != null) AdminAuthClient.setUserAngelsStatus(session.token, targetUserId, newAngelsStatus.key).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            val patch = JSONObject()
            if (newRole != null) {
                patch.put("role", newRole.backendValue)
                if (newRole == UserRole.STUDENT) patch.put("student_verified", true)
            }
            if (managedOrganizationId != null) patch.put("managed_organization_id", resolvedOrgId)
            if (displayTitle != null) patch.put("display_title", resolvedTitle)
            if (isRevoked != null) patch.put("is_revoked", isRevoked)
            if (newAngelsStatus != null) {
                patch.put("angels_status", newAngelsStatus.key)
                if (newAngelsStatus == AngelsStatus.APPROVED) patch.put("position", "ANGELS")
            }
            if (patch.length() > 0) {
                SupabaseRestClient.patchRows(
                    table = "btmo_users",
                    filterQuery = "?id=eq.${URLEncoder.encode(targetUserId, "UTF-8")}",
                    patch = patch,
                    jwt = session.supabaseJwt
                ).getOrThrow()
            }
        }
        val updated = existing.copy(
            role = newRole?.backendValue ?: existing.role,
            angelsStatus = newAngelsStatus?.key ?: existing.angelsStatus,
            angelsColorGroup = newColorGroup?.key ?: existing.angelsColorGroup,
            managedOrganizationId = resolvedOrgId,
            displayTitle = resolvedTitle,
            isRevoked = isRevoked ?: existing.isRevoked
        )
        localUsers.upsertLocal(existing.id, { it.id }, updated)
        recordLocalAudit(
            session = session,
            actionType = "UPDATE_USER_ROLE",
            targetType = "btmo_users",
            targetId = targetUserId,
            summary = "به‌روزرسانی نقش/وضعیت کاربر ${existing.name.ifBlank { targetUserId }} به ${updated.role}"
        )
        val fsUpdate = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (newRole != null) fsUpdate["role"] = newRole.backendValue
        if (newAngelsStatus != null) fsUpdate["angelsStatus"] = newAngelsStatus.key
        if (newColorGroup != null) fsUpdate["angelsColorGroup"] = newColorGroup.key
        runCatching { db?.collection("users")?.document(targetUserId)?.update(fsUpdate)?.await() }
    }

    private suspend fun syncToBackendAndFirestore(
        session: PortalAuthSession,
        collection: String,
        docId: String,
        fields: Map<String, Any>,
        isNew: Boolean
    ) {
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val json = JSONObject().apply {
                put("id", docId)
                fields.forEach { (k, v) -> put(k, v) }
            }
            AdminAuthClient.upsertCmsItem(session.token, collection, json).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.insertRow(
                table = collection,
                row = SupabaseRestClient.toSnakeCaseRow(docId, fields),
                jwt = session.supabaseJwt,
                upsertConflictColumn = "id"
            ).getOrThrow()
        }
        runCatching {
            val ref = db?.collection(collection)?.document(docId) ?: return@runCatching
            val map = fields.toMutableMap()
            map["updatedAt"] = FieldValue.serverTimestamp()
            if (isNew) map["createdAt"] = FieldValue.serverTimestamp()
            if (isNew) ref.set(map).await() else ref.update(map).await()
        }
    }

    // --- UNIFIED PRODUCTS & BARG RIZAN ---

    suspend fun saveProduct(session: PortalAuthSession, product: ProductItem): Result<Unit> = runCatching {
        requireAdminSession(session)
        if (session.role != UserRole.OWNER && !session.hasPermission("VENUES") && !session.hasPermission("PAGES")) {
            error("دسترسی به مدیریت محصولات برای حساب شما مجاز نیست.")
        }
        require(product.title.trim().isNotEmpty()) { "عنوان محصول الزامی است." }
        val id = product.id.ifBlank { "prod_item_${System.currentTimeMillis()}" }
        val clean = product.copy(
            id = id,
            title = product.title.trim().take(160),
            description = product.description.trim().take(4000),
            ownerType = product.ownerType.ifBlank { "STORE" },
            ownerId = product.ownerId.trim().take(128),
            ownerTitle = product.ownerTitle.trim().take(160),
            productType = product.productType.ifBlank { "PHYSICAL" },
            categoryTitle = product.categoryTitle.trim().take(120),
            priceText = product.priceText.trim().take(80),
            saleStatus = product.saleStatus.ifBlank { "AVAILABLE" },
            purchaseLink = product.purchaseLink.trim().take(800),
            imageUrl = product.imageUrl.trim().take(500),
            mediaUrl = product.mediaUrl.trim().take(800),
            relatedEventId = product.relatedEventId.trim().take(128),
            showcaseCategory = product.showcaseCategory.trim().take(40)
        )
        localProducts.upsertLocal(id, { it.id }, clean)
        syncToBackendAndFirestore(
            session, "products", id,
            mapOf(
                "ownerType" to clean.ownerType,
                "ownerId" to clean.ownerId,
                "ownerTitle" to clean.ownerTitle,
                "title" to clean.title,
                "description" to clean.description,
                "productType" to clean.productType,
                "categoryTitle" to clean.categoryTitle,
                "priceText" to clean.priceText,
                "saleStatus" to clean.saleStatus,
                "purchaseLink" to clean.purchaseLink,
                "imageUrl" to clean.imageUrl,
                "mediaUrl" to clean.mediaUrl,
                "relatedEventId" to clean.relatedEventId,
                "published" to clean.published,
                "featuredInBargRizan" to clean.featuredInBargRizan,
                "showcaseCategory" to clean.showcaseCategory,
                "showcaseRank" to clean.showcaseRank.coerceIn(0L, 1000L),
                "sortOrder" to clean.sortOrder.coerceIn(0L, 10000L),
                "active" to clean.active
            ),
            isNew = product.id.isBlank()
        )
    }

    suspend fun deleteProduct(session: PortalAuthSession, id: String): Result<Unit> = runCatching {
        requireAdminSession(session)
        require(id.isNotBlank())
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.deleteCmsItem(session.token, "products", id).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.deleteRows("products", "?id=eq.${URLEncoder.encode(id, "UTF-8")}", session.supabaseJwt).getOrThrow()
        }
        localProducts.value = localProducts.value.filterNot { it.id == id }
        runCatching { db?.collection("products")?.document(id)?.delete()?.await() }
    }

    // --- PORTAL CONFIGS (OUN BA MAN + DYNAMIC REGISTRATION FORM) ---

    suspend fun saveOunBaManConfig(session: PortalAuthSession, config: OunBaManConfig): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        localOunBaManConfig.value = config
        val payload = JSONObject().apply {
            put("heroTitle", config.heroTitle.trim())
            put("heroSubtitle", config.heroSubtitle.trim())
            put("mantleTitle", config.mantleTitle.trim())
            put("mantleDescription", config.mantleDescription.trim())
            put("crustTitle", config.crustTitle.trim())
            put("crustDescription", config.crustDescription.trim())
            put("waterTitle", config.waterTitle.trim())
            put("waterDescription", config.waterDescription.trim())
            val arr = JSONArray()
            config.branches.forEach { b ->
                arr.put(JSONObject().apply {
                    put("key", b.key)
                    put("title", b.title)
                    put("subtitle", b.subtitle)
                    put("description", b.description)
                })
            }
            put("branches", arr)
        }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.savePortalConfig(session.token, "oun_ba_man_config", payload).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.insertRow(
                table = "btmo_system_state",
                row = JSONObject().apply {
                    put("key", "oun_ba_man_config")
                    put("value", payload)
                },
                jwt = session.supabaseJwt,
                upsertConflictColumn = "key"
            ).getOrThrow()
        }
    }

    suspend fun saveRegistrationFormConfig(session: PortalAuthSession, config: RegistrationFormConfig): Result<Unit> = runCatching {
        requireAdminSession(session)
        check(session.role == UserRole.OWNER || session.role == UserRole.ADMIN) {
            "فقط مدیر ارشد یا مالک مجاز به ویرایش فیلدهای فرم ثبت‌نام است."
        }
        localRegFormConfig.value = config
        val payload = JSONObject().apply {
            put("enabled", config.enabled)
            val arr = JSONArray()
            config.fields.forEach { f ->
                arr.put(JSONObject().apply {
                    put("id", f.id)
                    put("label", f.label)
                    put("placeholder", f.placeholder)
                    put("fieldType", f.fieldType)
                    put("step", f.step)
                    put("required", f.required)
                    put("options", JSONArray(f.options))
                    put("active", f.active)
                })
            }
            put("fields", arr)
        }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.savePortalConfig(session.token, "registration_form_config", payload).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.insertRow(
                table = "btmo_system_state",
                row = JSONObject().apply {
                    put("key", "registration_form_config")
                    put("value", payload)
                },
                jwt = session.supabaseJwt,
                upsertConflictColumn = "key"
            ).getOrThrow()
        }
    }

    // --- SUPPORT TICKETS & NOTIFICATIONS ---

    suspend fun createTicket(
        session: PortalAuthSession,
        subject: String,
        category: String,
        priority: String,
        initialMessage: String,
        messageType: String = "TEXT",
        audioUrl: String = "",
        audioFileName: String = "",
        audioMime: String = "",
        audioSizeBytes: Long = 0L,
        durationSec: Int = 0
    ): Result<SupportTicket> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) { "برای ثبت تیکت پشتیبانی ابتدا وارد شوید." }
        require(subject.trim().length >= 3) { "موضوع تیکت باید حداقل ۳ کاراکتر باشد." }
        val isVoice = messageType.equals("VOICE", ignoreCase = true) || audioUrl.isNotBlank()
        if (isVoice) {
            require(audioUrl.isNotBlank()) { "فایل پیام صوتی معتبر نیست." }
        } else {
            require(initialMessage.trim().isNotEmpty()) { "متن پیام تیکت الزامی است." }
        }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val (ticket, msg) = AdminAuthClient.createTicket(
                token = session.token,
                subject = subject,
                category = category,
                priority = priority,
                initialMessage = initialMessage,
                messageType = if (isVoice) "VOICE" else "TEXT",
                audioUrl = audioUrl,
                audioFileName = audioFileName,
                audioMime = audioMime,
                audioSizeBytes = audioSizeBytes,
                durationSec = durationSec
            ).getOrThrow()
            localTickets.upsertLocal(ticket.id, { it.id }, ticket)
            localTicketMessages.upsertLocal(msg.id, { it.id }, msg)
            ticket
        } else {
            val tId = "tkt_${System.currentTimeMillis()}"
            val ticket = SupportTicket(
                id = tId,
                userId = session.userId,
                userName = session.displayName.ifBlank { session.phone },
                phone = session.phone,
                subject = subject.trim().take(160),
                category = category.ifBlank { "GENERAL" },
                status = "OPEN",
                priority = priority.ifBlank { "NORMAL" },
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            val mId = "tmsg_${System.currentTimeMillis()}"
            val msg = SupportTicketMessage(
                id = mId,
                ticketId = tId,
                senderId = session.userId,
                senderName = session.displayName.ifBlank { session.phone },
                isAdmin = session.isAdminSession,
                body = initialMessage.trim().take(3000),
                messageType = if (isVoice) "VOICE" else "TEXT",
                audioUrl = audioUrl,
                audioFileName = audioFileName,
                audioMime = audioMime,
                audioSizeBytes = audioSizeBytes,
                durationSec = durationSec,
                createdAt = Timestamp.now()
            )
            if (shouldUseDirectSupabase(session)) {
                SupabaseRestClient.insertRow(
                    table = "support_tickets",
                    row = JSONObject().apply {
                        put("id", tId)
                        put("user_id", ticket.userId)
                        put("user_name", ticket.userName.ifBlank { "کاربر MOK" })
                        put("user_phone", ticket.phone)
                        put("phone", ticket.phone)
                        put("subject", ticket.subject)
                        put("category", ticket.category)
                        put("priority", ticket.priority)
                        put("status", "OPEN")
                    },
                    jwt = session.supabaseJwt
                ).getOrThrow()
                val encodedBody = if (isVoice) {
                    val vPayload = JSONObject().apply {
                        put("t", "VOICE")
                        put("u", audioUrl)
                        put("n", audioFileName.ifBlank { "voice_ticket.m4a" })
                        put("m", audioMime.ifBlank { "audio/mp4" })
                        put("s", audioSizeBytes)
                        put("d", durationSec)
                        put("c", msg.body)
                    }.toString()
                    "[[MOK_VOICE:$vPayload]]"
                } else {
                    msg.body
                }
                SupabaseRestClient.insertRow(
                    table = "support_ticket_messages",
                    row = JSONObject().apply {
                        put("id", mId)
                        put("ticket_id", tId)
                        put("sender_id", msg.senderId)
                        put("sender_name", msg.senderName.ifBlank { "کاربر MOK" })
                        put("sender_role", session.role.backendValue)
                        put("is_admin", msg.isAdmin)
                        put("body", encodedBody)
                    },
                    jwt = session.supabaseJwt
                ).getOrThrow()
            }
            localTickets.upsertLocal(tId, { it.id }, ticket)
            localTicketMessages.upsertLocal(mId, { it.id }, msg)
            ticket
        }
    }

    suspend fun uploadTicketVoiceBytes(
        session: PortalAuthSession,
        ticketId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Result<String> = runCatching {
        check(session.authenticated) { "برای ارسال پیام صوتی ابتدا وارد شوید." }
        require(bytes.isNotEmpty()) { "فایل صوتی خالی است." }
        require(bytes.size <= 10 * 1024 * 1024) { "حجم پیام صوتی نباید بیش از ۱۰ مگابایت باشد." }
        val base64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val res = if (ticketId.isNotBlank()) {
                AdminAuthClient.uploadTicketVoice(
                    token = session.token,
                    ticketId = ticketId,
                    fileName = fileName,
                    mimeType = mimeType,
                    base64Data = base64
                ).map { it.optString("url") }
            } else {
                AdminAuthClient.uploadPortalMedia(
                    token = session.token,
                    folder = "support_voice",
                    fileName = fileName,
                    mimeType = mimeType,
                    bytes = bytes
                )
            }
            res.getOrThrow().also {
                require(it.isNotBlank()) { "نشانی فایل صوتی دریافت نشد." }
            }
        } else {
            "data:$mimeType;base64,$base64"
        }
    }

    suspend fun replyTicket(
        session: PortalAuthSession,
        ticketId: String,
        body: String,
        messageType: String = "TEXT",
        audioUrl: String = "",
        audioFileName: String = "",
        audioMime: String = "",
        audioSizeBytes: Long = 0L,
        durationSec: Int = 0
    ): Result<Unit> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) { "ابتدا وارد شوید." }
        require(ticketId.isNotBlank())
        val isVoice = messageType.equals("VOICE", ignoreCase = true) || audioUrl.isNotBlank()
        if (isVoice) {
            require(audioUrl.isNotBlank()) { "آدرس فایل صوتی معتبر نیست." }
        } else {
            require(body.trim().isNotEmpty()) { "متن پاسخ نمی‌تواند خالی باشد." }
        }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val msg = AdminAuthClient.replyTicket(
                token = session.token,
                ticketId = ticketId,
                bodyText = body,
                messageType = if (isVoice) "VOICE" else "TEXT",
                audioUrl = audioUrl,
                audioFileName = audioFileName,
                audioMime = audioMime,
                audioSizeBytes = audioSizeBytes,
                durationSec = durationSec
            ).getOrThrow()
            localTicketMessages.upsertLocal(msg.id, { it.id }, msg)
        } else {
            val mId = "tmsg_${System.currentTimeMillis()}"
            val msg = SupportTicketMessage(
                id = mId,
                ticketId = ticketId,
                senderId = session.userId,
                senderName = session.displayName.ifBlank { session.phone },
                isAdmin = session.isAdminSession,
                body = body.trim().take(3000),
                messageType = if (isVoice) "VOICE" else "TEXT",
                audioUrl = audioUrl,
                audioFileName = audioFileName,
                audioMime = audioMime,
                audioSizeBytes = audioSizeBytes,
                durationSec = durationSec,
                createdAt = Timestamp.now()
            )
            if (shouldUseDirectSupabase(session)) {
                val encodedBody = if (isVoice) {
                    val vPayload = JSONObject().apply {
                        put("t", "VOICE")
                        put("u", audioUrl)
                        put("n", audioFileName.ifBlank { "voice_reply.m4a" })
                        put("m", audioMime.ifBlank { "audio/mp4" })
                        put("s", audioSizeBytes)
                        put("d", durationSec)
                        put("c", msg.body)
                    }.toString()
                    "[[MOK_VOICE:$vPayload]]"
                } else {
                    msg.body
                }
                SupabaseRestClient.insertRow(
                    table = "support_ticket_messages",
                    row = JSONObject().apply {
                        put("id", mId)
                        put("ticket_id", ticketId)
                        put("sender_id", msg.senderId)
                        put("sender_name", msg.senderName.ifBlank { "کاربر MOK" })
                        put("sender_role", session.role.backendValue)
                        put("is_admin", msg.isAdmin)
                        put("body", encodedBody)
                    },
                    jwt = session.supabaseJwt
                ).getOrThrow()
                if (session.isAdminSession) {
                    SupabaseRestClient.patchRows(
                        table = "support_tickets",
                        filterQuery = "?id=eq.${URLEncoder.encode(ticketId, "UTF-8")}",
                        patch = JSONObject().put("status", "ANSWERED"),
                        jwt = session.supabaseJwt
                    )
                }
            }
            localTicketMessages.upsertLocal(mId, { it.id }, msg)
        }
        val existing = localTickets.value.firstOrNull { it.id == ticketId }
        if (existing != null && session.isAdminSession) {
            localTickets.upsertLocal(ticketId, { it.id }, existing.copy(status = "ANSWERED", updatedAt = Timestamp.now()))
        }
    }

    suspend fun updateTicketStatus(session: PortalAuthSession, ticketId: String, status: String): Result<Unit> = runCatching {
        requireAdminSession(session, "REQUESTS")
        require(status in listOf("OPEN", "IN_PROGRESS", "ANSWERED", "CLOSED"))
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.updateTicketStatus(session.token, ticketId, status).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.patchRows(
                table = "support_tickets",
                filterQuery = "?id=eq.${URLEncoder.encode(ticketId, "UTF-8")}",
                patch = JSONObject().put("status", status),
                jwt = session.supabaseJwt
            ).getOrThrow()
        }
        val existing = localTickets.value.firstOrNull { it.id == ticketId }
        if (existing != null) {
            localTickets.upsertLocal(ticketId, { it.id }, existing.copy(status = status, updatedAt = Timestamp.now()))
        }
    }

    suspend fun sendNotification(
        session: PortalAuthSession,
        title: String,
        body: String,
        category: String,
        routeKey: String,
        targetUserId: String = "",
        targetRole: String = "",
        targetOrganizationId: String = "",
        imageUrl: String = "",
        status: String = "PUBLISHED",
        scheduledAt: String = "",
        dedupKey: String = "",
        targetVersionCode: Int = 0,
        targetVersionName: String = "",
        downloadUrl: String = "",
        actionLabel: String = ""
    ): Result<Unit> = runCatching {
        requireAdminSession(session)
        require(title.trim().isNotEmpty() && body.trim().isNotEmpty()) { "عنوان و متن اعلان الزامی است." }
        val cleanDownload = downloadUrl.trim()
        if (cleanDownload.isNotBlank() && !com.example.util.UrlUtils.isSafeUpdateDownloadUrl(cleanDownload)) {
            throw IllegalArgumentException("نشانی دانلود نسخه جدید معتبر نیست (فقط HTTPS یا سرور رسمی موک مجاز است).")
        }
        val normalizedCategory = if (category.equals("UPDATE", ignoreCase = true) || category.equals("APP_UPDATE", ignoreCase = true)) {
            "APP_UPDATE"
        } else {
            category.ifBlank { "ANNOUNCEMENT" }
        }
        val resolvedRoute = routeKey.trim().ifBlank {
            if (normalizedCategory == "APP_UPDATE") "APP_UPDATE" else "HOME"
        }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val n = AdminAuthClient.sendNotification(
                token = session.token,
                title = title,
                bodyText = body,
                category = normalizedCategory,
                routeKey = resolvedRoute,
                targetUserId = targetUserId,
                targetRole = targetRole,
                targetOrganizationId = targetOrganizationId,
                imageUrl = imageUrl,
                status = status,
                scheduledAt = scheduledAt,
                dedupKey = dedupKey,
                targetVersionCode = targetVersionCode,
                targetVersionName = targetVersionName,
                downloadUrl = cleanDownload,
                actionLabel = actionLabel
            ).getOrThrow()
            localNotifications.upsertLocal(n.id, { it.id }, n)
        } else {
            val nId = "notif_${System.currentTimeMillis()}"
            val n = AppNotification(
                id = nId,
                targetUserId = targetUserId.trim(),
                targetRole = targetRole.trim(),
                targetOrganizationId = targetOrganizationId.trim(),
                title = title.trim().take(160),
                body = body.trim().take(1500),
                category = normalizedCategory,
                routeKey = resolvedRoute,
                imageUrl = imageUrl.trim(),
                targetVersionCode = targetVersionCode.coerceAtLeast(0),
                targetVersionName = targetVersionName.trim(),
                downloadUrl = cleanDownload,
                actionLabel = actionLabel.trim(),
                publishedAtText = if (status.equals("PUBLISHED", ignoreCase = true)) com.example.util.JalaliCalendar.formatTimestamp(Timestamp.now()) else "",
                status = status.ifBlank { "PUBLISHED" },
                scheduledAt = scheduledAt.trim(),
                deliveryStatus = if (status.equals("PUBLISHED", ignoreCase = true)) "DISPATCHED_PULL_READY" else status,
                createdAt = Timestamp.now()
            )
            if (shouldUseDirectSupabase(session)) {
                SupabaseRestClient.insertRow(
                    table = "notifications",
                    row = JSONObject().apply {
                        put("id", nId)
                        if (n.targetUserId.isNotBlank()) put("target_user_id", n.targetUserId)
                        put("target_role", n.targetRole)
                        put("title", n.title)
                        put("body", n.body)
                        put("category", n.category)
                        put("route_key", n.routeKey)
                        put("read_by", JSONArray())
                        put("is_read", false)
                        put("created_by", session.userId)
                    },
                    jwt = session.supabaseJwt
                ).getOrThrow()
            }
            localNotifications.upsertLocal(nId, { it.id }, n)
        }
    }

    suspend fun updateNotification(
        session: PortalAuthSession,
        notificationId: String,
        title: String,
        body: String,
        category: String,
        routeKey: String,
        targetUserId: String = "",
        targetRole: String = "",
        targetOrganizationId: String = "",
        imageUrl: String = "",
        status: String = "PUBLISHED",
        scheduledAt: String = "",
        targetVersionCode: Int = 0,
        targetVersionName: String = "",
        downloadUrl: String = "",
        actionLabel: String = ""
    ): Result<Unit> = runCatching {
        requireAdminSession(session)
        require(notificationId.isNotBlank())
        require(title.trim().isNotEmpty() && body.trim().isNotEmpty()) { "عنوان و متن اعلان الزامی است." }
        val cleanDownload = downloadUrl.trim()
        if (cleanDownload.isNotBlank() && !com.example.util.UrlUtils.isSafeUpdateDownloadUrl(cleanDownload)) {
            throw IllegalArgumentException("نشانی دانلود نسخه جدید معتبر نیست (فقط HTTPS یا سرور رسمی موک مجاز است).")
        }
        val normalizedCategory = if (category.equals("UPDATE", ignoreCase = true) || category.equals("APP_UPDATE", ignoreCase = true)) {
            "APP_UPDATE"
        } else {
            category.ifBlank { "ANNOUNCEMENT" }
        }
        val resolvedRoute = routeKey.trim().ifBlank {
            if (normalizedCategory == "APP_UPDATE") "APP_UPDATE" else "HOME"
        }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val updated = AdminAuthClient.updateNotification(
                token = session.token,
                notificationId = notificationId,
                title = title,
                bodyText = body,
                category = normalizedCategory,
                routeKey = resolvedRoute,
                targetUserId = targetUserId,
                targetRole = targetRole,
                targetOrganizationId = targetOrganizationId,
                imageUrl = imageUrl,
                status = status,
                scheduledAt = scheduledAt,
                targetVersionCode = targetVersionCode,
                targetVersionName = targetVersionName,
                downloadUrl = cleanDownload,
                actionLabel = actionLabel
            ).getOrThrow()
            localNotifications.upsertLocal(updated.id, { it.id }, updated)
        } else {
            val prev = localNotifications.value.firstOrNull { it.id == notificationId } ?: AppNotification(id = notificationId)
            val next = prev.copy(
                title = title.trim().take(160),
                body = body.trim().take(1500),
                category = normalizedCategory,
                routeKey = resolvedRoute,
                targetUserId = targetUserId.trim(),
                targetRole = targetRole.trim(),
                targetOrganizationId = targetOrganizationId.trim(),
                imageUrl = imageUrl.trim(),
                targetVersionCode = targetVersionCode.coerceAtLeast(0),
                targetVersionName = targetVersionName.trim(),
                downloadUrl = cleanDownload,
                actionLabel = actionLabel.trim(),
                status = status.ifBlank { "PUBLISHED" },
                scheduledAt = scheduledAt.trim()
            )
            localNotifications.upsertLocal(notificationId, { it.id }, next)
        }
    }

    suspend fun loadMoreNotifications(session: PortalAuthSession, offset: Int, limit: Int = 30): Result<Int> = runCatching {
        if (!session.authenticated || session.token.isBlank() || !AdminAuthClient.isConfigured()) return@runCatching 0
        val extra = AdminAuthClient.listNotifications(session.token, limit = limit, offset = offset).getOrThrow()
        if (extra.isNotEmpty()) {
            val merged = (localNotifications.value + extra).distinctBy { it.id }
            localNotifications.value = merged
        }
        extra.size
    }

    suspend fun markNotificationRead(session: PortalAuthSession, notificationId: String): Result<Unit> = runCatching {
        if (!session.authenticated || session.userId.isBlank()) {
            localNotifications.value = localNotifications.value.map { n ->
                if (n.id == notificationId) n.copy(isRead = true) else n
            }
            return@runCatching
        }
        val actorKey = if (session.isAdminSession && session.username.isNotBlank()) "admin:${session.username}" else session.userId
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.markNotificationRead(session.token, notificationId)
        } else if (shouldUseDirectSupabase(session)) {
            val current = localNotifications.value.firstOrNull { it.id == notificationId }
            val nextReadBy = ((current?.readBy.orEmpty()) + session.userId + actorKey).distinct()
            SupabaseRestClient.patchRows(
                table = "notifications",
                filterQuery = "?id=eq.${URLEncoder.encode(notificationId, "UTF-8")}",
                patch = JSONObject().apply {
                    put("is_read", true)
                    put("read_by", JSONArray(nextReadBy))
                },
                jwt = session.supabaseJwt
            )
        }
        localNotifications.value = localNotifications.value.map { n ->
            if (n.id == notificationId) {
                n.copy(isRead = true, readBy = (n.readBy + session.userId + actorKey).distinct())
            } else n
        }
    }

    suspend fun markAllNotificationsRead(session: PortalAuthSession): Result<Unit> = runCatching {
        val actorKey = if (session.isAdminSession && session.username.isNotBlank()) "admin:${session.username}" else session.userId
        if (session.authenticated && AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.markAllNotificationsRead(session.token)
        }
        localNotifications.value = localNotifications.value.map { n ->
            n.copy(
                isRead = true,
                readBy = if (session.userId.isNotBlank()) (n.readBy + session.userId + actorKey).distinct() else n.readBy
            )
        }
    }

    // --- NEWS POSTS, LIKES & COMMENTS ---

    suspend fun toggleNewsLike(newsId: String, currentlyLiked: Boolean) {
        val delta = if (currentlyLiked) -1 else 1
        localNewsPosts.value = localNewsPosts.value.map { post ->
            if (post.id == newsId) {
                post.copy(likesCount = (post.likesCount + delta).coerceAtLeast(0))
            } else post
        }
        if (SupabaseConfig.isSupabaseConfigured()) {
            SupabaseRestClient.callRpc(
                fnName = "mok_increment_news_like",
                body = JSONObject().put("p_news_id", newsId).put("p_delta", delta)
            ).onSuccess { raw ->
                val nextCount = raw.trim().toIntOrNull()
                if (nextCount != null && nextCount >= 0) {
                    localNewsPosts.value = localNewsPosts.value.map { post ->
                        if (post.id == newsId) post.copy(likesCount = nextCount) else post
                    }
                }
            }
        }
        runCatching {
            val target = localNewsPosts.value.firstOrNull { it.id == newsId } ?: return@runCatching
            db?.collection("news_posts")?.document(newsId)?.update("likesCount", target.likesCount)?.await()
        }
    }

    suspend fun addNewsComment(
        session: PortalAuthSession,
        newsId: String,
        body: String
    ): Result<NewsComment> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) {
            "برای ثبت نظر، لطفاً حساب کاربری خود را ایجاد کنید یا وارد شوید."
        }
        val cleanBody = body.trim()
        require(cleanBody.isNotEmpty()) { "متن نظر نمی‌تواند خالی باشد." }
        val commentId = "ncmt_${System.currentTimeMillis()}"
        val comment = NewsComment(
            id = commentId,
            newsId = newsId,
            userId = session.userId,
            userName = session.displayName.ifBlank { session.phone.ifBlank { "کاربر MOK" } },
            body = cleanBody.take(1500),
            createdAtText = "هم‌اکنون",
            createdAt = Timestamp.now()
        )
        if (SupabaseConfig.isSupabaseConfigured() && SupabaseConfig.isValidJwt(session.supabaseJwt)) {
            SupabaseRestClient.insertRow(
                table = "news_comments",
                row = JSONObject().apply {
                    put("id", comment.id)
                    put("news_id", comment.newsId)
                    put("user_id", comment.userId)
                    put("user_name", comment.userName)
                    put("body", comment.body)
                    put("created_at_text", comment.createdAtText)
                },
                jwt = session.supabaseJwt
            ).getOrThrow()
        }
        localNewsComments.value = listOf(comment) + localNewsComments.value
        localNewsPosts.value = localNewsPosts.value.map { post ->
            if (post.id == newsId) post.copy(commentsCount = post.commentsCount + 1) else post
        }
        runCatching {
            db?.collection("news_comments")?.document(commentId)?.set(
                mapOf(
                    "newsId" to comment.newsId,
                    "userId" to comment.userId,
                    "userName" to comment.userName,
                    "body" to comment.body,
                    "createdAtText" to comment.createdAtText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )?.await()
            val updatedPost = localNewsPosts.value.firstOrNull { it.id == newsId }
            if (updatedPost != null) {
                db?.collection("news_posts")?.document(newsId)?.update("commentsCount", updatedPost.commentsCount)?.await()
            }
        }
        comment
    }

    suspend fun saveNewsPost(session: PortalAuthSession, post: NewsPost): Result<Unit> = runCatching {
        requireAdminSession(session)
        if (session.role != UserRole.OWNER && !session.hasPermission("MEDIA") && !session.hasPermission("PAGES")) {
            error("دسترسی به مدیریت اخبار برای حساب شما مجاز نیست.")
        }
        require(post.title.trim().isNotEmpty()) { "عنوان خبر الزامی است." }
        val id = post.id.ifBlank { "news_${System.currentTimeMillis()}" }
        val clean = post.copy(
            id = id,
            title = post.title.trim().take(200),
            summary = post.summary.trim().take(600),
            body = post.body.trim().take(6000),
            category = NewsCategory.fromKey(post.category).key,
            publisherName = post.publisherName.ifBlank { "روابط عمومی MOK" }.trim().take(120),
            publishedAtText = post.publishedAtText.ifBlank { "منتشرشده در MOK" }.trim().take(80),
            mediaType = post.mediaType.ifBlank { "TEXT" }.uppercase(),
            imageUrl = post.imageUrl.trim().take(800),
            videoUrl = post.videoUrl.trim().take(800),
            downloadUrl = post.downloadUrl.trim().take(800),
            externalLink = post.externalLink.trim().take(800)
        )
        localNewsPosts.upsertLocal(id, { it.id }, clean)
        syncToBackendAndFirestore(
            session, "news_posts", id,
            mapOf(
                "title" to clean.title,
                "summary" to clean.summary,
                "body" to clean.body,
                "category" to clean.category,
                "publisherName" to clean.publisherName,
                "publishedAtText" to clean.publishedAtText,
                "mediaType" to clean.mediaType,
                "imageUrl" to clean.imageUrl,
                "videoUrl" to clean.videoUrl,
                "downloadUrl" to clean.downloadUrl,
                "externalLink" to clean.externalLink,
                "likesCount" to clean.likesCount,
                "commentsCount" to clean.commentsCount,
                "published" to clean.published,
                "pinned" to clean.pinned,
                "sortOrder" to clean.sortOrder.coerceIn(0L, 10000L)
            ),
            isNew = post.id.isBlank()
        )
    }

    suspend fun deleteNewsPost(session: PortalAuthSession, id: String): Result<Unit> = runCatching {
        requireAdminSession(session)
        if (session.role != UserRole.OWNER && !session.hasPermission("MEDIA") && !session.hasPermission("PAGES")) {
            error("دسترسی به حذف خبر برای حساب شما مجاز نیست.")
        }
        require(id.isNotBlank())
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.deleteCmsItem(session.token, "news_posts", id).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.deleteRows("news_posts", "?id=eq.${URLEncoder.encode(id, "UTF-8")}", session.supabaseJwt).getOrThrow()
        }
        localNewsPosts.value = localNewsPosts.value.filterNot { it.id == id }
        runCatching { db?.collection("news_posts")?.document(id)?.delete()?.await() }
    }

    // --- INTERNAL BANNERS ---

    suspend fun saveInternalBanner(session: PortalAuthSession, banner: InternalBanner): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        require(banner.title.trim().isNotEmpty()) { "عنوان بنر اطلاع‌رسانی الزامی است." }
        val id = banner.id.ifBlank { "banner_${System.currentTimeMillis()}" }
        val clean = banner.copy(
            id = id,
            title = banner.title.trim().take(160),
            subtitle = banner.subtitle.trim().take(500),
            ctaLabel = banner.ctaLabel.ifBlank { "مشاهده" }.trim().take(60),
            placement = banner.placement.ifBlank { "ALL" }.uppercase(),
            targetRouteKey = banner.targetRouteKey.ifBlank { "PROGRAMS" }
        )
        localInternalBanners.upsertLocal(id, { it.id }, clean)
        syncToBackendAndFirestore(
            session, "internal_banners", id,
            mapOf(
                "title" to clean.title,
                "subtitle" to clean.subtitle,
                "ctaLabel" to clean.ctaLabel,
                "placement" to clean.placement,
                "targetRouteKey" to clean.targetRouteKey,
                "accentColorHex" to clean.accentColorHex,
                "active" to clean.active,
                "sortOrder" to clean.sortOrder.coerceIn(0L, 10000L)
            ),
            isNew = banner.id.isBlank()
        )
    }

    suspend fun deleteInternalBanner(session: PortalAuthSession, id: String): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        require(id.isNotBlank())
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.deleteCmsItem(session.token, "internal_banners", id).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.deleteRows("internal_banners", "?id=eq.${URLEncoder.encode(id, "UTF-8")}", session.supabaseJwt).getOrThrow()
        }
        localInternalBanners.value = localInternalBanners.value.filterNot { it.id == id }
        runCatching { db?.collection("internal_banners")?.document(id)?.delete()?.await() }
    }

    // --- BARG RIZAN MONTHLY SHOWCASE, REACTIONS & CHALLENGERS ---

    fun toggleBargRizanLike(entryId: String, currentlyLiked: Boolean) {
        val delta = if (currentlyLiked) -1 else 1
        localBargRizanEntries.value = localBargRizanEntries.value.map { entry ->
            if (entry.id == entryId) {
                entry.copy(likesCount = (entry.likesCount + delta).coerceAtLeast(0))
            } else entry
        }
    }

    fun toggleBargRizanEmoji(entryId: String, emojiSymbol: String, currentlyActive: Boolean) {
        val delta = if (currentlyActive) -1 else 1
        localBargRizanEntries.value = localBargRizanEntries.value.map { entry ->
            if (entry.id == entryId) {
                val updatedMap = entry.emojiCounts.toMutableMap()
                val nextCount = ((updatedMap[emojiSymbol] ?: 0) + delta).coerceAtLeast(0)
                updatedMap[emojiSymbol] = nextCount
                entry.copy(emojiCounts = updatedMap)
            } else entry
        }
    }

    suspend fun addBargRizanComment(
        session: PortalAuthSession,
        entryId: String,
        body: String
    ): Result<BargRizanComment> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) {
            "برای ثبت دیدگاه درباره اجراهای برگ‌ریزان، لطفاً ابتدا وارد شوید."
        }
        val cleanBody = body.trim()
        require(cleanBody.isNotEmpty()) { "متن دیدگاه نمی‌تواند خالی باشد." }
        val comment = BargRizanComment(
            id = "brc_${System.currentTimeMillis()}",
            entryId = entryId,
            userId = session.userId,
            userName = session.displayName.ifBlank { session.phone.ifBlank { "عضو MOK" } },
            body = cleanBody.take(1000),
            createdAtText = "هم‌اکنون"
        )
        if (SupabaseConfig.isSupabaseConfigured() && SupabaseConfig.isValidJwt(session.supabaseJwt)) {
            SupabaseRestClient.insertRow(
                table = "barg_rizan_comments",
                row = JSONObject().apply {
                    put("id", comment.id)
                    put("entry_id", comment.entryId)
                    put("user_id", comment.userId)
                    put("user_name", comment.userName)
                    put("body", comment.body)
                    put("created_at_text", comment.createdAtText)
                },
                jwt = session.supabaseJwt
            ).getOrThrow()
        }
        localBargRizanComments.value = listOf(comment) + localBargRizanComments.value
        localBargRizanEntries.value = localBargRizanEntries.value.map { entry ->
            if (entry.id == entryId) entry.copy(commentsCount = entry.commentsCount + 1) else entry
        }
        comment
    }

    suspend fun submitBargRizanChallenger(
        session: PortalAuthSession,
        performerName: String,
        title: String,
        intro: String,
        organizationTitle: String,
        genreOrInstrument: String,
        videoUrl: String = "",
        challengerNote: String = ""
    ): Result<BargRizanMonthlyEntry> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) {
            "برای ارسال اثر در رقابت برگ‌ریزان، ابتدا وارد حساب خود شوید."
        }
        require(performerName.trim().isNotEmpty()) { "نام گروه یا هنرمند الزامی است." }
        require(title.trim().isNotEmpty()) { "عنوان اثر ارسالی الزامی است." }
        require(intro.trim().isNotEmpty()) { "معرفی کوتاه اثر الزامی است." }
        val currentMonth = SeedData.defaultBargRizanMonths.first()
        val entry = BargRizanMonthlyEntry(
            id = "br_chal_${System.currentTimeMillis()}",
            monthKey = currentMonth.first,
            monthTitle = currentMonth.second,
            isCurrentMonth = true,
            performerOrGroupName = performerName.trim().take(160),
            title = title.trim().take(180),
            intro = intro.trim().take(600),
            fullStory = challengerNote.trim().ifBlank { intro.trim() }.take(2000),
            organizationTitle = organizationTitle.trim().ifBlank { "تشکل‌های موسیقی کرمانشاه" }.take(140),
            genreOrInstrument = genreOrInstrument.trim().take(120),
            videoUrl = videoUrl.trim().take(500),
            status = "PENDING_CHALLENGER",
            challengerNote = challengerNote.trim().take(500)
        )
        if (SupabaseConfig.isSupabaseConfigured() && SupabaseConfig.isValidJwt(session.supabaseJwt)) {
            SupabaseRestClient.insertRow(
                table = "barg_rizan_entries",
                row = JSONObject().apply {
                    put("id", entry.id)
                    put("month_key", entry.monthKey)
                    put("month_title", entry.monthTitle)
                    put("is_current_month", entry.isCurrentMonth)
                    put("performer_or_group_name", entry.performerOrGroupName)
                    put("title", entry.title)
                    put("intro", entry.intro)
                    put("full_story", entry.fullStory)
                    put("organization_title", entry.organizationTitle)
                    put("genre_or_instrument", entry.genreOrInstrument)
                    put("video_url", entry.videoUrl)
                    put("status", "PENDING_CHALLENGER")
                    put("challenger_note", entry.challengerNote)
                    put("submitted_by", session.userId)
                },
                jwt = session.supabaseJwt
            ).getOrThrow()
        }
        localBargRizanEntries.value = listOf(entry) + localBargRizanEntries.value
        entry
    }

    suspend fun approveAndReplaceBargRizanWinner(
        session: PortalAuthSession,
        challengerId: String,
        replaceEntryId: String? = null
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "MEDIA")
        val targetChallenger = localBargRizanEntries.value.firstOrNull { it.id == challengerId }
            ?: error("اثر رقیب یافت نشد.")
        if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.patchRows(
                table = "barg_rizan_entries",
                filterQuery = "?id=eq.${URLEncoder.encode(challengerId, "UTF-8")}",
                patch = JSONObject().put("status", "APPROVED").put("is_current_month", true),
                jwt = session.supabaseJwt
            ).getOrThrow()
            if (!replaceEntryId.isNullOrBlank()) {
                SupabaseRestClient.patchRows(
                    table = "barg_rizan_entries",
                    filterQuery = "?id=eq.${URLEncoder.encode(replaceEntryId, "UTF-8")}",
                    patch = JSONObject().put("status", "REPLACED").put("is_current_month", false),
                    jwt = session.supabaseJwt
                ).getOrThrow()
            }
        }
        localBargRizanEntries.value = localBargRizanEntries.value.map { entry ->
            when {
                entry.id == challengerId -> entry.copy(status = "APPROVED", isCurrentMonth = true)
                replaceEntryId != null && entry.id == replaceEntryId -> entry.copy(status = "REPLACED", isCurrentMonth = false)
                else -> entry
            }
        }
        val currentBanner = localInternalBanners.value.firstOrNull { it.id == "banner_barg_rizan_month" }
        if (currentBanner != null) {
            localInternalBanners.upsertLocal(
                currentBanner.id,
                { it.id },
                currentBanner.copy(
                    title = "برگ‌ریزان ماهانه: ${targetChallenger.performerOrGroupName} برگزیده شد",
                    subtitle = targetChallenger.title
                )
            )
        }
    }

    // --- NOTABLE MEMBERS HONOR GAZETTE (REAL SERVER / ADMIN DATA ONLY) ---

    suspend fun saveNotableMember(session: PortalAuthSession, member: NotableMember): Result<Unit> = runCatching {
        requireAdminSession(session)
        if (session.role != UserRole.OWNER && !session.hasPermission("PAGES") && !session.hasPermission("ARTISTS")) {
            error("دسترسی به مدیریت اعضای شاخص برای حساب شما مجاز نیست.")
        }
        require(member.fullName.trim().isNotEmpty()) { "نام و نام خانوادگی عضو شاخص الزامی است." }
        require(member.titleOrRole.trim().isNotEmpty()) { "عنوان نقش یا افتخار عضو الزامی است." }
        val id = member.id.ifBlank { "honor_${System.currentTimeMillis()}" }
        val clean = member.copy(
            id = id,
            fullName = member.fullName.trim().take(160),
            titleOrRole = member.titleOrRole.trim().take(200),
            sector = NotableMemberSector.fromKey(member.sector).key,
            organizationOrGroup = member.organizationOrGroup.trim().take(180),
            instrumentOrSpecialty = member.instrumentOrSpecialty.trim().take(160),
            achievementQuote = member.achievementQuote.trim().take(600),
            story = member.story.trim().take(4000),
            photoUrl = member.photoUrl.trim().take(800),
            editionTitle = member.editionTitle.ifBlank { "ویژه‌نامه افتخار MOK" }.trim().take(140),
            createdAtText = member.createdAtText.ifBlank { "منتشرشده در روزنامه افتخار MOK" }
        )
        localNotableMembers.upsertLocal(id, { it.id }, clean)
        syncToBackendAndFirestore(
            session, "notable_members", id,
            mapOf(
                "fullName" to clean.fullName,
                "titleOrRole" to clean.titleOrRole,
                "sector" to clean.sector,
                "organizationOrGroup" to clean.organizationOrGroup,
                "instrumentOrSpecialty" to clean.instrumentOrSpecialty,
                "achievementQuote" to clean.achievementQuote,
                "story" to clean.story,
                "photoUrl" to clean.photoUrl,
                "editionTitle" to clean.editionTitle,
                "featured" to clean.featured,
                "published" to clean.published,
                "sortOrder" to clean.sortOrder.coerceIn(0L, 10000L),
                "createdAtText" to clean.createdAtText
            ),
            isNew = member.id.isBlank()
        )
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.savePortalConfig(
                session.token,
                "mok_notable_members",
                SupabaseMappers.encodeNotableMembers(localNotableMembers.value)
            )
        }
    }

    suspend fun deleteNotableMember(session: PortalAuthSession, id: String): Result<Unit> = runCatching {
        requireAdminSession(session)
        if (session.role != UserRole.OWNER && !session.hasPermission("PAGES") && !session.hasPermission("ARTISTS")) {
            error("دسترسی به حذف عضو شاخص برای حساب شما مجاز نیست.")
        }
        require(id.isNotBlank())
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.deleteCmsItem(session.token, "notable_members", id).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.deleteRows("notable_members", "?id=eq.${URLEncoder.encode(id, "UTF-8")}", session.supabaseJwt).getOrThrow()
        }
        localNotableMembers.value = localNotableMembers.value.filterNot { it.id == id }
        runCatching { db?.collection("notable_members")?.document(id)?.delete()?.await() }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.savePortalConfig(
                session.token,
                "mok_notable_members",
                SupabaseMappers.encodeNotableMembers(localNotableMembers.value)
            )
        }
    }

    suspend fun uploadNotableMemberPhoto(
        session: PortalAuthSession,
        fileName: String,
        bytes: ByteArray,
        mimeType: String
    ): Result<String> = runCatching {
        requireAdminSession(session)
        require(bytes.isNotEmpty()) { "فایل تصویر انتخاب‌شده خالی است." }
        require(bytes.size <= 10 * 1024 * 1024) { "حجم تصویر نباید بیشتر از ۱۰ مگابایت باشد." }
        val cleanMime = mimeType.ifBlank { "image/jpeg" }.lowercase()
        require(cleanMime.startsWith("image/")) { "فقط فایل‌های تصویری مجاز هستند." }
        val safeName = fileName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "member.jpg" }
        SupabaseRestClient.uploadDocumentOrImage(
            objectPath = "notable-members/${System.currentTimeMillis()}_$safeName",
            bytes = bytes,
            mimeType = cleanMime,
            jwt = session.supabaseJwt
        ).getOrThrow()
    }

    suspend fun uploadPublicMemberPhoto(
        session: PortalAuthSession,
        fileName: String,
        bytes: ByteArray,
        mimeType: String
    ): Result<String> = runCatching {
        check(session.authenticated) { "برای بارگذاری تصویر عضویت، ابتدا وارد حساب کاربری شوید." }
        require(bytes.isNotEmpty()) { "فایل تصویر انتخاب‌شده خالی است." }
        require(bytes.size <= 10 * 1024 * 1024) { "حجم تصویر نباید بیشتر از ۱۰ مگابایت باشد." }
        val cleanMime = mimeType.ifBlank { "image/jpeg" }.lowercase()
        require(cleanMime.startsWith("image/")) { "فقط فایل‌های تصویری مجاز هستند." }
        val safeName = fileName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "member.jpg" }
        SupabaseRestClient.uploadDocumentOrImage(
            objectPath = "notable-members/${System.currentTimeMillis()}_$safeName",
            bytes = bytes,
            mimeType = cleanMime,
            jwt = session.supabaseJwt
        ).getOrThrow()
    }

    suspend fun registerOrgMemberInGazette(
        session: PortalAuthSession,
        firstName: String,
        lastName: String,
        instrument: String,
        description: String,
        organizationName: String,
        trackType: String, // "ATLAS" or "ANGELS"
        photoUrl: String
    ): Result<NotableMember> = runCatching {
        val cleanFirst = firstName.trim()
        val cleanLast = lastName.trim()
        val cleanInst = instrument.trim()
        require(cleanFirst.isNotEmpty() && cleanLast.isNotEmpty()) { "نام و نام خانوادگی الزامی است." }
        require(cleanInst.isNotEmpty()) { "نام ساز تخصصی الزامی است." }
        val fullName = "$cleanFirst $cleanLast".trim().take(160)
        val isAngels = trackType.equals("ANGELS", ignoreCase = true)
        val sector = if (isAngels) NotableMemberSector.GOLDEN_ANGELS else NotableMemberSector.ATLAS
        val categoryLabel = if (isAngels) "انجلس (Angels)" else "اطلس (Atlas)"
        val id = "org_member_${System.currentTimeMillis()}"
        val member = NotableMember(
            id = id,
            fullName = fullName,
            titleOrRole = "$categoryLabel — $organizationName",
            sector = sector.key,
            organizationOrGroup = organizationName.trim().take(180),
            instrumentOrSpecialty = cleanInst.take(160),
            achievementQuote = description.trim().take(600),
            story = description.trim().take(2000),
            photoUrl = photoUrl.trim().take(800),
            editionTitle = "روزنامه افتخار $organizationName",
            featured = false,
            published = true,
            sortOrder = (localNotableMembers.value.size + 1).toLong(),
            createdAtText = "ثبت‌شده در $categoryLabel"
        )
        localNotableMembers.upsertLocal(id, { it.id }, member)

        val requestType = if (isAngels) "ANGELS" else "ATLAS"
        val userId = session.userId.ifBlank { "guest_${System.currentTimeMillis()}" }
        val phone = session.phone.ifBlank { "ثبت تشکل" }
        val reqDesc = buildString {
            append("نام و نام خانوادگی: $fullName | ساز: $cleanInst | دسته: $categoryLabel | تشکل: $organizationName")
            if (description.isNotBlank()) append(" | توضیحات: ${description.trim()}")
            if (photoUrl.isNotBlank()) append(" | تصویر: $photoUrl")
        }
        if (shouldUseDirectSupabase(session)) {
            val row = SupabaseRestClient.toSnakeCaseRow(
                docId = "req_${System.currentTimeMillis()}",
                fields = mapOf(
                    "userId" to userId,
                    "userName" to fullName,
                    "phone" to phone,
                    "requestType" to requestType,
                    "targetTitle" to "$categoryLabel — $organizationName",
                    "description" to reqDesc.take(2000),
                    "organizationId" to "",
                    "participantRole" to categoryLabel,
                    "instrument" to cleanInst,
                    "status" to "NEW"
                )
            )
            runCatching {
                SupabaseRestClient.insertRow("user_requests", row, session.supabaseJwt)
            }
        }
        runCatching {
            val map = mapOf(
                "userId" to userId,
                "userName" to fullName,
                "phone" to phone,
                "requestType" to requestType,
                "targetTitle" to "$categoryLabel — $organizationName",
                "description" to reqDesc.take(2000),
                "participantRole" to categoryLabel,
                "instrument" to cleanInst,
                "status" to "NEW",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db?.collection("requests")?.document("req_${System.currentTimeMillis()}")?.set(map)?.await()
        }
        member
    }

    // --- PROPOSALS & SUGGESTIONS PORTAL ---

    suspend fun submitSuggestion(
        session: PortalAuthSession,
        title: String,
        category: String,
        description: String
    ): Result<SuggestionItem> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) {
            "برای ثبت پیشنهاد، لطفاً ابتدا وارد حساب کاربری خود شوید."
        }
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        require(cleanTitle.length >= 3) { "عنوان پیشنهاد باید حداقل ۳ کاراکتر باشد." }
        require(cleanDesc.length >= 5) { "توضیحات پیشنهاد باید حداقل ۵ کاراکتر باشد." }
        val cleanCat = SuggestionCategory.fromKey(category)
        val id = "sug_${System.currentTimeMillis()}"
        val item = SuggestionItem(
            id = id,
            userId = session.userId,
            authorName = session.displayName.ifBlank { session.phone.ifBlank { "عضو MOK" } }.take(120),
            authorPhone = session.phone.take(40),
            title = cleanTitle.take(200),
            category = cleanCat.key,
            description = cleanDesc.take(4000),
            status = SuggestionStatus.PENDING.key,
            adminResponse = "",
            isPublicFeatured = false,
            createdAtText = "هم‌اکنون",
            createdAt = Timestamp.now()
        )
        if (SupabaseConfig.isSupabaseConfigured() && SupabaseConfig.isValidJwt(session.supabaseJwt)) {
            SupabaseRestClient.insertRow(
                table = "suggestions",
                row = JSONObject().apply {
                    put("id", item.id)
                    put("user_id", item.userId)
                    put("author_name", item.authorName)
                    put("author_phone", item.authorPhone)
                    put("title", item.title)
                    put("category", item.category)
                    put("description", item.description)
                    put("status", SuggestionStatus.PENDING.key)
                    put("admin_response", "")
                    put("is_public_featured", false)
                    put("created_at_text", item.createdAtText)
                },
                jwt = session.supabaseJwt
            ).getOrThrow()
        }
        localSuggestions.value = listOf(item) + localSuggestions.value
        runCatching {
            db?.collection("suggestions")?.document(id)?.set(
                mapOf(
                    "userId" to item.userId,
                    "authorName" to item.authorName,
                    "authorPhone" to item.authorPhone,
                    "title" to item.title,
                    "category" to item.category,
                    "description" to item.description,
                    "status" to item.status,
                    "adminResponse" to item.adminResponse,
                    "isPublicFeatured" to item.isPublicFeatured,
                    "createdAtText" to item.createdAtText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )?.await()
        }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.submitPortalRequest(
                token = session.token,
                userName = item.authorName,
                phone = item.authorPhone.ifBlank { "09000000000" },
                requestType = "SUGGESTION",
                targetTitle = "${cleanCat.titleFa}: ${item.title}",
                description = item.description
            )
        }
        item
    }

    suspend fun updateSuggestionStatus(
        session: PortalAuthSession,
        suggestionId: String,
        status: String,
        adminResponse: String,
        isPublicFeatured: Boolean
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "REQUESTS")
        require(suggestionId.isNotBlank())
        val normalizedStatus = SuggestionStatus.fromKey(status).key
        val cleanReply = adminResponse.trim().take(2000)
        if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.patchRows(
                table = "suggestions",
                filterQuery = "?id=eq.${URLEncoder.encode(suggestionId, "UTF-8")}",
                patch = JSONObject().apply {
                    put("status", normalizedStatus)
                    put("admin_response", cleanReply)
                    put("is_public_featured", isPublicFeatured)
                },
                jwt = session.supabaseJwt
            ).getOrThrow()
        }
        val existing = localSuggestions.value.firstOrNull { it.id == suggestionId }
        if (existing != null) {
            localSuggestions.upsertLocal(
                suggestionId,
                { it.id },
                existing.copy(
                    status = normalizedStatus,
                    adminResponse = cleanReply,
                    isPublicFeatured = isPublicFeatured
                )
            )
        }
        runCatching {
            db?.collection("suggestions")?.document(suggestionId)?.update(
                mapOf(
                    "status" to normalizedStatus,
                    "adminResponse" to cleanReply,
                    "isPublicFeatured" to isPublicFeatured,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )?.await()
        }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val publicItems = localSuggestions.value.filter { it.isPublicFeatured }
            AdminAuthClient.savePortalConfig(
                session.token,
                "mok_suggestions_public",
                SupabaseMappers.encodeSuggestions(publicItems)
            )
        }
    }

    // --- EVENT COUNTDOWN TIMERS & HOME DISPLAY SETTINGS ---

    suspend fun saveHomeEventsDisplayConfig(
        session: PortalAuthSession,
        config: HomeEventsDisplayConfig
    ): Result<Unit> = runCatching {
        requireAdminSession(session)
        check(session.role == UserRole.OWNER) {
            "فقط مالک سامانه مجاز به تغییر تنظیمات نمایش رویدادها در صفحه اصلی است."
        }
        val clean = config.copy(
            primaryEventId = config.primaryEventId.trim().take(128),
            infoBlockOrder = config.infoBlockOrder.ifEmpty {
                listOf("POSTER", "COUNTDOWN", "DESCRIPTION", "LOCATION", "ACTIONS")
            }
        )
        localHomeEventsDisplayConfig.value = clean
        val encoded = SupabaseMappers.encodeHomeEventsDisplayConfig(clean)
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.savePortalConfig(session.token, "mok_events_display_config", encoded).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.insertRow(
                table = "btmo_system_state",
                row = JSONObject().apply {
                    put("key", "mok_events_display_config")
                    put("value", encoded)
                },
                jwt = session.supabaseJwt,
                upsertConflictColumn = "key"
            ).getOrThrow()
        }
        recordLocalAudit(
            session = session,
            actionType = "UPDATE_HOME_EVENT_DISPLAY",
            targetType = "btmo_system_state",
            targetId = "mok_events_display_config",
            summary = "تغییر تنظیمات نمایش رویداد در صفحه اصلی (نمایش=${clean.showHomeWidget}، رویداد اصلی=${clean.primaryEventId.ifBlank { "خودکار" }})"
        )
    }

    internal suspend fun syncTimersForEvent(
        event: MusicEvent,
        session: PortalAuthSession
    ) {
        val linked = localEventTimers.value.filter { it.eventId == event.id }
        if (linked.isEmpty()) return
        val resolvedDate = event.resolvedDateText()
        val resolvedTime = event.resolvedTimeText()
        val resolvedTicket = event.ticketUrl
        val resolvedReg = event.registrationLink
        val resolvedPoster = event.imageUrl
        val updatedList = linked.map { timer ->
            val nextTarget = if (event.startEpochMs > 0L) event.startEpochMs else timer.targetEpochMs
            timer.copy(
                title = event.title.ifBlank { timer.title },
                displayTitle = if (timer.displayTitle.isBlank()) event.title else timer.displayTitle,
                eventDateText = resolvedDate.ifBlank { timer.eventDateText },
                eventTimeText = resolvedTime.ifBlank { timer.eventTimeText },
                targetEpochMs = nextTarget,
                location = event.location.ifBlank { timer.location },
                posterUrl = resolvedPoster.ifBlank { timer.posterUrl },
                ticketUrl = resolvedTicket.ifBlank { timer.ticketUrl },
                registrationUrl = resolvedReg.ifBlank { timer.registrationUrl }
            )
        }
        updatedList.forEach { updated ->
            localEventTimers.upsertLocal(updated.id, { it.id }, updated)
            runCatching {
                syncToBackendAndFirestore(
                    session = session,
                    collection = "event_countdown_timers",
                    docId = updated.id,
                    fields = timerFieldsMap(updated),
                    isNew = false
                )
            }
        }
    }

    private fun timerFieldsMap(clean: EventCountdownTimer): Map<String, Any> = buildMap {
        put("title", clean.title)
        put("eventDateText", clean.eventDateText)
        put("eventTimeText", clean.eventTimeText)
        put("targetEpochMs", clean.targetEpochMs)
        put("description", clean.description)
        put("location", clean.location)
        put("contactPhone", clean.contactPhone)
        put("ticketUrl", clean.ticketUrl)
        put("categoryScope", clean.categoryScope)
        put("active", clean.active)
        put("createdBy", clean.createdBy)
        put("sortOrder", clean.sortOrder.coerceIn(0L, 10000L))
        val effectiveEventId = clean.eventId.ifBlank {
            if (clean.campaignId.isNotBlank()) "campaign:${clean.campaignId}" else ""
        }
        if (effectiveEventId.isNotBlank()) put("eventId", effectiveEventId)
        put("displayTitle", clean.displayTitle)
        put("subText", clean.subText)
        put("posterUrl", clean.posterUrl)
        put("registrationUrl", clean.registrationUrl)
        put("displayStartEpochMs", clean.displayStartEpochMs)
        put("showDays", clean.showDays)
        put("showHours", clean.showHours)
        put("showMinutes", clean.showMinutes)
        put("showSeconds", clean.showSeconds)
        put("expiredMessage", clean.expiredMessage)
        put("cancelledMessage", clean.cancelledMessage)
        put("displayPlacement", clean.displayPlacement)
    }

    suspend fun saveEventTimer(session: PortalAuthSession, timer: EventCountdownTimer): Result<Unit> = runCatching {
        requireAdminSession(session, null)
        if (session.role != UserRole.OWNER &&
            !session.hasPermission("TIMERS") &&
            !session.hasPermission("EVENTS") &&
            !session.hasPermission("EVENTS_EDIT") &&
            !session.hasPermission("EVENTS_CREATE")
        ) {
            error("دسترسی به مدیریت شمارش معکوس رویداد برای حساب شما مجاز نیست.")
        }
        require(timer.title.trim().isNotEmpty() || timer.displayTitle.trim().isNotEmpty()) {
            "عنوان رویداد شمارش معکوس الزامی است."
        }
        require(timer.targetEpochMs > 0L) { "زمان هدف رویداد معتبر نیست." }
        require(PosterMediaValidator.isSafePosterUrl(timer.posterUrl)) {
            "نشانی پوستر شمارش معکوس معتبر یا ایمن نیست."
        }
        require(PosterMediaValidator.isSafeOptionalWebUrl(timer.ticketUrl)) {
            "لینک بلیت باید با http یا https آغاز شود."
        }
        require(PosterMediaValidator.isSafeOptionalWebUrl(timer.registrationUrl)) {
            "لینک ثبت‌نام باید با http یا https آغاز شود."
        }
        val id = timer.id.ifBlank { "timer_${System.currentTimeMillis()}" }
        val scope = CountdownScope.fromRaw(timer.categoryScope).key
        val placement = TimerDisplayPlacement.fromRaw(timer.displayPlacement).key
        val resolvedTitle = timer.title.ifBlank { timer.displayTitle }.trim().take(180)
        val cleanCampaignId = timer.campaignId.trim().take(128)
        val effectiveEventId = timer.eventId.trim().take(128).ifBlank {
            if (cleanCampaignId.isNotBlank()) "campaign:$cleanCampaignId" else ""
        }
        val clean = timer.copy(
            id = id,
            title = resolvedTitle,
            eventDateText = timer.eventDateText.trim().take(80),
            eventTimeText = timer.eventTimeText.trim().take(40),
            targetEpochMs = timer.targetEpochMs.coerceAtLeast(0L),
            description = timer.description.trim().take(2000),
            location = timer.location.trim().take(300),
            contactPhone = timer.contactPhone.trim().take(60),
            ticketUrl = timer.ticketUrl.trim().take(800),
            categoryScope = scope,
            createdBy = timer.createdBy.ifBlank { session.username.ifBlank { session.userId } },
            eventId = effectiveEventId,
            displayTitle = timer.displayTitle.trim().take(180).ifBlank { resolvedTitle },
            subText = timer.subText.trim().take(500),
            posterUrl = timer.posterUrl.trim().take(800),
            registrationUrl = timer.registrationUrl.trim().take(800),
            displayStartEpochMs = timer.displayStartEpochMs.coerceAtLeast(0L),
            expiredMessage = timer.expiredMessage.trim().take(400)
                .ifBlank { "این رویداد هم‌اکنون در حال برگزاری یا به پایان رسیده است." },
            cancelledMessage = timer.cancelledMessage.trim().take(400)
                .ifBlank { "این رویداد توسط برگزارکننده لغو شده است." },
            displayPlacement = placement,
            campaignId = cleanCampaignId
        )
        localEventTimers.upsertLocal(id, { it.id }, clean)
        syncToBackendAndFirestore(
            session = session,
            collection = "event_countdown_timers",
            docId = id,
            fields = timerFieldsMap(clean),
            isNew = timer.id.isBlank()
        )
        recordLocalAudit(session, "UPDATE_TIMER", "event_countdown_timers", id, "ثبت یا ویرایش شمارش معکوس: ${clean.resolvedTitle()}")
    }

    suspend fun deleteEventTimer(session: PortalAuthSession, id: String): Result<Unit> = runCatching {
        requireAdminSession(session, null)
        if (session.role != UserRole.OWNER &&
            !session.hasPermission("TIMERS") &&
            !session.hasPermission("EVENTS") &&
            !session.hasPermission("EVENTS_DELETE")
        ) {
            error("دسترسی به حذف شمارش معکوس مجاز نیست.")
        }
        require(id.isNotBlank())
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.deleteCmsItem(session.token, "event_countdown_timers", id).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.deleteRows("event_countdown_timers", "?id=eq.${URLEncoder.encode(id, "UTF-8")}", session.supabaseJwt).getOrThrow()
        }
        localEventTimers.value = localEventTimers.value.filterNot { it.id == id }
        runCatching { db?.collection("event_countdown_timers")?.document(id)?.delete()?.await() }
        recordLocalAudit(session, "DELETE_TIMER", "event_countdown_timers", id, "حذف تایمر رویداد $id")
    }

    // --- FREE-THINKING CHAIRS (کرسی‌های آزاداندیشی) ---

    suspend fun saveFreeThinkingChair(session: PortalAuthSession, chair: FreeThinkingChair): Result<Unit> = runCatching {
        requireAdminSession(session, "CHAIRS")
        requireOrgManagerScope(session, chair.organizationId)
        require(chair.title.trim().isNotEmpty()) { "عنوان کرسی آزاداندیشی الزامی است." }
        require(chair.topic.trim().isNotEmpty()) { "موضوع محوری کرسی الزامی است." }
        val id = chair.id.ifBlank { "chair_${System.currentTimeMillis()}" }
        val cleanSpeakers = chair.speakers.mapIndexedNotNull { idx, sp ->
            val spName = sp.name.trim().take(120)
            if (spName.isBlank()) null
            else ChairSpeaker(
                id = sp.id.ifBlank { "sp_${System.currentTimeMillis()}_$idx" },
                name = spName,
                info = sp.info.trim().take(400),
                photoUrl = sp.photoUrl.trim().take(600)
            )
        }.take(16)
        val existingMeta = localChairMeta.value.firstOrNull { it.chairId == id }
        val clean = chair.copy(
            id = id,
            title = chair.title.trim().take(200),
            topic = chair.topic.trim().take(300),
            description = chair.description.trim().take(4000),
            dateText = chair.dateText.trim().take(80),
            timeText = chair.timeText.trim().take(40),
            location = chair.location.trim().take(300),
            moderatorName = chair.moderatorName.trim().take(160),
            capacity = chair.capacity.coerceIn(5, 5000),
            status = chair.status.trim().uppercase().ifBlank { "UPCOMING" },
            organizationId = chair.organizationId.trim().take(128),
            speakers = cleanSpeakers,
            agreeCount = existingMeta?.agreeCount ?: chair.agreeCount.coerceAtLeast(0),
            disagreeCount = existingMeta?.disagreeCount ?: chair.disagreeCount.coerceAtLeast(0)
        )
        localFreeThinkingChairs.upsertLocal(id, { it.id }, clean)
        localChairMeta.upsertLocal(
            id,
            { it.chairId },
            ChairMetaConfig(
                chairId = id,
                speakers = cleanSpeakers,
                agreeCount = clean.agreeCount,
                disagreeCount = clean.disagreeCount
            )
        )
        syncToBackendAndFirestore(
            session = session,
            collection = "free_thinking_chairs",
            docId = id,
            fields = mapOf(
                "title" to clean.title,
                "topic" to clean.topic,
                "description" to clean.description,
                "dateText" to clean.dateText,
                "timeText" to clean.timeText,
                "location" to clean.location,
                "moderatorName" to clean.moderatorName,
                "capacity" to clean.capacity,
                "status" to clean.status,
                "allowSpeakerProposal" to clean.allowSpeakerProposal,
                "organizationId" to clean.organizationId,
                "active" to clean.active,
                "sortOrder" to clean.sortOrder.coerceIn(0L, 10000L)
            ),
            isNew = chair.id.isBlank()
        )
        runCatching {
            persistPortalConfigList(
                session = session,
                key = "mok_chairs_meta",
                encoded = SupabaseMappers.encodeChairMetaConfigs(localChairMeta.value)
            )
        }
        recordLocalAudit(session, "SAVE_CHAIR", "free_thinking_chairs", id, "ثبت یا ویرایش کرسی آزاداندیشی: ${clean.title}")
    }

    suspend fun deleteFreeThinkingChair(session: PortalAuthSession, id: String): Result<Unit> = runCatching {
        requireAdminSession(session, "CHAIRS")
        require(id.isNotBlank())
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.deleteCmsItem(session.token, "free_thinking_chairs", id).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.deleteRows("free_thinking_chairs", "?id=eq.${URLEncoder.encode(id, "UTF-8")}", session.supabaseJwt).getOrThrow()
        }
        localFreeThinkingChairs.value = localFreeThinkingChairs.value.filterNot { it.id == id }
        localChairMeta.value = localChairMeta.value.filterNot { it.chairId == id }
        runCatching {
            persistPortalConfigList(
                session = session,
                key = "mok_chairs_meta",
                encoded = SupabaseMappers.encodeChairMetaConfigs(localChairMeta.value)
            )
        }
        runCatching { db?.collection("free_thinking_chairs")?.document(id)?.delete()?.await() }
        recordLocalAudit(session, "DELETE_CHAIR", "free_thinking_chairs", id, "حذف کرسی آزاداندیشی $id")
    }

    suspend fun submitChairVote(
        session: PortalAuthSession,
        chairId: String,
        previousVote: String?,
        voteAgree: Boolean
    ): Result<Unit> = runCatching {
        val id = chairId.trim()
        require(id.isNotBlank()) { "شناسه کرسی نامعتبر است." }
        val newVote = if (voteAgree) "AGREE" else "DISAGREE"
        val prev = previousVote?.trim()?.uppercase().orEmpty()
        if (prev == newVote) return@runCatching
        val currentChair = localFreeThinkingChairs.value.firstOrNull { it.id == id }
        val currentMeta = localChairMeta.value.firstOrNull { it.chairId == id }
        var agree = currentMeta?.agreeCount ?: currentChair?.agreeCount ?: 0
        var disagree = currentMeta?.disagreeCount ?: currentChair?.disagreeCount ?: 0
        if (prev == "AGREE" && agree > 0) agree--
        if (prev == "DISAGREE" && disagree > 0) disagree--
        if (voteAgree) agree++ else disagree++
        val updatedMeta = ChairMetaConfig(
            chairId = id,
            speakers = currentMeta?.speakers ?: currentChair?.speakers ?: emptyList(),
            agreeCount = agree,
            disagreeCount = disagree
        )
        localChairMeta.upsertLocal(id, { it.chairId }, updatedMeta)
        if (currentChair != null) {
            localFreeThinkingChairs.upsertLocal(
                id,
                { it.id },
                currentChair.copy(agreeCount = agree, disagreeCount = disagree)
            )
        }
        if (session.isAdminSession && !session.isRevoked) {
            runCatching {
                persistPortalConfigList(
                    session = session,
                    key = "mok_chairs_meta",
                    encoded = SupabaseMappers.encodeChairMetaConfigs(localChairMeta.value)
                )
            }
        }
    }

    suspend fun submitChairRegistration(
        session: PortalAuthSession,
        chairId: String,
        chairTitle: String,
        fullName: String,
        phone: String,
        registrationKind: String,
        proposedTopic: String = "",
        notes: String = ""
    ): Result<ChairRegistration> = runCatching {
        val cleanName = fullName.trim()
        val cleanPhone = phone.trim()
        val cleanKind = registrationKind.trim().uppercase().let {
            if (it in setOf("ATTENDEE", "SPEAKER", "SUPPORTER", "TOPIC_PROPOSAL")) it else "ATTENDEE"
        }
        require(cleanName.length >= 2) { "نام و نام خانوادگی الزامی است." }
        require(cleanPhone.length >= 8) { "شماره تماس معتبر وارد کنید." }
        if (cleanKind == "TOPIC_PROPOSAL") {
            require(proposedTopic.trim().length >= 4) { "عنوان موضوع پیشنهادی باید حداقل ۴ کاراکتر باشد." }
        }
        val regId = "creg_${System.currentTimeMillis()}"
        val reg = if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.submitChairRegistration(
                token = session.token,
                chairId = chairId,
                chairTitle = chairTitle,
                fullName = cleanName,
                phone = cleanPhone,
                registrationKind = cleanKind,
                proposedTopic = proposedTopic,
                notes = notes
            ).getOrThrow()
        } else {
            val candidate = ChairRegistration(
                id = regId,
                chairId = chairId.trim(),
                chairTitle = chairTitle.trim().ifBlank { "کرسی آزاداندیشی MOK" },
                userId = session.userId,
                fullName = cleanName.take(160),
                phone = cleanPhone.take(40),
                registrationKind = cleanKind,
                proposedTopic = proposedTopic.trim().take(300),
                notes = notes.trim().take(2000),
                status = "PENDING",
                adminNote = "",
                createdAtText = "هم‌اکنون",
                createdAt = Timestamp.now()
            )
            if (shouldUseDirectSupabase(session)) {
                SupabaseRestClient.insertRow(
                    table = "chair_registrations",
                    row = JSONObject().apply {
                        put("id", candidate.id)
                        if (candidate.chairId.isNotBlank()) put("chair_id", candidate.chairId)
                        put("chair_title", candidate.chairTitle)
                        put("user_id", candidate.userId)
                        put("full_name", candidate.fullName)
                        put("phone", candidate.phone)
                        put("registration_kind", candidate.registrationKind)
                        put("proposed_topic", candidate.proposedTopic)
                        put("notes", candidate.notes)
                        put("status", "PENDING")
                        put("created_at_text", candidate.createdAtText)
                    },
                    jwt = session.supabaseJwt
                ).getOrThrow()
            }
            candidate
        }
        localChairRegistrations.value = listOf(reg) + localChairRegistrations.value
        runCatching {
            db?.collection("chair_registrations")?.document(reg.id.ifBlank { regId })?.set(
                mapOf(
                    "chairId" to reg.chairId,
                    "chairTitle" to reg.chairTitle,
                    "userId" to reg.userId,
                    "fullName" to reg.fullName,
                    "phone" to reg.phone,
                    "registrationKind" to reg.registrationKind,
                    "proposedTopic" to reg.proposedTopic,
                    "notes" to reg.notes,
                    "status" to reg.status,
                    "createdAtText" to reg.createdAtText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )?.await()
        }
        reg
    }

    suspend fun updateChairRegistrationStatus(
        session: PortalAuthSession,
        registrationId: String,
        status: String,
        adminNote: String = ""
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "CHAIRS")
        require(registrationId.isNotBlank())
        val normalized = status.trim().uppercase()
        require(normalized in setOf("PENDING", "APPROVED", "REJECTED")) { "وضعیت نامعتبر است." }
        val cleanNote = adminNote.trim().take(1000)
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.updateChairRegistrationStatus(session.token, registrationId, normalized, cleanNote).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.patchRows(
                table = "chair_registrations",
                filterQuery = "?id=eq.${URLEncoder.encode(registrationId, "UTF-8")}",
                patch = JSONObject().apply {
                    put("status", normalized)
                    put("admin_note", cleanNote)
                },
                jwt = session.supabaseJwt
            ).getOrThrow()
        }
        val existing = localChairRegistrations.value.firstOrNull { it.id == registrationId }
        if (existing != null) {
            localChairRegistrations.upsertLocal(
                registrationId,
                { it.id },
                existing.copy(status = normalized, adminNote = cleanNote)
            )
        }
        recordLocalAudit(session, "UPDATE_CHAIR_REG", "chair_registrations", registrationId, "تغییر وضعیت ثبت‌نام کرسی به $normalized")
    }

    // --- CLUBS PUBLIC PROGRAMS & MUSIC CLINIC PROBLEMS ---

    private suspend fun persistPortalConfigList(
        session: PortalAuthSession,
        key: String,
        encoded: JSONObject
    ) {
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.savePortalConfig(session.token, key, encoded).getOrThrow()
        } else if (shouldUseDirectSupabase(session)) {
            SupabaseRestClient.insertRow(
                table = "btmo_system_state",
                row = JSONObject().apply {
                    put("key", key)
                    put("value", encoded)
                },
                jwt = session.supabaseJwt,
                upsertConflictColumn = "key"
            ).getOrThrow()
        }
    }

    suspend fun saveClubPublicProgram(session: PortalAuthSession, program: ClubPublicProgram): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        require(program.title.trim().isNotEmpty()) { "عنوان برنامه عمومی باشگاه الزامی است." }
        val id = program.id.ifBlank { "club_pub_${System.currentTimeMillis()}" }
        val clean = program.copy(
            id = id,
            title = program.title.trim().take(180),
            dateTimeText = program.dateTimeText.trim().take(120),
            location = program.location.trim().take(240),
            description = program.description.trim().take(2000),
            details = program.details.trim().take(4000)
        )
        localClubPublicPrograms.upsertLocal(id, { it.id }, clean)
        persistPortalConfigList(session, "mok_club_public_programs", SupabaseMappers.encodeClubPublicPrograms(localClubPublicPrograms.value))
        recordLocalAudit(session, "SAVE_CLUB_PUBLIC_PROGRAM", "btmo_system_state", id, "ذخیره برنامه عمومی باشگاه: ${clean.title}")
    }

    suspend fun deleteClubPublicProgram(session: PortalAuthSession, id: String): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        require(id.isNotBlank())
        localClubPublicPrograms.value = localClubPublicPrograms.value.filterNot { it.id == id }
        persistPortalConfigList(session, "mok_club_public_programs", SupabaseMappers.encodeClubPublicPrograms(localClubPublicPrograms.value))
        recordLocalAudit(session, "DELETE_CLUB_PUBLIC_PROGRAM", "btmo_system_state", id, "حذف برنامه عمومی باشگاه $id")
    }

    suspend fun saveMusicClinicProblem(session: PortalAuthSession, problem: MusicClinicProblemAxis): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        require(problem.title.trim().isNotEmpty()) { "عنوان محور مشکل کلینیک موسیقی الزامی است." }
        val id = problem.id.ifBlank { "clinic_prob_${System.currentTimeMillis()}" }
        val clean = problem.copy(
            id = id,
            title = problem.title.trim().take(200),
            description = "",
            subgroups = emptyList()
        )
        localMusicClinicProblems.upsertLocal(id, { it.id }, clean)
        persistPortalConfigList(session, "mok_clinic_problems", SupabaseMappers.encodeMusicClinicProblems(localMusicClinicProblems.value))
        recordLocalAudit(session, "SAVE_CLINIC_PROBLEM", "btmo_system_state", id, "به‌روزرسانی محور کلینیک موسیقی: ${clean.title}")
    }

    private fun normalizeMusicClinicProblems(raw: List<MusicClinicProblemAxis>): List<MusicClinicProblemAxis> {
        val unique = raw.distinctByNormalizedId { it.id }
        val looksLikeLegacySeed = unique.any {
            it.id == "clinic_prob_10" ||
                it.title.contains("تمرین نادرست و نیاز به اصلاح شیوه تمرین") ||
                it.title.contains("فالش‌خوانی")
        }
        return if (looksLikeLegacySeed) {
            SeedData.defaultMusicClinicProblems
        } else {
            unique.map { item ->
                item.copy(description = "", subgroups = emptyList())
            }
        }
    }

    suspend fun deleteMusicClinicProblem(session: PortalAuthSession, id: String): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        require(id.isNotBlank())
        localMusicClinicProblems.value = localMusicClinicProblems.value.filterNot { it.id == id }
        persistPortalConfigList(session, "mok_clinic_problems", SupabaseMappers.encodeMusicClinicProblems(localMusicClinicProblems.value))
        recordLocalAudit(session, "DELETE_CLINIC_PROBLEM", "btmo_system_state", id, "حذف محور کلینیک موسیقی $id")
    }

    // --- HOUSE & CLUB SUBSCRIPTIONS, CLUB EXECUTIVE REQUESTS, MANAGED HALL BANNERS ---

    suspend fun submitSpaceSubscriptionRequest(
        session: PortalAuthSession,
        targetType: String, // HOUSE, CLUB
        targetId: String,
        targetTitle: String,
        paymentReference: String,
        notes: String = ""
    ): Result<SpaceSubscriptionMember> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) {
            "برای ثبت درخواست اشتراک، لطفاً ابتدا وارد حساب کاربری خود شوید."
        }
        val cleanType = targetType.trim().uppercase()
        require(cleanType == "HOUSE" || cleanType == "CLUB") { "نوع فضای اشتراک نامعتبر است." }
        val cleanTargetId = targetId.trim()
        require(cleanTargetId.isNotBlank()) { "فضای مورد نظر انتخاب نشده است." }
        val cleanRef = paymentReference.trim().take(120)
        val cleanNotes = notes.trim().take(1000)
        val nowMs = ServerClock.nowMs()
        val initialStatus = if (cleanRef.isNotBlank()) "PENDING_APPROVAL" else "PENDING_PAYMENT"
        val existing = localSpaceMemberships.value.firstOrNull {
            it.userId == session.userId && it.targetType == cleanType && it.targetId == cleanTargetId
        }
        val id = existing?.takeIf { !it.isSubscriptionActive(nowMs) }?.id ?: "sub_${System.currentTimeMillis()}"
        val member = SpaceSubscriptionMember(
            id = id,
            targetType = cleanType,
            targetId = cleanTargetId,
            targetTitle = targetTitle.trim().take(160),
            userId = session.userId,
            userName = session.displayName.ifBlank { session.phone.ifBlank { "عضو MOK" } }.take(120),
            phone = session.phone.take(40),
            paymentReference = cleanRef,
            notes = cleanNotes,
            status = initialStatus,
            startedAtEpochMs = 0L,
            expiresAtEpochMs = 0L,
            adminNote = "",
            createdAtText = JalaliCalendar.formatEpochJalaliDate(nowMs)
        )
        localSpaceMemberships.upsertLocal(id, { it.id }, member)
        if (session.isAdminSession && !session.isRevoked && !session.mustChangePassword) {
            persistPortalConfigList(
                session,
                "mok_space_memberships",
                SupabaseMappers.encodeSpaceMemberships(localSpaceMemberships.value)
            )
        } else if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.submitPortalRequest(
                token = session.token,
                userName = member.userName,
                phone = member.phone.ifBlank { "09000000000" },
                requestType = if (cleanType == "HOUSE") "HOUSE_SUBSCRIPTION" else "CLUB_SUBSCRIPTION",
                targetTitle = member.targetTitle,
                description = buildString {
                    append("کد اشتراک: ").append(id)
                    append("\nشناسه فضا: ").append(cleanTargetId)
                    append("\nرسید/پیگیری: ").append(cleanRef.ifBlank { "در انتظار پرداخت" })
                    if (cleanNotes.isNotBlank()) append("\nتوضیحات: ").append(cleanNotes)
                }
            )
        }
        member
    }

    suspend fun saveHouseSubscriptionConfig(
        session: PortalAuthSession,
        config: HouseSubscriptionConfig
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        require(config.houseId.isNotBlank()) { "شناسه خانه ساز الزامی است." }
        val clean = config.copy(
            houseId = config.houseId.trim(),
            monthlyFeeText = config.monthlyFeeText.trim().take(80),
            cardNumber = config.cardNumber.trim().take(40),
            durationDays = config.durationDays.coerceIn(1, 365)
        )
        localHouseSubscriptionConfigs.upsertLocal(clean.houseId, { it.houseId }, clean)
        persistPortalConfigList(
            session,
            "mok_house_subscriptions",
            SupabaseMappers.encodeHouseSubscriptionConfigs(localHouseSubscriptionConfigs.value)
        )
        recordLocalAudit(session, "SAVE_HOUSE_SUB_CONFIG", "btmo_system_state", clean.houseId, "به‌روزرسانی تعرفه/کارت خانه ${clean.houseId}")
    }

    suspend fun saveClubSubscriptionConfig(
        session: PortalAuthSession,
        config: ClubSubscriptionConfig
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        require(config.clubId.isNotBlank()) { "شناسه کلوب الزامی است." }
        val clean = config.copy(
            clubId = config.clubId.trim(),
            monthlyFeeText = config.monthlyFeeText.trim().take(80),
            cardNumber = config.cardNumber.trim().take(40),
            accountHolderName = config.accountHolderName.trim().take(120),
            contactMethod = config.contactMethod.trim().take(160),
            capacityCount = config.capacityCount.coerceAtLeast(0),
            durationDays = config.durationDays.coerceIn(1, 365)
        )
        localClubSubscriptionConfigs.upsertLocal(clean.clubId, { it.clubId }, clean)
        persistPortalConfigList(
            session,
            "mok_club_subscriptions",
            SupabaseMappers.encodeClubSubscriptionConfigs(localClubSubscriptionConfigs.value)
        )
        recordLocalAudit(session, "SAVE_CLUB_SUB_CONFIG", "btmo_system_state", clean.clubId, "به‌روزرسانی ظرفیت/تعرفه کلوب ${clean.clubId}")
    }

    suspend fun updateSpaceMembershipStatus(
        session: PortalAuthSession,
        membershipId: String,
        newStatus: String,
        durationDays: Int = 30,
        adminNote: String = ""
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        val normalized = newStatus.trim().uppercase()
        require(normalized in setOf("PENDING_PAYMENT", "PENDING_APPROVAL", "ACTIVE", "EXPIRED", "CANCELLED")) {
            "وضعیت اشتراک نامعتبر است."
        }
        val existing = localSpaceMemberships.value.firstOrNull { it.id == membershipId }
            ?: error("رکورد اشتراک یافت نشد.")
        val nowMs = ServerClock.nowMs()
        val safeDays = durationDays.coerceIn(1, 365)
        val startedAt = when (normalized) {
            "ACTIVE" -> nowMs
            "CANCELLED" -> 0L
            else -> existing.startedAtEpochMs
        }
        val expiresAt = when (normalized) {
            "ACTIVE" -> nowMs + safeDays * 86_400_000L
            "EXPIRED" -> if (existing.expiresAtEpochMs in 1L..nowMs) existing.expiresAtEpochMs else (nowMs - 1000L)
            "CANCELLED" -> 0L
            else -> existing.expiresAtEpochMs
        }
        val updated = existing.copy(
            status = normalized,
            startedAtEpochMs = startedAt,
            expiresAtEpochMs = expiresAt,
            adminNote = adminNote.trim().take(500)
        )
        localSpaceMemberships.upsertLocal(membershipId, { it.id }, updated)
        persistPortalConfigList(
            session,
            "mok_space_memberships",
            SupabaseMappers.encodeSpaceMemberships(localSpaceMemberships.value)
        )
        recordLocalAudit(session, "UPDATE_SPACE_SUBSCRIPTION", "btmo_system_state", membershipId, "تغییر وضعیت اشتراک ${existing.targetTitle} به $normalized")
    }

    suspend fun createOrActivateSpaceMembershipForUser(
        session: PortalAuthSession,
        targetType: String,
        targetId: String,
        targetTitle: String,
        userId: String,
        userName: String,
        phone: String,
        durationDays: Int = 30,
        adminNote: String = ""
    ): Result<SpaceSubscriptionMember> = runCatching {
        requireAdminSession(session, "PAGES")
        val cleanType = targetType.trim().uppercase()
        require(cleanType == "HOUSE" || cleanType == "CLUB")
        val nowMs = ServerClock.nowMs()
        val safeDays = durationDays.coerceIn(1, 365)
        val id = "sub_${System.currentTimeMillis()}"
        val member = SpaceSubscriptionMember(
            id = id,
            targetType = cleanType,
            targetId = targetId.trim(),
            targetTitle = targetTitle.trim(),
            userId = userId.trim().ifBlank { phone.trim() },
            userName = userName.trim().ifBlank { "عضو MOK" },
            phone = phone.trim(),
            paymentReference = "تایید مستقیم مدیر",
            status = "ACTIVE",
            startedAtEpochMs = nowMs,
            expiresAtEpochMs = nowMs + safeDays * 86_400_000L,
            adminNote = adminNote.trim().take(500),
            createdAtText = JalaliCalendar.formatEpochJalaliDate(nowMs)
        )
        localSpaceMemberships.upsertLocal(id, { it.id }, member)
        persistPortalConfigList(
            session,
            "mok_space_memberships",
            SupabaseMappers.encodeSpaceMemberships(localSpaceMemberships.value)
        )
        recordLocalAudit(session, "ACTIVATE_SPACE_SUBSCRIPTION", "btmo_system_state", id, "فعال‌سازی اشتراک ${member.targetTitle} برای ${member.userName}")
        member
    }

    suspend fun submitClubExecutiveRequest(
        session: PortalAuthSession,
        clubId: String,
        clubTitle: String,
        requestKind: String, // EXECUTION, MUSIC_IDEA
        title: String,
        preferredVenueCity: String = "",
        equipmentNeeds: String = "",
        needsFilming: Boolean = false,
        description: String
    ): Result<ClubExecutiveRequest> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) {
            "برای ثبت درخواست اجرایی یا ایده موسیقی، ابتدا وارد حساب کاربری خود شوید."
        }
        val cleanClubId = clubId.trim()
        require(cleanClubId.isNotBlank()) { "کلوب مورد نظر مشخص نیست." }
        val nowMs = ServerClock.nowMs()
        val hasClubAccess = (session.isAdminSession && !session.isRevoked) ||
            localSpaceMemberships.value.any {
                it.targetType == "CLUB" &&
                    it.targetId == cleanClubId &&
                    (it.userId == session.userId || (session.phone.isNotBlank() && it.phone == session.phone)) &&
                    it.isSubscriptionActive(nowMs)
            }
        check(hasClubAccess) {
            "این بخش پس از تأیید اشتراک فعال ماهانه «$clubTitle» برای شما باز می‌شود."
        }
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        require(cleanTitle.length >= 3) { "عنوان درخواست باید حداقل ۳ کاراکتر باشد." }
        require(cleanDesc.length >= 5) { "توضیحات درخواست باید حداقل ۵ کاراکتر باشد." }
        val kind = if (requestKind.trim().uppercase() == "MUSIC_IDEA") "MUSIC_IDEA" else "EXECUTION"
        val id = "cexec_${System.currentTimeMillis()}"
        val item = ClubExecutiveRequest(
            id = id,
            clubId = cleanClubId,
            clubTitle = clubTitle.trim().take(160),
            requestKind = kind,
            userId = session.userId,
            userName = session.displayName.ifBlank { session.phone.ifBlank { "عضو کلوب" } }.take(120),
            phone = session.phone.take(40),
            title = cleanTitle.take(180),
            preferredVenueCity = preferredVenueCity.trim().take(160),
            equipmentNeeds = equipmentNeeds.trim().take(400),
            needsFilming = needsFilming,
            description = cleanDesc.take(3000),
            status = "NEW",
            adminNote = "",
            createdAtText = JalaliCalendar.formatEpochJalaliDate(nowMs)
        )
        localClubExecutiveRequests.value = listOf(item) + localClubExecutiveRequests.value
        if (session.isAdminSession && !session.isRevoked && !session.mustChangePassword) {
            persistPortalConfigList(
                session,
                "mok_club_executive_requests",
                SupabaseMappers.encodeClubExecutiveRequests(localClubExecutiveRequests.value)
            )
        } else if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.submitPortalRequest(
                token = session.token,
                userName = item.userName,
                phone = item.phone.ifBlank { "09000000000" },
                requestType = "CLUB_$kind",
                targetTitle = "${item.clubTitle} | ${item.title}",
                description = buildString {
                    if (item.preferredVenueCity.isNotBlank()) append("محل/شهر: ${item.preferredVenueCity}\n")
                    if (item.equipmentNeeds.isNotBlank()) append("تجهیزات: ${item.equipmentNeeds}\n")
                    if (item.needsFilming) append("نیاز به فیلم‌برداری: بله\n")
                    append(item.description)
                }
            )
        }
        item
    }

    suspend fun updateClubExecutiveRequestStatus(
        session: PortalAuthSession,
        requestId: String,
        status: String,
        adminNote: String = ""
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        val normalized = status.trim().uppercase()
        require(normalized in setOf("NEW", "IN_REVIEW", "APPROVED", "SCHEDULED", "REJECTED")) {
            "وضعیت درخواست اجرایی نامعتبر است."
        }
        val existing = localClubExecutiveRequests.value.firstOrNull { it.id == requestId }
            ?: error("درخواست کلوب یافت نشد.")
        val updated = existing.copy(status = normalized, adminNote = adminNote.trim().take(1000))
        localClubExecutiveRequests.upsertLocal(requestId, { it.id }, updated)
        persistPortalConfigList(
            session,
            "mok_club_executive_requests",
            SupabaseMappers.encodeClubExecutiveRequests(localClubExecutiveRequests.value)
        )
        recordLocalAudit(session, "UPDATE_CLUB_EXEC_REQUEST", "btmo_system_state", requestId, "تغییر وضعیت درخواست کلوب ${existing.title} به $normalized")
    }

    suspend fun saveManagedHallBanner(
        session: PortalAuthSession,
        banner: ManagedHallBanner
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        require(banner.title.trim().isNotEmpty()) { "عنوان رویداد / بنر تالار الزامی است." }
        val id = banner.id.ifBlank { "hall_banner_${System.currentTimeMillis()}" }
        val clean = banner.copy(
            id = id,
            title = banner.title.trim().take(180),
            bannerImageUrl = banner.bannerImageUrl.trim().take(800),
            description = banner.description.trim().take(2000),
            eventDateTimeText = banner.eventDateTimeText.trim().take(120),
            ticketUrl = banner.ticketUrl.trim().take(600),
            address = banner.address.trim().take(300)
        )
        localManagedHallBanners.upsertLocal(id, { it.id }, clean)
        persistPortalConfigList(
            session,
            "mok_managed_halls",
            SupabaseMappers.encodeManagedHallBanners(localManagedHallBanners.value)
        )
        recordLocalAudit(session, "SAVE_MANAGED_HALL_BANNER", "btmo_system_state", id, "ذخیره زیرساخت بنر تالار: ${clean.title}")
    }

    suspend fun deleteManagedHallBanner(session: PortalAuthSession, id: String): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        require(id.isNotBlank())
        localManagedHallBanners.value = localManagedHallBanners.value.filterNot { it.id == id }
        persistPortalConfigList(
            session,
            "mok_managed_halls",
            SupabaseMappers.encodeManagedHallBanners(localManagedHallBanners.value)
        )
        recordLocalAudit(session, "DELETE_MANAGED_HALL_BANNER", "btmo_system_state", id, "حذف بنر تالار $id")
    }

    // --- BTMO SHOWCASE CMS & BARG RIZAN ARCHIVE VIDEO CMS ---

    suspend fun saveBtmoShowcaseConfig(
        session: PortalAuthSession,
        config: BtmoShowcaseConfig
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        val nowMs = ServerClock.nowMs()
        val clean = config.copy(
            conceptText = config.conceptText.trim().take(4000),
            goldenAngelsText = config.goldenAngelsText.trim().take(4000),
            colorfulText = config.colorfulText.trim().take(4000),
            goalsAndStructureText = config.goalsAndStructureText.trim().take(4000),
            introVideoTitle = config.introVideoTitle.trim().take(200),
            introVideoUrl = config.introVideoUrl.trim().take(1000),
            introVideoCoverUrl = config.introVideoCoverUrl.trim().take(1000),
            introCardVideoUrl = config.introCardVideoUrl.trim().take(1000),
            introCardCoverUrl = config.introCardCoverUrl.trim().take(1000),
            hybridEducationVideoUrl = config.hybridEducationVideoUrl.trim().take(1000),
            hybridEducationCoverUrl = config.hybridEducationCoverUrl.trim().take(1000),
            colorfulAngelsVideoUrl = config.colorfulAngelsVideoUrl.trim().take(1000),
            colorfulAngelsCoverUrl = config.colorfulAngelsCoverUrl.trim().take(1000),
            departureVideoUrl = config.departureVideoUrl.trim().take(1000),
            departureCoverUrl = config.departureCoverUrl.trim().take(1000),
            orgStudentVideoUrl = config.orgStudentVideoUrl.trim().take(1000),
            orgStudentCoverUrl = config.orgStudentCoverUrl.trim().take(1000),
            orgUniversityVideoUrl = config.orgUniversityVideoUrl.trim().take(1000),
            orgUniversityCoverUrl = config.orgUniversityCoverUrl.trim().take(1000),
            orgCivicVideoUrl = config.orgCivicVideoUrl.trim().take(1000),
            orgCivicCoverUrl = config.orgCivicCoverUrl.trim().take(1000),
            orgMusiciansVideoUrl = config.orgMusiciansVideoUrl.trim().take(1000),
            orgMusiciansCoverUrl = config.orgMusiciansCoverUrl.trim().take(1000),
            orgIndependentVideoUrl = config.orgIndependentVideoUrl.trim().take(1000),
            orgIndependentCoverUrl = config.orgIndependentCoverUrl.trim().take(1000),
            updatedAtText = JalaliCalendar.formatEpochJalaliDate(nowMs)
        )
        localBtmoShowcaseConfig.value = clean
        val encodedShowcase = SupabaseMappers.encodeBtmoShowcaseConfig(clean).apply {
            val themeCfg = localCardThemeConfig.value
            if (themeCfg.hasAnyCustomization || themeCfg.updatedAtEpochMs > 0L) {
                put("cardThemeConfig", themeCfg.toJson())
            }
        }
        persistPortalConfigList(
            session,
            "mok_btmo_showcase",
            encodedShowcase
        )
        recordLocalAudit(session, "SAVE_BTMO_SHOWCASE", "btmo_system_state", "mok_btmo_showcase", "به‌روزرسانی محتوا و ویدئوهای معرفی BTMO و تشکل‌ها")
    }

    suspend fun saveCardThemeConfig(
        session: PortalAuthSession,
        config: com.example.ui.theme.MokCardThemeConfig
    ): Result<Unit> = runCatching {
        requireAdminSession(session)
        check(session.role == UserRole.OWNER || session.role == UserRole.ADMIN) {
            "فقط مالک یا مدیر ارشد مجاز به تغییر رنگ‌بندی و پالت کادرها است."
        }
        val nowMs = ServerClock.nowMs().takeIf { it > 0L } ?: System.currentTimeMillis()
        val actorLabel = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
        val clean = config.copy(
            updatedAtEpochMs = maxOf(config.updatedAtEpochMs, nowMs),
            updatedBy = actorLabel.take(120)
        )
        localCardThemeConfig.value = clean
        val encodedTheme = clean.toJson()
        // Persist to dedicated key AND mirror inside mok_btmo_showcase so existing live server allowlists persist immediately.
        runCatching {
            persistPortalConfigList(session, "mok_card_theme_config", encodedTheme)
        }
        val showcaseWithTheme = SupabaseMappers.encodeBtmoShowcaseConfig(localBtmoShowcaseConfig.value).apply {
            put("cardThemeConfig", encodedTheme)
        }
        runCatching {
            persistPortalConfigList(session, "mok_btmo_showcase", showcaseWithTheme)
        }
        recordLocalAudit(
            session,
            "SAVE_CARD_THEME_CONFIG",
            "btmo_system_state",
            "mok_card_theme_config",
            "به‌روزرسانی پالت و رنگ‌بندی کادرها و بخش‌های MOK"
        )
    }

    suspend fun saveBargRizanArchiveVideo(
        session: PortalAuthSession,
        video: BargRizanArchiveVideo
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "MEDIA")
        val cleanTitle = video.title.trim()
        val cleanUrl = video.videoUrl.trim()
        require(cleanTitle.isNotEmpty()) { "عنوان ویدئوی برگ‌ریزان الزامی است." }
        require(cleanUrl.isNotEmpty()) { "لینک یا فایل ویدئو برای انتشار در برگ‌ریزان الزامی است." }
        val nowMs = ServerClock.nowMs()
        val id = video.id.ifBlank { "br_vid_${System.currentTimeMillis()}" }
        val nextSortOrder = if (video.sortOrder > 0L || video.id.isNotBlank()) {
            video.sortOrder
        } else {
            ((localBargRizanVideos.value.maxOfOrNull { it.sortOrder } ?: 0L) + 1L)
        }
        val clean = video.copy(
            id = id,
            title = cleanTitle.take(200),
            description = video.description.trim().take(3000),
            videoUrl = cleanUrl.take(1000),
            coverUrl = video.coverUrl.trim().take(1000),
            sortOrder = nextSortOrder,
            createdAtText = video.createdAtText.ifBlank { JalaliCalendar.formatEpochJalaliDate(nowMs) }
        )
        localBargRizanVideos.upsertLocal(id, { it.id }, clean)
        persistPortalConfigList(
            session,
            "mok_barg_rizan_videos",
            SupabaseMappers.encodeBargRizanArchiveVideos(localBargRizanVideos.value)
        )
        recordLocalAudit(session, "SAVE_BARG_RIZAN_VIDEO", "btmo_system_state", id, "ثبت/ویرایش ویدئوی برگ‌ریزان: ${clean.title}")
    }

    suspend fun deleteBargRizanArchiveVideo(session: PortalAuthSession, id: String): Result<Unit> = runCatching {
        requireAdminSession(session, "MEDIA")
        require(id.isNotBlank())
        localBargRizanVideos.value = localBargRizanVideos.value.filterNot { it.id == id }
        persistPortalConfigList(
            session,
            "mok_barg_rizan_videos",
            SupabaseMappers.encodeBargRizanArchiveVideos(localBargRizanVideos.value)
        )
        recordLocalAudit(session, "DELETE_BARG_RIZAN_VIDEO", "btmo_system_state", id, "حذف ویدئوی برگ‌ریزان $id")
    }

    suspend fun reorderBargRizanArchiveVideos(
        session: PortalAuthSession,
        orderedIds: List<String>
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "MEDIA")
        val orderMap = orderedIds.withIndex().associate { it.value to (it.index + 1L) }
        localBargRizanVideos.value = localBargRizanVideos.value
            .map { v -> v.copy(sortOrder = orderMap[v.id] ?: (v.sortOrder + orderedIds.size)) }
            .sortedBy { it.sortOrder }
        persistPortalConfigList(
            session,
            "mok_barg_rizan_videos",
            SupabaseMappers.encodeBargRizanArchiveVideos(localBargRizanVideos.value)
        )
        recordLocalAudit(session, "REORDER_BARG_RIZAN_VIDEOS", "btmo_system_state", "mok_barg_rizan_videos", "به‌روزرسانی ترتیب ویدئوهای برگ‌ریزان")
    }

    suspend fun uploadSpaceMediaFile(
        session: PortalAuthSession,
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String
    ): Result<String> = runCatching {
        requireAdminSession(session)
        require(bytes.isNotEmpty()) { "فایل انتخاب‌شده خالی است." }
        val cleanFolder = folder.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "cms-media" }
        val safeName = fileName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "media.bin" }
        val lowerName = safeName.lowercase()
        val cleanMime = mimeType.trim().lowercase().substringBefore(";").ifBlank {
            when {
                lowerName.endsWith(".mp4") || lowerName.endsWith(".m4v") -> "video/mp4"
                lowerName.endsWith(".webm") -> "video/webm"
                lowerName.endsWith(".mov") -> "video/quicktime"
                lowerName.endsWith(".3gp") -> "video/3gpp"
                lowerName.endsWith(".mkv") -> "video/x-matroska"
                lowerName.endsWith(".mp3") -> "audio/mpeg"
                lowerName.endsWith(".m4a") || lowerName.endsWith(".aac") -> "audio/mp4"
                lowerName.endsWith(".wav") -> "audio/wav"
                lowerName.endsWith(".ogg") -> "audio/ogg"
                lowerName.endsWith(".pdf") -> "application/pdf"
                lowerName.endsWith(".docx") -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                lowerName.endsWith(".doc") -> "application/msword"
                lowerName.endsWith(".txt") -> "text/plain"
                lowerName.endsWith(".png") -> "image/png"
                lowerName.endsWith(".webp") -> "image/webp"
                lowerName.endsWith(".gif") -> "image/gif"
                else -> "image/jpeg"
            }
        }
        val maxBytes = when {
            cleanMime.startsWith("video/") -> 50 * 1024 * 1024
            cleanMime.startsWith("audio/") -> 15 * 1024 * 1024
            cleanMime.startsWith("application/") -> 15 * 1024 * 1024
            cleanMime.startsWith("text/") -> 5 * 1024 * 1024
            cleanMime.startsWith("image/") -> 10 * 1024 * 1024
            else -> error("فرمت فایل ($cleanMime) پشتیبانی نمی‌شود.")
        }
        require(bytes.size <= maxBytes) {
            val maxMb = maxBytes / (1024 * 1024)
            "حجم فایل بیش از حد مجاز (${maxMb} مگابایت) است."
        }

        var lastError: Throwable? = null
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val portalUpload = AdminAuthClient.uploadPortalMedia(
                token = session.token,
                folder = cleanFolder,
                fileName = safeName,
                mimeType = cleanMime,
                bytes = bytes
            )
            if (portalUpload.isSuccess) {
                val uploadedUrl = portalUpload.getOrThrow().trim()
                if (uploadedUrl.isNotBlank() && !uploadedUrl.startsWith("content://") && !uploadedUrl.startsWith("file://")) {
                    return@runCatching uploadedUrl
                }
            } else {
                lastError = portalUpload.exceptionOrNull()
            }
        }

        if (SupabaseConfig.isSupabaseConfigured() && SupabaseConfig.isValidJwt(session.supabaseJwt)) {
            val supaUpload = SupabaseRestClient.uploadAdminMediaFile(
                objectPath = "$cleanFolder/${System.currentTimeMillis()}_$safeName",
                bytes = bytes,
                mimeType = cleanMime,
                jwt = session.supabaseJwt
            )
            if (supaUpload.isSuccess) {
                val uploadedUrl = supaUpload.getOrThrow().trim()
                if (uploadedUrl.isNotBlank() && !uploadedUrl.startsWith("content://") && !uploadedUrl.startsWith("file://")) {
                    return@runCatching uploadedUrl
                }
            } else {
                lastError = supaUpload.exceptionOrNull()
            }
        }

        throw lastError ?: IllegalStateException("سرور ذخیره‌سازی رسانه در دسترس نیست؛ لطفاً اتصال اینترنت یا سرور را بررسی کنید.")
    }

    suspend fun deleteSpaceMediaFile(
        session: PortalAuthSession,
        mediaUrl: String
    ): Result<Unit> = runCatching {
        requireAdminSession(session)
        val trimmed = mediaUrl.trim()
        if (trimmed.isBlank()) return@runCatching
        if (trimmed.contains("/api/portal/media/") && AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.deletePortalMedia(session.token, trimmed).getOrThrow()
        }
    }

    // --- SIX EVENTS REDESIGN MODULE (BANNERS, JALALI CALENDAR, DEBATE, OUN BA MAN, REGISTRATIONS) ---

    private fun mergeBannerConfigsWithDefaults(remote: List<EventBannerConfig>): List<EventBannerConfig> {
        val remoteByKey = remote.associateBy { it.eventKey.uppercase() }
        return MokEventKey.entries.map { key ->
            remoteByKey[key.key]
                ?: EventsRedesignSeedData.defaultBannerConfigs.first { it.eventKey == key.key }
        }
    }

    private fun requireEventsOrChairsAdmin(session: PortalAuthSession, allowChairsPermission: Boolean = false) {
        requireAdminSession(session, null)
        if (session.role == UserRole.OWNER || session.role == UserRole.ADMIN) return
        val allowed = session.hasPermission("EVENTS") ||
            session.hasPermission("EVENTS_EDIT") ||
            session.hasPermission("EVENTS_CREATE") ||
            session.hasPermission("EVENTS_POSTERS") ||
            session.hasPermission("EVENTS_DELETE") ||
            session.hasPermission("PAGES") ||
            (allowChairsPermission && session.hasPermission("CHAIRS"))
        check(allowed) { "دسترسی مدیریت رویدادها برای این حساب فعال نیست." }
    }

    suspend fun saveEventBannerConfig(
        session: PortalAuthSession,
        banner: EventBannerConfig
    ): Result<Unit> = runCatching {
        requireEventsOrChairsAdmin(session, allowChairsPermission = banner.eventKey == MokEventKey.FREE_THINKING_CHAIRS.key)
        val key = MokEventKey.fromKey(banner.eventKey)
            ?: error("شناسه رویداد معتبر نیست.")
        require(PosterMediaValidator.isSafePosterUrl(banner.imageUrl)) {
            "نشانی تصویر بنر معتبر یا ایمن نیست."
        }
        val clean = banner.copy(
            eventKey = key.key,
            headline = banner.headline.trim().take(200),
            subtitle = banner.subtitle.trim().take(600),
            imageUrl = banner.imageUrl.trim().take(800),
            badgeText = banner.badgeText.trim().take(80),
            ctaText = banner.ctaText.trim().take(80),
            descriptionOverride = banner.descriptionOverride.trim().take(4000)
        )
        localEventBannerConfigs.upsertLocal(key.key, { it.eventKey }, clean)
        persistPortalConfigList(
            session,
            "mok_events_banners",
            SupabaseMappers.encodeEventBannerConfigs(localEventBannerConfigs.value)
        )
        recordLocalAudit(session, "SAVE_EVENT_BANNER", "btmo_system_state", key.key, "ویرایش بنر رویداد ${key.titleFa}")
    }

    suspend fun saveEventCalendarEntry(
        session: PortalAuthSession,
        entry: EventCalendarEntry
    ): Result<Unit> = runCatching {
        requireEventsOrChairsAdmin(session)
        val key = MokEventKey.fromKey(entry.eventKey)
            ?: error("رویداد انتخاب‌شده برای تقویم معتبر نیست.")
        require(key.supportsCalendar) { "این رویداد دارای تقویم اجرایی نیست." }
        require(entry.title.trim().length >= 2) { "عنوان برنامه در تاریخ تقویم الزامی است." }
        val year = entry.jalaliYear.coerceIn(1395, 1450)
        val month = entry.jalaliMonth.coerceIn(1, 12)
        val maxDay = JalaliCalendar.daysInJalaliMonth(year, month)
        require(entry.jalaliDay in 1..maxDay) {
            "روز انتخاب‌شده در ماه ${JalaliCalendar.persianMonthName(month)} باید بین ۱ تا $maxDay باشد."
        }
        val id = entry.id.ifBlank { "cal_${key.key.lowercase()}_${System.currentTimeMillis()}" }
        val clean = entry.copy(
            id = id,
            eventKey = key.key,
            jalaliYear = year,
            jalaliMonth = month,
            jalaliDay = entry.jalaliDay,
            title = entry.title.trim().take(180),
            description = entry.description.trim().take(2000),
            timeText = entry.timeText.trim().take(60),
            location = entry.location.trim().take(240),
            bannerImageUrl = entry.bannerImageUrl.trim().take(800)
        )
        localEventCalendarEntries.upsertLocal(id, { it.id }, clean)
        persistPortalConfigList(
            session,
            "mok_event_calendar_entries",
            SupabaseMappers.encodeEventCalendarEntries(localEventCalendarEntries.value)
        )
        recordLocalAudit(session, "SAVE_EVENT_CALENDAR", "btmo_system_state", id, "ثبت تاریخ ${clean.formattedJalaliDateFa()} برای ${key.titleFa}")
    }

    suspend fun deleteEventCalendarEntry(
        session: PortalAuthSession,
        entryId: String
    ): Result<Unit> = runCatching {
        requireEventsOrChairsAdmin(session)
        require(entryId.isNotBlank()) { "شناسه تاریخ تقویم نامعتبر است." }
        localEventCalendarEntries.value = localEventCalendarEntries.value.filterNot { it.id == entryId }
        persistPortalConfigList(
            session,
            "mok_event_calendar_entries",
            SupabaseMappers.encodeEventCalendarEntries(localEventCalendarEntries.value)
        )
        recordLocalAudit(session, "DELETE_EVENT_CALENDAR", "btmo_system_state", entryId, "حذف تاریخ تقویم $entryId")
    }

    suspend fun saveDebateTopicConfig(
        session: PortalAuthSession,
        config: DebateTopicConfig
    ): Result<Unit> = runCatching {
        requireEventsOrChairsAdmin(session, allowChairsPermission = true)
        val cleanStatus = config.status.trim().uppercase().let {
            if (it in setOf("OPEN", "IN_DEBATE", "COMPLETED")) it else "OPEN"
        }
        val clean = config.copy(
            chairId = config.chairId.trim().ifBlank { "debate_main" },
            title = config.title.trim().ifBlank { MokEventKey.FREE_THINKING_CHAIRS.titleFa }.take(180),
            viewpointTitle = config.viewpointTitle.trim().take(180),
            viewpointText = config.viewpointText.trim().take(4000),
            agreeTeamName = config.agreeTeamName.trim().ifBlank { "تیم موافق دیدگاه" }.take(120),
            opposeTeamName = config.opposeTeamName.trim().ifBlank { "تیم مخالف دیدگاه" }.take(120),
            scheduleText = config.scheduleText.trim().take(240),
            judgesSummary = config.judgesSummary.trim().take(400),
            status = cleanStatus,
            winnerSide = config.winnerSide.trim().uppercase(),
            finalResultText = config.finalResultText.trim().take(2000)
        )
        localDebateTopicConfig.value = clean
        persistPortalConfigList(
            session,
            "mok_debate_topic_config",
            SupabaseMappers.encodeDebateTopicConfig(clean)
        )
        recordLocalAudit(session, "SAVE_DEBATE_TOPIC", "btmo_system_state", clean.chairId, "به‌روزرسانی دیدگاه و تنظیمات کرسی آزاداندیشی")
    }

    suspend fun submitDebateParticipation(
        session: PortalAuthSession,
        chairId: String,
        fullName: String,
        phone: String,
        side: String, // AGREE, OPPOSE
        participationKind: String, // VOTER, DEBATER
        debaterSubRole: String = "", // SPEAKER (سخنران), RESEARCHER (محقق)
        statement: String = ""
    ): Result<DebateParticipantRecord> = runCatching {
        val cleanName = fullName.trim()
        val cleanPhone = phone.trim()
        require(cleanName.length >= 2) { "نام و نام خانوادگی الزامی است." }
        require(cleanPhone.length >= 8) { "شماره تماس معتبر وارد کنید." }
        val cleanSide = if (side.trim().uppercase() == "OPPOSE") "OPPOSE" else "AGREE"
        val cleanKind = if (participationKind.trim().uppercase() == "DEBATER") "DEBATER" else "VOTER"
        val cleanSubRole = if (cleanKind == "DEBATER") {
            if (debaterSubRole.trim().uppercase() == "RESEARCHER" || debaterSubRole.contains("محقق")) "RESEARCHER" else "SPEAKER"
        } else ""
        val topic = localDebateTopicConfig.value
        val teamName = if (cleanKind == "DEBATER") {
            if (cleanSide == "AGREE") topic.agreeTeamName else topic.opposeTeamName
        } else {
            if (cleanSide == "AGREE") "رأی موافق" else "رأی مخالف"
        }
        val nowMs = ServerClock.nowMs()
        val dateText = JalaliCalendar.formatEpochJalaliDate(nowMs).ifBlank { "هم‌اکنون" }
        val id = "debp_${nowMs}_${localDebateParticipants.value.size}"
        val record = DebateParticipantRecord(
            id = id,
            chairId = chairId.ifBlank { topic.chairId },
            userId = session.userId,
            fullName = cleanName.take(160),
            phone = cleanPhone.take(40),
            side = cleanSide,
            participationKind = cleanKind,
            debaterSubRole = cleanSubRole,
            teamName = teamName,
            statement = statement.trim().take(2000),
            statusKey = EventApplicationStatus.PENDING.key,
            adminNote = "",
            createdAtText = dateText
        )
        localDebateParticipants.value = listOf(record) + localDebateParticipants.value

        val role = when {
            cleanKind == "DEBATER" && cleanSide == "AGREE" -> EventParticipationRole.DEBATER_AGREE
            cleanKind == "DEBATER" && cleanSide == "OPPOSE" -> EventParticipationRole.DEBATER_OPPOSE
            cleanSide == "AGREE" -> EventParticipationRole.DEBATE_VOTE_AGREE
            else -> EventParticipationRole.DEBATE_VOTE_DISAGREE
        }
        val appRecord = EventRegistrationApplication(
            id = "evreg_${nowMs}_${localEventRegistrations.value.size}",
            eventKey = MokEventKey.FREE_THINKING_CHAIRS.key,
            eventTitle = MokEventKey.FREE_THINKING_CHAIRS.titleFa,
            participationRoleKey = role.key,
            participationRoleLabel = role.actionLabelFa,
            applicantUserId = session.userId,
            applicantName = cleanName.take(160),
            phone = cleanPhone.take(40),
            debaterSubRole = when (cleanSubRole) {
                "SPEAKER" -> "سخنران"
                "RESEARCHER" -> "محقق"
                else -> ""
            },
            notes = statement.trim().take(2000),
            statusKey = EventApplicationStatus.PENDING.key,
            submittedAtText = dateText,
            createdAtEpochMs = nowMs
        )
        localEventRegistrations.value = listOf(appRecord) + localEventRegistrations.value

        if (session.isAdminSession && !session.isRevoked && !session.mustChangePassword) {
            persistPortalConfigList(
                session,
                "mok_debate_participants",
                SupabaseMappers.encodeDebateParticipants(localDebateParticipants.value)
            )
            persistPortalConfigList(
                session,
                "mok_event_registrations",
                SupabaseMappers.encodeEventRegistrations(localEventRegistrations.value)
            )
        } else if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.submitPortalRequest(
                token = session.token,
                userName = cleanName,
                phone = cleanPhone,
                requestType = role.sqlRequestType,
                targetTitle = "${MokEventKey.FREE_THINKING_CHAIRS.titleFa} — ${role.titleFa}",
                description = buildString {
                    append("گروه: ").append(if (cleanSide == "AGREE") "موافق" else "مخالف")
                    if (cleanSubRole.isNotBlank()) {
                        append(" | نقش مناظره: ").append(if (cleanSubRole == "SPEAKER") "سخنران" else "محقق")
                    }
                    if (statement.isNotBlank()) append("\nدیدگاه: ").append(statement.trim())
                }
            )
        }
        record
    }

    suspend fun updateDebateParticipant(
        session: PortalAuthSession,
        participantId: String,
        statusKey: String,
        side: String,
        debaterSubRole: String,
        teamName: String,
        adminNote: String
    ): Result<Unit> = runCatching {
        requireEventsOrChairsAdmin(session, allowChairsPermission = true)
        val existing = localDebateParticipants.value.firstOrNull { it.id == participantId }
            ?: error("رکورد شرکت‌کننده مناظره یافت نشد.")
        val validStatus = EventApplicationStatus.fromKey(statusKey).key
        val cleanSide = if (side.trim().uppercase() == "OPPOSE") "OPPOSE" else "AGREE"
        val cleanSub = debaterSubRole.trim().uppercase().let {
            when (it) {
                "SPEAKER", "RESEARCHER", "" -> it
                else -> existing.debaterSubRole
            }
        }
        val updated = existing.copy(
            statusKey = validStatus,
            side = cleanSide,
            debaterSubRole = cleanSub,
            teamName = teamName.trim().ifBlank { existing.teamName }.take(120),
            adminNote = adminNote.trim().take(1000)
        )
        localDebateParticipants.upsertLocal(participantId, { it.id }, updated)
        persistPortalConfigList(
            session,
            "mok_debate_participants",
            SupabaseMappers.encodeDebateParticipants(localDebateParticipants.value)
        )
        recordLocalAudit(session, "UPDATE_DEBATE_PARTICIPANT", "btmo_system_state", participantId, "تغییر وضعیت/گروه شرکت‌کننده مناظره ${existing.fullName}")
    }

    suspend fun declareDebateWinner(
        session: PortalAuthSession,
        winnerSide: String, // AGREE, OPPOSE, DRAW
        finalResultText: String
    ): Result<Unit> = runCatching {
        requireEventsOrChairsAdmin(session, allowChairsPermission = true)
        val normalizedSide = winnerSide.trim().uppercase().let {
            if (it in setOf("AGREE", "OPPOSE", "DRAW")) it else "DRAW"
        }
        require(finalResultText.trim().length >= 3) { "شرح رأی نهایی داوران الزامی است." }
        val updated = localDebateTopicConfig.value.copy(
            status = "COMPLETED",
            winnerSide = normalizedSide,
            finalResultText = finalResultText.trim().take(2000)
        )
        localDebateTopicConfig.value = updated
        persistPortalConfigList(
            session,
            "mok_debate_topic_config",
            SupabaseMappers.encodeDebateTopicConfig(updated)
        )
        recordLocalAudit(session, "DECLARE_DEBATE_WINNER", "btmo_system_state", updated.chairId, "اعلام نتیجه نهایی مناظره: $normalizedSide")
    }

    suspend fun submitOunBaManViewpoint(
        session: PortalAuthSession,
        authorName: String,
        authorPhone: String,
        title: String,
        statement: String
    ): Result<OunBaManViewpoint> = runCatching {
        val cleanName = authorName.trim()
        val cleanTitle = title.trim()
        val cleanStatement = statement.trim()
        require(cleanName.length >= 2) { "نام نویسنده دیدگاه الزامی است." }
        require(cleanTitle.length >= 3) { "عنوان دیدگاه یا کاستی باید حداقل ۳ کاراکتر باشد." }
        require(cleanStatement.length >= 5) { "شرح دیدگاه یا نیاز شهر کرمانشاه باید حداقل ۵ کاراکتر باشد." }
        val nowMs = ServerClock.nowMs()
        val item = OunBaManViewpoint(
            id = "obmv_${nowMs}_${localOunBaManViewpoints.value.size}",
            authorUserId = session.userId,
            authorName = cleanName.take(160),
            authorPhone = authorPhone.trim().take(40),
            title = cleanTitle.take(200),
            statement = cleanStatement.take(2000),
            approved = true,
            createdAtText = JalaliCalendar.formatEpochJalaliDate(nowMs).ifBlank { "هم‌اکنون" }
        )
        localOunBaManViewpoints.value = listOf(item) + localOunBaManViewpoints.value
        if (session.isAdminSession && !session.isRevoked && !session.mustChangePassword) {
            persistPortalConfigList(
                session,
                "mok_oun_ba_man_viewpoints",
                SupabaseMappers.encodeOunBaManViewpoints(localOunBaManViewpoints.value)
            )
        } else if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.submitPortalRequest(
                token = session.token,
                userName = cleanName,
                phone = authorPhone.trim().ifBlank { "09000000000" },
                requestType = EventParticipationRole.OUN_BA_MAN_COMMITMENT.sqlRequestType,
                targetTitle = "دیدگاه پویش اون با من | ${item.title}",
                description = item.statement
            )
        }
        item
    }

    suspend fun updateOunBaManViewpointApproval(
        session: PortalAuthSession,
        viewpointId: String,
        approved: Boolean
    ): Result<Unit> = runCatching {
        requireEventsOrChairsAdmin(session)
        val existing = localOunBaManViewpoints.value.firstOrNull { it.id == viewpointId }
            ?: error("دیدگاه مورد نظر یافت نشد.")
        localOunBaManViewpoints.upsertLocal(viewpointId, { it.id }, existing.copy(approved = approved))
        persistPortalConfigList(
            session,
            "mok_oun_ba_man_viewpoints",
            SupabaseMappers.encodeOunBaManViewpoints(localOunBaManViewpoints.value)
        )
    }

    suspend fun submitOunBaManLocalShortcoming(
        session: PortalAuthSession,
        authorName: String,
        authorPhone: String,
        title: String,
        description: String,
        requiredSkills: String = "",
        isBandRequirement: Boolean = false
    ): Result<OunBaManNeedItem> = runCatching {
        val cleanName = authorName.trim()
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        require(cleanName.length >= 2) { "نام و نام خانوادگی الزامی است." }
        require(cleanTitle.length >= 3) { "عنوان کاستی موسیقی باید حداقل ۳ کاراکتر باشد." }
        require(cleanDesc.length >= 5) { "شرح کاستی موسیقی شهر باید حداقل ۵ کاراکتر باشد." }
        val nowMs = ServerClock.nowMs()
        val newItem = OunBaManNeedItem(
            id = "obmn_user_${nowMs}_${localOunBaManNeeds.value.size}",
            title = cleanTitle.take(200),
            description = cleanDesc.take(3000),
            requiredSkills = requiredSkills.trim().ifBlank { "داوطلبی و همکاری هنری" }.take(400),
            participationRequirements = "ثبت‌شده از دید کاربر: $cleanName",
            isBandRequirement = isBandRequirement,
            statusKey = OunBaManNeedStatus.OPEN.key,
            sortOrder = 0L,
            active = true
        )
        localOunBaManNeeds.value = listOf(newItem) + localOunBaManNeeds.value
        if (session.isAdminSession && !session.isRevoked && !session.mustChangePassword) {
            persistPortalConfigList(
                session,
                "mok_oun_ba_man_needs",
                SupabaseMappers.encodeOunBaManNeeds(localOunBaManNeeds.value)
            )
        } else if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.submitPortalRequest(
                token = session.token,
                userName = cleanName,
                phone = authorPhone.trim().ifBlank { "09000000000" },
                requestType = EventParticipationRole.OUN_BA_MAN_COMMITMENT.sqlRequestType,
                targetTitle = "کاستی موسیقی شهر (اون با من) | ${newItem.title}",
                description = buildString {
                    append(newItem.description)
                    if (requiredSkills.isNotBlank()) append("\nتوانمندی مورد نیاز: ").append(requiredSkills.trim())
                    if (isBandRequirement) append("\nمرتبط با گروه‌نوازی")
                }
            )
        }
        newItem
    }

    suspend fun saveOunBaManNeed(
        session: PortalAuthSession,
        need: OunBaManNeedItem
    ): Result<Unit> = runCatching {
        requireEventsOrChairsAdmin(session)
        require(need.title.trim().length >= 3) { "عنوان نیاز یا کاستی الزامی است." }
        val id = need.id.ifBlank { "obmn_${System.currentTimeMillis()}" }
        val clean = need.copy(
            id = id,
            title = need.title.trim().take(200),
            description = need.description.trim().take(3000),
            requiredSkills = need.requiredSkills.trim().take(400),
            participationRequirements = need.participationRequirements.trim().take(400),
            statusKey = OunBaManNeedStatus.fromKey(need.statusKey).key,
            responsibleName = need.responsibleName.trim().take(160),
            responsiblePhone = need.responsiblePhone.trim().take(40),
            acceptanceNote = need.acceptanceNote.trim().take(1000),
            adminNotes = need.adminNotes.trim().take(1000)
        )
        localOunBaManNeeds.upsertLocal(id, { it.id }, clean)
        persistPortalConfigList(
            session,
            "mok_oun_ba_man_needs",
            SupabaseMappers.encodeOunBaManNeeds(localOunBaManNeeds.value)
        )
        recordLocalAudit(session, "SAVE_OUN_BA_MAN_NEED", "btmo_system_state", id, "ثبت یا ویرایش نیاز پویش اون با من: ${clean.title}")
    }

    suspend fun deleteOunBaManNeed(
        session: PortalAuthSession,
        needId: String
    ): Result<Unit> = runCatching {
        requireEventsOrChairsAdmin(session)
        require(needId.isNotBlank())
        localOunBaManNeeds.value = localOunBaManNeeds.value.filterNot { it.id == needId }
        persistPortalConfigList(
            session,
            "mok_oun_ba_man_needs",
            SupabaseMappers.encodeOunBaManNeeds(localOunBaManNeeds.value)
        )
        recordLocalAudit(session, "DELETE_OUN_BA_MAN_NEED", "btmo_system_state", needId, "حذف نیاز پویش اون با من $needId")
    }

    suspend fun updateOunBaManNeedProgress(
        session: PortalAuthSession,
        needId: String,
        statusKey: String,
        adminNotes: String
    ): Result<Unit> = runCatching {
        requireEventsOrChairsAdmin(session)
        val existing = localOunBaManNeeds.value.firstOrNull { it.id == needId }
            ?: error("مورد نیاز پویش یافت نشد.")
        val validStatus = OunBaManNeedStatus.fromKey(statusKey).key
        localOunBaManNeeds.upsertLocal(
            needId,
            { it.id },
            existing.copy(statusKey = validStatus, adminNotes = adminNotes.trim().take(1000))
        )
        persistPortalConfigList(
            session,
            "mok_oun_ba_man_needs",
            SupabaseMappers.encodeOunBaManNeeds(localOunBaManNeeds.value)
        )
        recordLocalAudit(session, "UPDATE_OUN_BA_MAN_PROGRESS", "btmo_system_state", needId, "تغییر وضعیت پیگیری «${existing.title}» به $validStatus")
    }

    suspend fun acceptOunBaManNeedResponsibility(
        session: PortalAuthSession,
        needId: String,
        fullName: String,
        phone: String,
        skillOrPlan: String,
        note: String = ""
    ): Result<EventRegistrationApplication> = runCatching {
        val cleanName = fullName.trim()
        val cleanPhone = phone.trim()
        require(cleanName.length >= 2) { "نام و نام خانوادگی الزامی است." }
        require(cleanPhone.length >= 8) { "شماره تماس معتبر وارد کنید." }
        val existingNeed = localOunBaManNeeds.value.firstOrNull { it.id == needId }
            ?: error("کاستی انتخاب‌شده یافت نشد.")
        val nowMs = ServerClock.nowMs()
        val updatedNeed = existingNeed.copy(
            statusKey = OunBaManNeedStatus.ACCEPTED.key,
            responsibleUserId = session.userId,
            responsibleName = cleanName.take(160),
            responsiblePhone = cleanPhone.take(40),
            acceptanceNote = note.trim().ifBlank { skillOrPlan.trim() }.take(1000)
        )
        localOunBaManNeeds.upsertLocal(needId, { it.id }, updatedNeed)

        val app = EventRegistrationApplication(
            id = "evreg_${nowMs}_${localEventRegistrations.value.size}",
            eventKey = MokEventKey.OUN_BA_MAN.key,
            eventTitle = MokEventKey.OUN_BA_MAN.titleFa,
            participationRoleKey = EventParticipationRole.OUN_BA_MAN_COMMITMENT.key,
            participationRoleLabel = EventParticipationRole.OUN_BA_MAN_COMMITMENT.actionLabelFa,
            applicantUserId = session.userId,
            applicantName = cleanName.take(160),
            phone = cleanPhone.take(40),
            instrumentOrSkill = skillOrPlan.trim().take(300),
            relatedNeedId = existingNeed.id,
            relatedNeedTitle = existingNeed.title,
            notes = note.trim().take(2000),
            statusKey = EventApplicationStatus.PENDING.key,
            submittedAtText = JalaliCalendar.formatEpochJalaliDate(nowMs).ifBlank { "هم‌اکنون" },
            createdAtEpochMs = nowMs
        )
        localEventRegistrations.value = listOf(app) + localEventRegistrations.value

        if (session.isAdminSession && !session.isRevoked && !session.mustChangePassword) {
            persistPortalConfigList(
                session,
                "mok_oun_ba_man_needs",
                SupabaseMappers.encodeOunBaManNeeds(localOunBaManNeeds.value)
            )
            persistPortalConfigList(
                session,
                "mok_event_registrations",
                SupabaseMappers.encodeEventRegistrations(localEventRegistrations.value)
            )
        } else if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.submitPortalRequest(
                token = session.token,
                userName = cleanName,
                phone = cleanPhone,
                requestType = EventParticipationRole.OUN_BA_MAN_COMMITMENT.sqlRequestType,
                targetTitle = "اون با من | ${existingNeed.title}",
                description = buildString {
                    append("کاستی/نیاز: ").append(existingNeed.title)
                    if (skillOrPlan.isNotBlank()) append("\nتوانمندی/طرح اجرا: ").append(skillOrPlan.trim())
                    if (note.isNotBlank()) append("\nتوضیحات: ").append(note.trim())
                }
            )
        }
        app
    }

    suspend fun submitEventRegistration(
        session: PortalAuthSession,
        application: EventRegistrationApplication
    ): Result<EventRegistrationApplication> = runCatching {
        val eventKey = MokEventKey.fromKey(application.eventKey)
            ?: error("رویداد انتخاب‌شده نامعتبر است.")
        val role = EventParticipationRole.fromKey(application.participationRoleKey)
            ?: error("دسته‌بندی مشارکت نامعتبر است.")
        val cleanName = application.applicantName.trim()
        val cleanPhone = application.phone.trim()
        require(cleanName.length >= 2) { "نام و نام خانوادگی الزامی است." }
        require(cleanPhone.length >= 8) { "شماره تماس معتبر وارد کنید." }
        if (role == EventParticipationRole.ENSEMBLE) {
            require(application.ensembleName.trim().length >= 2) { "نام گروه اجرایی الزامی است." }
        }
        val nowMs = ServerClock.nowMs()
        val id = application.id.ifBlank { "evreg_${nowMs}_${localEventRegistrations.value.size}" }
        val clean = application.copy(
            id = id,
            eventKey = eventKey.key,
            eventTitle = eventKey.titleFa,
            participationRoleKey = role.key,
            participationRoleLabel = application.participationRoleLabel.ifBlank { role.actionLabelFa },
            applicantUserId = session.userId,
            applicantName = cleanName.take(160),
            phone = cleanPhone.take(40),
            city = application.city.trim().ifBlank { "کرمانشاه" }.take(80),
            instrumentOrSkill = application.instrumentOrSkill.trim().take(240),
            ensembleName = application.ensembleName.trim().take(180),
            ensembleMemberCount = application.ensembleMemberCount.trim().take(40),
            debaterSubRole = application.debaterSubRole.trim().take(60),
            relatedNeedId = application.relatedNeedId.trim().take(128),
            relatedNeedTitle = application.relatedNeedTitle.trim().take(240),
            selectedDateLabel = application.selectedDateLabel.trim().take(120),
            notes = application.notes.trim().take(2000),
            statusKey = EventApplicationStatus.PENDING.key,
            submittedAtText = JalaliCalendar.formatEpochJalaliDate(nowMs).ifBlank { "هم‌اکنون" },
            createdAtEpochMs = nowMs
        )
        localEventRegistrations.value = listOf(clean) + localEventRegistrations.value

        if (session.isAdminSession && !session.isRevoked && !session.mustChangePassword) {
            persistPortalConfigList(
                session,
                "mok_event_registrations",
                SupabaseMappers.encodeEventRegistrations(localEventRegistrations.value)
            )
        } else if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.submitPortalRequest(
                token = session.token,
                userName = clean.applicantName,
                phone = clean.phone,
                requestType = role.sqlRequestType,
                targetTitle = "${eventKey.titleFa} — ${role.titleFa}",
                description = buildString {
                    append("نقش: ").append(role.titleFa)
                    if (clean.instrumentOrSkill.isNotBlank()) append("\nساز/مهارت: ").append(clean.instrumentOrSkill)
                    if (clean.ensembleName.isNotBlank()) append("\nنام گروه: ").append(clean.ensembleName)
                    if (clean.ensembleMemberCount.isNotBlank()) append("\nتعداد اعضا: ").append(clean.ensembleMemberCount)
                    if (clean.selectedDateLabel.isNotBlank()) append("\nتاریخ انتخابی: ").append(clean.selectedDateLabel)
                    if (clean.notes.isNotBlank()) append("\nتوضیحات: ").append(clean.notes)
                }
            )
        }
        clean
    }

    suspend fun updateEventRegistrationStatus(
        session: PortalAuthSession,
        applicationId: String,
        statusKey: String,
        adminNotes: String = ""
    ): Result<Unit> = runCatching {
        requireAdminSession(session, null)
        if (session.role != UserRole.OWNER &&
            session.role != UserRole.ADMIN &&
            !session.hasPermission("REQUESTS") &&
            !session.hasPermission("EVENTS") &&
            !session.hasPermission("EVENTS_EDIT")
        ) {
            error("دسترسی بررسی درخواست‌های رویداد برای این حساب فعال نیست.")
        }
        val existing = localEventRegistrations.value.firstOrNull { it.id == applicationId }
            ?: error("درخواست ثبت‌نام یافت نشد.")
        val validStatus = EventApplicationStatus.fromKey(statusKey)
        val updated = existing.copy(
            statusKey = validStatus.key,
            adminNotes = adminNotes.trim().take(1000)
        )
        localEventRegistrations.upsertLocal(applicationId, { it.id }, updated)
        persistPortalConfigList(
            session,
            "mok_event_registrations",
            SupabaseMappers.encodeEventRegistrations(localEventRegistrations.value)
        )
        recordLocalAudit(
            session,
            "UPDATE_EVENT_REGISTRATION",
            "btmo_system_state",
            applicationId,
            "تغییر وضعیت درخواست «${existing.applicantName}» در ${existing.eventTitle} به ${validStatus.labelFa}"
        )
    }

    // --- MEDIA UPLOAD, PRESENCE, REACTIONS, HALL VIDEO & CENTRALIZED CHAT OVERSIGHT ---

    suspend fun uploadPortalChatOrProfileMedia(
        session: PortalAuthSession,
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String
    ): Result<String> = runCatching {
        check(session.authenticated && !session.isRevoked) { "برای بارگذاری فایل ابتدا وارد حساب کاربری خود شوید." }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val remote = AdminAuthClient.uploadPortalMedia(
                token = session.token,
                folder = folder,
                fileName = fileName,
                mimeType = mimeType,
                bytes = bytes
            )
            if (remote.isSuccess) {
                return@runCatching remote.getOrThrow()
            }
        }
        if (session.isAdminSession && SupabaseConfig.isSupabaseConfigured() && SupabaseConfig.isValidJwt(session.supabaseJwt)) {
            val supa = uploadSpaceMediaFile(session, folder, fileName, bytes, mimeType)
            if (supa.isSuccess) return@runCatching supa.getOrThrow()
        }
        error("سرور آپلود رسانه در دسترس نیست.")
    }

    suspend fun sendPresenceHeartbeat(session: PortalAuthSession, roomId: String = "") {
        if (!session.authenticated || session.isRevoked) return
        val now = ServerClock.nowMs()
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.sendPresenceHeartbeat(session.token, roomId).onSuccess { users ->
                localOnlinePresence.value = users
                return
            }
        }
        // Keep current authenticated user's real local presence entry visible without inventing fake users.
        val selfEntry = com.example.data.model.OnlinePresenceUser(
            userId = session.userId,
            displayName = session.displayName.ifBlank { session.username.ifBlank { session.phone } },
            role = session.role.backendValue,
            roomId = roomId.trim(),
            lastSeenMs = now
        )
        val filtered = localOnlinePresence.value.filter {
            it.userId != selfEntry.userId && (now - it.lastSeenMs) <= 90_000L
        }
        localOnlinePresence.value = listOf(selfEntry) + filtered
    }

    suspend fun refreshOnlinePresence(session: PortalAuthSession, roomId: String = "") {
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.getOnlinePresence(session.token, roomId).onSuccess { users ->
                localOnlinePresence.value = users
            }
        }
    }

    suspend fun toggleChatMessageReaction(
        session: PortalAuthSession,
        messageId: String,
        reactionKey: String
    ): Result<Unit> = runCatching {
        check(session.authenticated && !session.isRevoked) { "برای ثبت واکنش ابتدا وارد حساب کاربری خود شوید." }
        val cleanKey = reactionKey.trim().uppercase()
        val current = localChatModeration.value
        val perMsg = current.messageReactions[messageId]?.toMutableMap() ?: mutableMapOf()
        val list = perMsg[cleanKey]?.toMutableList() ?: mutableListOf()
        if (session.userId in list) list.remove(session.userId) else list.add(session.userId)
        perMsg[cleanKey] = list
        val nextReactions = current.messageReactions.toMutableMap().apply { put(messageId, perMsg) }
        localChatModeration.value = current.copy(messageReactions = nextReactions)
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            runCatching { AdminAuthClient.toggleChatMessageReaction(session.token, messageId, cleanKey) }
        }
    }

    suspend fun adminSetChatRoomActive(
        session: PortalAuthSession,
        roomId: String,
        active: Boolean
    ): Result<Unit> = runCatching {
        requireAdminSession(session, null)
        val current = localChatModeration.value
        val nextDisabled = if (active) current.disabledRoomIds - roomId else current.disabledRoomIds + roomId
        localChatModeration.value = current.copy(disabledRoomIds = nextDisabled)
        localChatRooms.value = localChatRooms.value.map { r ->
            if (r.id == roomId) r.copy(active = active) else r
        }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            runCatching { AdminAuthClient.adminSetChatRoomStatus(session.token, roomId, active) }
        }
        recordLocalAudit(
            session,
            if (active) "ENABLE_CHAT_ROOM" else "DISABLE_CHAT_ROOM",
            "chat_room",
            roomId,
            "${if (active) "فعال‌سازی" else "غیرفعال‌سازی"} اتاق گفتگو $roomId"
        )
    }

    suspend fun adminDeleteChatMessage(
        session: PortalAuthSession,
        messageId: String
    ): Result<Unit> = runCatching {
        requireAdminSession(session, null)
        val current = localChatModeration.value
        localChatModeration.value = current.copy(deletedMessageIds = current.deletedMessageIds + messageId)
        localChatMessages.value = localChatMessages.value.filterNot { it.id == messageId }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            runCatching { AdminAuthClient.adminDeleteChatMessage(session.token, messageId) }
        }
        recordLocalAudit(session, "DELETE_CHAT_MESSAGE", "chat_message", messageId, "حذف پیام گفتگو $messageId")
    }

    suspend fun adminSetChatUserBan(
        session: PortalAuthSession,
        roomId: String,
        userId: String,
        userName: String,
        banned: Boolean,
        muted: Boolean,
        reason: String = ""
    ): Result<Unit> = runCatching {
        requireAdminSession(session, null)
        val current = localChatModeration.value
        val nextBans = current.bans.filterNot { it.roomId == roomId && it.userId == userId }.toMutableList()
        if (banned || muted) {
            nextBans.add(
                com.example.data.model.ChatRoomBanRecord(
                    roomId = roomId,
                    userId = userId,
                    userName = userName,
                    banned = banned,
                    muted = muted,
                    reason = reason.trim().take(240),
                    updatedBy = session.username.ifBlank { session.displayName },
                    updatedAtMs = ServerClock.nowMs()
                )
            )
        }
        localChatModeration.value = current.copy(bans = nextBans)
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            runCatching {
                AdminAuthClient.adminUpsertChatBan(session.token, roomId, userId, userName, banned, muted, reason)
            }
        }
        recordLocalAudit(
            session,
            when {
                banned -> "BAN_CHAT_USER"
                muted -> "MUTE_CHAT_USER"
                else -> "UNBAN_CHAT_USER"
            },
            "chat_room",
            "$roomId:$userId",
            "${if (banned) "مسدودسازی" else if (muted) "محدودسازی ارسال پیام" else "رفع محدودیت"} کاربر ${userName.ifBlank { userId }} در اتاق $roomId"
        )
    }

    fun ensureHallRoomExists(venue: com.example.data.model.Venue): ChatRoom {
        val roomId = SeedData.hallRoomIdForVenue(venue.id)
        val existing = localChatRooms.value.firstOrNull { it.id == roomId }
        if (existing != null) return existing
        val created = SeedData.hallRoomForVenue(venue)
        localChatRooms.value = localChatRooms.value + created
        return created
    }

    suspend fun saveHallMediaConfig(
        session: PortalAuthSession,
        config: com.example.data.model.HallMediaConfig
    ): Result<Unit> = runCatching {
        requireAdminSession(session, null)
        val cleanVenueId = config.venueId.trim()
        require(cleanVenueId.isNotBlank()) { "شناسه تالار مشخص نیست." }
        val nextMap = localHallMediaConfigs.value.toMutableMap().apply { put(cleanVenueId, config) }
        localHallMediaConfigs.value = nextMap
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            runCatching {
                val obj = JSONObject()
                nextMap.forEach { (vid, cfg) ->
                    val vids = JSONArray()
                    cfg.uploadedVideos.forEach { v ->
                        vids.put(JSONObject().apply {
                            put("id", v.id)
                            put("title", v.title)
                            put("videoUrl", v.videoUrl)
                            put("thumbnailUrl", v.thumbnailUrl)
                            put("durationLabel", v.durationLabel)
                            put("uploadedBy", v.uploadedBy)
                            put("uploadedAtMs", v.uploadedAtMs)
                        })
                    }
                    obj.put(vid, JSONObject().apply {
                        put("venueId", cfg.venueId)
                        put("liveStreamUrl", cfg.liveStreamUrl)
                        put("liveStreamTitle", cfg.liveStreamTitle)
                        put("liveStreamActive", cfg.liveStreamActive)
                        put("uploadedVideos", vids)
                        put("reactionCounts", JSONObject(cfg.reactionCounts))
                    })
                }
                AdminAuthClient.savePortalConfig(session.token, "mok_hall_media_configs", obj)
            }
        }
        recordLocalAudit(session, "UPDATE_HALL_MEDIA", "venue", cleanVenueId, "به‌روزرسانی پخش زنده و ویدئوهای تالار $cleanVenueId")
    }

    suspend fun recordHallAudienceReaction(
        session: PortalAuthSession,
        venueId: String,
        reaction: com.example.data.model.HallAudienceReactionType
    ): Result<Unit> = runCatching {
        val cleanVenueId = venueId.trim()
        require(cleanVenueId.isNotBlank()) { "شناسه تالار مشخص نیست." }
        val existing = localHallMediaConfigs.value[cleanVenueId] ?: com.example.data.model.HallMediaConfig(venueId = cleanVenueId)
        val nextCounts = existing.reactionCounts.toMutableMap().apply {
            put(reaction.key, (get(reaction.key) ?: 0) + 1)
        }
        val updated = existing.copy(reactionCounts = nextCounts)
        localHallMediaConfigs.value = localHallMediaConfigs.value + (cleanVenueId to updated)
    }

    suspend fun refreshTeamForumAccess(session: PortalAuthSession) {
        if (!session.authenticated || session.isRevoked) {
            localTeamForumAuthorizedUserIds.value = emptySet()
            return
        }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.fetchTeamForumAccess(session.token).onSuccess { info ->
                val nextIds = info.authorizedUserIds.toMutableSet()
                if (info.canAccess && session.userId.isNotBlank()) {
                    nextIds.add(session.userId)
                }
                localTeamForumAuthorizedUserIds.value = nextIds
            }
        }
    }

    suspend fun updateTeamForumAccess(
        session: PortalAuthSession,
        userId: String,
        grant: Boolean
    ): Result<Set<String>> = runCatching {
        check(session.isAdminSession && !session.isRevoked && session.role == UserRole.OWNER) {
            "مدیریت اعضای مجاز تالار هم‌اندیشی و مدیریت MOK منحصراً در اختیار مالک سامانه است."
        }
        val cleanUserId = userId.trim()
        require(cleanUserId.isNotBlank()) { "شناسه کاربر معتبر نیست." }
        val updatedIds = if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val remote = AdminAuthClient.updateTeamForumAccess(session.token, cleanUserId, grant)
            if (remote.isSuccess) {
                remote.getOrThrow()
            } else {
                val httpErr = remote.exceptionOrNull() as? com.example.auth.BackendHttpException
                if (httpErr != null && httpErr.statusCode in listOf(401, 403)) throw httpErr
                if (grant) localTeamForumAuthorizedUserIds.value + cleanUserId
                else localTeamForumAuthorizedUserIds.value - cleanUserId
            }
        } else {
            if (grant) localTeamForumAuthorizedUserIds.value + cleanUserId
            else localTeamForumAuthorizedUserIds.value - cleanUserId
        }
        localTeamForumAuthorizedUserIds.value = updatedIds
        recordLocalAudit(
            session,
            if (grant) "GRANT_TEAM_FORUM_ACCESS" else "REVOKE_TEAM_FORUM_ACCESS",
            "team_forum",
            cleanUserId,
            "${if (grant) "اعطای" else "لغو"} دسترسی تالار هم‌اندیشی و مدیریت MOK برای $cleanUserId"
        )
        updatedIds
    }

    suspend fun fetchChatMessagesPage(
        session: PortalAuthSession,
        roomId: String,
        limit: Int = 30,
        beforeId: String = ""
    ): Result<AdminAuthClient.ChatMessagesPage> = runCatching {
        check(session.authenticated && !session.isRevoked) { "ابتدا وارد حساب کاربری خود شوید." }
        val cleanRoomId = roomId.trim()
        if (cleanRoomId == SeedData.TEAM_FORUM_ROOM_ID) {
            val checkRes = MokAccessPolicy.canAccessTeamForum(session, localTeamForumAuthorizedUserIds.value)
            if (checkRes is AccessCheckResult.Denied) error(checkRes.message)
        }
        if (cleanRoomId == SeedData.MANAGEMENT_CHAT_ROOM_ID) {
            val checkRes = MokAccessPolicy.canAccessManagementChat(session)
            if (checkRes is AccessCheckResult.Denied) error(checkRes.message)
        }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val page = AdminAuthClient.fetchChatMessagesPage(
                token = session.token,
                roomId = cleanRoomId,
                limit = limit,
                beforeId = beforeId
            ).getOrThrow()
            if (page.messages.isNotEmpty()) {
                val mergedById = linkedMapOf<String, ChatMessage>()
                if (beforeId.isNotBlank()) {
                    page.messages.forEach { mergedById[it.id] = it }
                    localChatMessages.value.forEach { mergedById[it.id] = it }
                } else {
                    localChatMessages.value.forEach { mergedById[it.id] = it }
                    page.messages.forEach { mergedById[it.id] = it }
                }
                localChatMessages.value = mergedById.values.toList()
            }
            localChatRoomHasMore.value = localChatRoomHasMore.value + (cleanRoomId to page.hasMore)
            page
        } else {
            val roomMsgs = localChatMessages.value.filter { it.roomId == cleanRoomId }
            localChatRoomHasMore.value = localChatRoomHasMore.value + (cleanRoomId to false)
            AdminAuthClient.ChatMessagesPage(messages = roomMsgs, hasMore = false, nextBeforeId = "")
        }
    }

    fun applyRecoveredMemberships(
        orgMemberships: List<OrganizationMembershipItem>,
        spaceMemberships: List<SpaceSubscriptionMember>
    ) {
        if (orgMemberships.isNotEmpty()) {
            val mergedOrg = (orgMemberships + localOrgMemberships.value)
                .distinctByNormalizedId { it.id }
            localOrgMemberships.value = mergedOrg
        }
        if (spaceMemberships.isNotEmpty()) {
            val mergedSpace = (spaceMemberships + localSpaceMemberships.value)
                .distinctByNormalizedId { it.id }
            localSpaceMemberships.value = mergedSpace
        }
    }
}



