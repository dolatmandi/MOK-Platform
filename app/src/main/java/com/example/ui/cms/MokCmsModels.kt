package com.example.ui.cms

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import org.json.JSONObject

enum class MokCmsTextRole(
    val key: String,
    val titleFa: String,
    val editorActionLabelFa: String
) {
    TITLE("title", "عنوان", "ویرایش عنوان"),
    SUBTITLE("subtitle", "زیرعنوان", "ویرایش زیرعنوان"),
    DESCRIPTION("description", "توضیحات", "ویرایش توضیحات"),
    TEXT("text", "متن", "ویرایش متن"),
    BUTTON_LABEL("buttonLabel", "متن دکمه", "ویرایش متن دکمه"),
    PLACEHOLDER("placeholder", "متن راهنمای فیلد", "ویرایش متن راهنما"),
    MENU_LABEL("menuLabel", "عنوان منو", "ویرایش نام منو"),
    NOTIFICATION_TEXT("notificationText", "متن اعلان / بنر", "ویرایش متن اعلان");

    companion object {
        fun fromRaw(raw: String?): MokCmsTextRole =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) || it.name.equals(raw?.trim(), ignoreCase = true) }
                ?: TEXT
    }
}

enum class MokVisibilityStatus(val key: String, val titleFa: String) {
    VISIBLE("VISIBLE", "نمایش عمومی"),
    HIDDEN("HIDDEN", "مخفی از کاربران عادی");

    companion object {
        fun fromRaw(raw: String?, isHiddenFallback: Boolean = false): MokVisibilityStatus =
            when {
                raw.equals("HIDDEN", ignoreCase = true) -> HIDDEN
                raw.equals("VISIBLE", ignoreCase = true) -> VISIBLE
                isHiddenFallback -> HIDDEN
                else -> VISIBLE
            }
    }
}

@Immutable
data class MokComponentVisibility(
    val isHidden: Boolean = false,
    val visibilityStatus: MokVisibilityStatus = if (isHidden) MokVisibilityStatus.HIDDEN else MokVisibilityStatus.VISIBLE,
    val updatedAtEpochMs: Long = 0L,
    val updatedBy: String = ""
) {
    fun normalized(isProtected: Boolean = false): MokComponentVisibility {
        if (isProtected) {
            return MokComponentVisibility(
                isHidden = false,
                visibilityStatus = MokVisibilityStatus.VISIBLE,
                updatedAtEpochMs = updatedAtEpochMs,
                updatedBy = updatedBy
            )
        }
        val effectiveHidden = isHidden || visibilityStatus == MokVisibilityStatus.HIDDEN
        return copy(
            isHidden = effectiveHidden,
            visibilityStatus = if (effectiveHidden) MokVisibilityStatus.HIDDEN else MokVisibilityStatus.VISIBLE
        )
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("isHidden", isHidden)
        put("visibilityStatus", if (isHidden) MokVisibilityStatus.HIDDEN.key else MokVisibilityStatus.VISIBLE.key)
        put("updatedAtEpochMs", updatedAtEpochMs)
        if (updatedBy.isNotBlank()) put("updatedBy", updatedBy.take(120))
    }

    companion object {
        fun fromJson(obj: JSONObject?, isProtected: Boolean = false): MokComponentVisibility? {
            if (obj == null) return null
            if (isProtected) return null
            val rawHidden = obj.optBoolean("isHidden", false)
            val status = MokVisibilityStatus.fromRaw(obj.optString("visibilityStatus", ""), rawHidden)
            val effectiveHidden = rawHidden || status == MokVisibilityStatus.HIDDEN
            return MokComponentVisibility(
                isHidden = effectiveHidden,
                visibilityStatus = if (effectiveHidden) MokVisibilityStatus.HIDDEN else MokVisibilityStatus.VISIBLE,
                updatedAtEpochMs = obj.optLong("updatedAtEpochMs", 0L),
                updatedBy = obj.optString("updatedBy", "").take(120)
            )
        }
    }
}

fun sanitizeCmsKey(raw: String?): String? {
    val clean = raw?.trim()?.take(120) ?: return null
    if (clean.isEmpty()) return null
    return if (clean.all { it.isLetterOrDigit() || it == '_' || it == '-' || it == '.' || it == ':' }) {
        clean
    } else {
        null
    }
}

