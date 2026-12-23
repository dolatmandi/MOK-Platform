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
import com.example.data.model.ActiveEnsemblesConfig
import com.example.data.model.AppUpdateConfig
import com.example.data.model.SmartTrebleClefConfig
import com.example.data.model.ChairMetaConfig
import com.example.data.model.ChairRegistration
import com.example.data.model.ChairSpeaker
import com.example.data.mapper.PortalJsonMappers
import com.example.data.model.ChatAttachmentItem
import com.example.data.model.ChatLinkPreview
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
import com.example.data.model.MokSpaceMappings
import com.example.data.model.MusicClinicProblemAxis
import com.example.data.model.MusicEvent
import com.example.data.model.NewsCategory
import com.example.data.model.NewsComment
import com.example.data.model.NewsPost
import com.example.data.model.NewsSeedData
import com.example.data.model.NotableMember
import com.example.data.model.NotableMemberSector
import com.example.data.model.NotificationAudiencePreview
import com.example.data.model.NotificationDeliveryLog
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
import com.example.data.model.SectionMembershipItem
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SectionType
import com.example.data.model.SeedData
import com.example.data.model.SocialLinkItem
import com.example.data.model.SpaceArchiveComment
import com.example.data.model.SpacePieceProposal
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.MEMBERSHIP_VALIDITY_MS
import com.example.data.model.SuggestionCategory
import com.example.data.model.SuggestionItem
import com.example.data.model.SuggestionStatus
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.data.model.TeamForumAccessStatus
import com.example.data.model.TeamForumMemberRecord
import com.example.data.model.TeamForumMemberStatus
import com.example.data.model.TeamForumUserLookupResult
import com.example.data.model.TimerDisplayPlacement
import com.example.data.model.UserPosition
import com.example.data.model.UserRole
import com.example.data.model.distinctByNormalizedId
import com.example.data.model.normalizeOunBaManHeroTitle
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
    @Volatile
    var serverAuthorizedSocialSpaceRooms: Set<String> = emptySet()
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
    private val localCmsConfig = MutableStateFlow(com.example.ui.cms.MokCmsConfig())
    private val localSmartTrebleClefConfig = MutableStateFlow(SmartTrebleClefConfig())
    private val localAppUpdateConfig = MutableStateFlow(AppUpdateConfig())
    private val localActiveEnsemblesConfig = MutableStateFlow(ActiveEnsemblesConfig.defaultConfig())
    private val localChatModeration = MutableStateFlow(com.example.data.model.ChatModerationState())
    private val localOnlinePresence = MutableStateFlow<List<com.example.data.model.OnlinePresenceUser>>(emptyList())
    private val localHallMediaConfigs = MutableStateFlow<Map<String, com.example.data.model.HallMediaConfig>>(emptyMap())
    private val localTeamForumAuthorizedUserIds = MutableStateFlow<Set<String>>(emptySet())
    private val localTeamForumAccessStatus = MutableStateFlow<TeamForumAccessStatus?>(null)
    private val localTeamForumCanManage = MutableStateFlow(false)
    private val localTeamForumMembers = MutableStateFlow<List<TeamForumMemberRecord>>(emptyList())
    private val localChatRoomHasMore = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    private val localPieceProposals = MutableStateFlow<List<SpacePieceProposal>>(emptyList())
    private val localArchiveComments = MutableStateFlow<List<SpaceArchiveComment>>(emptyList())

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
            localTeamForumAuthorizedUserIds,
            localTeamForumAccessStatus
        ) { rooms, mod, teamForumIds, serverForumStatus ->
            val canAccessTeamForum = MokAccessPolicy.canAccessTeamForum(
                session = session,
                authorizedUserIds = teamForumIds,
                serverAccessStatus = serverForumStatus
            ) is AccessCheckResult.Allowed
            var merged = rooms.filterNot {
                it.id == SeedData.MANAGEMENT_CHAT_ROOM_ID || it.roomType.equals("MANAGEMENT", ignoreCase = true)
            }
            if (canAccessTeamForum && merged.none { it.id == SeedData.TEAM_FORUM_ROOM_ID }) {
                merged = listOf(SeedData.defaultChatRooms.first { it.id == SeedData.TEAM_FORUM_ROOM_ID }) + merged
            }
            merged.map { r ->
                if (mod.isRoomDisabled(r.id)) r.copy(active = false) else r
            }.filter { room ->
                when (room.roomType.trim().uppercase()) {
                    "MANAGEMENT" -> false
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
            localChatRooms,
            localChatModeration,
            localTeamForumAuthorizedUserIds,
            localTeamForumAccessStatus
        ) { messages, rooms, mod, teamForumIds, serverForumStatus ->
            val canAccessTeamForum = MokAccessPolicy.canAccessTeamForum(
                session = session,
                authorizedUserIds = teamForumIds,
                serverAccessStatus = serverForumStatus
            ) is AccessCheckResult.Allowed
            val roomsById = rooms.associateBy { it.id }
            messages
                .filter { it.id !in mod.deletedMessageIds }
                .map { msg ->
                    val canonicalRoom = if (msg.roomId == SeedData.MANAGEMENT_CHAT_ROOM_ID) SeedData.TEAM_FORUM_ROOM_ID else msg.roomId
                    val isMineComputed = msg.isMine ||
                        (msg.senderId.isNotBlank() && msg.senderId == session.userId) ||
                        (msg.senderUsername.isNotBlank() && msg.senderUsername.equals(session.resolvedPublicUsername, ignoreCase = true))
                    val mergedReactions = mod.messageReactions[msg.id]
                    msg.copy(
                        roomId = canonicalRoom,
                        isMine = isMineComputed,
                        isReadByOthers = msg.isReadByOthers || msg.readBy.any { it.isNotBlank() && it != session.userId && it != msg.senderId },
                        reactions = mergedReactions ?: msg.reactions
                    )
                }
                .filter { msg ->
                    if (msg.roomId == SeedData.TEAM_FORUM_ROOM_ID && !canAccessTeamForum) return@filter false
                    if (msg.roomId.startsWith("room_space_mgmt_") && (!session.authenticated || session.isRevoked)) return@filter false
                    val room = roomsById[msg.roomId]
                    if (room != null) {
                        val type = room.roomType.trim().uppercase()
                        when (type) {
                            "MANAGEMENT" -> false
                            "TEAM_FORUM" -> canAccessTeamForum
                            "HOUSE", "CLUB", "HALL" -> session.canAccessManagementChat || (room.active && !mod.isRoomDisabled(room.id))
                            else -> session.canAccessManagementChat || session.userId in room.memberIds || room.createdBy == session.userId
                        }
                    } else {
                        true
                    }
                }
        }
    }

    fun observeTeamForumAuthorizedUserIds(): Flow<Set<String>> = localTeamForumAuthorizedUserIds

    fun observeTeamForumAccessStatus(): Flow<TeamForumAccessStatus?> = localTeamForumAccessStatus

    fun observeTeamForumCanManage(): Flow<Boolean> = localTeamForumCanManage

    fun observeTeamForumMembers(): Flow<List<TeamForumMemberRecord>> = localTeamForumMembers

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

    fun observePieceProposals(): Flow<List<SpacePieceProposal>> =
        localPieceProposals.map { list -> list.distinctByNormalizedId { it.id } }

    fun observeArchiveComments(): Flow<List<SpaceArchiveComment>> =
        localArchiveComments.map { list -> list.distinctByNormalizedId { it.id } }

    fun observeBtmoShowcaseConfig(): Flow<BtmoShowcaseConfig> = localBtmoShowcaseConfig

    fun observeCardThemeConfig(): Flow<com.example.ui.theme.MokCardThemeConfig> = localCardThemeConfig

    fun applyLocalCardThemeConfig(config: com.example.ui.theme.MokCardThemeConfig) {
        if (config.updatedAtEpochMs >= localCardThemeConfig.value.updatedAtEpochMs) {
            localCardThemeConfig.value = config
        }
    }

    fun observeCmsConfig(): Flow<com.example.ui.cms.MokCmsConfig> = localCmsConfig

    fun applyLocalCmsConfig(config: com.example.ui.cms.MokCmsConfig) {
        if (config.updatedAtEpochMs >= localCmsConfig.value.updatedAtEpochMs) {
            localCmsConfig.value = config
        }
    }

    fun observeSmartTrebleClefConfig(): Flow<SmartTrebleClefConfig> = localSmartTrebleClefConfig

    fun applyLocalSmartTrebleClefConfig(config: SmartTrebleClefConfig) {
        if (config.updatedAtEpochMs >= localSmartTrebleClefConfig.value.updatedAtEpochMs) {
            localSmartTrebleClefConfig.value = config.sanitized()
        }
    }

    fun observeAppUpdateConfig(): Flow<AppUpdateConfig> = localAppUpdateConfig

    fun applyLocalAppUpdateConfig(config: AppUpdateConfig) {
        val current = localAppUpdateConfig.value
        if (config.updatedAtEpochMs >= current.updatedAtEpochMs) {
            localAppUpdateConfig.value = config.sanitized()
        }
    }

    fun observeActiveEnsemblesConfig(): Flow<ActiveEnsemblesConfig> = localActiveEnsemblesConfig

    fun applyLocalActiveEnsemblesConfig(config: ActiveEnsemblesConfig) {
        val current = localActiveEnsemblesConfig.value
        if (config.updatedAtEpochMs >= current.updatedAtEpochMs) {
            localActiveEnsemblesConfig.value = config.sanitized()
        }
    }

    fun observeBargRizanArchiveVideos(isEditor: Boolean): Flow<List<BargRizanArchiveVideo>> =
        localBargRizanVideos.map { list ->
            list.filter { isEditor || it.published }
                .distinctByNormalizedId { it.id }
                .sortedBy { it.sortOrder }
        }

    fun observeAuditLogs(session: PortalAuthSession): Flow<List<AdminAuditLog>> {
        if (!session.isAdminSession || !session.resolvedIsPrimaryOwner || session.isRevoked) {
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

    suspend fun refreshAuditLogs(session: PortalAuthSession) {
        if (!session.isAdminSession || session.mustChangePassword || !session.resolvedIsPrimaryOwner || session.isRevoked) return
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.listAuditLogs(session.token).onSuccess { logs ->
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
        bundle.cmsConfig?.let { remoteCms ->
            val currentLocal = localCmsConfig.value
            if (remoteCms.updatedAtEpochMs >= currentLocal.updatedAtEpochMs) {
                localCmsConfig.value = remoteCms
            }
        }
        bundle.smartTrebleClefConfig?.let { remoteClef ->
            val currentLocal = localSmartTrebleClefConfig.value
            if (remoteClef.updatedAtEpochMs >= currentLocal.updatedAtEpochMs) {
                localSmartTrebleClefConfig.value = remoteClef.sanitized()
            }
        }
        bundle.appUpdateConfig?.let { remoteAppUpdate ->
            val currentLocal = localAppUpdateConfig.value
            if (remoteAppUpdate.updatedAtEpochMs >= currentLocal.updatedAtEpochMs) {
                localAppUpdateConfig.value = remoteAppUpdate.sanitized()
            }
        }
        bundle.activeEnsemblesConfig?.let { remoteEnsembles ->
            val currentLocal = localActiveEnsemblesConfig.value
            if (remoteEnsembles.updatedAtEpochMs >= currentLocal.updatedAtEpochMs) {
                localActiveEnsemblesConfig.value = remoteEnsembles.sanitized()
            }
        }
    }

    fun applyPortalSyncCollections(collections: JSONObject) {
        collections.optJSONArray("organizations")?.let { arr ->
            val mapped = PortalJsonMappers.mapOrganizations(arr)
            if (mapped.isNotEmpty()) localOrganizations.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("floors")?.let { arr ->
            val mapped = PortalJsonMappers.mapFloors(arr)
            if (mapped.isNotEmpty()) localFloors.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("positions_config")?.let { arr ->
            val mapped = PortalJsonMappers.mapPositions(arr)
            if (mapped.isNotEmpty()) localPositions.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("social_links")?.let { arr ->
            val mapped = PortalJsonMappers.mapSocialLinks(arr)
            if (mapped.isNotEmpty()) localSocialLinks.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("houses")?.let { arr ->
            val mapped = PortalJsonMappers.mapHouses(arr)
            if (mapped.isNotEmpty()) localHouses.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("clubs")?.let { arr ->
            val mapped = PortalJsonMappers.mapClubs(arr)
            if (mapped.isNotEmpty()) localClubs.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("products")?.let { arr ->
            val mapped = PortalJsonMappers.mapProducts(arr)
            if (mapped.isNotEmpty()) localProducts.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("news_posts")?.let { arr ->
            val mapped = PortalJsonMappers.mapNewsPosts(arr)
            if (mapped.isNotEmpty()) localNewsPosts.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("internal_banners")?.let { arr ->
            val mapped = PortalJsonMappers.mapInternalBanners(arr)
            if (mapped.isNotEmpty()) localInternalBanners.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("barg_rizan_entries")?.let { arr ->
            val mapped = PortalJsonMappers.mapBargRizanEntries(arr)
            if (mapped.isNotEmpty()) localBargRizanEntries.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("notable_members")?.let { arr ->
            val mapped = PortalJsonMappers.mapNotableMembersTable(arr)
            if (mapped.isNotEmpty()) localNotableMembers.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("event_countdown_timers")?.let { arr ->
            val mapped = PortalJsonMappers.mapEventCountdownTimers(arr)
            if (mapped.isNotEmpty()) localEventTimers.value = mapped.distinctByNormalizedId { it.id }
        }
        collections.optJSONArray("free_thinking_chairs")?.let { arr ->
            val mapped = PortalJsonMappers.mapFreeThinkingChairs(arr)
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
                if (session.isAdminSession && !session.mustChangePassword && session.resolvedIsPrimaryOwner) {
                    AdminAuthClient.listAuditLogs(session.token).onSuccess { logs ->
                        if (logs.isNotEmpty()) localAuditLogs.value = logs
                    }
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
        val snapshot = session.toApplicantSnapshot()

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
            AdminAuthClient.requestOrgMembership(
                token = session.token,
                organizationId = cleanOrgId,
                trackKey = cleanTrack,
                subUnit = cleanSubUnit,
                applicantProfileSnapshot = snapshot
            ).getOrThrow().copy(organizationId = cleanOrgId)
        } else {
            val memId = "mem_${session.userId}_${cleanOrgId}_${cleanTrack}_${cleanSubUnit}"
            OrganizationMembershipItem(
                id = memId,
                userId = session.userId,
                userName = snapshot.fullName.ifBlank { session.displayName },
                userPhone = snapshot.phone.ifBlank { session.phone },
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
        }
        val existing = localOrgMemberships.value.firstOrNull { it.id == membershipId }
        if (existing != null) {
            localOrgMemberships.upsertLocal(membershipId, { it.id }, existing.copy(status = status, updatedAt = Timestamp.now()))
        }
    }

    fun hasAcceptedChatRulesLocal(userId: String): Boolean = userId in localRuleAcceptedUserIds.value

    fun seedUserSnapshotForOfflineManagement(session: PortalAuthSession) {
        if (!session.authenticated || session.userId.isBlank()) return
        val snapshot = AppUser(
            id = session.userId,
            userId = session.userId,
            name = session.displayName.ifBlank { session.phone },
            publicUsername = session.resolvedPublicUsername,
            avatarUrl = session.resolvedAvatarUrl,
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
        localUsers.upsertLocal(session.userId, { it.userId.ifBlank { it.id } }, snapshot)
    }

    fun refreshOwnMessagesMetadata(session: PortalAuthSession, previousPublicUsername: String = "") {
        val currentUsername = session.resolvedPublicUsername
        val currentAvatar = session.resolvedAvatarUrl
        val currentDisplayName = session.displayName.ifBlank { session.phone.ifBlank { "کاربر عضو" } }
        localChatMessages.value = localChatMessages.value.map { msg ->
            val isOwn = msg.isMine ||
                (session.userId.isNotBlank() && msg.senderId == session.userId) ||
                (currentUsername.isNotBlank() && msg.senderUsername.equals(currentUsername, ignoreCase = true)) ||
                (previousPublicUsername.isNotBlank() && msg.senderUsername.equals(previousPublicUsername, ignoreCase = true))
            if (isOwn) {
                msg.copy(
                    senderName = currentDisplayName,
                    senderUsername = currentUsername,
                    senderAvatarUrl = currentAvatar,
                    isMine = true
                )
            } else msg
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
        description: String = "",
        sectionMemberships: List<SectionMembershipItem> = emptyList(),
        targetUsername: String = ""
    ): Result<ChatRoom> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) { "برای ایجاد اتاق گفتگو وارد حساب شوید." }
        val cleanType = roomType.trim().uppercase()
        val access = if (cleanType == "HOUSE" || cleanType == "CLUB") {
            MokAccessPolicy.canAccessSubscribedSpaceChat(
                session = session,
                room = ChatRoom(title = title, roomType = cleanType, scopeKey = scopeKey),
                spaceMemberships = localSpaceMemberships.value,
                sectionMemberships = sectionMemberships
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
            val remoteRoom = AdminAuthClient.createChatRoom(
                token = session.token,
                title = title.trim(),
                roomType = roomType,
                scopeKey = scopeKey.trim(),
                memberIds = cleanMembers,
                description = description.trim(),
                targetUsername = targetUsername.trim()
            ).getOrThrow()
            if (remoteRoom.memberIds.isEmpty()) remoteRoom.copy(memberIds = cleanMembers) else remoteRoom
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
        durationSec: Int = 0,
        sectionMemberships: List<SectionMembershipItem> = emptyList(),
        clientMessageId: String = "",
        replyToSenderName: String = "",
        forwardedFromName: String = "",
        linkPreview: ChatLinkPreview? = null,
        attachments: List<ChatAttachmentItem> = emptyList()
    ): Result<Unit> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) { "برای ارسال پیام وارد شوید." }
        val rawRoomId = roomId.trim()
        val cleanRoomId = if (rawRoomId == SeedData.MANAGEMENT_CHAT_ROOM_ID) {
            SeedData.TEAM_FORUM_ROOM_ID
        } else {
            rawRoomId
        }
        require(cleanRoomId.isNotBlank()) { "اتاق گفتگو مشخص نشده است." }
        if (cleanRoomId == SeedData.TEAM_FORUM_ROOM_ID) {
            val teamCheck = MokAccessPolicy.canAccessTeamForum(
                session = session,
                authorizedUserIds = localTeamForumAuthorizedUserIds.value,
                serverAccessStatus = localTeamForumAccessStatus.value
            )
            if (teamCheck is AccessCheckResult.Denied) error(teamCheck.message)
        }
        val room = localChatRooms.value.firstOrNull { it.id == cleanRoomId }
            ?: if (cleanRoomId.startsWith("room_hall_")) {
                ChatRoom(id = cleanRoomId, title = "گفتگوی زنده تالار", roomType = "HALL", scopeKey = cleanRoomId.removePrefix("room_hall_"), active = true)
            } else null
        val isServerVerifiedSpaceStaff = AdminAuthClient.isConfigured() &&
            session.token.isNotBlank() &&
            "${session.userId}|$cleanRoomId" in serverAuthorizedSocialSpaceRooms
        if (room != null && !cleanRoomId.startsWith("room_space_mgmt_") && !isServerVerifiedSpaceStaff) {
            val sendAccess = MokAccessPolicy.canSendInRoom(
                session = session,
                room = room,
                spaceMemberships = localSpaceMemberships.value,
                moderationState = localChatModeration.value,
                teamForumAuthorizedUserIds = localTeamForumAuthorizedUserIds.value,
                sectionMemberships = sectionMemberships
            )
            if (sendAccess is AccessCheckResult.Denied) {
                error(sendAccess.message)
            }
        }
        val isTeamForumAllowed = cleanRoomId == SeedData.TEAM_FORUM_ROOM_ID &&
            MokAccessPolicy.canAccessTeamForum(session, localTeamForumAuthorizedUserIds.value) is AccessCheckResult.Allowed
        val isSpaceStaffPost = cleanRoomId.startsWith("room_space_mgmt_") ||
            messageType.equals("ANNOUNCEMENT", ignoreCase = true)
        check(session.chatRulesAccepted || hasAcceptedChatRulesLocal(session.userId) || session.canAccessManagementChat || isTeamForumAllowed || room?.roomType == "HALL" || isSpaceStaffPost) {
            "ابتدا باید قوانین ۷گانه گفتگو را بپذیرید."
        }
        val effectiveAttachmentUrl = attachmentUrl.trim().ifBlank { attachments.firstOrNull()?.url.orEmpty() }
        require(text.trim().isNotEmpty() || effectiveAttachmentUrl.isNotEmpty() || attachments.isNotEmpty()) {
            "متن یا پیوست پیام نمی‌تواند خالی باشد."
        }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val hasEphemeral = com.example.util.ChatUploadValidator.isEphemeralLocalUrl(effectiveAttachmentUrl) ||
                attachments.any { com.example.util.ChatUploadValidator.isEphemeralLocalUrl(it.url) }
            require(!hasEphemeral) {
                "فایل پیوست باید ابتدا به صورت کامل روی سرور بارگذاری شود (نشانی موقت دستگاه قابل ارسال نیست)."
            }
        }
        val nowMs = ServerClock.nowMs()
        val cleanClientId = clientMessageId.trim().ifBlank {
            "cid_${nowMs}_${(1000..9999).random()}"
        }
        val id = "msg_${nowMs}_${(100..999).random()}"
        val msg = ChatMessage(
            id = id,
            roomId = cleanRoomId,
            senderId = session.userId,
            senderName = session.displayName.ifBlank { session.phone.ifBlank { "کاربر عضو" } },
            senderUsername = session.resolvedPublicUsername,
            senderAvatarUrl = session.resolvedAvatarUrl,
            senderRole = session.role.backendValue,
            isMine = true,
            isReadByOthers = false,
            messageType = messageType,
            text = text.trim().take(4000),
            attachmentUrl = effectiveAttachmentUrl.take(2500),
            replyToId = replyToId.trim().take(128),
            replyPreview = replyPreview.trim().take(240),
            attachmentName = attachmentName.trim().take(200),
            attachmentSizeBytes = attachmentSizeBytes.coerceAtLeast(0L),
            attachmentMime = attachmentMime.trim().take(120),
            readBy = listOf(session.userId),
            durationSec = durationSec.coerceAtLeast(0),
            deliveryStatus = if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) "PENDING" else "SENT",
            createdAt = Timestamp.now(),
            clientMessageId = cleanClientId,
            forwardedFromName = forwardedFromName.trim().take(160),
            replyToSenderName = replyToSenderName.trim().take(120),
            linkPreview = linkPreview,
            attachments = attachments,
            createdAtEpochMs = nowMs
        )
        upsertChatMessageDedup(msg)

        var finalMsg = msg
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val remote = AdminAuthClient.postChatMessage(
                token = session.token,
                roomId = cleanRoomId,
                messageType = messageType,
                text = text,
                attachmentUrl = effectiveAttachmentUrl,
                replyToId = replyToId,
                replyPreview = replyPreview,
                attachmentName = attachmentName,
                attachmentSizeBytes = attachmentSizeBytes,
                attachmentMime = attachmentMime,
                durationSec = durationSec,
                clientMessageId = cleanClientId,
                replyToSenderName = replyToSenderName,
                forwardedFromName = forwardedFromName,
                linkPreview = linkPreview,
                attachments = attachments
            )
            if (remote.isSuccess) {
                val respObj = remote.getOrNull()
                val remoteObj = respObj?.optJSONObject("message") ?: respObj
                if (remoteObj != null && remoteObj.optString("id").isNotBlank()) {
                    val mapped = PortalJsonMappers.mapChatMessage(remoteObj, cleanRoomId)
                    finalMsg = mapped.copy(
                        isMine = true,
                        deliveryStatus = mapped.deliveryStatus.ifBlank { "DELIVERED" },
                        clientMessageId = mapped.clientMessageId.ifBlank { cleanClientId },
                        attachments = if (mapped.attachments.isNotEmpty()) mapped.attachments else attachments,
                        linkPreview = mapped.linkPreview ?: linkPreview
                    )
                } else {
                    finalMsg = msg.copy(deliveryStatus = "DELIVERED")
                }
            } else {
                val err = remote.exceptionOrNull()
                val httpErr = err as? com.example.auth.BackendHttpException
                if (httpErr != null && httpErr.statusCode in listOf(401, 403)) {
                    localChatMessages.value = localChatMessages.value.filterNot {
                        it.id == msg.id || (cleanClientId.isNotBlank() && it.clientMessageId == cleanClientId)
                    }
                    if (cleanRoomId == SeedData.TEAM_FORUM_ROOM_ID && httpErr.statusCode == 403) {
                        handleTeamForumAccessRevoked("REVOKED")
                    }
                    throw httpErr
                }
                val errReason = err?.localizedMessage ?: "خطا در ارسال پیام به سرور"
                val failedMsg = msg.copy(deliveryStatus = "FAILED", localFailureReason = errReason)
                upsertChatMessageDedup(failedMsg)
                if ((httpErr != null && httpErr.statusCode in 400..499) ||
                    effectiveAttachmentUrl.isNotBlank() ||
                    attachments.isNotEmpty() ||
                    (cleanRoomId != SeedData.TEAM_FORUM_ROOM_ID && !cleanRoomId.startsWith("room_hall_"))
                ) {
                    remote.getOrThrow()
                }
                return@runCatching
            }
        }
        upsertChatMessageDedup(finalMsg)
        if (finalMsg.roomId == SeedData.TEAM_FORUM_ROOM_ID ||
            finalMsg.roomId == SeedData.MANAGEMENT_CHAT_ROOM_ID ||
            finalMsg.roomId.startsWith("room_space_mgmt_")
        ) {
            return@runCatching
        }
        runCatching {
            db?.collection("chat_messages")?.document(finalMsg.id)?.set(
                mapOf(
                    "roomId" to finalMsg.roomId,
                    "senderId" to finalMsg.senderId,
                    "senderName" to finalMsg.senderName,
                    "senderUsername" to finalMsg.senderUsername,
                    "senderAvatarUrl" to finalMsg.senderAvatarUrl,
                    "senderRole" to finalMsg.senderRole,
                    "messageType" to finalMsg.messageType,
                    "text" to finalMsg.text,
                    "attachmentUrl" to finalMsg.attachmentUrl,
                    "replyToId" to finalMsg.replyToId,
                    "replyPreview" to finalMsg.replyPreview,
                    "attachmentName" to finalMsg.attachmentName,
                    "attachmentSizeBytes" to finalMsg.attachmentSizeBytes,
                    "attachmentMime" to finalMsg.attachmentMime,
                    "readBy" to finalMsg.readBy,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )?.await()
        }
    }

    private fun upsertChatMessageDedup(incoming: ChatMessage) {
        val current = localChatMessages.value.toMutableList()
        val matchIdx = current.indexOfFirst { existing ->
            (incoming.id.isNotBlank() && existing.id == incoming.id) ||
                (incoming.clientMessageId.isNotBlank() && existing.clientMessageId == incoming.clientMessageId)
        }
        if (matchIdx >= 0) {
            current[matchIdx] = incoming
        } else {
            current.add(incoming)
        }
        localChatMessages.value = sortMessagesChronologically(current)
    }

    private fun sortMessagesChronologically(list: List<ChatMessage>): List<ChatMessage> {
        val withEpoch = list.count { it.createdAtEpochMs > 0L }
        if (withEpoch == 0) return list
        return list.sortedWith(compareBy<ChatMessage>(
            { if (it.createdAtEpochMs > 0L) it.createdAtEpochMs else (it.createdAt?.toDate()?.time ?: Long.MAX_VALUE) },
            { it.id }
        ))
    }

    fun applyIncomingChatMessage(incoming: ChatMessage, currentSession: PortalAuthSession?) {
        val isMineResolved = incoming.isMine ||
            (currentSession != null && (
                (incoming.senderId.isNotBlank() && incoming.senderId == currentSession.userId) ||
                    (incoming.senderUsername.isNotBlank() &&
                        currentSession.resolvedPublicUsername.isNotBlank() &&
                        incoming.senderUsername.equals(currentSession.resolvedPublicUsername, ignoreCase = true))
                ))
        upsertChatMessageDedup(incoming.copy(isMine = isMineResolved))
    }

    fun applyMessageUpdated(updated: ChatMessage, currentSession: PortalAuthSession?) {
        applyIncomingChatMessage(updated, currentSession)
    }

    fun applyMessageDeleted(messageId: String) {
        if (messageId.isBlank()) return
        val current = localChatModeration.value
        localChatModeration.value = current.copy(deletedMessageIds = current.deletedMessageIds + messageId)
        localChatMessages.value = localChatMessages.value.filterNot { it.id == messageId }
    }

    fun applyReactionUpdated(messageId: String, reactions: Map<String, List<String>>) {
        if (messageId.isBlank()) return
        val current = localChatModeration.value
        val nextReactions = current.messageReactions.toMutableMap().apply { put(messageId, reactions) }
        localChatModeration.value = current.copy(messageReactions = nextReactions)
        localChatMessages.value = localChatMessages.value.map { msg ->
            if (msg.id == messageId) msg.copy(reactions = reactions) else msg
        }
    }

    fun applyRoomRead(roomId: String, readMessageIds: List<String>) {
        if (roomId.isBlank()) return
        val readSet = readMessageIds.toSet()
        localChatMessages.value = localChatMessages.value.map { msg ->
            if (msg.roomId == roomId && (readSet.isEmpty() || msg.id in readSet)) {
                msg.copy(isReadByOthers = true, deliveryStatus = "READ")
            } else msg
        }
    }

    suspend fun editChatMessage(
        session: PortalAuthSession,
        messageId: String,
        newText: String
    ): Result<ChatMessage> = runCatching {
        check(session.authenticated && !session.isRevoked) { "ابتدا وارد حساب کاربری خود شوید." }
        val cleanText = newText.trim()
        require(cleanText.isNotEmpty()) { "متن پیام نمی‌تواند خالی باشد." }
        val updated = if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.editChatMessage(session.token, messageId, cleanText).getOrThrow()
        } else {
            val target = localChatMessages.value.firstOrNull { it.id == messageId }
                ?: error("پیام یافت نشد.")
            target.copy(text = cleanText.take(4000), isEdited = true, editedAtText = "هم‌اکنون")
        }
        applyMessageUpdated(updated, session)
        updated
    }

    suspend fun deleteChatMessage(
        session: PortalAuthSession,
        messageId: String
    ): Result<Unit> = runCatching {
        check(session.authenticated && !session.isRevoked) { "ابتدا وارد حساب کاربری خود شوید." }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.deleteChatMessage(session.token, messageId).getOrThrow()
        }
        applyMessageDeleted(messageId)
    }

    suspend fun forwardChatMessages(
        session: PortalAuthSession,
        sourceMessages: List<ChatMessage>,
        targetRoomId: String,
        sectionMemberships: List<SectionMembershipItem> = emptyList()
    ): Result<Unit> = runCatching {
        check(session.authenticated && !session.isRevoked) { "ابتدا وارد حساب کاربری خود شوید." }
        require(sourceMessages.isNotEmpty() && targetRoomId.isNotBlank()) { "پیام و اتاق مقصد الزامی است." }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val created = AdminAuthClient.forwardChatMessages(
                token = session.token,
                sourceMessageIds = sourceMessages.map { it.id },
                targetRoomId = targetRoomId
            ).getOrThrow()
            created.forEach { applyIncomingChatMessage(it, session) }
        } else {
            sourceMessages.forEach { src ->
                postChatMessage(
                    session = session,
                    roomId = targetRoomId,
                    messageType = src.messageType,
                    text = src.text,
                    attachmentUrl = src.attachmentUrl,
                    attachmentName = src.attachmentName,
                    attachmentSizeBytes = src.attachmentSizeBytes,
                    attachmentMime = src.attachmentMime,
                    durationSec = src.durationSec,
                    sectionMemberships = sectionMemberships,
                    forwardedFromName = src.senderName.ifBlank { "عضو MOK" },
                    linkPreview = src.linkPreview,
                    attachments = src.attachments
                ).getOrThrow()
            }
        }
    }

    suspend fun startDirectChat(
        session: PortalAuthSession,
        targetUsername: String,
        targetDisplayName: String,
        targetUserId: String = ""
    ): Result<ChatRoom> {
        val existing = localChatRooms.value.firstOrNull { r ->
            r.roomType == "DIRECT" && (
                (targetUserId.isNotBlank() && targetUserId in r.memberIds) ||
                    (targetUsername.isNotBlank() && r.scopeKey.equals("dm:${targetUsername.trim().lowercase()}", ignoreCase = true))
                )
        }
        if (existing != null) return Result.success(existing)
        val cleanTitle = targetDisplayName.trim().ifBlank { "@${targetUsername.trim()}" }
        return createChatRoom(
            session = session,
            title = "گفتگو با $cleanTitle",
            roomType = "DIRECT",
            scopeKey = "dm:${targetUsername.trim().lowercase().ifBlank { targetUserId }}",
            memberIds = listOfNotNull(targetUserId.takeIf { it.isNotBlank() }),
            description = "گفتگوی خصوصی MOK",
            targetUsername = targetUsername
        )
    }

    suspend fun reportChatViolation(
        session: PortalAuthSession,
        roomId: String,
        messageId: String,
        reportedUserId: String,
        reportedUserName: String,
        reason: String,
        reportedUsername: String = ""
    ): Result<Unit> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) { "برای ثبت گزارش تخلف وارد شوید." }
        require(reason.trim().length >= 3) { "توضیح گزارش تخلف باید حداقل ۳ کاراکتر باشد." }
        val cleanReportedId = reportedUserId.trim()
        val cleanReportedUsername = reportedUsername.trim().removePrefix("@").lowercase()
        val id = "rep_${System.currentTimeMillis()}"
        val report = ChatReport(
            id = id,
            reporterId = session.userId,
            reporterName = session.displayName.ifBlank { "عضو" },
            roomId = if (roomId == SeedData.MANAGEMENT_CHAT_ROOM_ID) SeedData.TEAM_FORUM_ROOM_ID else roomId,
            messageId = messageId,
            reportedUserId = cleanReportedId,
            reportedUserName = reportedUserName.ifBlank { cleanReportedUsername.ifBlank { "کاربر" } },
            reason = reason.trim().take(1000),
            status = "NEW",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.reportChatViolation(
                token = session.token,
                roomId = report.roomId,
                messageId = messageId,
                reportedUserId = cleanReportedId,
                reason = reason,
                reportedUsername = cleanReportedUsername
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

    suspend fun blockChatUser(
        session: PortalAuthSession,
        targetUserId: String,
        targetUserName: String,
        targetUsername: String = ""
    ): Result<Unit> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) { "ابتدا وارد حساب کاربری شوید." }
        val cleanId = targetUserId.trim()
        val cleanUsername = targetUsername.trim().removePrefix("@").lowercase()
        val targetKey = cleanId.ifBlank { cleanUsername }
        require(targetKey.isNotBlank() && cleanId != session.userId && (cleanUsername.isBlank() || cleanUsername != session.resolvedPublicUsername)) {
            "کاربر معتبر برای مسدودسازی انتخاب کنید."
        }
        val id = "${session.userId}_$targetKey"
        val blocked = BlockedUser(
            id = id,
            blockerId = session.userId,
            blockedUserId = cleanId,
            blockedUsername = cleanUsername,
            blockedUserName = targetUserName.ifBlank { cleanUsername.ifBlank { "کاربر" } },
            createdAt = Timestamp.now()
        )
        localBlockedUsers.upsertLocal(id, { it.id }, blocked)
        runCatching {
            db?.collection("blocked_users")?.document(id)?.set(
                mapOf(
                    "blockerId" to session.userId,
                    "blockedUserId" to cleanId,
                    "blockedUsername" to cleanUsername,
                    "blockedUserName" to blocked.blockedUserName,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )?.await()
        }
    }

    suspend fun unblockChatUser(
        session: PortalAuthSession,
        targetUserIdOrUsername: String
    ): Result<Unit> = runCatching {
        check(session.authenticated)
        val cleanKey = targetUserIdOrUsername.trim().removePrefix("@").lowercase()
        val id = "${session.userId}_${targetUserIdOrUsername.trim()}"
        localBlockedUsers.value = localBlockedUsers.value.filterNot {
            it.id == id ||
                (it.blockedUserId.isNotBlank() && it.blockedUserId == targetUserIdOrUsername.trim()) ||
                (it.blockedUsername.isNotBlank() && it.blockedUsername.equals(cleanKey, ignoreCase = true))
        }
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

    suspend fun mergeLocalUsers(
        session: PortalAuthSession,
        primaryUserId: String,
        secondaryUserId: String,
        resolvedPhone: String = "",
        reason: String
    ): Result<com.example.data.model.UserMergeResult> = runCatching {
        requireAdminSession(session)
        val canManageUsers = session.role == UserRole.OWNER || session.role == UserRole.ADMIN || session.hasPermission("USERS")
        check(canManageUsers) { "فقط مالک یا مدیر دارای دسترسی کاربران مجاز به ادغام دستی حساب‌ها است." }
        require(primaryUserId.isNotBlank() && secondaryUserId.isNotBlank() && primaryUserId != secondaryUserId) {
            "شناسه دو حساب مجزا برای ادغام الزامی است."
        }
        require(reason.trim().length >= 3) { "ثبت دلیل ادغام دستی حساب‌ها الزامی است." }
        val primary = localUsers.value.firstOrNull { it.userId == primaryUserId || it.id == primaryUserId }
            ?: error("حساب اصلی یافت نشد.")
        val secondary = localUsers.value.firstOrNull { it.userId == secondaryUserId || it.id == secondaryUserId }
            ?: error("حساب ثانویه یافت نشد.")
        if (UserRole.fromRaw(secondary.role) == UserRole.OWNER) {
            error("امکان ادغام یا غیرفعال‌سازی حساب مالک وجود ندارد.")
        }
        val cleanPhone = resolvedPhone.trim().ifBlank { primary.phone.ifBlank { secondary.phone } }
        val updatedPrimary = primary.copy(
            phone = cleanPhone,
            name = primary.name.ifBlank { secondary.name }
        )
        val updatedSecondary = secondary.copy(
            isRevoked = true,
            displayTitle = "ادغام دستی در حساب ${primary.userId.ifBlank { primary.id }}: ${reason.trim()}".take(120)
        )
        localUsers.upsertLocal(updatedPrimary.id, { it.id }, updatedPrimary)
        localUsers.upsertLocal(updatedSecondary.id, { it.id }, updatedSecondary)
        var migratedCount = 0
        localSpaceMemberships.value = localSpaceMemberships.value.map { sp ->
            if (sp.userId == secondaryUserId) {
                migratedCount += 1
                sp.copy(userId = primaryUserId, phone = cleanPhone.ifBlank { sp.phone })
            } else sp
        }
        recordLocalAudit(
            session = session,
            actionType = "CRM_MANUAL_USER_MERGE",
            targetType = "btmo_users",
            targetId = primaryUserId,
            summary = "ادغام دستی حساب $secondaryUserId در $primaryUserId ($migratedCount عضویت منتقل شد) — دلیل: ${reason.trim()}"
        )
        com.example.data.model.UserMergeResult(
            primaryUserId = primaryUserId,
            secondaryUserId = secondaryUserId,
            migratedSectionCount = migratedCount,
            resolvedPhone = cleanPhone,
            mergedAt = UnifiedAdminProjectionHelper.toIsoUtc(ServerClock.nowMs())
        )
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
        durationSec: Int = 0,
        contactName: String = "",
        contactPhone: String = "",
        applicantProfileSnapshot: com.example.data.model.ApplicantProfileSnapshot? = null
    ): Result<SupportTicket> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) { "برای ثبت تیکت پشتیبانی ابتدا وارد شوید." }
        require(subject.trim().length >= 3) { "موضوع تیکت باید حداقل ۳ کاراکتر باشد." }
        val isVoice = messageType.equals("VOICE", ignoreCase = true) || audioUrl.isNotBlank()
        if (isVoice) {
            require(audioUrl.isNotBlank()) { "فایل پیام صوتی معتبر نیست." }
        } else {
            require(initialMessage.trim().isNotEmpty()) { "متن پیام تیکت الزامی است." }
        }
        val resolvedSnapshot = applicantProfileSnapshot ?: session.toApplicantSnapshot(
            contactNameOverride = contactName,
            contactPhoneOverride = contactPhone
        )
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
                durationSec = durationSec,
                contactName = contactName,
                contactPhone = contactPhone,
                applicantProfileSnapshot = resolvedSnapshot
            ).getOrThrow()
            localTickets.upsertLocal(ticket.id, { it.id }, ticket)
            localTicketMessages.upsertLocal(msg.id, { it.id }, msg)
            ticket
        } else {
            val tId = "tkt_${System.currentTimeMillis()}"
            val ticket = SupportTicket(
                id = tId,
                userId = session.userId,
                userName = contactName.trim().ifBlank { session.displayName.ifBlank { session.phone } },
                phone = contactPhone.trim().ifBlank { session.phone },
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
            localTicketMessages.upsertLocal(mId, { it.id }, msg)
        }
        val existing = localTickets.value.firstOrNull { it.id == ticketId }
        if (existing != null && session.isAdminSession) {
            localTickets.upsertLocal(ticketId, { it.id }, existing.copy(status = "ANSWERED", updatedAt = Timestamp.now()))
        }
    }

    suspend fun updateTicketStatus(
        session: PortalAuthSession,
        ticketId: String,
        status: String,
        overrideBaseUrl: String? = null
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "REQUESTS")
        val cleanStatus = status.trim().uppercase()
        require(cleanStatus in listOf("OPEN", "NEW", "PENDING", "IN_PROGRESS", "ANSWERED", "CLOSED")) {
            "وضعیت تیکت معتبر نیست."
        }
        val normalizedStatus = if (cleanStatus == "NEW") "OPEN" else cleanStatus
        val serverTicket = if ((overrideBaseUrl != null || AdminAuthClient.isConfigured()) && session.token.isNotBlank()) {
            val obj = AdminAuthClient.updateTicketStatus(
                token = session.token,
                ticketId = ticketId,
                status = normalizedStatus,
                overrideBaseUrl = overrideBaseUrl
            ).getOrThrow()
            PortalJsonMappers.mapTickets(org.json.JSONArray().put(obj)).firstOrNull()
        } else null
        if (serverTicket != null) {
            localTickets.upsertLocal(serverTicket.id.ifBlank { ticketId }, { it.id }, serverTicket)
        } else {
            val existing = localTickets.value.firstOrNull { it.id == ticketId }
            if (existing != null) {
                localTickets.upsertLocal(ticketId, { it.id }, existing.copy(status = normalizedStatus, updatedAt = Timestamp.now()))
            }
        }
    }

    suspend fun updateSupportTicket(
        session: PortalAuthSession,
        ticketId: String,
        status: String? = null,
        priority: String? = null,
        category: String? = null,
        subject: String? = null,
        overrideBaseUrl: String? = null
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "REQUESTS")
        val cleanId = ticketId.trim()
        require(cleanId.isNotEmpty()) { "شناسه تیکت معتبر نیست." }
        val cleanStatus = status?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        if (cleanStatus != null) {
            require(cleanStatus in listOf("OPEN", "NEW", "PENDING", "IN_PROGRESS", "ANSWERED", "CLOSED")) {
                "وضعیت تیکت معتبر نیست."
            }
        }
        val cleanPriority = priority?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        if (cleanPriority != null) {
            require(cleanPriority in listOf("LOW", "NORMAL", "HIGH", "URGENT")) {
                "اولویت تیکت معتبر نیست."
            }
        }
        val cleanCategory = category?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        if (cleanCategory != null) {
            require(cleanCategory in listOf("GENERAL", "ORG", "TECH", "MEMBERSHIP", "BILLING")) {
                "دسته‌بندی تیکت معتبر نیست."
            }
        }
        val cleanSubject = subject?.trim()?.take(180)
        if (cleanSubject != null) {
            require(cleanSubject.isNotEmpty()) { "موضوع تیکت نمی‌تواند خالی باشد." }
        }
        val backendConfigured = !overrideBaseUrl.isNullOrBlank() || AdminAuthClient.isConfigured()
        val serverTicket = if (backendConfigured && session.token.isNotBlank()) {
            val obj = AdminAuthClient.updateAdminTicket(
                token = session.token,
                ticketId = cleanId,
                status = cleanStatus,
                priority = cleanPriority,
                category = cleanCategory,
                subject = cleanSubject,
                overrideBaseUrl = overrideBaseUrl
            ).getOrThrow()
            PortalJsonMappers.mapTickets(org.json.JSONArray().put(obj)).firstOrNull()
        } else null
        if (serverTicket != null) {
            localTickets.upsertLocal(cleanId, { it.id }, serverTicket)
        } else {
            val existing = localTickets.value.firstOrNull { it.id == cleanId }
            if (existing != null) {
                val normalizedStatus = if (cleanStatus == "NEW") "OPEN" else cleanStatus
                localTickets.upsertLocal(
                    cleanId,
                    { it.id },
                    existing.copy(
                        status = normalizedStatus ?: existing.status,
                        priority = cleanPriority ?: existing.priority,
                        category = cleanCategory ?: existing.category,
                        subject = cleanSubject ?: existing.subject,
                        updatedAt = Timestamp.now()
                    )
                )
            }
        }
    }

    suspend fun deleteSupportTicket(
        session: PortalAuthSession,
        ticketId: String,
        overrideBaseUrl: String? = null
    ): Result<String> = runCatching {
        requireAdminSession(session, "REQUESTS")
        val cleanId = ticketId.trim()
        require(cleanId.isNotEmpty()) { "شناسه تیکت معتبر نیست." }
        val backendConfigured = !overrideBaseUrl.isNullOrBlank() || AdminAuthClient.isConfigured()
        val message = if (backendConfigured) {
            check(session.token.isNotBlank()) { "نشست مدیریتی معتبر نیست. لطفاً مجدداً وارد شوید." }
            AdminAuthClient.deleteAdminTicket(
                token = session.token,
                ticketId = cleanId,
                overrideBaseUrl = overrideBaseUrl
            ).getOrThrow()
        } else {
            check(localTickets.value.any { it.id == cleanId }) {
                "تیکت مورد نظر یافت نشد یا قبلاً حذف شده است."
            }
            "تیکت با موفقیت حذف شد."
        }
        localTickets.value = localTickets.value.filterNot { it.id == cleanId }
        localTicketMessages.value = localTicketMessages.value.filterNot { it.ticketId == cleanId }
        recordLocalAudit(session, "DELETE_SUPPORT_TICKET", "support_ticket", cleanId, "حذف تیکت $cleanId")
        message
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
        audienceMode: String = "ALL",
        targetUserIds: List<String> = emptyList(),
        targetSectionType: String = "",
        targetSectionId: String = "",
        targetMembershipStatus: String = "",
        targetSummary: String = "",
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
        val cleanMode = audienceMode.trim().uppercase().ifBlank { "ALL" }
        val cleanUserIds = targetUserIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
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
                audienceMode = cleanMode,
                targetUserIds = cleanUserIds,
                targetSectionType = targetSectionType,
                targetSectionId = targetSectionId,
                targetMembershipStatus = targetMembershipStatus,
                targetSummary = targetSummary,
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
                audienceMode = cleanMode,
                targetUserIds = cleanUserIds,
                targetSectionType = targetSectionType.trim(),
                targetSectionId = targetSectionId.trim(),
                targetMembershipStatus = targetMembershipStatus.trim(),
                targetSummary = targetSummary.trim(),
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
                scheduledAt = if (status.equals("SCHEDULED", ignoreCase = true)) scheduledAt.trim() else "",
                deliveryStatus = if (status.equals("PUBLISHED", ignoreCase = true)) "DISPATCHED_PULL_READY" else status,
                createdAt = Timestamp.now()
            )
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
        audienceMode: String = "ALL",
        targetUserIds: List<String> = emptyList(),
        targetSectionType: String = "",
        targetSectionId: String = "",
        targetMembershipStatus: String = "",
        targetSummary: String = "",
        imageUrl: String = "",
        status: String = "PUBLISHED",
        scheduledAt: String = "",
        targetVersionCode: Int = 0,
        targetVersionName: String = "",
        downloadUrl: String = "",
        actionLabel: String = ""
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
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
        val cleanMode = audienceMode.trim().uppercase().ifBlank { "ALL" }
        val cleanUserIds = targetUserIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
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
                audienceMode = cleanMode,
                targetUserIds = cleanUserIds,
                targetSectionType = targetSectionType,
                targetSectionId = targetSectionId,
                targetMembershipStatus = targetMembershipStatus,
                targetSummary = targetSummary,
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
                audienceMode = cleanMode,
                targetUserId = targetUserId.trim(),
                targetUserIds = cleanUserIds,
                targetRole = targetRole.trim(),
                targetOrganizationId = targetOrganizationId.trim(),
                targetSectionType = targetSectionType.trim(),
                targetSectionId = targetSectionId.trim(),
                targetMembershipStatus = targetMembershipStatus.trim(),
                targetSummary = targetSummary.trim(),
                imageUrl = imageUrl.trim(),
                targetVersionCode = targetVersionCode.coerceAtLeast(0),
                targetVersionName = targetVersionName.trim(),
                downloadUrl = cleanDownload,
                actionLabel = actionLabel.trim(),
                status = status.ifBlank { "PUBLISHED" },
                scheduledAt = if (status.equals("SCHEDULED", ignoreCase = true)) scheduledAt.trim() else ""
            )
            localNotifications.upsertLocal(notificationId, { it.id }, next)
        }
    }

    suspend fun previewNotificationAudience(
        session: PortalAuthSession,
        audienceMode: String,
        targetUserId: String = "",
        targetUserIds: List<String> = emptyList(),
        targetRole: String = "",
        targetOrganizationId: String = "",
        targetSectionType: String = "",
        targetSectionId: String = "",
        targetMembershipStatus: String = ""
    ): Result<NotificationAudiencePreview> = runCatching {
        requireAdminSession(session)
        if (!AdminAuthClient.isConfigured() || session.token.isBlank()) {
            return@runCatching NotificationAudiencePreview()
        }
        AdminAuthClient.previewNotificationAudience(
            token = session.token,
            audienceMode = audienceMode,
            targetUserId = targetUserId,
            targetUserIds = targetUserIds,
            targetRole = targetRole,
            targetOrganizationId = targetOrganizationId,
            targetSectionType = targetSectionType,
            targetSectionId = targetSectionId,
            targetMembershipStatus = targetMembershipStatus
        ).getOrThrow()
    }

    suspend fun listNotificationDeliveryHistory(
        session: PortalAuthSession,
        limit: Int = 50
    ): Result<List<NotificationDeliveryLog>> = runCatching {
        requireAdminSession(session)
        if (!AdminAuthClient.isConfigured() || session.token.isBlank()) {
            return@runCatching emptyList()
        }
        AdminAuthClient.listNotificationDeliveryHistory(
            token = session.token,
            limit = limit
        ).getOrThrow()
    }

    suspend fun deleteNotification(
        session: PortalAuthSession,
        notificationId: String,
        overrideBaseUrl: String? = null
    ): Result<String> = runCatching {
        requireAdminSession(session, "PAGES")
        val cleanId = notificationId.trim()
        require(cleanId.isNotEmpty()) { "شناسه اعلان معتبر نیست." }
        val backendConfigured = !overrideBaseUrl.isNullOrBlank() || AdminAuthClient.isConfigured()
        val message = if (backendConfigured) {
            check(session.token.isNotBlank()) { "نشست مدیریتی معتبر نیست. لطفاً مجدداً وارد شوید." }
            AdminAuthClient.deleteNotification(
                token = session.token,
                notificationId = cleanId,
                overrideBaseUrl = overrideBaseUrl
            ).getOrThrow()
        } else {
            check(localNotifications.value.any { it.id == cleanId }) {
                "اعلان مورد نظر یافت نشد یا قبلاً حذف شده است."
            }
            "اعلان با موفقیت حذف شد."
        }
        localNotifications.value = localNotifications.value.filterNot { it.id == cleanId }
        recordLocalAudit(session, "DELETE_NOTIFICATION", "notification", cleanId, "حذف اعلان $cleanId")
        message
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
                PortalJsonMappers.encodeNotableMembers(localNotableMembers.value)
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
        }
        localNotableMembers.value = localNotableMembers.value.filterNot { it.id == id }
        runCatching { db?.collection("notable_members")?.document(id)?.delete()?.await() }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.savePortalConfig(
                session.token,
                "mok_notable_members",
                PortalJsonMappers.encodeNotableMembers(localNotableMembers.value)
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
        if (session.role != UserRole.OWNER && !session.hasPermission("PAGES") && !session.hasPermission("ARTISTS")) {
            error("دسترسی به بارگذاری تصویر کارت اعضای اتلس و انجلز برای حساب شما مجاز نیست.")
        }
        require(bytes.isNotEmpty()) { "فایل تصویر انتخاب‌شده خالی است." }
        require(bytes.size <= 10 * 1024 * 1024) { "حجم تصویر نباید بیشتر از ۱۰ مگابایت باشد." }
        val cleanMime = mimeType.ifBlank { "image/jpeg" }.lowercase()
        require(cleanMime.startsWith("image/")) { "فقط فایل‌های تصویری مجاز هستند." }
        val safeName = fileName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "member.jpg" }
        check(AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            "سرور آپلود رسانه در دسترس نیست."
        }
        AdminAuthClient.uploadPortalMedia(
            token = session.token,
            folder = "notable-members",
            fileName = safeName,
            mimeType = cleanMime,
            bytes = bytes
        ).getOrThrow()
    }

    suspend fun uploadPublicMemberPhoto(
        session: PortalAuthSession,
        fileName: String,
        bytes: ByteArray,
        mimeType: String
    ): Result<String> = uploadNotableMemberPhoto(
        session = session,
        fileName = fileName,
        bytes = bytes,
        mimeType = mimeType
    )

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
        requireAdminSession(session)
        if (session.role != UserRole.OWNER && !session.hasPermission("PAGES") && !session.hasPermission("ARTISTS")) {
            error("فقط مدیران مجاز MOK می‌توانند کارت عضویت اتلس و انجلز ثبت کنند.")
        }
        val cleanFirst = firstName.trim()
        val cleanLast = lastName.trim()
        val cleanInst = instrument.trim()
        require(cleanFirst.isNotEmpty() && cleanLast.isNotEmpty()) { "نام و نام خانوادگی الزامی است." }
        require(cleanInst.isNotEmpty()) { "نام ساز تخصصی الزامی است." }
        val fullName = "$cleanFirst $cleanLast".trim().take(160)
        val isAngels = trackType.equals("ANGELS", ignoreCase = true)
        val sector = if (isAngels) NotableMemberSector.GOLDEN_ANGELS else NotableMemberSector.ATLAS
        val categoryLabel = if (isAngels) "انجلز (Angels)" else "اتلس (Atlas)"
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
            createdAtText = "منتشرشده در $categoryLabel"
        )
        saveNotableMember(session, member).getOrThrow()
        localNotableMembers.value.firstOrNull { it.id == id } ?: member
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
                PortalJsonMappers.encodeSuggestions(publicItems)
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
        val encoded = PortalJsonMappers.encodeHomeEventsDisplayConfig(clean)
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.savePortalConfig(session.token, "mok_events_display_config", encoded).getOrThrow()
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

    internal fun upsertLocalEventTimer(timer: EventCountdownTimer) {
        if (timer.id.isBlank()) return
        localEventTimers.upsertLocal(timer.id, { it.id }, timer)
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
                encoded = PortalJsonMappers.encodeChairMetaConfigs(localChairMeta.value)
            )
        }
        recordLocalAudit(session, "SAVE_CHAIR", "free_thinking_chairs", id, "ثبت یا ویرایش کرسی آزاداندیشی: ${clean.title}")
    }

    suspend fun deleteFreeThinkingChair(session: PortalAuthSession, id: String): Result<Unit> = runCatching {
        requireAdminSession(session, "CHAIRS")
        require(id.isNotBlank())
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.deleteCmsItem(session.token, "free_thinking_chairs", id).getOrThrow()
        }
        localFreeThinkingChairs.value = localFreeThinkingChairs.value.filterNot { it.id == id }
        localChairMeta.value = localChairMeta.value.filterNot { it.chairId == id }
        runCatching {
            persistPortalConfigList(
                session = session,
                key = "mok_chairs_meta",
                encoded = PortalJsonMappers.encodeChairMetaConfigs(localChairMeta.value)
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
                    encoded = PortalJsonMappers.encodeChairMetaConfigs(localChairMeta.value)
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
        notes: String = "",
        applicantProfileSnapshot: com.example.data.model.ApplicantProfileSnapshot? = null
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
        val resolvedSnapshot = applicantProfileSnapshot ?: session.toApplicantSnapshot(
            contactNameOverride = cleanName,
            contactPhoneOverride = cleanPhone
        )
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
                notes = notes,
                applicantProfileSnapshot = resolvedSnapshot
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
        persistPortalConfigList(session, "mok_club_public_programs", PortalJsonMappers.encodeClubPublicPrograms(localClubPublicPrograms.value))
        recordLocalAudit(session, "SAVE_CLUB_PUBLIC_PROGRAM", "btmo_system_state", id, "ذخیره برنامه عمومی باشگاه: ${clean.title}")
    }

    suspend fun deleteClubPublicProgram(session: PortalAuthSession, id: String): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        require(id.isNotBlank())
        localClubPublicPrograms.value = localClubPublicPrograms.value.filterNot { it.id == id }
        persistPortalConfigList(session, "mok_club_public_programs", PortalJsonMappers.encodeClubPublicPrograms(localClubPublicPrograms.value))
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
        persistPortalConfigList(session, "mok_clinic_problems", PortalJsonMappers.encodeMusicClinicProblems(localMusicClinicProblems.value))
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
        persistPortalConfigList(session, "mok_clinic_problems", PortalJsonMappers.encodeMusicClinicProblems(localMusicClinicProblems.value))
        recordLocalAudit(session, "DELETE_CLINIC_PROBLEM", "btmo_system_state", id, "حذف محور کلینیک موسیقی $id")
    }

    // --- HOUSE & CLUB MEMBERSHIPS, CLUB EXECUTIVE REQUESTS, MANAGED HALL BANNERS ---

    suspend fun submitSpaceSubscriptionRequest(
        session: PortalAuthSession,
        targetType: String, // HOUSE, CLUB
        targetId: String,
        targetTitle: String,
        notes: String = ""
    ): Result<SpaceSubscriptionMember> = runCatching {
        check(session.authenticated && session.userId.isNotBlank()) {
            "برای ثبت درخواست عضویت، لطفاً ابتدا وارد حساب کاربری خود شوید."
        }
        val cleanType = targetType.trim().uppercase()
        require(cleanType == "HOUSE" || cleanType == "CLUB") { "نوع فضای عضویت نامعتبر است." }
        val cleanTargetId = targetId.trim()
        require(cleanTargetId.isNotBlank()) { "فضای مورد نظر انتخاب نشده است." }
        val cleanNotes = notes.trim().take(1000)
        val nowMs = ServerClock.nowMs()
        val existing = localSpaceMemberships.value.firstOrNull {
            it.userId == session.userId && it.targetType == cleanType && it.targetId == cleanTargetId
        }
        val id = existing?.takeIf { !it.isMembershipActive() }?.id ?: "sub_${System.currentTimeMillis()}"
        val member = SpaceSubscriptionMember(
            id = id,
            targetType = cleanType,
            targetId = cleanTargetId,
            targetTitle = targetTitle.trim().take(160),
            userId = session.userId,
            userName = session.displayName.ifBlank { session.phone.ifBlank { "عضو MOK" } }.take(120),
            phone = session.phone.take(40),
            notes = cleanNotes,
            status = "PENDING_APPROVAL",
            startedAtEpochMs = 0L,
            adminNote = "",
            createdAtText = JalaliCalendar.formatEpochJalaliDate(nowMs)
        )
        localSpaceMemberships.upsertLocal(id, { it.id }, member)
        if (session.isAdminSession && !session.isRevoked && !session.mustChangePassword) {
            persistPortalConfigList(
                session,
                "mok_space_memberships",
                PortalJsonMappers.encodeSpaceMemberships(localSpaceMemberships.value)
            )
        } else if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.submitPortalRequest(
                token = session.token,
                userName = member.userName,
                phone = member.phone.ifBlank { "09000000000" },
                requestType = if (cleanType == "HOUSE") "HOUSE_MEMBERSHIP" else "CLUB_MEMBERSHIP",
                targetTitle = member.targetTitle,
                description = buildString {
                    append("کد درخواست عضویت: ").append(id)
                    append("\nشناسه فضا: ").append(cleanTargetId)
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
            houseId = config.houseId.trim()
        )
        localHouseSubscriptionConfigs.upsertLocal(clean.houseId, { it.houseId }, clean)
        persistPortalConfigList(
            session,
            "mok_house_subscriptions",
            PortalJsonMappers.encodeHouseSubscriptionConfigs(localHouseSubscriptionConfigs.value)
        )
        recordLocalAudit(session, "SAVE_HOUSE_SUB_CONFIG", "btmo_system_state", clean.houseId, "به‌روزرسانی تنظیمات عضویت خانه ${clean.houseId}")
    }

    suspend fun saveClubSubscriptionConfig(
        session: PortalAuthSession,
        config: ClubSubscriptionConfig
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        require(config.clubId.isNotBlank()) { "شناسه کلوب الزامی است." }
        val clean = config.copy(
            clubId = config.clubId.trim(),
            capacityCount = 0
        )
        localClubSubscriptionConfigs.upsertLocal(clean.clubId, { it.clubId }, clean)
        persistPortalConfigList(
            session,
            "mok_club_subscriptions",
            PortalJsonMappers.encodeClubSubscriptionConfigs(localClubSubscriptionConfigs.value)
        )
        recordLocalAudit(session, "SAVE_CLUB_SUB_CONFIG", "btmo_system_state", clean.clubId, "به‌روزرسانی تنظیمات کلوب ${clean.clubId}")
    }

    suspend fun updateSpaceMembershipStatus(
        session: PortalAuthSession,
        membershipId: String,
        newStatus: String,
        adminNote: String = ""
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        val normalized = when (newStatus.trim().uppercase()) {
            "APPROVED" -> "ACTIVE"
            "PENDING", "PENDING_PAYMENT" -> "PENDING_APPROVAL"
            else -> newStatus.trim().uppercase()
        }
        require(normalized in setOf("PENDING_APPROVAL", "ACTIVE", "REJECTED", "REVOKED", "CANCELLED", "EXPIRED")) {
            "وضعیت عضویت نامعتبر است."
        }
        val existing = localSpaceMemberships.value.firstOrNull { it.id == membershipId }
            ?: error("رکورد عضویت یافت نشد.")
        val nowMs = ServerClock.nowMs()
        val startedAt = when (normalized) {
            "ACTIVE" -> nowMs
            "REJECTED", "REVOKED", "CANCELLED", "EXPIRED" -> 0L
            else -> existing.startedAtEpochMs
        }
        val expiresAt = when (normalized) {
            "ACTIVE" -> nowMs + MEMBERSHIP_VALIDITY_MS
            "REJECTED", "REVOKED", "CANCELLED" -> 0L
            "EXPIRED" -> if (existing.expiresAtEpochMs in 1L..nowMs) existing.expiresAtEpochMs else nowMs
            else -> existing.expiresAtEpochMs
        }
        val cleanNote = adminNote.trim().take(500)
        val updated = existing.copy(
            status = normalized,
            startedAtEpochMs = startedAt,
            expiresAtEpochMs = expiresAt,
            adminNote = cleanNote,
            rejectionReason = if (normalized == "REJECTED") cleanNote.ifBlank { existing.rejectionReason } else existing.rejectionReason,
            cancellationReason = if (normalized == "REVOKED" || normalized == "CANCELLED") cleanNote.ifBlank { existing.cancellationReason } else existing.cancellationReason
        )
        localSpaceMemberships.upsertLocal(membershipId, { it.id }, updated)
        persistPortalConfigList(
            session,
            "mok_space_memberships",
            PortalJsonMappers.encodeSpaceMemberships(localSpaceMemberships.value)
        )
        recordLocalAudit(session, "UPDATE_SPACE_MEMBERSHIP", "btmo_system_state", membershipId, "تغییر وضعیت عضویت ${existing.targetTitle} به $normalized")
    }

    suspend fun renewSpaceMembership(
        session: PortalAuthSession,
        membershipId: String,
        durationDays: Int = 30,
        reason: String = ""
    ): Result<SpaceSubscriptionMember> = runCatching {
        requireAdminSession(session, "PAGES")
        val existing = localSpaceMemberships.value.firstOrNull { it.id == membershipId }
            ?: error("رکورد عضویت یافت نشد.")
        val nowMs = ServerClock.nowMs()
        val safeDays = durationDays.coerceIn(1, 365)
        val addMs = safeDays * 86_400_000L
        val wasActiveAndUnexpired = existing.effectiveStatus(nowMs) == "ACTIVE" && existing.expiresAtEpochMs > nowMs
        val newStart = if (wasActiveAndUnexpired && existing.startedAtEpochMs > 0L) existing.startedAtEpochMs else nowMs
        val newExpiry = if (wasActiveAndUnexpired) existing.expiresAtEpochMs + addMs else nowMs + addMs
        val updated = existing.copy(
            status = "ACTIVE",
            startedAtEpochMs = newStart,
            expiresAtEpochMs = newExpiry,
            renewalCount = existing.renewalCount + 1,
            adminNote = reason.trim().take(500).ifBlank { existing.adminNote }
        )
        localSpaceMemberships.upsertLocal(membershipId, { it.id }, updated)
        persistPortalConfigList(
            session,
            "mok_space_memberships",
            PortalJsonMappers.encodeSpaceMemberships(localSpaceMemberships.value)
        )
        recordLocalAudit(
            session,
            "RENEW_SPACE_MEMBERSHIP",
            "btmo_system_state",
            membershipId,
            "تمدید $safeDays روزه عضویت ${existing.targetTitle}"
        )
        updated
    }

    suspend fun createOrActivateSpaceMembershipForUser(
        session: PortalAuthSession,
        targetType: String,
        targetId: String,
        targetTitle: String,
        userId: String,
        userName: String,
        phone: String,
        adminNote: String = ""
    ): Result<SpaceSubscriptionMember> = runCatching {
        requireAdminSession(session, "PAGES")
        val cleanType = targetType.trim().uppercase()
        require(cleanType == "HOUSE" || cleanType == "CLUB")
        val nowMs = ServerClock.nowMs()
        val id = "sub_${System.currentTimeMillis()}"
        val member = SpaceSubscriptionMember(
            id = id,
            targetType = cleanType,
            targetId = targetId.trim(),
            targetTitle = targetTitle.trim(),
            userId = userId.trim().ifBlank { phone.trim() },
            userName = userName.trim().ifBlank { "عضو MOK" },
            phone = phone.trim(),
            status = "ACTIVE",
            startedAtEpochMs = nowMs,
            expiresAtEpochMs = nowMs + MEMBERSHIP_VALIDITY_MS,
            adminNote = adminNote.trim().take(500),
            createdAtText = JalaliCalendar.formatEpochJalaliDate(nowMs)
        )
        localSpaceMemberships.upsertLocal(id, { it.id }, member)
        persistPortalConfigList(
            session,
            "mok_space_memberships",
            PortalJsonMappers.encodeSpaceMemberships(localSpaceMemberships.value)
        )
        recordLocalAudit(session, "ACTIVATE_SPACE_MEMBERSHIP", "btmo_system_state", id, "فعال‌سازی عضویت ${member.targetTitle} برای ${member.userName}")
        member
    }

    suspend fun deleteSpaceMembership(session: PortalAuthSession, membershipId: String): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        localSpaceMemberships.value = localSpaceMemberships.value.filterNot { it.id == membershipId }
        persistPortalConfigList(
            session,
            "mok_space_memberships",
            PortalJsonMappers.encodeSpaceMemberships(localSpaceMemberships.value)
        )
        recordLocalAudit(session, "DELETE_SPACE_MEMBERSHIP", "btmo_system_state", membershipId, "حذف رکورد عضویت $membershipId")
    }

    suspend fun deletePieceProposal(session: PortalAuthSession, proposalId: String): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        localPieceProposals.value = localPieceProposals.value.filterNot { it.id == proposalId }
        recordLocalAudit(session, "DELETE_PIECE_PROPOSAL", "btmo_system_state", proposalId, "حذف پیشنهاد قطعه $proposalId")
    }

    suspend fun addPieceProposal(proposal: SpacePieceProposal) {
        val id = proposal.id.ifBlank { "prop_${System.currentTimeMillis()}" }
        localPieceProposals.upsertLocal(id, { it.id }, proposal.copy(id = id))
    }

    suspend fun deleteArchiveComment(session: PortalAuthSession, commentId: String): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        localArchiveComments.value = localArchiveComments.value.filterNot { it.id == commentId }
        recordLocalAudit(session, "DELETE_ARCHIVE_COMMENT", "btmo_system_state", commentId, "حذف دیدگاه آرشیو $commentId")
    }

    suspend fun addArchiveComment(comment: SpaceArchiveComment) {
        val id = comment.id.ifBlank { "acom_${System.currentTimeMillis()}" }
        localArchiveComments.upsertLocal(id, { it.id }, comment.copy(id = id))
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
        description: String,
        sectionMemberships: List<SectionMembershipItem> = emptyList()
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
                    (it.targetId == cleanClubId || MokSpaceMappings.matchesSameClub(it.targetId, cleanClubId)) &&
                    (it.userId == session.userId || (session.phone.isNotBlank() && it.phone == session.phone)) &&
                    it.isMembershipActive()
            } ||
            sectionMemberships.any {
                it.sectionType == SectionType.CLUB &&
                    (it.sectionId == cleanClubId || MokSpaceMappings.matchesSameClub(it.sectionId, cleanClubId)) &&
                    (it.userId == session.userId || (session.phone.isNotBlank() && it.userPhone == session.phone)) &&
                    it.status == SectionMembershipStatus.ACTIVE
            }
        check(hasClubAccess) {
            "این بخش پس از تأیید درخواست عضویت «$clubTitle» برای شما باز می‌شود."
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
                PortalJsonMappers.encodeClubExecutiveRequests(localClubExecutiveRequests.value)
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
            PortalJsonMappers.encodeClubExecutiveRequests(localClubExecutiveRequests.value)
        )
        recordLocalAudit(session, "UPDATE_CLUB_EXEC_REQUEST", "btmo_system_state", requestId, "تغییر وضعیت درخواست کلوب ${existing.title} به $normalized")
    }

    suspend fun updateClubExecutiveRequestWorkflow(
        session: PortalAuthSession,
        requestId: String,
        status: String,
        adminNote: String,
        trainingSupportNote: String,
        hallAssignment: String,
        scheduledDateTimeText: String,
        equipmentNeeds: String
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        val normalized = status.trim().uppercase()
        val allowed = setOf(
            "NEW", "GROUP_FORMING", "IN_REVIEW", "APPROVED", "REHEARSAL",
            "SCHEDULED", "PERFORMED", "FILMED_PUBLISHED", "FEEDBACK_OPEN",
            "NEEDS_INFO", "REJECTED", "COMPLETED", "ARCHIVED"
        )
        require(normalized in allowed) { "مرحله یا وضعیت درخواست اجرایی نامعتبر است." }
        val existing = localClubExecutiveRequests.value.firstOrNull { it.id == requestId }
            ?: error("درخواست کلوب یافت نشد.")
        val updated = existing.copy(
            status = normalized,
            adminNote = adminNote.trim().take(1000),
            trainingSupportNote = trainingSupportNote.trim().take(1000),
            hallAssignment = hallAssignment.trim().take(300),
            scheduledDateTimeText = scheduledDateTimeText.trim().take(120),
            equipmentNeeds = equipmentNeeds.trim().take(500)
        )
        localClubExecutiveRequests.upsertLocal(requestId, { it.id }, updated)
        persistPortalConfigList(
            session,
            "mok_club_executive_requests",
            PortalJsonMappers.encodeClubExecutiveRequests(localClubExecutiveRequests.value)
        )
        recordLocalAudit(
            session,
            "UPDATE_CLUB_EXEC_WORKFLOW",
            "btmo_system_state",
            requestId,
            "به‌روزرسانی گردش کار ۹ مرحله‌ای «${existing.title}» به مرحله $normalized"
        )
    }

    suspend fun markClubExecutionVideoPublished(
        session: PortalAuthSession,
        requestId: String,
        mediaId: String,
        videoUrl: String,
        performersSummary: String
    ): Result<Unit> = runCatching {
        requireAdminSession(session, "PAGES")
        val existing = localClubExecutiveRequests.value.firstOrNull { it.id == requestId }
            ?: error("درخواست کلوب یافت نشد.")
        val updated = existing.copy(
            status = "FILMED_PUBLISHED",
            publishedVideoMediaId = mediaId.trim(),
            publishedVideoUrl = videoUrl.trim().take(1000),
            groupMembersSummary = existing.groupMembersSummary.ifBlank { performersSummary.trim().take(400) },
            adminNote = existing.adminNote.ifBlank { "فیلم اجرا در آرشیو کلوب منتشر شد." }
        )
        localClubExecutiveRequests.upsertLocal(requestId, { it.id }, updated)
        persistPortalConfigList(
            session,
            "mok_club_executive_requests",
            PortalJsonMappers.encodeClubExecutiveRequests(localClubExecutiveRequests.value)
        )
        recordLocalAudit(
            session,
            "PUBLISH_CLUB_EXEC_VIDEO",
            "btmo_system_state",
            requestId,
            "انتشار فیلم اجرای «${existing.title}» در آرشیو کلوب"
        )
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
            PortalJsonMappers.encodeManagedHallBanners(localManagedHallBanners.value)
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
            PortalJsonMappers.encodeManagedHallBanners(localManagedHallBanners.value)
        )
        recordLocalAudit(session, "DELETE_MANAGED_HALL_BANNER", "btmo_system_state", id, "حذف بنر تالار $id")
    }

    // --- BTMO SHOWCASE CMS & BARG RIZAN ARCHIVE VIDEO CMS ---

    suspend fun saveBtmoShowcaseConfig(
        session: PortalAuthSession,
        config: BtmoShowcaseConfig
    ): Result<Unit> = runCatching {
        requireAdminSession(session)
        val canManageBtmoShowcase = session.isPrimaryOwner ||
            session.role == UserRole.OWNER ||
            session.role == UserRole.ADMIN ||
            session.hasPermission("PAGES") ||
            session.hasPermission("BTMO") ||
            session.hasPermission("BTMO_CONTENT") ||
            session.hasPermission("MEDIA") ||
            session.hasPermission("CONTENT")
        check(canManageBtmoShowcase) {
            "دسترسی به مدیریت محتوای معرفی و ویدیوهای BTMO برای حساب شما فعال نیست."
        }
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
        val encodedShowcase = PortalJsonMappers.encodeBtmoShowcaseConfig(clean).apply {
            val themeCfg = localCardThemeConfig.value
            if (themeCfg.hasAnyCustomization || themeCfg.updatedAtEpochMs > 0L) {
                put("cardThemeConfig", themeCfg.toJson())
            }
            val cmsCfg = localCmsConfig.value
            if (cmsCfg.hasAnyCustomization || cmsCfg.updatedAtEpochMs > 0L) {
                put("cmsConfig", cmsCfg.toJson())
            }
            val clefCfg = localSmartTrebleClefConfig.value
            if (clefCfg.updatedAtEpochMs > 0L || clefCfg.enabled || clefCfg.targetKey.isNotBlank()) {
                put("smartTrebleClefConfig", clefCfg.toJson())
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
        val primaryRes = runCatching {
            persistPortalConfigList(session, "mok_card_theme_config", encodedTheme)
        }
        val showcaseWithTheme = PortalJsonMappers.encodeBtmoShowcaseConfig(localBtmoShowcaseConfig.value).apply {
            put("cardThemeConfig", encodedTheme)
            val cmsCfg = localCmsConfig.value
            if (cmsCfg.hasAnyCustomization || cmsCfg.updatedAtEpochMs > 0L) {
                put("cmsConfig", cmsCfg.toJson())
            }
            val clefCfg = localSmartTrebleClefConfig.value
            if (clefCfg.updatedAtEpochMs > 0L || clefCfg.enabled || clefCfg.targetKey.isNotBlank()) {
                put("smartTrebleClefConfig", clefCfg.toJson())
            }
        }
        val mirrorRes = runCatching {
            persistPortalConfigList(session, "mok_btmo_showcase", showcaseWithTheme)
        }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank() && primaryRes.isFailure && mirrorRes.isFailure) {
            throw (primaryRes.exceptionOrNull() ?: mirrorRes.exceptionOrNull()
                ?: IllegalStateException("خطا در ذخیره تنظیمات رنگ روی سرور"))
        }
        recordLocalAudit(
            session,
            "SAVE_CARD_THEME_CONFIG",
            "btmo_system_state",
            "mok_card_theme_config",
            "به‌روزرسانی پالت و رنگ‌بندی کادرها و بخش‌های MOK"
        )
    }

    suspend fun saveCmsConfig(
        session: PortalAuthSession,
        config: com.example.ui.cms.MokCmsConfig
    ): Result<Unit> = runCatching {
        requireAdminSession(session)
        val allowed = session.role == UserRole.OWNER ||
            session.role == UserRole.ADMIN ||
            session.hasPermission("PAGES")
        check(allowed) {
            "فقط مالک، مدیر ارشد یا ادمین دارای دسترسی صفحات مجاز به ویرایش متن‌ها و کنترل نمایش است."
        }
        val nowMs = ServerClock.nowMs().takeIf { it > 0L } ?: System.currentTimeMillis()
        val actorLabel = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
        val clean = config.copy(
            visibilityOverrides = config.visibilityOverrides.filterKeys { !config.isProtectedComponent(it) },
            updatedAtEpochMs = maxOf(config.updatedAtEpochMs, nowMs),
            updatedBy = actorLabel.take(120)
        )
        localCmsConfig.value = clean
        val encodedCms = clean.toJson()
        val primaryRes = runCatching {
            persistPortalConfigList(session, "mok_cms_config", encodedCms)
        }
        val showcaseWithCms = PortalJsonMappers.encodeBtmoShowcaseConfig(localBtmoShowcaseConfig.value).apply {
            val themeCfg = localCardThemeConfig.value
            if (themeCfg.hasAnyCustomization || themeCfg.updatedAtEpochMs > 0L) {
                put("cardThemeConfig", themeCfg.toJson())
            }
            put("cmsConfig", encodedCms)
            val clefCfg = localSmartTrebleClefConfig.value
            if (clefCfg.updatedAtEpochMs > 0L || clefCfg.enabled || clefCfg.targetKey.isNotBlank()) {
                put("smartTrebleClefConfig", clefCfg.toJson())
            }
        }
        val mirrorRes = runCatching {
            persistPortalConfigList(session, "mok_btmo_showcase", showcaseWithCms)
        }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank() && primaryRes.isFailure && mirrorRes.isFailure) {
            throw (primaryRes.exceptionOrNull() ?: mirrorRes.exceptionOrNull()
                ?: IllegalStateException("خطا در ذخیره تنظیمات متن و نمایش روی سرور"))
        }
        recordLocalAudit(
            session,
            "SAVE_CMS_CONFIG",
            "btmo_system_state",
            "mok_cms_config",
            "به‌روزرسانی متن‌ها و وضعیت نمایش اجزای رابط کاربری MOK"
        )
    }

    suspend fun saveSmartTrebleClefConfig(
        session: PortalAuthSession,
        config: SmartTrebleClefConfig
    ): Result<SmartTrebleClefConfig> = runCatching {
        requireAdminSession(session)
        val allowed = session.role == UserRole.OWNER ||
            session.role == UserRole.ADMIN ||
            session.hasPermission("PAGES")
        check(allowed) {
            "فقط مالک، مدیر ارشد یا ادمین دارای دسترسی صفحات مجاز به کنترل کلید سل هوشمند است."
        }
        val previous = localSmartTrebleClefConfig.value
        val nowMs = ServerClock.nowMs().takeIf { it > 0L } ?: System.currentTimeMillis()
        val actorLabel = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
        val clean = config.sanitized().copy(
            updatedAtEpochMs = maxOf(config.updatedAtEpochMs, nowMs),
            updatedBy = actorLabel.take(120)
        )
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val encodedClef = clean.toJson()
            val primaryRes = runCatching {
                persistPortalConfigList(session, "mok_smart_treble_clef_config", encodedClef)
            }
            val showcaseWithClef = PortalJsonMappers.encodeBtmoShowcaseConfig(localBtmoShowcaseConfig.value).apply {
                val themeCfg = localCardThemeConfig.value
                if (themeCfg.hasAnyCustomization || themeCfg.updatedAtEpochMs > 0L) {
                    put("cardThemeConfig", themeCfg.toJson())
                }
                val cmsCfg = localCmsConfig.value
                if (cmsCfg.hasAnyCustomization || cmsCfg.updatedAtEpochMs > 0L) {
                    put("cmsConfig", cmsCfg.toJson())
                }
                put("smartTrebleClefConfig", encodedClef)
                val updateCfg = localAppUpdateConfig.value
                if (updateCfg.updatedAtEpochMs > 0L || updateCfg.enabled || updateCfg.latestVersionCode > 0) {
                    put("appUpdateConfig", updateCfg.toJson())
                }
            }
            val mirrorRes = runCatching {
                persistPortalConfigList(session, "mok_btmo_showcase", showcaseWithClef)
            }
            if (primaryRes.isFailure && mirrorRes.isFailure) {
                localSmartTrebleClefConfig.value = previous
                throw (primaryRes.exceptionOrNull() ?: mirrorRes.exceptionOrNull()
                    ?: IllegalStateException("خطا در ذخیره وضعیت کلید سل هوشمند روی سرور"))
            }
        }
        localSmartTrebleClefConfig.value = clean
        recordLocalAudit(
            session,
            "UPDATE_SMART_TREBLE_CLEF_CONFIG",
            "btmo_system_state",
            "mok_smart_treble_clef_config",
            if (clean.enabled) {
                "فعال‌سازی کلید سل هوشمند (مقصد: ${clean.resolvedDestination()?.titleFa ?: "تعیین‌نشده"})"
            } else {
                "غیرفعال‌سازی کلید سل هوشمند"
            }
        )
        clean
    }

    suspend fun saveAppUpdateConfig(
        session: PortalAuthSession,
        config: AppUpdateConfig,
        confirmRollback: Boolean = false
    ): Result<AppUpdateConfig> = runCatching {
        requireAdminSession(session)
        val allowed = session.role == UserRole.OWNER ||
            session.role == UserRole.ADMIN ||
            session.hasPermission("PAGES")
        check(allowed) {
            "فقط مالک، مدیر ارشد یا ادمین دارای دسترسی صفحات مجاز به مدیریت به‌روزرسانی برنامه است."
        }
        val cleanUrl = config.downloadUrl.trim()
        require(cleanUrl.isBlank() || com.example.util.UrlUtils.isSafeUpdateDownloadUrl(cleanUrl)) {
            "نشانی دانلود نسخه جدید معتبر نیست (فقط HTTPS یا سرور رسمی موک مجاز است)."
        }
        val previous = localAppUpdateConfig.value
        val requiresRollback = config.requiresRollbackApproval(previous)
        check(!requiresRollback || confirmRollback) {
            "بازگشت به نسخه قبلی بدون تأیید صریح مدیر مجاز نیست."
        }
        val nowMs = ServerClock.nowMs().takeIf { it > 0L } ?: System.currentTimeMillis()
        val actorLabel = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
        val cleanInput = config.sanitized().copy(
            updatedAtEpochMs = maxOf(config.updatedAtEpochMs, previous.updatedAtEpochMs + 1L, nowMs),
            updatedBy = actorLabel.take(120)
        )
        val savedConfig = if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val res = AdminAuthClient.saveAppUpdateConfig(
                token = session.token,
                config = cleanInput,
                confirmRollback = confirmRollback
            )
            if (res.isFailure) {
                throw (res.exceptionOrNull()
                    ?: IllegalStateException("خطا در ذخیره تنظیمات به‌روزرسانی برنامه روی سرور"))
            }
            val serverCfg = res.getOrThrow().sanitized()
            // Keep Firebase mirror in sync when Firestore is configured
            runCatching {
                persistPortalConfigList(session, "mok_app_update_config", serverCfg.toJson(confirmRollback = confirmRollback))
            }
            serverCfg
        } else {
            val versionChanged = cleanInput.latestVersionCode > 0 && (
                cleanInput.latestVersionCode != previous.latestVersionCode ||
                    cleanInput.latestVersionName != previous.latestVersionName ||
                    cleanInput.updateMode != previous.updateMode ||
                    requiresRollback
                )
            val nextHistory = if (versionChanged) {
                listOf(
                    com.example.data.model.AppReleaseHistoryEntry(
                        versionCode = cleanInput.latestVersionCode,
                        versionName = cleanInput.latestVersionName,
                        minSupportedVersionCode = cleanInput.minSupportedVersionCode,
                        updateMode = cleanInput.updateMode,
                        releaseDateText = cleanInput.releaseDateText,
                        releaseNotes = cleanInput.releaseNotes.take(1000),
                        downloadUrl = cleanInput.downloadUrl,
                        publishedAtEpochMs = cleanInput.updatedAtEpochMs,
                        publishedBy = cleanInput.updatedBy,
                        isRollback = requiresRollback
                    )
                ) + previous.releaseHistory
            } else {
                previous.releaseHistory
            }
            val merged = cleanInput.copy(
                releaseHistory = nextHistory.take(30),
                highestPublishedVersionCode = maxOf(
                    previous.highestPublishedVersionCode,
                    previous.latestVersionCode,
                    cleanInput.latestVersionCode
                )
            )
            runCatching {
                persistPortalConfigList(session, "mok_app_update_config", merged.toJson(confirmRollback = confirmRollback))
            }
            merged
        }
        localAppUpdateConfig.value = savedConfig
        recordLocalAudit(
            session,
            if (requiresRollback) "ROLLBACK_APP_RELEASE_CONFIG" else "UPDATE_APP_RELEASE_CONFIG",
            "btmo_system_state",
            "mok_app_update_config",
            if (savedConfig.enabled) {
                "انتشار نسخه ${savedConfig.latestVersionName.ifBlank { savedConfig.latestVersionCode.toString() }} (${savedConfig.parsedMode.labelFa})"
            } else {
                "غیرفعال‌سازی به‌روزرسانی برنامه"
            }
        )
        savedConfig
    }

    suspend fun saveActiveEnsemblesConfig(
        session: PortalAuthSession,
        config: ActiveEnsemblesConfig
    ): Result<ActiveEnsemblesConfig> = runCatching {
        requireAdminSession(session)
        val allowed = session.role == UserRole.OWNER ||
            session.role == UserRole.ADMIN ||
            session.hasPermission("PAGES")
        check(allowed) {
            "فقط مالک، مدیر ارشد یا ادمین دارای دسترسی صفحات مجاز به مدیریت گروه‌نوازی‌های فعال است."
        }
        val previous = localActiveEnsemblesConfig.value
        val nowMs = ServerClock.nowMs().takeIf { it > 0L } ?: System.currentTimeMillis()
        val actorLabel = session.displayName.ifBlank { session.username.ifBlank { session.phone } }
        val clean = config.sanitized().copy(
            initialized = true,
            updatedAtEpochMs = maxOf(config.updatedAtEpochMs, previous.updatedAtEpochMs + 1L, nowMs),
            updatedBy = actorLabel.take(120)
        )
        val savedConfig = if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val encoded = clean.toJson()
            val primaryRes = runCatching {
                persistPortalConfigList(session, "mok_active_ensembles_config", encoded)
            }
            if (primaryRes.isFailure) {
                // Backward-compatibility fallback for older servers without mok_active_ensembles_config key:
                // merge into the latest remote mok_btmo_showcase so existing showcase fields are never overwritten.
                val baseShowcase = runCatching {
                    AdminAuthClient.fetchFullPortalConfig().getOrNull()?.btmoShowcaseConfig
                }.getOrNull() ?: localBtmoShowcaseConfig.value
                val showcaseWithEnsembles = PortalJsonMappers.encodeBtmoShowcaseConfig(baseShowcase).apply {
                    val themeCfg = localCardThemeConfig.value
                    if (themeCfg.hasAnyCustomization || themeCfg.updatedAtEpochMs > 0L) {
                        put("cardThemeConfig", themeCfg.toJson())
                    }
                    val cmsCfg = localCmsConfig.value
                    if (cmsCfg.hasAnyCustomization || cmsCfg.updatedAtEpochMs > 0L) {
                        put("cmsConfig", cmsCfg.toJson())
                    }
                    val clefCfg = localSmartTrebleClefConfig.value
                    if (clefCfg.updatedAtEpochMs > 0L || clefCfg.enabled) {
                        put("smartTrebleClefConfig", clefCfg.toJson())
                    }
                    val updateCfg = localAppUpdateConfig.value
                    if (updateCfg.updatedAtEpochMs > 0L || updateCfg.enabled || updateCfg.latestVersionCode > 0) {
                        put("appUpdateConfig", updateCfg.toJson())
                    }
                    put("activeEnsemblesConfig", encoded)
                }
                val mirrorRes = runCatching {
                    persistPortalConfigList(session, "mok_btmo_showcase", showcaseWithEnsembles)
                }
                if (mirrorRes.isFailure) {
                    localActiveEnsemblesConfig.value = previous
                    throw (primaryRes.exceptionOrNull() ?: mirrorRes.exceptionOrNull()
                        ?: IllegalStateException("خطا در ذخیره فهرست گروه‌نوازی‌های فعال روی سرور"))
                }
            }
            clean
        } else {
            runCatching {
                persistPortalConfigList(session, "mok_active_ensembles_config", clean.toJson())
            }
            clean
        }
        localActiveEnsemblesConfig.value = savedConfig
        recordLocalAudit(
            session,
            "UPDATE_ACTIVE_ENSEMBLES_CONFIG",
            "btmo_system_state",
            "mok_active_ensembles_config",
            "به‌روزرسانی گروه‌نوازی‌های فعال (${savedConfig.items.size} گزینه، ${savedConfig.items.count { it.enabled }} فعال)"
        )
        savedConfig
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
        val existing = localBargRizanVideos.value.firstOrNull { it.id == id }
        val resolvedPublishedAtMs = when {
            video.publishedAtMs > 0L -> video.publishedAtMs
            existing != null && existing.publishedAtMs > 0L -> existing.publishedAtMs
            else -> nowMs
        }
        val clean = video.copy(
            id = id,
            title = cleanTitle.take(200),
            description = video.description.trim().take(3000),
            videoUrl = cleanUrl.take(1000),
            coverUrl = video.coverUrl.trim().take(1000),
            sortOrder = nextSortOrder,
            createdAtText = video.createdAtText.ifBlank { existing?.createdAtText.orEmpty().ifBlank { JalaliCalendar.formatEpochJalaliDate(nowMs) } },
            publishedAtMs = resolvedPublishedAtMs,
            viewCount = maxOf(video.viewCount, existing?.viewCount ?: 0L),
            likesCount = maxOf(video.likesCount, existing?.likesCount ?: 0),
            commentsCount = maxOf(video.commentsCount, existing?.commentsCount ?: 0),
            likedByMe = existing?.likedByMe ?: video.likedByMe
        )
        localBargRizanVideos.upsertLocal(id, { it.id }, clean)
        persistPortalConfigList(
            session,
            "mok_barg_rizan_videos",
            PortalJsonMappers.encodeBargRizanArchiveVideos(localBargRizanVideos.value)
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
            PortalJsonMappers.encodeBargRizanArchiveVideos(localBargRizanVideos.value)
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
            PortalJsonMappers.encodeBargRizanArchiveVideos(localBargRizanVideos.value)
        )
        recordLocalAudit(session, "REORDER_BARG_RIZAN_VIDEOS", "btmo_system_state", "mok_barg_rizan_videos", "به‌روزرسانی ترتیب ویدئوهای برگ‌ریزان")
    }

    fun applyBargRizanArchiveVideoStats(
        videoId: String,
        viewCount: Long? = null,
        likesCount: Int? = null,
        commentsCount: Int? = null,
        likedByMe: Boolean? = null,
        savesCount: Int? = null,
        savedByMe: Boolean? = null,
        sharesCount: Int? = null,
        publishedAtMs: Long? = null
    ) {
        localBargRizanVideos.value = localBargRizanVideos.value.map { video ->
            if (video.id == videoId) {
                video.copy(
                    viewCount = viewCount?.coerceAtLeast(0L) ?: video.viewCount,
                    likesCount = likesCount?.coerceAtLeast(0) ?: video.likesCount,
                    commentsCount = commentsCount?.coerceAtLeast(0) ?: video.commentsCount,
                    likedByMe = likedByMe ?: video.likedByMe,
                    savesCount = savesCount?.coerceAtLeast(0) ?: video.savesCount,
                    savedByMe = savedByMe ?: video.savedByMe,
                    sharesCount = sharesCount?.coerceAtLeast(0) ?: video.sharesCount,
                    publishedAtMs = publishedAtMs?.takeIf { it > 0L } ?: video.publishedAtMs
                )
            } else video
        }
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
            descriptionOverride = banner.descriptionOverride.trim().take(4000),
            pageTitle = banner.pageTitle.trim().take(200),
            extraDescription = banner.extraDescription.trim().take(4000),
            announcementText = banner.announcementText.trim().take(1200),
            accordionTitle = banner.accordionTitle.trim().take(200),
            buttonLabels = banner.buttonLabels.entries
                .associate { (k, v) -> k.trim().take(60) to v.trim().take(100) }
                .filter { it.key.isNotBlank() && it.value.isNotBlank() },
            sectionOrder = banner.sectionOrder.map { it.trim() }.filter { it.isNotBlank() }.distinct(),
            disabledSections = banner.disabledSections.map { it.trim() }.filter { it.isNotBlank() }.distinct(),
            customSections = banner.customSections
                .filter { PosterMediaValidator.isSafePosterUrl(it.imageUrl) }
                .mapIndexed { idx, c ->
                    c.copy(
                        id = c.id.trim().ifBlank { "sec_${key.key.lowercase()}_${System.currentTimeMillis()}_$idx" },
                        title = c.title.trim().take(200),
                        subtitle = c.subtitle.trim().take(400),
                        body = c.body.trim().take(3000),
                        imageUrl = c.imageUrl.trim().take(800),
                        buttonLabel = c.buttonLabel.trim().take(100),
                        order = if (c.order > 0) c.order else idx + 1
                    )
                }
        )
        localEventBannerConfigs.upsertLocal(key.key, { it.eventKey }, clean)
        persistPortalConfigList(
            session,
            "mok_events_banners",
            PortalJsonMappers.encodeEventBannerConfigs(localEventBannerConfigs.value)
        )
        recordLocalAudit(session, "SAVE_EVENT_BANNER", "btmo_system_state", key.key, "ویرایش بنر و محتوای صفحه رویداد ${key.titleFa}")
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
            endTimeText = entry.endTimeText.trim().take(60),
            location = entry.location.trim().take(240),
            exactAddress = entry.exactAddress.trim().take(500),
            extraInfo = entry.extraInfo.trim().take(1200),
            bannerImageUrl = entry.bannerImageUrl.trim().take(800)
        )
        localEventCalendarEntries.upsertLocal(id, { it.id }, clean)
        persistPortalConfigList(
            session,
            "mok_event_calendar_entries",
            PortalJsonMappers.encodeEventCalendarEntries(localEventCalendarEntries.value)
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
            PortalJsonMappers.encodeEventCalendarEntries(localEventCalendarEntries.value)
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
            PortalJsonMappers.encodeDebateTopicConfig(clean)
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
            val upper = debaterSubRole.trim().uppercase()
            when {
                upper == "AMBASSADOR" || debaterSubRole.contains("سفیر") -> "AMBASSADOR"
                upper == "RESEARCHER" || debaterSubRole.contains("محقق") -> "RESEARCHER"
                else -> "SPEAKER"
            }
        } else ""
        val isOpenRole = cleanKind != "DEBATER"
        val initialStatusKey = if (isOpenRole) EventApplicationStatus.APPROVED.key else EventApplicationStatus.PENDING.key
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
            statusKey = initialStatusKey,
            adminNote = "",
            createdAtText = dateText
        )
        localDebateParticipants.value = listOf(record) + localDebateParticipants.value

        val role = when {
            cleanKind == "DEBATER" && cleanSubRole == "AMBASSADOR" -> EventParticipationRole.DEBATER_AMBASSADOR
            cleanKind == "DEBATER" && cleanSubRole == "RESEARCHER" -> EventParticipationRole.DEBATER_RESEARCHER
            cleanKind == "DEBATER" && cleanSide == "AGREE" -> EventParticipationRole.DEBATER_AGREE
            cleanKind == "DEBATER" && cleanSide == "OPPOSE" -> EventParticipationRole.DEBATER_OPPOSE
            cleanSide == "AGREE" -> EventParticipationRole.DEBATE_VOTE_AGREE
            else -> EventParticipationRole.DEBATE_VOTE_DISAGREE
        }
        val subRoleLabelFa = when (cleanSubRole) {
            "AMBASSADOR" -> "سفیر"
            "SPEAKER" -> "سخنران"
            "RESEARCHER" -> "محقق"
            else -> ""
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
            debaterSubRole = subRoleLabelFa,
            notes = statement.trim().take(2000),
            statusKey = initialStatusKey,
            submittedAtText = dateText,
            createdAtEpochMs = nowMs
        )
        localEventRegistrations.value = listOf(appRecord) + localEventRegistrations.value

        if (session.isAdminSession && !session.isRevoked && !session.mustChangePassword) {
            persistPortalConfigList(
                session,
                "mok_debate_participants",
                PortalJsonMappers.encodeDebateParticipants(localDebateParticipants.value)
            )
            persistPortalConfigList(
                session,
                "mok_event_registrations",
                PortalJsonMappers.encodeEventRegistrations(localEventRegistrations.value)
            )
        } else if (!isOpenRole && AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            AdminAuthClient.submitPortalRequest(
                token = session.token,
                userName = cleanName,
                phone = cleanPhone,
                requestType = role.sqlRequestType,
                targetTitle = "${MokEventKey.FREE_THINKING_CHAIRS.titleFa} — ${role.titleFa}",
                description = buildString {
                    append("گروه: ").append(if (cleanSide == "AGREE") "موافق" else "مخالف")
                    if (subRoleLabelFa.isNotBlank()) {
                        append(" | نقش مناظره: ").append(subRoleLabelFa)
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
            PortalJsonMappers.encodeDebateParticipants(localDebateParticipants.value)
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
            PortalJsonMappers.encodeDebateTopicConfig(updated)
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
                PortalJsonMappers.encodeOunBaManViewpoints(localOunBaManViewpoints.value)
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
            PortalJsonMappers.encodeOunBaManViewpoints(localOunBaManViewpoints.value)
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
        if (session.isAdminSession && !session.isRevoked && !session.mustChangePassword) {
            localOunBaManNeeds.value = listOf(newItem) + localOunBaManNeeds.value
            persistPortalConfigList(
                session,
                "mok_oun_ba_man_needs",
                PortalJsonMappers.encodeOunBaManNeeds(localOunBaManNeeds.value)
            )
        } else if (AdminAuthClient.isConfigured()) {
            val serverResult = AdminAuthClient.submitPortalRequest(
                token = if (session.authenticated) session.token else "",
                userName = cleanName,
                phone = authorPhone.trim(),
                requestType = "CITY_NEED",
                sourceModule = "CITY_NEEDS",
                targetTitle = "کاستی موسیقی شهر (اون با من) | ${newItem.title}",
                description = buildString {
                    append(newItem.description)
                    if (requiredSkills.isNotBlank()) append("\nتوانمندی مورد نیاز: ").append(requiredSkills.trim())
                    if (isBandRequirement) append("\nمرتبط با گروه‌نوازی")
                }
            )
            serverResult.getOrThrow()
            localOunBaManNeeds.value = listOf(newItem) + localOunBaManNeeds.value
        } else {
            localOunBaManNeeds.value = listOf(newItem) + localOunBaManNeeds.value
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
            PortalJsonMappers.encodeOunBaManNeeds(localOunBaManNeeds.value)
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
            PortalJsonMappers.encodeOunBaManNeeds(localOunBaManNeeds.value)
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
            PortalJsonMappers.encodeOunBaManNeeds(localOunBaManNeeds.value)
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
                PortalJsonMappers.encodeOunBaManNeeds(localOunBaManNeeds.value)
            )
            persistPortalConfigList(
                session,
                "mok_event_registrations",
                PortalJsonMappers.encodeEventRegistrations(localEventRegistrations.value)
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
        val isOpenRole = role.isOpenRole || role == EventParticipationRole.PANJEREH_BUILDER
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
            statusKey = if (isOpenRole) EventApplicationStatus.APPROVED.key else EventApplicationStatus.PENDING.key,
            submittedAtText = JalaliCalendar.formatEpochJalaliDate(nowMs).ifBlank { "هم‌اکنون" },
            createdAtEpochMs = nowMs
        )
        localEventRegistrations.value = listOf(clean) + localEventRegistrations.value

        if (session.isAdminSession && !session.isRevoked && !session.mustChangePassword) {
            persistPortalConfigList(
                session,
                "mok_event_registrations",
                PortalJsonMappers.encodeEventRegistrations(localEventRegistrations.value)
            )
        } else if (!isOpenRole && AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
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
            PortalJsonMappers.encodeEventRegistrations(localEventRegistrations.value)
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
        val selfEntry = com.example.data.model.OnlinePresenceUser(
            userId = session.userId,
            displayName = session.displayName.ifBlank { session.username.ifBlank { session.phone } },
            publicUsername = session.resolvedPublicUsername,
            avatarUrl = session.resolvedAvatarUrl,
            role = session.role.backendValue,
            roomId = if (roomId.trim() == SeedData.MANAGEMENT_CHAT_ROOM_ID) SeedData.TEAM_FORUM_ROOM_ID else roomId.trim(),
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

    private fun purgeCachedTeamForumMessages() {
        localChatMessages.value = localChatMessages.value.filterNot {
            it.roomId == SeedData.TEAM_FORUM_ROOM_ID ||
                it.roomId == SeedData.MANAGEMENT_CHAT_ROOM_ID ||
                it.roomId.startsWith("room_space_mgmt_")
        }
        localChatRoomHasMore.value = localChatRoomHasMore.value - SeedData.TEAM_FORUM_ROOM_ID
    }

    fun clearCachedRoomMessages(roomId: String) {
        val clean = roomId.trim()
        if (clean.isBlank()) return
        localChatMessages.value = localChatMessages.value.filterNot { it.roomId == clean }
        localChatRoomHasMore.value = localChatRoomHasMore.value - clean
    }

    fun handleTeamForumAccessRevoked(rawStatus: String = "REVOKED") {
        val status = TeamForumAccessStatus.fromRaw(rawStatus).let {
            if (it == TeamForumAccessStatus.DISABLED) it else TeamForumAccessStatus.REVOKED
        }
        localTeamForumAccessStatus.value = status
        localTeamForumCanManage.value = false
        localTeamForumAuthorizedUserIds.value = emptySet()
        purgeCachedTeamForumMessages()
    }

    fun handleTeamForumAccessUpdated(session: PortalAuthSession, canAccess: Boolean, rawStatus: String) {
        val status = TeamForumAccessStatus.fromRaw(rawStatus).let {
            if (it == TeamForumAccessStatus.NONE && canAccess) TeamForumAccessStatus.GRANTED else it
        }
        localTeamForumAccessStatus.value = status
        if (canAccess) {
            if (session.userId.isNotBlank()) {
                localTeamForumAuthorizedUserIds.value = localTeamForumAuthorizedUserIds.value + session.userId
            }
        } else {
            localTeamForumAuthorizedUserIds.value = if (session.userId.isNotBlank()) {
                localTeamForumAuthorizedUserIds.value - session.userId
            } else {
                emptySet()
            }
            purgeCachedTeamForumMessages()
        }
    }

    suspend fun refreshTeamForumAccess(
        session: PortalAuthSession,
        overrideBaseUrl: String? = null
    ) {
        if (!session.authenticated || session.isRevoked) {
            localTeamForumAuthorizedUserIds.value = emptySet()
            localTeamForumAccessStatus.value = TeamForumAccessStatus.NONE
            localTeamForumCanManage.value = false
            localTeamForumMembers.value = emptyList()
            purgeCachedTeamForumMessages()
            return
        }
        val configured = !overrideBaseUrl.isNullOrBlank() || AdminAuthClient.isConfigured()
        if (configured && session.token.isNotBlank()) {
            AdminAuthClient.fetchTeamForumAccess(session.token, overrideBaseUrl).onSuccess { info ->
                val nextIds = info.authorizedUserIds.toMutableSet()
                if (info.canAccess && session.userId.isNotBlank()) {
                    nextIds.add(session.userId)
                } else if (!info.canAccess && session.userId.isNotBlank()) {
                    nextIds.remove(session.userId)
                }
                localTeamForumAuthorizedUserIds.value = nextIds
                localTeamForumAccessStatus.value = info.accessStatus
                localTeamForumCanManage.value = info.canManage
                localTeamForumMembers.value = info.members
                if (!info.canAccess) {
                    purgeCachedTeamForumMessages()
                }
            }.onFailure { err ->
                val httpErr = err as? com.example.auth.BackendHttpException
                if (httpErr != null && httpErr.statusCode in listOf(401, 403)) {
                    localTeamForumAuthorizedUserIds.value = emptySet()
                    localTeamForumAccessStatus.value = TeamForumAccessStatus.REVOKED
                    localTeamForumCanManage.value = false
                    localTeamForumMembers.value = emptyList()
                    purgeCachedTeamForumMessages()
                }
            }
        }
    }

    suspend fun lookupTeamForumUsers(
        session: PortalAuthSession,
        query: String,
        overrideBaseUrl: String? = null
    ): Result<List<TeamForumUserLookupResult>> = runCatching {
        check(session.canManageTeamForum || localTeamForumCanManage.value) {
            "مدیریت اعضای مجاز تالار هم‌اندیشی و مدیریت MOK منحصراً در اختیار مالک یا مدیران دارای مجوز است."
        }
        val cleanQuery = query.trim()
        require(cleanQuery.length >= 2) {
            "برای جست‌وجو حداقل ۲ کاراکتر وارد کنید."
        }
        val configured = !overrideBaseUrl.isNullOrBlank() || AdminAuthClient.isConfigured()
        check(configured && session.token.isNotBlank()) {
            "اتصال به سرور برای جست‌وجوی حساب‌های واقعی برقرار نیست."
        }
        AdminAuthClient.lookupTeamForumUsers(session.token, cleanQuery, overrideBaseUrl).getOrThrow()
    }

    suspend fun changeTeamForumMemberAccess(
        session: PortalAuthSession,
        userId: String,
        action: String,
        reason: String = "",
        overrideBaseUrl: String? = null
    ): Result<Set<String>> = runCatching {
        check(session.canManageTeamForum || localTeamForumCanManage.value) {
            "مدیریت اعضای مجاز تالار هم‌اندیشی و مدیریت MOK منحصراً در اختیار مالک یا مدیران دارای مجوز است."
        }
        val cleanUserId = userId.trim()
        require(cleanUserId.isNotBlank()) { "شناسه کاربر معتبر نیست." }
        val cleanAction = action.trim().uppercase().let { if (it == "REENABLE") "ENABLE" else it }
        require(cleanAction in setOf("GRANT", "DISABLE", "ENABLE", "REVOKE")) { "عملیات معتبر نیست." }

        val configured = !overrideBaseUrl.isNullOrBlank() || AdminAuthClient.isConfigured()
        if (configured && session.token.isNotBlank()) {
            // Backend is the single source of truth — never silently fake success on failure.
            val remote = AdminAuthClient.changeTeamForumMemberAccess(
                token = session.token,
                userId = cleanUserId,
                action = cleanAction,
                reason = reason,
                overrideBaseUrl = overrideBaseUrl
            ).getOrThrow()
            localTeamForumAuthorizedUserIds.value = remote.authorizedUserIds
            if (remote.members.isNotEmpty() || cleanAction == "REVOKE" || cleanAction == "DISABLE") {
                localTeamForumMembers.value = remote.members
            }
            recordLocalAudit(
                session,
                "${cleanAction}_TEAM_FORUM_ACCESS",
                "team_forum",
                cleanUserId,
                "تغییر وضعیت دسترسی تالار هم‌اندیشی ($cleanAction) برای $cleanUserId"
            )
            remote.authorizedUserIds
        } else {
            val isGrant = cleanAction == "GRANT" || cleanAction == "ENABLE"
            val updatedIds = if (isGrant) {
                localTeamForumAuthorizedUserIds.value + cleanUserId
            } else {
                localTeamForumAuthorizedUserIds.value - cleanUserId
            }
            val now = System.currentTimeMillis()
            val newStatus = when (cleanAction) {
                "DISABLE" -> TeamForumMemberStatus.DISABLED
                "REVOKE" -> TeamForumMemberStatus.REVOKED
                else -> TeamForumMemberStatus.ACTIVE
            }
            val currentList = localTeamForumMembers.value.toMutableList()
            val existingIdx = currentList.indexOfFirst { it.userId == cleanUserId }
            if (existingIdx >= 0) {
                currentList[existingIdx] = currentList[existingIdx].copy(status = newStatus, updatedAtMs = now)
            } else {
                currentList.add(0, TeamForumMemberRecord(userId = cleanUserId, status = newStatus, grantedAtMs = now, updatedAtMs = now))
            }
            localTeamForumMembers.value = currentList
            localTeamForumAuthorizedUserIds.value = updatedIds
            updatedIds
        }
    }

    suspend fun updateTeamForumAccess(
        session: PortalAuthSession,
        userId: String,
        grant: Boolean,
        overrideBaseUrl: String? = null
    ): Result<Set<String>> = changeTeamForumMemberAccess(
        session = session,
        userId = userId,
        action = if (grant) "GRANT" else "REVOKE",
        overrideBaseUrl = overrideBaseUrl
    )

    suspend fun fetchChatMessagesPage(
        session: PortalAuthSession,
        roomId: String,
        limit: Int = 30,
        beforeId: String = ""
    ): Result<AdminAuthClient.ChatMessagesPage> = runCatching {
        check(session.authenticated && !session.isRevoked) { "ابتدا وارد حساب کاربری خود شوید." }
        val cleanRoomId = if (roomId.trim() == SeedData.MANAGEMENT_CHAT_ROOM_ID) {
            SeedData.TEAM_FORUM_ROOM_ID
        } else {
            roomId.trim()
        }
        if (cleanRoomId == SeedData.TEAM_FORUM_ROOM_ID) {
            val checkRes = MokAccessPolicy.canAccessTeamForum(
                session = session,
                authorizedUserIds = localTeamForumAuthorizedUserIds.value,
                serverAccessStatus = localTeamForumAccessStatus.value
            )
            if (checkRes is AccessCheckResult.Denied) error(checkRes.message)
        }
        if (AdminAuthClient.isConfigured() && session.token.isNotBlank()) {
            val remote = AdminAuthClient.fetchChatMessagesPage(
                token = session.token,
                roomId = cleanRoomId,
                limit = limit,
                beforeId = beforeId
            )
            val page = remote.getOrElse { err ->
                val httpErr = err as? com.example.auth.BackendHttpException
                if (cleanRoomId == SeedData.TEAM_FORUM_ROOM_ID && httpErr != null && httpErr.statusCode == 403) {
                    handleTeamForumAccessRevoked("REVOKED")
                }
                throw err
            }
            if (page.messages.isNotEmpty()) {
                val mergedById = linkedMapOf<String, ChatMessage>()
                if (beforeId.isNotBlank()) {
                    page.messages.forEach { mergedById[it.id] = it }
                    localChatMessages.value.forEach { mergedById[it.id] = it }
                } else {
                    localChatMessages.value.forEach { mergedById[it.id] = it }
                    page.messages.forEach { msg ->
                        if (msg.clientMessageId.isNotBlank()) {
                            val staleKeys = mergedById.entries
                                .filter { it.value.clientMessageId == msg.clientMessageId && it.key != msg.id }
                                .map { it.key }
                            staleKeys.forEach { mergedById.remove(it) }
                        }
                        mergedById[msg.id] = msg
                    }
                }
                localChatMessages.value = sortMessagesChronologically(mergedById.values.toList())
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



