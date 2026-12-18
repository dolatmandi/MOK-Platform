package com.example.data.repository

import com.example.data.model.AdminAnalyticsReport
import com.example.data.model.AnalyticsMembershipTrendPoint
import com.example.data.model.AnalyticsRegistrationTrendPoint
import com.example.data.model.AppUser
import com.example.data.model.BackendAdminAccount
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.ClubSubscriptionConfig
import com.example.data.model.GenreClub
import com.example.data.model.HierarchicalFilterNode
import com.example.data.model.HouseSubscriptionConfig
import com.example.data.model.InstrumentHouse
import com.example.data.model.MEMBERSHIP_EXPIRING_SOON_WINDOW_MS
import com.example.data.model.MEMBERSHIP_VALIDITY_DAYS
import com.example.data.model.MEMBERSHIP_VALIDITY_MS
import com.example.data.model.ManagedHallBanner
import com.example.data.model.ManagerPerformanceStat
import com.example.data.model.MembershipDetailDossier
import com.example.data.model.MembershipDossierUserSummary
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.SectionMembershipAuditLog
import com.example.data.model.SectionMembershipItem
import com.example.data.model.SectionMembershipStatus
import com.example.data.model.SectionType
import com.example.data.model.SeedData
import com.example.data.model.StructureCategoryStat
import com.example.data.model.UnifiedMembershipKpis
import com.example.data.model.UnifiedMembershipRow
import com.example.data.model.UnifiedMembershipsPage
import com.example.data.model.UnifiedMembershipsQuery
import com.example.data.model.UnifiedStructureDetail
import com.example.data.model.UnifiedStructureItem
import com.example.data.model.Venue
import com.example.util.JalaliCalendar
import com.example.util.ServerClock
import kotlin.math.ceil

/**
 * Local & unified projection engine matching backend `unifiedAdminModule.mjs`:
 * - Canonical deduplication across `club_*` / `venue_club_*` / `org_*`
 * - Dynamic structure catalog (9 houses, 1 public + 6 specialized clubs, dynamic halls, 4 org sectors)
 * - Hierarchical filter tree with parent-includes-children & strict child matching
 * - 30-day validity expiration evaluation, PII phone masking for restricted roles, analytics, and CSV export.
 */
object UnifiedAdminProjectionHelper {

    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun canonicalStructureId(sectionType: SectionType, rawId: String): String {
        val clean = rawId.trim()
        if (clean.isBlank()) return ""
        val lower = clean.lowercase()
            .removePrefix("room_")
            .removePrefix("venue_")
        return when (sectionType) {
            SectionType.CLUB -> when {
                lower == "club_public" || lower == "public" || lower == "عمومی" -> "club_public"
                lower.contains("pop") || lower.contains("پاپ") -> "club_pop"
                lower.contains("rock") || lower.contains("راک") -> "club_rock"
                lower.contains("classical") || lower.contains("classic") || lower.contains("کلاسیک") -> "club_classical"
                lower.contains("traditional") || lower.contains("سنتی") || lower.contains("اصیل") -> "club_traditional"
                lower.contains("folk") || lower.contains("محلی") || lower.contains("فولک") -> "club_folk"
                lower.contains("fusion") || lower.contains("تلفیقی") -> "club_fusion"
                else -> lower
            }
            SectionType.HOUSE -> when {
                lower.contains("violin") || lower.contains("ویولن") -> "house_violin"
                lower.contains("piano") || lower.contains("پیانو") -> "house_piano"
                lower.contains("guitar") || lower.contains("گیتار") -> "house_guitar"
                lower.contains("flute") || lower.contains("فلوت") -> "house_flute"
                lower.contains("vocal") || lower.contains("singer") || lower.contains("آواز") || lower.contains("خوانند") -> "house_vocals"
                lower.contains("santoor") || lower.contains("سنتور") -> "house_santoor"
                lower.contains("tar") || lower.contains("تار") || lower.contains("سه‌تار") -> "house_tar_setar"
                lower.contains("daf") || lower.contains("دف") -> "house_daf"
                lower.contains("percussion") || lower.contains("کوبه") || lower.contains("تنبک") -> "house_percussion"
                else -> lower
            }
            SectionType.ORGANIZATION -> when {
                lower in setOf("org_student", "student", "org_danesh_amuzi") -> "org_student"
                lower in setOf("org_university", "university", "org_daneshjoo") -> "org_university"
                lower in setOf("org_civic", "civic", "org_independent", "org_free") -> "org_civic"
                lower in setOf("org_musicians", "musicians", "musician", "org_navazandegan") -> "org_musicians"
                else -> clean
            }
            SectionType.HALL -> clean.removePrefix("venue_")
        }
    }

    fun resolveClubSubCategory(id: String, title: String = ""): Pair<String, String> {
        val norm = "${id.lowercase()} ${title.lowercase()}"
        if (norm.contains("public") || norm.contains("عمومی")) {
            return "PUBLIC" to "باشگاه عمومی"
        }
        return "SPECIALIZED" to "باشگاه تخصصی"
    }

    fun resolveOrganizationSector(org: OrganizationItem?): Pair<String, String> {
        val combined = "${org?.id.orEmpty()} ${org?.name.orEmpty()} ${org?.shortTitle.orEmpty()} ${org?.categoryType.orEmpty()} ${org?.sectorKey.orEmpty()}".lowercase()
        return when {
            combined.contains("دانش‌آموز") || combined.contains("دانش آموز") || combined.contains("student_school") || combined.contains("student") && !combined.contains("university") ->
                "STUDENT" to "تشکل‌های دانش‌آموزی"
            combined.contains("دانشج") || combined.contains("university") ->
                "UNIVERSITY" to "تشکل‌های دانشجویی"
            combined.contains("نوازند") || combined.contains("موزیسین") || combined.contains("musician") ->
                "MUSICIANS" to "تشکل نوازندگان و موزیسین‌ها"
            else -> "CIVIC" to "تشکل‌های شهروندان آزاد"
        }
    }

    data class CapacityComputed(
        val capacity: Int,
        val remainingCapacity: Int,
        val utilizationPercent: Double,
        val isUnlimited: Boolean,
        val capacityStatus: String
    )

