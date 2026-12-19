package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

enum class AppUpdateMode(val key: String, val labelFa: String) {
    OPTIONAL("OPTIONAL", "به‌روزرسانی اختیاری"),
    FORCED("FORCED", "به‌روزرسانی اجباری");

    companion object {
        fun fromRaw(raw: String?): AppUpdateMode = when (raw?.trim()?.uppercase()) {
            "FORCED" -> FORCED
            else -> OPTIONAL
        }
    }
}

enum class AppUpdateRequirementStatus {
    UP_TO_DATE,
    OPTIONAL_AVAILABLE,
    FORCED_REQUIRED
}

data class AppReleaseHistoryEntry(
    val versionCode: Int = 0,
    val versionName: String = "",
    val minSupportedVersionCode: Int = 0,
    val updateMode: String = AppUpdateMode.OPTIONAL.key,
    val releaseDateText: String = "",
    val releaseNotes: String = "",
    val downloadUrl: String = "",
    val publishedAtEpochMs: Long = 0L,
    val publishedBy: String = "",
    val isRollback: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("versionCode", versionCode.coerceAtLeast(0))
        put("versionName", versionName.trim().take(64))
        put("minSupportedVersionCode", minSupportedVersionCode.coerceAtLeast(0))
        put("updateMode", AppUpdateMode.fromRaw(updateMode).key)
        put("releaseDateText", releaseDateText.trim().take(80))
        put("releaseNotes", releaseNotes.trim().take(1000))
        put("downloadUrl", downloadUrl.trim().take(500))
        put("publishedAtEpochMs", publishedAtEpochMs)
        put("publishedBy", publishedBy.trim().take(120))
        put("isRollback", isRollback)
    }

    companion object {
        fun fromJson(obj: JSONObject?): AppReleaseHistoryEntry? {
            if (obj == null) return null
            return AppReleaseHistoryEntry(
                versionCode = obj.optInt("versionCode", 0).coerceAtLeast(0),
                versionName = obj.optString("versionName", "").trim().take(64),
                minSupportedVersionCode = obj.optInt("minSupportedVersionCode", 0).coerceAtLeast(0),
                updateMode = AppUpdateMode.fromRaw(obj.optString("updateMode", "OPTIONAL")).key,
                releaseDateText = obj.optString("releaseDateText", "").trim().take(80),
                releaseNotes = obj.optString("releaseNotes", "").trim().take(1000),
                downloadUrl = obj.optString("downloadUrl", "").trim().take(500),
                publishedAtEpochMs = obj.optLong("publishedAtEpochMs", 0L),
                publishedBy = obj.optString("publishedBy", "").trim().take(120),
                isRollback = obj.optBoolean("isRollback", false)
            )
        }
    }
}