@Immutable
data class MokCmsTextMeta(
    val visible: Boolean = true,
    val updatedAtEpochMs: Long = 0L,
    val updatedBy: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("visible", visible)
        put("updatedAtEpochMs", updatedAtEpochMs)
        if (updatedBy.isNotBlank()) put("updatedBy", updatedBy.take(120))
    }

    companion object {
        fun fromJson(obj: JSONObject?): MokCmsTextMeta? {
            if (obj == null) return null
            return MokCmsTextMeta(
                visible = obj.optBoolean("visible", true),
                updatedAtEpochMs = obj.optLong("updatedAtEpochMs", 0L),
                updatedBy = obj.optString("updatedBy", "").take(120)
            )
        }
    }
}

@Immutable
data class MokCmsConfig(
    val textOverrides: Map<String, String> = emptyMap(),
    val textMetadata: Map<String, MokCmsTextMeta> = emptyMap(),
    val visibilityOverrides: Map<String, MokComponentVisibility> = emptyMap(),
    val updatedAtEpochMs: Long = 0L,
    val updatedBy: String = "",
    val locale: String = MokCmsKeyNormalizer.DEFAULT_LOCALE
) {
    val customizedTextCount: Int
        get() = textOverrides.size

    val hiddenComponentCount: Int
        get() = visibilityOverrides.count { (id, v) -> !isProtectedComponent(id) && v.isHidden }

    val hasAnyCustomization: Boolean
        get() = customizedTextCount > 0 || hiddenComponentCount > 0

    fun metaForText(textKey: String): MokCmsTextMeta? =
        MokCmsKeyNormalizer.normalizeKey(textKey)?.let { textMetadata[it] }

    fun isProtectedComponent(componentId: String): Boolean =
        componentId.trim() in PROTECTED_COMPONENT_IDS

    fun resolveText(textKey: String, defaultText: String, restoreDefault: Boolean = false): String =
        resolveCmsDisplayText(
            config = this,
            textKey = textKey,
            defaultText = defaultText,
            restoreDefault = restoreDefault
        )

    fun hasTextOverride(textKey: String): Boolean =
        MokCmsKeyNormalizer.findEntry(textOverrides, textKey) != null

    fun isHidden(componentId: String): Boolean {
        val cleanId = sanitizeCmsKey(componentId) ?: return false
        if (isProtectedComponent(cleanId)) return false
        val state = visibilityOverrides[cleanId] ?: return false
        return state.isHidden || state.visibilityStatus == MokVisibilityStatus.HIDDEN
    }

    fun visibilityStatus(componentId: String): MokVisibilityStatus =
        if (isHidden(componentId)) MokVisibilityStatus.HIDDEN else MokVisibilityStatus.VISIBLE

    fun withTextOverride(
        textKey: String,
        newText: String?,
        updatedBy: String = this.updatedBy,
        nowMs: Long = System.currentTimeMillis()
    ): MokCmsConfig {
        val cleanKey = MokCmsKeyNormalizer.normalizeKey(textKey) ?: return this
        val next = textOverrides.toMutableMap()
        val nextMeta = textMetadata.toMutableMap()
        val stamp = maxOf(updatedAtEpochMs + 1L, nowMs)
        if (newText == null) {
            next.remove(cleanKey)
            nextMeta.remove(cleanKey)
        } else {
            val normalizedVal = if (newText.isEmpty()) "" else newText.trimEnd().take(4000)
            next[cleanKey] = normalizedVal
            nextMeta[cleanKey] = (nextMeta[cleanKey] ?: MokCmsTextMeta()).copy(
                updatedAtEpochMs = stamp,
                updatedBy = updatedBy.take(120)
            )
        }
        return copy(
            textOverrides = next,
            textMetadata = nextMeta,
            updatedAtEpochMs = stamp,
            updatedBy = updatedBy.take(120)
        )
    }

    fun withTextOverrides(
        updates: Map<String, String?>,
        updatedBy: String = this.updatedBy,
        nowMs: Long = System.currentTimeMillis()
    ): MokCmsConfig {
        val next = textOverrides.toMutableMap()
        val nextMeta = textMetadata.toMutableMap()
        val stamp = maxOf(updatedAtEpochMs + 1L, nowMs)
        updates.forEach { (rawKey, rawValue) ->
            val cleanKey = MokCmsKeyNormalizer.normalizeKey(rawKey) ?: return@forEach
            if (rawValue == null) {
                next.remove(cleanKey)
                nextMeta.remove(cleanKey)
            } else {
                val normalizedVal = if (rawValue.isEmpty()) "" else rawValue.trimEnd().take(4000)
                next[cleanKey] = normalizedVal
                nextMeta[cleanKey] = (nextMeta[cleanKey] ?: MokCmsTextMeta()).copy(
                    updatedAtEpochMs = stamp,
                    updatedBy = updatedBy.take(120)
                )
            }
        }
        return copy(
            textOverrides = next,
            textMetadata = nextMeta,
            updatedAtEpochMs = stamp,
            updatedBy = updatedBy.take(120)
        )
    }

    fun withVisibility(
        componentId: String,
        hidden: Boolean,
        updatedBy: String = this.updatedBy,
        nowMs: Long = System.currentTimeMillis()
    ): MokCmsConfig {
        val cleanId = sanitizeCmsKey(componentId) ?: return this
        if (isProtectedComponent(cleanId)) return this
        val next = visibilityOverrides.toMutableMap()
        val stamp = maxOf(updatedAtEpochMs + 1L, nowMs)
        if (!hidden) {
            next.remove(cleanId)
        } else {
            next[cleanId] = MokComponentVisibility(
                isHidden = true,
                visibilityStatus = MokVisibilityStatus.HIDDEN,
                updatedAtEpochMs = stamp,
                updatedBy = updatedBy.take(120)
            )
        }
        return copy(
            visibilityOverrides = next,
            updatedAtEpochMs = stamp,
            updatedBy = updatedBy.take(120)
        )
    }

    fun toggleVisibility(
        componentId: String,
        updatedBy: String = this.updatedBy,
        nowMs: Long = System.currentTimeMillis()
    ): MokCmsConfig = withVisibility(
        componentId = componentId,
        hidden = !isHidden(componentId),
        updatedBy = updatedBy,
        nowMs = nowMs
    )

    fun restoreTextKey(
        textKey: String,
        updatedBy: String = this.updatedBy,
        nowMs: Long = System.currentTimeMillis()
    ): MokCmsConfig = withTextOverride(textKey, null, updatedBy, nowMs)

    fun restoreAll(
        updatedBy: String = this.updatedBy,
        nowMs: Long = System.currentTimeMillis()
    ): MokCmsConfig = MokCmsConfig(
        textOverrides = emptyMap(),
        visibilityOverrides = emptyMap(),
        updatedAtEpochMs = maxOf(updatedAtEpochMs + 1L, nowMs),
        updatedBy = updatedBy.take(120)
    )

    fun toJson(): JSONObject = JSONObject().apply {
        val textObj = JSONObject()
        textOverrides.entries.take(3000).forEach { (k, v) ->
            val cleanKey = MokCmsKeyNormalizer.normalizeKey(k)
            if (cleanKey != null) {
                val normalizedVal = if (v.isEmpty()) "" else v.trimEnd().take(4000)
                textObj.put(cleanKey, normalizedVal)
            }
        }
        put("textOverrides", textObj)
        put("locale", MokCmsKeyNormalizer.normalizeLocale(locale))

        val metaObj = JSONObject()
        textMetadata.entries.take(3000).forEach { (k, v) ->
            val cleanKey = sanitizeCmsKey(k)
            if (cleanKey != null) {
                metaObj.put(cleanKey, v.toJson())
            }
        }
        put("textMetadata", metaObj)

        val visObj = JSONObject()
        visibilityOverrides.entries.take(2000).forEach { (k, v) ->
            val cleanKey = sanitizeCmsKey(k)
            if (cleanKey != null && !isProtectedComponent(cleanKey)) {
                val normalized = v.normalized(isProtected = false)
                if (normalized.isHidden) {
                    visObj.put(cleanKey, normalized.toJson())
                }
            }
        }
        put("visibilityOverrides", visObj)
        put("updatedAtEpochMs", updatedAtEpochMs)
        if (updatedBy.isNotBlank()) put("updatedBy", updatedBy.take(120))
    }

    companion object {
        val PROTECTED_COMPONENT_IDS: Set<String> = setOf(
            "screen_admin_dashboard",
            "screen_auth",
            "screen_force_change_password",
            "chrome_top_bar",
            "admin_tile_CMS_TEXT_VISIBILITY",
            "admin_tile_SECURITY_USERS",
            "admin_tile_CARD_COLOR_THEME",
            "btn_login_submit"
        )

        fun fromJson(obj: JSONObject?): MokCmsConfig? {
            if (obj == null || obj.length() == 0) return null
            val texts = LinkedHashMap<String, String>()
            obj.optJSONObject("textOverrides")?.let { textObj ->
                val keys = textObj.keys()
                while (keys.hasNext() && texts.size < 3000) {
                    val rawKey = keys.next()
                    val key = MokCmsKeyNormalizer.normalizeKey(rawKey) ?: continue
                    if (textObj.isNull(rawKey)) continue
                    val rawVal = textObj.optString(rawKey, "")
                    texts[key] = if (rawVal.isEmpty()) "" else rawVal.trimEnd().take(4000)
                }
            }
            val visibility = LinkedHashMap<String, MokComponentVisibility>()
            obj.optJSONObject("visibilityOverrides")?.let { visObj ->
                val keys = visObj.keys()
                while (keys.hasNext() && visibility.size < 2000) {
                    val key = sanitizeCmsKey(keys.next()) ?: continue
                    if (key in PROTECTED_COMPONENT_IDS) continue
                    val parsed = MokComponentVisibility.fromJson(
                        visObj.optJSONObject(key),
                        isProtected = false
                    )
                    if (parsed != null && parsed.isHidden) {
                        visibility[key] = parsed
                    }
                }
            }
            val metaMap = LinkedHashMap<String, MokCmsTextMeta>()
            obj.optJSONObject("textMetadata")?.let { metaObj ->
                val keys = metaObj.keys()
                while (keys.hasNext() && metaMap.size < 3000) {
                    val key = sanitizeCmsKey(keys.next()) ?: continue
                    MokCmsTextMeta.fromJson(metaObj.optJSONObject(key))?.let { metaMap[key] = it }
                }
            }
            return MokCmsConfig(
                textOverrides = texts,
                textMetadata = metaMap,
                visibilityOverrides = visibility,
                updatedAtEpochMs = obj.optLong("updatedAtEpochMs", 0L),
                updatedBy = obj.optString("updatedBy", "").take(120),
                locale = MokCmsKeyNormalizer.normalizeLocale(obj.optString("locale", MokCmsKeyNormalizer.DEFAULT_LOCALE))
            )
        }

        fun fromRawJson(raw: String?): MokCmsConfig? {
            if (raw.isNullOrBlank()) return null
            return runCatching { fromJson(JSONObject(raw)) }.getOrNull()
        }
    }
}