    fun computeCapacityMetrics(capacityCount: Int, activeCount: Int): CapacityComputed {
        val cap = capacityCount.coerceAtLeast(0)
        val act = activeCount.coerceAtLeast(0)
        if (cap == 0) {
            return CapacityComputed(
                capacity = 0,
                remainingCapacity = -1,
                utilizationPercent = 0.0,
                isUnlimited = true,
                capacityStatus = "UNLIMITED"
            )
        }
        val rem = (cap - act).coerceAtLeast(0)
        val util = kotlin.math.min(999.0, kotlin.math.round((act * 1000.0) / cap) / 10.0)
        val status = when {
            act > cap -> "OVER_CAPACITY"
            act == cap -> "FULL"
            util >= 80.0 -> "NEAR_FULL"
            else -> "AVAILABLE"
        }
        return CapacityComputed(
            capacity = cap,
            remainingCapacity = rem,
            utilizationPercent = util,
            isUnlimited = false,
            capacityStatus = status
        )
    }

    fun maskPhoneNumber(phone: String): String {
        val clean = phone.trim()
        if (clean.length < 7) return if (clean.isBlank()) "—" else "***"
        return "${clean.take(4)}***${clean.takeLast(4)}"
    }

    fun canSessionViewPii(session: PortalAuthSession): Boolean {
        if (!session.isAdminSession || session.isRevoked) return false
        return session.role.name in setOf("OWNER", "ADMIN") || session.hasPermission("USERS")
    }

