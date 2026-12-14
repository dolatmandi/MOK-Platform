package com.example.data.mapper

import com.example.data.model.AdminAuditLog
import com.example.data.model.AppNotification
import com.example.data.model.AppUser
import com.example.data.model.Artist
import com.example.data.model.BargRizanArchiveVideo
import com.example.data.model.BargRizanComment
import com.example.data.model.BargRizanMonthlyEntry
import com.example.data.model.BlockedUser
import com.example.data.model.BtmoShowcaseConfig
import com.example.data.model.Campaign
import com.example.data.model.CampaignRequirementsCodec
import com.example.data.model.CategoryNode
import com.example.data.model.ChairMetaConfig
import com.example.data.model.ChairRegistration
import com.example.data.model.ChairSpeaker
import com.example.data.model.ChatMessage
import com.example.data.model.ChatReport
import com.example.data.model.ChatRoom
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.ClubPublicProgram
import com.example.data.model.ClubSubscriptionConfig
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.CountdownScope
import com.example.data.model.DebateParticipantRecord
import com.example.data.model.DebateTopicConfig
import com.example.data.model.ElevatorFloor
import com.example.data.model.EventBannerConfig
import com.example.data.model.EventCalendarEntry
import com.example.data.model.EventCategory
import com.example.data.model.EventCountdownTimer
import com.example.data.model.EventLifecycleStatus
import com.example.data.model.EventRegistrationApplication
import com.example.data.model.ExternalLink
import com.example.data.model.FreeThinkingChair
import com.example.data.model.GenreClub
import com.example.data.model.GroupProductionRequest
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
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.OunBaManConfig
import com.example.data.model.OunBaManNeedItem
import com.example.data.model.OunBaManViewpoint
import com.example.data.model.PositionConfig
import com.example.data.model.ProductItem
import com.example.data.model.RegistrationFormConfig
import com.example.data.model.RequestStatusHistoryEntry
import com.example.data.model.SocialLinkItem
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.Store
import com.example.data.model.SuggestionItem
import com.example.data.model.SupportTicket
import com.example.data.model.SupportTicketMessage
import com.example.data.model.TimerDisplayPlacement
import com.example.data.model.UserRequest
import com.example.data.model.Venue
import com.example.data.model.Workshop
import com.example.data.model.distinctByNormalizedId
import org.json.JSONArray
import org.json.JSONObject

object PortalJsonMappers {

    private const val VOICE_PREFIX = "[[MOK_VOICE:"
    private const val VOICE_SUFFIX = "]]"