@Immutable
data class MokCmsElementScope(
    val moduleId: String = "mok",
    val sectionId: String = "general",
    val subsectionId: String = "general",
    val screenId: String = "global",
    val elementType: String = "COMPONENT"
) {
    val pathLabel: String
        get() = "$moduleId / $sectionId / $subsectionId • $screenId"
}

@Immutable
data class MokCmsAuditLogEntry(
    val id: String,
    val actorUsername: String,
    val actorRole: String,
    val actorDisplayName: String,
    val action: String,
    val moduleId: String,
    val sectionId: String,
    val subsectionId: String,
    val screenId: String,
    val elementId: String,
    val textKey: String,
    val previousValue: String?,
    val newValue: String?,
    val previousVisibility: String?,
    val newVisibility: String?,
    val createdAt: String
)

object MokCmsScopeResolver {
    fun resolve(
        componentId: String,
        textKey: String = "",
        role: MokCmsTextRole? = null
    ): MokCmsElementScope {
        val probe = "${componentId.trim()} ${textKey.trim()}".lowercase()
        val (mod, sec, sub, scr) = when {
            probe.contains("btmo") -> Quad(
                "btmo", "btmo",
                when {
                    probe.contains("about") -> "about"
                    probe.contains("club") -> "clubs"
                    probe.contains("network") -> "network"
                    else -> "general"
                },
                if (probe.contains("about")) "btmo_about" else "btmo_hub"
            )
            probe.contains("chair") || probe.contains("debate") || probe.contains("free_thinking") ->
                Quad("mok", "events", "free-thinking-chairs", "free_thinking_chairs")
            probe.contains("oun_ba_man") || probe.contains("ounbaman") ->
                Quad("mok", "events", "oun-ba-man", "oun_ba_man")
            probe.contains("no_winner") ->
                Quad("mok", "events", "no-winner-contest", "no_winner_contest")
            probe.contains("panjereh") ->
                Quad("mok", "events", "panjereh", "panjereh")
            probe.contains("music_night") ->
                Quad("mok", "events", "music-nights", "music_nights")
            probe.contains("clinic") ->
                Quad("mok", "events", "music-clinic", "music_clinic")
            probe.contains("event") ->
                Quad("mok", "events", "general", "events_hub")
            probe.startsWith("org_card_") || probe.contains("org_") -> {
                val orgMatch = Regex("^org_card_(org_[a-z0-9_]+)$").find(componentId.lowercase())?.groupValues?.getOrNull(1)
                Quad("mok", "orgs", orgMatch ?: "general", "organizations")
            }
            probe.contains("saraye") || probe.contains("house") ->
                Quad("mok", "spaces", "musicians-house", "saraye_musicians")
            probe.contains("hall") || probe.contains("venue_hall") ->
                Quad("mok", "spaces", "halls", "performance_halls")
            probe.contains("club") || probe.contains("venue_club") ->
                Quad("mok", "spaces", "clubs", "performance_clubs")
            probe.contains("arc_music") || probe.contains("ark_music") ->
                Quad("mok", "spaces", "arc-music", "arc_music")
            probe.contains("barg") ->
                Quad("mok", "barg-rizan", "videos", "barg_rizan")
            probe.contains("news") ->
                Quad("mok", "news", "general", "news")
            probe.contains("store") || probe.contains("exhibition") ->
                Quad("mok", "stores", "exhibitions", "stores")
            probe.contains("home_") ->
                Quad("mok", "home", "lobby", "home")
            probe.contains("chrome_") || probe.contains("drawer_") ->
                Quad("mok", "chrome", if (probe.contains("drawer")) "drawer" else "topbar", "app_chrome")
            probe.contains("welcome") || probe.contains("auth") || probe.contains("login") || probe.contains("splash") ->
                Quad("mok", "auth", if (probe.contains("splash")) "splash" else "welcome", "welcome_auth")
            probe.contains("profile") || probe.contains("smart_wizard") || probe.contains("membership") ->
                Quad("mok", "profile", "membership", "profile")
            probe.contains("support") || probe.contains("notif") ->
                Quad("mok", "support", "notifications", "support")
            probe.contains("admin_") ->
                Quad("mok", "admin", "panel", "admin_dashboard")
            else -> Quad("mok", "general", "general", componentId.ifBlank { "global" })
        }

        val elType = when (role) {
            MokCmsTextRole.TITLE -> "TITLE"
            MokCmsTextRole.SUBTITLE -> "SUBTITLE"
            MokCmsTextRole.DESCRIPTION -> "DESCRIPTION"
            MokCmsTextRole.BUTTON_LABEL -> "BUTTON_LABEL"
            MokCmsTextRole.MENU_LABEL -> "MENU_LABEL"
            MokCmsTextRole.NOTIFICATION_TEXT -> "BANNER_TEXT"
            MokCmsTextRole.PLACEHOLDER -> "FORM_PLACEHOLDER"
            MokCmsTextRole.TEXT -> "CARD_TEXT"
            null -> when {
                textKey.contains(".title") -> "TITLE"
                textKey.contains(".subtitle") -> "SUBTITLE"
                textKey.contains(".desc") || textKey.contains(".intro") -> "DESCRIPTION"
                textKey.contains(".btn") -> "BUTTON_LABEL"
                textKey.contains(".empty") -> "EMPTY_MESSAGE"
                textKey.contains(".badge") -> "BADGE"
                textKey.contains(".banner") -> "BANNER_TEXT"
                else -> "COMPONENT"
            }
        }
        return MokCmsElementScope(
            moduleId = mod,
            sectionId = sec,
            subsectionId = sub,
            screenId = scr,
            elementType = elType
        )
    }