    fun buildDynamicStructureCatalog(
        houses: List<InstrumentHouse> = emptyList(),
        clubs: List<GenreClub> = emptyList(),
        venues: List<Venue> = emptyList(),
        managedHalls: List<ManagedHallBanner> = emptyList(),
        organizations: List<OrganizationItem> = emptyList(),
        houseConfigs: List<HouseSubscriptionConfig> = emptyList(),
        clubConfigs: List<ClubSubscriptionConfig> = emptyList(),
        memberships: List<SectionMembershipItem> = emptyList(),
        admins: List<BackendAdminAccount> = emptyList(),
        nowMs: Long = ServerClock.nowMs()
    ): List<UnifiedStructureItem> {
        val normalizedMembers = memberships.map { m ->
            val eff = m.effectiveStatus(nowMs)
            m.copy(
                sectionId = canonicalStructureId(m.sectionType, m.sectionId),
                status = eff
            )
        }

        fun countsFor(type: SectionType, id: String): List<SectionMembershipItem> =
            normalizedMembers.filter { it.sectionType == type && it.sectionId == id }

        fun managersFor(type: SectionType, id: String, orgId: String = ""): List<String> =
            admins.filter { !it.isRevoked }.mapNotNull { adm ->
                val matchOrg = type == SectionType.ORGANIZATION &&
                    adm.managedOrganizationId.isNotBlank() &&
                    canonicalStructureId(SectionType.ORGANIZATION, adm.managedOrganizationId) == id
                val matchRole = adm.role.uppercase() in setOf("OWNER", "ADMIN")
                when {
                    matchOrg -> "${adm.fullName.ifBlank { adm.username }} (مدیر تشکل)"
                    matchRole && adm.role.uppercase() == "OWNER" -> null
                    else -> null
                }
            }.ifEmpty {
                if (orgId.isNotBlank()) emptyList() else emptyList()
            }

        val result = linkedMapOf<String, UnifiedStructureItem>()

        // 1) Houses (default + CMS houses, deduplicated by canonical ID)
        val housePool = (SeedData.defaultHouses + houses).distinctBy { canonicalStructureId(SectionType.HOUSE, it.id) }
        housePool.forEach { h ->
            val cid = canonicalStructureId(SectionType.HOUSE, h.id)
            val cfg = houseConfigs.firstOrNull { canonicalStructureId(SectionType.HOUSE, it.houseId) == cid }
            val list = countsFor(SectionType.HOUSE, cid)
            val activeList = list.filter { it.status == SectionMembershipStatus.ACTIVE }
            val capM = computeCapacityMetrics(cfg?.capacityCount ?: 40, activeList.size)
            result["HOUSE:$cid"] = UnifiedStructureItem(
                id = cid,
                sectionType = SectionType.HOUSE,
                title = h.name.ifBlank { h.instrumentName },
                subCategoryKey = "INSTRUMENT_HOUSE",
                subCategoryLabel = "خانه تخصصی ${h.instrumentName}".trim(),
                description = h.description,
                infrastructure = h.internalSpaceNote,
                equipment = h.coordinatorInfo,
                facilities = h.coordinatorInfo.split("،", ",").map { it.trim() }.filter { it.isNotBlank() },
                capacity = capM.capacity,
                remainingCapacity = capM.remainingCapacity,
                utilizationPercent = capM.utilizationPercent,
                isUnlimited = capM.isUnlimited,
                capacityStatus = capM.capacityStatus,
                active = h.active,
                membershipEnabled = cfg?.membershipEnabled ?: true,
                statusLabel = if (h.active) "فعال" else "غیرفعال",
                sourceKind = "CORE_HOUSE",
                assignedManagers = managersFor(SectionType.HOUSE, cid),
                activeMembersCount = activeList.size,
                pendingRequestsCount = list.count { it.status.isPendingBucket },
                expiringSoonCount = activeList.count { it.isExpiringSoonAt(nowMs) },
                expiredCount = list.count { it.status == SectionMembershipStatus.EXPIRED },
                rejectedCount = list.count { it.status == SectionMembershipStatus.REJECTED },
                revokedCount = list.count { it.status == SectionMembershipStatus.REVOKED },
                totalMembershipsCount = list.size
            )
        }

        // 2) Clubs & Societies: Club Public + 6 Specialized Genre Clubs + any extra CMS CLUB/SOCIETY venues
        val seedPublicClub = GenreClub(
            id = "club_public",
            name = "باشگاه عمومی موسیقی MOK",
            genreName = "عمومی",
            description = "باشگاه عمومی تعامل، تمرین و برنامه‌های همگانی جامعه موسیقی MOK",
            active = true
        )
        val clubPool = listOf(seedPublicClub) + SeedData.defaultClubs + clubs
        clubPool.forEach { c ->
            val cid = canonicalStructureId(SectionType.CLUB, c.id)
            if (cid.isBlank()) return@forEach
            val existing = result["CLUB:$cid"]
            val cfg = clubConfigs.firstOrNull {
                canonicalStructureId(SectionType.CLUB, it.clubId) == cid
            }
            val (subKey, subLabel) = resolveClubSubCategory(cid, c.name)
            val list = countsFor(SectionType.CLUB, cid)
            val activeList = list.filter { it.status == SectionMembershipStatus.ACTIVE }
            val resolvedCap = cfg?.capacityCount ?: existing?.capacity ?: (if (cid == "club_public") 120 else 40)
            val capM = computeCapacityMetrics(resolvedCap, activeList.size)
            result["CLUB:$cid"] = UnifiedStructureItem(
                id = cid,
                sectionType = SectionType.CLUB,
                title = c.name.ifBlank { existing?.title ?: c.genreName },
                subCategoryKey = subKey,
                subCategoryLabel = subLabel,
                description = c.description.ifBlank { existing?.description.orEmpty() },
                infrastructure = c.internalSpaceNote.ifBlank { existing?.infrastructure.orEmpty() },
                equipment = c.coordinatorInfo.ifBlank { existing?.equipment.orEmpty() },
                capacity = capM.capacity,
                remainingCapacity = capM.remainingCapacity,
                utilizationPercent = capM.utilizationPercent,
                isUnlimited = capM.isUnlimited,
                capacityStatus = capM.capacityStatus,
                active = cfg?.active ?: c.active,
                membershipEnabled = cfg?.active ?: c.active,
                statusLabel = if (cfg?.active ?: c.active) "فعال" else "غیرفعال",
                sourceKind = "CORE_CLUB",
                assignedManagers = managersFor(SectionType.CLUB, cid),
                activeMembersCount = activeList.size,
                pendingRequestsCount = list.count { it.status.isPendingBucket },
                expiringSoonCount = activeList.count { it.isExpiringSoonAt(nowMs) },
                expiredCount = list.count { it.status == SectionMembershipStatus.EXPIRED },
                rejectedCount = list.count { it.status == SectionMembershipStatus.REJECTED },
                revokedCount = list.count { it.status == SectionMembershipStatus.REVOKED },
                totalMembershipsCount = list.size
            )
        }

        // Merge CLUB / SOCIETY venues (deduplicating venue_club_* onto club_*, adding societies if distinct)
        venues.filter { it.venueType.equals("CLUB", true) || it.venueType.equals("SOCIETY", true) }.forEach { v ->
            val cid = canonicalStructureId(SectionType.CLUB, v.id)
            if (cid.isBlank()) return@forEach
            val existing = result["CLUB:$cid"]
            val cfg = clubConfigs.firstOrNull { canonicalStructureId(SectionType.CLUB, it.clubId) == cid }
            val (subKey, subLabel) = resolveClubSubCategory(cid, v.name)
            val list = countsFor(SectionType.CLUB, cid)
            val activeList = list.filter { it.status == SectionMembershipStatus.ACTIVE }
            val vCap = v.capacity.filter { it.isDigit() }.toIntOrNull() ?: 0
            val resolvedCap = cfg?.capacityCount ?: if (vCap > 0) vCap else (existing?.capacity ?: 0)
            val capM = computeCapacityMetrics(resolvedCap, activeList.size)
            val vFacilities = v.styles.split("،", ",").map { it.trim() }.filter { it.isNotBlank() }
            if (existing != null) {
                result["CLUB:$cid"] = existing.copy(
                    address = v.address.ifBlank { existing.address },
                    capacity = capM.capacity,
                    remainingCapacity = capM.remainingCapacity,
                    utilizationPercent = capM.utilizationPercent,
                    isUnlimited = capM.isUnlimited,
                    capacityStatus = capM.capacityStatus,
                    facilities = vFacilities.ifEmpty { existing.facilities }
                )
            } else {
                result["CLUB:$cid"] = UnifiedStructureItem(
                    id = cid,
                    sectionType = SectionType.CLUB,
                    title = v.name,
                    subCategoryKey = subKey,
                    subCategoryLabel = if (v.venueType.equals("SOCIETY", true)) "انجمن / باشگاه تخصصی" else subLabel,
                    address = v.address,
                    description = v.description.ifBlank { v.upcomingPrograms },
                    infrastructure = v.upcomingPrograms,
                    facilities = vFacilities,
                    capacity = capM.capacity,
                    remainingCapacity = capM.remainingCapacity,
                    utilizationPercent = capM.utilizationPercent,
                    isUnlimited = capM.isUnlimited,
                    capacityStatus = capM.capacityStatus,
                    active = v.active,
                    membershipEnabled = cfg?.active ?: v.active,
                    statusLabel = if (v.active) "فعال" else "غیرفعال",
                    sourceKind = "VENUE_CLUB",
                    activeMembersCount = activeList.size,
                    pendingRequestsCount = list.count { it.status.isPendingBucket },
                    expiringSoonCount = activeList.count { it.isExpiringSoonAt(nowMs) },
                    expiredCount = list.count { it.status == SectionMembershipStatus.EXPIRED },
                    rejectedCount = list.count { it.status == SectionMembershipStatus.REJECTED },
                    revokedCount = list.count { it.status == SectionMembershipStatus.REVOKED },
                    totalMembershipsCount = list.size
                )
            }
        }

        // 3) Dynamic Halls from real Venue(HALL) + ManagedHallBanner
        venues.filter { it.venueType.equals("HALL", true) }.forEach { v ->
            val cid = canonicalStructureId(SectionType.HALL, v.id)
            val list = countsFor(SectionType.HALL, cid)
            val activeList = list.filter { it.status == SectionMembershipStatus.ACTIVE }
            val vCap = v.capacity.filter { it.isDigit() }.toIntOrNull() ?: 0
            val capM = computeCapacityMetrics(vCap, activeList.size)
            val vFacilities = v.styles.split("،", ",").map { it.trim() }.filter { it.isNotBlank() }
            result["HALL:$cid"] = UnifiedStructureItem(
                id = cid,
                sectionType = SectionType.HALL,
                title = v.name,
                subCategoryKey = "VENUE_HALL",
                subCategoryLabel = v.activityType.ifBlank { "تالار اجرا" },
                address = v.address,
                description = v.description.ifBlank { v.upcomingPrograms },
                infrastructure = v.upcomingPrograms,
                equipment = v.styles,
                facilities = vFacilities,
                capacity = capM.capacity,
                remainingCapacity = capM.remainingCapacity,
                utilizationPercent = capM.utilizationPercent,
                isUnlimited = capM.isUnlimited,
                capacityStatus = capM.capacityStatus,
                active = v.active,
                membershipEnabled = v.active,
                statusLabel = if (v.active) "فعال" else "غیرفعال",
                sourceKind = "VENUE_HALL",
                activeMembersCount = activeList.size,
                pendingRequestsCount = list.count { it.status.isPendingBucket },
                expiringSoonCount = activeList.count { it.isExpiringSoonAt(nowMs) },
                expiredCount = list.count { it.status == SectionMembershipStatus.EXPIRED },
                rejectedCount = list.count { it.status == SectionMembershipStatus.REJECTED },
                revokedCount = list.count { it.status == SectionMembershipStatus.REVOKED },
                totalMembershipsCount = list.size
            )
        }
        managedHalls.forEach { hb ->
            val cid = canonicalStructureId(SectionType.HALL, hb.id)
            if (cid.isBlank() || result.containsKey("HALL:$cid")) return@forEach
            val list = countsFor(SectionType.HALL, cid)
            val activeList = list.filter { it.status == SectionMembershipStatus.ACTIVE }
            val capM = computeCapacityMetrics(0, activeList.size)
            result["HALL:$cid"] = UnifiedStructureItem(
                id = cid,
                sectionType = SectionType.HALL,
                title = hb.title,
                subCategoryKey = "MANAGED_HALL",
                subCategoryLabel = "تالار / زیرساخت اجرایی",
                address = hb.address,
                description = hb.description,
                infrastructure = hb.description,
                capacity = capM.capacity,
                remainingCapacity = capM.remainingCapacity,
                utilizationPercent = capM.utilizationPercent,
                isUnlimited = capM.isUnlimited,
                capacityStatus = capM.capacityStatus,
                active = hb.active,
                membershipEnabled = hb.active,
                statusLabel = if (hb.active) "آماده بهره‌برداری" else "پیش‌نویس",
                sourceKind = "MANAGED_HALL",
                activeMembersCount = activeList.size,
                pendingRequestsCount = list.count { it.status.isPendingBucket },
                expiringSoonCount = activeList.count { it.isExpiringSoonAt(nowMs) },
                expiredCount = list.count { it.status == SectionMembershipStatus.EXPIRED },
                rejectedCount = list.count { it.status == SectionMembershipStatus.REJECTED },
                revokedCount = list.count { it.status == SectionMembershipStatus.REVOKED },
                totalMembershipsCount = list.size
            )
        }

        // 4) Organizations
        val orgPool = (SeedData.defaultOrganizations + organizations).distinctBy { canonicalStructureId(SectionType.ORGANIZATION, it.id) }
        orgPool.forEach { org ->
            val cid = canonicalStructureId(SectionType.ORGANIZATION, org.id)
            val (secKey, secLabel) = resolveOrganizationSector(org)
            val list = countsFor(SectionType.ORGANIZATION, cid)
            val activeList = list.filter { it.status == SectionMembershipStatus.ACTIVE }
            val capM = computeCapacityMetrics(120, activeList.size)
            result["ORGANIZATION:$cid"] = UnifiedStructureItem(
                id = cid,
                sectionType = SectionType.ORGANIZATION,
                title = org.name.ifBlank { org.shortTitle },
                subCategoryKey = secKey,
                subCategoryLabel = secLabel,
                sectorKey = secKey,
                description = org.description,
                infrastructure = org.services.ifBlank { org.activities },
                capacity = capM.capacity,
                remainingCapacity = capM.remainingCapacity,
                utilizationPercent = capM.utilizationPercent,
                isUnlimited = capM.isUnlimited,
                capacityStatus = capM.capacityStatus,
                active = org.active,
                membershipEnabled = org.active,
                statusLabel = if (org.active) "فعال" else "غیرفعال",
                sourceKind = "ORGANIZATION",
                assignedManagers = managersFor(SectionType.ORGANIZATION, cid, cid),
                activeMembersCount = activeList.size,
                pendingRequestsCount = list.count { it.status.isPendingBucket },
                expiringSoonCount = activeList.count { it.isExpiringSoonAt(nowMs) },
                expiredCount = list.count { it.status == SectionMembershipStatus.EXPIRED },
                rejectedCount = list.count { it.status == SectionMembershipStatus.REJECTED },
                revokedCount = list.count { it.status == SectionMembershipStatus.REVOKED },
                totalMembershipsCount = list.size
            )
        }

        return result.values.toList()
    }

