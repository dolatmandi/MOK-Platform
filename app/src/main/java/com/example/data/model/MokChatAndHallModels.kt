package com.example.data.model

import androidx.annotation.Keep

/**
 * Per-room moderation restriction (ban or mute) enforced by backend and UI.
 */
@Keep
data class ChatRoomBanRecord(
    val roomId: String = "",
    val userId: String = "",
    val userName: String = "",
    val banned: Boolean = false,
    val muted: Boolean = false,
    val reason: String = "",
    val updatedBy: String = "",
    val updatedAtMs: Long = 0L
)

/**
 * Real backend-tracked online user presence (with server heartbeat TTL).
 */
@Keep
data class OnlinePresenceUser(
    val userId: String = "",
    val displayName: String = "",
    val publicUsername: String = "",
    val avatarUrl: String = "",
    val role: String = "USER",
    val roomId: String = "",
    val lastSeenMs: Long = 0L
)

/**
 * Uploaded/recorded video entry for a Hall venue (independent of live streaming).
 */
@Keep
data class HallUploadedVideo(
    val id: String = "",
    val title: String = "",
    val videoUrl: String = "",
    val thumbnailUrl: String = "",
    val durationLabel: String = "",
    val uploadedBy: String = "",
    val uploadedAtMs: Long = 0L
)

/**
 * Hall media configuration separating Live Stream from Uploaded Videos.
 */
@Keep
data class HallMediaConfig(
    val venueId: String = "",
    val liveStreamUrl: String = "",
    val liveStreamTitle: String = "",
    val liveStreamActive: Boolean = false,
    val uploadedVideos: List<HallUploadedVideo> = emptyList(),
    val reactionCounts: Map<String, Int> = emptyMap()
)

/**
 * Interactive Hall audience reactions including Persian «جیغ، دست و هورا».
 */
enum class HallAudienceReactionType(
    val key: String,
    val titleFa: String,
    val badgeSymbol: String
) {
    CHEER_APPLAUSE("CHEER_APPLAUSE", "جیغ، دست و هورا", "👏🎉"),
    HEART("HEART", "قلب", "❤️"),
    LIKE("LIKE", "پسند", "👍"),
    ENCORE("ENCORE", "عالی / تکرار", "🔥");

    companion object {
        fun fromKey(raw: String): HallAudienceReactionType? =
            entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) }
    }
}

/**
 * Centralized moderation state synced with backend (mok_chat_moderation).
 */
@Keep
data class ChatModerationState(
    val disabledRoomIds: Set<String> = emptySet(),
    val bans: List<ChatRoomBanRecord> = emptyList(),
    val deletedMessageIds: Set<String> = emptySet(),
    val messageReactions: Map<String, Map<String, List<String>>> = emptyMap()
) {
    fun banFor(roomId: String, userId: String): ChatRoomBanRecord? =
        bans.firstOrNull { it.roomId == roomId && it.userId == userId }

    fun isRoomDisabled(roomId: String): Boolean = roomId in disabledRoomIds
}

enum class ChatThemeMode(val key: String, val labelFa: String, val subtitleFa: String) {
    LIGHT("LIGHT", "حالت روشن", "پس‌زمینه روشن با حباب‌های ملایم و خوانایی بالا"),
    DARK("DARK", "حالت تیره", "پس‌زمینه تیره با رنگ‌های آرام‌بخش و کنتراست شبانه"),
    AUTO("AUTO", "خودکار (هماهنگ با سیستم)", "تغییر خودکار بین روشن و تیره بر اساس تنظیمات دستگاه");

    companion object {
        fun fromRaw(raw: String): ChatThemeMode =
            entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) } ?: AUTO
    }
}

enum class ChatBackgroundCategory(val key: String, val labelFa: String) {
    DEFAULT("DEFAULT", "پیش‌فرض"),
    SIMPLE("SIMPLE", "ساده و ملایم"),
    PATTERN("PATTERN", "طرح‌دار"),
    DARK("DARK", "تیره"),
    LIGHT("LIGHT", "روشن"),
    AI_ART("AI_ART", "پیشنهادی هوش مصنوعی"),
    CUSTOM("CUSTOM", "گالری شخصی");

    companion object {
        fun fromRaw(raw: String): ChatBackgroundCategory =
            entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) } ?: DEFAULT
    }
}

enum class ChatPatternStyle {
    NONE,
    STARS_AND_NOTES,
    GEOMETRIC_WAVES,
    DIAMOND_LATTICE,
    SOFT_DOTS
}

