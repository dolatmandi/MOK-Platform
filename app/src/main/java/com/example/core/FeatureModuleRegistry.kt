package com.example.core

/**
 * Identifies every logical module in the MOK platform.
 *
 * Core modules ([isOptional] = false) provide foundational identity, navigation,
 * and theming and cannot be disabled independently.
 * Optional modules ([isOptional] = true) can be safely disabled or detached after
 * checking [FeatureModuleDescriptor.dependencies] and [FeatureModuleDescriptor.dependents].
 */
enum class MokFeatureId(
    val key: String,
    val titleFa: String,
    val isOptional: Boolean
) {
    CORE_SHELL("core_shell", "هسته برنامه و ناوبری", isOptional = false),
    AUTH_RBAC("auth_rbac", "احراز هویت و سطوح دسترسی", isOptional = false),
    ADMIN_PANEL("admin_panel", "پنل مدیریت", isOptional = false),
    SUPPORT_TICKETS("support_tickets", "تیکت‌های پشتیبانی", isOptional = true),
    SUPPORT_VOICE_MESSAGES("support_voice_messages", "پیام صوتی پشتیبانی", isOptional = true),
    CHAT_REALTIME("chat_realtime", "گفتگوی لحظه‌ای", isOptional = true),
    LIVE_AUDIO_ROOMS("live_audio_rooms", "اتاق‌های صوتی زنده", isOptional = true),
    LIVE_VIDEO_ROOMS("live_video_rooms", "اتاق‌های لایو تصویری و صوتی", isOptional = true),
    SOCIAL_SPACES("social_spaces", "فضاهای اجتماعی", isOptional = true),
    SOCIAL_EVENTS("social_events", "تقویم و رویدادها", isOptional = true),
    BARG_RIZAN_VIDEOS("barg_rizan_videos", "ویدئوهای برگ‌ریزان", isOptional = true),
    NOTIFICATIONS("notifications", "مرکز اعلان‌ها", isOptional = true),
    BTMO_NETWORK("btmo_network", "شبکه تشکل‌ها", isOptional = true),
    UNIFIED_MEMBERSHIP("unified_membership", "عضویت یکپارچه", isOptional = true),
    CHAIRS_RESERVATION("chairs_reservation", "رزرو صندلی و اجراها", isOptional = true),
    APP_UPDATES("app_updates", "مدیریت به‌روزرسانی برنامه", isOptional = true)
}

/**
 * Describes the dependency and integration surface of a platform module so any
 * optional capability can be audited, disabled, or removed without orphaned links.
 */
data class FeatureModuleDescriptor(
    val id: MokFeatureId,
    val dependencies: Set<MokFeatureId> = emptySet(),
    val apiPrefixes: List<String> = emptyList(),
    val permissions: List<String> = emptyList(),
    val routeKeys: List<String> = emptyList(),
    val enabledByDefault: Boolean = true
)

/**
 * Result of checking whether a module can be safely disabled or removed.
 */
data class SafeDisableReport(
    val target: MokFeatureId,
    val canDisableSafely: Boolean,
    val blockingDependents: List<MokFeatureId>,
    val reasonFa: String
)

/**
 * Centralized, dependency-aware registry for MOK platform modules.
 *
 * All modules default to enabled so existing runtime behavior is completely
 * preserved. Callers can query [isEnabled] or validate removal impact via
 * [evaluateSafeDisable] before hiding menus, routes, or API integrations.
 */
