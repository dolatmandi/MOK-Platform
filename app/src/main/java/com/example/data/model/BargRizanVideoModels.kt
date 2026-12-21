package com.example.data.model

/**
 * Sorting modes for the Barg-Rizan video archive and media gallery.
 * Defaults to [NEWEST] (newest published/uploaded timestamp first).
 */
enum class BargRizanVideoSort(
    val apiKey: String,
    val labelFa: String,
    val subtitleFa: String
) {
    NEWEST(
        apiKey = "newest",
        labelFa = "جدیدترین به قدیمی‌ترین",
        subtitleFa = "بر اساس زمان واقعی انتشار"
    ),
    OLDEST(
        apiKey = "oldest",
        labelFa = "قدیمی‌ترین به جدیدترین",
        subtitleFa = "از نخستین ویدیوی منتشرشده"
    ),
    MOST_VIEWED(
        apiKey = "most_viewed",
        labelFa = "پربازدیدترین",
        subtitleFa = "بر اساس بازدید واقعی کاربران"
    ),
    MOST_LIKED(
        apiKey = "most_liked",
        labelFa = "پُرلایک‌ترین",
        subtitleFa = "بیشترین لایک ثبت‌شده"
    ),
    MOST_COMMENTED(
        apiKey = "most_commented",
        labelFa = "پُرکامنت‌ترین",
        subtitleFa = "بیشترین نظرات ثبت‌شده"
    );

    companion object {
        fun fromApiKey(raw: String?): BargRizanVideoSort {
            val clean = raw.orEmpty().trim().lowercase()
            return entries.firstOrNull { it.apiKey == clean } ?: NEWEST
        }
    }
}

enum class BargRizanVideoSourceType(val apiKey: String) {
    ARCHIVE("ARCHIVE"),
    MEDIA("MEDIA")
}

data class BargRizanVideoStats(
    val videoId: String = "",
    val videoType: String = BargRizanVideoSourceType.MEDIA.apiKey,
    val viewCount: Long = 0L,
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val likedByMe: Boolean = false,
    val publishedAtMs: Long = 0L
)

data class BargRizanUnifiedVideo(
    val id: String = "",
    val videoKey: String = "",
    val videoType: String = BargRizanVideoSourceType.ARCHIVE.apiKey,
    val title: String = "",
    val description: String = "",
    val videoUrl: String = "",
    val embedUrl: String = "",
    val coverUrl: String = "",
    val duration: String = "",
    val instrumentTag: String = "",
    val genreTag: String = "",
    val mediaType: String = "VIDEO",
    val published: Boolean = true,
    val publishedAtMs: Long = 0L,
    val createdAtText: String = "",
    val sortOrder: Long = 0L,
    val viewCount: Long = 0L,
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val likedByMe: Boolean = false,
    val savesCount: Int = 0,
    val savedByMe: Boolean = false,
    val sharesCount: Int = 0,
    val shareUrl: String = ""
)

data class BargRizanVideoPageResult(
    val items: List<BargRizanUnifiedVideo> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val pageSize: Int = 20,
    val hasMore: Boolean = false,
    val sort: BargRizanVideoSort = BargRizanVideoSort.NEWEST
)

data class BargRizanViewRecordResult(
    val counted: Boolean = false,
    val reason: String = "",
    val videoKey: String = "",
    val videoType: String = "",
    val videoId: String = "",
    val viewCount: Long = 0L
)

data class BargRizanLikeToggleResult(
    val videoKey: String = "",
    val videoType: String = "",
    val videoId: String = "",
    val likedByMe: Boolean = false,
    val likesCount: Int = 0
)

data class BargRizanSaveToggleResult(
    val videoKey: String = "",
    val videoType: String = "",
    val videoId: String = "",
    val savedByMe: Boolean = false,
    val savesCount: Int = 0
)

data class BargRizanShareRecordResult(
    val videoKey: String = "",
    val videoType: String = "",
    val videoId: String = "",
    val sharesCount: Int = 0
)

data class BargRizanVideoCommentItem(
    val id: String = "",
    val videoKey: String = "",
    val videoType: String = "",
    val videoId: String = "",
    val parentCommentId: String = "",
    val userId: String = "",
    val userName: String = "",
    val body: String = "",
    val createdAtMs: Long = 0L,
    val createdAtIso: String = "",
    val canDelete: Boolean = false
)

data class BargRizanCommentsResult(
    val videoKey: String = "",
    val videoType: String = "",
    val videoId: String = "",
    val comments: List<BargRizanVideoCommentItem> = emptyList(),
    val commentsCount: Int = 0
)

object BargRizanVideoSorter {
    const val MIN_WATCH_MS: Long = 5_000L
    const val MIN_WATCH_PERCENT: Int = 30
    const val COMMENT_PROFILE_INCOMPLETE_MESSAGE: String =
        "برای ثبت دیدگاه، ابتدا اطلاعات پروفایل کاربری خود را تکمیل کنید."
    const val SHARE_BASE_URL: String = "https://mok.app/video"

    fun buildShareUrl(
        videoType: String,
        videoId: String,
        section: String = "barg-rizan",
        clubId: String = ""
    ): String {
        val safeType = videoType.trim().uppercase().ifBlank { "MEDIA" }
        val safeId = java.net.URLEncoder.encode(videoId.trim(), "UTF-8")
        val safeSection = java.net.URLEncoder.encode(section.trim().lowercase().ifBlank { "barg-rizan" }, "UTF-8")
        val base = "$SHARE_BASE_URL?section=$safeSection&type=$safeType&id=$safeId"
        return if (clubId.isNotBlank()) {
            "$base&clubId=${java.net.URLEncoder.encode(clubId.trim(), "UTF-8")}"
        } else {
            base
        }
    }