    fun buildHierarchicalFilterTree(
        structures: List<UnifiedStructureItem>,
        memberships: List<SectionMembershipItem>,
        nowMs: Long = ServerClock.nowMs()
    ): List<HierarchicalFilterNode> {
        val normMembers = memberships.map { m ->
            m.copy(
                sectionId = canonicalStructureId(m.sectionType, m.sectionId),
                status = m.effectiveStatus(nowMs)
            )
        }

        fun makeUnitNode(item: UnifiedStructureItem): HierarchicalFilterNode {
            val matched = normMembers.filter { it.sectionType == item.sectionType && it.sectionId == item.id }
            val activeList = matched.filter { it.status == SectionMembershipStatus.ACTIVE }
            return HierarchicalFilterNode(
                key = "${item.sectionType.wireValue}:${item.id}",
                label = item.title,
                nodeType = "UNIT",
                sectionType = item.sectionType,
                subCategoryKey = item.subCategoryKey,
                sectionId = item.id,
                totalCount = matched.size,
                pendingCount = matched.count { it.status.isPendingBucket },
                activeCount = activeList.size,
                expiringSoonCount = activeList.count { it.isExpiringSoonAt(nowMs) }
            )
        }

        fun sumNode(
            key: String,
            label: String,
            nodeType: String,
            sectionType: SectionType?,
            subCategoryKey: String = "",
            children: List<HierarchicalFilterNode>
        ): HierarchicalFilterNode {
            return HierarchicalFilterNode(
                key = key,
                label = label,
                nodeType = nodeType,
                sectionType = sectionType,
                subCategoryKey = subCategoryKey,
                totalCount = children.sumOf { it.totalCount },
                pendingCount = children.sumOf { it.pendingCount },
                activeCount = children.sumOf { it.activeCount },
                expiringSoonCount = children.sumOf { it.expiringSoonCount },
                children = children
            )
        }

        val orgItems = structures.filter { it.sectionType == SectionType.ORGANIZATION }
        val orgSectors = listOf(
            "STUDENT" to "تشکل‌های دانش‌آموزی",
            "UNIVERSITY" to "تشکل‌های دانشجویی",
            "CIVIC" to "تشکل‌های شهروندان آزاد",
            "MUSICIANS" to "تشکل نوازندگان و موزیسین‌ها"
        ).mapNotNull { (secKey, secLabel) ->
            val units = orgItems.filter { it.subCategoryKey == secKey }.map(::makeUnitNode)
            if (units.isEmpty()) null
            else sumNode("ORG_SECTOR:$secKey", secLabel, "SUBGROUP", SectionType.ORGANIZATION, secKey, units)
        }
        val orgRoot = sumNode("TYPE:ORGANIZATION", "تشکل‌ها و انواع آن‌ها", "SECTION_TYPE", SectionType.ORGANIZATION, children = orgSectors)

        val houseUnits = structures.filter { it.sectionType == SectionType.HOUSE }.map(::makeUnitNode)
        val houseRoot = sumNode("TYPE:HOUSE", "خانه‌ها و زیرمجموعه‌های تخصصی", "SECTION_TYPE", SectionType.HOUSE, children = houseUnits)

        val clubItems = structures.filter { it.sectionType == SectionType.CLUB }
        val publicClubs = clubItems.filter { it.subCategoryKey == "PUBLIC" }.map(::makeUnitNode)
        val specClubs = clubItems.filter { it.subCategoryKey != "PUBLIC" }.map(::makeUnitNode)
        val clubGroups = buildList {
            if (publicClubs.isNotEmpty()) {
                add(sumNode("CLUB_SUB:PUBLIC", "باشگاه عمومی", "SUBGROUP", SectionType.CLUB, "PUBLIC", publicClubs))
            }
            if (specClubs.isNotEmpty()) {
                add(sumNode("CLUB_SUB:SPECIALIZED", "باشگاه تخصصی", "SUBGROUP", SectionType.CLUB, "SPECIALIZED", specClubs))
            }
        }
        val clubRoot = sumNode("TYPE:CLUB", "باشگاه‌ها و کلوب‌ها", "SECTION_TYPE", SectionType.CLUB, children = clubGroups)

        val hallUnits = structures.filter { it.sectionType == SectionType.HALL }.map(::makeUnitNode)
        val hallRoot = sumNode("TYPE:HALL", "تالارها", "SECTION_TYPE", SectionType.HALL, children = hallUnits)

        val allChildren = listOf(orgRoot, houseRoot, clubRoot, hallRoot)
        val allRoot = HierarchicalFilterNode(
            key = "ALL",
            label = "همه بخش‌ها",
            nodeType = "ROOT",
            sectionType = null,
            totalCount = normMembers.size,
            pendingCount = normMembers.count { it.status.isPendingBucket },
            activeCount = normMembers.count { it.status == SectionMembershipStatus.ACTIVE },
            expiringSoonCount = normMembers.count { it.status == SectionMembershipStatus.ACTIVE && it.isExpiringSoonAt(nowMs) },
            children = emptyList()
        )

        return listOf(allRoot) + allChildren
    }

