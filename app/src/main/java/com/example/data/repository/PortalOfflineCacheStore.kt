package com.example.data.repository

import android.content.Context
import org.json.JSONObject
import java.io.File

data class CachedPortalBundle(
    val savedAtEpochMs: Long,
    val payload: JSONObject,
    val etag: String = ""
)

class PortalOfflineCacheStore private constructor(
    private val cacheFile: File
) {
    constructor(context: Context) : this(File(context.applicationContext.filesDir, CACHE_FILE_NAME))

    companion object {
        private const val CACHE_FILE_NAME = "mok_portal_sync_cache.json"
        private const val TEMP_FILE_NAME = "mok_portal_sync_cache.json.tmp"

        fun forDirectory(directory: File): PortalOfflineCacheStore =
            PortalOfflineCacheStore(File(directory, CACHE_FILE_NAME))
    }

    @Synchronized
    fun hasCachedSnapshot(): Boolean = readSnapshot() != null

    @Synchronized
    fun readSnapshot(): CachedPortalBundle? {
        if (!cacheFile.exists() || !cacheFile.isFile || cacheFile.length() == 0L) return null
        return runCatching {
            val raw = cacheFile.readText(Charsets.UTF_8)
            val root = JSONObject(raw)
            val savedAt = root.optLong("savedAtEpochMs", 0L)
            val payload = root.optJSONObject("payload") ?: return@runCatching null
            val etag = root.optString("etag", "").trim()
            if (savedAt <= 0L) return@runCatching null
            CachedPortalBundle(savedAtEpochMs = savedAt, payload = payload, etag = etag)
        }.onFailure {
            runCatching { cacheFile.delete() }
        }.getOrNull()
    }

    @Synchronized
    fun writeSnapshot(
        payload: JSONObject,
        savedAtEpochMs: Long = System.currentTimeMillis(),
        etag: String = ""
    ): Boolean {
        return runCatching {
            val parent = cacheFile.parentFile
            if (parent != null && !parent.exists()) {
                parent.mkdirs()
            }
            val wrapper = JSONObject().apply {
                put("savedAtEpochMs", savedAtEpochMs)
                put("payload", payload)
                if (etag.isNotBlank()) put("etag", etag)
            }
            val tempFile = File(parent ?: cacheFile.absoluteFile.parentFile, TEMP_FILE_NAME)
            tempFile.writeText(wrapper.toString(), Charsets.UTF_8)
            if (cacheFile.exists()) {
                cacheFile.delete()
            }
            if (!tempFile.renameTo(cacheFile)) {
                cacheFile.writeText(wrapper.toString(), Charsets.UTF_8)
                tempFile.delete()
            }
            true
        }.getOrDefault(false)
    }

    @Synchronized
    fun clear(): Boolean = runCatching {
        if (cacheFile.exists()) cacheFile.delete() else true
    }.getOrDefault(false)
}