    fun isProfileCompleteForComment(session: PortalAuthSession): Boolean {
        if (!session.authenticated || session.isRevoked) return false
        if (session.isAdminSession && session.userId.isNotBlank()) return true
        if (session.userId.isBlank()) return false
        val first = session.firstName.trim()
        val last = session.lastName.trim()
        val displayParts = session.displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val hasName = (first.length >= 2 && last.length >= 2) ||
            (displayParts.size >= 2 && displayParts[0].length >= 2 && displayParts[1].length >= 2)
        val phoneDigits = session.phone.mapNotNull { ch ->
            when (ch) {
                in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
                in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
                in '0'..'9' -> ch
                else -> null
            }
        }.joinToString("")
        return hasName && phoneDigits.length in 10..15
    }

    fun matchesQuery(query: String, vararg fields: String): Boolean {
        val norm = query.trim().lowercase()
        if (norm.isEmpty()) return true
        val hay = fields.joinToString(" ").lowercase()
        return norm.split(Regex("\\s+")).filter { it.isNotBlank() }.all { hay.contains(it) }
    }

    /**
     * Resolves an authoritative timestamp from explicit publish/create milliseconds,
     * Firestore Timestamp, or an epoch millis suffix inside the video ID.
     */
    fun extractEpochFromId(id: String): Long {
        val match = Regex("(\\d{13})").find(id) ?: return 0L
        val n = match.groupValues[1].toLongOrNull() ?: return 0L
        return if (n in 1_577_836_800_000L..4_102_444_800_000L) n else 0L
    }

    fun parseIsoEpochMs(raw: String?): Long {
        val clean = raw.orEmpty().trim()
        if (clean.isEmpty()) return 0L
        clean.toLongOrNull()?.let { num ->
            return if (clean.length <= 10) num * 1000L else num
        }
        val patterns = arrayOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                val fmt = java.text.SimpleDateFormat(pattern, java.util.Locale.US)
                fmt.timeZone = java.util.TimeZone.getTimeZone("UTC")
                fmt.parse(clean)?.time ?: 0L
            }.getOrDefault(0L)
            if (parsed > 0L) return parsed
        }
        return 0L
    }

    fun resolveArchiveTimestamp(video: BargRizanArchiveVideo): Long =
        when {
            video.publishedAtMs > 0L -> video.publishedAtMs
            else -> extractEpochFromId(video.id)
        }

    fun resolveMediaTimestamp(media: MediaItem): Long =
        when {
            media.publishedAtMs > 0L -> media.publishedAtMs
            media.createdAt != null -> media.createdAt.toDate().time
            else -> {
                val fromId = extractEpochFromId(media.id)
                if (fromId > 0L) fromId else media.updatedAt?.toDate()?.time ?: 0L
            }
        }

    private fun tieBreakDesc(aTs: Long, aId: String, bTs: Long, bId: String): Int {
        val tsCmp = bTs.compareTo(aTs)
        if (tsCmp != 0) return tsCmp
        return bId.compareTo(aId)
    }

    fun sortArchiveVideos(
        videos: List<BargRizanArchiveVideo>,
        sort: BargRizanVideoSort
    ): List<BargRizanArchiveVideo> = videos.sortedWith { a, b ->
        val aTs = resolveArchiveTimestamp(a)
        val bTs = resolveArchiveTimestamp(b)
        when (sort) {
            BargRizanVideoSort.NEWEST -> tieBreakDesc(aTs, a.id, bTs, b.id)
            BargRizanVideoSort.OLDEST -> {
                val tsCmp = aTs.compareTo(bTs)
                if (tsCmp != 0) tsCmp else a.id.compareTo(b.id)
            }
            BargRizanVideoSort.MOST_VIEWED -> {
                val cmp = b.viewCount.compareTo(a.viewCount)
                if (cmp != 0) cmp else tieBreakDesc(aTs, a.id, bTs, b.id)
            }
            BargRizanVideoSort.MOST_LIKED -> {
                val cmp = b.likesCount.compareTo(a.likesCount)
                if (cmp != 0) cmp else tieBreakDesc(aTs, a.id, bTs, b.id)
            }
            BargRizanVideoSort.MOST_COMMENTED -> {
                val cmp = b.commentsCount.compareTo(a.commentsCount)
                if (cmp != 0) cmp else tieBreakDesc(aTs, a.id, bTs, b.id)
            }
        }
    }

    fun sortMediaItems(
        items: List<MediaItem>,
        sort: BargRizanVideoSort
    ): List<MediaItem> = items.sortedWith { a, b ->
        val aTs = resolveMediaTimestamp(a)
        val bTs = resolveMediaTimestamp(b)
        when (sort) {
            BargRizanVideoSort.NEWEST -> tieBreakDesc(aTs, a.id, bTs, b.id)
            BargRizanVideoSort.OLDEST -> {
                val tsCmp = aTs.compareTo(bTs)
                if (tsCmp != 0) tsCmp else a.id.compareTo(b.id)
            }
            BargRizanVideoSort.MOST_VIEWED -> {
                val cmp = b.viewCount.compareTo(a.viewCount)
                if (cmp != 0) cmp else tieBreakDesc(aTs, a.id, bTs, b.id)
            }
            BargRizanVideoSort.MOST_LIKED -> {
                val cmp = b.likesCount.compareTo(a.likesCount)
                if (cmp != 0) cmp else tieBreakDesc(aTs, a.id, bTs, b.id)
            }
            BargRizanVideoSort.MOST_COMMENTED -> {
                val cmp = b.commentsCount.compareTo(a.commentsCount)
                if (cmp != 0) cmp else tieBreakDesc(aTs, a.id, bTs, b.id)
            }
        }
    }
}