    fun matchesHierarchicalFilter(
        row: UnifiedMembershipRow,
        filterKey: String,
        structures: List<UnifiedStructureItem>
    ): Boolean {
        val clean = filterKey.trim().removePrefix("UNIT:")
        if (clean.isBlank() || clean == "ALL") return true
        if (clean.startsWith("TYPE:") || clean.startsWith("SECTION_TYPE:")) {
            val typeStr = clean.removePrefix("TYPE:").removePrefix("SECTION_TYPE:")
            return row.sectionType.wireValue == typeStr
        }
        if (clean.startsWith("SUBGROUP:")) {
            val parts = clean.removePrefix("SUBGROUP:").split(":", limit = 2)
            val targetType = SectionType.fromRaw(parts.getOrNull(0).orEmpty())
            val subKey = parts.getOrNull(1).orEmpty()
            val matchIds = structures
                .filter { it.sectionType == targetType && it.subCategoryKey == subKey }
                .map { it.id }
                .toSet()
            return row.sectionType == targetType &&
                canonicalStructureId(targetType, row.sectionId) in matchIds
        }
        if (clean.startsWith("ORG_SECTOR:")) {
            val sectorKey = clean.removePrefix("ORG_SECTOR:")
            val matchOrgIds = structures
                .filter { it.sectionType == SectionType.ORGANIZATION && it.subCategoryKey == sectorKey }
                .map { it.id }
                .toSet()
            return row.sectionType == SectionType.ORGANIZATION &&
                canonicalStructureId(SectionType.ORGANIZATION, row.sectionId) in matchOrgIds
        }
        if (clean.startsWith("CLUB_SUB:")) {
            val subKey = clean.removePrefix("CLUB_SUB:")
            val matchClubIds = structures
                .filter { it.sectionType == SectionType.CLUB && it.subCategoryKey == subKey }
                .map { it.id }
                .toSet()
            return row.sectionType == SectionType.CLUB &&
                canonicalStructureId(SectionType.CLUB, row.sectionId) in matchClubIds
        }
        if (clean.contains(":")) {
            val (typePart, idPart) = clean.split(":", limit = 2)
            val targetType = SectionType.fromRaw(typePart)
            val targetId = canonicalStructureId(targetType, idPart)
            return row.sectionType == targetType &&
                canonicalStructureId(targetType, row.sectionId) == targetId
        }
        return true
    }

    fun formatElapsedLabel(createdAtIso: String, nowMs: Long = ServerClock.nowMs()): String {
        val ms = JalaliCalendar.parseIsoEpochMs(createdAtIso) ?: return "—"
        val diff = (nowMs - ms).coerceAtLeast(0L)
        val hours = diff / (60L * 60L * 1000L)
        val days = diff / DAY_MS
        return when {
            hours < 1L -> "دقایقی پیش"
            hours < 24L -> "${JalaliCalendar.toPersianDigits(hours.toString())} ساعت پیش"
            days < 30L -> "${JalaliCalendar.toPersianDigits(days.toString())} روز پیش"
            else -> "${JalaliCalendar.toPersianDigits((days / 30L).toString())} ماه پیش"
        }
    }

