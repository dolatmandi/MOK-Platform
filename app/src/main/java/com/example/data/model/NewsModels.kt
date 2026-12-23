package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class NewsCategory(val key: String, val titleFa: String) {
    ALL("ALL", "همه"),
    ORGANIZATIONS("ORGANIZATIONS", "تشکل‌ها"),
    PERFORMANCES("PERFORMANCES", "اجراها"),
    EVENTS("EVENTS", "رویدادها"),
    PROGRAMS("PROGRAMS", "برنامه‌ها"),
    EDUCATION("EDUCATION", "آموزش"),
    PHOTO_REPORT("PHOTO_REPORT", "گزارش تصویری"),
    VIDEO("VIDEO", "ویدئو");

    companion object {
        fun fromKey(raw: String): NewsCategory =
            entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) } ?: PROGRAMS
    }
}

@Keep
@IgnoreExtraProperties
data class NewsPost(
    @DocumentId val id: String = "",
    val title: String = "",
    val summary: String = "",
    val body: String = "",
    val category: String = NewsCategory.PROGRAMS.key,
    val publisherName: String = "روابط عمومی MOK",
    val publishedAtText: String = "",
    val mediaType: String = "TEXT", // TEXT, IMAGE, VIDEO, APARAT
    val imageUrl: String = "",
    val imageUrls: List<String> = emptyList(),
    val videoUrl: String = "",
    val downloadUrl: String = "",
    val externalLink: String = "",
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val published: Boolean = true,
    val pinned: Boolean = false,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    /**
     * Backward-compatible resolver: prefers ordered multi-image album,
     * falling back to legacy single imageUrl without losing existing posts.
     */
    fun resolvedImageUrls(): List<String> {
        val cleaned = imageUrls.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleaned.isNotEmpty()) return cleaned
        return if (imageUrl.isNotBlank()) listOf(imageUrl.trim()) else emptyList()
    }
}

@Keep
@IgnoreExtraProperties
data class NewsComment(
    @DocumentId val id: String = "",
    val newsId: String = "",
    val userId: String = "",
    val userName: String = "",
    val body: String = "",
    val createdAtText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

object NewsSeedData {
    val defaultNewsPosts: List<NewsPost> = listOf(
        NewsPost(
            id = "news_mok_official_launch",
            title = "راه‌اندازی بخش رسمی اخبار و اطلاع‌رسانی MOK",
            summary = "از این پس تمامی اخبار، گزارش‌های تصویری، فراخوان اجراها و اطلاعیه‌های تشکل‌های موسیقی کرمانشاه در این بخش منتشر می‌شود.",
            body = "در نسخه جدید پلتفرم MOK، علاوه بر دسترسی آزاد به تشکل‌ها، برنامه‌ها و ساختار دسته‌بندی تخصصی گروه‌نوازی، بخش اختصاصی «اخبار» برای اطلاع‌رسانی متمرکز فعالیت‌ها، اجراها و رویدادهای موسیقی کرمانشاه راه‌اندازی شده است. کاربران می‌توانند اخبار را بر اساس دسته‌بندی مرور کنند، دیدگاه ثبت نمایند، موارد مهم را ذخیره کنند یا با دیگران به اشتراک بگذارند.",
            category = NewsCategory.PROGRAMS.key,
            publisherName = "روابط عمومی MOK",
            publishedAtText = "اطلاعیه رسمی پلتفرم",
            mediaType = "TEXT",
            likesCount = 0,
            commentsCount = 0,
            published = true,
            pinned = true,
            sortOrder = 1L
        )
    )
}
