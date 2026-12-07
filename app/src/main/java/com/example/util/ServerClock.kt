package com.example.util

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicLong

/**
 * Maintains server-synchronized UTC epoch time using server offset so countdowns
 * do not rely solely on possibly skewed device clocks and keep ticking smoothly offline.
 */
object ServerClock {
    private const val MIN_VALID_EPOCH_MS = 1_577_836_800_000L // 2020-01-01T00:00:00Z
    private val offsetMs = AtomicLong(0L)
    private val lastSyncLocalMs = AtomicLong(0L)

    fun syncFromServerEpoch(
        serverEpochMs: Long,
        localReferenceMs: Long = System.currentTimeMillis()
    ) {
        if (serverEpochMs < MIN_VALID_EPOCH_MS) return
        offsetMs.set(serverEpochMs - localReferenceMs)
        lastSyncLocalMs.set(localReferenceMs)
    }

    fun syncFromHttpDateHeader(
        dateHeader: String?,
        localReferenceMs: Long = System.currentTimeMillis()
    ) {
        val clean = dateHeader?.trim().orEmpty()
        if (clean.isEmpty()) return
        val patterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "EEE, dd-MMM-yyyy HH:mm:ss zzz"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("GMT")
                }.parse(clean)?.time
            }.getOrNull()
            if (parsed != null && parsed >= MIN_VALID_EPOCH_MS) {
                syncFromServerEpoch(parsed, localReferenceMs)
                return
            }
        }
    }

    fun nowMs(localNowMs: Long = System.currentTimeMillis()): Long =
        (localNowMs + offsetMs.get()).coerceAtLeast(0L)

    fun currentOffsetMs(): Long = offsetMs.get()

    fun hasServerSync(): Boolean = lastSyncLocalMs.get() > 0L

    fun resetForTest() {
        offsetMs.set(0L)
        lastSyncLocalMs.set(0L)
    }
}
