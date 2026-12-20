package com.example.data.model

/**
 * Mirrors admin-auth-backend/src/requestCategoryModule.mjs.
 * Provides deterministic hierarchical request classification for the MOK Admin Panel.
 */
object AdminRequestCategories {
    const val GROUP_MEMBERSHIP = "MEMBERSHIP_SMART_PROFILES"
    const val GROUP_EVENTS = "PERFORMANCES_EVENTS"
    const val GROUP_ORGS_VENUES = "ORGS_VENUES"
    const val GROUP_GENERAL = "GENERAL"

    const val SUBTYPE_SMART_PROFILE = "SMART_PROFILE_COMPLETION"
    const val SUBTYPE_DIRECT_MEMBERSHIP = "DIRECT_MEMBERSHIP_REQUEST"

    data class SubCategorySpec(
        val id: String,
        val titleFa: String
    )

    data class CategorySpec(
        val id: String,
        val groupId: String,
        val titleFa: String,
        val subcategories: List<SubCategorySpec> = emptyList(),
        val supportsDualKinds: Boolean = false
    )

    data class GroupSpec(
        val id: String,
        val titleFa: String,
        val categories: List<CategorySpec>
    )

    data class Classification(
        val groupId: String,
        val categoryId: String,
        val subcategoryId: String,
        val subtype: String
    )

    val groups: List<GroupSpec> = listOf(
        GroupSpec(
            id = GROUP_MEMBERSHIP,
            titleFa = "عضویت و پروفایل‌های هوشمند",
            categories = listOf(
                CategorySpec("STUDENT_ORGS", GROUP_MEMBERSHIP, "تشکل‌های دانش‌آموزی", supportsDualKinds = true),
                CategorySpec("UNIVERSITY_ORGS", GROUP_MEMBERSHIP, "تشکل‌های دانشجویی", supportsDualKinds = true),
                CategorySpec("CITIZEN_ORGS", GROUP_MEMBERSHIP, "تشکل‌های شهروندی", supportsDualKinds = true),
                CategorySpec("EXTERNAL_MUSICIANS", GROUP_MEMBERSHIP, "نوازندگان و موزیسین‌های خارج از مجموعه", supportsDualKinds = true)
            )
        ),
        GroupSpec(
            id = GROUP_EVENTS,
            titleFa = "اجراها و رویدادها",
            categories = listOf(
                CategorySpec(
                    id = "OPEN_DISCUSSION",
                    groupId = GROUP_EVENTS,
                    titleFa = "کرسی آزاداندیشی",
                    subcategories = listOf(SubCategorySpec("OPEN_DISCUSSION_RESEARCHERS", "درخواست محققان"))
                ),
                CategorySpec(
                    id = "ON_BA_MAN",
                    groupId = GROUP_EVENTS,
                    titleFa = "پویش اون با من",
                    subcategories = listOf(SubCategorySpec("ON_BA_MAN_APPLICATIONS", "درخواست‌ها"))
                ),
                CategorySpec(
                    id = "BI_BARANDE",
                    groupId = GROUP_EVENTS,
                    titleFa = "مسابقه بی‌برنده",
                    subcategories = listOf(
                        SubCategorySpec("BI_BARANDE_PERFORMERS", "اجراکنندگان"),
                        SubCategorySpec("BI_BARANDE_COMPETITORS", "شرکت‌کنندگان"),
                        SubCategorySpec("BI_BARANDE_SPECTATORS", "تماشاگران")
                    )
                ),
                CategorySpec(
                    id = "PANJEREH",
                    groupId = GROUP_EVENTS,
                    titleFa = "رویداد پنجره",
                    subcategories = listOf(
                        SubCategorySpec("PANJEREH_PERFORMERS", "اجراکنندگان"),
                        SubCategorySpec("PANJEREH_SPECTATORS", "تماشاگران")
                    )
                ),
                CategorySpec(
                    id = "MUSIC_NIGHTS",
                    groupId = GROUP_EVENTS,
                    titleFa = "شب‌های موسیقی",
                    subcategories = listOf(
                        SubCategorySpec("MUSIC_NIGHTS_PERFORMERS", "اجراکنندگان"),
                        SubCategorySpec("MUSIC_NIGHTS_SPECTATORS", "تماشاگران")
                    )
                )
            )
        ),
        GroupSpec(
            id = GROUP_ORGS_VENUES,
            titleFa = "تشکل‌ها و فضاها",
            categories = listOf(
                CategorySpec("KHANEH_SARA", GROUP_ORGS_VENUES, "خانه‌سراها"),
                CategorySpec("CLUBS", GROUP_ORGS_VENUES, "باشگاه‌ها"),
                CategorySpec("KLOOB", GROUP_ORGS_VENUES, "کلوپ‌ها"),
                CategorySpec("HALLS", GROUP_ORGS_VENUES, "تالارها")
            )
        ),
        GroupSpec(
            id = GROUP_GENERAL,
            titleFa = "درخواست‌های عمومی",
            categories = listOf(
                CategorySpec("GENERAL_MESSAGES", GROUP_GENERAL, "پیام‌ها"),
                CategorySpec("PUBLIC_REQUESTS", GROUP_GENERAL, "درخواست‌های عمومی")
            )
        )
    )