@Keep
data class ChatBackgroundPreset(
    val id: String,
    val titleFa: String,
    val category: ChatBackgroundCategory,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val isDarkOptimized: Boolean = false,
    val patternStyle: ChatPatternStyle = ChatPatternStyle.NONE,
    val drawableName: String = "",
    val patternAlpha: Float = 0.14f
)

object ChatBackgroundPresets {
    val DEFAULT_ID = "default"
    val CUSTOM_GALLERY_ID = "custom_gallery"

    val ALL: List<ChatBackgroundPreset> = listOf(
        ChatBackgroundPreset(
            id = DEFAULT_ID,
            titleFa = "پیش‌فرض گفتگو",
            category = ChatBackgroundCategory.DEFAULT,
            primaryColorHex = 0xFFE8EEF5,
            secondaryColorHex = 0xFFD9E4EC,
            isDarkOptimized = false,
            patternStyle = ChatPatternStyle.STARS_AND_NOTES,
            patternAlpha = 0.08f
        ),
        ChatBackgroundPreset(
            id = "simple_sky_breeze",
            titleFa = "آبی ملایم",
            category = ChatBackgroundCategory.SIMPLE,
            primaryColorHex = 0xFFEAF2FA,
            secondaryColorHex = 0xFFD6E6F4,
            isDarkOptimized = false,
            patternStyle = ChatPatternStyle.NONE
        ),
        ChatBackgroundPreset(
            id = "simple_warm_sand",
            titleFa = "شن گرم",
            category = ChatBackgroundCategory.LIGHT,
            primaryColorHex = 0xFFFBF5EB,
            secondaryColorHex = 0xFFF2E5D0,
            isDarkOptimized = false,
            patternStyle = ChatPatternStyle.NONE
        ),
        ChatBackgroundPreset(
            id = "simple_mint_pastel",
            titleFa = "سبز نعنایی",
            category = ChatBackgroundCategory.LIGHT,
            primaryColorHex = 0xFFEBF7F2,
            secondaryColorHex = 0xFFD5EDE3,
            isDarkOptimized = false,
            patternStyle = ChatPatternStyle.SOFT_DOTS,
            patternAlpha = 0.10f
        ),
        ChatBackgroundPreset(
            id = "pattern_music_stars",
            titleFa = "نت و ستاره‌های موسیقی",
            category = ChatBackgroundCategory.PATTERN,
            primaryColorHex = 0xFFEDE7F6,
            secondaryColorHex = 0xFFDCD3EE,
            isDarkOptimized = false,
            patternStyle = ChatPatternStyle.STARS_AND_NOTES,
            patternAlpha = 0.16f
        ),
        ChatBackgroundPreset(
            id = "pattern_harmonic_waves",
            titleFa = "امواج هارمونیک",
            category = ChatBackgroundCategory.PATTERN,
            primaryColorHex = 0xFFE4F1F6,
            secondaryColorHex = 0xFFCDE3ED,
            isDarkOptimized = false,
            patternStyle = ChatPatternStyle.GEOMETRIC_WAVES,
            patternAlpha = 0.16f
        ),
        ChatBackgroundPreset(
            id = "pattern_persian_lattice",
            titleFa = "گره‌چینی ظریف",
            category = ChatBackgroundCategory.PATTERN,
            primaryColorHex = 0xFFF7EFE7,
            secondaryColorHex = 0xFFEBDDD0,
            isDarkOptimized = false,
            patternStyle = ChatPatternStyle.DIAMOND_LATTICE,
            patternAlpha = 0.14f
        ),
        ChatBackgroundPreset(
            id = "dark_midnight_obsidian",
            titleFa = "شب ابسیدین",
            category = ChatBackgroundCategory.DARK,
            primaryColorHex = 0xFF0E1621,
            secondaryColorHex = 0xFF17212B,
            isDarkOptimized = true,
            patternStyle = ChatPatternStyle.STARS_AND_NOTES,
            patternAlpha = 0.12f
        ),
        ChatBackgroundPreset(
            id = "dark_royal_velvet",
            titleFa = "مخمل سرمه‌ای",
            category = ChatBackgroundCategory.DARK,
            primaryColorHex = 0xFF101829,
            secondaryColorHex = 0xFF1B2740,
            isDarkOptimized = true,
            patternStyle = ChatPatternStyle.DIAMOND_LATTICE,
            patternAlpha = 0.12f
        ),
        ChatBackgroundPreset(
            id = "dark_graphite_charcoal",
            titleFa = "زغالی مینیمال",
            category = ChatBackgroundCategory.DARK,
            primaryColorHex = 0xFF121216,
            secondaryColorHex = 0xFF1D1E24,
            isDarkOptimized = true,
            patternStyle = ChatPatternStyle.NONE
        ),
        ChatBackgroundPreset(
            id = "ai_persian_cream",
            titleFa = "طلای ایرانی روشن",
            category = ChatBackgroundCategory.AI_ART,
            primaryColorHex = 0xFFF4ECDF,
            secondaryColorHex = 0xFFE7D8C2,
            isDarkOptimized = false,
            drawableName = "img_chat_bg_persian_cream_1797344183074"
        ),
        ChatBackgroundPreset(
            id = "ai_midnight_stars",
            titleFa = "آسمان شب و نت‌ها",
            category = ChatBackgroundCategory.AI_ART,
            primaryColorHex = 0xFF0B1424,
            secondaryColorHex = 0xFF152540,
            isDarkOptimized = true,
            drawableName = "img_chat_bg_midnight_stars_1797344181716"
        ),
        ChatBackgroundPreset(
            id = "ai_acoustic_warm",
            titleFa = "آکوستیک گرم",
            category = ChatBackgroundCategory.AI_ART,
            primaryColorHex = 0xFFF3ECE3,
            secondaryColorHex = 0xFFE5D7C7,
            isDarkOptimized = false,
            drawableName = "img_chat_bg_acoustic_warm_1797344181986"
        ),
        ChatBackgroundPreset(
            id = "ai_emerald_calm",
            titleFa = "زمرد آرام‌بخش",
            category = ChatBackgroundCategory.AI_ART,
            primaryColorHex = 0xFF0F2620,
            secondaryColorHex = 0xFF1B3B32,
            isDarkOptimized = true,
            drawableName = "img_chat_bg_emerald_calm_1797344183153"
        ),
        ChatBackgroundPreset(
            id = "ai_burgundy_velvet",
            titleFa = "زرشکی سلطنتی",
            category = ChatBackgroundCategory.AI_ART,
            primaryColorHex = 0xFF280D14,
            secondaryColorHex = 0xFF3E1621,
            isDarkOptimized = true,
            drawableName = "img_chat_bg_burgundy_velvet_1797344182020"
        )
    )

