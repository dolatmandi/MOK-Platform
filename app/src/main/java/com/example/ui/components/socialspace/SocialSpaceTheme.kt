package com.example.ui.components.socialspace

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.example.data.model.CommunityRole
import com.example.data.model.SocialSpaceActivityStatus
import com.example.ui.theme.CampaignBlue
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ForumShieldBlue
import com.example.ui.theme.ForumShieldBlueSoft
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SuccessGreen

@Immutable
data class SocialSpacePalette(
    val isDark: Boolean,
    val pageBackground: Color,
    val cardBackground: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val subtleSurface: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val activeBlue: Color,
    val activeBlueContainer: Color,
    val onActiveBlue: Color,
    val identityAccent: Color,
    val success: Color,
    val warning: Color,
    val danger: Color
)

@Composable
fun rememberSocialSpacePalette(
    accentColorHex: String = "",
    forceDark: Boolean? = null
): SocialSpacePalette {
    val isDark = forceDark ?: isSystemInDarkTheme()
    return remember(accentColorHex, isDark) {
        val parsedAccent = parseHexColorOrNull(accentColorHex)
        val activeBlue = if (isDark) Color(0xFF64B5F6) else ForumShieldBlue
        val identityAccent = parsedAccent ?: if (isDark) Color(0xFF42A5F5) else CampaignBlue
        if (isDark) {
            SocialSpacePalette(
                isDark = true,
                pageBackground = Color(0xFF0E1621),
                cardBackground = Color(0xFF17212B),
                cardElevated = Color(0xFF1E2C3A),
                cardBorder = Color(0xFF26384B),
                subtleSurface = Color(0xFF131D27),
                textPrimary = Color(0xFFF3F6FA),
                textSecondary = Color(0xFFB4C5D6),
                textMuted = Color(0xFF7F95AA),
                activeBlue = activeBlue,
                activeBlueContainer = Color(0xFF1B3A5C),
                onActiveBlue = Color(0xFF061524),
                identityAccent = identityAccent,
                success = Color(0xFF56C288),
                warning = Color(0xFFF2B84B),
                danger = Color(0xFFEF6C6C)
            )
        } else {
            SocialSpacePalette(
                isDark = false,
                pageBackground = Color(0xFFF2F5F9),
                cardBackground = Color(0xFFFFFFFF),
                cardElevated = Color(0xFFF8FAFD),
                cardBorder = Color(0xFFDCE4EE),
                subtleSurface = Color(0xFFEFF4FA),
                textPrimary = Color(0xFF102033),
                textSecondary = Color(0xFF43566E),
                textMuted = Color(0xFF6D7F95),
                activeBlue = activeBlue,
                activeBlueContainer = ForumShieldBlueSoft,
                onActiveBlue = Color(0xFFFFFFFF),
                identityAccent = identityAccent,
                success = SuccessGreen,
                warning = Color(0xFFB76E00),
                danger = ErrorRed
            )
        }
    }
}

private fun parseHexColorOrNull(hex: String): Color? {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6 && clean.length != 8) return null
    return runCatching {
        val value = clean.toLong(16)
        if (clean.length == 6) Color(0xFF000000 or value) else Color(value)
    }.getOrNull()
}

fun roleBadgeColors(role: CommunityRole, palette: SocialSpacePalette): Pair<Color, Color> {
    return when (role) {
        CommunityRole.MAIN_ADMIN -> if (palette.isDark) {
            Color(0xFF3A2D12) to GoldAccent
        } else {
            Color(0xFFFFF4D6) to DeepGold
        }
        CommunityRole.COMMUNITY_MANAGER -> palette.activeBlueContainer to palette.activeBlue
        CommunityRole.CHAT_MODERATOR -> if (palette.isDark) {
            Color(0xFF12353E) to Color(0xFF5CC8E0)
        } else {
            Color(0xFFE0F4F8) to Color(0xFF0B6E82)
        }
        CommunityRole.MEMBER, CommunityRole.NONE -> palette.subtleSurface to palette.textSecondary
    }
}

fun activityStatusColor(status: SocialSpaceActivityStatus, palette: SocialSpacePalette): Color {
    return when (status) {
        SocialSpaceActivityStatus.ACTIVE -> palette.success
        SocialSpaceActivityStatus.QUIET -> palette.warning
        SocialSpaceActivityStatus.ARCHIVED -> palette.textMuted
    }
}

fun formatPersianDigits(input: String): String {
    if (input.isEmpty()) return input
    val sb = StringBuilder(input.length)
    for (ch in input) {
        sb.append(
            when (ch) {
                in '0'..'9' -> ('۰'.code + (ch.code - '0'.code)).toChar()
                else -> ch
            }
        )
    }
    return sb.toString()
}

fun formatPersianNumber(value: Int): String = formatPersianDigits(value.toString())

fun formatFileSizeFa(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val raw = when {
        mb >= 1.0 -> String.format(java.util.Locale.US, "%.1f مگابایت", mb)
        kb >= 1.0 -> String.format(java.util.Locale.US, "%.0f کیلوبایت", kb)
        else -> "$bytes بایت"
    }
    return formatPersianDigits(raw)
}

fun formatShortTimestampFa(epochMs: Long, isoFallback: String = ""): String {
    if (epochMs > 0L) {
        val date = runCatching { com.example.util.JalaliCalendar.formatEpochJalaliDate(epochMs) }.getOrDefault("")
        val time = runCatching { com.example.util.JalaliCalendar.formatEpochJalaliTime(epochMs) }.getOrDefault("")
        val joined = listOf(date, time).filter { it.isNotBlank() }.joinToString(" • ")
        if (joined.isNotBlank()) return formatPersianDigits(joined)
    }
    val cleanIso = isoFallback.trim()
    if (cleanIso.length >= 10) {
        return formatPersianDigits(cleanIso.take(16).replace('T', ' '))
    }
    return ""
}
