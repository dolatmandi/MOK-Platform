package com.example.data.mapper

import com.example.data.model.BargRizanArchiveVideo
import com.example.data.model.BtmoShowcaseConfig
import com.example.data.model.ChairMetaConfig
import com.example.data.model.ChairSpeaker
import com.example.data.model.ClubExecutiveRequest
import com.example.data.model.ClubPublicProgram
import com.example.data.model.ClubSubscriptionConfig
import com.example.data.model.DebateParticipantRecord
import com.example.data.model.DebateTopicConfig
import com.example.data.model.EventApplicationStatus
import com.example.data.model.EventBannerConfig
import com.example.data.model.EventCalendarEntry
import com.example.data.model.EventCategory
import com.example.data.model.EventRegistrationApplication
import com.example.data.model.HomeEventsDisplayConfig
import com.example.data.model.HouseSubscriptionConfig
import com.example.data.model.ManagedHallBanner
import com.example.data.model.MusicClinicProblemAxis
import com.example.data.model.NotableMember
import com.example.data.model.NotableMemberSector
import com.example.data.model.OunBaManBranchConfig
import com.example.data.model.OunBaManConfig
import com.example.data.model.OunBaManNeedItem
import com.example.data.model.OunBaManNeedStatus
import com.example.data.model.OunBaManViewpoint
import com.example.data.model.RegistrationFormConfig
import com.example.data.model.RegistrationFormField
import com.example.data.model.SpaceSubscriptionMember
import com.example.data.model.SuggestionCategory
import com.example.data.model.SuggestionItem
import com.example.data.model.SuggestionStatus
import com.example.data.model.distinctByNormalizedId
import com.example.data.model.normalizeOunBaManHeroTitle
import org.json.JSONArray
import org.json.JSONObject

internal fun JSONObject.str(vararg keys: String, default: String = ""): String {
    for (k in keys) {
        if (has(k) && !isNull(k)) {
            val v = optString(k, "").trim()
            if (v.isNotEmpty() && !v.equals("null", ignoreCase = true)) return v
        }
    }
    return default
}

internal fun JSONObject.bool(vararg keys: String, default: Boolean = false): Boolean {
    for (k in keys) {
        if (has(k) && !isNull(k)) {
            val raw = opt(k)
            when (raw) {
                is Boolean -> return raw
                is Number -> return raw.toInt() != 0
                is String -> {
                    val s = raw.trim().lowercase()
                    if (s == "true" || s == "1") return true
                    if (s == "false" || s == "0") return false
                }
            }
        }
    }
    return default
}

internal fun JSONObject.lng(vararg keys: String, default: Long = 0L): Long {
    for (k in keys) {
        if (has(k) && !isNull(k)) {
            val raw = opt(k)
            when (raw) {
                is Number -> return raw.toLong()
                is String -> raw.trim().toLongOrNull()?.let { return it }
            }
        }
    }
    return default
}

internal fun JSONObject.intVal(vararg keys: String, default: Int = 0): Int =
    lng(*keys, default = default.toLong()).toInt()

internal fun JSONObject.strList(vararg keys: String): List<String> {
    for (k in keys) {
        val arr = optJSONArray(k) ?: continue
        return buildList {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i).trim()
                if (s.isNotBlank()) add(s)
            }
        }
    }
    return emptyList()
}

internal fun JSONArray.mapObjects(block: (JSONObject) -> Unit) {
    for (i in 0 until length()) {
        val o = optJSONObject(i) ?: continue
        block(o)
    }
}

internal object PortalConfigMappers {

    fun mapOunBaManConfig(obj: JSONObject?): OunBaManConfig? {
        if (obj == null || obj.length() == 0) return null
        val defaults = OunBaManConfig()
        val branchesArr = obj.optJSONArray("branches")
        val branches = if (branchesArr != null && branchesArr.length() > 0) {
            buildList {
                branchesArr.mapObjects { b ->
                    add(
                        OunBaManBranchConfig(
                            key = b.str("key", default = "DARK"),
                            title = b.str("title"),
                            subtitle = b.str("subtitle"),
                            description = b.str("description")
                        )
                    )
                }
            }
        } else {
            defaults.branches
        }
        val rawTitle = obj.str("heroTitle", "hero_title", default = defaults.heroTitle)
        return OunBaManConfig(
            heroTitle = normalizeOunBaManHeroTitle(rawTitle),
            heroSubtitle = obj.str("heroSubtitle", "hero_subtitle", default = defaults.heroSubtitle),
            mantleTitle = obj.str("mantleTitle", "mantle_title", default = defaults.mantleTitle),
            mantleDescription = obj.str("mantleDescription", "mantle_description", default = defaults.mantleDescription),
            crustTitle = obj.str("crustTitle", "crust_title", default = defaults.crustTitle),
            crustDescription = obj.str("crustDescription", "crust_description", default = defaults.crustDescription),
            waterTitle = obj.str("waterTitle", "water_title", default = defaults.waterTitle),
            waterDescription = obj.str("waterDescription", "water_description", default = defaults.waterDescription),
            branches = branches
        )
    }

