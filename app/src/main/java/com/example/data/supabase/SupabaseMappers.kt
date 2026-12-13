package com.example.data.supabase

import com.example.data.model.AdminAuditLog
import com.example.data.model.AppNotification
import com.example.data.model.AppUser
import com.example.data.model.BargRizanComment
import com.example.data.model.BargRizanMonthlyEntry
import com.example.data.model.BlockedUser
import com.example.data.model.Campaign
import com.example.data.model.CampaignRequirementsCodec
import com.example.data.model.CategoryNode
import com.example.data.model.ChairRegistration
import com.example.data.model.ChatMessage
import com.example.data.model.ChatReport
import com.example.data.model.ChatRoom
import com.example.data.model.ClubPublicProgram
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.CountdownScope
import com.example.data.model.ElevatorFloor
import com.example.data.model.EventCategory
import com.example.data.model.EventCountdownTimer
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.ExternalLink
import com.example.data.model.FreeThinkingChair
import com.example.data.model.GenreClub
import com.example.data.model.GroupProductionRequest
import com.example.data.model.HomeEventsDisplayConfig
import com.example.data.model.InstrumentHouse
import com.example.data.model.InternalBanner
import com.example.data.model.MediaItem
import com.example.data.model.MusicClinicProblemAxis
import com.example.data.model.MusicEvent
import com.example.data.model.TimerDisplayPlacement
import com.example.data.model.NewsCategory
import com.example.data.model.NewsComment
import com.example.data.model.NewsPost
import com.example.data.model.NotableMember
import com.example.data.model.NotableMemberSector
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.OunBaManBranchConfig
import com.example.data.model.OunBaManConfig
import com.example.data.model.PositionConfig
import com.example.data.model.ProductItem
import com.example.data.model.RegistrationFormConfig
import com.example.data.model.RequestStatusHistoryEntry
import com.example.data.model.RegistrationFormField
import com.example.data.model.SocialLinkItem
import com.example.data.model.Store
import com.example.data.model.SuggestionCategory
import com.example.data.model.SuggestionItem
import com.example.data.model.SuggestionStatus
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.data.model.UserRequest
import com.example.data.model.Venue
import com.example.data.model.Workshop
import com.example.data.model.distinctByNormalizedId
import com.example.data.model.normalizeOunBaManHeroTitle
import org.json.JSONArray
import org.json.JSONObject

object SupabaseMappers {

    private fun JSONObject.str(vararg keys: String, default: String = ""): String {
        for (key in keys) {
            if (!has(key) || isNull(key)) continue
            val value = optString(key, "")
            if (value.isNotBlank() && !value.equals("null", ignoreCase = true)) return value
        }
        return default
    }

    private fun JSONObject.bool(vararg keys: String, default: Boolean = false): Boolean {
        for (key in keys) {
            if (!has(key) || isNull(key)) continue
            return optBoolean(key, default)
        }
        return default
    }

    private fun JSONObject.num(vararg keys: String, default: Long = 0L): Long {
        for (key in keys) {
            if (!has(key) || isNull(key)) continue
            return optLong(key, default)
        }
        return default
    }