    fun mapCategories(arr: JSONArray): List<CategoryNode> = buildList {
        arr.mapObjects { o ->
            add(
                CategoryNode(
                    id = o.str("id"),
                    parentId = o.str("parentId", "parent_id"),
                    sectionType = o.str("sectionType", "section_type", default = "CUSTOM"),
                    title = o.str("title"),
                    slug = o.str("slug"),
                    description = o.str("description"),
                    imageUrl = o.str("imageUrl", "image_url"),
                    sortOrder = o.lng("sortOrder", "sort_order"),
                    active = o.bool("active", default = true)
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapPages(arr: JSONArray): List<CmsPage> = buildList {
        arr.mapObjects { o ->
            add(
                CmsPage(
                    id = o.str("id"),
                    categoryId = o.str("categoryId", "category_id"),
                    title = o.str("title"),
                    content = o.str("content"),
                    coverImage = o.str("coverImage", "cover_image"),
                    status = o.str("status", default = "PUBLISHED"),
                    sortOrder = o.lng("sortOrder", "sort_order")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapMediaItems(arr: JSONArray): List<MediaItem> = buildList {
        arr.mapObjects { o ->
            add(
                MediaItem(
                    id = o.str("id"),
                    title = o.str("title"),
                    description = o.str("description"),
                    mediaType = o.str("mediaType", "media_type", default = "APARAT"),
                    sourceUrl = o.str("sourceUrl", "source_url"),
                    embedUrl = o.str("embedUrl", "embed_url"),
                    thumbnailUrl = o.str("thumbnailUrl", "thumbnail_url"),
                    duration = o.str("duration"),
                    categoryId = o.str("categoryId", "category_id"),
                    sourceSection = o.str("sourceSection", "source_section"),
                    instrumentTag = o.str("instrumentTag", "instrument_tag"),
                    genreTag = o.str("genreTag", "genre_tag"),
                    viewCount = o.lng("viewCount", "view_count"),
                    approved = o.bool("approved", default = true),
                    featured = o.bool("featured"),
                    active = o.bool("active", default = true),
                    sortOrder = o.lng("sortOrder", "sort_order")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapExternalLinks(arr: JSONArray): List<ExternalLink> = buildList {
        arr.mapObjects { o ->
            add(
                ExternalLink(
                    id = o.str("id"),
                    title = o.str("title"),
                    url = o.str("url"),
                    linkType = o.str("linkType", "link_type", default = "WEBSITE"),
                    description = o.str("description"),
                    categoryId = o.str("categoryId", "category_id"),
                    imageUrl = o.str("imageUrl", "image_url"),
                    openMode = o.str("openMode", "open_mode", default = "IN_APP"),
                    publishDate = o.str("publishDate", "publish_date"),
                    expiresAt = o.str("expiresAt", "expires_at"),
                    active = o.bool("active", default = true)
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapEvents(arr: JSONArray): List<MusicEvent> = buildList {
        arr.mapObjects { o ->
            add(
                MusicEvent(
                    id = o.str("id"),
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
                    status = o.str("status", default = EventLifecycleStatus.PUBLISHED.key),
                    subtitle = o.str("subtitle"),
                    shortDescription = o.str("shortDescription", "short_description"),
                    categoryId = o.str("categoryId", "category_id", default = "cat_music_nights"),
                    organizer = o.str("organizer"),
                    organizationId = o.str("organizationId", "organization_id"),
                    startEpochMs = o.lng("startEpochMs", "start_epoch_ms"),
                    endEpochMs = o.lng("endEpochMs", "end_epoch_ms"),
                    publishAtEpochMs = o.lng("publishAtEpochMs", "publish_at_epoch_ms"),
                    timezoneId = o.str("timezoneId", "timezone_id", default = "Asia/Tehran"),
                    city = o.str("city", default = "کرمانشاه"),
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
                    priorityOrder = o.lng("priorityOrder", "priority_order"),
                    featuredOnHome = o.bool("featuredOnHome", "featured_on_home"),
                    createdBy = o.str("createdBy", "created_by"),
                    updatedBy = o.str("updatedBy", "updated_by")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapWorkshops(arr: JSONArray): List<Workshop> = buildList {
        arr.mapObjects { o ->
            add(
                Workshop(
                    id = o.str("id"),
                    title = o.str("title"),
                    instructor = o.str("instructor"),
                    free = o.bool("free", "is_free", default = true),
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
                    categoryKey = o.str("categoryKey", "category_key", default = "general"),
                    active = o.bool("active", default = true)
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapArtists(arr: JSONArray): List<Artist> = buildList {
        arr.mapObjects { o ->
            add(
                Artist(
                    id = o.str("id"),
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
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapVenues(arr: JSONArray): List<Venue> = buildList {
        arr.mapObjects { o ->
            add(
                Venue(
                    id = o.str("id"),
                    venueType = o.str("venueType", "venue_type", default = "HALL"),
                    genreKey = o.str("genreKey", "genre_key", default = "intro"),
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
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapCampaigns(arr: JSONArray): List<Campaign> = buildList {
        arr.mapObjects { o ->
            val rawConditions = o.str("conditions")
            val (cleanCond, decodedReqs, decodedVenues) = CampaignRequirementsCodec.decodeFromConditions(rawConditions)
            add(
                Campaign(
                    id = o.str("id"),
                    title = o.str("title"),
                    colorCategory = o.str("colorCategory", "color_category", default = "RED"),
                    ounBaMan = o.bool("ounBaMan", "oun_ba_man"),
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
                    status = o.str("status", default = "ACTIVE"),
                    requirements = decodedReqs,
                    linkedVenueNames = decodedVenues
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapStores(arr: JSONArray): List<Store> = buildList {
        arr.mapObjects { o ->
            add(
                Store(
                    id = o.str("id"),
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
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapContactSettings(arr: JSONArray): ContactSettings? {
        val o = arr.optJSONObject(0) ?: return null
        val d = ContactSettings()
        return ContactSettings(
            id = o.str("id", default = "default"),
            academyName = o.str("academyName", "academy_name", default = d.academyName),
            teacherName = o.str("teacherName", "teacher_name"),
            primaryPhone = o.str("primaryPhone", "primary_phone", default = d.primaryPhone),
            supportText = o.str("supportText", "support_text", default = d.supportText),
            aboutText = o.str("aboutText", "about_text", default = d.aboutText),
            workingHours = o.str("workingHours", "working_hours"),
            address = o.str("address", default = d.address),
            socialLinks = o.str("socialLinks", "social_links")
        )
    }

    fun mapOrganizations(arr: JSONArray): List<OrganizationItem> = buildList {
        arr.mapObjects { o ->
            add(
                OrganizationItem(
                    id = o.str("id"),
                    name = o.str("name"),
                    shortTitle = o.str("shortTitle", "short_title"),
                    categoryType = o.str("categoryType", "category_type", default = "انجمن"),
                    description = o.str("description"),
                    services = o.str("services"),
                    activities = o.str("activities"),
                    contactInfo = o.str("contactInfo", "contact_info"),
                    membershipLink = o.str("membershipLink", "membership_link"),
                    imageUrl = o.str("imageUrl", "image_url"),
                    sectorKey = o.str("sectorKey", "sector_key"),
                    sortOrder = o.lng("sortOrder", "sort_order"),
                    active = o.bool("active", default = true)
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapFloors(arr: JSONArray): List<ElevatorFloor> = buildList {
        arr.mapObjects { o ->
            add(
                ElevatorFloor(
                    id = o.str("id"),
                    floorNumber = o.lng("floorNumber", "floor_number", default = 1L),
                    title = o.str("title"),
                    sectionName = o.str("sectionName", "section_name"),
                    intro = o.str("intro"),
                    services = o.str("services"),
                    audience = o.str("audience"),
                    routeKey = o.str("routeKey", "route_key", default = "HOME"),
                    sortOrder = o.lng("sortOrder", "sort_order"),
                    active = o.bool("active", default = true)
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapPositions(arr: JSONArray): List<PositionConfig> = buildList {
        arr.mapObjects { o ->
            add(
                PositionConfig(
                    id = o.str("id"),
                    positionKey = o.str("positionKey", "position_key", default = "PUBLIC"),
                    title = o.str("title"),
                    subtitle = o.str("subtitle"),
                    intro = o.str("intro"),
                    conditions = o.str("conditions"),
                    services = o.str("services"),
                    imageUrl = o.str("imageUrl", "image_url"),
                    sortOrder = o.lng("sortOrder", "sort_order"),
                    active = o.bool("active", default = true)
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapSocialLinks(arr: JSONArray): List<SocialLinkItem> = buildList {
        arr.mapObjects { o ->
            add(
                SocialLinkItem(
                    id = o.str("id"),
                    platform = o.str("platform"),
                    title = o.str("title"),
                    url = o.str("url"),
                    iconKey = o.str("iconKey", "icon_key", default = "link"),
                    sortOrder = o.lng("sortOrder", "sort_order"),
                    active = o.bool("active", default = true)
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapHouses(arr: JSONArray): List<InstrumentHouse> = buildList {
        arr.mapObjects { o ->
            add(
                InstrumentHouse(
                    id = o.str("id"),
                    name = o.str("name"),
                    instrumentName = o.str("instrumentName", "instrument_name"),
                    description = o.str("description"),
                    internalSpaceNote = o.str("internalSpaceNote", "internal_space_note"),
                    coordinatorInfo = o.str("coordinatorInfo", "coordinator_info"),
                    imageUrl = o.str("imageUrl", "image_url"),
                    sortOrder = o.lng("sortOrder", "sort_order"),
                    active = o.bool("active", default = true)
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapClubs(arr: JSONArray): List<GenreClub> = buildList {
        arr.mapObjects { o ->
            add(
                GenreClub(
                    id = o.str("id"),
                    name = o.str("name"),
                    genreName = o.str("genreName", "genre_name"),
                    description = o.str("description"),
                    internalSpaceNote = o.str("internalSpaceNote", "internal_space_note"),
                    coordinatorInfo = o.str("coordinatorInfo", "coordinator_info"),
                    imageUrl = o.str("imageUrl", "image_url"),
                    sortOrder = o.lng("sortOrder", "sort_order"),
                    active = o.bool("active", default = true)
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapProducts(arr: JSONArray): List<ProductItem> = buildList {
        arr.mapObjects { o ->
            add(
                ProductItem(
                    id = o.str("id"),
                    ownerType = o.str("ownerType", "owner_type", default = "STORE"),
                    ownerId = o.str("ownerId", "owner_id"),
                    ownerTitle = o.str("ownerTitle", "owner_title"),
                    title = o.str("title"),
                    description = o.str("description"),
                    productType = o.str("productType", "product_type", default = "PHYSICAL"),
                    categoryTitle = o.str("categoryTitle", "category_title"),
                    priceText = o.str("priceText", "price_text"),
                    saleStatus = o.str("saleStatus", "sale_status", default = "AVAILABLE"),
                    purchaseLink = o.str("purchaseLink", "purchase_link"),
                    imageUrl = o.str("imageUrl", "image_url"),
                    mediaUrl = o.str("mediaUrl", "media_url"),
                    relatedEventId = o.str("relatedEventId", "related_event_id"),
                    published = o.bool("published", default = true),
                    featuredInBargRizan = o.bool("featuredInBargRizan", "featured_in_barg_rizan"),
                    showcaseCategory = o.str("showcaseCategory", "showcase_category"),
                    showcaseRank = o.lng("showcaseRank", "showcase_rank"),
                    sortOrder = o.lng("sortOrder", "sort_order"),
                    active = o.bool("active", default = true)
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapNewsPosts(arr: JSONArray): List<NewsPost> = buildList {
        arr.mapObjects { o ->
            add(
                NewsPost(
                    id = o.str("id"),
                    title = o.str("title"),
                    summary = o.str("summary"),
                    body = o.str("body"),
                    category = o.str("category", default = NewsCategory.PROGRAMS.key),
                    publisherName = o.str("publisherName", "publisher_name", default = "روابط عمومی MOK"),
                    publishedAtText = o.str("publishedAtText", "published_at_text", "created_at"),
                    mediaType = o.str("mediaType", "media_type", default = "TEXT"),
                    imageUrl = o.str("imageUrl", "image_url"),
                    videoUrl = o.str("videoUrl", "video_url"),
                    downloadUrl = o.str("downloadUrl", "download_url"),
                    externalLink = o.str("externalLink", "external_link"),
                    likesCount = o.intVal("likesCount", "likes_count"),
                    commentsCount = o.intVal("commentsCount", "comments_count"),
                    published = o.bool("published", default = true),
                    pinned = o.bool("pinned"),
                    sortOrder = o.lng("sortOrder", "sort_order")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapNewsComments(arr: JSONArray): List<NewsComment> = buildList {
        arr.mapObjects { o ->
            add(
                NewsComment(
                    id = o.str("id"),
                    newsId = o.str("newsId", "news_id"),
                    userId = o.str("userId", "user_id"),
                    userName = o.str("userName", "user_name"),
                    body = o.str("body"),
                    createdAtText = o.str("createdAtText", "created_at_text", "created_at")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapInternalBanners(arr: JSONArray): List<InternalBanner> = buildList {
        arr.mapObjects { o ->
            add(
                InternalBanner(
                    id = o.str("id"),
                    title = o.str("title"),
                    subtitle = o.str("subtitle"),
                    ctaLabel = o.str("ctaLabel", "cta_label", default = "مشاهده"),
                    placement = o.str("placement", default = "ALL"),
                    targetRouteKey = o.str("targetRouteKey", "target_route_key", default = "PROGRAMS"),
                    accentColorHex = o.lng("accentColorHex", "accent_color_hex", default = 0xFF8C1D24),
                    active = o.bool("active", default = true),
                    sortOrder = o.lng("sortOrder", "sort_order")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapBargRizanEntries(arr: JSONArray): List<BargRizanMonthlyEntry> = buildList {
        arr.mapObjects { o ->
            val emojiMap = mutableMapOf<String, Int>()
            val emojisObj = o.optJSONObject("emojiCounts") ?: o.optJSONObject("emoji_counts")
            if (emojisObj != null) {
                val keys = emojisObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    emojiMap[k] = emojisObj.optInt(k, 0)
                }
            }
            add(
                BargRizanMonthlyEntry(
                    id = o.str("id"),
                    monthKey = o.str("monthKey", "month_key", default = "esfand_1404"),
                    monthTitle = o.str("monthTitle", "month_title", default = "اسفند ۱۴۰۴"),
                    isCurrentMonth = o.bool("isCurrentMonth", "is_current_month", default = true),
                    performerOrGroupName = o.str("performerOrGroupName", "performer_or_group_name"),
                    title = o.str("title"),
                    intro = o.str("intro"),
                    fullStory = o.str("fullStory", "full_story"),
                    organizationTitle = o.str("organizationTitle", "organization_title"),
                    genreOrInstrument = o.str("genreOrInstrument", "genre_or_instrument"),
                    mediaId = o.str("mediaId", "media_id"),
                    videoUrl = o.str("videoUrl", "video_url"),
                    likesCount = o.intVal("likesCount", "likes_count"),
                    commentsCount = o.intVal("commentsCount", "comments_count"),
                    emojiCounts = emojiMap,
                    status = o.str("status", default = "APPROVED"),
                    challengerNote = o.str("challengerNote", "challenger_note")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapBargRizanComments(arr: JSONArray): List<BargRizanComment> = buildList {
        arr.mapObjects { o ->
            add(
                BargRizanComment(
                    id = o.str("id"),
                    entryId = o.str("entryId", "entry_id"),
                    userId = o.str("userId", "user_id"),
                    userName = o.str("userName", "user_name"),
                    body = o.str("body"),
                    createdAtText = o.str("createdAtText", "created_at_text", default = "هم‌اکنون")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapChatRooms(arr: JSONArray): List<ChatRoom> = buildList {
        arr.mapObjects { o ->
            add(
                ChatRoom(
                    id = o.str("id"),
                    title = o.str("title"),
                    roomType = o.str("roomType", "room_type", default = "HOUSE"),
                    scopeKey = o.str("scopeKey", "scope_key"),
                    description = o.str("description"),
                    allowMedia = o.bool("allowMedia", "allow_media", default = true),
                    memberIds = o.strList("memberIds", "member_ids"),
                    createdBy = o.str("createdBy", "created_by"),
                    active = o.bool("active", default = true)
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapChatMessages(arr: JSONArray): List<ChatMessage> = buildList {
        arr.mapObjects { o ->
            val reactionsMap = mutableMapOf<String, List<String>>()
            val rxObj = o.optJSONObject("reactions")
            if (rxObj != null) {
                val keys = rxObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    reactionsMap[k] = rxObj.strList(k)
                }
            }
            add(
                ChatMessage(
                    id = o.str("id"),
                    roomId = o.str("roomId", "room_id"),
                    senderId = o.str("senderId", "sender_id"),
                    senderName = o.str("senderName", "sender_name"),
                    senderRole = o.str("senderRole", "sender_role", default = "USER"),
                    messageType = o.str("messageType", "message_type", default = "TEXT"),
                    text = o.str("text", "body"),
                    attachmentUrl = o.str("attachmentUrl", "attachment_url"),
                    sharedWorkTitle = o.str("sharedWorkTitle", "shared_work_title"),
                    replyToId = o.str("replyToId", "reply_to_id"),
                    replyPreview = o.str("replyPreview", "reply_preview"),
                    attachmentName = o.str("attachmentName", "attachment_name"),
                    attachmentSizeBytes = o.lng("attachmentSizeBytes", "attachment_size_bytes"),
                    attachmentMime = o.str("attachmentMime", "attachment_mime"),
                    readBy = o.strList("readBy", "read_by"),
                    reactions = reactionsMap,
                    durationSec = o.intVal("durationSec", "duration_sec"),
                    deliveryStatus = o.str("deliveryStatus", "delivery_status", default = "SENT"),
                    createdAtText = o.str("createdAtText", "created_at_text", "created_at")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapChatReports(arr: JSONArray): List<ChatReport> = buildList {
        arr.mapObjects { o ->
            add(
                ChatReport(
                    id = o.str("id"),
                    reporterId = o.str("reporterId", "reporter_id"),
                    reporterName = o.str("reporterName", "reporter_name"),
                    roomId = o.str("roomId", "room_id"),
                    messageId = o.str("messageId", "message_id"),
                    reportedUserId = o.str("reportedUserId", "reported_user_id"),
                    reportedUserName = o.str("reportedUserName", "reported_user_name"),
                    reason = o.str("reason"),
                    status = o.str("status", default = "NEW")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapBlockedUsers(arr: JSONArray): List<BlockedUser> = buildList {
        arr.mapObjects { o ->
            add(
                BlockedUser(
                    id = o.str("id"),
                    blockerId = o.str("blockerId", "blocker_id"),
                    blockedUserId = o.str("blockedUserId", "blocked_user_id"),
                    blockedUserName = o.str("blockedUserName", "blocked_user_name")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapGroupProductions(arr: JSONArray): List<GroupProductionRequest> = buildList {
        arr.mapObjects { o ->
            add(
                GroupProductionRequest(
                    id = o.str("id"),
                    userId = o.str("userId", "user_id"),
                    title = o.str("title"),
                    membersSummary = o.str("membersSummary", "members_summary"),
                    organizationId = o.str("organizationId", "organization_id"),
                    organizationTitle = o.str("organizationTitle", "organization_title"),
                    activityType = o.str("activityType", "activity_type"),
                    genre = o.str("genre"),
                    neededInstruments = o.str("neededInstruments", "needed_instruments"),
                    projectDetails = o.str("projectDetails", "project_details"),
                    rehearsalVenue = o.str("rehearsalVenue", "rehearsal_venue"),
                    status = o.str("status", default = "PENDING"),
                    adminNote = o.str("adminNote", "admin_note")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapTickets(arr: JSONArray): List<SupportTicket> = buildList {
        arr.mapObjects { o ->
            val internalNotes = AdminCrmJsonMappers.mapInternalNotes(o.optJSONArray("internalNotes"))
            add(
                SupportTicket(
                    id = o.str("id"),
                    ticketCode = o.str("ticketCode", "ticket_code"),
                    userId = o.str("userId", "user_id"),
                    userName = o.str("userName", "user_name"),
                    phone = o.str("phone"),
                    subject = o.str("subject"),
                    category = o.str("category", default = "GENERAL"),
                    status = o.str("status", default = "OPEN"),
                    priority = o.str("priority", default = "NORMAL"),
                    assignedAdminUsername = o.str("assignedAdminUsername", "assigned_admin_username"),
                    assignedAdminTitle = o.str("assignedAdminTitle", "assigned_admin_title"),
                    assignedAtText = o.str("assignedAt", "assigned_at"),
                    lastResponseAtText = o.str("lastResponseAt", "last_response_at"),
                    lastResponderIsAdmin = o.bool("lastResponderIsAdmin", "last_responder_is_admin"),
                    messagesCount = o.intVal("messagesCount", "messages_count"),
                    internalNotesCount = o.intVal("internalNotesCount", default = internalNotes.size),
                    internalNotes = internalNotes,
                    createdAtText = o.str("createdAtText", "created_at_text", "created_at")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapTicketMessages(arr: JSONArray): List<SupportTicketMessage> = buildList {
        arr.mapObjects { o ->
            var body = o.str("body")
            var messageType = o.str("messageType", "message_type", default = "TEXT")
            var audioUrl = o.str("audioUrl", "audio_url")
            var audioFileName = o.str("audioFileName", "audio_file_name")
            var audioMime = o.str("audioMime", "audio_mime")
            var audioSizeBytes = o.lng("audioSizeBytes", "audio_size_bytes")
            var durationSec = o.intVal("durationSec", "duration_sec")

            if (body.startsWith(VOICE_PREFIX) && body.endsWith(VOICE_SUFFIX)) {
                val embedded = body.removePrefix(VOICE_PREFIX).removeSuffix(VOICE_SUFFIX).trim()
                runCatching {
                    val vObj = JSONObject(embedded)
                    messageType = vObj.str("messageType", "message_type", default = "VOICE")
                    audioUrl = vObj.str("audioUrl", "audio_url", default = audioUrl)
                    audioFileName = vObj.str("audioFileName", "audio_file_name", default = audioFileName)
                    audioMime = vObj.str("audioMime", "audio_mime", default = audioMime)
                    audioSizeBytes = vObj.lng("audioSizeBytes", "audio_size_bytes", default = audioSizeBytes)
                    durationSec = vObj.intVal("durationSec", "duration_sec", default = durationSec)
                    body = vObj.str("caption", "body")
                }
            }

            add(
                SupportTicketMessage(
                    id = o.str("id"),
                    ticketId = o.str("ticketId", "ticket_id"),
                    senderId = o.str("senderId", "sender_id"),
                    senderName = o.str("senderName", "sender_name"),
                    isAdmin = o.bool("isAdmin", "is_admin"),
                    body = body,
                    messageType = messageType,
                    audioUrl = audioUrl,
                    audioFileName = audioFileName,
                    audioMime = audioMime,
                    audioSizeBytes = audioSizeBytes,
                    durationSec = durationSec,
                    createdAtText = o.str("createdAtText", "created_at_text", "created_at")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapNotifications(arr: JSONArray): List<AppNotification> = buildList {
        arr.mapObjects { o ->
            add(
                AppNotification(
                    id = o.str("id"),
                    targetUserId = o.str("targetUserId", "target_user_id"),
                    targetUserIds = o.strList("targetUserIds", "target_user_ids"),
                    targetRole = o.str("targetRole", "target_role"),
                    targetOrganizationId = o.str("targetOrganizationId", "target_organization_id"),
                    targetSectionType = o.str("targetSectionType", "target_section_type"),
                    targetSectionId = o.str("targetSectionId", "target_section_id"),
                    targetMembershipStatus = o.str("targetMembershipStatus", "target_membership_status"),
                    targetSubscriptionStatus = o.str("targetSubscriptionStatus", "target_subscription_status"),
                    expiringWithinDays = o.intVal("expiringWithinDays", "expiring_within_days"),
                    audienceMode = o.str("audienceMode", "audience_mode", default = "ALL"),
                    targetSummary = o.str("targetSummary", "target_summary"),
                    targetedRecipientsCount = o.intVal("targetedRecipientsCount", "targeted_recipients_count"),
                    targetedTokensCount = o.intVal("targetedTokensCount", "targeted_tokens_count"),
                    title = o.str("title"),
                    body = o.str("body"),
                    category = o.str("category", default = "ANNOUNCEMENT"),
                    routeKey = o.str("routeKey", "route_key", default = "HOME"),
                    imageUrl = o.str("imageUrl", "image_url"),
                    targetVersionCode = o.intVal("targetVersionCode", "target_version_code"),
                    targetVersionName = o.str("targetVersionName", "target_version_name"),
                    downloadUrl = o.str("downloadUrl", "download_url"),
                    actionLabel = o.str("actionLabel", "action_label"),
                    publishedAtText = o.str("publishedAtText", "published_at_text", "published_at"),
                    status = o.str("status", default = "PUBLISHED"),
                    scheduledAt = o.str("scheduledAt", "scheduled_at"),
                    deliveryStatus = o.str("deliveryStatus", "delivery_status", default = "DISPATCHED_PULL_READY"),
                    deliveredCount = o.intVal("deliveredCount", "delivered_count"),
                    failedCount = o.intVal("failedCount", "failed_count"),
                    readBy = o.strList("readBy", "read_by"),
                    isRead = o.bool("isRead", "is_read"),
                    createdAtText = o.str("createdAtText", "created_at_text", "created_at")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapUserRequest(o: JSONObject): UserRequest {
        val history = buildList {
            val arr = o.optJSONArray("statusHistory") ?: o.optJSONArray("status_history")
            arr?.mapObjects { h ->
                add(
                    RequestStatusHistoryEntry(
                        fromStatus = h.str("fromStatus", "from_status"),
                        toStatus = h.str("toStatus", "to_status"),
                        adminId = h.str("adminId", "admin_id"),
                        adminRole = h.str("adminRole", "admin_role"),
                        timestamp = h.str("timestamp"),
                        codeGenerated = h.bool("codeGenerated", "code_generated"),
                        note = h.str("note")
                    )
                )
            }
        }
        return UserRequest(
            id = o.str("id"),
            userId = o.str("userId", "user_id"),
            userName = o.str("userName", "user_name"),
            phone = o.str("phone"),
            requestType = o.str("requestType", "request_type", default = "CONTACT"),
            targetTitle = o.str("targetTitle", "target_title"),
            description = o.str("description"),
            organizationId = o.str("organizationId", "organization_id"),
            participantRole = o.str("participantRole", "participant_role"),
            instrument = o.str("instrument"),
            ambassadorId = o.str("ambassadorId", "ambassador_id"),
            ambassadorName = o.str("ambassadorName", "ambassador_name"),
            status = o.str("status", default = "NEW"),
            assignedTo = o.str("assignedTo", "assigned_to"),
            reviewNotes = o.str("reviewNotes", "review_notes"),
            oneTimeCode = o.str("oneTimeCode", "one_time_code"),
            codeGeneratedAt = o.str("codeGeneratedAt", "code_generated_at"),
            codeUsedAt = o.str("codeUsedAt", "code_used_at"),
            reviewedByAdminId = o.str("reviewedByAdminId", "reviewed_by", "reviewed_by_admin_id"),
            reviewedAt = o.str("reviewedAt", "reviewed_at"),
            statusHistory = history
        )
    }

    fun mapUserRequests(arr: JSONArray): List<UserRequest> = buildList {
        arr.mapObjects { o -> add(mapUserRequest(o)) }
    }.distinctByNormalizedId { it.id }

    fun mapOrgMemberships(arr: JSONArray): List<OrganizationMembershipItem> = buildList {
        arr.mapObjects { o ->
            add(
                OrganizationMembershipItem(
                    id = o.str("id"),
                    userId = o.str("userId", "user_id"),
                    userName = o.str("userName", "user_name"),
                    userPhone = o.str("userPhone", "user_phone", "phone"),
                    organizationId = o.str("organizationId", "organization_id"),
                    trackKey = o.str("trackKey", "track_key", default = "PUBLIC"),
                    subUnit = o.str("subUnit", "sub_unit"),
                    status = o.str("status", default = "PENDING"),
                    oneTimeCode = o.str("oneTimeCode", "one_time_code"),
                    codeGeneratedAt = o.str("codeGeneratedAt", "code_generated_at"),
                    codeUsedAt = o.str("codeUsedAt", "code_used_at"),
                    reviewedByAdminId = o.str("reviewedByAdminId", "reviewed_by"),
                    reviewedAt = o.str("reviewedAt", "reviewed_at"),
                    reviewNotes = o.str("reviewNotes", "review_notes")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapAppUsers(arr: JSONArray): List<AppUser> = buildList {
        arr.mapObjects { o ->
            val id = o.str("id")
            val permsRaw = o.optJSONArray("permissions")?.let { pArr ->
                buildList {
                    for (i in 0 until pArr.length()) {
                        val s = pArr.optString(i).trim()
                        if (s.isNotBlank()) add(s)
                    }
                }.joinToString(",")
            } ?: o.str("permissions")
            add(
                AppUser(
                    id = id,
                    userId = o.str("userId", "user_id", default = id),
                    name = o.str("name", "display_name", "displayName"),
                    phone = o.str("phone"),
                    role = o.str("role", default = "USER"),
                    angelsStatus = o.str("angelsStatus", "angels_status", default = "NONE"),
                    angelsColorGroup = o.str("angelsColorGroup", "angels_color_group", default = "NONE"),
                    studentVerified = o.bool("studentVerified", "student_verified"),
                    organizationId = o.str("organizationId", "organization_id"),
                    position = o.str("position", default = "PUBLIC"),
                    permissions = permsRaw,
                    managedOrganizationId = o.str("managedOrganizationId", "managed_organization_id"),
                    displayTitle = o.str("displayTitle", "display_title"),
                    isRevoked = o.bool("isRevoked", "is_revoked"),
                    sessionVersion = o.lng("sessionVersion", "session_version", default = 1L)
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapAuditLogs(arr: JSONArray): List<AdminAuditLog> = buildList {
        arr.mapObjects { o ->
            add(
                AdminAuditLog(
                    id = o.str("id"),
                    actorUsername = o.str("actorUsername", "actor_username"),
                    actorRole = o.str("actorRole", "actor_role"),
                    actionType = o.str("actionType", "action_type"),
                    targetType = o.str("targetType", "target_type"),
                    targetId = o.str("targetId", "target_id"),
                    summary = o.str("summary"),
                    createdAt = o.str("createdAt", "created_at")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapEventCountdownTimers(arr: JSONArray): List<EventCountdownTimer> = buildList {
        arr.mapObjects { o ->
            add(
                EventCountdownTimer(
                    id = o.str("id"),
                    title = o.str("title"),
                    eventDateText = o.str("eventDateText", "event_date_text"),
                    eventTimeText = o.str("eventTimeText", "event_time_text"),
                    targetEpochMs = o.lng("targetEpochMs", "target_epoch_ms"),
                    description = o.str("description"),
                    location = o.str("location"),
                    contactPhone = o.str("contactPhone", "contact_phone"),
                    ticketUrl = o.str("ticketUrl", "ticket_url"),
                    categoryScope = o.str("categoryScope", "category_scope", default = CountdownScope.ALL.key),
                    active = o.bool("active", default = true),
                    createdBy = o.str("createdBy", "created_by"),
                    sortOrder = o.lng("sortOrder", "sort_order"),
                    eventId = o.str("eventId", "event_id"),
                    displayTitle = o.str("displayTitle", "display_title"),
                    subText = o.str("subText", "sub_text"),
                    posterUrl = o.str("posterUrl", "poster_url"),
                    registrationUrl = o.str("registrationUrl", "registration_url"),
                    displayStartEpochMs = o.lng("displayStartEpochMs", "display_start_epoch_ms"),
                    showDays = o.bool("showDays", "show_days", default = true),
                    showHours = o.bool("showHours", "show_hours", default = true),
                    showMinutes = o.bool("showMinutes", "show_minutes", default = true),
                    showSeconds = o.bool("showSeconds", "show_seconds", default = true),
                    expiredMessage = o.str("expiredMessage", "expired_message", default = "این رویداد هم‌اکنون در حال برگزاری یا به پایان رسیده است."),
                    cancelledMessage = o.str("cancelledMessage", "cancelled_message", default = "این رویداد توسط برگزارکننده لغو شده است."),
                    displayPlacement = o.str("displayPlacement", "display_placement", default = TimerDisplayPlacement.HOME_AND_EVENT.key),
                    campaignId = o.str("campaignId", "campaign_id")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapFreeThinkingChairs(arr: JSONArray): List<FreeThinkingChair> = buildList {
        arr.mapObjects { o ->
            val speakers = buildList {
                o.optJSONArray("speakers")?.mapObjects { s ->
                    add(
                        ChairSpeaker(
                            id = s.str("id"),
                            name = s.str("name"),
                            info = s.str("info"),
                            photoUrl = s.str("photoUrl", "photo_url")
                        )
                    )
                }
            }
            add(
                FreeThinkingChair(
                    id = o.str("id"),
                    title = o.str("title"),
                    topic = o.str("topic"),
                    description = o.str("description"),
                    dateText = o.str("dateText", "date_text"),
                    timeText = o.str("timeText", "time_text"),
                    location = o.str("location"),
                    moderatorName = o.str("moderatorName", "moderator_name"),
                    capacity = o.intVal("capacity", default = 40),
                    status = o.str("status", default = "UPCOMING"),
                    allowSpeakerProposal = o.bool("allowSpeakerProposal", "allow_speaker_proposal", default = true),
                    organizationId = o.str("organizationId", "organization_id"),
                    active = o.bool("active", default = true),
                    sortOrder = o.lng("sortOrder", "sort_order"),
                    speakers = speakers,
                    agreeCount = o.intVal("agreeCount", "agree_count"),
                    disagreeCount = o.intVal("disagreeCount", "disagree_count")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapChairRegistrations(arr: JSONArray): List<ChairRegistration> = buildList {
        arr.mapObjects { o ->
            add(
                ChairRegistration(
                    id = o.str("id"),
                    chairId = o.str("chairId", "chair_id"),
                    chairTitle = o.str("chairTitle", "chair_title"),
                    userId = o.str("userId", "user_id"),
                    fullName = o.str("fullName", "full_name"),
                    phone = o.str("phone"),
                    registrationKind = o.str("registrationKind", "registration_kind", default = "ATTENDEE"),
                    proposedTopic = o.str("proposedTopic", "proposed_topic"),
                    notes = o.str("notes"),
                    status = o.str("status", default = "PENDING"),
                    adminNote = o.str("adminNote", "admin_note"),
                    createdAtText = o.str("createdAtText", "created_at_text", "created_at")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    // Delegated Portal Config Mappers & Encoders
    fun mapOunBaManConfig(obj: JSONObject?): OunBaManConfig? = PortalConfigMappers.mapOunBaManConfig(obj)
    fun mapRegistrationFormConfig(obj: JSONObject?): RegistrationFormConfig? = PortalConfigMappers.mapRegistrationFormConfig(obj)
    fun mapHomeEventsDisplayConfig(obj: JSONObject?): HomeEventsDisplayConfig? = PortalConfigMappers.mapHomeEventsDisplayConfig(obj)
    fun encodeHomeEventsDisplayConfig(config: HomeEventsDisplayConfig): JSONObject = PortalConfigMappers.encodeHomeEventsDisplayConfig(config)
    fun mapEventCategories(arr: JSONArray): List<EventCategory> = PortalConfigMappers.mapEventCategories(arr)
    fun mapEventCategoriesFromConfig(obj: JSONObject?): List<EventCategory> = PortalConfigMappers.mapEventCategoriesFromConfig(obj)
    fun encodeEventCategoriesForConfig(list: List<EventCategory>): JSONObject = PortalConfigMappers.encodeEventCategoriesForConfig(list)
    fun mapClubPublicPrograms(obj: JSONObject?): List<ClubPublicProgram> = PortalConfigMappers.mapClubPublicPrograms(obj)
    fun encodeClubPublicPrograms(list: List<ClubPublicProgram>): JSONObject = PortalConfigMappers.encodeClubPublicPrograms(list)
    fun mapMusicClinicProblems(obj: JSONObject?): List<MusicClinicProblemAxis> = PortalConfigMappers.mapMusicClinicProblems(obj)
    fun encodeMusicClinicProblems(list: List<MusicClinicProblemAxis>): JSONObject = PortalConfigMappers.encodeMusicClinicProblems(list)
    fun mapHouseSubscriptionConfigs(obj: JSONObject?): List<HouseSubscriptionConfig> = PortalConfigMappers.mapHouseSubscriptionConfigs(obj)
    fun encodeHouseSubscriptionConfigs(list: List<HouseSubscriptionConfig>): JSONObject = PortalConfigMappers.encodeHouseSubscriptionConfigs(list)
    fun mapClubSubscriptionConfigs(obj: JSONObject?): List<ClubSubscriptionConfig> = PortalConfigMappers.mapClubSubscriptionConfigs(obj)
    fun encodeClubSubscriptionConfigs(list: List<ClubSubscriptionConfig>): JSONObject = PortalConfigMappers.encodeClubSubscriptionConfigs(list)
    fun mapSpaceMemberships(obj: JSONObject?): List<SpaceSubscriptionMember> = PortalConfigMappers.mapSpaceMemberships(obj)
    fun encodeSpaceMemberships(list: List<SpaceSubscriptionMember>): JSONObject = PortalConfigMappers.encodeSpaceMemberships(list)
    fun mapClubExecutiveRequests(obj: JSONObject?): List<ClubExecutiveRequest> = PortalConfigMappers.mapClubExecutiveRequests(obj)
    fun encodeClubExecutiveRequests(list: List<ClubExecutiveRequest>): JSONObject = PortalConfigMappers.encodeClubExecutiveRequests(list)
    fun mapManagedHallBanners(obj: JSONObject?): List<ManagedHallBanner> = PortalConfigMappers.mapManagedHallBanners(obj)
    fun encodeManagedHallBanners(list: List<ManagedHallBanner>): JSONObject = PortalConfigMappers.encodeManagedHallBanners(list)
    fun mapBtmoShowcaseConfig(obj: JSONObject?): BtmoShowcaseConfig? = PortalConfigMappers.mapBtmoShowcaseConfig(obj)
    fun encodeBtmoShowcaseConfig(config: BtmoShowcaseConfig): JSONObject = PortalConfigMappers.encodeBtmoShowcaseConfig(config)
    fun mapBargRizanArchiveVideos(obj: JSONObject?): List<BargRizanArchiveVideo> = PortalConfigMappers.mapBargRizanArchiveVideos(obj)
    fun encodeBargRizanArchiveVideos(list: List<BargRizanArchiveVideo>): JSONObject = PortalConfigMappers.encodeBargRizanArchiveVideos(list)
    fun mapChairMetaConfigs(obj: JSONObject?): List<ChairMetaConfig> = PortalConfigMappers.mapChairMetaConfigs(obj)
    fun encodeChairMetaConfigs(list: List<ChairMetaConfig>): JSONObject = PortalConfigMappers.encodeChairMetaConfigs(list)
    fun mapEventBannerConfigs(obj: JSONObject?): List<EventBannerConfig> = PortalConfigMappers.mapEventBannerConfigs(obj)
    fun encodeEventBannerConfigs(list: List<EventBannerConfig>): JSONObject = PortalConfigMappers.encodeEventBannerConfigs(list)
    fun mapEventCalendarEntries(obj: JSONObject?): List<EventCalendarEntry> = PortalConfigMappers.mapEventCalendarEntries(obj)
    fun encodeEventCalendarEntries(list: List<EventCalendarEntry>): JSONObject = PortalConfigMappers.encodeEventCalendarEntries(list)
    fun mapDebateTopicConfig(obj: JSONObject?): DebateTopicConfig? = PortalConfigMappers.mapDebateTopicConfig(obj)
    fun encodeDebateTopicConfig(config: DebateTopicConfig): JSONObject = PortalConfigMappers.encodeDebateTopicConfig(config)
    fun mapDebateParticipants(obj: JSONObject?): List<DebateParticipantRecord> = PortalConfigMappers.mapDebateParticipants(obj)
    fun encodeDebateParticipants(list: List<DebateParticipantRecord>): JSONObject = PortalConfigMappers.encodeDebateParticipants(list)
    fun mapOunBaManViewpoints(obj: JSONObject?): List<OunBaManViewpoint> = PortalConfigMappers.mapOunBaManViewpoints(obj)
    fun encodeOunBaManViewpoints(list: List<OunBaManViewpoint>): JSONObject = PortalConfigMappers.encodeOunBaManViewpoints(list)
    fun mapOunBaManNeeds(obj: JSONObject?): List<OunBaManNeedItem> = PortalConfigMappers.mapOunBaManNeeds(obj)
    fun encodeOunBaManNeeds(list: List<OunBaManNeedItem>): JSONObject = PortalConfigMappers.encodeOunBaManNeeds(list)
    fun mapEventRegistrations(obj: JSONObject?): List<EventRegistrationApplication> = PortalConfigMappers.mapEventRegistrations(obj)
    fun encodeEventRegistrations(list: List<EventRegistrationApplication>): JSONObject = PortalConfigMappers.encodeEventRegistrations(list)
    fun mapNotableMembersTable(arr: JSONArray): List<NotableMember> = PortalConfigMappers.mapNotableMembersTable(arr)
    fun mapNotableMembers(obj: JSONObject?): List<NotableMember> = PortalConfigMappers.mapNotableMembers(obj)
    fun encodeNotableMembers(list: List<NotableMember>): JSONObject = PortalConfigMappers.encodeNotableMembers(list)
    fun mapSuggestionsTable(arr: JSONArray): List<SuggestionItem> = PortalConfigMappers.mapSuggestionsTable(arr)
    fun mapSuggestions(obj: JSONObject?): List<SuggestionItem> = PortalConfigMappers.mapSuggestions(obj)
    fun encodeSuggestions(list: List<SuggestionItem>): JSONObject = PortalConfigMappers.encodeSuggestions(list)
}
