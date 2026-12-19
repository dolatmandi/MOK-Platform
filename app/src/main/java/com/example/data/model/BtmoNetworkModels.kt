package com.example.data.model

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

enum class BtmoTrackType(val wireValue: String, val titleFa: String) {
    ACADEMY("ACADEMY", "آموزشگاه و مرکز آموزشی"),
    INDIVIDUAL("INDIVIDUAL", "هنرجو و متقاضی");

    companion object {
        fun fromWire(raw: String?): BtmoTrackType =
            entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: ACADEMY
    }
}

enum class BtmoServiceType(val wireValue: String, val titleFa: String) {
    JOIN("JOIN", "درخواست عضویت"),
    RENEW("RENEW", "تمدید عضویت"),
    CONSULTATION("CONSULTATION", "درخواست مشاوره");

    companion object {
        fun fromWire(raw: String?): BtmoServiceType =
            entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: JOIN
    }
}

enum class BtmoRequestStatus(val wireValue: String, val titleFa: String) {
    NEW("NEW", "جدید"),
    IN_REVIEW("IN_REVIEW", "در حال بررسی"),
    APPROVED("APPROVED", "تأیید شده"),
    REJECTED("REJECTED", "رد شده");

    companion object {
        fun fromWire(raw: String?): BtmoRequestStatus =
            entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: NEW
    }
}

enum class BtmoSubscriptionStatus(val wireValue: String, val titleFa: String) {
    NONE("NONE", "ثبت‌نشده"),
    PENDING_APPROVAL("PENDING_APPROVAL", "در انتظار تأیید"),
    ACTIVE("ACTIVE", "فعال"),
    EXPIRED("EXPIRED", "منقضی‌شده"),
    DEACTIVATED("DEACTIVATED", "غیرفعال");

    companion object {
        fun fromWire(raw: String?): BtmoSubscriptionStatus =
            entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: NONE
    }
}

@Immutable
data class BtmoCenterItem(
    val id: String = "",
    val name: String = "",
    val city: String = "",
    val address: String = "",
    val phone: String = "",
    val managerName: String = "",
    val description: String = "",
    val certNote: String = "",
    val noteIsDiploma: Boolean = false,
    val logoUrl: String = "",
    val membershipStatus: String = "ACTIVE",
    val subscriptionId: String = "",
    val hidden: Boolean = false,
    val deleted: Boolean = false,
    val sortOrder: Int = 0,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    val updatedBy: String = ""
)

