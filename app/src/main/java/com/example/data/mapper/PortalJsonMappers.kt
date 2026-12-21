package com.example.data.mapper

import com.example.data.model.AdminAuditLog
import com.example.data.model.AppNotification
import com.example.data.model.Artist
import com.example.data.model.BargRizanArchiveVideo
import com.example.data.model.BargRizanMonthlyEntry
import com.example.data.model.BtmoShowcaseConfig
import com.example.data.model.Campaign
import com.example.data.model.CampaignRequirementsCodec
import com.example.data.model.CategoryNode
import com.example.data.model.ChairMetaConfig
import com.example.data.model.ChairRegistration
import com.example.data.model.ChairSpeaker
import com.example.data.model.ChatAppearancePreferences
import com.example.data.model.ChatAttachmentItem
import com.example.data.model.ChatBackgroundPresets
import com.example.data.model.ChatLinkPreview
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThemeMode
import com.example.data.model.ChatUploadConfig
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.ClubPublicProgram
import com.example.data.model.ClubSubscriptionConfig
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.CountdownScope
import com.example.data.model.DebateParticipantRecord
import com.example.data.model.DebateTopicConfig
import com.example.data.model.ElevatorFloor
import com.example.data.model.EventApplicationStatus
import com.example.data.model.EventBannerConfig
import com.example.data.model.EventCalendarEntry
import com.example.data.model.EventCategory
import com.example.data.model.EventCountdownTimer
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.EventRegistrationApplication
import com.example.data.model.ExternalLink
import com.example.data.model.FreeThinkingChair
import com.example.data.model.GenreClub
import com.example.data.model.HomeEventsDisplayConfig
import com.example.data.model.HouseSubscriptionConfig
import com.example.data.model.InstrumentHouse
import com.example.data.model.InternalBanner
import com.example.data.model.ManagedHallBanner
import com.example.data.model.MediaItem
import com.example.data.model.MusicClinicProblemAxis
import com.example.data.model.MusicEvent
import com.example.data.model.NewsCategory
import com.example.data.model.NewsComment
import com.example.data.model.NewsPost
import com.example.data.model.NotableMember
import com.example.data.model.NotableMemberSector
import com.example.data.model.OrganizationItem
import com.example.data.model.OunBaManAdminReply
import com.example.data.model.OunBaManBranchConfig
import com.example.data.model.OunBaManCampaignStatus
import com.example.data.model.OunBaManConfig
import com.example.data.model.OunBaManNeedItem
import com.example.data.model.OunBaManNeedStatus
import com.example.data.model.OunBaManViewpoint
import com.example.data.model.PositionConfig
import com.example.data.model.ProductItem
import com.example.data.model.RegistrationFormConfig
import com.example.data.model.RegistrationFormField
import com.example.data.model.RequestStatusHistoryEntry
import com.example.data.model.SocialLinkItem
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.Store
import com.example.data.model.SuggestionCategory
import com.example.data.model.SuggestionItem
import com.example.data.model.SuggestionStatus
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.data.model.TicketStatusHistoryEntry
import com.example.data.model.TimerDisplayPlacement
import com.example.data.model.UserRequest
import com.example.data.model.Venue
import com.example.data.model.Workshop
import com.example.data.model.distinctByNormalizedId
import com.example.data.model.normalizeOunBaManHeroTitle
import org.json.JSONArray
import org.json.JSONObject

/**
 * Unified JSON mappers & encoders for MOK portal config bundles, sync collections,
 * support tickets/messages, notifications, requests, and offline cache snapshots.
 */
object PortalJsonMappers {

    private fun JSONObject.str(vararg keys: String, default: String = ""): String {
        for (k in keys) {
            if (has(k) && !isNull(k)) {
                val v = opt(k)
                if (v != null && v != JSONObject.NULL) {
                    val s = v.toString()
                    if (!s.equals("null", ignoreCase = true)) return s
                }
            }
        }
        return default
    }

    private fun JSONObject.strNonBlank(vararg keys: String, default: String = ""): String {
        for (k in keys) {
            val s = str(k, default = "")
            if (s.isNotBlank()) return s
        }
        return default
    }

    private fun JSONObject.bool(vararg keys: String, default: Boolean = false): Boolean {
        for (k in keys) {
            if (has(k) && !isNull(k)) {
                return when (val v = opt(k)) {
                    is Boolean -> v
                    is Number -> v.toInt() != 0
                    is String -> v.trim().equals("true", ignoreCase = true) || v.trim() == "1"
                    else -> default
                }
            }
        }
        return default
    }

    private fun JSONObject.intVal(vararg keys: String, default: Int = 0): Int {
        for (k in keys) {
            if (has(k) && !isNull(k)) {
                return when (val v = opt(k)) {
                    is Number -> v.toInt()
                    is String -> v.trim().toIntOrNull() ?: default
                    else -> default
                }
            }
        }
        return default
    }

    private fun JSONObject.longVal(vararg keys: String, default: Long = 0L): Long {
        for (k in keys) {
            if (has(k) && !isNull(k)) {
                return when (val v = opt(k)) {
                    is Number -> v.toLong()
                    is String -> v.trim().toLongOrNull() ?: default
                    else -> default
                }
            }
        }
        return default
    }

    private fun JSONObject.strList(vararg keys: String): List<String> {
        for (k in keys) {
            if (!has(k) || isNull(k)) continue
            val arr = optJSONArray(k)
            if (arr != null) {
                return buildList {
                    for (i in 0 until arr.length()) {
                        val item = arr.optString(i, "").trim()
                        if (item.isNotBlank() && !item.equals("null", ignoreCase = true)) add(item)
                    }
                }
            }
            val raw = str(k).trim()
            if (raw.isNotBlank()) {
                return raw.split(",").map { it.trim() }.filter { it.isNotBlank() }
            }
        }
        return emptyList()
    }

    private fun extractItemsArray(obj: JSONObject?, vararg keys: String): JSONArray {
        if (obj == null) return JSONArray()
        for (k in keys) {
            obj.optJSONArray(k)?.let { return it }
        }
        return obj.optJSONArray("items") ?: JSONArray()
    }

