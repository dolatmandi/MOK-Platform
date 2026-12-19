package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.ui.graphics.vector.ImageVector
import org.json.JSONArray
import org.json.JSONObject

data class AppStructureNode(
    val id: String,
    val parentId: String = "",
    val title: String,
    val subtitle: String = "",
    val description: String = "",
    val iconKey: String = "folder",
    val imageUrl: String = "",
    val bannerUrl: String = "",
    val placement: String = "HOME_GRID",
    val targetType: String = "INTERNAL_ROUTE",
    val targetRoute: String = "",
    val accentHex: String = "",
    val sortOrder: Int = 0,
    val enabled: Boolean = true,
    val visibleToRoles: List<String> = listOf("ALL"),
    val isSystem: Boolean = false,
    val updatedAtEpochMs: Long = 0L,
    val updatedBy: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("parentId", parentId)
        put("title", title)
        put("subtitle", subtitle)
        put("description", description)
        put("iconKey", iconKey)
        put("imageUrl", imageUrl)
        put("bannerUrl", bannerUrl)
        put("placement", placement)
        put("targetType", targetType)
        put("targetRoute", targetRoute)
        put("accentHex", accentHex)
        put("sortOrder", sortOrder)
        put("enabled", enabled)
        put("visibleToRoles", JSONArray(visibleToRoles.ifEmpty { listOf("ALL") }))
        put("isSystem", isSystem)
        if (updatedAtEpochMs > 0L) put("updatedAtEpochMs", updatedAtEpochMs)
        if (updatedBy.isNotBlank()) put("updatedBy", updatedBy)
    }
}

data class AppStructureFeatureFlags(
    val dynamicMenusEnabled: Boolean = true,
    val workshopsEnabled: Boolean = true,
    val offlineCacheEnabled: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("dynamicMenusEnabled", dynamicMenusEnabled)
        put("workshopsEnabled", workshopsEnabled)
        put("offlineCacheEnabled", offlineCacheEnabled)
    }
}

data class AppStructureHistoryEntry(
    val version: Int,
    val publishedAtEpochMs: Long,
    val publishedBy: String,
    val note: String,
    val nodeCount: Int
)

data class AppStructurePayload(
    val schemaVersion: Int = 1,
    val version: Int = 0,
    val etag: String = "",
    val publishedAtEpochMs: Long = 0L,
    val publishedBy: String = "",
    val featureFlags: AppStructureFeatureFlags = AppStructureFeatureFlags(),
    val nodes: List<AppStructureNode> = emptyList()
) {
    fun childrenOf(parentId: String): List<AppStructureNode> =
        nodes.filter { it.enabled && it.parentId == parentId }
            .sortedWith(compareBy<AppStructureNode> { it.sortOrder }.thenBy { it.id })

    fun nodesForPlacement(placement: String): List<AppStructureNode> =
        nodes.filter { it.enabled && it.placement.equals(placement, ignoreCase = true) && it.parentId.isBlank() }
            .sortedWith(compareBy<AppStructureNode> { it.sortOrder }.thenBy { it.id })
}

data class AdminAppStructureState(
    val schemaVersion: Int = 1,
    val publishedVersion: Int = 1,
    val publishedAtEpochMs: Long = 0L,
    val publishedBy: String = "",
    val etag: String = "",
    val hasUnpublishedChanges: Boolean = false,
    val draftUpdatedAtEpochMs: Long = 0L,
    val draftUpdatedBy: String = "",
    val featureFlags: AppStructureFeatureFlags = AppStructureFeatureFlags(),
    val publishedNodes: List<AppStructureNode> = emptyList(),
    val draftNodes: List<AppStructureNode> = emptyList(),
    val history: List<AppStructureHistoryEntry> = emptyList()
)

object AppStructureDefaults {
    private val UNSAFE_SCHEME = Regex("^(javascript|vbscript|data|file|content|blob|intent):", RegexOption.IGNORE_CASE)
    private val SAFE_ROUTE_REGEX = Regex("^[a-zA-Z0-9:_./?=&%-]{1,300}$")
    private val SAFE_INTERNAL_MEDIA = Regex("^/api/portal/media/[a-zA-Z0-9._%+-]+(\\?.*)?$", RegexOption.IGNORE_CASE)

    val allowedPlacements = listOf(
        "HOME_FEATURED" to "کارت ویژه صفحه اصلی",
        "HOME_GRID" to "شبکه اصلی دسترسی سریع",
        "HOME_EXTRA" to "ردیف تکمیلی صفحه اصلی",
        "PROGRAMS" to "زیربخش برنامه‌ها",
        "SUBMENU" to "زیرمنوی سلسله‌مراتبی",
        "DRAWER" to "منوی کناری"
    )

