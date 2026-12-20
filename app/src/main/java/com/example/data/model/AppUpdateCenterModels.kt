package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

const val DEFAULT_MOK_UPDATE_MAIN_MESSAGE =
    "داریم یه سری تغییرات خوب روی برنامه انجام می‌دیم. کمی صبوری کنین، خبرای خوبی در راهه."

enum class AppUpdateLifecycleState(val key: String, val labelFa: String) {
    IDLE("IDLE", "عادی (بدون آپدیت فعال)"),
    READY("READY", "آماده انتشار"),
    SCHEDULED("SCHEDULED", "زمان‌بندی‌شده"),
    ACTIVE("ACTIVE", "به‌روزرسانی فعال"),
    PAUSED("PAUSED", "متوقف‌شده موقت"),
    CANCELLED("CANCELLED", "لغوشده");

    companion object {
        fun fromRaw(raw: String?): AppUpdateLifecycleState = when (raw?.trim()?.uppercase()) {
            "READY" -> READY
            "SCHEDULED" -> SCHEDULED
            "ACTIVE" -> ACTIVE
            "PAUSED" -> PAUSED
            "CANCELLED" -> CANCELLED
            else -> IDLE
        }
    }
}

enum class AppUpdateScheduleMode(val key: String, val labelFa: String) {
    IMMEDIATE("IMMEDIATE", "انتشار فوری"),
    SCHEDULED("SCHEDULED", "انتشار زمان‌بندی‌شده");

    companion object {
        fun fromRaw(raw: String?): AppUpdateScheduleMode = when (raw?.trim()?.uppercase()) {
            "SCHEDULED" -> SCHEDULED
            else -> IMMEDIATE
        }
    }
}

enum class UpdateVideoSourceType(val key: String, val labelFa: String) {
    BUILTIN_PIANO("BUILTIN_PIANO", "ویدئوی پیانوی پیش‌فرض MOK"),
    BUILTIN_AUTUMN("BUILTIN_AUTUMN", "ویدئوی طبیعت پاییزی MOK"),
    BUILTIN_ATTACHED("BUILTIN_ATTACHED", "ویدئوی ارسالی سرور"),
    UPLOADED_URL("UPLOADED_URL", "ویدئوی بارگذاری‌شده سفارشی");

    companion object {
        fun fromRaw(raw: String?): UpdateVideoSourceType = when (raw?.trim()?.uppercase()) {
            "BUILTIN_AUTUMN" -> BUILTIN_AUTUMN
            "BUILTIN_ATTACHED" -> BUILTIN_ATTACHED
            "UPLOADED_URL" -> UPLOADED_URL
            else -> BUILTIN_PIANO
        }
    }
}

enum class UpdateDisplayMode(val key: String, val labelFa: String) {
    COVER("COVER", "پر کردن صفحه (Cover)"),
    CONTAIN("CONTAIN", "نمایش کامل کادر (Contain)");

    companion object {
        fun fromRaw(raw: String?): UpdateDisplayMode = when (raw?.trim()?.uppercase()) {
            "CONTAIN" -> CONTAIN
            else -> COVER
        }
    }
}

