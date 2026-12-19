package com.example.ui.viewmodel

import com.example.data.model.CategoryNode
import com.example.data.model.ChatMessage
import com.example.data.model.CommunityRole
import com.example.data.model.GenreClub
import com.example.data.model.InstrumentHouse
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.SectionMembershipItem
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SocialSpaceActivityStatus
import com.example.data.model.SocialSpaceIdUtils
import com.example.data.model.SocialSpaceMediaEntry
import com.example.data.model.SocialSpaceMyMembership
import com.example.data.model.SocialSpaceOverview
import com.example.data.model.SocialSpacePermissions
import com.example.data.model.SocialSpaceUiState
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.UserRole
import com.example.data.model.Venue
import com.example.util.ServerClock

internal object SocialSpaceLocalFallback {

    private val imageExt = Regex("\\.(png|jpe?g|webp|gif)(\\?|#|$)", RegexOption.IGNORE_CASE)
    private val videoExt = Regex("\\.(mp4|webm|mov|m4v|3gp|mkv)(\\?|#|$)", RegexOption.IGNORE_CASE)

    fun build(
        sectionType: String,
        sectionId: String,
        session: PortalAuthSession,
        houses: List<InstrumentHouse>,
        venues: List<Venue>,
        clubs: List<GenreClub>,
        organizations: List<OrganizationItem>,
        categories: List<CategoryNode>,
        sectionMemberships: List<SectionMembershipItem>,
        spaceMemberships: List<SpaceSubscriptionMember>,
        orgMemberships: List<OrganizationMembershipItem>,
        chatMessages: List<ChatMessage>,
        pinnedByRoom: Map<String, String>,
        previousState: SocialSpaceUiState?,
        errorMessage: String = ""
    ): SocialSpaceUiState {
        val type = SocialSpaceIdUtils.normalizeSectionType(sectionType)
        val canonId = SocialSpaceIdUtils.canonicalSectionId(type, sectionId)
        val key = "$type:$canonId"
        val aliases = SocialSpaceIdUtils.aliases(type, sectionId).map { it.lowercase() }.toSet()
        val nowMs = ServerClock.nowMs()

        var name = sectionId
        var subtitle = ""
        var description = ""
        var imageUrl = ""
        var address = ""
        var activities = ""
        var isActive = true

        when (type) {
            "HOUSE" -> houses.firstOrNull { it.id.lowercase() in aliases }?.let {
                name = it.name
                subtitle = it.instrumentName
                description = it.description
                imageUrl = it.imageUrl
                isActive = it.active
            }
            "CLUB" -> {
                val venue = venues.firstOrNull { it.id.lowercase() in aliases }
                val club = clubs.firstOrNull { it.id.lowercase() in aliases }
                name = venue?.name?.ifBlank { club?.name.orEmpty() } ?: club?.name ?: sectionId
                subtitle = venue?.activityType?.ifBlank { club?.genreName.orEmpty() } ?: club?.genreName.orEmpty()
                description = venue?.description?.ifBlank { club?.description.orEmpty() } ?: club?.description.orEmpty()
                imageUrl = venue?.imageUrl?.ifBlank { club?.imageUrl.orEmpty() } ?: club?.imageUrl.orEmpty()
                address = venue?.address.orEmpty()
                activities = venue?.upcomingPrograms.orEmpty()
                isActive = venue?.active ?: club?.active ?: true
            }
            "HALL" -> venues.firstOrNull { it.id.lowercase() in aliases }?.let {
                name = it.name
                subtitle = it.activityType
                description = it.description
                imageUrl = it.imageUrl
                address = it.address
                activities = it.upcomingPrograms
                isActive = it.active
            }
            "ORGANIZATION" -> organizations.firstOrNull { it.id.lowercase() in aliases }?.let {
                name = it.name
                subtitle = it.categoryType
                description = it.description
                imageUrl = it.imageUrl
                address = it.contactInfo
                activities = it.activities
                isActive = it.active
            }
            "COMMUNITY" -> categories.firstOrNull { it.id.lowercase() in aliases }?.let {
                name = it.title
                subtitle = "گروه اجتماعی"
                description = it.description
                imageUrl = it.imageUrl
                isActive = it.active
            }
        }

        val memType = if (type == "COMMUNITY") "ORGANIZATION" else type
        val mySec = if (session.authenticated) {
            sectionMemberships.firstOrNull { sm ->
                sm.sectionType.wireValue == memType &&
                    (sm.sectionId.lowercase() in aliases || SocialSpaceIdUtils.canonicalSectionId(type, sm.sectionId).lowercase() in aliases) &&
                    (sm.userId == session.userId || (session.phone.isNotBlank() && sm.userPhone == session.phone))
            }
        } else null
        val mySpace = if (session.authenticated && (memType == "CLUB" || memType == "HOUSE")) {
            spaceMemberships.firstOrNull { sp ->
                sp.targetType.equals(memType, ignoreCase = true) &&
                    sp.targetId.removePrefix("venue_").lowercase() in aliases &&
                    (sp.userId == session.userId || (session.phone.isNotBlank() && sp.phone == session.phone))
            }
        } else null
        val myOrg = if (session.authenticated && memType == "ORGANIZATION") {
            orgMemberships.firstOrNull { om ->
                om.organizationId.lowercase() in aliases && om.userId == session.userId
            }
        } else null

        val myMembership = when {
            mySec != null -> {
                val eff = mySec.effectiveStatus(nowMs)
                SocialSpaceMyMembership(
                    status = eff.wireValue,
                    recordId = mySec.id,
                    isActive = eff == SectionMembershipStatus.ACTIVE,
                    startAt = mySec.startAt,
                    endAt = mySec.endAt,
                    daysRemaining = mySec.remainingDaysAt(nowMs)
                )
            }
            mySpace != null -> SocialSpaceMyMembership(
                status = if (mySpace.isMembershipActive(nowMs)) "ACTIVE" else mySpace.status.uppercase(),
                recordId = mySpace.id,
                isActive = mySpace.isMembershipActive(nowMs)
            )
            myOrg != null -> SocialSpaceMyMembership(
                status = if (myOrg.status.equals("APPROVED", true) || myOrg.status.equals("ACTIVE", true)) "ACTIVE" else myOrg.status.uppercase(),
                recordId = myOrg.id,
                isActive = myOrg.status.equals("APPROVED", true) || myOrg.status.equals("ACTIVE", true)
            )
            else -> SocialSpaceMyMembership()
        }

        // Align fallback role with backend socialSpaceModule: active OWNER/ADMIN have full control;
        // other active RBAC admins retain member-level reading/posting when offline.
        val isActiveAdmin = session.authenticated && !session.isRevoked && session.isAdminSession
        val isMainAdmin = isActiveAdmin && (session.role == UserRole.OWNER || session.role == UserRole.ADMIN)
        val role = when {
            isMainAdmin -> CommunityRole.MAIN_ADMIN
            myMembership.isActive || isActiveAdmin -> CommunityRole.MEMBER
            else -> CommunityRole.NONE
        }
        val canReadPublic = isMainAdmin || isActiveAdmin || myMembership.isActive || (type == "HALL" && session.authenticated)
        val permissions = SocialSpacePermissions(
            role = role,
            roleLabelFa = role.labelFa,
            canJoinOrRequest = session.authenticated && !myMembership.isActive && !isMainAdmin && !isActiveAdmin,
            canLeave = myMembership.isActive,
            canReadPublicChat = canReadPublic,
            canPostPublicChat = canReadPublic,
            canAccessManagerChat = isMainAdmin,
            canPostManagerChat = isMainAdmin,
            canViewExclusiveContent = isMainAdmin || isActiveAdmin || myMembership.isActive,
            canViewMembersList = true
        )

        val publicRoomId = SocialSpaceIdUtils.publicRoomIdForSpace(type, sectionId)
        val managerRoomId = if (isMainAdmin) SocialSpaceIdUtils.managerRoomIdForSpace(type, sectionId) else ""
        val pinnedPub = pinnedByRoom[publicRoomId]?.takeIf { it.isNotBlank() }?.let { listOf(it) } ?: emptyList()

        val mediaList = mutableListOf<SocialSpaceMediaEntry>()
        val fileList = mutableListOf<SocialSpaceMediaEntry>()
        if (canReadPublic) {
            chatMessages.filter { it.roomId == publicRoomId }.forEach { msg ->
                val url = msg.attachmentUrl.trim()
                if (url.startsWith("http://", true) || url.startsWith("https://", true) || url.startsWith("/")) {
                    val mime = msg.attachmentMime.lowercase()
                    val isImg = mime.startsWith("image/") || imageExt.containsMatchIn(url) || msg.messageType.equals("IMAGE", true)
                    val isVid = mime.startsWith("video/") || videoExt.containsMatchIn(url) || msg.messageType.equals("VIDEO", true)
                    val entry = SocialSpaceMediaEntry(
                        id = "msg_${msg.id}",
                        title = msg.attachmentName.ifBlank { msg.text.take(60).ifBlank { "پیوست گفتگو" } },
                        fileName = msg.attachmentName,
                        url = url,
                        mimeType = msg.attachmentMime,
                        kind = when {
                            isImg -> "IMAGE"
                            isVid -> "VIDEO"
                            else -> "DOCUMENT"
                        },
                        sizeBytes = msg.attachmentSizeBytes,
                        source = "CHAT",
                        sourceMessageId = msg.id,
                        uploaderName = msg.senderName,
                        createdAtEpochMs = msg.createdAtEpochMs
                    )
                    if (isImg || isVid) mediaList.add(entry) else fileList.add(entry)
                }
            }
        }

        val activeCount = sectionMemberships.count { sm ->
            sm.sectionType.wireValue == memType &&
                sm.sectionId.lowercase() in aliases &&
                sm.hasValidAccess(nowMs)
        }
        val preserved = previousState?.takeIf { it.activeSpaceKey == key }
        val status = if (isActive) SocialSpaceActivityStatus.ACTIVE else SocialSpaceActivityStatus.ARCHIVED

        return SocialSpaceUiState(
            activeSpaceKey = key,
            isLoading = false,
            isMutating = false,
            isOfflineFallback = true,
            errorMessage = errorMessage,
            overview = SocialSpaceOverview(
                spaceKey = key,
                sectionType = type,
                sectionId = canonId,
                rawId = sectionId,
                categoryLabelFa = SocialSpaceIdUtils.categoryLabelFa(type),
                name = name,
                subtitle = subtitle,
                description = description,
                logoUrl = imageUrl,
                bannerUrl = imageUrl,
                activityStatus = status,
                activityStatusLabelFa = status.labelFa,
                address = address,
                activitiesSummary = activities,
                memberCount = activeCount.coerceAtLeast(preserved?.overview?.memberCount ?: 0),
                mediaCount = mediaList.size,
                filesCount = fileList.size,
                publicRoomId = publicRoomId,
                managerRoomId = managerRoomId,
                pinnedPublicMessageIds = pinnedPub,
                myMembership = myMembership,
                permissions = permissions,
                isServerSynced = false
            ),
            members = preserved?.members ?: emptyList(),
            announcements = preserved?.announcements ?: emptyList(),
            exclusiveItems = preserved?.exclusiveItems ?: emptyList(),
            mediaItems = mediaList.ifEmpty { preserved?.mediaItems ?: emptyList() },
            fileItems = fileList.ifEmpty { preserved?.fileItems ?: emptyList() }
        )
    }
}