    private inline fun <T> mapArray(arr: JSONArray, mapper: (JSONObject) -> T?): List<T> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            mapper(obj)?.let(::add)
        }
    }

    // --- CATALOG & COMMUNITY TABLE MAPPERS ---

    fun mapCategories(arr: JSONArray): List<CategoryNode> = mapArray(arr) { o ->
        CategoryNode(
            id = o.str("id").trim(),
            parentId = o.str("parentId", "parent_id").trim(),
            sectionType = o.strNonBlank("sectionType", "section_type", default = "CUSTOM"),
            title = o.str("title"),
            slug = o.str("slug"),
            description = o.str("description"),
            imageUrl = o.str("imageUrl", "image_url"),
            sortOrder = o.longVal("sortOrder", "sort_order", default = 0L),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapPages(arr: JSONArray): List<CmsPage> = mapArray(arr) { o ->
        CmsPage(
            id = o.str("id").trim(),
            categoryId = o.str("categoryId", "category_id").trim(),
            title = o.str("title"),
            content = o.str("content"),
            coverImage = o.str("coverImage", "cover_image"),
            status = o.strNonBlank("status", default = "PUBLISHED"),
            sortOrder = o.longVal("sortOrder", "sort_order", default = 0L)
        )
    }.distinctByNormalizedId { it.id }

    fun mapMediaItems(arr: JSONArray): List<MediaItem> = mapArray(arr) { o ->
        MediaItem(
            id = o.str("id").trim(),
            title = o.str("title"),
            description = o.str("description"),
            mediaType = o.strNonBlank("mediaType", "media_type", default = "APARAT"),
            sourceUrl = o.str("sourceUrl", "source_url"),
            embedUrl = o.str("embedUrl", "embed_url"),
            thumbnailUrl = o.str("thumbnailUrl", "thumbnail_url"),
            duration = o.str("duration"),
            categoryId = o.str("categoryId", "category_id"),
            sourceSection = o.str("sourceSection", "source_section"),
            instrumentTag = o.str("instrumentTag", "instrument_tag"),
            genreTag = o.str("genreTag", "genre_tag"),
            viewCount = o.longVal("viewCount", "view_count", default = 0L),
            likesCount = o.intVal("likesCount", "likes_count", default = 0),
            commentsCount = o.intVal("commentsCount", "comments_count", default = 0),
            likedByMe = o.bool("likedByMe", "liked_by_me", default = false),
            publishedAtMs = run {
                val explicit = o.longVal("publishedAtMs", "published_at_ms", default = 0L)
                    .takeIf { it > 0L }
                    ?: o.longVal("createdAtMs", "created_at_ms", default = 0L)
                if (explicit > 0L) {
                    explicit
                } else {
                    val iso = o.str("createdAt", "created_at", "publishedAt", "published_at")
                    val parsed = com.example.data.model.BargRizanVideoSorter.parseIsoEpochMs(iso)
                    if (parsed > 0L) parsed else com.example.data.model.BargRizanVideoSorter.extractEpochFromId(o.str("id").trim())
                }
            },
            approved = o.bool("approved", default = true),
            featured = o.bool("featured", default = false),
            active = o.bool("active", default = true),
            sortOrder = o.longVal("sortOrder", "sort_order", default = 0L)
        )
    }.distinctByNormalizedId { it.id }

    fun mapExternalLinks(arr: JSONArray): List<ExternalLink> = mapArray(arr) { o ->
        ExternalLink(
            id = o.str("id").trim(),
            title = o.str("title"),
            url = o.str("url"),
            linkType = o.strNonBlank("linkType", "link_type", default = "WEBSITE"),
            description = o.str("description"),
            categoryId = o.str("categoryId", "category_id"),
            imageUrl = o.str("imageUrl", "image_url"),
            openMode = o.strNonBlank("openMode", "open_mode", default = "IN_APP"),
            publishDate = o.str("publishDate", "publish_date"),
            expiresAt = o.str("expiresAt", "expires_at"),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapEvents(arr: JSONArray): List<MusicEvent> = mapArray(arr) { o ->
        val rawStatus = o.str("status")
        val resolvedStatus = if (rawStatus.isNotBlank()) rawStatus else EventLifecycleStatus.PUBLISHED.key
        MusicEvent(
            id = o.str("id").trim(),
            title = o.str("title"),
            description = o.str("description"),
            location = o.str("location"),
            dateText = o.str("dateText", "date_text"),
            timeText = o.str("timeText", "time_text"),
            artistsSummary = o.str("artistsSummary", "artists_summary"),
            imageUrl = o.str("imageUrl", "image_url"),
            registrationLink = o.str("registrationLink", "registration_link"),
            videoLink = o.str("videoLink", "video_link"),
            participantFormHint = o.str("participantFormHint", "participant_form_hint"),
            spectatorFormHint = o.str("spectatorFormHint", "spectator_form_hint"),
            status = resolvedStatus,
            subtitle = o.str("subtitle"),
            shortDescription = o.str("shortDescription", "short_description"),
            categoryId = o.strNonBlank("categoryId", "category_id", default = "cat_music_nights"),
            organizer = o.str("organizer"),
            organizationId = o.str("organizationId", "organization_id"),
            startEpochMs = o.longVal("startEpochMs", "start_epoch_ms", default = 0L),
            endEpochMs = o.longVal("endEpochMs", "end_epoch_ms", default = 0L),
            publishAtEpochMs = o.longVal("publishAtEpochMs", "publish_at_epoch_ms", default = 0L),
            timezoneId = o.strNonBlank("timezoneId", "timezone_id", default = "Asia/Tehran"),
            city = o.strNonBlank("city", default = "کرمانشاه"),
            fullAddress = o.str("fullAddress", "full_address"),
            venueNotes = o.str("venueNotes", "venue_notes"),
            mapUrl = o.str("mapUrl", "map_url"),
            organizerPhone = o.str("organizerPhone", "organizer_phone"),
            supportPhone = o.str("supportPhone", "support_phone"),
            ticketUrl = o.str("ticketUrl", "ticket_url"),
            websiteUrl = o.str("websiteUrl", "website_url"),
            capacityText = o.str("capacityText", "capacity_text"),
            attendanceConditions = o.str("attendanceConditions", "attendance_conditions"),
            registrationEnabled = o.bool("registrationEnabled", "registration_enabled", default = true),
            galleryImages = o.strList("galleryImages", "gallery_images"),
            priorityOrder = o.longVal("priorityOrder", "priority_order", default = 0L),
            featuredOnHome = o.bool("featuredOnHome", "featured_on_home", default = false),
            createdBy = o.str("createdBy", "created_by"),
            updatedBy = o.str("updatedBy", "updated_by"),
            sectionType = o.str("sectionType", "section_type"),
            sectionId = o.str("sectionId", "section_id"),
            spaceKey = o.str("spaceKey", "space_key"),
            maxCapacity = o.intVal("maxCapacity", "max_capacity", default = 0),
            registrationDeadlineEpochMs = o.longVal("registrationDeadlineEpochMs", "registration_deadline_epoch_ms", default = 0L),
            membersOnly = o.bool("membersOnly", "members_only", default = false),
            cancellationReason = o.str("cancellationReason", "cancellation_reason"),
            linkedTimerId = o.str("linkedTimerId", "linked_timer_id")
        )
    }.distinctByNormalizedId { it.id }

    fun mapEventCategories(arr: JSONArray): List<EventCategory> = mapArray(arr) { o ->
        EventCategory(
            id = o.str("id").trim(),
            title = o.str("title"),
            slug = o.str("slug"),
            description = o.str("description"),
            iconKey = o.strNonBlank("iconKey", "icon_key", default = "music_note"),
            sortOrder = o.longVal("sortOrder", "sort_order", default = 0L),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapWorkshops(arr: JSONArray): List<Workshop> = mapArray(arr) { o ->
        val rawCat = o.str("workshopCategory", "categoryType", "workshop_category").trim().uppercase()
        val resolvedFree = when (rawCat) {
            "PUBLIC", "FREE", "عمومی", "رایگان" -> true
            "EXCLUSIVE", "PAID", "PRIVATE", "اختصاصی", "غیررایگان", "غیر رایگان", "غیر\u200Cرایگان" -> false
            else -> o.bool("free", default = true)
        }
        Workshop(
            id = o.str("id").trim(),
            title = o.str("title"),
            instructor = o.str("instructor"),
            free = resolvedFree,
            priceText = o.str("priceText", "price_text"),
            dateText = o.str("dateText", "date_text"),
            timeText = o.str("timeText", "time_text"),
            location = o.str("location"),
            conditions = o.str("conditions"),
            description = o.str("description"),
            imageUrl = o.str("imageUrl", "image_url"),
            registrationLink = o.str("registrationLink", "registration_link"),
            linkedEventId = o.str("linkedEventId", "linked_event_id"),
            capacity = o.str("capacity"),
            categoryKey = o.strNonBlank("categoryKey", "category_key", default = "general"),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapArtists(arr: JSONArray): List<Artist> = mapArray(arr) { o ->
        Artist(
            id = o.str("id").trim(),
            categoryId = o.str("categoryId", "category_id"),
            name = o.str("name"),
            instrument = o.str("instrument"),
            biography = o.str("biography"),
            resume = o.str("resume"),
            imageUrl = o.str("imageUrl", "image_url"),
            aparatLink = o.str("aparatLink", "aparat_link"),
            socialLinks = o.str("socialLinks", "social_links"),
            contactInfo = o.str("contactInfo", "contact_info"),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapVenues(arr: JSONArray): List<Venue> = mapArray(arr) { o ->
        Venue(
            id = o.str("id").trim(),
            venueType = o.strNonBlank("venueType", "venue_type", default = "HALL"),
            genreKey = o.strNonBlank("genreKey", "genre_key", default = "intro"),
            name = o.str("name"),
            activityType = o.str("activityType", "activity_type"),
            address = o.str("address"),
            phone = o.str("phone"),
            capacity = o.str("capacity"),
            styles = o.str("styles"),
            upcomingPrograms = o.str("upcomingPrograms", "upcoming_programs"),
            description = o.str("description"),
            imageUrl = o.str("imageUrl", "image_url"),
            registrationLink = o.str("registrationLink", "registration_link"),
            reservationLink = o.str("reservationLink", "reservation_link"),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapCampaigns(arr: JSONArray): List<Campaign> = mapArray(arr) { o ->
        val rawConditions = o.str("conditions")
        val (cleanCond, decodedReqs, decodedVenues) = CampaignRequirementsCodec.decodeFromConditions(rawConditions)
        val explicitReqs = o.optJSONArray("requirements")?.let { reqArr ->
            mapArray(reqArr) { r ->
                val inst = r.str("instrument").trim()
                if (inst.isBlank()) null
                else com.example.data.model.CampaignRequirement(
                    id = r.strNonBlank("id", default = "req_${inst.hashCode()}"),
                    instrument = inst,
                    count = r.intVal("count", default = 1).coerceAtLeast(1),
                    parts = r.strList("parts")
                )
            }
        } ?: emptyList()
        val explicitVenues = o.strList("linkedVenueNames", "linked_venue_names")
        Campaign(
            id = o.str("id").trim(),
            title = o.str("title"),
            colorCategory = o.strNonBlank("colorCategory", "color_category", default = "RED"),
            ounBaMan = o.bool("ounBaMan", "oun_ba_man", default = false),
            summary = o.str("summary"),
            description = o.str("description"),
            goals = o.str("goals"),
            conditions = cleanCond,
            imageUrl = o.str("imageUrl", "image_url"),
            startDate = o.str("startDate", "start_date"),
            endDate = o.str("endDate", "end_date"),
            registrationLink = o.str("registrationLink", "registration_link"),
            participationLink = o.str("participationLink", "participation_link"),
            contactInfo = o.str("contactInfo", "contact_info"),
            status = o.strNonBlank("status", default = "ACTIVE"),
            requirements = if (explicitReqs.isNotEmpty()) explicitReqs else decodedReqs,
            linkedVenueNames = if (explicitVenues.isNotEmpty()) explicitVenues else decodedVenues
        )
    }.distinctByNormalizedId { it.id }

    fun mapStores(arr: JSONArray): List<Store> = mapArray(arr) { o ->
        Store(
            id = o.str("id").trim(),
            name = o.str("name"),
            description = o.str("description"),
            logoUrl = o.str("logoUrl", "logo_url"),
            imageUrl = o.str("imageUrl", "image_url"),
            address = o.str("address"),
            phone = o.str("phone"),
            products = o.str("products"),
            services = o.str("services"),
            website = o.str("website"),
            socialLinks = o.str("socialLinks", "social_links"),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapContactSettings(arr: JSONArray): ContactSettings? {
        val o = (0 until arr.length()).firstNotNullOfOrNull { arr.optJSONObject(it) } ?: return null
        return ContactSettings(
            id = o.strNonBlank("id", default = "default"),
            academyName = o.strNonBlank("academyName", "academy_name", default = "MOK | تشکل‌های موسیقی کرمانشاه"),
            teacherName = o.str("teacherName", "teacher_name"),
            primaryPhone = o.strNonBlank("primaryPhone", "primary_phone", default = "+989183596901"),
            supportText = o.strNonBlank("supportText", "support_text", default = "هرجا سؤال یا مشکلی داشتید، با ما تماس بگیرید."),
            aboutText = o.strNonBlank("aboutText", "about_text", default = "MOK شبکه پیونددهنده و راهنمای تشکل‌های مستقل موسیقی کرمانشاه است."),
            workingHours = o.str("workingHours", "working_hours"),
            address = o.strNonBlank("address", default = "کرمانشاه"),
            socialLinks = o.str("socialLinks", "social_links")
        )
    }

    fun mapOrganizations(arr: JSONArray): List<OrganizationItem> = mapArray(arr) { o ->
        OrganizationItem(
            id = o.str("id").trim(),
            name = o.str("name"),
            shortTitle = o.str("shortTitle", "short_title"),
            categoryType = o.strNonBlank("categoryType", "category_type", default = "انجمن"),
            description = o.str("description"),
            services = o.str("services"),
            activities = o.str("activities"),
            contactInfo = o.str("contactInfo", "contact_info"),
            membershipLink = o.str("membershipLink", "membership_link"),
            imageUrl = o.str("imageUrl", "image_url"),
            sectorKey = o.str("sectorKey", "sector_key"),
            sortOrder = o.longVal("sortOrder", "sort_order", default = 0L),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapFloors(arr: JSONArray): List<ElevatorFloor> = mapArray(arr) { o ->
        ElevatorFloor(
            id = o.str("id").trim(),
            floorNumber = o.longVal("floorNumber", "floor_number", default = 1L),
            title = o.str("title"),
            sectionName = o.str("sectionName", "section_name"),
            intro = o.str("intro"),
            services = o.str("services"),
            audience = o.str("audience"),
            routeKey = o.strNonBlank("routeKey", "route_key", default = "HOME"),
            sortOrder = o.longVal("sortOrder", "sort_order", default = 0L),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapPositions(arr: JSONArray): List<PositionConfig> = mapArray(arr) { o ->
        PositionConfig(
            id = o.str("id").trim(),
            positionKey = o.strNonBlank("positionKey", "position_key", default = "PUBLIC"),
            title = o.str("title"),
            subtitle = o.str("subtitle"),
            intro = o.str("intro"),
            conditions = o.str("conditions"),
            services = o.str("services"),
            imageUrl = o.str("imageUrl", "image_url"),
            sortOrder = o.longVal("sortOrder", "sort_order", default = 0L),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapSocialLinks(arr: JSONArray): List<SocialLinkItem> = mapArray(arr) { o ->
        SocialLinkItem(
            id = o.str("id").trim(),
            platform = o.str("platform"),
            title = o.str("title"),
            url = o.str("url"),
            iconKey = o.strNonBlank("iconKey", "icon_key", default = "link"),
            sortOrder = o.longVal("sortOrder", "sort_order", default = 0L),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapHouses(arr: JSONArray): List<InstrumentHouse> = mapArray(arr) { o ->
        InstrumentHouse(
            id = o.str("id").trim(),
            name = o.str("name"),
            instrumentName = o.str("instrumentName", "instrument_name"),
            description = o.str("description"),
            internalSpaceNote = o.str("internalSpaceNote", "internal_space_note"),
            coordinatorInfo = o.str("coordinatorInfo", "coordinator_info"),
            imageUrl = o.str("imageUrl", "image_url"),
            sortOrder = o.longVal("sortOrder", "sort_order", default = 0L),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapClubs(arr: JSONArray): List<GenreClub> = mapArray(arr) { o ->
        GenreClub(
            id = o.str("id").trim(),
            name = o.str("name"),
            genreName = o.str("genreName", "genre_name"),
            description = o.str("description"),
            internalSpaceNote = o.str("internalSpaceNote", "internal_space_note"),
            coordinatorInfo = o.str("coordinatorInfo", "coordinator_info"),
            imageUrl = o.str("imageUrl", "image_url"),
            sortOrder = o.longVal("sortOrder", "sort_order", default = 0L),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapProducts(arr: JSONArray): List<ProductItem> = mapArray(arr) { o ->
        ProductItem(
            id = o.str("id").trim(),
            ownerType = o.strNonBlank("ownerType", "owner_type", default = "STORE"),
            ownerId = o.str("ownerId", "owner_id"),
            ownerTitle = o.str("ownerTitle", "owner_title"),
            title = o.str("title"),
            description = o.str("description"),
            productType = o.strNonBlank("productType", "product_type", default = "PHYSICAL"),
            categoryTitle = o.str("categoryTitle", "category_title"),
            priceText = o.str("priceText", "price_text"),
            saleStatus = o.strNonBlank("saleStatus", "sale_status", default = "AVAILABLE"),
            purchaseLink = o.str("purchaseLink", "purchase_link"),
            imageUrl = o.str("imageUrl", "image_url"),
            mediaUrl = o.str("mediaUrl", "media_url"),
            relatedEventId = o.str("relatedEventId", "related_event_id"),
            published = o.bool("published", default = true),
            featuredInBargRizan = o.bool("featuredInBargRizan", "featured_in_barg_rizan", default = false),
            showcaseCategory = o.str("showcaseCategory", "showcase_category"),
            showcaseRank = o.longVal("showcaseRank", "showcase_rank", default = 0L),
            sortOrder = o.longVal("sortOrder", "sort_order", default = 0L),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapNewsPosts(arr: JSONArray): List<NewsPost> = mapArray(arr) { o ->
        NewsPost(
            id = o.str("id").trim(),
            title = o.str("title"),
            summary = o.str("summary"),
            body = o.str("body"),
            category = o.strNonBlank("category", default = NewsCategory.PROGRAMS.key),
            publisherName = o.strNonBlank("publisherName", "publisher_name", default = "روابط عمومی MOK"),
            publishedAtText = o.str("publishedAtText", "published_at_text", "published_at"),
            mediaType = o.strNonBlank("mediaType", "media_type", default = "TEXT"),
            imageUrl = o.str("imageUrl", "image_url"),
            videoUrl = o.str("videoUrl", "video_url"),
            downloadUrl = o.str("downloadUrl", "download_url"),
            externalLink = o.str("externalLink", "external_link"),
            likesCount = o.intVal("likesCount", "likes_count", default = 0),
            commentsCount = o.intVal("commentsCount", "comments_count", default = 0),
            published = o.bool("published", default = true),
            pinned = o.bool("pinned", default = false),
            sortOrder = o.longVal("sortOrder", "sort_order", default = 0L)
        )
    }.distinctByNormalizedId { it.id }

    fun mapNewsComments(arr: JSONArray): List<NewsComment> = mapArray(arr) { o ->
        NewsComment(
            id = o.str("id").trim(),
            newsId = o.str("newsId", "news_id").trim(),
            userId = o.str("userId", "user_id").trim(),
            userName = o.str("userName", "user_name"),
            body = o.str("body"),
            createdAtText = o.str("createdAtText", "created_at_text", "created_at")
        )
    }.distinctByNormalizedId { it.id }

    fun mapInternalBanners(arr: JSONArray): List<InternalBanner> = mapArray(arr) { o ->
        InternalBanner(
            id = o.str("id").trim(),
            title = o.str("title"),
            subtitle = o.str("subtitle"),
            ctaLabel = o.strNonBlank("ctaLabel", "cta_label", default = "مشاهده"),
            placement = o.strNonBlank("placement", default = "ALL"),
            targetRouteKey = o.strNonBlank("targetRouteKey", "target_route_key", default = "PROGRAMS"),
            accentColorHex = o.longVal("accentColorHex", "accent_color_hex", default = 0xFF8C1D24),
            active = o.bool("active", default = true),
            sortOrder = o.longVal("sortOrder", "sort_order", default = 0L)
        )
    }.distinctByNormalizedId { it.id }

    fun mapBargRizanEntries(arr: JSONArray): List<BargRizanMonthlyEntry> = mapArray(arr) { o ->
        val emojisObj = o.optJSONObject("emojiCounts") ?: o.optJSONObject("emoji_counts")
        val emojiMap = buildMap<String, Int> {
            if (emojisObj != null) {
                val keys = emojisObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, emojisObj.optInt(key, 0))
                }
            }
        }
        BargRizanMonthlyEntry(
            id = o.str("id").trim(),
            monthKey = o.strNonBlank("monthKey", "month_key", default = "esfand_1404"),
            monthTitle = o.strNonBlank("monthTitle", "month_title", default = "اسفند ۱۴۰۴"),
            isCurrentMonth = o.bool("isCurrentMonth", "is_current_month", default = true),
            performerOrGroupName = o.str("performerOrGroupName", "performer_or_group_name"),
            title = o.str("title"),
            intro = o.str("intro"),
            fullStory = o.str("fullStory", "full_story"),
            organizationTitle = o.str("organizationTitle", "organization_title"),
            genreOrInstrument = o.str("genreOrInstrument", "genre_or_instrument"),
            mediaId = o.str("mediaId", "media_id"),
            videoUrl = o.str("videoUrl", "video_url"),
            likesCount = o.intVal("likesCount", "likes_count", default = 0),
            commentsCount = o.intVal("commentsCount", "comments_count", default = 0),
            emojiCounts = emojiMap,
            status = o.strNonBlank("status", default = "APPROVED"),
            challengerNote = o.str("challengerNote", "challenger_note")
        )
    }.distinctByNormalizedId { it.id }

    private fun mapNotableMemberObj(o: JSONObject): NotableMember = NotableMember(
        id = o.str("id").trim(),
        fullName = o.str("fullName", "full_name"),
        titleOrRole = o.str("titleOrRole", "title_or_role"),
        sector = NotableMemberSector.fromKey(o.strNonBlank("sector", default = NotableMemberSector.GOLDEN_ANGELS.key)).key,
        organizationOrGroup = o.str("organizationOrGroup", "organization_or_group"),
        instrumentOrSpecialty = o.str("instrumentOrSpecialty", "instrument_or_specialty"),
        achievementQuote = o.str("achievementQuote", "achievement_quote"),
        story = o.str("story"),
        photoUrl = o.str("photoUrl", "photo_url"),
        editionTitle = o.strNonBlank("editionTitle", "edition_title", default = "ویژه‌نامه افتخار MOK"),
        featured = o.bool("featured", default = false),
        published = o.bool("published", default = true),
        sortOrder = o.longVal("sortOrder", "sort_order", default = 0L),
        createdAtText = o.str("createdAtText", "created_at_text", "created_at")
    )

    fun mapNotableMembersTable(arr: JSONArray): List<NotableMember> =
        mapArray(arr, ::mapNotableMemberObj).distinctByNormalizedId { it.id }

    fun encodeNotableMembers(list: List<NotableMember>): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply {
            list.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("fullName", m.fullName)
                    put("titleOrRole", m.titleOrRole)
                    put("sector", m.sector)
                    put("organizationOrGroup", m.organizationOrGroup)
                    put("instrumentOrSpecialty", m.instrumentOrSpecialty)
                    put("achievementQuote", m.achievementQuote)
                    put("story", m.story)
                    put("photoUrl", m.photoUrl)
                    put("editionTitle", m.editionTitle)
                    put("featured", m.featured)
                    put("published", m.published)
                    put("sortOrder", m.sortOrder)
                    put("createdAtText", m.createdAtText)
                })
            }
        })
    }

    fun mapNotableMembers(obj: JSONObject?): List<NotableMember> =
        mapNotableMembersTable(extractItemsArray(obj, "items", "members", "notableMembers"))

    private fun mapSuggestionObj(o: JSONObject): SuggestionItem = SuggestionItem(
        id = o.str("id").trim(),
        userId = o.str("userId", "user_id"),
        authorName = o.str("authorName", "author_name"),
        authorPhone = o.str("authorPhone", "author_phone"),
        title = o.str("title"),
        category = SuggestionCategory.fromKey(o.strNonBlank("category", default = SuggestionCategory.PLATFORM_UX.key)).key,
        description = o.str("description"),
        status = SuggestionStatus.fromKey(o.strNonBlank("status", default = SuggestionStatus.PENDING.key)).key,
        adminResponse = o.str("adminResponse", "admin_response"),
        isPublicFeatured = o.bool("isPublicFeatured", "is_public_featured", default = false),
        createdAtText = o.str("createdAtText", "created_at_text", "created_at")
    )

    fun mapSuggestionsTable(arr: JSONArray): List<SuggestionItem> =
        mapArray(arr, ::mapSuggestionObj).distinctByNormalizedId { it.id }

    fun encodeSuggestions(list: List<SuggestionItem>): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply {
            list.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("userId", s.userId)
                    put("authorName", s.authorName)
                    put("authorPhone", s.authorPhone)
                    put("title", s.title)
                    put("category", s.category)
                    put("description", s.description)
                    put("status", s.status)
                    put("adminResponse", s.adminResponse)
                    put("isPublicFeatured", s.isPublicFeatured)
                    put("createdAtText", s.createdAtText)
                })
            }
        })
    }

    fun mapSuggestions(obj: JSONObject?): List<SuggestionItem> =
        mapSuggestionsTable(extractItemsArray(obj, "items", "suggestions"))

    fun mapEventCountdownTimers(arr: JSONArray): List<EventCountdownTimer> = mapArray(arr) { o ->
        EventCountdownTimer(
            id = o.str("id").trim(),
            title = o.str("title"),
            eventDateText = o.str("eventDateText", "event_date_text"),
            eventTimeText = o.str("eventTimeText", "event_time_text"),
            targetEpochMs = o.longVal("targetEpochMs", "target_epoch_ms", default = 0L),
            description = o.str("description"),
            location = o.str("location"),
            contactPhone = o.str("contactPhone", "contact_phone"),
            ticketUrl = o.str("ticketUrl", "ticket_url"),
            categoryScope = CountdownScope.fromRaw(o.strNonBlank("categoryScope", "category_scope", default = CountdownScope.ALL.key)).key,
            active = o.bool("active", default = true),
            createdBy = o.str("createdBy", "created_by"),
            sortOrder = o.longVal("sortOrder", "sort_order", default = 0L),
            eventId = o.str("eventId", "event_id"),
            displayTitle = o.str("displayTitle", "display_title"),
            subText = o.str("subText", "sub_text"),
            posterUrl = o.str("posterUrl", "poster_url"),
            registrationUrl = o.str("registrationUrl", "registration_url"),
            displayStartEpochMs = o.longVal("displayStartEpochMs", "display_start_epoch_ms", default = 0L),
            showDays = o.bool("showDays", "show_days", default = true),
            showHours = o.bool("showHours", "show_hours", default = true),
            showMinutes = o.bool("showMinutes", "show_minutes", default = true),
            showSeconds = o.bool("showSeconds", "show_seconds", default = true),
            expiredMessage = o.strNonBlank("expiredMessage", "expired_message", default = "این رویداد هم‌اکنون در حال برگزاری یا به پایان رسیده است."),
            cancelledMessage = o.strNonBlank("cancelledMessage", "cancelled_message", default = "این رویداد توسط برگزارکننده لغو شده است."),
            displayPlacement = TimerDisplayPlacement.fromRaw(
                o.strNonBlank("displayPlacement", "display_placement", default = TimerDisplayPlacement.HOME_AND_EVENT.key)
            ).key,
            campaignId = o.str("campaignId", "campaign_id"),
            sectionType = o.str("sectionType", "section_type"),
            sectionId = o.str("sectionId", "section_id"),
            spaceKey = o.str("spaceKey", "space_key")
        )
    }.distinctByNormalizedId { it.id }

    private fun mapChairSpeakerList(arr: JSONArray?): List<ChairSpeaker> {
        if (arr == null) return emptyList()
        return mapArray(arr) { s ->
            ChairSpeaker(
                id = s.str("id").trim(),
                name = s.str("name"),
                info = s.str("info"),
                photoUrl = s.str("photoUrl", "photo_url")
            )
        }
    }

    fun mapFreeThinkingChairs(arr: JSONArray): List<FreeThinkingChair> = mapArray(arr) { o ->
        FreeThinkingChair(
            id = o.str("id").trim(),
            title = o.str("title"),
            topic = o.str("topic"),
            description = o.str("description"),
            dateText = o.str("dateText", "date_text"),
            timeText = o.str("timeText", "time_text"),
            location = o.str("location"),
            moderatorName = o.str("moderatorName", "moderator_name"),
            capacity = o.intVal("capacity", default = 40),
            status = o.strNonBlank("status", default = "UPCOMING"),
            allowSpeakerProposal = o.bool("allowSpeakerProposal", "allow_speaker_proposal", default = true),
            organizationId = o.str("organizationId", "organization_id"),
            active = o.bool("active", default = true),
            sortOrder = o.longVal("sortOrder", "sort_order", default = 0L),
            speakers = mapChairSpeakerList(o.optJSONArray("speakers")),
            agreeCount = o.intVal("agreeCount", "agree_count", default = 0),
            disagreeCount = o.intVal("disagreeCount", "disagree_count", default = 0)
        )
    }.distinctByNormalizedId { it.id }

    fun mapChairRegistrations(arr: JSONArray): List<ChairRegistration> = mapArray(arr) { o ->
        ChairRegistration(
            id = o.str("id").trim(),
            chairId = o.str("chairId", "chair_id").trim(),
            chairTitle = o.str("chairTitle", "chair_title"),
            userId = o.str("userId", "user_id").trim(),
            fullName = o.str("fullName", "full_name"),
            phone = o.str("phone"),
            registrationKind = o.strNonBlank("registrationKind", "registration_kind", "submissionKind", "submission_kind", default = "ATTENDEE"),
            proposedTopic = o.str("proposedTopic", "proposed_topic"),
            notes = o.str("notes"),
            status = o.strNonBlank("status", default = "PENDING"),
            adminNote = o.str("adminNote", "admin_note"),
            createdAtText = o.str("createdAtText", "created_at_text", "created_at")
        )
    }.distinctByNormalizedId { it.id }

    fun mapAuditLogs(arr: JSONArray): List<AdminAuditLog> = mapArray(arr) { o ->
        val metaObj = o.optJSONObject("metadata")
        val metaSummary = buildList {
            if (metaObj != null) {
                val keys = metaObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = metaObj.opt(k)?.toString().orEmpty()
                    if (v.isNotBlank() && !v.contains("REDACTED", ignoreCase = true)) {
                        add("$k=$v")
                    }
                }
            }
        }.joinToString(" • ")
        AdminAuditLog(
            id = o.str("id").trim(),
            actorUsername = o.str("actorUsername", "actor_username"),
            actorRole = o.str("actorRole", "actor_role"),
            actionType = o.str("actionType", "action_type", "action"),
            targetType = o.str("targetType", "target_type"),
            targetId = o.str("targetId", "target_id"),
            summary = o.str("summary"),
            createdAt = o.str("createdAt", "created_at"),
            actorId = o.str("actorId", "actor_id"),
            result = o.strNonBlank("result", default = "SUCCESS"),
            metadataSummary = metaSummary,
            actorFullName = o.str("actorFullName", "actor_full_name"),
            actorPhone = o.str("actorPhone", "actor_phone"),
            ipAddress = o.str("ipAddress", "ip_address"),
            loginAt = o.str("loginAt", "login_at"),
            changeDetails = o.str("changeDetails", "change_details")
        )
    }

    fun mapLinkPreview(o: JSONObject?, mediaBaseUrl: String? = null): ChatLinkPreview? {
        if (o == null) return null
        val url = o.str("url").trim()
        if (url.isBlank()) return null
        val rawImg = o.str("imageUrl", "image_url").trim()
        val resolvedImg = if (rawImg.startsWith("/")) {
            val base = mediaBaseUrl?.takeIf { it.isNotBlank() } ?: com.example.auth.AdminAuthClient.baseUrlOrNull()
            if (!base.isNullOrBlank()) "${base.trimEnd('/')}$rawImg" else rawImg
        } else rawImg
        return ChatLinkPreview(
            url = url,
            domain = o.str("domain"),
            title = o.str("title"),
            description = o.str("description"),
            imageUrl = resolvedImg
        )
    }

    fun mapChatMessage(
        o: JSONObject,
        fallbackRoomId: String = "",
        mediaBaseUrl: String? = null
    ): ChatMessage {
        val reactionsObj = o.optJSONObject("reactions")
        val reactionsMap = buildMap<String, List<String>> {
            if (reactionsObj != null) {
                val keys = reactionsObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val list = reactionsObj.strList(key)
                    if (list.isNotEmpty()) put(key, list)
                }
            }
        }
        val rawRoomId = o.str("roomId", "room_id", default = fallbackRoomId).trim()
        val canonicalRoomId = if (rawRoomId == com.example.data.model.SeedData.MANAGEMENT_CHAT_ROOM_ID) {
            com.example.data.model.SeedData.TEAM_FORUM_ROOM_ID
        } else rawRoomId
        val base = mediaBaseUrl?.takeIf { it.isNotBlank() } ?: com.example.auth.AdminAuthClient.baseUrlOrNull()
        fun resolveUrl(raw: String): String =
            if (raw.startsWith("/") && !base.isNullOrBlank()) "${base.trimEnd('/')}$raw" else raw

        val rawAvatar = o.str("senderAvatarUrl", "sender_avatar_url", "avatarUrl", "avatar_url").trim()
        val rawAttach = o.str("attachmentUrl", "attachment_url", "mediaUrl", "media_url").trim()
        val attachmentsArr = o.optJSONArray("attachments")
        val attachments = buildList {
            if (attachmentsArr != null) {
                for (i in 0 until attachmentsArr.length()) {
                    val ao = attachmentsArr.optJSONObject(i) ?: continue
                    val aUrl = resolveUrl(ao.str("url", "attachmentUrl").trim())
                    if (aUrl.isBlank()) continue
                    add(
                        ChatAttachmentItem(
                            url = aUrl,
                            name = ao.str("name", "attachmentName"),
                            mimeType = ao.str("mimeType", "mime_type"),
                            sizeBytes = ao.longVal("sizeBytes", "size_bytes", default = 0L)
                        )
                    )
                }
            }
        }
        val readByList = o.strList("readBy", "read_by")
        val senderId = o.str("senderId", "sender_id").trim()
        return ChatMessage(
            id = o.str("id").trim(),
            roomId = canonicalRoomId,
            senderId = senderId,
            senderName = o.str("senderName", "sender_name"),
            senderUsername = com.example.util.IdentityValidators.normalizePublicUsername(
                o.str("senderUsername", "sender_username", "publicUsername", "public_username")
            ),
            senderAvatarUrl = resolveUrl(rawAvatar),
            senderRole = o.strNonBlank("senderRole", "sender_role", default = "USER"),
            isMine = o.optBoolean("isMine", false),
            isReadByOthers = o.optBoolean("isReadByOthers", readByList.any { it != senderId }),
            messageType = o.strNonBlank("messageType", "message_type", "mediaType", "media_type", default = "TEXT"),
            text = o.str("text"),
            attachmentUrl = resolveUrl(rawAttach),
            sharedWorkTitle = o.str("sharedWorkTitle", "shared_work_title"),
            replyToId = o.str("replyToId", "reply_to_id"),
            replyPreview = o.str("replyPreview", "reply_preview"),
            attachmentName = o.str("attachmentName", "attachment_name"),
            attachmentSizeBytes = o.longVal("attachmentSizeBytes", "attachment_size_bytes", default = 0L),
            attachmentMime = o.str("attachmentMime", "attachment_mime"),
            readBy = readByList,
            reactions = reactionsMap,
            durationSec = o.intVal("durationSec", "duration_sec", default = 0),
            deliveryStatus = o.strNonBlank("deliveryStatus", "delivery_status", default = "SENT"),
            createdAtText = o.str("createdAtText", "created_at_text", "createdAt", "created_at"),
            clientMessageId = o.str("clientMessageId", "client_message_id"),
            isEdited = o.bool("isEdited", "is_edited", default = false),
            editedAtText = o.str("editedAt", "edited_at", "editedAtText"),
            forwardedFromName = o.str("forwardedFromName", "forwarded_from_name"),
            replyToSenderName = o.str("replyToSenderName", "reply_to_sender_name"),
            linkPreview = mapLinkPreview(o.optJSONObject("linkPreview"), mediaBaseUrl),
            attachments = attachments,
            createdAtEpochMs = o.longVal("createdAtEpochMs", "created_at_epoch_ms", default = 0L)
        )
    }

    fun mapChatMessages(arr: JSONArray): List<ChatMessage> = mapArray(arr) { o ->
        mapChatMessage(o)
    }.distinctByNormalizedId { it.id }

    fun mapChatAppearancePreferences(o: JSONObject?, mediaBaseUrl: String? = null): ChatAppearancePreferences {
        if (o == null) return ChatAppearancePreferences()
        val src = o.optJSONObject("preferences") ?: o
        val rawCustom = src.str("customBackgroundUrl", "custom_background_url").trim()
        val base = mediaBaseUrl?.takeIf { it.isNotBlank() } ?: com.example.auth.AdminAuthClient.baseUrlOrNull()
        val resolvedCustom = if (rawCustom.startsWith("/") && !base.isNullOrBlank()) "${base.trimEnd('/')}$rawCustom" else rawCustom
        val rawDim = src.optDouble("dimAmount", 0.15)
        val safeDim = if (rawDim.isNaN()) 0.15f else rawDim.toFloat().coerceIn(0f, 0.75f)
        return ChatAppearancePreferences(
            themeMode = ChatThemeMode.fromRaw(src.strNonBlank("themeMode", "theme_mode", default = "AUTO")),
            backgroundId = src.strNonBlank("backgroundId", "background_id", default = ChatBackgroundPresets.DEFAULT_ID),
            customBackgroundUrl = resolvedCustom,
            patternEnabled = src.bool("patternEnabled", "pattern_enabled", default = true),
            dimAmount = safeDim,
            updatedAt = src.str("updatedAt", "updated_at")
        )
    }

    fun encodeChatAppearancePreferences(prefs: ChatAppearancePreferences): JSONObject = JSONObject().apply {
        put("themeMode", prefs.themeMode.key)
        put("backgroundId", prefs.backgroundId)
        put("customBackgroundUrl", prefs.customBackgroundUrl)
        put("patternEnabled", prefs.patternEnabled)
        put("dimAmount", prefs.dimAmount.toDouble())
        put("updatedAt", prefs.updatedAt)
    }

    fun mapChatUploadConfig(o: JSONObject?): ChatUploadConfig {
        if (o == null) return ChatUploadConfig()
        val byCat = o.optJSONObject("maxUploadBytesByCategory")
        val reactArr = o.optJSONArray("allowedReactions")
        val reactions = if (reactArr != null && reactArr.length() > 0) {
            buildList {
                for (i in 0 until reactArr.length()) {
                    reactArr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        } else {
            ChatUploadConfig().allowedReactions
        }
        return ChatUploadConfig(
            maxImageBytes = byCat?.optLong("image", 10L * 1024 * 1024) ?: (10L * 1024 * 1024),
            maxAudioBytes = byCat?.optLong("audio", 15L * 1024 * 1024) ?: (15L * 1024 * 1024),
            maxVideoBytes = byCat?.optLong("video", 50L * 1024 * 1024) ?: (50L * 1024 * 1024),
            maxFileBytes = byCat?.optLong("application", 15L * 1024 * 1024) ?: (15L * 1024 * 1024),
            maxGeneralBytes = o.optLong("maxGeneralUploadBytes", 50L * 1024 * 1024),
            allowedReactions = reactions
        )
    }

    fun mapNotifications(arr: JSONArray): List<AppNotification> = mapArray(arr) { o ->
        val createdTxt = o.strNonBlank("createdAtText", "created_at_text", "createdAt", "created_at")
        val publishedTxt = o.strNonBlank("publishedAtText", "published_at_text", "publishedAt", "published_at", default = createdTxt)
        AppNotification(
            id = o.str("id").trim(),
            targetUserId = o.str("targetUserId", "target_user_id"),
            targetRole = o.str("targetRole", "target_role"),
            targetOrganizationId = o.str("targetOrganizationId", "target_organization_id"),
            title = o.str("title"),
            body = o.str("body"),
            category = o.strNonBlank("category", default = "ANNOUNCEMENT"),
            routeKey = o.strNonBlank("routeKey", "route_key", default = "HOME"),
            imageUrl = o.str("imageUrl", "image_url"),
            targetVersionCode = o.intVal("targetVersionCode", "target_version_code", default = 0),
            targetVersionName = o.str("targetVersionName", "target_version_name"),
            downloadUrl = o.str("downloadUrl", "download_url"),
            actionLabel = o.str("actionLabel", "action_label"),
            publishedAtText = publishedTxt,
            status = o.strNonBlank("status", default = "PUBLISHED"),
            scheduledAt = o.str("scheduledAt", "scheduled_at"),
            deliveryStatus = o.strNonBlank("deliveryStatus", "delivery_status", default = "DISPATCHED_PULL_READY"),
            deliveredCount = o.intVal("deliveredCount", "delivered_count", default = 0),
            failedCount = o.intVal("failedCount", "failed_count", default = 0),
            audienceMode = o.strNonBlank("audienceMode", "audience_mode", default = "ALL"),
            targetUserIds = o.strList("targetUserIds", "target_user_ids"),
            targetSectionType = o.str("targetSectionType", "target_section_type"),
            targetSectionId = o.str("targetSectionId", "target_section_id"),
            targetMembershipStatus = o.str("targetMembershipStatus", "target_membership_status"),
            targetSummary = o.str("targetSummary", "target_summary"),
            targetedRecipientsCount = o.intVal("targetedRecipientsCount", "targeted_recipients_count", default = 0),
            targetedTokensCount = o.intVal("targetedTokensCount", "targeted_tokens_count", default = 0),
            readBy = o.strList("readBy", "read_by"),
            isRead = o.bool("isRead", "is_read", default = false),
            createdAtText = createdTxt
        )
    }.distinctByNormalizedId { it.id }

    fun mapTickets(arr: JSONArray): List<SupportTicket> = mapArray(arr) { o ->
        val notes = AdminCrmJsonMappers.mapInternalNotes(
            o.optJSONArray("internalNotes") ?: o.optJSONArray("internal_notes")
        )
        val historyArr = o.optJSONArray("statusHistory") ?: o.optJSONArray("status_history")
        val statusHistory = buildList {
            historyArr?.mapObjects { h ->
                add(
                    TicketStatusHistoryEntry(
                        fromStatus = h.str("fromStatus", "from_status"),
                        toStatus = h.str("toStatus", "to_status"),
                        actorId = h.str("actorId", "actor_id"),
                        actorUsername = h.str("actorUsername", "actor_username"),
                        actorRole = h.str("actorRole", "actor_role"),
                        timestamp = h.str("timestamp", "createdAt", "created_at")
                    )
                )
            }
        }
        SupportTicket(
            id = o.str("id").trim(),
            ticketCode = o.str("ticketCode", "ticket_code"),
            userId = o.str("userId", "user_id").trim(),
            userName = o.str("userName", "user_name"),
            phone = o.str("phone"),
            subject = o.str("subject"),
            category = o.strNonBlank("category", default = "GENERAL"),
            status = o.strNonBlank("status", default = "OPEN"),
            priority = o.strNonBlank("priority", default = "NORMAL"),
            assignedAdminUsername = o.str("assignedAdminUsername", "assigned_admin_username"),
            assignedAdminTitle = o.str("assignedAdminTitle", "assigned_admin_title"),
            lastResponseAtText = o.str("lastResponseAtText", "last_response_at_text", "lastResponseAt", "last_response_at"),
            messagesCount = o.intVal("messagesCount", "messages_count", default = 0),
            internalNotesCount = o.intVal("internalNotesCount", "internal_notes_count", default = notes.size),
            internalNotes = notes,
            statusHistory = statusHistory,
            createdAtText = o.str("createdAtText", "created_at_text", "createdAt", "created_at")
        )
    }.distinctByNormalizedId { it.id }

    private const val VOICE_PREFIX = "[[MOK_VOICE:"
    private const val VOICE_SUFFIX = "]]"

    fun mapTicketMessages(arr: JSONArray): List<SupportTicketMessage> = mapArray(arr) { o ->
        val rawBody = o.str("body")
        var bodyText = rawBody
        var messageType = o.strNonBlank("messageType", "message_type", default = "TEXT")
        var audioUrl = o.str("audioUrl", "audio_url")
        var audioFileName = o.str("audioFileName", "audio_file_name")
        var audioMime = o.str("audioMime", "audio_mime")
        var audioSizeBytes = o.longVal("audioSizeBytes", "audio_size_bytes", default = 0L)
        var durationSec = o.intVal("durationSec", "duration_sec", default = 0)

        if (rawBody.contains(VOICE_PREFIX)) {
            val start = rawBody.indexOf(VOICE_PREFIX)
            val end = rawBody.indexOf(VOICE_SUFFIX, start + VOICE_PREFIX.length)
            if (start >= 0 && end > start) {
                val jsonPayload = rawBody.substring(start + VOICE_PREFIX.length, end).trim()
                runCatching {
                    val v = JSONObject(jsonPayload)
                    messageType = v.strNonBlank("messageType", "t", default = "VOICE")
                    audioUrl = v.strNonBlank("audioUrl", "u", default = audioUrl)
                    audioFileName = v.strNonBlank("audioFileName", "n", default = audioFileName)
                    audioMime = v.strNonBlank("audioMime", "m", default = audioMime)
                    val parsedSize = v.longVal("audioSizeBytes", "s", default = -1L)
                    if (parsedSize >= 0L) audioSizeBytes = parsedSize
                    val parsedDuration = v.intVal("durationSec", "d", default = -1)
                    if (parsedDuration >= 0) durationSec = parsedDuration
                    val caption = v.strNonBlank("caption", "c", default = "")
                    val remainder = (rawBody.substring(0, start) + rawBody.substring(end + VOICE_SUFFIX.length)).trim()
                    bodyText = caption.ifBlank { remainder.ifBlank { "پیام صوتی" } }
                }
            }
        }

        SupportTicketMessage(
            id = o.str("id").trim(),
            ticketId = o.str("ticketId", "ticket_id").trim(),
            senderId = o.str("senderId", "sender_id").trim(),
            senderName = o.str("senderName", "sender_name"),
            isAdmin = o.bool("isAdmin", "is_admin", default = false),
            body = bodyText,
            messageType = messageType,
            audioUrl = audioUrl,
            audioFileName = audioFileName,
            audioMime = audioMime,
            audioSizeBytes = audioSizeBytes,
            durationSec = durationSec,
            createdAtText = o.str("createdAtText", "created_at_text", "createdAt", "created_at")
        )
    }.distinctByNormalizedId { it.id }

    fun mapUserRequest(obj: JSONObject): UserRequest {
        val histArr = obj.optJSONArray("statusHistory") ?: obj.optJSONArray("status_history") ?: JSONArray()
        val history = mapArray(histArr) { h ->
            RequestStatusHistoryEntry(
                fromStatus = h.str("fromStatus", "from_status"),
                toStatus = h.str("toStatus", "to_status"),
                adminId = h.str("adminId", "admin_id"),
                adminRole = h.str("adminRole", "admin_role"),
                timestamp = h.str("timestamp"),
                codeGenerated = h.bool("codeGenerated", "code_generated", default = false),
                note = h.str("note")
            )
        }
        val attArr = obj.optJSONArray("attachments") ?: JSONArray()
        val attachments = mapArray(attArr) { a ->
            com.example.data.model.RequestAttachment(
                id = a.str("id"),
                mediaId = a.str("mediaId", "media_id"),
                name = a.str("name"),
                mimeType = a.str("mimeType", "mime_type"),
                sizeBytes = a.optLong("sizeBytes", a.optLong("size_bytes", 0L)),
                kind = a.strNonBlank("kind", default = "DOCUMENT"),
                url = a.str("url")
            )
        }
        return UserRequest(
            id = obj.str("id").trim(),
            userId = obj.str("userId", "user_id").trim(),
            isGuest = obj.bool("isGuest", "is_guest", default = false),
            userName = obj.str("userName", "user_name"),
            phone = obj.str("phone"),
            specialty = obj.str("specialty"),
            resumeText = obj.str("resumeText", "resume_text"),
            attachments = attachments,
            requestType = obj.strNonBlank("requestType", "request_type", default = "CONTACT"),
            targetTitle = obj.str("targetTitle", "target_title"),
            description = obj.str("description"),
            organizationId = obj.str("organizationId", "organization_id"),
            participantRole = obj.str("participantRole", "participant_role"),
            instrument = obj.str("instrument"),
            ambassadorId = obj.str("ambassadorId", "ambassador_id"),
            ambassadorName = obj.str("ambassadorName", "ambassador_name"),
            status = obj.strNonBlank("status", default = "NEW"),
            assignedTo = obj.str("assignedTo", "assigned_to"),
            reviewNotes = obj.str("reviewNotes", "review_notes"),
            oneTimeCode = obj.str("oneTimeCode", "one_time_code"),
            codeGeneratedAt = obj.str("codeGeneratedAt", "code_generated_at"),
            codeUsedAt = obj.str("codeUsedAt", "code_used_at"),
            reviewedByAdminId = obj.str("reviewedByAdminId", "reviewed_by_admin_id"),
            reviewedAt = obj.str("reviewedAt", "reviewed_at"),
            firstName = obj.str("firstName", "first_name"),
            lastName = obj.str("lastName", "last_name"),
            statusHistory = history,
            trackingCode = obj.strNonBlank("trackingCode", "tracking_code", default = obj.str("id").trim()),
            sourceModule = obj.str("sourceModule", "source_module"),
            publicResponse = obj.strNonBlank("publicResponse", "public_response", default = obj.str("reviewNotes", "review_notes")),
            idempotencyKey = obj.str("idempotencyKey", "idempotency_key"),
            liaisonsCount = (obj.optJSONArray("liaisons")?.length() ?: 0),
            createdAtText = obj.str("createdAt", "created_at")
        )
    }

    fun mapUserRequests(arr: JSONArray): List<UserRequest> =
        mapArray(arr) { mapUserRequest(it) }.distinctByNormalizedId { it.id }

    // --- PORTAL CONFIG OBJECT MAPPERS & ENCODERS ---

    fun mapOunBaManConfig(obj: JSONObject?): OunBaManConfig? {
        if (obj == null) return null
        val defaults = OunBaManConfig()
        val rawBranches = obj.optJSONArray("branches")
        val branches = if (rawBranches != null && rawBranches.length() > 0) {
            runCatching {
                mapArray(rawBranches) { b ->
                    OunBaManBranchConfig(
                        key = b.strNonBlank("key", default = "DARK"),
                        title = b.str("title"),
                        subtitle = b.str("subtitle"),
                        description = b.str("description")
                    )
                }.ifEmpty { defaults.branches }
            }.getOrElse { err ->
                android.util.Log.w("OunBaManConfig", "Falling back to default branches: ${err.message}")
                defaults.branches
            }
        } else {
            defaults.branches
        }
        val rawTitle = obj.strNonBlank("heroTitle", "hero_title", default = defaults.heroTitle)
        return OunBaManConfig(
            heroTitle = normalizeOunBaManHeroTitle(rawTitle),
            heroSubtitle = obj.strNonBlank("heroSubtitle", "hero_subtitle", default = defaults.heroSubtitle),
            mantleTitle = obj.strNonBlank("mantleTitle", "mantle_title", default = defaults.mantleTitle),
            mantleDescription = obj.strNonBlank("mantleDescription", "mantle_description", default = defaults.mantleDescription),
            crustTitle = obj.strNonBlank("crustTitle", "crust_title", default = defaults.crustTitle),
            crustDescription = obj.strNonBlank("crustDescription", "crust_description", default = defaults.crustDescription),
            waterTitle = obj.strNonBlank("waterTitle", "water_title", default = defaults.waterTitle),
            waterDescription = obj.strNonBlank("waterDescription", "water_description", default = defaults.waterDescription),
            branches = branches
        )
    }

    fun mapRegistrationFormConfig(obj: JSONObject?): RegistrationFormConfig? {
        if (obj == null) return null
        val fieldsArr = obj.optJSONArray("fields") ?: JSONArray()
        val fields = mapArray(fieldsArr) { f ->
            RegistrationFormField(
                id = f.str("id").trim(),
                label = f.str("label"),
                placeholder = f.str("placeholder"),
                fieldType = f.strNonBlank("fieldType", "field_type", default = "TEXT"),
                step = f.intVal("step", default = 2),
                required = f.bool("required", default = false),
                options = f.strList("options"),
                active = f.bool("active", default = true)
            )
        }
        return RegistrationFormConfig(
            enabled = obj.bool("enabled", default = true),
            fields = fields
        )
    }

    fun encodeHomeEventsDisplayConfig(cfg: HomeEventsDisplayConfig): JSONObject = JSONObject().apply {
        put("showHomeWidget", cfg.showHomeWidget)
        put("primaryEventId", cfg.primaryEventId)
        put("showPoster", cfg.showPoster)
        put("showShortDescription", cfg.showShortDescription)
        put("showLocation", cfg.showLocation)
        put("showTicketButton", cfg.showTicketButton)
        put("showRegistrationButton", cfg.showRegistrationButton)
        put("showDetailsButton", cfg.showDetailsButton)
        put("infoBlockOrder", JSONArray(cfg.infoBlockOrder))
    }

    fun mapHomeEventsDisplayConfig(obj: JSONObject?): HomeEventsDisplayConfig? {
        if (obj == null) return null
        val defaults = HomeEventsDisplayConfig()
        val order = obj.strList("infoBlockOrder", "info_block_order")
        return HomeEventsDisplayConfig(
            showHomeWidget = obj.bool("showHomeWidget", "show_home_widget", default = defaults.showHomeWidget),
            primaryEventId = obj.str("primaryEventId", "primary_event_id"),
            showPoster = obj.bool("showPoster", "show_poster", default = defaults.showPoster),
            showShortDescription = obj.bool("showShortDescription", "show_short_description", default = defaults.showShortDescription),
            showLocation = obj.bool("showLocation", "show_location", default = defaults.showLocation),
            showTicketButton = obj.bool("showTicketButton", "show_ticket_button", default = defaults.showTicketButton),
            showRegistrationButton = obj.bool("showRegistrationButton", "show_registration_button", default = defaults.showRegistrationButton),
            showDetailsButton = obj.bool("showDetailsButton", "show_details_button", default = defaults.showDetailsButton),
            infoBlockOrder = if (order.isNotEmpty()) order else defaults.infoBlockOrder
        )
    }

    fun encodeEventCategoriesForConfig(list: List<EventCategory>): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply {
            list.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("title", c.title)
                    put("slug", c.slug)
                    put("description", c.description)
                    put("iconKey", c.iconKey)
                    put("sortOrder", c.sortOrder)
                    put("active", c.active)
                })
            }
        })
    }

    fun mapEventCategoriesFromConfig(obj: JSONObject?): List<EventCategory> =
        mapEventCategories(extractItemsArray(obj, "items", "categories", "eventCategories"))

    fun encodeClubPublicPrograms(list: List<ClubPublicProgram>): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply {
            list.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("dateTimeText", p.dateTimeText)
                    put("location", p.location)
                    put("description", p.description)
                    put("details", p.details)
                    put("active", p.active)
                    put("sortOrder", p.sortOrder)
                })
            }
        })
    }

    fun mapClubPublicPrograms(obj: JSONObject?): List<ClubPublicProgram> =
        mapArray(extractItemsArray(obj, "items", "programs")) { o ->
            ClubPublicProgram(
                id = o.str("id").trim(),
                title = o.str("title"),
                dateTimeText = o.str("dateTimeText", "date_time_text"),
                location = o.str("location"),
                description = o.str("description"),
                details = o.str("details"),
                active = o.bool("active", default = true),
                sortOrder = o.longVal("sortOrder", "sort_order", default = 0L)
            )
        }.distinctByNormalizedId { it.id }

    fun encodeMusicClinicProblems(list: List<MusicClinicProblemAxis>): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply {
            list.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("description", p.description)
                    put("subgroups", JSONArray(p.subgroups))
                    put("active", p.active)
                    put("sortOrder", p.sortOrder)
                })
            }
        })
    }

    fun mapMusicClinicProblems(obj: JSONObject?): List<MusicClinicProblemAxis> =
        mapArray(extractItemsArray(obj, "items", "problems")) { o ->
            MusicClinicProblemAxis(
                id = o.str("id").trim(),
                title = o.str("title"),
                description = o.str("description"),
                subgroups = o.strList("subgroups"),
                active = o.bool("active", default = true),
                sortOrder = o.longVal("sortOrder", "sort_order", default = 0L)
            )
        }.distinctByNormalizedId { it.id }

    fun encodeHouseSubscriptionConfigs(list: List<HouseSubscriptionConfig>): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply {
            list.forEach { h ->
                put(JSONObject().apply {
                    put("houseId", h.houseId)
                    put("membershipEnabled", h.membershipEnabled)
                })
            }
        })
    }

    fun mapHouseSubscriptionConfigs(obj: JSONObject?): List<HouseSubscriptionConfig> =
        mapArray(extractItemsArray(obj, "items", "configs")) { o ->
            HouseSubscriptionConfig(
                houseId = o.str("houseId", "house_id").trim(),
                membershipEnabled = o.bool("membershipEnabled", "subscriptionEnabled", "subscription_enabled", default = true)
            )
        }.distinctByNormalizedId { it.houseId }

    fun encodeClubSubscriptionConfigs(list: List<ClubSubscriptionConfig>): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply {
            list.forEach { c ->
                put(JSONObject().apply {
                    put("clubId", c.clubId)
                    put("capacityCount", c.capacityCount)
                    put("active", c.active)
                })
            }
        })
    }

    fun mapClubSubscriptionConfigs(obj: JSONObject?): List<ClubSubscriptionConfig> =
        mapArray(extractItemsArray(obj, "items", "configs")) { o ->
            ClubSubscriptionConfig(
                clubId = o.str("clubId", "club_id").trim(),
                capacityCount = o.intVal("capacityCount", "capacity_count", default = 0),
                active = o.bool("active", default = true)
            )
        }.distinctByNormalizedId { it.clubId }

    fun encodeSpaceMemberships(list: List<SpaceSubscriptionMember>): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply {
            list.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("targetType", m.targetType)
                    put("targetId", m.targetId)
                    put("targetTitle", m.targetTitle)
                    put("userId", m.userId)
                    put("userName", m.userName)
                    put("phone", m.phone)
                    put("notes", m.notes)
                    put("status", m.status)
                    put("startedAtEpochMs", m.startedAtEpochMs)
                    put("expiresAtEpochMs", m.expiresAtEpochMs)
                    put("adminNote", m.adminNote)
                    put("rejectionReason", m.rejectionReason)
                    put("cancellationReason", m.cancellationReason)
                    put("renewalCount", m.renewalCount)
                    put("createdAtText", m.createdAtText)
                })
            }
        })
    }

    fun mapSpaceMemberships(obj: JSONObject?): List<SpaceSubscriptionMember> =
        mapArray(extractItemsArray(obj, "items", "memberships")) { o ->
            val rawStatus = o.strNonBlank("status", default = "PENDING_APPROVAL").uppercase()
            val cleanStatus = when (rawStatus) {
                "PENDING_PAYMENT", "PENDING" -> "PENDING_APPROVAL"
                "EXPIRED" -> "EXPIRED"
                "APPROVED" -> "ACTIVE"
                else -> rawStatus
            }
            SpaceSubscriptionMember(
                id = o.str("id").trim(),
                targetType = o.strNonBlank("targetType", "target_type", default = "HOUSE"),
                targetId = o.str("targetId", "target_id").trim(),
                targetTitle = o.str("targetTitle", "target_title"),
                userId = o.str("userId", "user_id").trim(),
                userName = o.str("userName", "user_name"),
                phone = o.str("phone"),
                notes = o.str("notes"),
                status = cleanStatus,
                startedAtEpochMs = o.longVal("startedAtEpochMs", "started_at_epoch_ms", default = 0L),
                expiresAtEpochMs = o.longVal("expiresAtEpochMs", "expires_at_epoch_ms", default = 0L),
                adminNote = o.str("adminNote", "admin_note"),
                rejectionReason = o.str("rejectionReason", "rejection_reason"),
                cancellationReason = o.str("cancellationReason", "cancellation_reason"),
                renewalCount = o.intVal("renewalCount", "renewal_count", default = 0),
                createdAtText = o.str("createdAtText", "created_at_text", "created_at")
            )
        }.distinctByNormalizedId { it.id }

    fun encodeClubExecutiveRequests(list: List<ClubExecutiveRequest>): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply {
            list.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("clubId", r.clubId)
                    put("clubTitle", r.clubTitle)
                    put("requestKind", r.requestKind)
                    put("userId", r.userId)
                    put("userName", r.userName)
                    put("phone", r.phone)
                    put("title", r.title)
                    put("preferredVenueCity", r.preferredVenueCity)
                    put("equipmentNeeds", r.equipmentNeeds)
                    put("needsFilming", r.needsFilming)
                    put("description", r.description)
                    put("status", r.status)
                    put("adminNote", r.adminNote)
                    put("createdAtText", r.createdAtText)
                    put("spaceType", r.spaceType)
                    put("ensembleName", r.ensembleName)
                    put("groupMembersSummary", r.groupMembersSummary)
                    put("neededInstruments", r.neededInstruments)
                    put("trainingSupportNote", r.trainingSupportNote)
                    put("hallAssignment", r.hallAssignment)
                    put("scheduledDateTimeText", r.scheduledDateTimeText)
                    put("publishedVideoMediaId", r.publishedVideoMediaId)
                    put("publishedVideoUrl", r.publishedVideoUrl)
                })
            }
        })
    }

    fun mapClubExecutiveRequests(obj: JSONObject?): List<ClubExecutiveRequest> =
        mapArray(extractItemsArray(obj, "items", "requests")) { o ->
            ClubExecutiveRequest(
                id = o.str("id").trim(),
                clubId = o.str("clubId", "club_id").trim(),
                clubTitle = o.str("clubTitle", "club_title"),
                requestKind = o.strNonBlank("requestKind", "request_kind", default = "EXECUTION"),
                userId = o.str("userId", "user_id").trim(),
                userName = o.str("userName", "user_name"),
                phone = o.str("phone"),
                title = o.str("title"),
                preferredVenueCity = o.str("preferredVenueCity", "preferred_venue_city"),
                equipmentNeeds = o.str("equipmentNeeds", "equipment_needs"),
                needsFilming = o.bool("needsFilming", "needs_filming", default = false),
                description = o.str("description"),
                status = o.strNonBlank("status", default = "NEW"),
                adminNote = o.str("adminNote", "admin_note"),
                createdAtText = o.str("createdAtText", "created_at_text", "created_at"),
                spaceType = o.strNonBlank("spaceType", "space_type", default = "CLUB"),
                ensembleName = o.str("ensembleName", "ensemble_name"),
                groupMembersSummary = o.str("groupMembersSummary", "group_members_summary"),
                neededInstruments = o.str("neededInstruments", "needed_instruments"),
                trainingSupportNote = o.str("trainingSupportNote", "training_support_note"),
                hallAssignment = o.str("hallAssignment", "hall_assignment"),
                scheduledDateTimeText = o.str("scheduledDateTimeText", "scheduled_date_time_text"),
                publishedVideoMediaId = o.str("publishedVideoMediaId", "published_video_media_id"),
                publishedVideoUrl = o.str("publishedVideoUrl", "published_video_url")
            )
        }.distinctByNormalizedId { it.id }

    fun encodeManagedHallBanners(list: List<ManagedHallBanner>): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply {
            list.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("title", b.title)
                    put("bannerImageUrl", b.bannerImageUrl)
                    put("description", b.description)
                    put("eventDateTimeText", b.eventDateTimeText)
                    put("ticketUrl", b.ticketUrl)
                    put("address", b.address)
                    put("active", b.active)
                    put("sortOrder", b.sortOrder)
                })
            }
        })
    }

    fun mapManagedHallBanners(obj: JSONObject?): List<ManagedHallBanner> =
        mapArray(extractItemsArray(obj, "items", "halls", "banners")) { o ->
            ManagedHallBanner(
                id = o.str("id").trim(),
                title = o.str("title"),
                bannerImageUrl = o.str("bannerImageUrl", "banner_image_url"),
                description = o.str("description"),
                eventDateTimeText = o.str("eventDateTimeText", "event_date_time_text"),
                ticketUrl = o.str("ticketUrl", "ticket_url"),
                address = o.str("address"),
                active = o.bool("active", default = false),
                sortOrder = o.longVal("sortOrder", "sort_order", default = 0L)
            )
        }.distinctByNormalizedId { it.id }

    fun encodeBtmoShowcaseConfig(cfg: BtmoShowcaseConfig): JSONObject = JSONObject().apply {
        put("conceptText", cfg.conceptText)
        put("goldenAngelsText", cfg.goldenAngelsText)
        put("colorfulText", cfg.colorfulText)
        put("goalsAndStructureText", cfg.goalsAndStructureText)
        put("introVideoTitle", cfg.introVideoTitle)
        put("introVideoUrl", cfg.introVideoUrl)
        put("introVideoCoverUrl", cfg.introVideoCoverUrl)
        put("introCardVideoUrl", cfg.introCardVideoUrl)
        put("introCardCoverUrl", cfg.introCardCoverUrl)
        put("hybridEducationVideoUrl", cfg.hybridEducationVideoUrl)
        put("hybridEducationCoverUrl", cfg.hybridEducationCoverUrl)
        put("colorfulAngelsVideoUrl", cfg.colorfulAngelsVideoUrl)
        put("colorfulAngelsCoverUrl", cfg.colorfulAngelsCoverUrl)
        put("departureVideoUrl", cfg.departureVideoUrl)
        put("departureCoverUrl", cfg.departureCoverUrl)
        put("orgStudentVideoUrl", cfg.orgStudentVideoUrl)
        put("orgStudentCoverUrl", cfg.orgStudentCoverUrl)
        put("orgUniversityVideoUrl", cfg.orgUniversityVideoUrl)
        put("orgUniversityCoverUrl", cfg.orgUniversityCoverUrl)
        put("orgCivicVideoUrl", cfg.orgCivicVideoUrl)
        put("orgCivicCoverUrl", cfg.orgCivicCoverUrl)
        put("orgMusiciansVideoUrl", cfg.orgMusiciansVideoUrl)
        put("orgMusiciansCoverUrl", cfg.orgMusiciansCoverUrl)
        put("orgIndependentVideoUrl", cfg.orgIndependentVideoUrl)
        put("orgIndependentCoverUrl", cfg.orgIndependentCoverUrl)
        put("updatedAtText", cfg.updatedAtText)
    }

    fun mapBtmoShowcaseConfig(obj: JSONObject?): BtmoShowcaseConfig? {
        if (obj == null) return null
        return BtmoShowcaseConfig(
            conceptText = obj.str("conceptText", "concept_text"),
            goldenAngelsText = obj.str("goldenAngelsText", "golden_angels_text"),
            colorfulText = obj.str("colorfulText", "colorful_text"),
            goalsAndStructureText = obj.str("goalsAndStructureText", "goals_and_structure_text"),
            introVideoTitle = obj.str("introVideoTitle", "intro_video_title"),
            introVideoUrl = obj.str("introVideoUrl", "intro_video_url"),
            introVideoCoverUrl = obj.str("introVideoCoverUrl", "intro_video_cover_url"),
            introCardVideoUrl = obj.str("introCardVideoUrl", "intro_card_video_url"),
            introCardCoverUrl = obj.str("introCardCoverUrl", "intro_card_cover_url"),
            hybridEducationVideoUrl = obj.str("hybridEducationVideoUrl", "hybrid_education_video_url"),
            hybridEducationCoverUrl = obj.str("hybridEducationCoverUrl", "hybrid_education_cover_url"),
            colorfulAngelsVideoUrl = obj.str("colorfulAngelsVideoUrl", "colorful_angels_video_url"),
            colorfulAngelsCoverUrl = obj.str("colorfulAngelsCoverUrl", "colorful_angels_cover_url"),
            departureVideoUrl = obj.str("departureVideoUrl", "departure_video_url"),
            departureCoverUrl = obj.str("departureCoverUrl", "departure_cover_url"),
            orgStudentVideoUrl = obj.str("orgStudentVideoUrl", "org_student_video_url"),
            orgStudentCoverUrl = obj.str("orgStudentCoverUrl", "org_student_cover_url"),
            orgUniversityVideoUrl = obj.str("orgUniversityVideoUrl", "org_university_video_url"),
            orgUniversityCoverUrl = obj.str("orgUniversityCoverUrl", "org_university_cover_url"),
            orgCivicVideoUrl = obj.str("orgCivicVideoUrl", "org_civic_video_url"),
            orgCivicCoverUrl = obj.str("orgCivicCoverUrl", "org_civic_cover_url"),
            orgMusiciansVideoUrl = obj.str("orgMusiciansVideoUrl", "org_musicians_video_url"),
            orgMusiciansCoverUrl = obj.str("orgMusiciansCoverUrl", "org_musicians_cover_url"),
            orgIndependentVideoUrl = obj.str("orgIndependentVideoUrl", "org_independent_video_url"),
            orgIndependentCoverUrl = obj.str("orgIndependentCoverUrl", "org_independent_cover_url"),
            updatedAtText = obj.str("updatedAtText", "updated_at_text")
        )
    }

    fun encodeBargRizanArchiveVideos(list: List<BargRizanArchiveVideo>): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply {
            list.forEach { v ->
                put(JSONObject().apply {
                    put("id", v.id)
                    put("title", v.title)
                    put("description", v.description)
                    put("videoUrl", v.videoUrl)
                    put("coverUrl", v.coverUrl)
                    put("published", v.published)
                    put("sortOrder", v.sortOrder)
                    put("createdAtText", v.createdAtText)
                    if (v.publishedAtMs > 0L) put("publishedAtMs", v.publishedAtMs)
                    if (v.viewCount > 0L) put("viewCount", v.viewCount)
                })
            }
        })
    }

    fun mapBargRizanArchiveVideos(obj: JSONObject?): List<BargRizanArchiveVideo> =
        mapArray(extractItemsArray(obj, "items", "videos")) { o ->
            val id = o.str("id").trim()
            val explicitTs = o.longVal("publishedAtMs", "published_at_ms", default = 0L)
                .takeIf { it > 0L }
                ?: o.longVal("createdAtMs", "created_at_ms", default = 0L)
            val resolvedTs = if (explicitTs > 0L) {
                explicitTs
            } else {
                val iso = o.str("createdAt", "created_at", "publishedAt", "published_at")
                val parsed = com.example.data.model.BargRizanVideoSorter.parseIsoEpochMs(iso)
                if (parsed > 0L) parsed else com.example.data.model.BargRizanVideoSorter.extractEpochFromId(id)
            }
            BargRizanArchiveVideo(
                id = id,
                title = o.str("title"),
                description = o.str("description"),
                videoUrl = o.str("videoUrl", "video_url"),
                coverUrl = o.str("coverUrl", "cover_url"),
                published = o.bool("published", default = true),
                sortOrder = o.longVal("sortOrder", "sort_order", default = 0L),
                createdAtText = o.str("createdAtText", "created_at_text", "created_at"),
                publishedAtMs = resolvedTs,
                viewCount = o.longVal("viewCount", "view_count", default = 0L).coerceAtLeast(0L),
                likesCount = o.intVal("likesCount", "likes_count", default = 0).coerceAtLeast(0),
                commentsCount = o.intVal("commentsCount", "comments_count", default = 0).coerceAtLeast(0),
                likedByMe = o.bool("likedByMe", "liked_by_me", default = false)
            )
        }.distinctByNormalizedId { it.id }

    fun encodeChairMetaConfigs(list: List<ChairMetaConfig>): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply {
            list.forEach { cm ->
                put(JSONObject().apply {
                    put("chairId", cm.chairId)
                    put("agreeCount", cm.agreeCount)
                    put("disagreeCount", cm.disagreeCount)
                    put("speakers", JSONArray().apply {
                        cm.speakers.forEach { sp ->
                            put(JSONObject().apply {
                                put("id", sp.id)
                                put("name", sp.name)
                                put("info", sp.info)
                                put("photoUrl", sp.photoUrl)
                            })
                        }
                    })
                })
            }
        })
    }

    fun mapChairMetaConfigs(obj: JSONObject?): List<ChairMetaConfig> =
        mapArray(extractItemsArray(obj, "items", "chairs")) { o ->
            ChairMetaConfig(
                chairId = o.str("chairId", "chair_id").trim(),
                speakers = mapChairSpeakerList(o.optJSONArray("speakers")),
                agreeCount = o.intVal("agreeCount", "agree_count", default = 0),
                disagreeCount = o.intVal("disagreeCount", "disagree_count", default = 0)
            )
        }.distinctByNormalizedId { it.chairId }

    fun encodeEventBannerConfigs(list: List<EventBannerConfig>): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply {
            list.forEach { b ->
                put(JSONObject().apply {
                    put("eventKey", b.eventKey)
                    put("headline", b.headline)
                    put("subtitle", b.subtitle)
                    put("imageUrl", b.imageUrl)
                    put("badgeText", b.badgeText)
                    put("ctaText", b.ctaText)
                    put("descriptionOverride", b.descriptionOverride)
                    put("pageTitle", b.pageTitle)
                    put("extraDescription", b.extraDescription)
                    put("announcementText", b.announcementText)
                    put("accordionTitle", b.accordionTitle)
                    put("buttonLabels", JSONObject().apply {
                        b.buttonLabels.forEach { (k, v) -> put(k, v) }
                    })
                    put("sectionOrder", JSONArray().apply {
                        b.sectionOrder.forEach { put(it) }
                    })
                    put("disabledSections", JSONArray().apply {
                        b.disabledSections.forEach { put(it) }
                    })
                    put("customSections", JSONArray().apply {
                        b.customSections.forEach { c ->
                            put(JSONObject().apply {
                                put("id", c.id)
                                put("title", c.title)
                                put("subtitle", c.subtitle)
                                put("body", c.body)
                                put("imageUrl", c.imageUrl)
                                put("buttonLabel", c.buttonLabel)
                                put("enabled", c.enabled)
                                put("order", c.order)
                            })
                        }
                    })
                    put("active", b.active)
                })
            }
        })
    }

    fun mapEventBannerConfigs(obj: JSONObject?): List<EventBannerConfig> =
        mapArray(extractItemsArray(obj, "items", "banners")) { o ->
            val btnMap = buildMap<String, String> {
                val bm = o.optJSONObject("buttonLabels")
                if (bm != null) {
                    val ks = bm.keys()
                    while (ks.hasNext()) {
                        val k = ks.next()
                        val v = bm.optString(k)
                        if (v.isNotBlank()) put(k, v)
                    }
                }
            }
            val secOrder = buildList {
                val arr = o.optJSONArray("sectionOrder")
                if (arr != null) for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
            }
            val disabledSecs = buildList {
                val arr = o.optJSONArray("disabledSections")
                if (arr != null) for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
            }
            val customBlocks = mapArray(o.optJSONArray("customSections")) { c ->
                com.example.data.model.EventCustomContentBlock(
                    id = c.str("id"),
                    title = c.str("title"),
                    subtitle = c.str("subtitle"),
                    body = c.str("body"),
                    imageUrl = c.str("imageUrl", "image_url"),
                    buttonLabel = c.str("buttonLabel", "button_label"),
                    enabled = c.bool("enabled", default = true),
                    order = c.intVal("order", default = 0)
                )
            }
            EventBannerConfig(
                eventKey = o.str("eventKey", "event_key").trim(),
                headline = o.str("headline"),
                subtitle = o.str("subtitle"),
                imageUrl = o.str("imageUrl", "image_url"),
                badgeText = o.str("badgeText", "badge_text"),
                ctaText = o.str("ctaText", "cta_text"),
                descriptionOverride = o.str("descriptionOverride", "description_override"),
                pageTitle = o.str("pageTitle", "page_title"),
                extraDescription = o.str("extraDescription", "extra_description"),
                announcementText = o.str("announcementText", "announcement_text"),
                accordionTitle = o.str("accordionTitle", "accordion_title"),
                buttonLabels = btnMap,
                sectionOrder = secOrder,
                disabledSections = disabledSecs,
                customSections = customBlocks,
                active = o.bool("active", default = true)
            )
        }.distinctByNormalizedId { it.eventKey }

    fun encodeEventCalendarEntries(list: List<EventCalendarEntry>): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply {
            list.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("eventKey", e.eventKey)
                    put("jalaliYear", e.jalaliYear)
                    put("jalaliMonth", e.jalaliMonth)
                    put("jalaliDay", e.jalaliDay)
                    put("title", e.title)
                    put("description", e.description)
                    put("timeText", e.timeText)
                    put("endTimeText", e.endTimeText)
                    put("location", e.location)
                    put("exactAddress", e.exactAddress)
                    put("extraInfo", e.extraInfo)
                    put("bannerImageUrl", e.bannerImageUrl)
                    put("active", e.active)
                })
            }
        })
    }

    fun mapEventCalendarEntries(obj: JSONObject?): List<EventCalendarEntry> =
        mapArray(extractItemsArray(obj, "items", "entries")) { o ->
            EventCalendarEntry(
                id = o.str("id").trim(),
                eventKey = o.str("eventKey", "event_key").trim(),
                jalaliYear = o.intVal("jalaliYear", "jalali_year", default = 1405),
                jalaliMonth = o.intVal("jalaliMonth", "jalali_month", default = 1),
                jalaliDay = o.intVal("jalaliDay", "jalali_day", default = 1),
                title = o.str("title"),
                description = o.str("description"),
                timeText = o.str("timeText", "time_text"),
                endTimeText = o.str("endTimeText", "end_time_text"),
                location = o.str("location"),
                exactAddress = o.str("exactAddress", "exact_address"),
                extraInfo = o.str("extraInfo", "extra_info"),
                bannerImageUrl = o.str("bannerImageUrl", "banner_image_url"),
                active = o.bool("active", default = true)
            )
        }.distinctByNormalizedId { it.id }

    fun encodeDebateTopicConfig(cfg: DebateTopicConfig): JSONObject = JSONObject().apply {
        put("chairId", cfg.chairId)
        put("title", cfg.title)
        put("viewpointTitle", cfg.viewpointTitle)
        put("viewpointText", cfg.viewpointText)
        put("agreeTeamName", cfg.agreeTeamName)
        put("opposeTeamName", cfg.opposeTeamName)
        put("scheduleText", cfg.scheduleText)
        put("judgesSummary", cfg.judgesSummary)
        put("status", cfg.status)
        put("winnerSide", cfg.winnerSide)
        put("finalResultText", cfg.finalResultText)
        put("active", cfg.active)
    }

    fun mapDebateTopicConfig(obj: JSONObject?): DebateTopicConfig? {
        if (obj == null) return null
        val d = DebateTopicConfig()
        return DebateTopicConfig(
            chairId = obj.strNonBlank("chairId", "chair_id", default = d.chairId),
            title = obj.strNonBlank("title", default = d.title),
            viewpointTitle = obj.str("viewpointTitle", "viewpoint_title"),
            viewpointText = obj.str("viewpointText", "viewpoint_text"),
            agreeTeamName = obj.strNonBlank("agreeTeamName", "agree_team_name", default = d.agreeTeamName),
            opposeTeamName = obj.strNonBlank("opposeTeamName", "oppose_team_name", default = d.opposeTeamName),
            scheduleText = obj.str("scheduleText", "schedule_text"),
            judgesSummary = obj.str("judgesSummary", "judges_summary"),
            status = obj.strNonBlank("status", default = d.status),
            winnerSide = obj.str("winnerSide", "winner_side"),
            finalResultText = obj.str("finalResultText", "final_result_text"),
            active = obj.bool("active", default = true)
        )
    }

    fun encodeDebateParticipants(list: List<DebateParticipantRecord>): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply {
            list.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("chairId", p.chairId)
                    put("userId", p.userId)
                    put("fullName", p.fullName)
                    put("phone", p.phone)
                    put("side", p.side)
                    put("participationKind", p.participationKind)
                    put("debaterSubRole", p.debaterSubRole)
                    put("teamName", p.teamName)
                    put("statement", p.statement)
                    put("statusKey", p.statusKey)
                    put("adminNote", p.adminNote)
                    put("createdAtText", p.createdAtText)
                })
            }
        })
    }

    fun mapDebateParticipants(obj: JSONObject?): List<DebateParticipantRecord> =
        mapArray(extractItemsArray(obj, "items", "participants")) { o ->
            DebateParticipantRecord(
                id = o.str("id").trim(),
                chairId = o.strNonBlank("chairId", "chair_id", default = "debate_main"),
                userId = o.str("userId", "user_id"),
                fullName = o.str("fullName", "full_name"),
                phone = o.str("phone"),
                side = o.strNonBlank("side", default = "AGREE"),
                participationKind = o.strNonBlank("participationKind", "participation_kind", default = "VOTER"),
                debaterSubRole = o.str("debaterSubRole", "debater_sub_role"),
                teamName = o.str("teamName", "team_name"),
                statement = o.str("statement"),
                statusKey = EventApplicationStatus.fromKey(o.strNonBlank("statusKey", "status_key", default = EventApplicationStatus.PENDING.key)).key,
                adminNote = o.str("adminNote", "admin_note"),
                createdAtText = o.str("createdAtText", "created_at_text", "created_at")
            )
        }.distinctByNormalizedId { it.id }

    fun encodeOunBaManViewpoints(list: List<OunBaManViewpoint>): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply {
            list.forEach { v ->
                put(JSONObject().apply {
                    put("id", v.id)
                    put("authorUserId", v.authorUserId)
                    put("authorName", v.authorName)
                    put("authorPhone", v.authorPhone)
                    put("title", v.title)
                    put("statement", v.statement)
                    put("approved", !v.isHidden)
                    put("visibility", if (v.isHidden) "HIDDEN" else "VISIBLE")
                    put("createdAtText", v.createdAtText)
                    put("createdAtMs", v.createdAtMs)
                    put("updatedAtMs", v.updatedAtMs)
                    v.adminReply?.let { r ->
                        put("adminReply", JSONObject().apply {
                            put("text", r.text)
                            put("adminName", r.adminName)
                            put("adminUsername", r.adminUsername)
                            put("createdAtMs", r.createdAtMs)
                            put("updatedAtMs", r.updatedAtMs)
                        })
                    }
                })
            }
        })
    }

    fun mapOunBaManViewpoints(obj: JSONObject?): List<OunBaManViewpoint> =
        mapArray(extractItemsArray(obj, "items", "viewpoints")) { o ->
            val rawVis = o.str("visibility").uppercase()
            val approved = o.bool("approved", default = rawVis != "HIDDEN")
            val vis = if (rawVis == "HIDDEN" || !approved) "HIDDEN" else "VISIBLE"
            val replyObj = o.optJSONObject("adminReply")
            val reply = if (replyObj != null && replyObj.optString("text", "").isNotBlank()) {
                OunBaManAdminReply(
                    text = replyObj.optString("text", ""),
                    adminName = replyObj.optString("adminName", "مدیریت پویش اون با من"),
                    adminUsername = replyObj.optString("adminUsername", ""),
                    createdAtMs = replyObj.optLong("createdAtMs", 0L),
                    updatedAtMs = replyObj.optLong("updatedAtMs", 0L)
                )
            } else null
            OunBaManViewpoint(
                id = o.str("id").trim(),
                authorUserId = o.str("authorUserId", "author_user_id"),
                authorName = o.str("authorName", "author_name"),
                authorPhone = o.str("authorPhone", "author_phone"),
                title = o.str("title"),
                statement = o.str("statement"),
                approved = vis == "VISIBLE",
                visibility = vis,
                createdAtText = o.str("createdAtText", "created_at_text", "created_at"),
                createdAtMs = o.longVal("createdAtMs", "created_at_ms", default = 0L),
                updatedAtMs = o.longVal("updatedAtMs", "updated_at_ms", default = 0L),
                adminReply = reply
            )
        }.distinctByNormalizedId { it.id }

    fun encodeOunBaManNeeds(list: List<OunBaManNeedItem>): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply {
            list.forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id)
                    put("title", n.title)
                    put("city", n.city)
                    put("category", n.category)
                    put("description", n.description)
                    put("requiredSkills", n.requiredSkills)
                    put("requiredEquipment", n.requiredEquipment)
                    put("opportunities", n.opportunities)
                    put("additionalInfo", n.additionalInfo)
                    put("participationRequirements", n.participationRequirements)
                    put("contactPhone", n.contactPhone)
                    put("externalLink", n.externalLink)
                    put("imageUrls", JSONArray().apply { n.imageUrls.forEach { put(it) } })
                    put("videoUrl", n.videoUrl)
                    put("isBandRequirement", n.isBandRequirement)
                    put("totalCapacity", n.totalCapacity)
                    put("registeredCount", n.registeredCount)
                    put("campaignStatusKey", n.parsedCampaignStatus.key)
                    put("statusKey", n.statusKey)
                    put("responsibleUserId", n.responsibleUserId)
                    put("responsibleName", n.responsibleName)
                    put("responsiblePhone", n.responsiblePhone)
                    put("acceptanceNote", n.acceptanceNote)
                    put("adminNotes", n.adminNotes)
                    put("sortOrder", n.sortOrder)
                    put("active", n.active)
                })
            }
        })
    }

    fun mapOunBaManNeeds(obj: JSONObject?): List<OunBaManNeedItem> =
        mapArray(extractItemsArray(obj, "items", "needs")) { o ->
            val rawCampaignStatus = o.str("campaignStatusKey", "campaign_status_key", "statusKey", "status_key")
            val parsedStatus = OunBaManCampaignStatus.fromKey(rawCampaignStatus)
            val isActive = o.bool("active", default = parsedStatus != OunBaManCampaignStatus.HIDDEN)
            OunBaManNeedItem(
                id = o.str("id").trim(),
                title = o.str("title"),
                city = o.strNonBlank("city", default = "کرمانشاه"),
                category = o.strNonBlank("category", default = "نیازمندی موسیقی"),
                description = o.str("description"),
                requiredSkills = o.str("requiredSkills", "required_skills"),
                requiredEquipment = o.str("requiredEquipment", "required_equipment"),
                opportunities = o.str("opportunities"),
                additionalInfo = o.str("additionalInfo", "additional_info"),
                participationRequirements = o.str("participationRequirements", "participation_requirements"),
                contactPhone = o.str("contactPhone", "contact_phone"),
                externalLink = o.str("externalLink", "external_link"),
                imageUrls = o.strList("imageUrls"),
                videoUrl = o.str("videoUrl", "video_url"),
                isBandRequirement = o.bool("isBandRequirement", "is_band_requirement", default = false),
                totalCapacity = o.intVal("totalCapacity", "total_capacity", default = 0).coerceAtLeast(0),
                registeredCount = o.intVal("registeredCount", "registered_count", default = 0).coerceAtLeast(0),
                campaignStatusKey = if (!isActive) OunBaManCampaignStatus.HIDDEN.key else parsedStatus.key,
                statusKey = OunBaManNeedStatus.fromKey(o.strNonBlank("statusKey", "status_key", default = OunBaManNeedStatus.OPEN.key)).key,
                responsibleUserId = o.str("responsibleUserId", "responsible_user_id"),
                responsibleName = o.str("responsibleName", "responsible_name"),
                responsiblePhone = o.str("responsiblePhone", "responsible_phone"),
                acceptanceNote = o.str("acceptanceNote", "acceptance_note"),
                adminNotes = o.str("adminNotes", "admin_notes"),
                sortOrder = o.longVal("sortOrder", "sort_order", default = 1L),
                active = isActive && parsedStatus != OunBaManCampaignStatus.HIDDEN,
                createdAtMs = o.longVal("createdAtMs", "created_at_ms", default = 0L),
                updatedAtMs = o.longVal("updatedAtMs", "updated_at_ms", default = 0L)
            )
        }.distinctByNormalizedId { it.id }

    fun encodeEventRegistrations(list: List<EventRegistrationApplication>): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply {
            list.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("eventKey", r.eventKey)
                    put("eventTitle", r.eventTitle)
                    put("participationRoleKey", r.participationRoleKey)
                    put("participationRoleLabel", r.participationRoleLabel)
                    put("applicantUserId", r.applicantUserId)
                    put("applicantName", r.applicantName)
                    put("phone", r.phone)
                    put("city", r.city)
                    put("instrumentOrSkill", r.instrumentOrSkill)
                    put("ensembleName", r.ensembleName)
                    put("ensembleMemberCount", r.ensembleMemberCount)
                    put("debaterSubRole", r.debaterSubRole)
                    put("relatedNeedId", r.relatedNeedId)
                    put("relatedNeedTitle", r.relatedNeedTitle)
                    put("selectedDateLabel", r.selectedDateLabel)
                    put("notes", r.notes)
                    put("statusKey", r.statusKey)
                    put("adminNotes", r.adminNotes)
                    put("submittedAtText", r.submittedAtText)
                    put("createdAtEpochMs", r.createdAtEpochMs)
                })
            }
        })
    }

    fun mapEventRegistrations(obj: JSONObject?): List<EventRegistrationApplication> =
        mapArray(extractItemsArray(obj, "items", "registrations")) { o ->
            EventRegistrationApplication(
                id = o.str("id").trim(),
                eventKey = o.str("eventKey", "event_key"),
                eventTitle = o.str("eventTitle", "event_title"),
                participationRoleKey = o.str("participationRoleKey", "participation_role_key"),
                participationRoleLabel = o.str("participationRoleLabel", "participation_role_label"),
                applicantUserId = o.str("applicantUserId", "applicant_user_id"),
                applicantName = o.str("applicantName", "applicant_name"),
                phone = o.str("phone"),
                city = o.strNonBlank("city", default = "کرمانشاه"),
                instrumentOrSkill = o.str("instrumentOrSkill", "instrument_or_skill"),
                ensembleName = o.str("ensembleName", "ensemble_name"),
                ensembleMemberCount = o.str("ensembleMemberCount", "ensemble_member_count"),
                debaterSubRole = o.str("debaterSubRole", "debater_sub_role"),
                relatedNeedId = o.str("relatedNeedId", "related_need_id"),
                relatedNeedTitle = o.str("relatedNeedTitle", "related_need_title"),
                selectedDateLabel = o.str("selectedDateLabel", "selected_date_label"),
                notes = o.str("notes"),
                statusKey = EventApplicationStatus.fromKey(o.strNonBlank("statusKey", "status_key", default = EventApplicationStatus.PENDING.key)).key,
                adminNotes = o.str("adminNotes", "admin_notes"),
                submittedAtText = o.str("submittedAtText", "submitted_at_text"),
                createdAtEpochMs = o.longVal("createdAtEpochMs", "created_at_epoch_ms", default = 0L)
            )
        }.distinctByNormalizedId { it.id }
}