    fun classify(req: UserRequest, orgsById: Map<String, OrganizationItem> = emptyMap()): Classification {
        val t = req.requestType.trim().uppercase()
        val r = req.participantRole.trim().uppercase()
        val text = "${req.targetTitle} ${req.description} ${req.organizationId}".lowercase()
        val isSmart = t == "SMART_MEMBERSHIP" || r.startsWith("SMART_MEMBERSHIP_")

        // B. Performances & Events
        if (t.contains("PANJEREH") || r.contains("PANJEREH") || text.contains("پنجره")) {
            val isSpec = r.contains("SPECTATOR") || r.contains("VIEWER") || t.contains("SPECTATOR") || text.contains("تماشاگر")
            return Classification(
                GROUP_EVENTS,
                "PANJEREH",
                if (isSpec) "PANJEREH_SPECTATORS" else "PANJEREH_PERFORMERS",
                if (isSpec) "SPECTATOR" else "PERFORMER"
            )
        }
        if (t.contains("MUSIC_NIGHT") || text.contains("شب‌های موسیقی") || text.contains("شب های موسیقی")) {
            val isSpec = r.contains("SPECTATOR") || r.contains("VIEWER") || t.contains("SPECTATOR") || text.contains("تماشاگر")
            return Classification(
                GROUP_EVENTS,
                "MUSIC_NIGHTS",
                if (isSpec) "MUSIC_NIGHTS_SPECTATORS" else "MUSIC_NIGHTS_PERFORMERS",
                if (isSpec) "SPECTATOR" else "PERFORMER"
            )
        }
        if (t.contains("BI_BARANDE") || t.contains("BIBARANDE") || t.contains("NO_WINNER") || text.contains("بی‌برنده") || text.contains("بی برنده") || text.contains("بدون برنده")) {
            val sub = when {
                r.contains("SPECTATOR") || r.contains("VIEWER") || text.contains("تماشاگر") -> "BI_BARANDE_SPECTATORS"
                r.contains("PERFORMER") || r.contains("MUSICIAN") || r.contains("ENSEMBLE") || text.contains("اجراکننده") -> "BI_BARANDE_PERFORMERS"
                else -> "BI_BARANDE_COMPETITORS"
            }
            return Classification(GROUP_EVENTS, "BI_BARANDE", sub, sub.removePrefix("BI_BARANDE_"))
        }
        if (t.contains("CHAIR") || t.contains("DEBATE") || text.contains("کرسی آزاداندیشی") || text.contains("آزاداندیشی")) {
            return Classification(GROUP_EVENTS, "OPEN_DISCUSSION", "OPEN_DISCUSSION_RESEARCHERS", "RESEARCHER")
        }
        if (t.contains("OUN_BA_MAN") || t.contains("ON_BA_MAN") || t == "CAMPAIGN" || t == "CAMPAIGN_REG" || text.contains("اون با من")) {
            return Classification(GROUP_EVENTS, "ON_BA_MAN", "ON_BA_MAN_APPLICATIONS", "CAMPAIGN_APPLICATION")
        }

        // A. External Musicians / Atlas
        if (t.contains("ATLAS") || t.contains("EXTERNAL_MUSICIAN") || text.contains("آتلس") || text.contains("اطلس") || text.contains("خارج از مجموعه")) {
            return Classification(
                GROUP_MEMBERSHIP,
                "EXTERNAL_MUSICIANS",
                "EXTERNAL_MUSICIANS",
                if (isSmart) SUBTYPE_SMART_PROFILE else SUBTYPE_DIRECT_MEMBERSHIP
            )
        }

        // A. Student / University / Citizen Orgs (strictly separated)
        val org = orgsById[req.organizationId]
        val orgCat = "${org?.categoryType.orEmpty()} ${org?.name.orEmpty()}".uppercase()
        if (orgCat.contains("STUDENT") || orgCat.contains("دانش‌آموز") || t.contains("STUDENT") || r.contains("STUDENT") || text.contains("دانش‌آموز") || text.contains("دانش آموز")) {
            return Classification(
                GROUP_MEMBERSHIP,
                "STUDENT_ORGS",
                "STUDENT_ORGS",
                if (isSmart) SUBTYPE_SMART_PROFILE else SUBTYPE_DIRECT_MEMBERSHIP
            )
        }
        if (orgCat.contains("UNIVERSITY") || orgCat.contains("دانشجو") || t.contains("UNIVERSITY") || r.contains("UNIVERSITY") || text.contains("دانشجو") || text.contains("دانشگاه")) {
            return Classification(
                GROUP_MEMBERSHIP,
                "UNIVERSITY_ORGS",
                "UNIVERSITY_ORGS",
                if (isSmart) SUBTYPE_SMART_PROFILE else SUBTYPE_DIRECT_MEMBERSHIP
            )
        }
        if (isSmart || orgCat.contains("CITIZEN") || orgCat.contains("CIVIC") || t.contains("CITIZEN") || t.contains("ORG_MEMBERSHIP") || text.contains("شهروند")) {
            return Classification(
                GROUP_MEMBERSHIP,
                "CITIZEN_ORGS",
                "CITIZEN_ORGS",
                if (isSmart) SUBTYPE_SMART_PROFILE else SUBTYPE_DIRECT_MEMBERSHIP
            )
        }

        // C. Orgs & Venues
        if (t.contains("HOUSE") || t.contains("SARAY") || t.contains("KHANEH") || text.contains("خانه‌سرا") || text.contains("خانه سرا") || text.contains("سرای")) {
            return Classification(GROUP_ORGS_VENUES, "KHANEH_SARA", "KHANEH_SARA", "VENUE_MEMBERSHIP")
        }
        if (t.contains("KLOOB") || text.contains("کلوپ")) {
            return Classification(GROUP_ORGS_VENUES, "KLOOB", "KLOOB", "VENUE_MEMBERSHIP")
        }
        if (t.contains("CLUB") || text.contains("باشگاه")) {
            return Classification(GROUP_ORGS_VENUES, "CLUBS", "CLUBS", "CLUB_MEMBERSHIP")
        }
        if (t.contains("HALL") || t.contains("VENUE") || text.contains("تالار")) {
            return Classification(GROUP_ORGS_VENUES, "HALLS", "HALLS", "HALL_REQUEST")
        }

        // D. General
        if (t == "CONTACT" || t == "MESSAGE" || t == "SUGGESTION" || t == "GENERAL_MESSAGE") {
            return Classification(GROUP_GENERAL, "GENERAL_MESSAGES", "GENERAL_MESSAGES", "MESSAGE")
        }
        return Classification(GROUP_GENERAL, "PUBLIC_REQUESTS", "PUBLIC_REQUESTS", "PUBLIC_REQUEST")
    }

    fun classifyOrgMembership(mem: OrganizationMembershipItem, orgsById: Map<String, OrganizationItem>): String {
        val org = orgsById[mem.organizationId]
        val text = "${org?.categoryType.orEmpty()} ${org?.name.orEmpty()} ${mem.organizationId}".lowercase()
        return when {
            text.contains("دانش‌آموز") || text.contains("دانش آموز") || text.contains("student") -> "STUDENT_ORGS"
            text.contains("دانشجو") || text.contains("دانشگاه") || text.contains("university") -> "UNIVERSITY_ORGS"
            text.contains("آتلس") || text.contains("اطلس") || text.contains("atlas") || text.contains("خارج از مجموعه") -> "EXTERNAL_MUSICIANS"
            else -> "CITIZEN_ORGS"
        }
    }
}