    fun mapRegistrationFormConfig(obj: JSONObject?): RegistrationFormConfig? {
        if (obj == null || obj.length() == 0) return null
        val fieldsArr = obj.optJSONArray("fields") ?: JSONArray()
        val fields = buildList {
            fieldsArr.mapObjects { f ->
                add(
                    RegistrationFormField(
                        id = f.str("id"),
                        label = f.str("label"),
                        placeholder = f.str("placeholder"),
                        fieldType = f.str("fieldType", "field_type", default = "TEXT"),
                        step = f.intVal("step", default = 2),
                        required = f.bool("required", default = false),
                        options = f.strList("options"),
                        active = f.bool("active", default = true)
                    )
                )
            }
        }
        return RegistrationFormConfig(
            enabled = obj.bool("enabled", default = true),
            fields = fields
        )
    }

    fun mapHomeEventsDisplayConfig(obj: JSONObject?): HomeEventsDisplayConfig? {
        if (obj == null || obj.length() == 0) return null
        val defaults = HomeEventsDisplayConfig()
        val order = obj.strList("infoBlockOrder", "info_block_order").ifEmpty { defaults.infoBlockOrder }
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

    fun mapEventCategories(arr: JSONArray): List<EventCategory> = buildList {
        arr.mapObjects { o ->
            add(
                EventCategory(
                    id = o.str("id"),
                    title = o.str("title"),
                    slug = o.str("slug"),
                    description = o.str("description"),
                    iconKey = o.str("iconKey", "icon_key", default = "music_note"),
                    sortOrder = o.lng("sortOrder", "sort_order"),
                    active = o.bool("active", default = true)
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapEventCategoriesFromConfig(obj: JSONObject?): List<EventCategory> =
        obj?.optJSONArray("items")?.let { mapEventCategories(it) } ?: emptyList()

    fun encodeEventCategoriesForConfig(list: List<EventCategory>): JSONObject =
        JSONObject().put("items", JSONArray().apply {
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

    fun mapClubPublicPrograms(obj: JSONObject?): List<ClubPublicProgram> = buildList {
        obj?.optJSONArray("items")?.mapObjects { o ->
            add(
                ClubPublicProgram(
                    id = o.str("id"),
                    title = o.str("title"),
                    dateTimeText = o.str("dateTimeText", "date_time_text"),
                    location = o.str("location"),
                    description = o.str("description"),
                    details = o.str("details"),
                    active = o.bool("active", default = true),
                    sortOrder = o.lng("sortOrder", "sort_order")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun encodeClubPublicPrograms(list: List<ClubPublicProgram>): JSONObject =
        JSONObject().put("items", JSONArray().apply {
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

    fun mapMusicClinicProblems(obj: JSONObject?): List<MusicClinicProblemAxis> = buildList {
        obj?.optJSONArray("items")?.mapObjects { o ->
            add(
                MusicClinicProblemAxis(
                    id = o.str("id"),
                    title = o.str("title"),
                    description = o.str("description"),
                    subgroups = o.strList("subgroups"),
                    active = o.bool("active", default = true),
                    sortOrder = o.lng("sortOrder", "sort_order")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun encodeMusicClinicProblems(list: List<MusicClinicProblemAxis>): JSONObject =
        JSONObject().put("items", JSONArray().apply {
            list.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("description", item.description)
                    put("subgroups", JSONArray(item.subgroups))
                    put("active", item.active)
                    put("sortOrder", item.sortOrder)
                })
            }
        })

    fun mapHouseSubscriptionConfigs(obj: JSONObject?): List<HouseSubscriptionConfig> = buildList {
        obj?.optJSONArray("items")?.mapObjects { o ->
            add(
                HouseSubscriptionConfig(
                    houseId = o.str("houseId", "house_id"),
                    membershipEnabled = o.bool("membershipEnabled", "subscriptionEnabled", "subscription_enabled", default = true)
                )
            )
        }
    }.distinctByNormalizedId { it.houseId }

    fun encodeHouseSubscriptionConfigs(list: List<HouseSubscriptionConfig>): JSONObject =
        JSONObject().put("items", JSONArray().apply {
            list.forEach { c ->
                put(JSONObject().apply {
                    put("houseId", c.houseId)
                    put("membershipEnabled", c.membershipEnabled)
                })
            }
        })

    fun mapClubSubscriptionConfigs(obj: JSONObject?): List<ClubSubscriptionConfig> = buildList {
        obj?.optJSONArray("items")?.mapObjects { o ->
            add(
                ClubSubscriptionConfig(
                    clubId = o.str("clubId", "club_id"),
                    capacityCount = o.intVal("capacityCount", "capacity_count"),
                    active = o.bool("active", default = true)
                )
            )
        }
    }.distinctByNormalizedId { it.clubId }

    fun encodeClubSubscriptionConfigs(list: List<ClubSubscriptionConfig>): JSONObject =
        JSONObject().put("items", JSONArray().apply {
            list.forEach { c ->
                put(JSONObject().apply {
                    put("clubId", c.clubId)
                    put("capacityCount", c.capacityCount)
                    put("active", c.active)
                })
            }
        })

    fun mapSpaceMemberships(obj: JSONObject?): List<SpaceSubscriptionMember> = buildList {
        obj?.optJSONArray("items")?.mapObjects { o ->
            val rawStatus = o.str("status", default = "PENDING_APPROVAL").uppercase()
            val cleanStatus = when (rawStatus) {
                "PENDING_PAYMENT", "PENDING" -> "PENDING_APPROVAL"
                "EXPIRED" -> "REVOKED"
                "APPROVED" -> "ACTIVE"
                else -> rawStatus
            }
            add(
                SpaceSubscriptionMember(
                    id = o.str("id"),
                    targetType = o.str("targetType", "target_type", default = "HOUSE"),
                    targetId = o.str("targetId", "target_id"),
                    targetTitle = o.str("targetTitle", "target_title"),
                    userId = o.str("userId", "user_id"),
                    userName = o.str("userName", "user_name"),
                    phone = o.str("phone"),
                    notes = o.str("notes"),
                    status = cleanStatus,
                    startedAtEpochMs = o.lng("startedAtEpochMs", "started_at_epoch_ms"),
                    adminNote = o.str("adminNote", "admin_note"),
                    createdAtText = o.str("createdAtText", "created_at_text")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun encodeSpaceMemberships(list: List<SpaceSubscriptionMember>): JSONObject =
        JSONObject().put("items", JSONArray().apply {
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
                    put("adminNote", m.adminNote)
                    put("createdAtText", m.createdAtText)
                })
            }
        })

    fun mapClubExecutiveRequests(obj: JSONObject?): List<ClubExecutiveRequest> = buildList {
        obj?.optJSONArray("items")?.mapObjects { o ->
            add(
                ClubExecutiveRequest(
                    id = o.str("id"),
                    clubId = o.str("clubId", "club_id"),
                    clubTitle = o.str("clubTitle", "club_title"),
                    requestKind = o.str("requestKind", "request_kind", default = "EXECUTION"),
                    userId = o.str("userId", "user_id"),
                    userName = o.str("userName", "user_name"),
                    phone = o.str("phone"),
                    title = o.str("title"),
                    preferredVenueCity = o.str("preferredVenueCity", "preferred_venue_city"),
                    equipmentNeeds = o.str("equipmentNeeds", "equipment_needs"),
                    needsFilming = o.bool("needsFilming", "needs_filming"),
                    description = o.str("description"),
                    status = o.str("status", default = "NEW"),
                    adminNote = o.str("adminNote", "admin_note"),
                    createdAtText = o.str("createdAtText", "created_at_text"),
                    spaceType = o.str("spaceType", "space_type", default = "CLUB"),
                    ensembleName = o.str("ensembleName", "ensemble_name"),
                    groupMembersSummary = o.str("groupMembersSummary", "group_members_summary"),
                    neededInstruments = o.str("neededInstruments", "needed_instruments"),
                    trainingSupportNote = o.str("trainingSupportNote", "training_support_note"),
                    hallAssignment = o.str("hallAssignment", "hall_assignment"),
                    scheduledDateTimeText = o.str("scheduledDateTimeText", "scheduled_date_time_text"),
                    publishedVideoMediaId = o.str("publishedVideoMediaId", "published_video_media_id"),
                    publishedVideoUrl = o.str("publishedVideoUrl", "published_video_url")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun encodeClubExecutiveRequests(list: List<ClubExecutiveRequest>): JSONObject =
        JSONObject().put("items", JSONArray().apply {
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

    fun mapManagedHallBanners(obj: JSONObject?): List<ManagedHallBanner> = buildList {
        obj?.optJSONArray("items")?.mapObjects { o ->
            add(
                ManagedHallBanner(
                    id = o.str("id"),
                    title = o.str("title"),
                    bannerImageUrl = o.str("bannerImageUrl", "banner_image_url"),
                    description = o.str("description"),
                    eventDateTimeText = o.str("eventDateTimeText", "event_date_time_text"),
                    ticketUrl = o.str("ticketUrl", "ticket_url"),
                    address = o.str("address"),
                    active = o.bool("active", default = false),
                    sortOrder = o.lng("sortOrder", "sort_order")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun encodeManagedHallBanners(list: List<ManagedHallBanner>): JSONObject =
        JSONObject().put("items", JSONArray().apply {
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

    fun mapBtmoShowcaseConfig(obj: JSONObject?): BtmoShowcaseConfig? {
        if (obj == null || obj.length() == 0) return null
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

    fun encodeBtmoShowcaseConfig(config: BtmoShowcaseConfig): JSONObject = JSONObject().apply {
        put("conceptText", config.conceptText)
        put("goldenAngelsText", config.goldenAngelsText)
        put("colorfulText", config.colorfulText)
        put("goalsAndStructureText", config.goalsAndStructureText)
        put("introVideoTitle", config.introVideoTitle)
        put("introVideoUrl", config.introVideoUrl)
        put("introVideoCoverUrl", config.introVideoCoverUrl)
        put("introCardVideoUrl", config.introCardVideoUrl)
        put("introCardCoverUrl", config.introCardCoverUrl)
        put("hybridEducationVideoUrl", config.hybridEducationVideoUrl)
        put("hybridEducationCoverUrl", config.hybridEducationCoverUrl)
        put("colorfulAngelsVideoUrl", config.colorfulAngelsVideoUrl)
        put("colorfulAngelsCoverUrl", config.colorfulAngelsCoverUrl)
        put("departureVideoUrl", config.departureVideoUrl)
        put("departureCoverUrl", config.departureCoverUrl)
        put("orgStudentVideoUrl", config.orgStudentVideoUrl)
        put("orgStudentCoverUrl", config.orgStudentCoverUrl)
        put("orgUniversityVideoUrl", config.orgUniversityVideoUrl)
        put("orgUniversityCoverUrl", config.orgUniversityCoverUrl)
        put("orgCivicVideoUrl", config.orgCivicVideoUrl)
        put("orgCivicCoverUrl", config.orgCivicCoverUrl)
        put("orgMusiciansVideoUrl", config.orgMusiciansVideoUrl)
        put("orgMusiciansCoverUrl", config.orgMusiciansCoverUrl)
        put("orgIndependentVideoUrl", config.orgIndependentVideoUrl)
        put("orgIndependentCoverUrl", config.orgIndependentCoverUrl)
        put("updatedAtText", config.updatedAtText)
    }

    fun mapBargRizanArchiveVideos(obj: JSONObject?): List<BargRizanArchiveVideo> = buildList {
        obj?.optJSONArray("items")?.mapObjects { o ->
            val id = o.str("id")
            val ts = o.lng("publishedAtMs", "published_at_ms").takeIf { it > 0L }
                ?: o.lng("createdAtMs", "created_at_ms").takeIf { it > 0L }
                ?: com.example.data.model.BargRizanVideoSorter.parseIsoEpochMs(o.str("createdAt", "created_at")).takeIf { it > 0L }
                ?: com.example.data.model.BargRizanVideoSorter.extractEpochFromId(id)
            add(
                BargRizanArchiveVideo(
                    id = id,
                    title = o.str("title"),
                    description = o.str("description"),
                    videoUrl = o.str("videoUrl", "video_url"),
                    coverUrl = o.str("coverUrl", "cover_url"),
                    published = o.bool("published", default = true),
                    sortOrder = o.lng("sortOrder", "sort_order"),
                    createdAtText = o.str("createdAtText", "created_at_text"),
                    publishedAtMs = ts,
                    viewCount = o.lng("viewCount", "view_count").coerceAtLeast(0L),
                    likesCount = o.lng("likesCount", "likes_count").toInt().coerceAtLeast(0),
                    commentsCount = o.lng("commentsCount", "comments_count").toInt().coerceAtLeast(0),
                    likedByMe = o.bool("likedByMe", "liked_by_me", default = false)
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun encodeBargRizanArchiveVideos(list: List<BargRizanArchiveVideo>): JSONObject =
        JSONObject().put("items", JSONArray().apply {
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

    fun mapChairMetaConfigs(obj: JSONObject?): List<ChairMetaConfig> = buildList {
        obj?.optJSONArray("items")?.mapObjects { o ->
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
                ChairMetaConfig(
                    chairId = o.str("chairId", "chair_id"),
                    speakers = speakers,
                    agreeCount = o.intVal("agreeCount", "agree_count"),
                    disagreeCount = o.intVal("disagreeCount", "disagree_count")
                )
            )
        }
    }.distinctByNormalizedId { it.chairId }

    fun encodeChairMetaConfigs(list: List<ChairMetaConfig>): JSONObject =
        JSONObject().put("items", JSONArray().apply {
            list.forEach { c ->
                put(JSONObject().apply {
                    put("chairId", c.chairId)
                    put("speakers", JSONArray().apply {
                        c.speakers.forEach { s ->
                            put(JSONObject().apply {
                                put("id", s.id)
                                put("name", s.name)
                                put("info", s.info)
                                put("photoUrl", s.photoUrl)
                            })
                        }
                    })
                    put("agreeCount", c.agreeCount)
                    put("disagreeCount", c.disagreeCount)
                })
            }
        })

    fun mapEventBannerConfigs(obj: JSONObject?): List<EventBannerConfig> = buildList {
        obj?.optJSONArray("items")?.mapObjects { o ->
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
            val customBlocks = buildList {
                o.optJSONArray("customSections")?.mapObjects { c ->
                    add(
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
                    )
                }
            }
            add(
                EventBannerConfig(
                    eventKey = o.str("eventKey", "event_key"),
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
            )
        }
    }.distinctByNormalizedId { it.eventKey }

    fun encodeEventBannerConfigs(list: List<EventBannerConfig>): JSONObject =
        JSONObject().put("items", JSONArray().apply {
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

    fun mapEventCalendarEntries(obj: JSONObject?): List<EventCalendarEntry> = buildList {
        obj?.optJSONArray("items")?.mapObjects { o ->
            add(
                EventCalendarEntry(
                    id = o.str("id"),
                    eventKey = o.str("eventKey", "event_key"),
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
            )
        }
    }.distinctByNormalizedId { it.id }

    fun encodeEventCalendarEntries(list: List<EventCalendarEntry>): JSONObject =
        JSONObject().put("items", JSONArray().apply {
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

    fun mapDebateTopicConfig(obj: JSONObject?): DebateTopicConfig? {
        if (obj == null || obj.length() == 0) return null
        val d = DebateTopicConfig()
        return DebateTopicConfig(
            chairId = obj.str("chairId", "chair_id", default = d.chairId),
            title = obj.str("title", default = d.title),
            viewpointTitle = obj.str("viewpointTitle", "viewpoint_title"),
            viewpointText = obj.str("viewpointText", "viewpoint_text"),
            agreeTeamName = obj.str("agreeTeamName", "agree_team_name", default = d.agreeTeamName),
            opposeTeamName = obj.str("opposeTeamName", "oppose_team_name", default = d.opposeTeamName),
            scheduleText = obj.str("scheduleText", "schedule_text"),
            judgesSummary = obj.str("judgesSummary", "judges_summary"),
            status = obj.str("status", default = d.status),
            winnerSide = obj.str("winnerSide", "winner_side"),
            finalResultText = obj.str("finalResultText", "final_result_text"),
            active = obj.bool("active", default = true)
        )
    }

    fun encodeDebateTopicConfig(config: DebateTopicConfig): JSONObject = JSONObject().apply {
        put("chairId", config.chairId)
        put("title", config.title)
        put("viewpointTitle", config.viewpointTitle)
        put("viewpointText", config.viewpointText)
        put("agreeTeamName", config.agreeTeamName)
        put("opposeTeamName", config.opposeTeamName)
        put("scheduleText", config.scheduleText)
        put("judgesSummary", config.judgesSummary)
        put("status", config.status)
        put("winnerSide", config.winnerSide)
        put("finalResultText", config.finalResultText)
        put("active", config.active)
    }

    fun mapDebateParticipants(obj: JSONObject?): List<DebateParticipantRecord> = buildList {
        obj?.optJSONArray("items")?.mapObjects { o ->
            add(
                DebateParticipantRecord(
                    id = o.str("id"),
                    chairId = o.str("chairId", "chair_id", default = "debate_main"),
                    userId = o.str("userId", "user_id"),
                    fullName = o.str("fullName", "full_name"),
                    phone = o.str("phone"),
                    side = o.str("side", default = "AGREE"),
                    participationKind = o.str("participationKind", "participation_kind", default = "VOTER"),
                    debaterSubRole = o.str("debaterSubRole", "debater_sub_role"),
                    teamName = o.str("teamName", "team_name"),
                    statement = o.str("statement"),
                    statusKey = o.str("statusKey", "status_key", "status", default = EventApplicationStatus.PENDING.key),
                    adminNote = o.str("adminNote", "admin_note"),
                    createdAtText = o.str("createdAtText", "created_at_text")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun encodeDebateParticipants(list: List<DebateParticipantRecord>): JSONObject =
        JSONObject().put("items", JSONArray().apply {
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

    fun mapOunBaManViewpoints(obj: JSONObject?): List<OunBaManViewpoint> = buildList {
        obj?.optJSONArray("items")?.mapObjects { o ->
            add(
                OunBaManViewpoint(
                    id = o.str("id"),
                    authorUserId = o.str("authorUserId", "author_user_id"),
                    authorName = o.str("authorName", "author_name"),
                    authorPhone = o.str("authorPhone", "author_phone"),
                    title = o.str("title"),
                    statement = o.str("statement"),
                    approved = o.bool("approved", default = true),
                    createdAtText = o.str("createdAtText", "created_at_text")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun encodeOunBaManViewpoints(list: List<OunBaManViewpoint>): JSONObject =
        JSONObject().put("items", JSONArray().apply {
            list.forEach { v ->
                put(JSONObject().apply {
                    put("id", v.id)
                    put("authorUserId", v.authorUserId)
                    put("authorName", v.authorName)
                    put("authorPhone", v.authorPhone)
                    put("title", v.title)
                    put("statement", v.statement)
                    put("approved", v.approved)
                    put("createdAtText", v.createdAtText)
                })
            }
        })

    fun mapOunBaManNeeds(obj: JSONObject?): List<OunBaManNeedItem> = buildList {
        obj?.optJSONArray("items")?.mapObjects { o ->
            add(
                OunBaManNeedItem(
                    id = o.str("id"),
                    title = o.str("title"),
                    description = o.str("description"),
                    requiredSkills = o.str("requiredSkills", "required_skills"),
                    participationRequirements = o.str("participationRequirements", "participation_requirements"),
                    isBandRequirement = o.bool("isBandRequirement", "is_band_requirement"),
                    statusKey = o.str("statusKey", "status_key", "status", default = OunBaManNeedStatus.OPEN.key),
                    responsibleUserId = o.str("responsibleUserId", "responsible_user_id"),
                    responsibleName = o.str("responsibleName", "responsible_name"),
                    responsiblePhone = o.str("responsiblePhone", "responsible_phone"),
                    acceptanceNote = o.str("acceptanceNote", "acceptance_note"),
                    adminNotes = o.str("adminNotes", "admin_notes"),
                    sortOrder = o.lng("sortOrder", "sort_order", default = 1L),
                    active = o.bool("active", default = true)
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun encodeOunBaManNeeds(list: List<OunBaManNeedItem>): JSONObject =
        JSONObject().put("items", JSONArray().apply {
            list.forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id)
                    put("title", n.title)
                    put("description", n.description)
                    put("requiredSkills", n.requiredSkills)
                    put("participationRequirements", n.participationRequirements)
                    put("isBandRequirement", n.isBandRequirement)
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

    fun mapEventRegistrations(obj: JSONObject?): List<EventRegistrationApplication> = buildList {
        obj?.optJSONArray("items")?.mapObjects { o ->
            add(
                EventRegistrationApplication(
                    id = o.str("id"),
                    eventKey = o.str("eventKey", "event_key"),
                    eventTitle = o.str("eventTitle", "event_title"),
                    participationRoleKey = o.str("participationRoleKey", "participation_role_key"),
                    participationRoleLabel = o.str("participationRoleLabel", "participation_role_label"),
                    applicantUserId = o.str("applicantUserId", "applicant_user_id"),
                    applicantName = o.str("applicantName", "applicant_name"),
                    phone = o.str("phone"),
                    city = o.str("city", default = "کرمانشاه"),
                    instrumentOrSkill = o.str("instrumentOrSkill", "instrument_or_skill"),
                    ensembleName = o.str("ensembleName", "ensemble_name"),
                    ensembleMemberCount = o.str("ensembleMemberCount", "ensemble_member_count"),
                    debaterSubRole = o.str("debaterSubRole", "debater_sub_role"),
                    relatedNeedId = o.str("relatedNeedId", "related_need_id"),
                    relatedNeedTitle = o.str("relatedNeedTitle", "related_need_title"),
                    selectedDateLabel = o.str("selectedDateLabel", "selected_date_label"),
                    notes = o.str("notes"),
                    statusKey = o.str("statusKey", "status_key", "status", default = EventApplicationStatus.PENDING.key),
                    adminNotes = o.str("adminNotes", "admin_notes"),
                    submittedAtText = o.str("submittedAtText", "submitted_at_text"),
                    createdAtEpochMs = o.lng("createdAtEpochMs", "created_at_epoch_ms")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun encodeEventRegistrations(list: List<EventRegistrationApplication>): JSONObject =
        JSONObject().put("items", JSONArray().apply {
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

    fun mapNotableMembersTable(arr: JSONArray): List<NotableMember> = buildList {
        arr.mapObjects { o ->
            add(
                NotableMember(
                    id = o.str("id"),
                    fullName = o.str("fullName", "full_name"),
                    titleOrRole = o.str("titleOrRole", "title_or_role"),
                    sector = o.str("sector", default = NotableMemberSector.GOLDEN_ANGELS.key),
                    organizationOrGroup = o.str("organizationOrGroup", "organization_or_group"),
                    instrumentOrSpecialty = o.str("instrumentOrSpecialty", "instrument_or_specialty"),
                    achievementQuote = o.str("achievementQuote", "achievement_quote"),
                    story = o.str("story"),
                    photoUrl = o.str("photoUrl", "photo_url"),
                    editionTitle = o.str("editionTitle", "edition_title", default = "ویژه‌نامه افتخار MOK"),
                    featured = o.bool("featured"),
                    published = o.bool("published", default = true),
                    sortOrder = o.lng("sortOrder", "sort_order"),
                    createdAtText = o.str("createdAtText", "created_at_text")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapNotableMembers(obj: JSONObject?): List<NotableMember> =
        obj?.optJSONArray("items")?.let { mapNotableMembersTable(it) } ?: emptyList()

    fun encodeNotableMembers(list: List<NotableMember>): JSONObject =
        JSONObject().put("items", JSONArray().apply {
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

    fun mapSuggestionsTable(arr: JSONArray): List<SuggestionItem> = buildList {
        arr.mapObjects { o ->
            add(
                SuggestionItem(
                    id = o.str("id"),
                    userId = o.str("userId", "user_id"),
                    authorName = o.str("authorName", "author_name"),
                    authorPhone = o.str("authorPhone", "author_phone"),
                    title = o.str("title"),
                    category = o.str("category", default = SuggestionCategory.PLATFORM_UX.key),
                    description = o.str("description"),
                    status = o.str("status", default = SuggestionStatus.PENDING.key),
                    adminResponse = o.str("adminResponse", "admin_response"),
                    isPublicFeatured = o.bool("isPublicFeatured", "is_public_featured"),
                    createdAtText = o.str("createdAtText", "created_at_text", "created_at")
                )
            )
        }
    }.distinctByNormalizedId { it.id }

    fun mapSuggestions(obj: JSONObject?): List<SuggestionItem> =
        obj?.optJSONArray("items")?.let { mapSuggestionsTable(it) } ?: emptyList()

    fun encodeSuggestions(list: List<SuggestionItem>): JSONObject =
        JSONObject().put("items", JSONArray().apply {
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