    fun findById(id: String): ChatBackgroundPreset =
        ALL.firstOrNull { it.id == id } ?: ALL.first()
}

@Keep
data class ChatAppearancePreferences(
    val themeMode: ChatThemeMode = ChatThemeMode.AUTO,
    val backgroundId: String = ChatBackgroundPresets.DEFAULT_ID,
    val customBackgroundUrl: String = "",
    val patternEnabled: Boolean = true,
    val dimAmount: Float = 0.15f,
    val updatedAt: String = ""
)

@Keep
data class ChatLinkPreview(
    val url: String = "",
    val domain: String = "",
    val title: String = "",
    val description: String = "",
    val imageUrl: String = ""
)

@Keep
data class ChatAttachmentItem(
    val url: String = "",
    val name: String = "",
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
    val localPreviewUri: String = ""
)

@Keep
data class ChatUploadConfig(
    val maxImageBytes: Long = 10L * 1024 * 1024,
    val maxAudioBytes: Long = 15L * 1024 * 1024,
    val maxVideoBytes: Long = 50L * 1024 * 1024,
    val maxFileBytes: Long = 15L * 1024 * 1024,
    val maxGeneralBytes: Long = 50L * 1024 * 1024,
    val allowedReactions: List<String> = listOf("👍", "❤️", "😂", "😮", "😢", "👏🎉", "🔥", "🙏")
)

enum class ChatUploadTaskStatus {
    UPLOADING,
    COMPLETED,
    FAILED,
    CANCELLED
}

@Keep
data class ChatPendingUploadTask(
    val id: String,
    val roomId: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val mediaType: String,
    val localUriString: String = "",
    val progress: Float = 0f,
    val status: ChatUploadTaskStatus = ChatUploadTaskStatus.UPLOADING,
    val uploadedUrl: String = "",
    val durationSec: Int = 0,
    val errorMessage: String = ""
)

enum class ChatConnectionStatus(val labelFa: String) {
    IDLE("آماده"),
    CONNECTING("در حال اتصال..."),
    CONNECTED("متصل"),
    RECONNECTING("در حال اتصال مجدد..."),
    DISCONNECTED("آفلاین")
}

@Keep
data class ChatTypingIndicator(
    val roomId: String,
    val displayName: String,
    val publicUsername: String = "",
    val updatedAtMs: Long = System.currentTimeMillis()
)