data class UpdateVideoSettings(
    val sourceType: String = UpdateVideoSourceType.BUILTIN_PIANO.key,
    val url: String = "",
    val posterUrl: String = "",
    val fileName: String = "bg_piano_mok.mp4",
    val sizeBytes: Long = 0L,
    val mimeType: String = "video/mp4",
    val displayModeMobile: String = UpdateDisplayMode.COVER.key,
    val displayModeDesktop: String = UpdateDisplayMode.COVER.key,
    val scrimOpacity: Float = 0.56f
) {
    val parsedSourceType: UpdateVideoSourceType get() = UpdateVideoSourceType.fromRaw(sourceType)
    val parsedMobileMode: UpdateDisplayMode get() = UpdateDisplayMode.fromRaw(displayModeMobile)
    val parsedDesktopMode: UpdateDisplayMode get() = UpdateDisplayMode.fromRaw(displayModeDesktop)

    fun toJson(): JSONObject = JSONObject().apply {
        put("sourceType", parsedSourceType.key)
        put("url", url.trim().take(600))
        put("posterUrl", posterUrl.trim().take(600))
        put("fileName", fileName.trim().take(140))
        put("sizeBytes", sizeBytes.coerceAtLeast(0L))
        put("mimeType", mimeType.trim().take(80))
        put("displayModeMobile", parsedMobileMode.key)
        put("displayModeDesktop", parsedDesktopMode.key)
        put("scrimOpacity", scrimOpacity.coerceIn(0f, 0.92f).toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject?): UpdateVideoSettings {
            if (obj == null) return UpdateVideoSettings()
            return UpdateVideoSettings(
                sourceType = UpdateVideoSourceType.fromRaw(obj.optString("sourceType", "BUILTIN_PIANO")).key,
                url = obj.optString("url", "").trim().take(600),
                posterUrl = obj.optString("posterUrl", "").trim().take(600),
                fileName = obj.optString("fileName", "").trim().take(140),
                sizeBytes = obj.optLong("sizeBytes", 0L).coerceAtLeast(0L),
                mimeType = obj.optString("mimeType", "").trim().take(80),
                displayModeMobile = UpdateDisplayMode.fromRaw(obj.optString("displayModeMobile", "COVER")).key,
                displayModeDesktop = UpdateDisplayMode.fromRaw(obj.optString("displayModeDesktop", "COVER")).key,
                scrimOpacity = obj.optDouble("scrimOpacity", 0.56).toFloat().coerceIn(0f, 0.92f)
            )
        }
    }
}

data class UpdateAudioSettings(
    val enabled: Boolean = true,
    val url: String = "",
    val fileName: String = "",
    val sizeBytes: Long = 0L,
    val mimeType: String = "",
    val defaultVolume: Float = 0.45f
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("enabled", enabled)
        put("url", url.trim().take(600))
        put("fileName", fileName.trim().take(140))
        put("sizeBytes", sizeBytes.coerceAtLeast(0L))
        put("mimeType", mimeType.trim().take(80))
        put("defaultVolume", defaultVolume.coerceIn(0f, 1f).toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject?): UpdateAudioSettings {
            if (obj == null) return UpdateAudioSettings()
            return UpdateAudioSettings(
                enabled = obj.optBoolean("enabled", true),
                url = obj.optString("url", "").trim().take(600),
                fileName = obj.optString("fileName", "").trim().take(140),
                sizeBytes = obj.optLong("sizeBytes", 0L).coerceAtLeast(0L),
                mimeType = obj.optString("mimeType", "").trim().take(80),
                defaultVolume = obj.optDouble("defaultVolume", 0.45).toFloat().coerceIn(0f, 1f)
            )
        }
    }
}