    val allowedTargetTypes = listOf(
        "INTERNAL_ROUTE" to "مسیر داخلی برنامه",
        "SUBMENU" to "زیرمنوی چندسطحی",
        "DYNAMIC_PAGE" to "صفحه محتوایی پویا",
        "EXTERNAL_URL" to "لینک امن وب (HTTPS)",
        "SECTION" to "بخش محتوایی"
    )

    val allowedRoles = listOf(
        "ALL" to "عموم کاربران",
        "AUTHENTICATED" to "کاربران واردشده",
        "MEMBER" to "اعضای تأییدشده",
        "ADMIN" to "مدیران",
        "OWNER" to "مالک"
    )

    val allowedIconKeys = listOf(
        "library_music", "video_library", "storefront", "groups", "verified_user",
        "event", "school", "healing", "graphic_eq", "support_agent", "hub",
        "music_note", "stadium", "article", "campaign", "star", "folder",
        "dashboard", "info", "explore", "schedule", "auto_awesome",
        "workspace_premium", "mic", "newspaper", "headphones"
    )

    fun resolveIcon(iconKey: String): ImageVector = when (iconKey.trim().lowercase()) {
        "library_music" -> Icons.Default.LibraryMusic
        "video_library" -> Icons.Default.VideoLibrary
        "storefront" -> Icons.Default.Storefront
        "groups" -> Icons.Default.Groups
        "verified_user" -> Icons.Default.VerifiedUser
        "event" -> Icons.Default.Event
        "school" -> Icons.Default.School
        "healing" -> Icons.Default.Healing
        "graphic_eq" -> Icons.Default.GraphicEq
        "support_agent" -> Icons.Default.SupportAgent
        "hub" -> Icons.Default.Hub
        "music_note" -> Icons.Default.MusicNote
        "stadium" -> Icons.Default.Stadium
        "article" -> Icons.Default.Article
        "campaign" -> Icons.Default.Campaign
        "star" -> Icons.Default.Star
        "dashboard" -> Icons.Default.Dashboard
        "info" -> Icons.Default.Info
        "explore" -> Icons.Default.Explore
        "schedule" -> Icons.Default.Schedule
        "auto_awesome" -> Icons.Default.AutoAwesome
        "workspace_premium" -> Icons.Default.WorkspacePremium
        "mic" -> Icons.Default.Mic
        "newspaper" -> Icons.Default.Newspaper
        "headphones" -> Icons.Default.Headphones
        else -> Icons.Default.Folder
    }

    fun isSafeUrl(raw: String): Boolean {
        val clean = raw.trim()
        if (clean.isEmpty()) return true
        if (UNSAFE_SCHEME.containsMatchIn(clean)) return false
        if (SAFE_INTERNAL_MEDIA.matches(clean)) return true
        return clean.startsWith("https://", ignoreCase = true) || clean.startsWith("http://", ignoreCase = true)
    }

    fun isSafeRoute(targetType: String, raw: String): Boolean {
        val clean = raw.trim()
        if (clean.isEmpty()) return true
        if (UNSAFE_SCHEME.containsMatchIn(clean)) return false
        return if (targetType.equals("EXTERNAL_URL", ignoreCase = true)) {
            isSafeUrl(clean)
        } else {
            SAFE_ROUTE_REGEX.matches(clean)
        }
    }

    fun parseNode(obj: JSONObject?): AppStructureNode? {
        if (obj == null) return null
        val id = obj.optString("id", "").trim()
        val title = obj.optString("title", "").trim()
        if (id.isEmpty() || title.isEmpty()) return null
        val targetType = obj.optString("targetType", "INTERNAL_ROUTE").trim().uppercase()
        val rawRoute = obj.optString("targetRoute", "").trim()
        val safeRoute = if (isSafeRoute(targetType, rawRoute)) rawRoute else ""
        val rawImage = obj.optString("imageUrl", "").trim()
        val rawBanner = obj.optString("bannerUrl", "").trim()
        val rolesArr = obj.optJSONArray("visibleToRoles")
        val roles = buildList {
            if (rolesArr != null) {
                for (i in 0 until rolesArr.length()) {
                    val r = rolesArr.optString(i, "").trim().uppercase()
                    if (r.isNotEmpty()) add(r)
                }
            }
        }.ifEmpty { listOf("ALL") }

        return AppStructureNode(
            id = id.take(64),
            parentId = obj.optString("parentId", "").trim().take(64).takeIf { it != id }.orEmpty(),
            title = title.take(120),
            subtitle = obj.optString("subtitle", "").trim().take(200),
            description = obj.optString("description", "").trim().take(2000),
            iconKey = obj.optString("iconKey", "folder").trim().lowercase(),
            imageUrl = if (isSafeUrl(rawImage)) rawImage.take(500) else "",
            bannerUrl = if (isSafeUrl(rawBanner)) rawBanner.take(500) else "",
            placement = obj.optString("placement", "HOME_GRID").trim().uppercase(),
            targetType = targetType,
            targetRoute = safeRoute.take(300),
            accentHex = obj.optString("accentHex", "").trim().take(12),
            sortOrder = obj.optInt("sortOrder", 0).coerceIn(0, 9999),
            enabled = obj.optBoolean("enabled", true),
            visibleToRoles = roles,
            isSystem = obj.optBoolean("isSystem", false),
            updatedAtEpochMs = obj.optLong("updatedAtEpochMs", 0L),
            updatedBy = obj.optString("updatedBy", "").trim().take(120)
        )
    }