class FeatureModuleRegistry(
    initialOverrides: Map<MokFeatureId, Boolean> = emptyMap()
) {
    private val overrides = mutableMapOf<MokFeatureId, Boolean>()

    init {
        initialOverrides.forEach { (id, enabled) ->
            if (id.isOptional) {
                overrides[id] = enabled
            }
        }
    }

    val descriptors: Map<MokFeatureId, FeatureModuleDescriptor> = DEFAULT_DESCRIPTORS

    fun isEnabled(id: MokFeatureId): Boolean {
        val desc = descriptors[id] ?: return false
        if (!id.isOptional) return true
        val selfEnabled = overrides[id] ?: desc.enabledByDefault
        if (!selfEnabled) return false
        return desc.dependencies.all { dep -> isEnabled(dep) }
    }

    fun activeModules(): Set<MokFeatureId> =
        MokFeatureId.entries.filter { isEnabled(it) }.toSet()

    fun findEnabledDependents(target: MokFeatureId): List<MokFeatureId> {
        return descriptors.values
            .filter { target in it.dependencies && isEnabled(it.id) }
            .map { it.id }
    }

    fun evaluateSafeDisable(target: MokFeatureId): SafeDisableReport {
        if (!target.isOptional) {
            return SafeDisableReport(
                target = target,
                canDisableSafely = false,
                blockingDependents = emptyList(),
                reasonFa = "ماژول «${target.titleFa}» جزو هسته اصلی است و نباید غیرفعال یا حذف شود."
            )
        }
        val activeDependents = findEnabledDependents(target)
        return if (activeDependents.isEmpty()) {
            SafeDisableReport(
                target = target,
                canDisableSafely = true,
                blockingDependents = emptyList(),
                reasonFa = "ماژول «${target.titleFa}» وابسته فعال ندارد و بدون اختلال در سایر بخش‌ها قابل غیرفعال‌سازی است."
            )
        } else {
            val names = activeDependents.joinToString("، ") { it.titleFa }
            SafeDisableReport(
                target = target,
                canDisableSafely = false,
                blockingDependents = activeDependents,
                reasonFa = "ابتدا ماژول‌های وابسته را بررسی یا غیرفعال کنید: $names"
            )
        }
    }

    /**
     * Disables [target] only if it is optional and has no currently enabled dependents.
     */
    fun tryDisable(target: MokFeatureId): SafeDisableReport {
        val report = evaluateSafeDisable(target)
        if (report.canDisableSafely) {
            overrides[target] = false
        }
        return report
    }

    /**
     * Re-enables an optional module once all of its dependencies are enabled.
     */
    fun tryEnable(target: MokFeatureId): Boolean {
        val desc = descriptors[target] ?: return false
        if (!target.isOptional) return true
        val depsSatisfied = desc.dependencies.all { isEnabled(it) }
        if (!depsSatisfied) return false
        overrides[target] = true
        return true
    }

    /**
     * Checks whether any dependency cycle exists across registered descriptors.
     */
    fun hasCircularDependencies(): Boolean {
        val visiting = mutableSetOf<MokFeatureId>()
        val visited = mutableSetOf<MokFeatureId>()

        fun dfs(node: MokFeatureId): Boolean {
            if (node in visited) return false
            if (!visiting.add(node)) return true
            val deps = descriptors[node]?.dependencies.orEmpty()
            for (dep in deps) {
                if (dfs(dep)) return true
            }
            visiting.remove(node)
            visited.add(node)
            return false
        }

        return descriptors.keys.any { dfs(it) }
    }

    companion object {
        val DEFAULT_DESCRIPTORS: Map<MokFeatureId, FeatureModuleDescriptor> = listOf(
            FeatureModuleDescriptor(
                id = MokFeatureId.CORE_SHELL,
                routeKeys = listOf("home", "splash", "about")
            ),
            FeatureModuleDescriptor(
                id = MokFeatureId.AUTH_RBAC,
                dependencies = setOf(MokFeatureId.CORE_SHELL),
                apiPrefixes = listOf("/api/auth/", "/api/time")
            ),
            FeatureModuleDescriptor(
                id = MokFeatureId.ADMIN_PANEL,
                dependencies = setOf(MokFeatureId.AUTH_RBAC),
                apiPrefixes = listOf("/api/admin/"),
                routeKeys = listOf("admin_panel")
            ),
            FeatureModuleDescriptor(
                id = MokFeatureId.SUPPORT_TICKETS,
                dependencies = setOf(MokFeatureId.AUTH_RBAC),
                apiPrefixes = listOf("/api/portal/tickets", "/api/admin/tickets"),
                routeKeys = listOf("support_tickets")
            ),
            FeatureModuleDescriptor(
                id = MokFeatureId.SUPPORT_VOICE_MESSAGES,
                dependencies = setOf(MokFeatureId.SUPPORT_TICKETS),
                apiPrefixes = listOf("/api/portal/media/"),
                permissions = listOf("android.permission.RECORD_AUDIO")
            ),
            FeatureModuleDescriptor(
                id = MokFeatureId.CHAT_REALTIME,
                dependencies = setOf(MokFeatureId.AUTH_RBAC),
                apiPrefixes = listOf("/api/chat", "/ws/chat"),
                permissions = listOf("android.permission.RECORD_AUDIO")
            ),
            FeatureModuleDescriptor(
                id = MokFeatureId.LIVE_AUDIO_ROOMS,
                dependencies = setOf(MokFeatureId.AUTH_RBAC),
                apiPrefixes = listOf("/api/audio-rooms", "/ws/audio"),
                permissions = listOf("android.permission.RECORD_AUDIO")
            ),
            FeatureModuleDescriptor(
                id = MokFeatureId.LIVE_VIDEO_ROOMS,
                dependencies = setOf(MokFeatureId.AUTH_RBAC),
                apiPrefixes = listOf("/api/live-rooms", "/ws/live-rooms"),
                permissions = listOf("android.permission.RECORD_AUDIO", "android.permission.CAMERA"),
                routeKeys = listOf("live_video_rooms", "live_video_room")
            ),
            FeatureModuleDescriptor(
                id = MokFeatureId.SOCIAL_SPACES,
                dependencies = setOf(MokFeatureId.AUTH_RBAC),
                apiPrefixes = listOf("/api/social-spaces")
            ),
            FeatureModuleDescriptor(
                id = MokFeatureId.SOCIAL_EVENTS,
                dependencies = setOf(MokFeatureId.CORE_SHELL),
                apiPrefixes = listOf("/api/social-events")
            ),
            FeatureModuleDescriptor(
                id = MokFeatureId.BARG_RIZAN_VIDEOS,
                dependencies = setOf(MokFeatureId.CORE_SHELL),
                apiPrefixes = listOf("/api/barg-rizan/videos")
            ),
            FeatureModuleDescriptor(
                id = MokFeatureId.NOTIFICATIONS,
                dependencies = setOf(MokFeatureId.CORE_SHELL),
                apiPrefixes = listOf("/api/portal/notifications", "/api/admin/notifications"),
                permissions = listOf("android.permission.POST_NOTIFICATIONS"),
                routeKeys = listOf("notifications")
            ),
            FeatureModuleDescriptor(
                id = MokFeatureId.BTMO_NETWORK,
                dependencies = setOf(MokFeatureId.CORE_SHELL),
                apiPrefixes = listOf("/api/btmo-network")
            ),
            FeatureModuleDescriptor(
                id = MokFeatureId.UNIFIED_MEMBERSHIP,
                dependencies = setOf(MokFeatureId.AUTH_RBAC),
                apiPrefixes = listOf("/api/membership")
            ),
            FeatureModuleDescriptor(
                id = MokFeatureId.CHAIRS_RESERVATION,
                dependencies = setOf(MokFeatureId.AUTH_RBAC),
                apiPrefixes = listOf("/api/chairs", "/api/admin/chairs")
            ),
            FeatureModuleDescriptor(
                id = MokFeatureId.APP_UPDATES,
                dependencies = setOf(MokFeatureId.CORE_SHELL),
                apiPrefixes = listOf("/api/app-update", "/api/admin/app-update")
            )
        ).associateBy { it.id }

        @Volatile
        private var sharedInstance: FeatureModuleRegistry = FeatureModuleRegistry()

        fun default(): FeatureModuleRegistry = sharedInstance
    }
}