data class UpdateScreenCopy(
    val title: String = "MOK",
    val mainMessage: String = DEFAULT_MOK_UPDATE_MAIN_MESSAGE,
    val description: String = "پس از پایان دریافت، می‌توانید با اطمینان نسخه جدید را نصب و استفاده کنید.",
    val downloadingText: String = "در حال دریافت نسخه جدید...",
    val successText: String = "به‌روزرسانی با موفقیت انجام شد.",
    val errorText: String = "دریافت نسخه جدید با خطا مواجه شد. لطفاً اتصال اینترنت را بررسی کنید.",
    val primaryButtonText: String = "دریافت نسخه جدید",
    val retryButtonText: String = "تلاش مجدد",
    val laterButtonText: String = "بعداً"
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("title", title.trim().ifBlank { "MOK" }.take(80))
        put("mainMessage", mainMessage.trim().ifBlank { DEFAULT_MOK_UPDATE_MAIN_MESSAGE }.take(500))
        put("description", description.trim().take(800))
        put("downloadingText", downloadingText.trim().ifBlank { "در حال دریافت نسخه جدید..." }.take(180))
        put("successText", successText.trim().ifBlank { "به‌روزرسانی با موفقیت انجام شد." }.take(180))
        put("errorText", errorText.trim().ifBlank { "دریافت نسخه جدید با خطا مواجه شد." }.take(220))
        put("primaryButtonText", primaryButtonText.trim().ifBlank { "دریافت نسخه جدید" }.take(60))
        put("retryButtonText", retryButtonText.trim().ifBlank { "تلاش مجدد" }.take(60))
        put("laterButtonText", laterButtonText.trim().ifBlank { "بعداً" }.take(60))
    }

    companion object {
        fun fromJson(obj: JSONObject?): UpdateScreenCopy {
            if (obj == null) return UpdateScreenCopy()
            val def = UpdateScreenCopy()
            return UpdateScreenCopy(
                title = obj.optString("title", def.title).trim().ifBlank { def.title },
                mainMessage = obj.optString("mainMessage", def.mainMessage).trim().ifBlank { def.mainMessage },
                description = obj.optString("description", def.description).trim(),
                downloadingText = obj.optString("downloadingText", def.downloadingText).trim().ifBlank { def.downloadingText },
                successText = obj.optString("successText", def.successText).trim().ifBlank { def.successText },
                errorText = obj.optString("errorText", def.errorText).trim().ifBlank { def.errorText },
                primaryButtonText = obj.optString("primaryButtonText", def.primaryButtonText).trim().ifBlank { def.primaryButtonText },
                retryButtonText = obj.optString("retryButtonText", def.retryButtonText).trim().ifBlank { def.retryButtonText },
                laterButtonText = obj.optString("laterButtonText", def.laterButtonText).trim().ifBlank { def.laterButtonText }
            )
        }
    }
}