    /**
     * Validates a candidate list of nodes (cycle detection + unique IDs).
     * Returns null if invalid so callers keep the last known valid cache.
     */
    fun validateNodesOrNull(nodes: List<AppStructureNode>): List<AppStructureNode>? {
        if (nodes.size > 250) return null
        val seen = mutableSetOf<String>()
        val unique = mutableListOf<AppStructureNode>()
        for (n in nodes) {
            if (n.id.isBlank() || n.title.isBlank() || !seen.add(n.id)) continue
            unique.add(n)
        }
        val byId = unique.associateBy { it.id }
        val normalized = unique.map { n ->
            val safeParent = if (n.parentId.isNotEmpty() && byId.containsKey(n.parentId) && n.parentId != n.id) n.parentId else ""
            n.copy(parentId = safeParent)
        }
        val normById = normalized.associateBy { it.id }
        for (node in normalized) {
            val visited = mutableSetOf(node.id)
            var cursor = node.parentId
            while (cursor.isNotEmpty()) {
                if (!visited.add(cursor)) return null // Cycle detected!
                cursor = normById[cursor]?.parentId.orEmpty()
            }
        }
        return normalized.sortedWith(compareBy<AppStructureNode> { it.sortOrder }.thenBy { it.id })
    }

    fun parsePublicPayload(obj: JSONObject?): AppStructurePayload? {
        if (obj == null) return null
        val rawNodes = obj.optJSONArray("nodes") ?: return null
        val parsed = buildList {
            for (i in 0 until rawNodes.length()) {
                parseNode(rawNodes.optJSONObject(i))?.let { add(it) }
            }
        }
        val validated = validateNodesOrNull(parsed) ?: return null
        val flagsObj = obj.optJSONObject("featureFlags")
        val flags = AppStructureFeatureFlags(
            dynamicMenusEnabled = flagsObj?.optBoolean("dynamicMenusEnabled", true) ?: true,
            workshopsEnabled = flagsObj?.optBoolean("workshopsEnabled", true) ?: true,
            offlineCacheEnabled = flagsObj?.optBoolean("offlineCacheEnabled", true) ?: true
        )
        return AppStructurePayload(
            schemaVersion = obj.optInt("schemaVersion", 1),
            version = obj.optInt("version", 0),
            etag = obj.optString("etag", "").trim(),
            publishedAtEpochMs = obj.optLong("publishedAtEpochMs", 0L),
            publishedBy = obj.optString("publishedBy", "").trim(),
            featureFlags = flags,
            nodes = validated
        )
    }