@Immutable
data class BtmoIndividualMember(
    val id: String = "",
    val userId: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val fullName: String = "",
    val phone: String = "",
    val roleTitle: String = "هنرجو",
    val instrumentOrField: String = "",
    val city: String = "",
    val notes: String = "",
    val active: Boolean = true,
    val hidden: Boolean = false,
    val deleted: Boolean = false,
    val deleteRequested: Boolean = false,
    val deleteRequestReason: String = "",
    val deleteRequestedAtMs: Long = 0L,
    val subscriptionId: String = "",
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    val updatedBy: String = ""
) {
    val resolvedName: String
        get() = fullName.ifBlank { listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ") }
}

@Immutable
data class BtmoRequestReviewEntry(
    val id: String = "",
    val previousStatus: String = "",
    val status: String = "",
    val reviewerName: String = "",
    val reviewerRole: String = "",
    val note: String = "",
    val timestampMs: Long = 0L
)

@Immutable
data class BtmoNetworkRequest(
    val id: String = "",
    val userId: String = "",
    val trackType: BtmoTrackType = BtmoTrackType.ACADEMY,
    val serviceType: BtmoServiceType = BtmoServiceType.JOIN,
    val status: BtmoRequestStatus = BtmoRequestStatus.NEW,
    val applicantName: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val phone: String = "",
    val centerId: String = "",
    val centerName: String = "",
    val city: String = "",
    val address: String = "",
    val roleTitle: String = "",
    val instrumentOrField: String = "",
    val details: String = "",
    val adminNote: String = "",
    val reviewerName: String = "",
    val reviewerRole: String = "",
    val reviewHistory: List<BtmoRequestReviewEntry> = emptyList(),
    val subscriptionId: String = "",
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    val reviewedAtMs: Long = 0L
) {
    val categoryLabelFa: String
        get() = when {
            serviceType == BtmoServiceType.CONSULTATION -> "درخواست مشاوره"
            serviceType == BtmoServiceType.RENEW -> "درخواست تمدید عضویت"
            trackType == BtmoTrackType.ACADEMY -> "درخواست عضویت آموزشگاه و مرکز آموزشی"
            else -> "درخواست عضویت هنرجو و متقاضی"
        }
}

@Immutable
data class BtmoSubscriptionHistoryEntry(
    val id: String = "",
    val action: String = "",
    val actorUsername: String = "",
    val actorRole: String = "",
    val previousStatus: String = "",
    val newStatus: String = "",
    val previousEndAtMs: Long = 0L,
    val newEndAtMs: Long = 0L,
    val preservedRemainingDays: Boolean = false,
    val addedDays: Int = 0,
    val reason: String = "",
    val timestampMs: Long = 0L
)

@Immutable
data class BtmoSubscriptionRecord(
    val id: String = "",
    val trackType: BtmoTrackType = BtmoTrackType.ACADEMY,
    val entityId: String = "",
    val userId: String = "",
    val entityTitle: String = "",
    val phone: String = "",
    val status: BtmoSubscriptionStatus = BtmoSubscriptionStatus.PENDING_APPROVAL,
    val startAtMs: Long = 0L,
    val endAtMs: Long = 0L,
    val daysRemaining: Int = 0,
    val hoursRemaining: Int = 0,
    val isExpiringSoon: Boolean = false,
    val renewalCount: Int = 0,
    val renewalHistory: List<BtmoSubscriptionHistoryEntry> = emptyList(),
    val deactivationReason: String = "",
    val lastRequestId: String = "",
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    val updatedBy: String = ""
)

@Immutable
data class BtmoDisplayItem(
    val id: String = "",
    val itemKind: String = "SERVICE", // TRACK | SERVICE | CUSTOM_SECTION
    val trackScope: String = "ALL",   // ALL | ACADEMY | INDIVIDUAL
    val actionKey: String = "",       // TRACK_ACADEMY | TRACK_INDIVIDUAL | SERVICE_JOIN | SERVICE_RENEW | SERVICE_CONSULT | CUSTOM_INFO
    val title: String = "",
    val description: String = "",
    val iconKey: String = "SCHOOL",
    val imageUrl: String = "",
    val enabled: Boolean = true,
    val hidden: Boolean = false,
    val sortOrder: Int = 0,
    val isBuiltIn: Boolean = true,
    val updatedAtMs: Long = 0L,
    val updatedBy: String = ""
)

@Immutable
data class BtmoDisplayConfig(
    val items: List<BtmoDisplayItem> = BtmoSeedDefaults.defaultDisplayItems,
    val updatedAtMs: Long = 0L,
    val updatedBy: String = ""
) {
    fun visibleItemsForKind(kind: String): List<BtmoDisplayItem> =
        items.filter { it.itemKind.equals(kind, ignoreCase = true) && !it.hidden }
            .sortedBy { it.sortOrder }

    fun findByAction(actionKey: String): BtmoDisplayItem? =
        items.firstOrNull { it.actionKey.equals(actionKey, ignoreCase = true) }
}

@Immutable
data class BtmoPublicOverview(
    val centers: List<BtmoCenterItem> = BtmoSeedDefaults.defaultCenters,
    val displayConfig: BtmoDisplayConfig = BtmoDisplayConfig(),
    val serverNowMs: Long = 0L
)

@Immutable
data class BtmoUserStatusBundle(
    val requests: List<BtmoNetworkRequest> = emptyList(),
    val subscriptions: List<BtmoSubscriptionRecord> = emptyList(),
    val academySubscription: BtmoSubscriptionRecord? = null,
    val individualSubscription: BtmoSubscriptionRecord? = null,
    val individualProfile: BtmoIndividualMember? = null,
    val serverNowMs: Long = 0L
)

@Immutable
data class BtmoAdminWorkspaceBundle(
    val centers: List<BtmoCenterItem> = BtmoSeedDefaults.defaultCenters,
    val individuals: List<BtmoIndividualMember> = emptyList(),
    val requests: List<BtmoNetworkRequest> = emptyList(),
    val subscriptions: List<BtmoSubscriptionRecord> = emptyList(),
    val displayConfig: BtmoDisplayConfig = BtmoDisplayConfig(),
    val auditLogs: List<BtmoSubscriptionHistoryEntry> = emptyList(),
    val serverNowMs: Long = 0L
)

object BtmoSeedDefaults {
    val defaultCenters: List<BtmoCenterItem> = listOf(
        BtmoCenterItem(id = "azad_uni", name = "دانشگاه آزاد اسلامی", city = "کرمانشاه", certNote = "(ایتای مدرک)", noteIsDiploma = false, sortOrder = 1),
        BtmoCenterItem(id = "applied_science_uni", name = "دانشگاه علمی کاربردی", city = "کرمانشاه", certNote = "(ایتای مدرک)", noteIsDiploma = false, sortOrder = 2),
        BtmoCenterItem(id = "kanoon_emam", name = "کانون امام", city = "کرمانشاه", sortOrder = 3),
        BtmoCenterItem(id = "municipality_cultural", name = "فرهنگسرای شهرداری", city = "کرمانشاه", sortOrder = 4),
        BtmoCenterItem(id = "skill_center", name = "مرکز مهارت‌آموزی", city = "کرمانشاه", certNote = "(صدور مدرک دیپلم)", noteIsDiploma = true, sortOrder = 5),
        BtmoCenterItem(id = "taranom_zagros_harsin", name = "ترنم زاگرس هرسین", city = "هرسین", sortOrder = 6),
        BtmoCenterItem(id = "chang_academy", name = "آموزشگاه موسیقی چنگ", city = "کرمانشاه", sortOrder = 7),
        BtmoCenterItem(id = "beethoven_academy", name = "آموزشگاه موسیقی بتهوون", city = "کرمانشاه", sortOrder = 8)
    )

    val defaultDisplayItems: List<BtmoDisplayItem> = listOf(
        BtmoDisplayItem(
            id = "btmo_track_academy",
            itemKind = "TRACK",
            trackScope = "ACADEMY",
            actionKey = "TRACK_ACADEMY",
            title = "درخواست عضویت آموزشگاه و مرکز آموزشی",
            description = "مشخصات آموزشگاه موسیقی یا مرکز آموزشی خود را برای بررسی و الحاق به شبکه BTMO ثبت کنید.",
            iconKey = "SCHOOL",
            enabled = true,
            hidden = false,
            sortOrder = 1,
            isBuiltIn = true
        ),
        BtmoDisplayItem(
            id = "btmo_track_individual",
            itemKind = "TRACK",
            trackScope = "INDIVIDUAL",
            actionKey = "TRACK_INDIVIDUAL",
            title = "درخواست عضویت هنرجو و متقاضی",
            description = "مسیر مستقل برای هنرجویان، کارآموزان، نوازندگان و سایر افرادی که به‌صورت فردی قصد عضویت در BTMO را دارند.",
            iconKey = "PERSON",
            enabled = true,
            hidden = false,
            sortOrder = 2,
            isBuiltIn = true
        ),
        BtmoDisplayItem(
            id = "btmo_service_join",
            itemKind = "SERVICE",
            trackScope = "ALL",
            actionKey = "SERVICE_JOIN",
            title = "درخواست عضویت",
            description = "ثبت درخواست عضویت جدید با اشتراک ۳۰ روزه پس از تأیید کارشناس BTMO",
            iconKey = "HOW_TO_REG",
            enabled = true,
            hidden = false,
            sortOrder = 1,
            isBuiltIn = true
        ),
        BtmoDisplayItem(
            id = "btmo_service_renew",
            itemKind = "SERVICE",
            trackScope = "ALL",
            actionKey = "SERVICE_RENEW",
            title = "تمدید عضویت",
            description = "افزودن ۳۰ روز اعتبار جدید با حفظ کامل روزهای باقی‌مانده اشتراک فعلی",
            iconKey = "AUTORENEW",
            enabled = true,
            hidden = false,
            sortOrder = 2,
            isBuiltIn = true
        ),
        BtmoDisplayItem(
            id = "btmo_service_consult",
            itemKind = "SERVICE",
            trackScope = "ALL",
            actionKey = "SERVICE_CONSULT",
            title = "درخواست مشاوره",
            description = "ارسال درخواست مشاوره مستقیم به کارشناسان BTMO بدون نیاز به اشتراک",
            iconKey = "SUPPORT_AGENT",
            enabled = true,
            hidden = false,
            sortOrder = 3,
            isBuiltIn = true
        )
    )
}

object BtmoNetworkJsonMapper {

    fun parseCenter(obj: JSONObject?): BtmoCenterItem? {
        if (obj == null) return null
        val id = obj.optString("id").trim()
        val name = obj.optString("name").trim()
        if (id.isBlank() || name.isBlank()) return null
        return BtmoCenterItem(
            id = id,
            name = name,
            city = obj.optString("city").trim(),
            address = obj.optString("address").trim(),
            phone = obj.optString("phone").trim(),
            managerName = obj.optString("managerName").trim(),
            description = obj.optString("description").trim(),
            certNote = obj.optString("certNote").trim(),
            noteIsDiploma = obj.optBoolean("noteIsDiploma", false),
            logoUrl = obj.optString("logoUrl").trim(),
            membershipStatus = obj.optString("membershipStatus", "ACTIVE").trim(),
            subscriptionId = obj.optString("subscriptionId").trim(),
            hidden = obj.optBoolean("hidden", false),
            deleted = obj.optBoolean("deleted", false),
            sortOrder = obj.optInt("sortOrder", 0),
            createdAtMs = obj.optLong("createdAtMs", 0L),
            updatedAtMs = obj.optLong("updatedAtMs", 0L),
            updatedBy = obj.optString("updatedBy").trim()
        )
    }

    fun parseIndividual(obj: JSONObject?): BtmoIndividualMember? {
        if (obj == null) return null
        val id = obj.optString("id").trim()
        if (id.isBlank()) return null
        return BtmoIndividualMember(
            id = id,
            userId = obj.optString("userId").trim(),
            firstName = obj.optString("firstName").trim(),
            lastName = obj.optString("lastName").trim(),
            fullName = obj.optString("fullName").trim(),
            phone = obj.optString("phone").trim(),
            roleTitle = obj.optString("roleTitle", "هنرجو").trim(),
            instrumentOrField = obj.optString("instrumentOrField").trim(),
            city = obj.optString("city").trim(),
            notes = obj.optString("notes").trim(),
            active = obj.optBoolean("active", true),
            hidden = obj.optBoolean("hidden", false),
            deleted = obj.optBoolean("deleted", false),
            deleteRequested = obj.optBoolean("deleteRequested", false),
            deleteRequestReason = obj.optString("deleteRequestReason").trim(),
            deleteRequestedAtMs = obj.optLong("deleteRequestedAtMs", 0L),
            subscriptionId = obj.optString("subscriptionId").trim(),
            createdAtMs = obj.optLong("createdAtMs", 0L),
            updatedAtMs = obj.optLong("updatedAtMs", 0L),
            updatedBy = obj.optString("updatedBy").trim()
        )
    }

    fun parseRequest(obj: JSONObject?): BtmoNetworkRequest? {
        if (obj == null) return null
        val id = obj.optString("id").trim()
        if (id.isBlank()) return null
        val histArr = obj.optJSONArray("reviewHistory")
        val hist = buildList {
            if (histArr != null) {
                for (i in 0 until histArr.length()) {
                    val h = histArr.optJSONObject(i) ?: continue
                    add(
                        BtmoRequestReviewEntry(
                            id = h.optString("id"),
                            previousStatus = h.optString("previousStatus"),
                            status = h.optString("status"),
                            reviewerName = h.optString("reviewerName"),
                            reviewerRole = h.optString("reviewerRole"),
                            note = h.optString("note"),
                            timestampMs = h.optLong("timestampMs", 0L)
                        )
                    )
                }
            }
        }
        return BtmoNetworkRequest(
            id = id,
            userId = obj.optString("userId").trim(),
            trackType = BtmoTrackType.fromWire(obj.optString("trackType")),
            serviceType = BtmoServiceType.fromWire(obj.optString("serviceType")),
            status = BtmoRequestStatus.fromWire(obj.optString("status")),
            applicantName = obj.optString("applicantName").trim(),
            firstName = obj.optString("firstName").trim(),
            lastName = obj.optString("lastName").trim(),
            phone = obj.optString("phone").trim(),
            centerId = obj.optString("centerId").trim(),
            centerName = obj.optString("centerName").trim(),
            city = obj.optString("city").trim(),
            address = obj.optString("address").trim(),
            roleTitle = obj.optString("roleTitle").trim(),
            instrumentOrField = obj.optString("instrumentOrField").trim(),
            details = obj.optString("details").trim(),
            adminNote = obj.optString("adminNote").trim(),
            reviewerName = obj.optString("reviewerName").trim(),
            reviewerRole = obj.optString("reviewerRole").trim(),
            reviewHistory = hist,
            subscriptionId = obj.optString("subscriptionId").trim(),
            createdAtMs = obj.optLong("createdAtMs", 0L),
            updatedAtMs = obj.optLong("updatedAtMs", 0L),
            reviewedAtMs = obj.optLong("reviewedAtMs", 0L)
        )
    }

    fun parseHistoryEntry(h: JSONObject?): BtmoSubscriptionHistoryEntry? {
        if (h == null) return null
        return BtmoSubscriptionHistoryEntry(
            id = h.optString("id"),
            action = h.optString("action"),
            actorUsername = h.optString("actorUsername"),
            actorRole = h.optString("actorRole"),
            previousStatus = h.optString("previousStatus"),
            newStatus = h.optString("newStatus"),
            previousEndAtMs = h.optLong("previousEndAtMs", 0L),
            newEndAtMs = h.optLong("newEndAtMs", 0L),
            preservedRemainingDays = h.optBoolean("preservedRemainingDays", false),
            addedDays = h.optInt("addedDays", 0),
            reason = h.optString("reason"),
            timestampMs = h.optLong("timestampMs", 0L)
        )
    }

    fun parseSubscription(obj: JSONObject?): BtmoSubscriptionRecord? {
        if (obj == null) return null
        val id = obj.optString("id").trim()
        if (id.isBlank()) return null
        val histArr = obj.optJSONArray("renewalHistory")
        val hist = buildList {
            if (histArr != null) {
                for (i in 0 until histArr.length()) {
                    parseHistoryEntry(histArr.optJSONObject(i))?.let { add(it) }
                }
            }
        }
        return BtmoSubscriptionRecord(
            id = id,
            trackType = BtmoTrackType.fromWire(obj.optString("trackType")),
            entityId = obj.optString("entityId").trim(),
            userId = obj.optString("userId").trim(),
            entityTitle = obj.optString("entityTitle").trim(),
            phone = obj.optString("phone").trim(),
            status = BtmoSubscriptionStatus.fromWire(obj.optString("status")),
            startAtMs = obj.optLong("startAtMs", 0L),
            endAtMs = obj.optLong("endAtMs", 0L),
            daysRemaining = obj.optInt("daysRemaining", 0),
            hoursRemaining = obj.optInt("hoursRemaining", 0),
            isExpiringSoon = obj.optBoolean("isExpiringSoon", false),
            renewalCount = obj.optInt("renewalCount", hist.size),
            renewalHistory = hist,
            deactivationReason = obj.optString("deactivationReason").trim(),
            lastRequestId = obj.optString("lastRequestId").trim(),
            createdAtMs = obj.optLong("createdAtMs", 0L),
            updatedAtMs = obj.optLong("updatedAtMs", 0L),
            updatedBy = obj.optString("updatedBy").trim()
        )
    }

    fun parseDisplayItem(obj: JSONObject?): BtmoDisplayItem? {
        if (obj == null) return null
        val id = obj.optString("id").trim()
        val title = obj.optString("title").trim()
        if (id.isBlank() || title.isBlank()) return null
        val cleanTitle = if (id == "btmo_track_individual" && title == "درخواست عضویت هنرجو و متقاضی حقیقی") {
            "درخواست عضویت هنرجو و متقاضی"
        } else {
            title
        }
        val rawDesc = obj.optString("description").trim()
        val cleanDesc = if (id == "btmo_track_individual" && rawDesc.contains("متقاضیان حقیقی")) {
            "مسیر مستقل برای هنرجویان، کارآموزان، نوازندگان و سایر افرادی که به‌صورت فردی قصد عضویت در BTMO را دارند."
        } else {
            rawDesc
        }
        return BtmoDisplayItem(
            id = id,
            itemKind = obj.optString("itemKind", "SERVICE").trim(),
            trackScope = obj.optString("trackScope", "ALL").trim(),
            actionKey = obj.optString("actionKey").trim(),
            title = cleanTitle,
            description = cleanDesc,
            iconKey = obj.optString("iconKey", "SCHOOL").trim(),
            imageUrl = obj.optString("imageUrl").trim(),
            enabled = obj.optBoolean("enabled", true),
            hidden = obj.optBoolean("hidden", false),
            sortOrder = obj.optInt("sortOrder", 0),
            isBuiltIn = obj.optBoolean("isBuiltIn", true),
            updatedAtMs = obj.optLong("updatedAtMs", 0L),
            updatedBy = obj.optString("updatedBy").trim()
        )
    }

    fun parseDisplayConfig(obj: JSONObject?): BtmoDisplayConfig {
        if (obj == null) return BtmoDisplayConfig()
        val arr = obj.optJSONArray("items")
        val items = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    parseDisplayItem(arr.optJSONObject(i))?.let { add(it) }
                }
            }
        }
        return BtmoDisplayConfig(
            items = if (items.isEmpty()) BtmoSeedDefaults.defaultDisplayItems else items.sortedBy { it.sortOrder },
            updatedAtMs = obj.optLong("updatedAtMs", 0L),
            updatedBy = obj.optString("updatedBy").trim()
        )
    }

    fun encodeDisplayConfig(cfg: BtmoDisplayConfig): JSONObject = JSONObject().apply {
        put("updatedAtMs", cfg.updatedAtMs)
        put("updatedBy", cfg.updatedBy)
        put("items", JSONArray().apply {
            cfg.items.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("itemKind", item.itemKind)
                    put("trackScope", item.trackScope)
                    put("actionKey", item.actionKey)
                    put("title", item.title)
                    put("description", item.description)
                    put("iconKey", item.iconKey)
                    put("imageUrl", item.imageUrl)
                    put("enabled", item.enabled)
                    put("hidden", item.hidden)
                    put("sortOrder", item.sortOrder)
                    put("isBuiltIn", item.isBuiltIn)
                    put("updatedAtMs", item.updatedAtMs)
                    put("updatedBy", item.updatedBy)
                })
            }
        })
    }

    fun parsePublicOverview(obj: JSONObject?): BtmoPublicOverview {
        if (obj == null) return BtmoPublicOverview()
        val cArr = obj.optJSONArray("centers")
        val centers = buildList {
            if (cArr != null) {
                for (i in 0 until cArr.length()) {
                    parseCenter(cArr.optJSONObject(i))?.let { add(it) }
                }
            }
        }
        return BtmoPublicOverview(
            centers = if (centers.isEmpty()) BtmoSeedDefaults.defaultCenters else centers.sortedBy { it.sortOrder },
            displayConfig = parseDisplayConfig(obj.optJSONObject("displayConfig")),
            serverNowMs = obj.optLong("serverNowMs", 0L)
        )
    }

    fun encodePublicOverview(overview: BtmoPublicOverview): JSONObject = JSONObject().apply {
        put("serverNowMs", overview.serverNowMs)
        put("displayConfig", encodeDisplayConfig(overview.displayConfig))
        put("centers", JSONArray().apply {
            overview.centers.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("city", c.city)
                    put("address", c.address)
                    put("phone", c.phone)
                    put("managerName", c.managerName)
                    put("description", c.description)
                    put("certNote", c.certNote)
                    put("noteIsDiploma", c.noteIsDiploma)
                    put("logoUrl", c.logoUrl)
                    put("membershipStatus", c.membershipStatus)
                    put("subscriptionId", c.subscriptionId)
                    put("hidden", c.hidden)
                    put("deleted", c.deleted)
                    put("sortOrder", c.sortOrder)
                    put("createdAtMs", c.createdAtMs)
                    put("updatedAtMs", c.updatedAtMs)
                    put("updatedBy", c.updatedBy)
                })
            }
        })
    }

    fun parseUserStatusBundle(obj: JSONObject?): BtmoUserStatusBundle {
        if (obj == null) return BtmoUserStatusBundle()
        val rArr = obj.optJSONArray("requests")
        val reqs = buildList {
            if (rArr != null) {
                for (i in 0 until rArr.length()) {
                    parseRequest(rArr.optJSONObject(i))?.let { add(it) }
                }
            }
        }
        val sArr = obj.optJSONArray("subscriptions")
        val subs = buildList {
            if (sArr != null) {
                for (i in 0 until sArr.length()) {
                    parseSubscription(sArr.optJSONObject(i))?.let { add(it) }
                }
            }
        }
        return BtmoUserStatusBundle(
            requests = reqs,
            subscriptions = subs,
            academySubscription = parseSubscription(obj.optJSONObject("academySubscription"))
                ?: subs.firstOrNull { it.trackType == BtmoTrackType.ACADEMY },
            individualSubscription = parseSubscription(obj.optJSONObject("individualSubscription"))
                ?: subs.firstOrNull { it.trackType == BtmoTrackType.INDIVIDUAL },
            individualProfile = parseIndividual(obj.optJSONObject("individualProfile")),
            serverNowMs = obj.optLong("serverNowMs", 0L)
        )
    }

    fun parseAdminWorkspaceBundle(obj: JSONObject?): BtmoAdminWorkspaceBundle {
        if (obj == null) return BtmoAdminWorkspaceBundle()
        val centers = buildList {
            val arr = obj.optJSONArray("centers")
            if (arr != null) for (i in 0 until arr.length()) parseCenter(arr.optJSONObject(i))?.let { add(it) }
        }
        val individuals = buildList {
            val arr = obj.optJSONArray("individuals")
            if (arr != null) for (i in 0 until arr.length()) parseIndividual(arr.optJSONObject(i))?.let { add(it) }
        }
        val requests = buildList {
            val arr = obj.optJSONArray("requests")
            if (arr != null) for (i in 0 until arr.length()) parseRequest(arr.optJSONObject(i))?.let { add(it) }
        }
        val subscriptions = buildList {
            val arr = obj.optJSONArray("subscriptions")
            if (arr != null) for (i in 0 until arr.length()) parseSubscription(arr.optJSONObject(i))?.let { add(it) }
        }
        val auditLogs = buildList {
            val arr = obj.optJSONArray("auditLogs")
            if (arr != null) for (i in 0 until arr.length()) parseHistoryEntry(arr.optJSONObject(i))?.let { add(it) }
        }
        return BtmoAdminWorkspaceBundle(
            centers = centers.sortedBy { it.sortOrder },
            individuals = individuals,
            requests = requests,
            subscriptions = subscriptions,
            displayConfig = parseDisplayConfig(obj.optJSONObject("displayConfig")),
            auditLogs = auditLogs,
            serverNowMs = obj.optLong("serverNowMs", 0L)
        )
    }
}