    fun toUnifiedRows(
        memberships: List<SectionMembershipItem>,
        users: List<AppUser>,
        structures: List<UnifiedStructureItem>,
        session: PortalAuthSession,
        nowMs: Long = ServerClock.nowMs()
    ): List<UnifiedMembershipRow> {
        val showPii = canSessionViewPii(session)
        val userById = users.associateBy { it.userId.ifBlank { it.id } }
        val structByKey = structures.associateBy { "${it.sectionType.wireValue}:${it.id}" }

        return memberships.map { m ->
            val cid = canonicalStructureId(m.sectionType, m.sectionId)
            val struct = structByKey["${m.sectionType.wireValue}:$cid"]
            val user = userById[m.userId]
            val effStatus = m.effectiveStatus(nowMs)
            val daysRem = m.remainingDaysAt(nowMs)
            val expSoon = m.isExpiringSoonAt(nowMs)
            val rawPhone = m.userPhone.ifBlank { user?.phone.orEmpty() }
            val visiblePhone = if (showPii) rawPhone else maskPhoneNumber(rawPhone)
            val subCat = m.structureSubCategory.ifBlank { struct?.subCategoryLabel.orEmpty() }
            UnifiedMembershipRow(
                id = m.id,
                userId = m.userId,
                userName = m.userName.ifBlank { user?.name.orEmpty().ifBlank { m.userId } },
                userPhone = visiblePhone,
                userAvatarUrl = m.userAvatarUrl.ifBlank { user?.avatarUrl.orEmpty() },
                userRole = user?.role ?: "USER",
                sectionType = m.sectionType,
                sectionTypeLabel = m.sectionType.persianLabel,
                sectionId = cid,
                sectionTitle = m.sectionTitle.ifBlank { struct?.title ?: m.sectionId },
                mainCategoryLabel = m.structureCategory.ifBlank { m.sectionType.pluralLabel },
                subCategoryLabel = subCat,
                subUnit = m.subUnit,
                trackKey = m.trackKey,
                status = effStatus,
                rawStatus = m.status.wireValue,
                requestNote = m.requestNote,
                adminNote = m.adminNote,
                rejectionReason = m.rejectionReason,
                cancellationReason = m.cancellationReason,
                createdAt = m.createdAt,
                updatedAt = m.updatedAt,
                reviewedAt = m.reviewedAt,
                reviewedBy = m.reviewedBy,
                approvedAt = m.approvedAt,
                approvedBy = m.approvedBy,
                startAt = m.startAt,
                startAtMs = m.startAtMs,
                endAt = m.endAt,
                endAtMs = m.endAtMs,
                expiredAt = m.expiredAt,
                daysRemaining = daysRem,
                isExpiringSoon = expSoon,
                elapsedTimeLabel = formatElapsedLabel(m.createdAt, nowMs),
                renewalCount = m.renewalCount,
                renewalHistory = m.renewalHistory,
                version = m.version,
                piiMasked = !showPii
            )
        }
    }

    fun queryUnifiedMemberships(
        query: UnifiedMembershipsQuery,
        memberships: List<SectionMembershipItem>,
        users: List<AppUser>,
        structures: List<UnifiedStructureItem>,
        session: PortalAuthSession,
        nowMs: Long = ServerClock.nowMs()
    ): UnifiedMembershipsPage {
        val allRows = toUnifiedRows(memberships, users, structures, session, nowMs)
        val filteredByHierarchy = allRows.filter { matchesHierarchicalFilter(it, query.filterKey, structures) }

        val kpis = UnifiedMembershipKpis(
            total = filteredByHierarchy.size,
            pending = filteredByHierarchy.count { it.status.isPendingBucket },
            pendingOnly = filteredByHierarchy.count { it.status == SectionMembershipStatus.PENDING },
            underReview = filteredByHierarchy.count { it.status == SectionMembershipStatus.UNDER_REVIEW },
            active = filteredByHierarchy.count { it.status == SectionMembershipStatus.ACTIVE },
            expiringSoon = filteredByHierarchy.count { it.status == SectionMembershipStatus.ACTIVE && it.isExpiringSoon },
            expired = filteredByHierarchy.count { it.status == SectionMembershipStatus.EXPIRED },
            rejected = filteredByHierarchy.count { it.status == SectionMembershipStatus.REJECTED },
            revoked = filteredByHierarchy.count { it.status == SectionMembershipStatus.REVOKED },
            suspended = filteredByHierarchy.count { it.status == SectionMembershipStatus.SUSPENDED },
            newToday = filteredByHierarchy.count {
                val ms = JalaliCalendar.parseIsoEpochMs(it.createdAt)
                ms != null && (nowMs - ms) in 0L..DAY_MS
            }
        )

        val qLower = query.searchQuery.trim().lowercase()
        val matched = filteredByHierarchy.filter { row ->
            val statusOk = when (query.statusBucket.uppercase()) {
                "", "ALL" -> true
                "PENDING" -> row.status.isPendingBucket
                "ACTIVE" -> row.status == SectionMembershipStatus.ACTIVE
                "EXPIRING_SOON" -> row.status == SectionMembershipStatus.ACTIVE && row.isExpiringSoon
                "EXPIRED" -> row.status == SectionMembershipStatus.EXPIRED
                "REJECTED" -> row.status == SectionMembershipStatus.REJECTED
                "REVOKED" -> row.status == SectionMembershipStatus.REVOKED
                "REVOKED_EXPIRED" -> row.status == SectionMembershipStatus.REVOKED ||
                    row.status == SectionMembershipStatus.EXPIRED ||
                    row.status == SectionMembershipStatus.SUSPENDED
                "SUSPENDED" -> row.status == SectionMembershipStatus.SUSPENDED
                else -> row.status.wireValue == query.statusBucket.uppercase()
            }
            val searchOk = qLower.isBlank() ||
                row.userName.lowercase().contains(qLower) ||
                row.userPhone.lowercase().contains(qLower) ||
                row.userId.lowercase().contains(qLower) ||
                row.sectionTitle.lowercase().contains(qLower) ||
                row.subCategoryLabel.lowercase().contains(qLower) ||
                row.mainCategoryLabel.lowercase().contains(qLower)
            statusOk && searchOk
        }

        val sorted = when (query.sortBy) {
            "userName" -> if (query.sortDir == "asc") matched.sortedBy { it.userName } else matched.sortedByDescending { it.userName }
            "sectionTitle" -> if (query.sortDir == "asc") matched.sortedBy { it.sectionTitle } else matched.sortedByDescending { it.sectionTitle }
            "status" -> if (query.sortDir == "asc") matched.sortedBy { it.status.persianLabel } else matched.sortedByDescending { it.status.persianLabel }
            "endAt" -> if (query.sortDir == "asc") matched.sortedBy { it.endAtMs } else matched.sortedByDescending { it.endAtMs }
            "daysRemaining" -> if (query.sortDir == "asc") matched.sortedBy { it.daysRemaining } else matched.sortedByDescending { it.daysRemaining }
            else -> if (query.sortDir == "asc") matched.sortedBy { it.createdAt } else matched.sortedByDescending { it.createdAt }
        }

        val safePageSize = query.pageSize.coerceIn(5, 100)
        val total = sorted.size
        val totalPages = maxOf(1, ceil(total.toDouble() / safePageSize.toDouble()).toInt())
        val safePage = query.page.coerceIn(1, totalPages)
        val pageRows = sorted.drop((safePage - 1) * safePageSize).take(safePageSize)

        return UnifiedMembershipsPage(
            rows = pageRows,
            total = total,
            page = safePage,
            pageSize = safePageSize,
            totalPages = totalPages,
            kpis = kpis
        )
    }