    fun parseAdminState(obj: JSONObject?): AdminAppStructureState? {
        if (obj == null) return null
        fun readList(key: String): List<AppStructureNode> {
            val arr = obj.optJSONArray(key) ?: return emptyList()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    parseNode(arr.optJSONObject(i))?.let { add(it) }
                }
            }
            return validateNodesOrNull(list) ?: emptyList()
        }
        val histArr = obj.optJSONArray("history")
        val history = buildList {
            if (histArr != null) {
                for (i in 0 until histArr.length()) {
                    val h = histArr.optJSONObject(i) ?: continue
                    add(
                        AppStructureHistoryEntry(
                            version = h.optInt("version", 0),
                            publishedAtEpochMs = h.optLong("publishedAtEpochMs", 0L),
                            publishedBy = h.optString("publishedBy", "").trim(),
                            note = h.optString("note", "").trim(),
                            nodeCount = h.optInt("nodeCount", 0)
                        )
                    )
                }
            }
        }
        val flagsObj = obj.optJSONObject("featureFlags")
        val flags = AppStructureFeatureFlags(
            dynamicMenusEnabled = flagsObj?.optBoolean("dynamicMenusEnabled", true) ?: true,
            workshopsEnabled = flagsObj?.optBoolean("workshopsEnabled", true) ?: true,
            offlineCacheEnabled = flagsObj?.optBoolean("offlineCacheEnabled", true) ?: true
        )
        return AdminAppStructureState(
            schemaVersion = obj.optInt("schemaVersion", 1),
            publishedVersion = obj.optInt("publishedVersion", 1),
            publishedAtEpochMs = obj.optLong("publishedAtEpochMs", 0L),
            publishedBy = obj.optString("publishedBy", "").trim(),
            etag = obj.optString("etag", "").trim(),
            hasUnpublishedChanges = obj.optBoolean("hasUnpublishedChanges", false),
            draftUpdatedAtEpochMs = obj.optLong("draftUpdatedAtEpochMs", 0L),
            draftUpdatedBy = obj.optString("draftUpdatedBy", "").trim(),
            featureFlags = flags,
            publishedNodes = readList("publishedNodes"),
            draftNodes = readList("draftNodes"),
            history = history
        )
    }

    fun defaultPayload(): AppStructurePayload = AppStructurePayload(
        schemaVersion = 1,
        version = 0,
        etag = "",
        nodes = listOf(
            AppStructureNode(id = "home_clubs_featured", title = "باشگاه‌ها", subtitle = "به تولیدات موسیقی کرمانشاه گوش بسپارید.", iconKey = "video_library", placement = "HOME_FEATURED", targetRoute = "clubs", sortOrder = 0, isSystem = true),
            AppStructureNode(id = "home_active_ensembles_featured", title = "گروه‌نوازی‌های فعال", subtitle = "دسترسی سریع به گروه‌نوازی‌ها و ارکسترهای فعال MOK", iconKey = "library_music", placement = "HOME_FEATURED", targetRoute = "active-ensembles", sortOrder = 1, isSystem = true),
            AppStructureNode(id = "grid_band", title = "گروه‌نوازی", iconKey = "library_music", placement = "HOME_GRID", targetRoute = "band", sortOrder = 0, isSystem = true),
            AppStructureNode(id = "grid_stores", title = "نمایشگاه موسیقی", iconKey = "storefront", placement = "HOME_GRID", targetRoute = "stores", sortOrder = 1, isSystem = true),
            AppStructureNode(id = "grid_community", title = "تشکل‌ها", iconKey = "groups", placement = "HOME_GRID", targetRoute = "community", sortOrder = 2, isSystem = true),
            AppStructureNode(id = "grid_paykarha", title = "پای‌کارها", iconKey = "verified_user", placement = "HOME_GRID", targetRoute = "paykarha", sortOrder = 3, isSystem = true),
            AppStructureNode(id = "grid_programs", title = "برنامه‌ها", iconKey = "event", placement = "HOME_GRID", targetRoute = "programs", sortOrder = 4, isSystem = true),
            AppStructureNode(id = "sub_workshops", parentId = "grid_programs", title = "کارگاه‌ها", subtitle = "کارگاه‌های آموزشی و مهارتی فعال", iconKey = "school", placement = "PROGRAMS", targetRoute = "programs:workshops", sortOrder = 0, isSystem = true),
            AppStructureNode(id = "grid_clinic_music", title = "CLINIC MUSIC", iconKey = "healing", placement = "HOME_GRID", targetRoute = "clinic-music", sortOrder = 5, isSystem = true),
            AppStructureNode(id = "grid_arc_music", title = "ARC MUSIC", iconKey = "graphic_eq", placement = "HOME_GRID", targetRoute = "arc-music", sortOrder = 6, isSystem = true),
            AppStructureNode(id = "grid_suggestions", title = "انتقادات، پیشنهادات و پشتیبانی", iconKey = "support_agent", placement = "HOME_GRID", targetRoute = "suggestions", sortOrder = 7, isSystem = true),
            AppStructureNode(id = "extra_btmo", title = "BTMO", subtitle = "آشنایی با بتمو", iconKey = "hub", placement = "HOME_EXTRA", targetRoute = "about-btmo", sortOrder = 0, isSystem = true),
            AppStructureNode(id = "extra_club", title = "کلوب", subtitle = "ارتباط هنرمندان", iconKey = "groups", placement = "HOME_EXTRA", targetRoute = "performances:CLUB", sortOrder = 1, isSystem = true),
            AppStructureNode(id = "extra_saraye", title = "سرای نوازنده‌ها", subtitle = "خانه‌های تخصصی سازها", iconKey = "music_note", placement = "HOME_EXTRA", targetRoute = "performances:HOUSE", sortOrder = 2, isSystem = true),
            AppStructureNode(id = "extra_hall", title = "تالار", subtitle = "مکان‌های اجرای موسیقی", iconKey = "stadium", placement = "HOME_EXTRA", targetRoute = "performances:HALL", sortOrder = 3, isSystem = true)
        )
    )
}