data class AppUpdateConfig(
    val enabled: Boolean = false,
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val minSupportedVersionCode: Int = 0,
    val minSupportedVersionName: String = "",
    val updateMode: String = AppUpdateMode.OPTIONAL.key,
    val releaseDateText: String = "",
    val releaseNotes: String = "",
    val downloadUrl: String = "",
    val actionLabel: String = "دریافت نسخه جدید",
    val highestPublishedVersionCode: Int = 0,
    val updatedAtEpochMs: Long = 0L,
    val updatedBy: String = "",
    val releaseHistory: List<AppReleaseHistoryEntry> = emptyList(),
    val lifecycleState: String = AppUpdateLifecycleState.IDLE.key,
    val scheduleMode: String = AppUpdateScheduleMode.IMMEDIATE.key,
    val scheduledAtEpochMs: Long = 0L,
    val video: UpdateVideoSettings = UpdateVideoSettings(),
    val audio: UpdateAudioSettings = UpdateAudioSettings(),
    val copy: UpdateScreenCopy = UpdateScreenCopy(),
    val draftUpdatedAtEpochMs: Long = 0L,
    val draftUpdatedBy: String = "",
    val publishedAtEpochMs: Long = 0L,
    val publishedBy: String = "",
    val startedAtEpochMs: Long = 0L,
    val pausedAtEpochMs: Long = 0L,
    val cancelledAtEpochMs: Long = 0L
) {
    val parsedMode: AppUpdateMode
        get() = AppUpdateMode.fromRaw(updateMode)

    val parsedLifecycleState: AppUpdateLifecycleState
        get() = AppUpdateLifecycleState.fromRaw(lifecycleState)

    val parsedScheduleMode: AppUpdateScheduleMode
        get() = AppUpdateScheduleMode.fromRaw(scheduleMode)

    fun sanitized(): AppUpdateConfig = copy(
        latestVersionCode = latestVersionCode.coerceAtLeast(0),
        latestVersionName = latestVersionName.trim().take(64),
        minSupportedVersionCode = minSupportedVersionCode.coerceAtLeast(0),
        minSupportedVersionName = minSupportedVersionName.trim().take(64),
        updateMode = AppUpdateMode.fromRaw(updateMode).key,
        releaseDateText = releaseDateText.trim().take(80),
        releaseNotes = releaseNotes.trim().take(2000),
        downloadUrl = downloadUrl.trim().take(500),
        actionLabel = actionLabel.trim().ifBlank { "دریافت نسخه جدید" }.take(60),
        highestPublishedVersionCode = maxOf(highestPublishedVersionCode.coerceAtLeast(0), latestVersionCode.coerceAtLeast(0)),
        updatedBy = updatedBy.trim().take(120),
        releaseHistory = releaseHistory.take(30),
        lifecycleState = AppUpdateLifecycleState.fromRaw(lifecycleState).key,
        scheduleMode = AppUpdateScheduleMode.fromRaw(scheduleMode).key,
        scheduledAtEpochMs = scheduledAtEpochMs.coerceAtLeast(0L)
    )

    fun requiresRollbackApproval(previous: AppUpdateConfig): Boolean {
        val prevHighest = maxOf(previous.highestPublishedVersionCode, previous.latestVersionCode)
        val isDowngradeLatest = prevHighest > 0 && latestVersionCode > 0 && latestVersionCode < prevHighest
        val isDowngradeMin = previous.minSupportedVersionCode > 0 &&
            minSupportedVersionCode > 0 &&
            minSupportedVersionCode < previous.minSupportedVersionCode
        return isDowngradeLatest || isDowngradeMin
    }

    fun toJson(confirmRollback: Boolean = false): JSONObject = JSONObject().apply {
        val clean = sanitized()
        put("enabled", clean.enabled)
        put("latestVersionCode", clean.latestVersionCode)
        put("latestVersionName", clean.latestVersionName)
        put("minSupportedVersionCode", clean.minSupportedVersionCode)
        put("minSupportedVersionName", clean.minSupportedVersionName)
        put("updateMode", clean.updateMode)
        put("releaseDateText", clean.releaseDateText)
        put("releaseNotes", clean.releaseNotes)
        put("downloadUrl", clean.downloadUrl)
        put("actionLabel", clean.actionLabel)
        put("highestPublishedVersionCode", clean.highestPublishedVersionCode)
        put("updatedAtEpochMs", clean.updatedAtEpochMs)
        if (clean.updatedBy.isNotBlank()) put("updatedBy", clean.updatedBy)
        if (confirmRollback) put("confirmRollback", true)
        put("releaseHistory", JSONArray(clean.releaseHistory.map { it.toJson() }))
        put("lifecycleState", clean.lifecycleState)
        put("scheduleMode", clean.scheduleMode)
        put("scheduledAtEpochMs", clean.scheduledAtEpochMs)
        put("video", clean.video.toJson())
        put("audio", clean.audio.toJson())
        put("copy", clean.copy.toJson())
    }

    companion object {
        fun fromJson(obj: JSONObject?): AppUpdateConfig? {
            if (obj == null) return null
            val histArr = obj.optJSONArray("releaseHistory") ?: JSONArray()
            val history = buildList {
                for (i in 0 until histArr.length()) {
                    AppReleaseHistoryEntry.fromJson(histArr.optJSONObject(i))?.let { add(it) }
                }
            }
            return AppUpdateConfig(
                enabled = obj.optBoolean("enabled", false),
                latestVersionCode = obj.optInt("latestVersionCode", 0).coerceAtLeast(0),
                latestVersionName = obj.optString("latestVersionName", "").trim(),
                minSupportedVersionCode = obj.optInt("minSupportedVersionCode", 0).coerceAtLeast(0),
                minSupportedVersionName = obj.optString("minSupportedVersionName", "").trim(),
                updateMode = AppUpdateMode.fromRaw(obj.optString("updateMode", "OPTIONAL")).key,
                releaseDateText = obj.optString("releaseDateText", "").trim(),
                releaseNotes = obj.optString("releaseNotes", "").trim(),
                downloadUrl = obj.optString("downloadUrl", "").trim(),
                actionLabel = obj.optString("actionLabel", "دریافت نسخه جدید").trim().ifBlank { "دریافت نسخه جدید" },
                highestPublishedVersionCode = obj.optInt("highestPublishedVersionCode", 0).coerceAtLeast(0),
                updatedAtEpochMs = obj.optLong("updatedAtEpochMs", 0L),
                updatedBy = obj.optString("updatedBy", "").trim(),
                releaseHistory = history,
                lifecycleState = obj.optString("lifecycleState", if (obj.optBoolean("enabled", false)) "ACTIVE" else "IDLE"),
                scheduleMode = AppUpdateScheduleMode.fromRaw(obj.optString("scheduleMode", "IMMEDIATE")).key,
                scheduledAtEpochMs = obj.optLong("scheduledAtEpochMs", 0L).coerceAtLeast(0L),
                video = UpdateVideoSettings.fromJson(obj.optJSONObject("video")),
                audio = UpdateAudioSettings.fromJson(obj.optJSONObject("audio")),
                copy = UpdateScreenCopy.fromJson(obj.optJSONObject("copy")),
                draftUpdatedAtEpochMs = obj.optLong("draftUpdatedAtEpochMs", 0L),
                draftUpdatedBy = obj.optString("draftUpdatedBy", "").trim(),
                publishedAtEpochMs = obj.optLong("publishedAtEpochMs", 0L),
                publishedBy = obj.optString("publishedBy", "").trim(),
                startedAtEpochMs = obj.optLong("startedAtEpochMs", 0L),
                pausedAtEpochMs = obj.optLong("pausedAtEpochMs", 0L),
                cancelledAtEpochMs = obj.optLong("cancelledAtEpochMs", 0L)
            ).sanitized()
        }

        fun fromRawJson(raw: String?): AppUpdateConfig? {
            val clean = raw?.trim().orEmpty()
            if (clean.isBlank()) return null
            return runCatching { fromJson(JSONObject(clean)) }.getOrNull()
        }

        /**
         * Compares dotted numeric version strings (e.g. "1.1" vs "1.2.0").
         * Returns > 0 if left > right, < 0 if left < right, 0 if equal.
         */
        fun compareVersionNames(left: String, right: String): Int {
            val cleanL = left.trim().lowercase().removePrefix("v")
            val cleanR = right.trim().lowercase().removePrefix("v")
            if (cleanL.isBlank() && cleanR.isBlank()) return 0
            if (cleanL.isBlank()) return -1
            if (cleanR.isBlank()) return 1
            val partsL = cleanL.split('.', '-', '_').mapNotNull { seg ->
                Regex("\\d+").find(seg)?.value?.toIntOrNull()
            }
            val partsR = cleanR.split('.', '-', '_').mapNotNull { seg ->
                Regex("\\d+").find(seg)?.value?.toIntOrNull()
            }
            val maxLen = maxOf(partsL.size, partsR.size)
            for (i in 0 until maxLen) {
                val a = partsL.getOrElse(i) { 0 }
                val b = partsR.getOrElse(i) { 0 }
                if (a != b) return a.compareTo(b)
            }
            return 0
        }
    }
}