data class UpdateDraftConfig(
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val minSupportedVersionCode: Int = 0,
    val minSupportedVersionName: String = "",
    val updateMode: String = AppUpdateMode.OPTIONAL.key,
    val releaseDateText: String = "",
    val releaseNotes: String = "",
    val downloadUrl: String = "",
    val actionLabel: String = "دریافت نسخه جدید",
    val scheduleMode: String = AppUpdateScheduleMode.IMMEDIATE.key,
    val scheduledAtEpochMs: Long = 0L,
    val video: UpdateVideoSettings = UpdateVideoSettings(),
    val customVideos: List<UpdateBuiltInVideoPreset> = emptyList(),
    val audio: UpdateAudioSettings = UpdateAudioSettings(),
    val copy: UpdateScreenCopy = UpdateScreenCopy()
) {
    val parsedMode: AppUpdateMode get() = AppUpdateMode.fromRaw(updateMode)
    val parsedScheduleMode: AppUpdateScheduleMode get() = AppUpdateScheduleMode.fromRaw(scheduleMode)

    fun toJson(): JSONObject = JSONObject().apply {
        put("latestVersionCode", latestVersionCode.coerceAtLeast(0))
        put("latestVersionName", latestVersionName.trim().take(64))
        put("minSupportedVersionCode", minSupportedVersionCode.coerceAtLeast(0))
        put("minSupportedVersionName", minSupportedVersionName.trim().take(64))
        put("updateMode", parsedMode.key)
        put("releaseDateText", releaseDateText.trim().take(80))
        put("releaseNotes", releaseNotes.trim().take(2000))
        put("downloadUrl", downloadUrl.trim().take(500))
        put("actionLabel", actionLabel.trim().ifBlank { "دریافت نسخه جدید" }.take(60))
        put("scheduleMode", parsedScheduleMode.key)
        put("scheduledAtEpochMs", scheduledAtEpochMs.coerceAtLeast(0L))
        put("video", video.toJson())
        val customArr = JSONArray()
        customVideos.take(24).forEach { cv ->
            if (cv.url.isNotBlank()) {
                customArr.put(
                    JSONObject().apply {
                        put("sourceType", UpdateVideoSourceType.UPLOADED_URL.key)
                        put("label", cv.label.take(120))
                        put("description", cv.description.take(220))
                        put("url", cv.url.take(600))
                        put("sizeBytes", cv.sizeBytes.coerceAtLeast(0L))
                        put("mimeType", cv.mimeType.ifBlank { "video/mp4" }.take(80))
                        put("available", cv.available)
                    }
                )
            }
        }
        put("customVideos", customArr)
        put("audio", audio.toJson())
        put("copy", copy.toJson())
    }

    companion object {
        fun fromJson(obj: JSONObject?): UpdateDraftConfig {
            if (obj == null) return UpdateDraftConfig()
            val customArr = obj.optJSONArray("customVideos") ?: JSONArray()
            val parsedCustom = buildList {
                for (i in 0 until customArr.length()) {
                    UpdateBuiltInVideoPreset.fromJson(customArr.optJSONObject(i))?.let { add(it) }
                }
            }
            return UpdateDraftConfig(
                latestVersionCode = obj.optInt("latestVersionCode", 0).coerceAtLeast(0),
                latestVersionName = obj.optString("latestVersionName", "").trim(),
                minSupportedVersionCode = obj.optInt("minSupportedVersionCode", 0).coerceAtLeast(0),
                minSupportedVersionName = obj.optString("minSupportedVersionName", "").trim(),
                updateMode = AppUpdateMode.fromRaw(obj.optString("updateMode", "OPTIONAL")).key,
                releaseDateText = obj.optString("releaseDateText", "").trim(),
                releaseNotes = obj.optString("releaseNotes", "").trim(),
                downloadUrl = obj.optString("downloadUrl", "").trim(),
                actionLabel = obj.optString("actionLabel", "دریافت نسخه جدید").trim().ifBlank { "دریافت نسخه جدید" },
                scheduleMode = AppUpdateScheduleMode.fromRaw(obj.optString("scheduleMode", "IMMEDIATE")).key,
                scheduledAtEpochMs = obj.optLong("scheduledAtEpochMs", 0L).coerceAtLeast(0L),
                video = UpdateVideoSettings.fromJson(obj.optJSONObject("video")),
                customVideos = parsedCustom,
                audio = UpdateAudioSettings.fromJson(obj.optJSONObject("audio")),
                copy = UpdateScreenCopy.fromJson(obj.optJSONObject("copy"))
            )
        }

        fun fromPublished(published: AppUpdateConfig): UpdateDraftConfig = UpdateDraftConfig(
            latestVersionCode = published.latestVersionCode,
            latestVersionName = published.latestVersionName,
            minSupportedVersionCode = published.minSupportedVersionCode,
            minSupportedVersionName = published.minSupportedVersionName,
            updateMode = published.updateMode,
            releaseDateText = published.releaseDateText,
            releaseNotes = published.releaseNotes,
            downloadUrl = published.downloadUrl,
            actionLabel = published.actionLabel,
            scheduleMode = published.scheduleMode,
            scheduledAtEpochMs = published.scheduledAtEpochMs,
            video = published.video,
            audio = published.audio,
            copy = published.copy
        )
    }
}

data class UpdateBuiltInVideoPreset(
    val sourceType: String = "",
    val label: String = "",
    val description: String = "",
    val url: String = "",
    val sizeBytes: Long = 0L,
    val mimeType: String = "video/mp4",
    val available: Boolean = true
) {
    companion object {
        fun fromJson(obj: JSONObject?): UpdateBuiltInVideoPreset? {
            if (obj == null) return null
            val sourceType = obj.optString("sourceType", "").trim()
            if (sourceType.isBlank()) return null
            return UpdateBuiltInVideoPreset(
                sourceType = sourceType,
                label = obj.optString("label", sourceType).trim(),
                description = obj.optString("description", "").trim(),
                url = obj.optString("url", "").trim(),
                sizeBytes = obj.optLong("sizeBytes", 0L).coerceAtLeast(0L),
                mimeType = obj.optString("mimeType", "video/mp4").trim(),
                available = obj.optBoolean("available", true)
            )
        }
    }
}

