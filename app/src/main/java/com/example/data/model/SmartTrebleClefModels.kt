package com.example.data.model

import androidx.compose.runtime.Immutable
import org.json.JSONObject

/**
 * The 10 authorized destination targets connectable from the Smart Treble Clef (کلید سل هوشمند).
 * All internal keys are stable English identifiers; user-facing labels are strictly Persian.
 */
enum class TrebleClefDestination(
    val key: String,
    val titleFa: String,
    val subtitleFa: String
) {
    FREE_THINKING_CHAIRS(
        key = "FREE_THINKING_CHAIRS",
        titleFa = "کرسی آزاداندیشی",
        subtitleFa = "گفتگو و مناظره هنری و علمی"
    ),
    OUN_BA_MAN(
        key = "OUN_BA_MAN",
        titleFa = "نیازمندی‌های پویش اون با من",
        subtitleFa = "پویش اون با من و نیازمندی‌های فعال موسیقی"
    ),
    NO_WINNER_CONTEST(
        key = "NO_WINNER_CONTEST",
        titleFa = "مسابقه بی‌برنده",
        subtitleFa = "تبادل هنر موسیقی بدون قضاوت"
    ),
    MUSIC_NIGHTS(
        key = "MUSIC_NIGHTS",
        titleFa = "شب‌های موسیقی",
        subtitleFa = "اجراهای نیمه‌رسمی و بازخورد مخاطب"
    ),
    EVENTS(
        key = "EVENTS",
        titleFa = "رویداد",
        subtitleFa = "برنامه‌ها و رویدادهای موسیقی"
    ),
    PANJEREH(
        key = "PANJEREH",
        titleFa = "پنجره",
        subtitleFa = "رویداد پنجره و دریچه دو سویه نگاه"
    ),
    WORKSHOPS(
        key = "WORKSHOPS",
        titleFa = "کارگاه‌ها",
        subtitleFa = "کارگاه‌های آموزشی و تخصصی"
    ),
    BARG_RIZAN(
        key = "BARG_RIZAN",
        titleFa = "برگ‌ریزان",
        subtitleFa = "رویداد و آرشیو برگ‌ریزان"
    ),
    HALL(
        key = "HALL",
        titleFa = "تالار",
        subtitleFa = "تالارها و فضاهای اجرای موسیقی"
    );

    companion object {
        fun fromKey(raw: String?): TrebleClefDestination? {
            val clean = raw?.trim()?.uppercase().orEmpty()
            if (clean.isEmpty()) return null
            if (clean == "CAMPAIGN_NEEDS") return OUN_BA_MAN
            return entries.firstOrNull { it.key == clean }
        }
    }
}

@Immutable
data class SmartTrebleClefConfig(
    val enabled: Boolean = false,
    val targetKey: String = "",
    val announcementText: String = "",
    val updatedAtEpochMs: Long = 0L,
    val updatedBy: String = ""
) {
    fun resolvedDestination(): TrebleClefDestination? = TrebleClefDestination.fromKey(targetKey)

    fun sanitized(): SmartTrebleClefConfig = copy(
        targetKey = TrebleClefDestination.fromKey(targetKey)?.key.orEmpty(),
        announcementText = announcementText.trim().take(240),
        updatedAtEpochMs = updatedAtEpochMs.coerceAtLeast(0L),
        updatedBy = updatedBy.trim().take(120)
    )

    fun toJson(): JSONObject = JSONObject().apply {
        val clean = sanitized()
        put("enabled", clean.enabled)
        put("targetKey", clean.targetKey)
        put("announcementText", clean.announcementText)
        put("updatedAtEpochMs", clean.updatedAtEpochMs)
        if (clean.updatedBy.isNotBlank()) put("updatedBy", clean.updatedBy)
    }

    companion object {
        fun fromJson(obj: JSONObject?): SmartTrebleClefConfig? {
            if (obj == null) return null
            val enabled = when (val raw = obj.opt("enabled")) {
                is Boolean -> raw
                is Number -> raw.toInt() != 0
                is String -> raw.trim().equals("true", ignoreCase = true) || raw.trim() == "1"
                else -> false
            }
            val rawTarget = obj.optString("targetKey", "").trim()
            val resolvedTarget = TrebleClefDestination.fromKey(rawTarget)?.key.orEmpty()
            val note = obj.optString("announcementText", "").trim().take(240)
            val stamp = obj.optLong("updatedAtEpochMs", 0L).coerceAtLeast(0L)
            val actor = obj.optString("updatedBy", "").trim().take(120)
            return SmartTrebleClefConfig(
                enabled = enabled,
                targetKey = resolvedTarget,
                announcementText = note,
                updatedAtEpochMs = stamp,
                updatedBy = actor
            )
        }

        fun fromRawJson(raw: String?): SmartTrebleClefConfig? {
            val clean = raw?.trim().orEmpty()
            if (clean.isEmpty()) return null
            return runCatching { fromJson(JSONObject(clean)) }.getOrNull()
        }
    }
}
