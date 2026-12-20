package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

data class AppReleaseManifest(
    val releaseId: String = "",
    val versionCode: Int = 0,
    val versionName: String = "",
    val minSupportedVersionCode: Int = 0,
    val minSupportedVersionName: String = "",
    val updateMode: String = AppUpdateMode.OPTIONAL.key,
    val packageFormat: String = "APK",
    val fileName: String = "",
    val sizeBytes: Long = 0L,
    val sha256: String = "",
    val integrityVerified: Boolean = false,
    val releaseNotes: String = "",
    val status: String = "STAGED",
    val storageArea: String = "staging",
    val downloadUrl: String = "",
    val manifestUrl: String = "",
    val uploadedAtMs: Long = 0L,
    val uploadedBy: String = "",
    val publishedAtMs: Long = 0L,
    val publishedBy: String = ""
) {
    val shortSha256: String
        get() = if (sha256.length > 16) "${sha256.take(10)}…${sha256.takeLast(6)}" else sha256

    val sizeLabelFa: String
        get() {
            if (sizeBytes <= 0L) return "نامشخص"
            val kb = sizeBytes / 1024.0
            if (kb < 1024.0) return "${kb.toInt().coerceAtLeast(1)} کیلوبایت"
            return String.format(java.util.Locale.US, "%.1f مگابایت", kb / 1024.0)
        }

    val statusLabelFa: String
        get() = when (status.uppercase()) {
            "PUBLISHED" -> "منتشرشده (فعال)"
            "VERIFIED" -> "تأیید‌شده و آماده انتشار"
            "STAGED" -> "در انتظار بررسی"
            "ARCHIVED" -> "نسخه سالم قبلی"
            "CORRUPTED" -> "نامعتبر / آسیب‌دیده"
            else -> status
        }

    companion object {
        fun fromJson(obj: JSONObject?): AppReleaseManifest? {
            if (obj == null) return null
            val id = obj.optString("releaseId", "").trim()
            if (id.isBlank()) return null
            return AppReleaseManifest(
                releaseId = id,
                versionCode = obj.optInt("versionCode", 0).coerceAtLeast(0),
                versionName = obj.optString("versionName", "").trim(),
                minSupportedVersionCode = obj.optInt("minSupportedVersionCode", 0).coerceAtLeast(0),
                minSupportedVersionName = obj.optString("minSupportedVersionName", "").trim(),
                updateMode = AppUpdateMode.fromRaw(obj.optString("updateMode", "OPTIONAL")).key,
                packageFormat = obj.optString("packageFormat", "APK").trim().uppercase(),
                fileName = obj.optString("fileName", obj.optString("originalFileName", "")).trim(),
                sizeBytes = obj.optLong("sizeBytes", 0L).coerceAtLeast(0L),
                sha256 = obj.optString("sha256", "").trim().lowercase(),
                integrityVerified = obj.optBoolean("integrityVerified", false),
                releaseNotes = obj.optString("releaseNotes", "").trim(),
                status = obj.optString("status", "STAGED").trim().uppercase(),
                storageArea = obj.optString("storageArea", "staging").trim().lowercase(),
                downloadUrl = obj.optString("downloadUrl", obj.optString("downloadPath", "")).trim(),
                manifestUrl = obj.optString("manifestUrl", obj.optString("manifestPath", "")).trim(),
                uploadedAtMs = obj.optLong("uploadedAtMs", 0L),
                uploadedBy = obj.optString("uploadedBy", "").trim(),
                publishedAtMs = obj.optLong("publishedAtMs", 0L),
                publishedBy = obj.optString("publishedBy", "").trim()
            )
        }
    }
}

data class ReleaseFolderStatus(
    val name: String,
    val exists: Boolean
)

data class ReleaseBackupRecord(
    val backupId: String,
    val reason: String,
    val previousReleaseId: String,
    val createdAtMs: Long,
    val createdBy: String
) {
    companion object {
        fun fromJson(obj: JSONObject?): ReleaseBackupRecord? {
            if (obj == null) return null
            val id = obj.optString("backupId", "").trim()
            if (id.isBlank()) return null
            return ReleaseBackupRecord(
                backupId = id,
                reason = obj.optString("reason", "PRE_PROMOTE").trim(),
                previousReleaseId = obj.optString("previousReleaseId", "").trim(),
                createdAtMs = obj.optLong("createdAtMs", 0L),
                createdBy = obj.optString("createdBy", "").trim()
            )
        }
    }
}

data class ReleaseRepositorySnapshot(
    val folders: List<ReleaseFolderStatus> = emptyList(),
    val maxReleaseBytes: Long = 200L * 1024L * 1024L,
    val totalStoredBytes: Long = 0L,
    val activeRelease: AppReleaseManifest? = null,
    val stagedReleases: List<AppReleaseManifest> = emptyList(),
    val publishedReleases: List<AppReleaseManifest> = emptyList(),
    val backups: List<ReleaseBackupRecord> = emptyList(),
    val isLoaded: Boolean = false
) {
    companion object {
        fun fromJson(obj: JSONObject?): ReleaseRepositorySnapshot {
            if (obj == null) return ReleaseRepositorySnapshot()
            val foldersArr = obj.optJSONArray("folders") ?: JSONArray()
            val folders = buildList {
                for (i in 0 until foldersArr.length()) {
                    val f = foldersArr.optJSONObject(i) ?: continue
                    val n = f.optString("name", "").trim()
                    if (n.isNotBlank()) add(ReleaseFolderStatus(n, f.optBoolean("exists", false)))
                }
            }
            fun parseList(key: String): List<AppReleaseManifest> {
                val arr = obj.optJSONArray(key) ?: JSONArray()
                return buildList {
                    for (i in 0 until arr.length()) {
                        AppReleaseManifest.fromJson(arr.optJSONObject(i))?.let { add(it) }
                    }
                }
            }
            val bkpArr = obj.optJSONArray("backups") ?: JSONArray()
            val backups = buildList {
                for (i in 0 until bkpArr.length()) {
                    ReleaseBackupRecord.fromJson(bkpArr.optJSONObject(i))?.let { add(it) }
                }
            }
            return ReleaseRepositorySnapshot(
                folders = folders,
                maxReleaseBytes = obj.optLong("maxReleaseBytes", 200L * 1024L * 1024L),
                totalStoredBytes = obj.optLong("totalStoredBytes", 0L).coerceAtLeast(0L),
                activeRelease = AppReleaseManifest.fromJson(obj.optJSONObject("activeRelease")),
                stagedReleases = parseList("stagedReleases"),
                publishedReleases = parseList("publishedReleases"),
                backups = backups,
                isLoaded = true
            )
        }
    }
}

enum class ReleaseDownloadPhase {
    IDLE,
    DOWNLOADING,
    VERIFYING,
    VERIFIED_READY,
    FAILED
}

data class ReleaseDownloadProgressState(
    val phase: ReleaseDownloadPhase = ReleaseDownloadPhase.IDLE,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val verifiedSha256: String = "",
    val savedFileLabel: String = "",
    val errorMessage: String = ""
) {
    val progressFraction: Float
        get() = when {
            phase == ReleaseDownloadPhase.VERIFIED_READY -> 1f
            totalBytes > 0L -> (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }

    val progressPercent: Int
        get() = (progressFraction * 100f).toInt().coerceIn(0, 100)
}