data class UpdateVersionBreakdownEntry(
    val versionLabel: String,
    val count: Int
)

data class UpdateTelemetryErrorEntry(
    val versionName: String,
    val message: String,
    val recordedAtMs: Long
)

data class AppUpdateTelemetrySummary(
    val activeVersionKey: String = "",
    val notifiedCount: Int = 0,
    val downloadStartedCount: Int = 0,
    val downloadCompletedCount: Int = 0,
    val installSuccessCount: Int = 0,
    val errorCount: Int = 0,
    val totalRecordedDevices: Int = 0,
    val totalNotifiedAllVersions: Int = 0,
    val totalInstallSuccessAllVersions: Int = 0,
    val activeVersionBreakdown: List<UpdateVersionBreakdownEntry> = emptyList(),
    val recentErrors: List<UpdateTelemetryErrorEntry> = emptyList()
) {
    companion object {
        fun fromJson(obj: JSONObject?): AppUpdateTelemetrySummary {
            if (obj == null) return AppUpdateTelemetrySummary()
            val breakdownArr = obj.optJSONArray("activeVersionBreakdown") ?: JSONArray()
            val breakdown = buildList {
                for (i in 0 until breakdownArr.length()) {
                    val item = breakdownArr.optJSONObject(i) ?: continue
                    val label = item.optString("versionLabel", "").trim()
                    if (label.isNotBlank()) {
                        add(UpdateVersionBreakdownEntry(label, item.optInt("count", 0).coerceAtLeast(0)))
                    }
                }
            }
            val errorsArr = obj.optJSONArray("recentErrors") ?: JSONArray()
            val errors = buildList {
                for (i in 0 until errorsArr.length()) {
                    val item = errorsArr.optJSONObject(i) ?: continue
                    add(
                        UpdateTelemetryErrorEntry(
                            versionName = item.optString("versionName", item.optString("versionKey", "")).trim(),
                            message = item.optString("message", "").trim(),
                            recordedAtMs = item.optLong("recordedAtMs", 0L)
                        )
                    )
                }
            }
            return AppUpdateTelemetrySummary(
                activeVersionKey = obj.optString("activeVersionKey", "").trim(),
                notifiedCount = obj.optInt("notifiedCount", 0).coerceAtLeast(0),
                downloadStartedCount = obj.optInt("downloadStartedCount", 0).coerceAtLeast(0),
                downloadCompletedCount = obj.optInt("downloadCompletedCount", 0).coerceAtLeast(0),
                installSuccessCount = obj.optInt("installSuccessCount", 0).coerceAtLeast(0),
                errorCount = obj.optInt("errorCount", 0).coerceAtLeast(0),
                totalRecordedDevices = obj.optInt("totalRecordedDevices", 0).coerceAtLeast(0),
                totalNotifiedAllVersions = obj.optInt("totalNotifiedAllVersions", 0).coerceAtLeast(0),
                totalInstallSuccessAllVersions = obj.optInt("totalInstallSuccessAllVersions", 0).coerceAtLeast(0),
                activeVersionBreakdown = breakdown,
                recentErrors = errors
            )
        }
    }
}

data class AppUpdateAuditEntry(
    val id: String = "",
    val action: String = "",
    val actorUsername: String = "",
    val actorRole: String = "",
    val summary: String = "",
    val timestampMs: Long = 0L
) {
    companion object {
        fun fromJson(obj: JSONObject?): AppUpdateAuditEntry? {
            if (obj == null) return null
            return AppUpdateAuditEntry(
                id = obj.optString("id", "").trim(),
                action = obj.optString("action", "").trim(),
                actorUsername = obj.optString("actorUsername", "").trim(),
                actorRole = obj.optString("actorRole", "").trim(),
                summary = obj.optString("summary", "").trim(),
                timestampMs = obj.optLong("timestampMs", 0L)
            )
        }
    }
}