    fun buildMembershipDetailDossier(
        membershipId: String,
        memberships: List<SectionMembershipItem>,
        users: List<AppUser>,
        structures: List<UnifiedStructureItem>,
        auditLogs: List<SectionMembershipAuditLog>,
        session: PortalAuthSession,
        nowMs: Long = ServerClock.nowMs()
    ): MembershipDetailDossier {
        val allRows = toUnifiedRows(memberships, users, structures, session, nowMs)
        val target = allRows.firstOrNull { it.id == membershipId }
        val user = target?.let { t -> users.firstOrNull { (it.userId.ifBlank { it.id }) == t.userId } }
        val showPii = canSessionViewPii(session)
        val userSummary = target?.let { t ->
            MembershipDossierUserSummary(
                userId = t.userId,
                fullName = t.userName,
                phone = if (showPii) (user?.phone?.ifBlank { t.userPhone } ?: t.userPhone) else maskPhoneNumber(user?.phone?.ifBlank { t.userPhone } ?: t.userPhone),
                avatarUrl = t.userAvatarUrl,
                role = user?.role ?: t.userRole,
                accountStatus = if (user?.isRevoked == true) "SUSPENDED" else "ACTIVE",
                registrationDate = user?.createdAt?.let { JalaliCalendar.formatTimestamp(it) }.orEmpty()
            )
        }
        val priors = target?.let { t ->
            allRows.filter { it.userId == t.userId && it.id != t.id }
        }.orEmpty()
        val logs = auditLogs.filter { it.membershipId == membershipId }
        val struct = target?.let { t ->
            structures.firstOrNull { it.sectionType == t.sectionType && it.id == t.sectionId }
        }
        return MembershipDetailDossier(
            membership = target,
            userProfile = userSummary,
            priorMemberships = priors,
            auditLogs = logs,
            structure = struct
        )
    }

    fun buildStructureDetail(
        sectionType: SectionType,
        sectionId: String,
        structures: List<UnifiedStructureItem>,
        memberships: List<SectionMembershipItem>,
        users: List<AppUser>,
        auditLogs: List<SectionMembershipAuditLog>,
        execRequests: List<ClubExecutiveRequest>,
        session: PortalAuthSession,
        nowMs: Long = ServerClock.nowMs()
    ): UnifiedStructureDetail? {
        val cid = canonicalStructureId(sectionType, sectionId)
        val struct = structures.firstOrNull { it.sectionType == sectionType && it.id == cid } ?: return null
        val rows = toUnifiedRows(memberships, users, structures, session, nowMs)
            .filter { it.sectionType == sectionType && it.sectionId == cid }
        return UnifiedStructureDetail(
            structure = struct,
            activeMembers = rows.filter { it.status == SectionMembershipStatus.ACTIVE },
            pendingRequests = rows.filter { it.status.isPendingBucket },
            expiredOrRevokedMembers = rows.filter {
                it.status == SectionMembershipStatus.EXPIRED ||
                    it.status == SectionMembershipStatus.REVOKED ||
                    it.status == SectionMembershipStatus.REJECTED ||
                    it.status == SectionMembershipStatus.SUSPENDED
            },
            auditLogs = auditLogs.filter {
                it.sectionType == sectionType && canonicalStructureId(sectionType, it.sectionId) == cid
            },
            recentActivities = execRequests.filter {
                sectionType == SectionType.CLUB && canonicalStructureId(SectionType.CLUB, it.clubId) == cid
            }
        )
    }

    fun buildAnalyticsReport(
        users: List<AppUser>,
        structures: List<UnifiedStructureItem>,
        memberships: List<SectionMembershipItem>,
        auditLogs: List<SectionMembershipAuditLog>,
        session: PortalAuthSession,
        admins: List<BackendAdminAccount> = emptyList(),
        nowMs: Long = ServerClock.nowMs()
    ): AdminAnalyticsReport {
        val rows = toUnifiedRows(memberships, users, structures, session, nowMs)
        val activeList = rows.filter { it.status == SectionMembershipStatus.ACTIVE }
        val rejected = rows.count { it.status == SectionMembershipStatus.REJECTED }
        val reviewedTotal = activeList.size + rejected + rows.count { it.status == SectionMembershipStatus.REVOKED }
        val approvalRate = if (reviewedTotal > 0) ((activeList.size * 100.0) / reviewedTotal).toInt() else 0

        val categoryStats = SectionType.entries.map { sec ->
            val secStructs = structures.filter { it.sectionType == sec }
            val secRows = rows.filter { it.sectionType == sec }
            StructureCategoryStat(
                categoryKey = sec.wireValue,
                categoryLabel = sec.pluralLabel,
                structuresCount = secStructs.size,
                totalCapacity = secStructs.filter { !it.isUnlimited }.sumOf { it.capacity },
                activeMembers = secRows.count { it.status == SectionMembershipStatus.ACTIVE },
                pendingRequests = secRows.count { it.status.isPendingBucket },
                expiringSoon = secRows.count { it.status == SectionMembershipStatus.ACTIVE && it.isExpiringSoon },
                expiredMembers = secRows.count { it.status == SectionMembershipStatus.EXPIRED },
                rejectedCount = secRows.count { it.status == SectionMembershipStatus.REJECTED },
                revokedCount = secRows.count { it.status == SectionMembershipStatus.REVOKED }
            )
        }

        val managerStats = auditLogs
            .filter { it.actorUsername.isNotBlank() }
            .groupBy { it.actorUsername }
            .map { (uname, logs) ->
                val sortedLogs = logs.sortedByDescending { it.createdAt }
                ManagerPerformanceStat(
                    username = uname,
                    role = sortedLogs.firstOrNull()?.actorRole.orEmpty(),
                    approvedCount = logs.count { it.action in setOf("APPROVE", "BULK_APPROVE") },
                    rejectedCount = logs.count { it.action in setOf("REJECT", "BULK_REJECT") },
                    revokedCount = logs.count { it.action in setOf("REVOKE", "BULK_REVOKE") },
                    renewedCount = logs.count { it.action in setOf("RENEW", "BULK_RENEW") },
                    totalActions = logs.size,
                    lastActionAt = sortedLogs.firstOrNull()?.createdAt.orEmpty()
                )
            }
            .sortedByDescending { it.totalActions }

        val activeUserIds = activeList.map { it.userId }.toSet()
        val ordinaryUsersCount = users.count { u ->
            val uid = u.userId.ifBlank { u.id }
            val roleUp = u.role.uppercase()
            val isAdm = roleUp in setOf("OWNER", "ADMIN", "ORG MANAGER", "CONTENT MANAGER")
            !isAdm && uid !in activeUserIds
        }

        val finiteStructs = structures.filter { !it.isUnlimited && it.capacity > 0 }
        val totalCapAll = finiteStructs.sumOf { it.capacity }
        val totalOccupied = finiteStructs.sumOf { it.activeMembersCount }
        val overallUtil = if (totalCapAll > 0) kotlin.math.round((totalOccupied * 1000.0) / totalCapAll) / 10.0 else 0.0

        val regDateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        val regTrend = users
            .mapNotNull { u -> u.createdAt?.toDate()?.let { d -> regDateFormat.format(d) } }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedBy { it.key }
            .takeLast(14)
            .map { AnalyticsRegistrationTrendPoint(date = it.key, count = it.value) }

        val memTrend = rows
            .mapNotNull { r -> r.createdAt.take(10).takeIf { it.length == 10 }?.let { it to r } }
            .groupBy({ it.first }, { it.second })
            .entries
            .sortedBy { it.key }
            .takeLast(14)
            .map { (date, list) ->
                AnalyticsMembershipTrendPoint(
                    date = date,
                    total = list.size,
                    active = list.count { it.status == SectionMembershipStatus.ACTIVE },
                    pending = list.count { it.status.isPendingBucket },
                    expired = list.count { it.status == SectionMembershipStatus.EXPIRED }
                )
            }

        return AdminAnalyticsReport(
            totalUsers = users.size,
            totalUnifiedAccounts = users.size + admins.count { a -> users.none { it.phone.isNotBlank() && it.phone == a.phone } },
            totalAdmins = admins.size,
            activeAdminsCount = admins.count { !it.isRevoked },
            ordinaryUsersCount = ordinaryUsersCount,
            activeUserAccounts = users.count { !it.isRevoked },
            suspendedUserAccounts = users.count { it.isRevoked },
            totalMemberships = rows.size,
            pendingMemberships = rows.count { it.status.isPendingBucket },
            activeMemberships = activeList.size,
            expiringSoonMemberships = activeList.count { it.isExpiringSoon },
            expiredMemberships = rows.count { it.status == SectionMembershipStatus.EXPIRED },
            rejectedMemberships = rejected,
            revokedMemberships = rows.count { it.status == SectionMembershipStatus.REVOKED },
            renewalTotalCount = rows.sumOf { it.renewalCount },
            totalStructures = structures.size,
            housesCount = structures.count { it.sectionType == SectionType.HOUSE },
            clubsCount = structures.count { it.sectionType == SectionType.CLUB },
            hallsCount = structures.count { it.sectionType == SectionType.HALL },
            organizationsCount = structures.count { it.sectionType == SectionType.ORGANIZATION },
            totalCapacityAllStructures = totalCapAll,
            totalOccupiedSlots = totalOccupied,
            overallUtilizationPercent = overallUtil,
            approvalRatePercent = approvalRate,
            categoryStats = categoryStats,
            managerPerformance = managerStats,
            registrationTrend = regTrend,
            membershipTrend = memTrend,
            expiringSoonMembers = activeList.filter { it.isExpiringSoon }.sortedBy { it.daysRemaining },
            topStructuresByOccupancy = structures.sortedByDescending { it.activeMembersCount + it.pendingRequestsCount }.take(8)
        )
    }