    private fun JSONObject.strList(vararg keys: String): List<String> {
        for (key in keys) {
            val arr = optJSONArray(key) ?: continue
            return buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i, "")
                    if (v.isNotBlank() && !v.equals("null", ignoreCase = true)) add(v)
                }
            }
        }
        return emptyList()
    }

    private inline fun <T> mapArray(arr: JSONArray, mapper: (JSONObject) -> T): List<T> =
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(mapper(obj))
            }
        }

    fun mapOrganizations(arr: JSONArray): List<OrganizationItem> = mapArray(arr) { o ->
        OrganizationItem(
            id = o.str("id"),
            name = o.str("name"),
            shortTitle = o.str("short_title", "shortTitle"),
            categoryType = o.str("category_type", "categoryType", default = "انجمن"),
            description = o.str("description"),
            services = o.str("services"),
            activities = o.str("activities"),
            contactInfo = o.str("contact_info", "contactInfo"),
            membershipLink = o.str("membership_link", "membershipLink"),
            imageUrl = o.str("image_url", "imageUrl"),
            sectorKey = o.str("sector_key", "sectorKey"),
            sortOrder = o.num("sort_order", "sortOrder"),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapHouses(arr: JSONArray): List<InstrumentHouse> = mapArray(arr) { o ->
        InstrumentHouse(
            id = o.str("id"),
            name = o.str("name"),
            instrumentName = o.str("instrument_name", "instrumentName"),
            description = o.str("description"),
            internalSpaceNote = o.str("internal_space_note", "internalSpaceNote"),
            coordinatorInfo = o.str("coordinator_info", "coordinatorInfo"),
            imageUrl = o.str("image_url", "imageUrl"),
            sortOrder = o.num("sort_order", "sortOrder"),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapClubs(arr: JSONArray): List<GenreClub> = mapArray(arr) { o ->
        GenreClub(
            id = o.str("id"),
            name = o.str("name"),
            genreName = o.str("genre_name", "genreName"),
            description = o.str("description"),
            internalSpaceNote = o.str("internal_space_note", "internalSpaceNote"),
            coordinatorInfo = o.str("coordinator_info", "coordinatorInfo"),
            imageUrl = o.str("image_url", "imageUrl"),
            sortOrder = o.num("sort_order", "sortOrder"),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapFloors(arr: JSONArray): List<ElevatorFloor> = mapArray(arr) { o ->
        ElevatorFloor(
            id = o.str("id"),
            floorNumber = o.num("floor_number", "floorNumber", default = 1L),
            title = o.str("title"),
            sectionName = o.str("section_name", "sectionName"),
            intro = o.str("intro"),
            services = o.str("services"),
            audience = o.str("audience"),
            routeKey = o.str("route_key", "routeKey", default = "HOME"),
            sortOrder = o.num("sort_order", "sortOrder"),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapPositions(arr: JSONArray): List<PositionConfig> = mapArray(arr) { o ->
        PositionConfig(
            id = o.str("id"),
            positionKey = o.str("position_key", "positionKey", default = "PUBLIC"),
            title = o.str("title"),
            subtitle = o.str("subtitle"),
            intro = o.str("intro"),
            conditions = o.str("conditions"),
            services = o.str("services"),
            imageUrl = o.str("image_url", "imageUrl"),
            sortOrder = o.num("sort_order", "sortOrder"),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapSocialLinks(arr: JSONArray): List<SocialLinkItem> = mapArray(arr) { o ->
        SocialLinkItem(
            id = o.str("id"),
            platform = o.str("platform"),
            title = o.str("title"),
            url = o.str("url"),
            iconKey = o.str("icon_key", "iconKey", default = "link"),
            sortOrder = o.num("sort_order", "sortOrder"),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapCategories(arr: JSONArray): List<CategoryNode> = mapArray(arr) { o ->
        val rawTitle = o.str("title")
        val normalizedTitle = if (rawTitle.contains("آرک موسیقی")) {
            rawTitle.replace("آرک موسیقی", "ARC MUSIC")
        } else rawTitle
        CategoryNode(
            id = o.str("id"),
            parentId = o.str("parent_id", "parentId"),
            sectionType = o.str("section_type", "sectionType", default = "CUSTOM"),
            title = normalizedTitle,
            slug = o.str("slug"),
            description = o.str("description"),
            imageUrl = o.str("image_url", "imageUrl"),
            sortOrder = o.num("sort_order", "sortOrder"),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapPages(arr: JSONArray): List<CmsPage> = mapArray(arr) { o ->
        CmsPage(
            id = o.str("id"),
            categoryId = o.str("category_id", "categoryId"),
            title = o.str("title"),
            content = o.str("content"),
            coverImage = o.str("cover_image", "coverImage"),
            status = o.str("status", default = "PUBLISHED"),
            sortOrder = o.num("sort_order", "sortOrder")
        )
    }.distinctByNormalizedId { it.id }

    fun mapMediaItems(arr: JSONArray): List<MediaItem> = mapArray(arr) { o ->
        MediaItem(
            id = o.str("id"),
            title = o.str("title"),
            description = o.str("description"),
            mediaType = o.str("media_type", "mediaType", default = "APARAT"),
            sourceUrl = o.str("source_url", "sourceUrl"),
            embedUrl = o.str("embed_url", "embedUrl"),
            thumbnailUrl = o.str("thumbnail_url", "thumbnailUrl"),
            duration = o.str("duration"),
            categoryId = o.str("category_id", "categoryId"),
            sourceSection = o.str("source_section", "sourceSection"),
            instrumentTag = o.str("instrument_tag", "instrumentTag"),
            genreTag = o.str("genre_tag", "genreTag"),
            viewCount = o.num("view_count", "viewCount"),
            approved = o.bool("approved", default = true),
            featured = o.bool("featured", default = false),
            active = o.bool("active", default = true),
            sortOrder = o.num("sort_order", "sortOrder")
        )
    }.distinctByNormalizedId { it.id }

    fun mapExternalLinks(arr: JSONArray): List<ExternalLink> = mapArray(arr) { o ->
        ExternalLink(
            id = o.str("id"),
            title = o.str("title"),
            url = o.str("url"),
            linkType = o.str("link_type", "linkType", default = "WEBSITE"),
            description = o.str("description"),
            categoryId = o.str("category_id", "categoryId"),
            imageUrl = o.str("image_url", "imageUrl"),
            openMode = o.str("open_mode", "openMode", default = "IN_APP"),
            publishDate = o.str("publish_date", "publishDate"),
            expiresAt = o.str("expires_at", "expiresAt"),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapEvents(arr: JSONArray): List<MusicEvent> = mapArray(arr) { o ->
        MusicEvent(
            id = o.str("id"),
            title = o.str("title"),
            description = o.str("description"),
            location = o.str("location"),
            dateText = o.str("date_text", "dateText"),
            timeText = o.str("time_text", "timeText"),
            artistsSummary = o.str("artists_summary", "artistsSummary"),
            imageUrl = o.str("image_url", "imageUrl"),
            registrationLink = o.str("registration_link", "registrationLink"),
            videoLink = o.str("video_link", "videoLink"),
            participantFormHint = o.str("participant_form_hint", "participantFormHint"),
            spectatorFormHint = o.str("spectator_form_hint", "spectatorFormHint"),
            status = EventLifecycleStatus.fromRaw(o.str("status", default = "PUBLISHED")).key,
            subtitle = o.str("subtitle"),
            shortDescription = o.str("short_description", "shortDescription"),
            categoryId = o.str("category_id", "categoryId", default = "cat_music_nights"),
            organizer = o.str("organizer"),
            organizationId = o.str("organization_id", "organizationId"),
            startEpochMs = o.num("start_epoch_ms", "startEpochMs"),
            endEpochMs = o.num("end_epoch_ms", "endEpochMs"),
            publishAtEpochMs = o.num("publish_at_epoch_ms", "publishAtEpochMs"),
            timezoneId = o.str("timezone_id", "timezoneId", default = "Asia/Tehran"),
            city = o.str("city", default = "کرمانشاه"),
            fullAddress = o.str("full_address", "fullAddress"),
            venueNotes = o.str("venue_notes", "venueNotes"),
            mapUrl = o.str("map_url", "mapUrl"),
            organizerPhone = o.str("organizer_phone", "organizerPhone"),
            supportPhone = o.str("support_phone", "supportPhone"),
            ticketUrl = o.str("ticket_url", "ticketUrl"),
            websiteUrl = o.str("website_url", "websiteUrl"),
            capacityText = o.str("capacity_text", "capacityText"),
            attendanceConditions = o.str("attendance_conditions", "attendanceConditions"),
            registrationEnabled = o.bool("registration_enabled", "registrationEnabled", default = true),
            galleryImages = o.strList("gallery_images", "galleryImages"),
            priorityOrder = o.num("priority_order", "priorityOrder"),
            featuredOnHome = o.bool("featured_on_home", "featuredOnHome", default = false),
            createdBy = o.str("created_by", "createdBy"),
            updatedBy = o.str("updated_by", "updatedBy")
        )
    }.distinctByNormalizedId { it.id }

    fun mapEventCategories(arr: JSONArray): List<EventCategory> = mapArray(arr) { o ->
        EventCategory(
            id = o.str("id"),
            title = o.str("title"),
            slug = o.str("slug"),
            description = o.str("description"),
            iconKey = o.str("icon_key", "iconKey", default = "music_note"),
            sortOrder = o.num("sort_order", "sortOrder"),
            active = o.bool("active", default = true)
        )
    }.filter { it.id.isNotBlank() && it.title.isNotBlank() }.distinctByNormalizedId { it.id }

    fun mapEventCategoriesFromConfig(obj: JSONObject?): List<EventCategory> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("categories") ?: return emptyList()
        return mapEventCategories(arr)
    }

    fun encodeEventCategoriesForConfig(list: List<EventCategory>): JSONObject {
        val arr = JSONArray()
        list.forEach { cat ->
            arr.put(
                JSONObject().apply {
                    put("id", cat.id)
                    put("title", cat.title)
                    put("slug", cat.slug)
                    put("description", cat.description)
                    put("iconKey", cat.iconKey)
                    put("sortOrder", cat.sortOrder)
                    put("active", cat.active)
                }
            )
        }
        return JSONObject().put("categories", arr)
    }

    fun mapHomeEventsDisplayConfig(obj: JSONObject?): HomeEventsDisplayConfig? {
        if (obj == null || obj.length() == 0) return null
        val defaultOrder = listOf("POSTER", "COUNTDOWN", "DESCRIPTION", "LOCATION", "ACTIONS")
        val order = obj.strList("infoBlockOrder", "info_block_order").ifEmpty { defaultOrder }
        return HomeEventsDisplayConfig(
            showHomeWidget = obj.bool("showHomeWidget", "show_home_widget", default = true),
            primaryEventId = obj.str("primaryEventId", "primary_event_id"),
            showPoster = obj.bool("showPoster", "show_poster", default = true),
            showShortDescription = obj.bool("showShortDescription", "show_short_description", default = true),
            showLocation = obj.bool("showLocation", "show_location", default = true),
            showTicketButton = obj.bool("showTicketButton", "show_ticket_button", default = true),
            showRegistrationButton = obj.bool("showRegistrationButton", "show_registration_button", default = true),
            showDetailsButton = obj.bool("showDetailsButton", "show_details_button", default = true),
            infoBlockOrder = order
        )
    }

    fun encodeHomeEventsDisplayConfig(config: HomeEventsDisplayConfig): JSONObject = JSONObject().apply {
        put("showHomeWidget", config.showHomeWidget)
        put("primaryEventId", config.primaryEventId)
        put("showPoster", config.showPoster)
        put("showShortDescription", config.showShortDescription)
        put("showLocation", config.showLocation)
        put("showTicketButton", config.showTicketButton)
        put("showRegistrationButton", config.showRegistrationButton)
        put("showDetailsButton", config.showDetailsButton)
        put("infoBlockOrder", JSONArray(config.infoBlockOrder))
    }

    fun mapWorkshops(arr: JSONArray): List<Workshop> = mapArray(arr) { o ->
        Workshop(
            id = o.str("id"),
            title = o.str("title"),
            instructor = o.str("instructor"),
            free = o.bool("free", default = true),
            priceText = o.str("price_text", "priceText"),
            dateText = o.str("date_text", "dateText"),
            timeText = o.str("time_text", "timeText"),
            location = o.str("location"),
            conditions = o.str("conditions"),
            description = o.str("description"),
            imageUrl = o.str("image_url", "imageUrl"),
            registrationLink = o.str("registration_link", "registrationLink"),
            linkedEventId = o.str("linked_event_id", "linkedEventId"),
            capacity = o.str("capacity"),
            categoryKey = o.str("category_key", "categoryKey", default = "general"),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapArtists(arr: JSONArray): List<com.example.data.model.Artist> = mapArray(arr) { o ->
        com.example.data.model.Artist(
            id = o.str("id"),
            categoryId = o.str("category_id", "categoryId"),
            name = o.str("name"),
            instrument = o.str("instrument"),
            biography = o.str("biography"),
            resume = o.str("resume"),
            imageUrl = o.str("image_url", "imageUrl"),
            aparatLink = o.str("aparat_link", "aparatLink"),
            socialLinks = o.str("social_links", "socialLinks"),
            contactInfo = o.str("contact_info", "contactInfo"),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapVenues(arr: JSONArray): List<Venue> = mapArray(arr) { o ->
        Venue(
            id = o.str("id"),
            venueType = o.str("venue_type", "venueType", default = "HALL"),
            genreKey = o.str("genre_key", "genreKey", default = "intro"),
            name = o.str("name"),
            activityType = o.str("activity_type", "activityType"),
            address = o.str("address"),
            phone = o.str("phone"),
            capacity = o.str("capacity"),
            styles = o.str("styles"),
            upcomingPrograms = o.str("upcoming_programs", "upcomingPrograms"),
            description = o.str("description"),
            imageUrl = o.str("image_url", "imageUrl"),
            registrationLink = o.str("registration_link", "registrationLink"),
            reservationLink = o.str("reservation_link", "reservationLink"),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapCampaigns(arr: JSONArray): List<Campaign> = mapArray(arr) { o ->
        val rawConditions = o.str("conditions")
        val (cleanConditions, decodedReqs, decodedVenues) =
            CampaignRequirementsCodec.decodeFromConditions(rawConditions)
        Campaign(
            id = o.str("id"),
            title = o.str("title"),
            colorCategory = o.str("color_category", "colorCategory", default = "RED"),
            ounBaMan = o.bool("oun_ba_man", "ounBaMan", default = false),
            summary = o.str("summary"),
            description = o.str("description"),
            goals = o.str("goals"),
            conditions = cleanConditions,
            imageUrl = o.str("image_url", "imageUrl"),
            startDate = o.str("start_date", "startDate"),
            endDate = o.str("end_date", "endDate"),
            registrationLink = o.str("registration_link", "registrationLink"),
            participationLink = o.str("participation_link", "participationLink"),
            contactInfo = o.str("contact_info", "contactInfo"),
            status = o.str("status", default = "ACTIVE"),
            requirements = decodedReqs,
            linkedVenueNames = decodedVenues
        )
    }.distinctByNormalizedId { it.id }

    fun mapStores(arr: JSONArray): List<Store> = mapArray(arr) { o ->
        Store(
            id = o.str("id"),
            name = o.str("name"),
            description = o.str("description"),
            logoUrl = o.str("logo_url", "logoUrl"),
            imageUrl = o.str("image_url", "imageUrl"),
            address = o.str("address"),
            phone = o.str("phone"),
            products = o.str("products"),
            services = o.str("services"),
            website = o.str("website"),
            socialLinks = o.str("social_links", "socialLinks"),
            active = o.bool("active", default = true)
        )
    }.distinctByNormalizedId { it.id }

    fun mapContactSettings(arr: JSONArray): ContactSettings? {
        val o = arr.optJSONObject(0) ?: return null
        return ContactSettings(
            id = o.str("id", default = "default"),
            academyName = o.str("academy_name", "academyName", default = "MOK | تشکل‌های موسیقی کرمانشاه"),
            teacherName = o.str("teacher_name", "teacherName"),
            primaryPhone = o.str("primary_phone", "primaryPhone", default = "+989183596901"),
            supportText = o.str("support_text", "supportText"),
            aboutText = o.str("about_text", "aboutText"),
            workingHours = o.str("working_hours", "workingHours"),
            address = o.str("address"),
            socialLinks = o.str("social_links", "socialLinks")
        )
    }

    fun mapStatusHistory(o: JSONObject): List<RequestStatusHistoryEntry> {
        val raw = o.opt("status_history") ?: o.opt("statusHistory")
        val arr = when (raw) {
            is JSONArray -> raw
            is String -> if (raw.trim().startsWith("[")) runCatching { JSONArray(raw) }.getOrNull() else null
            else -> null
        } ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val entry = arr.optJSONObject(i) ?: continue
                add(
                    RequestStatusHistoryEntry(
                        fromStatus = entry.str("fromStatus", "from_status"),
                        toStatus = entry.str("toStatus", "to_status"),
                        adminId = entry.str("adminId", "admin_id"),
                        adminRole = entry.str("adminRole", "admin_role"),
                        timestamp = entry.str("timestamp", "created_at"),
                        codeGenerated = entry.bool("codeGenerated", "code_generated", default = false),
                        note = entry.str("note")
                    )
                )
            }
        }
    }

    fun mapUserRequest(o: JSONObject): UserRequest = UserRequest(
        id = o.str("id"),
        userId = o.str("user_id", "userId"),
        userName = o.str("user_name", "userName"),
        phone = o.str("phone"),
        requestType = o.str("request_type", "requestType", default = "CONTACT"),
        targetTitle = o.str("target_title", "targetTitle"),
        description = o.str("description"),
        organizationId = o.str("organization_id", "organizationId"),
        participantRole = o.str("participant_role", "participantRole"),
        instrument = o.str("instrument"),
        ambassadorId = o.str("ambassador_id", "ambassadorId"),
        ambassadorName = o.str("ambassador_name", "ambassadorName"),
        status = o.str("status", default = "NEW"),
        assignedTo = o.str("assigned_to", "assignedTo"),
        reviewNotes = o.str("review_notes", "reviewNotes"),
        oneTimeCode = o.str("one_time_code", "oneTimeCode"),
        codeGeneratedAt = o.str("code_generated_at", "codeGeneratedAt"),
        codeUsedAt = o.str("code_used_at", "codeUsedAt"),
        reviewedByAdminId = o.str("reviewed_by", "reviewedByAdminId", "reviewed_by_admin_id"),
        reviewedAt = o.str("reviewed_at", "reviewedAt"),
        statusHistory = mapStatusHistory(o)
    )

    fun mapUserRequests(arr: JSONArray): List<UserRequest> = mapArray(arr) { o ->
        mapUserRequest(o)
    }

    fun mapChatRooms(arr: JSONArray): List<ChatRoom> = mapArray(arr) { o ->
        ChatRoom(
            id = o.str("id"),
            title = o.str("title"),
            roomType = o.str("room_type", "roomType", default = "HOUSE"),
            scopeKey = o.str("scope_key", "scopeKey"),
            description = o.str("description"),
            allowMedia = o.bool("allow_media", "allowMedia", default = true),
            memberIds = o.strList("member_ids", "memberIds"),
            createdBy = o.str("created_by", "createdBy"),
            active = o.bool("active", default = true)
        )
    }

    fun mapChatMessages(arr: JSONArray): List<ChatMessage> = mapArray(arr) { o ->
        ChatMessage(
            id = o.str("id"),
            roomId = o.str("room_id", "roomId"),
            senderId = o.str("sender_id", "senderId"),
            senderName = o.str("sender_name", "senderName"),
            senderRole = o.str("sender_role", "senderRole", default = "USER"),
            messageType = o.str("message_type", "messageType", "mediaType", default = "TEXT"),
            text = o.str("text"),
            attachmentUrl = o.str("attachment_url", "attachmentUrl", "mediaUrl"),
            sharedWorkTitle = o.str("shared_work_title", "sharedWorkTitle"),
            replyToId = o.str("reply_to_id", "replyToId"),
            replyPreview = o.str("reply_preview", "replyPreview"),
            attachmentName = o.str("attachment_name", "attachmentName"),
            attachmentSizeBytes = o.num("attachment_size_bytes", "attachmentSizeBytes"),
            attachmentMime = o.str("attachment_mime", "attachmentMime"),
            readBy = o.strList("read_by", "readBy"),
            createdAtText = o.str("created_at", "createdAt")
        )
    }

    fun mapProducts(arr: JSONArray): List<ProductItem> = mapArray(arr) { o ->
        ProductItem(
            id = o.str("id"),
            ownerType = o.str("owner_type", "ownerType", default = "STORE"),
            ownerId = o.str("owner_id", "ownerId"),
            ownerTitle = o.str("owner_title", "ownerTitle"),
            title = o.str("title"),
            description = o.str("description"),
            productType = o.str("product_type", "productType", default = "PHYSICAL"),
            categoryTitle = o.str("category_title", "categoryTitle"),
            priceText = o.str("price_text", "priceText"),
            saleStatus = o.str("sale_status", "saleStatus", default = "AVAILABLE"),
            purchaseLink = o.str("purchase_link", "purchaseLink"),
            imageUrl = o.str("image_url", "imageUrl"),
            mediaUrl = o.str("media_url", "mediaUrl"),
            relatedEventId = o.str("related_event_id", "relatedEventId"),
            published = o.bool("published", default = true),
            featuredInBargRizan = o.bool("featured_in_barg_rizan", "featuredInBargRizan", default = false),
            showcaseCategory = o.str("showcase_category", "showcaseCategory"),
            showcaseRank = o.num("showcase_rank", "showcaseRank"),
            sortOrder = o.num("sort_order", "sortOrder"),
            active = o.bool("active", default = true)
        )
    }

    fun mapTickets(arr: JSONArray): List<SupportTicket> = mapArray(arr) { o ->
        SupportTicket(
            id = o.str("id"),
            userId = o.str("user_id", "userId"),
            userName = o.str("user_name", "userName"),
            phone = o.str("phone", "user_phone", "userPhone"),
            subject = o.str("subject"),
            category = o.str("category", default = "GENERAL"),
            status = o.str("status", default = "OPEN"),
            priority = o.str("priority", default = "NORMAL"),
            createdAtText = o.str("created_at", "createdAt")
        )
    }

    fun mapTicketMessages(arr: JSONArray): List<SupportTicketMessage> = mapArray(arr) { o ->
        val role = o.str("sender_role", "senderRole").uppercase()
        val inferredAdmin = role in setOf("OWNER", "ADMIN", "CONTENT MANAGER", "EDITOR", "ORG MANAGER", "ORG_MANAGER")
        val rawBody = o.str("body")
        var bodyText = rawBody
        var messageType = o.str("message_type", "messageType", default = "TEXT").ifBlank { "TEXT" }.uppercase()
        var audioUrl = o.str("audio_url", "audioUrl")
        var audioFileName = o.str("audio_file_name", "audioFileName")
        var audioMime = o.str("audio_mime", "audioMime")
        var audioSizeBytes = o.optLong("audio_size_bytes", o.optLong("audioSizeBytes", 0L))
        var durationSec = o.num("duration_sec", "durationSec").toInt()
        if (audioUrl.isBlank() && rawBody.startsWith("[[MOK_VOICE:") && rawBody.endsWith("]]")) {
            runCatching {
                val payload = JSONObject(rawBody.removePrefix("[[MOK_VOICE:").removeSuffix("]]"))
                messageType = "VOICE"
                audioUrl = payload.optString("u", payload.optString("audioUrl", ""))
                audioFileName = payload.optString("n", payload.optString("audioFileName", "voice_ticket.m4a"))
                audioMime = payload.optString("m", payload.optString("audioMime", "audio/mp4"))
                audioSizeBytes = payload.optLong("s", payload.optLong("audioSizeBytes", 0L))
                durationSec = payload.optInt("d", payload.optInt("durationSec", 0))
                bodyText = payload.optString("c", payload.optString("caption", ""))
            }
        }
        SupportTicketMessage(
            id = o.str("id"),
            ticketId = o.str("ticket_id", "ticketId"),
            senderId = o.str("sender_id", "senderId"),
            senderName = o.str("sender_name", "senderName"),
            isAdmin = o.bool("is_admin", "isAdmin", default = false) || inferredAdmin,
            body = bodyText,
            messageType = if (audioUrl.isNotBlank()) "VOICE" else messageType,
            audioUrl = audioUrl,
            audioFileName = audioFileName,
            audioMime = audioMime,
            audioSizeBytes = audioSizeBytes,
            durationSec = durationSec,
            createdAtText = o.str("created_at", "createdAt")
        )
    }

    fun mapNotifications(arr: JSONArray): List<AppNotification> = mapArray(arr) { o ->
        val createdAtText = o.str("created_at", "createdAt")
        AppNotification(
            id = o.str("id"),
            targetUserId = o.str("target_user_id", "targetUserId"),
            targetRole = o.str("target_role", "targetRole"),
            targetOrganizationId = o.str("target_organization_id", "targetOrganizationId"),
            title = o.str("title"),
            body = o.str("body"),
            category = o.str("category", default = "ANNOUNCEMENT").ifBlank { "ANNOUNCEMENT" },
            routeKey = o.str("route_key", "routeKey", default = "HOME"),
            imageUrl = o.str("image_url", "imageUrl"),
            targetVersionCode = o.num("target_version_code", "targetVersionCode").toInt().coerceAtLeast(0),
            targetVersionName = o.str("target_version_name", "targetVersionName"),
            downloadUrl = o.str("download_url", "downloadUrl"),
            actionLabel = o.str("action_label", "actionLabel"),
            publishedAtText = o.str("published_at", "publishedAt", "dispatched_at", "dispatchedAt", default = createdAtText)
                .ifBlank { createdAtText },
            status = o.str("status", default = "PUBLISHED").ifBlank { "PUBLISHED" },
            scheduledAt = o.str("scheduled_at", "scheduledAt"),
            deliveryStatus = o.str("delivery_status", "deliveryStatus", default = "DISPATCHED_PULL_READY"),
            deliveredCount = o.num("delivered_count", "deliveredCount").toInt(),
            failedCount = o.num("failed_count", "failedCount").toInt(),
            readBy = o.strList("read_by", "readBy"),
            isRead = o.bool("is_read", "isRead", default = false),
            createdAtText = createdAtText
        )
    }

    fun mapOunBaManConfig(obj: JSONObject?): OunBaManConfig? {
        if (obj == null || obj.length() == 0) return null
        val branchesArr = obj.optJSONArray("branches")
        val branches = if (branchesArr != null && branchesArr.length() > 0) {
            mapArray(branchesArr) { b ->
                OunBaManBranchConfig(
                    key = b.str("key", default = "DARK"),
                    title = b.str("title"),
                    subtitle = b.str("subtitle"),
                    description = b.str("description")
                )
            }
        } else {
            OunBaManConfig().branches
        }
        return OunBaManConfig(
            heroTitle = normalizeOunBaManHeroTitle(obj.str("heroTitle", default = "پویش اون با من")),
            heroSubtitle = obj.str("heroSubtitle", default = "تجربه چندلایه پاییزی موسیقی کرمانشاه در چهار شاخه رنگی و سه لایه مفهومی"),
            mantleTitle = obj.str("mantleTitle", default = "لایه گوشته (Mantle)"),
            mantleDescription = obj.str("mantleDescription"),
            crustTitle = obj.str("crustTitle", default = "لایه پوسته (Crust)"),
            crustDescription = obj.str("crustDescription"),
            waterTitle = obj.str("waterTitle", default = "لایه آب (Water)"),
            waterDescription = obj.str("waterDescription"),
            branches = branches
        )
    }

    fun mapRegistrationFormConfig(obj: JSONObject?): RegistrationFormConfig? {
        if (obj == null || obj.length() == 0) return null
        val fieldsArr = obj.optJSONArray("fields") ?: JSONArray()
        val fields = mapArray(fieldsArr) { f ->
            RegistrationFormField(
                id = f.str("id"),
                label = f.str("label"),
                placeholder = f.str("placeholder"),
                fieldType = f.str("fieldType", default = "TEXT"),
                step = f.optInt("step", 2),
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

    fun mapMembership(o: JSONObject): OrganizationMembershipItem = OrganizationMembershipItem(
        id = o.str("id"),
        userId = o.str("user_id", "userId"),
        userName = o.str("user_name", "userName"),
        userPhone = o.str("user_phone", "userPhone", "phone"),
        organizationId = o.str("organization_id", "organizationId"),
        trackKey = o.str("track_key", "trackKey", default = "PUBLIC"),
        subUnit = o.str("sub_unit", "subUnit"),
        status = o.str("status", default = "PENDING"),
        oneTimeCode = o.str("one_time_code", "oneTimeCode"),
        codeGeneratedAt = o.str("code_generated_at", "codeGeneratedAt"),
        codeUsedAt = o.str("code_used_at", "codeUsedAt"),
        reviewedByAdminId = o.str("reviewed_by", "reviewedByAdminId", "reviewed_by_admin_id"),
        reviewedAt = o.str("reviewed_at", "reviewedAt"),
        reviewNotes = o.str("review_notes", "reviewNotes"),
        statusHistory = mapStatusHistory(o)
    )

    fun mapMemberships(arr: JSONArray): List<OrganizationMembershipItem> = mapArray(arr) { o ->
        mapMembership(o)
    }

    fun mapNewsPosts(arr: JSONArray): List<NewsPost> = mapArray(arr) { o ->
        NewsPost(
            id = o.str("id"),
            title = o.str("title"),
            summary = o.str("summary"),
            body = o.str("body"),
            category = o.str("category", default = NewsCategory.PROGRAMS.key),
            publisherName = o.str("publisher_name", "publisherName", default = "روابط عمومی MOK"),
            publishedAtText = o.str("published_at_text", "publishedAtText", "created_at"),
            mediaType = o.str("media_type", "mediaType", default = "TEXT"),
            imageUrl = o.str("image_url", "imageUrl"),
            videoUrl = o.str("video_url", "videoUrl"),
            downloadUrl = o.str("download_url", "downloadUrl"),
            externalLink = o.str("external_link", "externalLink"),
            likesCount = o.num("likes_count", "likesCount").toInt().coerceAtLeast(0),
            commentsCount = o.num("comments_count", "commentsCount").toInt().coerceAtLeast(0),
            published = o.bool("published", default = true),
            pinned = o.bool("pinned", default = false),
            sortOrder = o.num("sort_order", "sortOrder")
        )
    }.distinctByNormalizedId { it.id }

    fun mapNewsComments(arr: JSONArray): List<NewsComment> = mapArray(arr) { o ->
        NewsComment(
            id = o.str("id"),
            newsId = o.str("news_id", "newsId"),
            userId = o.str("user_id", "userId"),
            userName = o.str("user_name", "userName"),
            body = o.str("body"),
            createdAtText = o.str("created_at_text", "createdAtText", "created_at")
        )
    }

    fun mapNotableMembers(obj: JSONObject?): List<NotableMember> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("members") ?: return emptyList()
        return mapArray(arr) { o ->
            NotableMember(
                id = o.str("id"),
                fullName = o.str("fullName", "full_name"),
                titleOrRole = o.str("titleOrRole", "title_or_role"),
                sector = NotableMemberSector.fromKey(o.str("sector", default = NotableMemberSector.GOLDEN_ANGELS.key)).key,
                organizationOrGroup = o.str("organizationOrGroup", "organization_or_group"),
                instrumentOrSpecialty = o.str("instrumentOrSpecialty", "instrument_or_specialty"),
                achievementQuote = o.str("achievementQuote", "achievement_quote"),
                story = o.str("story"),
                photoUrl = o.str("photoUrl", "photo_url"),
                editionTitle = o.str("editionTitle", "edition_title", default = "ویژه‌نامه افتخار MOK"),
                featured = o.bool("featured", default = false),
                published = o.bool("published", default = true),
                sortOrder = o.num("sortOrder", "sort_order"),
                createdAtText = o.str("createdAtText", "created_at_text", "created_at")
            )
        }.filter { it.id.isNotBlank() && it.fullName.isNotBlank() }
    }

    fun encodeNotableMembers(list: List<NotableMember>): JSONObject {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("fullName", m.fullName)
                    put("titleOrRole", m.titleOrRole)
                    put("sector", NotableMemberSector.fromKey(m.sector).key)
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
                }
            )
        }
        return JSONObject().put("members", arr)
    }

    fun mapSuggestions(obj: JSONObject?): List<SuggestionItem> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("items") ?: return emptyList()
        return mapArray(arr) { o ->
            SuggestionItem(
                id = o.str("id"),
                userId = o.str("userId", "user_id"),
                authorName = o.str("authorName", "author_name"),
                authorPhone = o.str("authorPhone", "author_phone"),
                title = o.str("title"),
                category = SuggestionCategory.fromKey(o.str("category", default = SuggestionCategory.PLATFORM_UX.key)).key,
                description = o.str("description"),
                status = SuggestionStatus.fromKey(o.str("status", default = SuggestionStatus.PENDING.key)).key,
                adminResponse = o.str("adminResponse", "admin_response"),
                isPublicFeatured = o.bool("isPublicFeatured", "is_public_featured", default = false),
                createdAtText = o.str("createdAtText", "created_at_text", "created_at")
            )
        }.filter { it.id.isNotBlank() && it.title.isNotBlank() }
    }

    fun encodeSuggestions(list: List<SuggestionItem>): JSONObject {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("userId", s.userId)
                    put("authorName", s.authorName)
                    put("authorPhone", s.authorPhone)
                    put("title", s.title)
                    put("category", SuggestionCategory.fromKey(s.category).key)
                    put("description", s.description)
                    put("status", SuggestionStatus.fromKey(s.status).key)
                    put("adminResponse", s.adminResponse)
                    put("isPublicFeatured", s.isPublicFeatured)
                    put("createdAtText", s.createdAtText)
                }
            )
        }
        return JSONObject().put("items", arr)
    }

    fun mapInternalBanners(arr: JSONArray): List<InternalBanner> = mapArray(arr) { o ->
        InternalBanner(
            id = o.str("id"),
            title = o.str("title"),
            subtitle = o.str("subtitle"),
            ctaLabel = o.str("cta_label", "ctaLabel", default = "مشاهده"),
            placement = o.str("placement", default = "ALL"),
            targetRouteKey = o.str("target_route_key", "targetRouteKey", default = "PROGRAMS"),
            accentColorHex = o.num("accent_color_hex", "accentColorHex", default = 0xFF8C1D24L),
            active = o.bool("active", default = true),
            sortOrder = o.num("sort_order", "sortOrder")
        )
    }.filter { it.id.isNotBlank() && it.title.isNotBlank() }.distinctByNormalizedId { it.id }

    fun mapBargRizanEntries(arr: JSONArray): List<BargRizanMonthlyEntry> = mapArray(arr) { o ->
        val emojiObj = o.optJSONObject("emoji_counts") ?: o.optJSONObject("emojiCounts")
        val emojiMap = buildMap<String, Int> {
            if (emojiObj != null) {
                val keys = emojiObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, emojiObj.optInt(key, 0).coerceAtLeast(0))
                }
            }
        }
        BargRizanMonthlyEntry(
            id = o.str("id"),
            monthKey = o.str("month_key", "monthKey", default = "esfand_1404"),
            monthTitle = o.str("month_title", "monthTitle", default = "اسفند ۱۴۰۴"),
            isCurrentMonth = o.bool("is_current_month", "isCurrentMonth", default = true),
            performerOrGroupName = o.str("performer_or_group_name", "performerOrGroupName"),
            title = o.str("title"),
            intro = o.str("intro"),
            fullStory = o.str("full_story", "fullStory"),
            organizationTitle = o.str("organization_title", "organizationTitle"),
            genreOrInstrument = o.str("genre_or_instrument", "genreOrInstrument"),
            mediaId = o.str("media_id", "mediaId"),
            videoUrl = o.str("video_url", "videoUrl"),
            likesCount = o.num("likes_count", "likesCount").toInt().coerceAtLeast(0),
            commentsCount = o.num("comments_count", "commentsCount").toInt().coerceAtLeast(0),
            emojiCounts = emojiMap,
            status = o.str("status", default = "APPROVED"),
            challengerNote = o.str("challenger_note", "challengerNote")
        )
    }.filter { it.id.isNotBlank() && it.title.isNotBlank() }.distinctByNormalizedId { it.id }

    fun mapBargRizanComments(arr: JSONArray): List<BargRizanComment> = mapArray(arr) { o ->
        BargRizanComment(
            id = o.str("id"),
            entryId = o.str("entry_id", "entryId"),
            userId = o.str("user_id", "userId"),
            userName = o.str("user_name", "userName"),
            body = o.str("body"),
            createdAtText = o.str("created_at_text", "createdAtText", "created_at", default = "هم‌اکنون")
        )
    }.filter { it.id.isNotBlank() && it.entryId.isNotBlank() }

    fun mapNotableMembersTable(arr: JSONArray): List<NotableMember> = mapArray(arr) { o ->
        NotableMember(
            id = o.str("id"),
            fullName = o.str("full_name", "fullName"),
            titleOrRole = o.str("title_or_role", "titleOrRole"),
            sector = NotableMemberSector.fromKey(o.str("sector", default = NotableMemberSector.GOLDEN_ANGELS.key)).key,
            organizationOrGroup = o.str("organization_or_group", "organizationOrGroup"),
            instrumentOrSpecialty = o.str("instrument_or_specialty", "instrumentOrSpecialty"),
            achievementQuote = o.str("achievement_quote", "achievementQuote"),
            story = o.str("story"),
            photoUrl = o.str("photo_url", "photoUrl"),
            editionTitle = o.str("edition_title", "editionTitle", default = "ویژه‌نامه افتخار MOK"),
            featured = o.bool("featured", default = false),
            published = o.bool("published", default = true),
            sortOrder = o.num("sort_order", "sortOrder"),
            createdAtText = o.str("created_at_text", "createdAtText", "created_at")
        )
    }.filter { it.id.isNotBlank() && it.fullName.isNotBlank() }

    fun mapSuggestionsTable(arr: JSONArray): List<SuggestionItem> = mapArray(arr) { o ->
        SuggestionItem(
            id = o.str("id"),
            userId = o.str("user_id", "userId"),
            authorName = o.str("author_name", "authorName"),
            authorPhone = o.str("author_phone", "authorPhone"),
            title = o.str("title"),
            category = SuggestionCategory.fromKey(o.str("category", default = SuggestionCategory.PLATFORM_UX.key)).key,
            description = o.str("description"),
            status = SuggestionStatus.fromKey(o.str("status", default = SuggestionStatus.PENDING.key)).key,
            adminResponse = o.str("admin_response", "adminResponse"),
            isPublicFeatured = o.bool("is_public_featured", "isPublicFeatured", default = false),
            createdAtText = o.str("created_at_text", "createdAtText", "created_at")
        )
    }.filter { it.id.isNotBlank() && it.title.isNotBlank() }

    fun mapChatReports(arr: JSONArray): List<ChatReport> = mapArray(arr) { o ->
        ChatReport(
            id = o.str("id"),
            reporterId = o.str("reporter_id", "reporterId"),
            reporterName = o.str("reporter_name", "reporterName"),
            roomId = o.str("room_id", "roomId"),
            messageId = o.str("message_id", "messageId"),
            reportedUserId = o.str("reported_user_id", "reportedUserId"),
            reportedUserName = o.str("reported_user_name", "reportedUserName"),
            reason = o.str("reason"),
            status = o.str("status", default = "NEW")
        )
    }.filter { it.id.isNotBlank() }

    fun mapBlockedUsers(arr: JSONArray): List<BlockedUser> = mapArray(arr) { o ->
        BlockedUser(
            id = o.str("id"),
            blockerId = o.str("blocker_id", "blockerId"),
            blockedUserId = o.str("blocked_user_id", "blockedUserId"),
            blockedUserName = o.str("blocked_user_name", "blockedUserName")
        )
    }.filter { it.id.isNotBlank() }

    fun mapGroupProductions(arr: JSONArray): List<GroupProductionRequest> = mapArray(arr) { o ->
        GroupProductionRequest(
            id = o.str("id"),
            userId = o.str("user_id", "userId"),
            title = o.str("title"),
            membersSummary = o.str("members_summary", "membersSummary"),
            organizationId = o.str("organization_id", "organizationId"),
            organizationTitle = o.str("organization_title", "organizationTitle"),
            activityType = o.str("activity_type", "activityType"),
            genre = o.str("genre"),
            neededInstruments = o.str("needed_instruments", "neededInstruments"),
            projectDetails = o.str("project_details", "projectDetails"),
            rehearsalVenue = o.str("rehearsal_venue", "rehearsalVenue"),
            status = o.str("status", default = "PENDING"),
            adminNote = o.str("admin_note", "adminNote")
        )
    }.filter { it.id.isNotBlank() }

    fun mapManagedUsers(arr: JSONArray): List<AppUser> = mapArray(arr) { o ->
        val uid = o.str("id", "user_id", "userId")
        val fullName = o.str("full_name", "fullName", "name")
            .ifBlank { "${o.str("first_name", "firstName")} ${o.str("last_name", "lastName")}".trim() }
        AppUser(
            id = uid,
            userId = uid,
            name = fullName.ifBlank { o.str("phone") },
            phone = o.str("phone"),
            role = o.str("role", default = "USER"),
            angelsStatus = o.str("angels_status", "angelsStatus", default = "NONE"),
            angelsColorGroup = o.str("angels_color_group", "angelsColorGroup", default = "NONE"),
            organizationId = o.str("organization_id", "organizationId"),
            position = o.str("position", default = "PUBLIC"),
            permissions = o.str("permissions"),
            managedOrganizationId = o.str("managed_organization_id", "managedOrganizationId"),
            displayTitle = o.str("display_title", "displayTitle"),
            isRevoked = o.bool("is_revoked", "isRevoked", default = false)
        )
    }.filter { it.id.isNotBlank() }

    fun mapEventCountdownTimers(arr: JSONArray): List<EventCountdownTimer> = mapArray(arr) { o ->
        val rawEventId = o.str("event_id", "eventId")
        val rawCampaignId = o.str("campaign_id", "campaignId").ifBlank {
            if (rawEventId.startsWith("campaign:", ignoreCase = true)) {
                rawEventId.substringAfter(":").trim()
            } else {
                ""
            }
        }
        EventCountdownTimer(
            id = o.str("id"),
            title = o.str("title"),
            eventDateText = o.str("event_date_text", "eventDateText"),
            eventTimeText = o.str("event_time_text", "eventTimeText"),
            targetEpochMs = o.num("target_epoch_ms", "targetEpochMs"),
            description = o.str("description"),
            location = o.str("location"),
            contactPhone = o.str("contact_phone", "contactPhone"),
            ticketUrl = o.str("ticket_url", "ticketUrl"),
            categoryScope = CountdownScope.fromRaw(o.str("category_scope", "categoryScope", default = "ALL")).key,
            active = o.bool("active", default = true),
            createdBy = o.str("created_by", "createdBy"),
            sortOrder = o.num("sort_order", "sortOrder"),
            eventId = rawEventId,
            displayTitle = o.str("display_title", "displayTitle"),
            subText = o.str("sub_text", "subText"),
            posterUrl = o.str("poster_url", "posterUrl"),
            registrationUrl = o.str("registration_url", "registrationUrl"),
            displayStartEpochMs = o.num("display_start_epoch_ms", "displayStartEpochMs"),
            showDays = o.bool("show_days", "showDays", default = true),
            showHours = o.bool("show_hours", "showHours", default = true),
            showMinutes = o.bool("show_minutes", "showMinutes", default = true),
            showSeconds = o.bool("show_seconds", "showSeconds", default = true),
            expiredMessage = o.str(
                "expired_message",
                "expiredMessage",
                default = "این رویداد هم‌اکنون در حال برگزاری یا به پایان رسیده است."
            ),
            cancelledMessage = o.str(
                "cancelled_message",
                "cancelledMessage",
                default = "این رویداد توسط برگزارکننده لغو شده است."
            ),
            displayPlacement = TimerDisplayPlacement.fromRaw(
                o.str("display_placement", "displayPlacement", default = TimerDisplayPlacement.HOME_AND_EVENT.key)
            ).key,
            campaignId = rawCampaignId
        )
    }.filter { it.id.isNotBlank() && it.title.isNotBlank() }.distinctByNormalizedId { it.id }

    fun mapClubPublicPrograms(obj: JSONObject?): List<ClubPublicProgram> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("items") ?: return emptyList()
        return mapArray(arr) { o ->
            ClubPublicProgram(
                id = o.str("id"),
                title = o.str("title"),
                dateTimeText = o.str("dateTimeText", "date_time_text"),
                location = o.str("location"),
                description = o.str("description"),
                details = o.str("details"),
                active = o.bool("active", default = true),
                sortOrder = o.num("sortOrder", "sort_order")
            )
        }.filter { it.id.isNotBlank() && it.title.isNotBlank() }.distinctByNormalizedId { it.id }
    }

    fun encodeClubPublicPrograms(items: List<ClubPublicProgram>): JSONObject {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("dateTimeText", item.dateTimeText)
                    put("location", item.location)
                    put("description", item.description)
                    put("details", item.details)
                    put("active", item.active)
                    put("sortOrder", item.sortOrder)
                }
            )
        }
        return JSONObject().put("items", arr)
    }

    fun mapMusicClinicProblems(obj: JSONObject?): List<MusicClinicProblemAxis> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("items") ?: return emptyList()
        return mapArray(arr) { o ->
            MusicClinicProblemAxis(
                id = o.str("id"),
                title = o.str("title"),
                description = o.str("description"),
                subgroups = o.strList("subgroups"),
                active = o.bool("active", default = true),
                sortOrder = o.num("sortOrder", "sort_order")
            )
        }.filter { it.id.isNotBlank() && it.title.isNotBlank() }.distinctByNormalizedId { it.id }
    }

    fun encodeMusicClinicProblems(items: List<MusicClinicProblemAxis>): JSONObject {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("description", item.description)
                    put("subgroups", JSONArray(item.subgroups))
                    put("active", item.active)
                    put("sortOrder", item.sortOrder)
                }
            )
        }
        return JSONObject().put("items", arr)
    }

    fun mapFreeThinkingChairs(arr: JSONArray): List<FreeThinkingChair> = mapArray(arr) { o ->
        FreeThinkingChair(
            id = o.str("id"),
            title = o.str("title"),
            topic = o.str("topic"),
            description = o.str("description"),
            dateText = o.str("date_text", "dateText"),
            timeText = o.str("time_text", "timeText"),
            location = o.str("location"),
            moderatorName = o.str("moderator_name", "moderatorName"),
            capacity = o.num("capacity", default = 40L).toInt().coerceAtLeast(1),
            status = o.str("status", default = "UPCOMING"),
            allowSpeakerProposal = o.bool("allow_speaker_proposal", "allowSpeakerProposal", default = true),
            organizationId = o.str("organization_id", "organizationId"),
            active = o.bool("active", default = true),
            sortOrder = o.num("sort_order", "sortOrder")
        )
    }.filter { it.id.isNotBlank() && it.title.isNotBlank() }.distinctByNormalizedId { it.id }

    fun mapChairRegistrations(arr: JSONArray): List<ChairRegistration> = mapArray(arr) { o ->
        ChairRegistration(
            id = o.str("id"),
            chairId = o.str("chair_id", "chairId"),
            chairTitle = o.str("chair_title", "chairTitle"),
            userId = o.str("user_id", "userId"),
            fullName = o.str("full_name", "fullName"),
            phone = o.str("phone"),
            registrationKind = o.str("registration_kind", "registrationKind", default = "ATTENDEE"),
            proposedTopic = o.str("proposed_topic", "proposedTopic"),
            notes = o.str("notes"),
            status = o.str("status", default = "PENDING"),
            adminNote = o.str("admin_note", "adminNote"),
            createdAtText = o.str("created_at", "createdAt")
        )
    }.filter { it.id.isNotBlank() }.distinctByNormalizedId { it.id }

    fun mapAuditLogs(arr: JSONArray): List<AdminAuditLog> = mapArray(arr) { o ->
        AdminAuditLog(
            id = o.str("id"),
            actorUsername = o.str("actor_username", "actorUsername"),
            actorRole = o.str("actor_role", "actorRole"),
            actionType = o.str("action_type", "actionType"),
            targetType = o.str("target_type", "targetType"),
            targetId = o.str("target_id", "targetId"),
            summary = o.str("summary"),
            createdAt = o.str("created_at", "createdAt")
        )
    }.filter { it.id.isNotBlank() || it.summary.isNotBlank() }

    fun mapHouseSubscriptionConfigs(obj: JSONObject?): List<com.example.data.model.HouseSubscriptionConfig> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("items") ?: return emptyList()
        return mapArray(arr) { o ->
            com.example.data.model.HouseSubscriptionConfig(
                houseId = o.str("houseId", "house_id"),
                monthlyFeeText = o.str("monthlyFeeText", "monthly_fee_text"),
                cardNumber = o.str("cardNumber", "card_number"),
                accountHolderName = o.str("accountHolderName", "account_holder_name"),
                contactMethod = o.str("contactMethod", "contact_method"),
                subscriptionEnabled = o.bool("subscriptionEnabled", "subscription_enabled", default = true),
                durationDays = o.optInt("durationDays", o.optInt("duration_days", 30)).coerceIn(1, 365)
            )
        }.filter { it.houseId.isNotBlank() }.distinctByNormalizedId { it.houseId }
    }

    fun encodeHouseSubscriptionConfigs(items: List<com.example.data.model.HouseSubscriptionConfig>): JSONObject {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("houseId", item.houseId)
                    put("monthlyFeeText", item.monthlyFeeText)
                    put("cardNumber", item.cardNumber)
                    put("accountHolderName", item.accountHolderName)
                    put("contactMethod", item.contactMethod)
                    put("subscriptionEnabled", item.subscriptionEnabled)
                    put("durationDays", item.durationDays)
                }
            )
        }
        return JSONObject().put("items", arr)
    }

    fun mapClubSubscriptionConfigs(obj: JSONObject?): List<com.example.data.model.ClubSubscriptionConfig> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("items") ?: return emptyList()
        return mapArray(arr) { o ->
            com.example.data.model.ClubSubscriptionConfig(
                clubId = o.str("clubId", "club_id"),
                monthlyFeeText = o.str("monthlyFeeText", "monthly_fee_text"),
                cardNumber = o.str("cardNumber", "card_number"),
                accountHolderName = o.str("accountHolderName", "account_holder_name"),
                contactMethod = o.str("contactMethod", "contact_method"),
                capacityCount = o.optInt("capacityCount", o.optInt("capacity_count", 0)).coerceAtLeast(0),
                active = o.bool("active", default = true),
                durationDays = o.optInt("durationDays", o.optInt("duration_days", 30)).coerceIn(1, 365)
            )
        }.filter { it.clubId.isNotBlank() }.distinctByNormalizedId { it.clubId }
    }

    fun encodeClubSubscriptionConfigs(items: List<com.example.data.model.ClubSubscriptionConfig>): JSONObject {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("clubId", item.clubId)
                    put("monthlyFeeText", item.monthlyFeeText)
                    put("cardNumber", item.cardNumber)
                    put("accountHolderName", item.accountHolderName)
                    put("contactMethod", item.contactMethod)
                    put("capacityCount", item.capacityCount)
                    put("active", item.active)
                    put("durationDays", item.durationDays)
                }
            )
        }
        return JSONObject().put("items", arr)
    }

    fun mapSpaceMemberships(obj: JSONObject?): List<com.example.data.model.SpaceSubscriptionMember> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("items") ?: return emptyList()
        return mapArray(arr) { o ->
            com.example.data.model.SpaceSubscriptionMember(
                id = o.str("id"),
                targetType = o.str("targetType", "target_type", default = "HOUSE").uppercase(),
                targetId = o.str("targetId", "target_id"),
                targetTitle = o.str("targetTitle", "target_title"),
                userId = o.str("userId", "user_id"),
                userName = o.str("userName", "user_name"),
                phone = o.str("phone"),
                paymentReference = o.str("paymentReference", "payment_reference"),
                notes = o.str("notes"),
                status = o.str("status", default = "PENDING_APPROVAL").uppercase(),
                startedAtEpochMs = o.num("startedAtEpochMs", "started_at_epoch_ms"),
                expiresAtEpochMs = o.num("expiresAtEpochMs", "expires_at_epoch_ms"),
                adminNote = o.str("adminNote", "admin_note"),
                createdAtText = o.str("createdAtText", "created_at_text")
            )
        }.filter { it.id.isNotBlank() && it.targetId.isNotBlank() }.distinctByNormalizedId { it.id }
    }

    fun encodeSpaceMemberships(items: List<com.example.data.model.SpaceSubscriptionMember>): JSONObject {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("targetType", item.targetType)
                    put("targetId", item.targetId)
                    put("targetTitle", item.targetTitle)
                    put("userId", item.userId)
                    put("userName", item.userName)
                    put("phone", item.phone)
                    put("paymentReference", item.paymentReference)
                    put("notes", item.notes)
                    put("status", item.status)
                    put("startedAtEpochMs", item.startedAtEpochMs)
                    put("expiresAtEpochMs", item.expiresAtEpochMs)
                    put("adminNote", item.adminNote)
                    put("createdAtText", item.createdAtText)
                }
            )
        }
        return JSONObject().put("items", arr)
    }

    fun mapClubExecutiveRequests(obj: JSONObject?): List<com.example.data.model.ClubExecutiveRequest> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("items") ?: return emptyList()
        return mapArray(arr) { o ->
            com.example.data.model.ClubExecutiveRequest(
                id = o.str("id"),
                clubId = o.str("clubId", "club_id"),
                clubTitle = o.str("clubTitle", "club_title"),
                requestKind = o.str("requestKind", "request_kind", default = "EXECUTION").uppercase(),
                userId = o.str("userId", "user_id"),
                userName = o.str("userName", "user_name"),
                phone = o.str("phone"),
                title = o.str("title"),
                preferredVenueCity = o.str("preferredVenueCity", "preferred_venue_city"),
                equipmentNeeds = o.str("equipmentNeeds", "equipment_needs"),
                needsFilming = o.bool("needsFilming", "needs_filming", default = false),
                description = o.str("description"),
                status = o.str("status", default = "NEW").uppercase(),
                adminNote = o.str("adminNote", "admin_note"),
                createdAtText = o.str("createdAtText", "created_at_text"),
                spaceType = o.str("spaceType", "space_type", default = "CLUB").uppercase(),
                ensembleName = o.str("ensembleName", "ensemble_name"),
                groupMembersSummary = o.str("groupMembersSummary", "group_members_summary"),
                neededInstruments = o.str("neededInstruments", "needed_instruments"),
                trainingSupportNote = o.str("trainingSupportNote", "training_support_note"),
                hallAssignment = o.str("hallAssignment", "hall_assignment"),
                scheduledDateTimeText = o.str("scheduledDateTimeText", "scheduled_date_time_text"),
                publishedVideoMediaId = o.str("publishedVideoMediaId", "published_video_media_id"),
                publishedVideoUrl = o.str("publishedVideoUrl", "published_video_url")
            )
        }.filter { it.id.isNotBlank() && it.title.isNotBlank() }.distinctByNormalizedId { it.id }
    }

    fun encodeClubExecutiveRequests(items: List<com.example.data.model.ClubExecutiveRequest>): JSONObject {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("clubId", item.clubId)
                    put("clubTitle", item.clubTitle)
                    put("requestKind", item.requestKind)
                    put("userId", item.userId)
                    put("userName", item.userName)
                    put("phone", item.phone)
                    put("title", item.title)
                    put("preferredVenueCity", item.preferredVenueCity)
                    put("equipmentNeeds", item.equipmentNeeds)
                    put("needsFilming", item.needsFilming)
                    put("description", item.description)
                    put("status", item.status)
                    put("adminNote", item.adminNote)
                    put("createdAtText", item.createdAtText)
                    put("spaceType", item.spaceType)
                    put("ensembleName", item.ensembleName)
                    put("groupMembersSummary", item.groupMembersSummary)
                    put("neededInstruments", item.neededInstruments)
                    put("trainingSupportNote", item.trainingSupportNote)
                    put("hallAssignment", item.hallAssignment)
                    put("scheduledDateTimeText", item.scheduledDateTimeText)
                    put("publishedVideoMediaId", item.publishedVideoMediaId)
                    put("publishedVideoUrl", item.publishedVideoUrl)
                }
            )
        }
        return JSONObject().put("items", arr)
    }

    fun mapSpacePieceProposals(obj: JSONObject?): List<com.example.data.model.SpacePieceProposal> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("items") ?: return emptyList()
        return mapArray(arr) { o ->
            com.example.data.model.SpacePieceProposal(
                id = o.str("id"),
                spaceType = o.str("spaceType", "space_type", default = "CLUB").uppercase(),
                spaceId = o.str("spaceId", "space_id"),
                spaceTitle = o.str("spaceTitle", "space_title"),
                proposerUserId = o.str("proposerUserId", "proposer_user_id"),
                proposerName = o.str("proposerName", "proposer_name"),
                proposerInstrument = o.str("proposerInstrument", "proposer_instrument"),
                pieceTitle = o.str("pieceTitle", "piece_title"),
                composerOrStyle = o.str("composerOrStyle", "composer_or_style"),
                description = o.str("description"),
                neededInstruments = o.strList("neededInstruments", "needed_instruments"),
                interestedUserIds = o.strList("interestedUserIds", "interested_user_ids"),
                interestedMembersSummary = o.strList("interestedMembersSummary", "interested_members_summary"),
                sheetMusicUrl = o.str("sheetMusicUrl", "sheet_music_url"),
                status = o.str("status", default = "OPEN").uppercase(),
                linkedRequestId = o.str("linkedRequestId", "linked_request_id"),
                active = o.bool("active", default = true),
                createdAtText = o.str("createdAtText", "created_at_text")
            )
        }.filter { it.id.isNotBlank() && it.pieceTitle.isNotBlank() }.distinctByNormalizedId { it.id }
    }

    fun encodeSpacePieceProposals(items: List<com.example.data.model.SpacePieceProposal>): JSONObject {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("spaceType", item.spaceType)
                    put("spaceId", item.spaceId)
                    put("spaceTitle", item.spaceTitle)
                    put("proposerUserId", item.proposerUserId)
                    put("proposerName", item.proposerName)
                    put("proposerInstrument", item.proposerInstrument)
                    put("pieceTitle", item.pieceTitle)
                    put("composerOrStyle", item.composerOrStyle)
                    put("description", item.description)
                    put("neededInstruments", JSONArray(item.neededInstruments))
                    put("interestedUserIds", JSONArray(item.interestedUserIds))
                    put("interestedMembersSummary", JSONArray(item.interestedMembersSummary))
                    put("sheetMusicUrl", item.sheetMusicUrl)
                    put("status", item.status)
                    put("linkedRequestId", item.linkedRequestId)
                    put("active", item.active)
                    put("createdAtText", item.createdAtText)
                }
            )
        }
        return JSONObject().put("items", arr)
    }

    fun mapSpaceArchiveComments(obj: JSONObject?): List<com.example.data.model.SpaceArchiveComment> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("items") ?: return emptyList()
        return mapArray(arr) { o ->
            com.example.data.model.SpaceArchiveComment(
                id = o.str("id"),
                mediaId = o.str("mediaId", "media_id"),
                spaceType = o.str("spaceType", "space_type", default = "CLUB").uppercase(),
                spaceId = o.str("spaceId", "space_id"),
                parentCommentId = o.str("parentCommentId", "parent_comment_id"),
                userId = o.str("userId", "user_id"),
                userName = o.str("userName", "user_name"),
                body = o.str("body"),
                likedByUserIds = o.strList("likedByUserIds", "liked_by_user_ids"),
                active = o.bool("active", default = true),
                createdAtText = o.str("createdAtText", "created_at_text")
            )
        }.filter { it.id.isNotBlank() && it.body.isNotBlank() }.distinctByNormalizedId { it.id }
    }

    fun encodeSpaceArchiveComments(items: List<com.example.data.model.SpaceArchiveComment>): JSONObject {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("mediaId", item.mediaId)
                    put("spaceType", item.spaceType)
                    put("spaceId", item.spaceId)
                    put("parentCommentId", item.parentCommentId)
                    put("userId", item.userId)
                    put("userName", item.userName)
                    put("body", item.body)
                    put("likedByUserIds", JSONArray(item.likedByUserIds))
                    put("active", item.active)
                    put("createdAtText", item.createdAtText)
                }
            )
        }
        return JSONObject().put("items", arr)
    }

    fun mapManagedHallBanners(obj: JSONObject?): List<com.example.data.model.ManagedHallBanner> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("items") ?: return emptyList()
        return mapArray(arr) { o ->
            com.example.data.model.ManagedHallBanner(
                id = o.str("id"),
                title = o.str("title"),
                bannerImageUrl = o.str("bannerImageUrl", "banner_image_url"),
                description = o.str("description"),
                eventDateTimeText = o.str("eventDateTimeText", "event_date_time_text"),
                ticketUrl = o.str("ticketUrl", "ticket_url"),
                address = o.str("address"),
                active = o.bool("active", default = false),
                sortOrder = o.num("sortOrder", "sort_order")
            )
        }.filter { it.id.isNotBlank() && it.title.isNotBlank() }.distinctByNormalizedId { it.id }
    }

    fun encodeManagedHallBanners(items: List<com.example.data.model.ManagedHallBanner>): JSONObject {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("bannerImageUrl", item.bannerImageUrl)
                    put("description", item.description)
                    put("eventDateTimeText", item.eventDateTimeText)
                    put("ticketUrl", item.ticketUrl)
                    put("address", item.address)
                    put("active", item.active)
                    put("sortOrder", item.sortOrder)
                }
            )
        }
        return JSONObject().put("items", arr)
    }

    fun mapBtmoShowcaseConfig(obj: JSONObject?): com.example.data.model.BtmoShowcaseConfig? {
        if (obj == null || obj.length() == 0) return null
        return com.example.data.model.BtmoShowcaseConfig(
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

    fun encodeBtmoShowcaseConfig(cfg: com.example.data.model.BtmoShowcaseConfig): JSONObject =
        JSONObject().apply {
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

    fun mapBargRizanArchiveVideos(obj: JSONObject?): List<com.example.data.model.BargRizanArchiveVideo> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("items") ?: return emptyList()
        return mapArray(arr) { o ->
            com.example.data.model.BargRizanArchiveVideo(
                id = o.str("id"),
                title = o.str("title"),
                description = o.str("description"),
                videoUrl = o.str("videoUrl", "video_url"),
                coverUrl = o.str("coverUrl", "cover_url"),
                published = o.bool("published", default = true),
                sortOrder = o.num("sortOrder", "sort_order"),
                createdAtText = o.str("createdAtText", "created_at_text")
            )
        }.filter { it.id.isNotBlank() && it.title.isNotBlank() }.distinctByNormalizedId { it.id }
    }

    fun encodeBargRizanArchiveVideos(items: List<com.example.data.model.BargRizanArchiveVideo>): JSONObject {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("description", item.description)
                    put("videoUrl", item.videoUrl)
                    put("coverUrl", item.coverUrl)
                    put("published", item.published)
                    put("sortOrder", item.sortOrder)
                    put("createdAtText", item.createdAtText)
                }
            )
        }
        return JSONObject().put("items", arr)
    }

    fun mapChairMetaConfigs(obj: JSONObject?): List<com.example.data.model.ChairMetaConfig> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("items") ?: return emptyList()
        return mapArray(arr) { o ->
            val spArr = o.optJSONArray("speakers") ?: JSONArray()
            val speakers = mapArray(spArr) { sp ->
                com.example.data.model.ChairSpeaker(
                    id = sp.str("id"),
                    name = sp.str("name"),
                    info = sp.str("info"),
                    photoUrl = sp.str("photoUrl", "photo_url")
                )
            }.filter { it.name.isNotBlank() }
            com.example.data.model.ChairMetaConfig(
                chairId = o.str("chairId", "chair_id"),
                speakers = speakers,
                agreeCount = o.optInt("agreeCount", o.optInt("agree_count", 0)).coerceAtLeast(0),
                disagreeCount = o.optInt("disagreeCount", o.optInt("disagree_count", 0)).coerceAtLeast(0)
            )
        }.filter { it.chairId.isNotBlank() }.distinctByNormalizedId { it.chairId }
    }

    fun encodeChairMetaConfigs(items: List<com.example.data.model.ChairMetaConfig>): JSONObject {
        val arr = JSONArray()
        items.forEach { item ->
            val spArr = JSONArray()
            item.speakers.forEach { sp ->
                spArr.put(
                    JSONObject().apply {
                        put("id", sp.id)
                        put("name", sp.name)
                        put("info", sp.info)
                        put("photoUrl", sp.photoUrl)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("chairId", item.chairId)
                    put("speakers", spArr)
                    put("agreeCount", item.agreeCount.coerceAtLeast(0))
                    put("disagreeCount", item.disagreeCount.coerceAtLeast(0))
                }
            )
        }
        return JSONObject().put("items", arr)
    }

    // --- EVENTS REDESIGN MODULE MAPPERS ---

    fun mapEventBannerConfigs(obj: JSONObject?): List<com.example.data.model.EventBannerConfig> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("items") ?: return emptyList()
        return mapArray(arr) { o ->
            com.example.data.model.EventBannerConfig(
                eventKey = o.str("eventKey", "event_key").uppercase(),
                headline = o.str("headline"),
                subtitle = o.str("subtitle"),
                imageUrl = o.str("imageUrl", "image_url"),
                badgeText = o.str("badgeText", "badge_text"),
                ctaText = o.str("ctaText", "cta_text"),
                descriptionOverride = o.str("descriptionOverride", "description_override"),
                active = o.bool("active", default = true)
            )
        }.filter { it.eventKey.isNotBlank() }.distinctByNormalizedId { it.eventKey }
    }

    fun encodeEventBannerConfigs(items: List<com.example.data.model.EventBannerConfig>): JSONObject {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("eventKey", item.eventKey)
                    put("headline", item.headline)
                    put("subtitle", item.subtitle)
                    put("imageUrl", item.imageUrl)
                    put("badgeText", item.badgeText)
                    put("ctaText", item.ctaText)
                    put("descriptionOverride", item.descriptionOverride)
                    put("active", item.active)
                }
            )
        }
        return JSONObject().put("items", arr)
    }

    fun mapEventCalendarEntries(obj: JSONObject?): List<com.example.data.model.EventCalendarEntry> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("items") ?: return emptyList()
        return mapArray(arr) { o ->
            com.example.data.model.EventCalendarEntry(
                id = o.str("id"),
                eventKey = o.str("eventKey", "event_key").uppercase(),
                jalaliYear = o.optInt("jalaliYear", o.optInt("jalali_year", 1405)).coerceIn(1390, 1450),
                jalaliMonth = o.optInt("jalaliMonth", o.optInt("jalali_month", 1)).coerceIn(1, 12),
                jalaliDay = o.optInt("jalaliDay", o.optInt("jalali_day", 1)).coerceIn(1, 31),
                title = o.str("title"),
                description = o.str("description"),
                timeText = o.str("timeText", "time_text"),
                location = o.str("location"),
                bannerImageUrl = o.str("bannerImageUrl", "banner_image_url"),
                active = o.bool("active", default = true)
            )
        }.filter { it.id.isNotBlank() && it.eventKey.isNotBlank() }.distinctByNormalizedId { it.id }
    }

    fun encodeEventCalendarEntries(items: List<com.example.data.model.EventCalendarEntry>): JSONObject {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("eventKey", item.eventKey)
                    put("jalaliYear", item.jalaliYear)
                    put("jalaliMonth", item.jalaliMonth)
                    put("jalaliDay", item.jalaliDay)
                    put("title", item.title)
                    put("description", item.description)
                    put("timeText", item.timeText)
                    put("location", item.location)
                    put("bannerImageUrl", item.bannerImageUrl)
                    put("active", item.active)
                }
            )
        }
        return JSONObject().put("items", arr)
    }

    fun mapDebateTopicConfig(obj: JSONObject?): com.example.data.model.DebateTopicConfig? {
        if (obj == null || obj.length() == 0) return null
        val vpText = obj.str("viewpointText", "viewpoint_text")
        val title = obj.str("title")
        if (vpText.isBlank() && title.isBlank()) return null
        return com.example.data.model.DebateTopicConfig(
            chairId = obj.str("chairId", "chair_id", default = "debate_main"),
            title = title.ifBlank { "کرسی آزاداندیشی موسیقی کرمانشاه" },
            viewpointTitle = obj.str("viewpointTitle", "viewpoint_title", default = ""),
            viewpointText = vpText,
            agreeTeamName = obj.str("agreeTeamName", "agree_team_name", default = "تیم موافق دیدگاه"),
            opposeTeamName = obj.str("opposeTeamName", "oppose_team_name", default = "تیم مخالف دیدگاه"),
            scheduleText = obj.str("scheduleText", "schedule_text"),
            judgesSummary = obj.str("judgesSummary", "judges_summary"),
            status = obj.str("status", default = "OPEN").uppercase(),
            winnerSide = obj.str("winnerSide", "winner_side").uppercase(),
            finalResultText = obj.str("finalResultText", "final_result_text"),
            active = obj.bool("active", default = true)
        )
    }

    fun encodeDebateTopicConfig(cfg: com.example.data.model.DebateTopicConfig): JSONObject =
        JSONObject().apply {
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

    fun mapDebateParticipants(obj: JSONObject?): List<com.example.data.model.DebateParticipantRecord> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("items") ?: return emptyList()
        return mapArray(arr) { o ->
            com.example.data.model.DebateParticipantRecord(
                id = o.str("id"),
                chairId = o.str("chairId", "chair_id", default = "debate_main"),
                userId = o.str("userId", "user_id"),
                fullName = o.str("fullName", "full_name"),
                phone = o.str("phone"),
                side = o.str("side", default = "AGREE").uppercase(),
                participationKind = o.str("participationKind", "participation_kind", default = "VOTER").uppercase(),
                debaterSubRole = o.str("debaterSubRole", "debater_sub_role").uppercase(),
                teamName = o.str("teamName", "team_name"),
                statement = o.str("statement"),
                statusKey = o.str("statusKey", "status_key", default = "PENDING").uppercase(),
                adminNote = o.str("adminNote", "admin_note"),
                createdAtText = o.str("createdAtText", "created_at_text")
            )
        }.filter { it.id.isNotBlank() && it.fullName.isNotBlank() }.distinctByNormalizedId { it.id }
    }

    fun encodeDebateParticipants(items: List<com.example.data.model.DebateParticipantRecord>): JSONObject {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("chairId", item.chairId)
                    put("userId", item.userId)
                    put("fullName", item.fullName)
                    put("phone", item.phone)
                    put("side", item.side)
                    put("participationKind", item.participationKind)
                    put("debaterSubRole", item.debaterSubRole)
                    put("teamName", item.teamName)
                    put("statement", item.statement)
                    put("statusKey", item.statusKey)
                    put("adminNote", item.adminNote)
                    put("createdAtText", item.createdAtText)
                }
            )
        }
        return JSONObject().put("items", arr)
    }

    fun mapOunBaManViewpoints(obj: JSONObject?): List<com.example.data.model.OunBaManViewpoint> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("items") ?: return emptyList()
        return mapArray(arr) { o ->
            com.example.data.model.OunBaManViewpoint(
                id = o.str("id"),
                authorUserId = o.str("authorUserId", "author_user_id"),
                authorName = o.str("authorName", "author_name"),
                authorPhone = o.str("authorPhone", "author_phone"),
                title = o.str("title"),
                statement = o.str("statement"),
                approved = o.bool("approved", default = true),
                createdAtText = o.str("createdAtText", "created_at_text")
            )
        }.filter { it.id.isNotBlank() && (it.title.isNotBlank() || it.statement.isNotBlank()) }
            .distinctByNormalizedId { it.id }
    }

    fun encodeOunBaManViewpoints(items: List<com.example.data.model.OunBaManViewpoint>): JSONObject {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("authorUserId", item.authorUserId)
                    put("authorName", item.authorName)
                    put("authorPhone", item.authorPhone)
                    put("title", item.title)
                    put("statement", item.statement)
                    put("approved", item.approved)
                    put("createdAtText", item.createdAtText)
                }
            )
        }
        return JSONObject().put("items", arr)
    }

    fun mapOunBaManNeeds(obj: JSONObject?): List<com.example.data.model.OunBaManNeedItem> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("items") ?: return emptyList()
        return mapArray(arr) { o ->
            com.example.data.model.OunBaManNeedItem(
                id = o.str("id"),
                title = o.str("title"),
                description = o.str("description"),
                requiredSkills = o.str("requiredSkills", "required_skills"),
                participationRequirements = o.str("participationRequirements", "participation_requirements"),
                isBandRequirement = o.bool("isBandRequirement", "is_band_requirement", default = false),
                statusKey = o.str("statusKey", "status_key", default = "OPEN").uppercase(),
                responsibleUserId = o.str("responsibleUserId", "responsible_user_id"),
                responsibleName = o.str("responsibleName", "responsible_name"),
                responsiblePhone = o.str("responsiblePhone", "responsible_phone"),
                acceptanceNote = o.str("acceptanceNote", "acceptance_note"),
                adminNotes = o.str("adminNotes", "admin_notes"),
                sortOrder = o.num("sortOrder", "sort_order", default = 1L),
                active = o.bool("active", default = true)
            )
        }.filter { it.id.isNotBlank() && it.title.isNotBlank() }.distinctByNormalizedId { it.id }
    }

    fun encodeOunBaManNeeds(items: List<com.example.data.model.OunBaManNeedItem>): JSONObject {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("description", item.description)
                    put("requiredSkills", item.requiredSkills)
                    put("participationRequirements", item.participationRequirements)
                    put("isBandRequirement", item.isBandRequirement)
                    put("statusKey", item.statusKey)
                    put("responsibleUserId", item.responsibleUserId)
                    put("responsibleName", item.responsibleName)
                    put("responsiblePhone", item.responsiblePhone)
                    put("acceptanceNote", item.acceptanceNote)
                    put("adminNotes", item.adminNotes)
                    put("sortOrder", item.sortOrder)
                    put("active", item.active)
                }
            )
        }
        return JSONObject().put("items", arr)
    }

    fun mapEventRegistrations(obj: JSONObject?): List<com.example.data.model.EventRegistrationApplication> {
        if (obj == null || obj.length() == 0) return emptyList()
        val arr = obj.optJSONArray("items") ?: return emptyList()
        return mapArray(arr) { o ->
            com.example.data.model.EventRegistrationApplication(
                id = o.str("id"),
                eventKey = o.str("eventKey", "event_key").uppercase(),
                eventTitle = o.str("eventTitle", "event_title"),
                participationRoleKey = o.str("participationRoleKey", "participation_role_key").uppercase(),
                participationRoleLabel = o.str("participationRoleLabel", "participation_role_label"),
                applicantUserId = o.str("applicantUserId", "applicant_user_id"),
                applicantName = o.str("applicantName", "applicant_name"),
                phone = o.str("phone"),
                city = o.str("city"),
                instrumentOrSkill = o.str("instrumentOrSkill", "instrument_or_skill"),
                ensembleName = o.str("ensembleName", "ensemble_name"),
                ensembleMemberCount = o.str("ensembleMemberCount", "ensemble_member_count"),
                debaterSubRole = o.str("debaterSubRole", "debater_sub_role"),
                relatedNeedId = o.str("relatedNeedId", "related_need_id"),
                relatedNeedTitle = o.str("relatedNeedTitle", "related_need_title"),
                selectedDateLabel = o.str("selectedDateLabel", "selected_date_label"),
                notes = o.str("notes"),
                statusKey = o.str("statusKey", "status_key", default = "PENDING").uppercase(),
                adminNotes = o.str("adminNotes", "admin_notes"),
                submittedAtText = o.str("submittedAtText", "submitted_at_text"),
                createdAtEpochMs = o.num("createdAtEpochMs", "created_at_epoch_ms")
            )
        }.filter { it.id.isNotBlank() && it.eventKey.isNotBlank() }.distinctByNormalizedId { it.id }
    }

    fun encodeEventRegistrations(items: List<com.example.data.model.EventRegistrationApplication>): JSONObject {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("eventKey", item.eventKey)
                    put("eventTitle", item.eventTitle)
                    put("participationRoleKey", item.participationRoleKey)
                    put("participationRoleLabel", item.participationRoleLabel)
                    put("applicantUserId", item.applicantUserId)
                    put("applicantName", item.applicantName)
                    put("phone", item.phone)
                    put("city", item.city)
                    put("instrumentOrSkill", item.instrumentOrSkill)
                    put("ensembleName", item.ensembleName)
                    put("ensembleMemberCount", item.ensembleMemberCount)
                    put("debaterSubRole", item.debaterSubRole)
                    put("relatedNeedId", item.relatedNeedId)
                    put("relatedNeedTitle", item.relatedNeedTitle)
                    put("selectedDateLabel", item.selectedDateLabel)
                    put("notes", item.notes)
                    put("statusKey", item.statusKey)
                    put("adminNotes", item.adminNotes)
                    put("submittedAtText", item.submittedAtText)
                    put("createdAtEpochMs", item.createdAtEpochMs)
                }
            )
        }
        return JSONObject().put("items", arr)
    }
}