data class AppUpdateCenterState(
    val published: AppUpdateConfig = AppUpdateConfig(),
    val draft: UpdateDraftConfig = UpdateDraftConfig(),
    val lifecycleState: AppUpdateLifecycleState = AppUpdateLifecycleState.IDLE,
    val scheduleMode: AppUpdateScheduleMode = AppUpdateScheduleMode.IMMEDIATE,
    val scheduledAtEpochMs: Long = 0L,
    val builtInVideoPresets: List<UpdateBuiltInVideoPreset> = listOf(
        UpdateBuiltInVideoPreset(
            sourceType = UpdateVideoSourceType.BUILTIN_PIANO.key,
            label = "ویدئوی پیانوی پیش‌فرض MOK",
            description = "سبک و هماهنگ با فضای لوکس مینیمال موک",
            sizeBytes = 529L * 1024L
        ),
        UpdateBuiltInVideoPreset(
            sourceType = UpdateVideoSourceType.BUILTIN_AUTUMN.key,
            label = "ویدئوی طبیعت پاییزی MOK",
            description = "فضای آرام و سینمایی",
            sizeBytes = 2600L * 1024L
        )
    ),
    val customVideos: List<UpdateBuiltInVideoPreset> = emptyList(),
    val telemetry: AppUpdateTelemetrySummary = AppUpdateTelemetrySummary(),
    val auditLogs: List<AppUpdateAuditEntry> = emptyList(),
    val serverNowMs: Long = 0L,
    val isServerLoaded: Boolean = false
) {
    companion object {
        fun fromJson(obj: JSONObject): AppUpdateCenterState {
            val published = AppUpdateConfig.fromJson(obj.optJSONObject("published")) ?: AppUpdateConfig()
            val draft = obj.optJSONObject("draft")?.let { UpdateDraftConfig.fromJson(it) }
                ?: UpdateDraftConfig.fromPublished(published)
            val presetsArr = obj.optJSONArray("builtInVideoPresets") ?: JSONArray()
            val presets = buildList {
                for (i in 0 until presetsArr.length()) {
                    UpdateBuiltInVideoPreset.fromJson(presetsArr.optJSONObject(i))?.let { add(it) }
                }
            }
            val customArr = obj.optJSONArray("customVideos") ?: JSONArray()
            val customList = buildList {
                for (i in 0 until customArr.length()) {
                    UpdateBuiltInVideoPreset.fromJson(customArr.optJSONObject(i))?.let { add(it) }
                }
            }.ifEmpty { draft.customVideos }
            val auditArr = obj.optJSONArray("auditLogs") ?: JSONArray()
            val audits = buildList {
                for (i in 0 until auditArr.length()) {
                    AppUpdateAuditEntry.fromJson(auditArr.optJSONObject(i))?.let { add(it) }
                }
            }
            return AppUpdateCenterState(
                published = published,
                draft = draft.copy(customVideos = customList),
                lifecycleState = AppUpdateLifecycleState.fromRaw(obj.optString("lifecycleState", published.lifecycleState)),
                scheduleMode = AppUpdateScheduleMode.fromRaw(obj.optString("scheduleMode", published.scheduleMode)),
                scheduledAtEpochMs = obj.optLong("scheduledAtEpochMs", published.scheduledAtEpochMs).coerceAtLeast(0L),
                builtInVideoPresets = if (presets.isNotEmpty()) presets else AppUpdateCenterState().builtInVideoPresets,
                customVideos = customList,
                telemetry = AppUpdateTelemetrySummary.fromJson(obj.optJSONObject("telemetry")),
                auditLogs = audits,
                serverNowMs = obj.optLong("serverNowMs", 0L),
                isServerLoaded = true
            )
        }
    }
}