data class AppUpdateEvaluationResult(
    val status: AppUpdateRequirementStatus = AppUpdateRequirementStatus.UP_TO_DATE,
    val config: AppUpdateConfig = AppUpdateConfig(),
    val installedVersionCode: Int = 0,
    val installedVersionName: String = "",
    val isServerVerified: Boolean = false,
    val isOfflineSkipped: Boolean = false,
    val shouldShowOptionalPrompt: Boolean = false,
    val shouldForceBlock: Boolean = false
)

/**
 * Pure policy evaluation for app updates:
 * - Never blocks when offline / server could not be verified.
 * - Compares installed versionCode & versionName against server release config.
 * - Marks mandatory when below minSupportedVersionCode OR updateMode == FORCED.
 */
fun evaluateAppUpdate(
    config: AppUpdateConfig,
    installedVersionCode: Int,
    installedVersionName: String,
    isServerVerified: Boolean,
    isNetworkAvailable: Boolean,
    dismissedOptionalVersionCode: Int = 0,
    dismissedOptionalVersionName: String = ""
): AppUpdateEvaluationResult {
    val clean = config.sanitized()
    if (!isServerVerified) {
        return AppUpdateEvaluationResult(
            status = AppUpdateRequirementStatus.UP_TO_DATE,
            config = clean,
            installedVersionCode = installedVersionCode,
            installedVersionName = installedVersionName,
            isServerVerified = false,
            isOfflineSkipped = !isNetworkAvailable,
            shouldShowOptionalPrompt = false,
            shouldForceBlock = false
        )
    }
    val lifecycle = clean.parsedLifecycleState
    if (!clean.enabled ||
        lifecycle == AppUpdateLifecycleState.PAUSED ||
        lifecycle == AppUpdateLifecycleState.CANCELLED ||
        lifecycle == AppUpdateLifecycleState.SCHEDULED
    ) {
        return AppUpdateEvaluationResult(
            status = AppUpdateRequirementStatus.UP_TO_DATE,
            config = clean,
            installedVersionCode = installedVersionCode,
            installedVersionName = installedVersionName,
            isServerVerified = true,
            isOfflineSkipped = false,
            shouldShowOptionalPrompt = false,
            shouldForceBlock = false
        )
    }

    val belowMinCode = clean.minSupportedVersionCode > 0 && installedVersionCode < clean.minSupportedVersionCode
    val belowMinName = clean.minSupportedVersionCode <= 0 &&
        clean.minSupportedVersionName.isNotBlank() &&
        AppUpdateConfig.compareVersionNames(installedVersionName, clean.minSupportedVersionName) < 0
    val isBelowMinimum = belowMinCode || belowMinName

    val hasNewerCode = clean.latestVersionCode > installedVersionCode
    val hasNewerNameOnEqualOrZeroCode = (clean.latestVersionCode == installedVersionCode || clean.latestVersionCode <= 0) &&
        clean.latestVersionName.isNotBlank() &&
        AppUpdateConfig.compareVersionNames(clean.latestVersionName, installedVersionName) > 0
    val hasNewerRelease = isBelowMinimum || hasNewerCode || hasNewerNameOnEqualOrZeroCode

    if (!hasNewerRelease) {
        return AppUpdateEvaluationResult(
            status = AppUpdateRequirementStatus.UP_TO_DATE,
            config = clean,
            installedVersionCode = installedVersionCode,
            installedVersionName = installedVersionName,
            isServerVerified = true,
            isOfflineSkipped = false,
            shouldShowOptionalPrompt = false,
            shouldForceBlock = false
        )
    }

    val isMandatory = isBelowMinimum || clean.parsedMode == AppUpdateMode.FORCED
    if (isMandatory) {
        return AppUpdateEvaluationResult(
            status = AppUpdateRequirementStatus.FORCED_REQUIRED,
            config = clean,
            installedVersionCode = installedVersionCode,
            installedVersionName = installedVersionName,
            isServerVerified = true,
            isOfflineSkipped = false,
            shouldShowOptionalPrompt = false,
            shouldForceBlock = true
        )
    }

    val alreadyDismissed = when {
        clean.latestVersionCode > 0 -> dismissedOptionalVersionCode >= clean.latestVersionCode
        clean.latestVersionName.isNotBlank() ->
            dismissedOptionalVersionName.trim().equals(clean.latestVersionName.trim(), ignoreCase = true)
        else -> false
    }
    return AppUpdateEvaluationResult(
        status = AppUpdateRequirementStatus.OPTIONAL_AVAILABLE,
        config = clean,
        installedVersionCode = installedVersionCode,
        installedVersionName = installedVersionName,
        isServerVerified = true,
        isOfflineSkipped = false,
        shouldShowOptionalPrompt = !alreadyDismissed,
        shouldForceBlock = false
    )
}