    private data class Quad(val a: String, val b: String, val c: String, val d: String)
}

@Immutable
data class MokCmsEditableFieldSpec(
    val textKey: String,
    val role: MokCmsTextRole,
    val labelFa: String = role.titleFa,
    val defaultText: String,
    val multiline: Boolean = false
)

@Immutable
data class MokCmsEditableTarget(
    val componentId: String,
    val titleFa: String,
    val fields: List<MokCmsEditableFieldSpec>,
    val supportsVisibility: Boolean = true,
    val isProtected: Boolean = componentId in MokCmsConfig.PROTECTED_COMPONENT_IDS,
    val scope: MokCmsElementScope = MokCmsScopeResolver.resolve(
        componentId = componentId,
        textKey = fields.firstOrNull()?.textKey.orEmpty(),
        role = fields.firstOrNull()?.role
    )
)

@Immutable
data class MokCmsAdminEditorController(
    val canEditCms: Boolean = false,
    val inlineEditMode: Boolean = false,
    val pendingCount: Int = 0,
    val isSavingBatch: Boolean = false,
    val onToggleInlineEditMode: () -> Unit = {},
    val onOpenTextEditor: (MokCmsEditableTarget) -> Unit = {},
    val onToggleVisibility: (componentId: String, titleFa: String) -> Unit = { _, _ -> },
    val onSaveAllPending: () -> Unit = {},
    val onCancelPending: () -> Unit = {},
    val onOpenScreenInspector: () -> Unit = {},
    val onRollbackText: ((contentKey: String, onDone: (Result<Unit>) -> Unit) -> Unit)? = null
)

val LocalMokCmsConfig = compositionLocalOf { MokCmsConfig() }

val LocalMokCmsAdminEditor = compositionLocalOf { MokCmsAdminEditorController() }