    fun buildMembershipsCsv(rows: List<UnifiedMembershipRow>): String {
        fun esc(raw: String): String {
            val trimmed = raw.trim()
            val safe = if (trimmed.isNotEmpty() && trimmed.first() in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
                "'$trimmed"
            } else {
                trimmed
            }
            val quoted = safe.replace("\"", "\"\"")
            return "\"$quoted\""
        }
        val headers = listOf(
            "ردیف",
            "شناسه عضویت",
            "نام و نام خانوادگی",
            "شماره تماس",
            "بخش / ساختار",
            "دسته اصلی",
            "زیرمجموعه",
            "وضعیت",
            "شروع اعتبار",
            "پایان اعتبار",
            "روزهای باقیمانده",
            "تعداد تمدید",
            "تاریخ ثبت",
            "بررسی‌کننده",
            "یادداشت / دلیل"
        )
        val lines = buildList {
            add(headers.joinToString(",") { esc(it) })
            rows.forEachIndexed { idx, row ->
                val cols = listOf(
                    (idx + 1).toString(),
                    row.id,
                    row.userName,
                    row.userPhone,
                    row.sectionTitle,
                    row.mainCategoryLabel,
                    row.subCategoryLabel.ifBlank { row.subUnit },
                    row.status.persianLabel,
                    row.startAt.ifBlank { "—" },
                    row.endAt.ifBlank { "—" },
                    row.daysRemaining.toString(),
                    row.renewalCount.toString(),
                    row.createdAt,
                    row.approvedBy.ifBlank { row.reviewedBy },
                    row.cancellationReason.ifBlank { row.rejectionReason.ifBlank { row.adminNote } }
                )
                add(cols.joinToString(",") { esc(it) })
            }
        }
        return "\uFEFF" + lines.joinToString("\r\n")
    }

    /** Computes renewal timestamps: active preserves remaining days, expired starts fresh 30d window. */
    fun computeRenewalDates(
        item: SectionMembershipItem,
        durationDays: Int = MEMBERSHIP_VALIDITY_DAYS,
        nowMs: Long = ServerClock.nowMs()
    ): Triple<Long, Long, Int> {
        val durMs = durationDays.coerceIn(1, 365).toLong() * DAY_MS
        val eff = item.effectiveStatus(nowMs)
        return if (eff == SectionMembershipStatus.ACTIVE && item.endAtMs > nowMs) {
            val preservedDays = ceil((item.endAtMs - nowMs).toDouble() / DAY_MS.toDouble()).toInt().coerceAtLeast(1)
            val newStart = if (item.startAtMs > 0L) item.startAtMs else nowMs
            val newEnd = item.endAtMs + durMs
            Triple(newStart, newEnd, preservedDays)
        } else {
            Triple(nowMs, nowMs + durMs, 0)
        }
    }

    /** Formats ISO epoch ms as readable ISO UTC timestamp. */
    fun toIsoUtc(epochMs: Long): String {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        return sdf.format(java.util.Date(epochMs))
    }

    val MEMBERSHIP_DURATION_DAYS_CONST: Int get() = MEMBERSHIP_VALIDITY_DAYS
    val MEMBERSHIP_DURATION_MS_CONST: Long get() = MEMBERSHIP_VALIDITY_MS
    val EXPIRING_SOON_MS_CONST: Long get() = MEMBERSHIP_EXPIRING_SOON_WINDOW_MS
}
