package com.example.ui.components.chat

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.example.data.model.ChatThemeMode
import com.example.ui.theme.LocalMokCardThemeConfig
import com.example.ui.theme.MokThemeSections
import com.example.ui.theme.resolveMokCardColors

@Immutable
data class ChatPalette(
    val isDark: Boolean,
    val headerBackground: Color,
    val headerContent: Color,
    val headerSubtext: Color,
    val headerBorder: Color,
    val incomingBubble: Color,
    val incomingBubbleBorder: Color,
    val incomingText: Color,
    val incomingSubtext: Color,
    val outgoingBubble: Color,
    val outgoingBubbleBorder: Color,
    val outgoingText: Color,
    val outgoingSubtext: Color,
    val replyBarBgIncoming: Color,
    val replyBarBgOutgoing: Color,
    val replyAccent: Color,
    val accent: Color,
    val onAccent: Color,
    val checkSent: Color,
    val checkRead: Color,
    val errorTint: Color,
    val composerBackground: Color,
    val composerFieldBg: Color,
    val composerBorder: Color,
    val composerText: Color,
    val composerHint: Color,
    val dateChipBg: Color,
    val dateChipText: Color,
    val reactionPillBg: Color,
    val reactionPillSelectedBg: Color,
    val reactionPillBorder: Color,
    val selectionOverlay: Color,
    val surfaceCard: Color,
    val surfaceBorder: Color
)

private val LightChatPalette = ChatPalette(
    isDark = false,
    headerBackground = Color(0xFFFFFFFF),
    headerContent = Color(0xFF161C24),
    headerSubtext = Color(0xFF5A6878),
    headerBorder = Color(0xFFE0E6ED),
    incomingBubble = Color(0xFF2D333B),
    incomingBubbleBorder = Color(0xFF404854),
    incomingText = Color(0xFFF3F6FA),
    incomingSubtext = Color(0xFFADB8C6),
    outgoingBubble = Color(0xFFD8ECFF),
    outgoingBubbleBorder = Color(0xFFB3D6FB),
    outgoingText = Color(0xFF0E2238),
    outgoingSubtext = Color(0xFF3E6894),
    replyBarBgIncoming = Color(0xFF3A424D),
    replyBarBgOutgoing = Color(0xFFC4E1FE),
    replyAccent = Color(0xFF2B7DE9),
    accent = Color(0xFF2B7DE9),
    onAccent = Color(0xFFFFFFFF),
    checkSent = Color(0xFF47729E),
    checkRead = Color(0xFF1976D2),
    errorTint = Color(0xFFD32F2F),
    composerBackground = Color(0xFFFFFFFF),
    composerFieldBg = Color(0xFFF4F6F9),
    composerBorder = Color(0xFFDDE3EB),
    composerText = Color(0xFF161C24),
    composerHint = Color(0xFF7B8794),
    dateChipBg = Color(0xB8212E3B),
    dateChipText = Color(0xFFFFFFFF),
    reactionPillBg = Color(0xFFF0F4F8),
    reactionPillSelectedBg = Color(0xFFD8EAFE),
    reactionPillBorder = Color(0xFFD0DCE8),
    selectionOverlay = Color(0x282B7DE9),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceBorder = Color(0xFFE2E8F0)
)

private val DarkChatPalette = ChatPalette(
    isDark = true,
    headerBackground = Color(0xFF17212B),
    headerContent = Color(0xFFF3F6FA),
    headerSubtext = Color(0xFF8FA3B7),
    headerBorder = Color(0xFF243342),
    incomingBubble = Color(0xFF252A32),
    incomingBubbleBorder = Color(0xFF363D49),
    incomingText = Color(0xFFF1F5F9),
    incomingSubtext = Color(0xFF9AA7B8),
    outgoingBubble = Color(0xFF2B5278),
    outgoingBubbleBorder = Color(0xFF3E6F9E),
    outgoingText = Color(0xFFFFFFFF),
    outgoingSubtext = Color(0xFFAAD0F5),
    replyBarBgIncoming = Color(0xFF313844),
    replyBarBgOutgoing = Color(0xFF35638F),
    replyAccent = Color(0xFF64B5F6),
    accent = Color(0xFF64B5F6),
    onAccent = Color(0xFF0A141F),
    checkSent = Color(0xFFAAD0F5),
    checkRead = Color(0xFF7AD9A3),
    errorTint = Color(0xFFEF6C6C),
    composerBackground = Color(0xFF17212B),
    composerFieldBg = Color(0xFF0E1621),
    composerBorder = Color(0xFF263647),
    composerText = Color(0xFFF3F6FA),
    composerHint = Color(0xFF7E92A6),
    dateChipBg = Color(0xCC121B24),
    dateChipText = Color(0xFFE5EDF5),
    reactionPillBg = Color(0xFF223344),
    reactionPillSelectedBg = Color(0xFF2C5B85),
    reactionPillBorder = Color(0xFF344C63),
    selectionOverlay = Color(0x3664B5F6),
    surfaceCard = Color(0xFF1A2634),
    surfaceBorder = Color(0xFF2C3E50)
)

private val SenderColorsLight = listOf(
    Color(0xFFC62828),
    Color(0xFF1565C0),
    Color(0xFF2E7D32),
    Color(0xFF6A1B9A),
    Color(0xFFD84315),
    Color(0xFF00695C),
    Color(0xFFAD1457),
    Color(0xFF8D5B00)
)

private val SenderColorsDark = listOf(
    Color(0xFFFF8A80),
    Color(0xFF82B1FF),
    Color(0xFF80E27E),
    Color(0xFFEA80FC),
    Color(0xFFFFAB91),
    Color(0xFF64FFDA),
    Color(0xFFFF80AB),
    Color(0xFFFFD54F)
)

@Composable
fun rememberChatPalette(themeMode: ChatThemeMode): ChatPalette {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ChatThemeMode.LIGHT -> false
        ChatThemeMode.DARK -> true
        ChatThemeMode.AUTO -> systemDark
    }
    val themeConfig = LocalMokCardThemeConfig.current
    return remember(useDark, themeConfig) {
        val base = if (useDark) DarkChatPalette else LightChatPalette
        val header = resolveMokCardColors(
            config = themeConfig,
            sectionId = MokThemeSections.ORGANIZATIONS,
            cardId = "chat_header",
            defaultContainerColor = base.headerBackground,
            defaultTextColor = base.headerContent,
            defaultTitleColor = base.headerContent,
            defaultSubtitleColor = base.headerSubtext,
            defaultBorderColor = base.headerBorder,
            defaultIconColor = base.accent
        )
        val incoming = resolveMokCardColors(
            config = themeConfig,
            sectionId = MokThemeSections.ORGANIZATIONS,
            cardId = "chat_incoming_bubble",
            defaultContainerColor = base.incomingBubble,
            defaultTextColor = base.incomingText,
            defaultSubtitleColor = base.incomingSubtext,
            defaultBorderColor = base.incomingBubbleBorder
        )
        val outgoing = resolveMokCardColors(
            config = themeConfig,
            sectionId = MokThemeSections.ORGANIZATIONS,
            cardId = "chat_outgoing_bubble",
            defaultContainerColor = base.outgoingBubble,
            defaultTextColor = base.outgoingText,
            defaultSubtitleColor = base.outgoingSubtext,
            defaultBorderColor = base.outgoingBubbleBorder
        )
        val composer = resolveMokCardColors(
            config = themeConfig,
            sectionId = MokThemeSections.ORGANIZATIONS,
            cardId = "chat_composer",
            defaultContainerColor = base.composerBackground,
            defaultBackgroundColor = base.composerFieldBg,
            defaultTextColor = base.composerText,
            defaultSubtitleColor = base.composerHint,
            defaultBorderColor = base.composerBorder,
            defaultIconColor = base.accent,
            defaultButtonColor = base.accent,
            defaultButtonContentColor = base.onAccent
        )
        base.copy(
            headerBackground = if (header.hasSurfaceOverride || header.hasBackgroundOverride) header.containerColor else base.headerBackground,
            headerContent = if (header.hasTitleOverride || header.hasTextOverride || header.hasSurfaceOverride) header.titleColor else base.headerContent,
            headerSubtext = if (header.hasSubtitleOverride || header.hasSurfaceOverride) header.subtitleColor else base.headerSubtext,
            headerBorder = if (header.hasBorderOverride) header.borderColor else base.headerBorder,
            incomingBubble = if (incoming.hasSurfaceOverride || incoming.hasBackgroundOverride) incoming.containerColor else base.incomingBubble,
            incomingBubbleBorder = if (incoming.hasBorderOverride) incoming.borderColor else base.incomingBubbleBorder,
            incomingText = if (incoming.hasTextOverride || incoming.hasSurfaceOverride) incoming.primaryTextColor else base.incomingText,
            incomingSubtext = if (incoming.hasSubtitleOverride || incoming.hasSurfaceOverride) incoming.subtitleColor else base.incomingSubtext,
            outgoingBubble = if (outgoing.hasSurfaceOverride || outgoing.hasBackgroundOverride) outgoing.containerColor else base.outgoingBubble,
            outgoingBubbleBorder = if (outgoing.hasBorderOverride) outgoing.borderColor else base.outgoingBubbleBorder,
            outgoingText = if (outgoing.hasTextOverride || outgoing.hasSurfaceOverride) outgoing.primaryTextColor else base.outgoingText,
            outgoingSubtext = if (outgoing.hasSubtitleOverride || outgoing.hasSurfaceOverride) outgoing.subtitleColor else base.outgoingSubtext,
            composerBackground = if (composer.hasSurfaceOverride) composer.containerColor else base.composerBackground,
            composerFieldBg = if (composer.hasBackgroundOverride) composer.backgroundColor else base.composerFieldBg,
            composerBorder = if (composer.hasBorderOverride) composer.borderColor else base.composerBorder,
            composerText = if (composer.hasTextOverride || composer.hasSurfaceOverride) composer.primaryTextColor else base.composerText,
            composerHint = if (composer.hasSubtitleOverride || composer.hasSurfaceOverride) composer.subtitleColor else base.composerHint,
            accent = if (composer.hasButtonOverride) composer.buttonColor else if (header.hasIconOverride) header.iconTintColor else base.accent,
            onAccent = if (composer.hasButtonOverride) composer.buttonContentColor else base.onAccent
        )
    }
}

fun senderColorFor(key: String, isDark: Boolean): Color {
    val normalized = key.trim().lowercase().ifBlank { "mok_member" }
    val hash = normalized.fold(0) { acc, c -> (acc * 31) + c.code }
    val palette = if (isDark) SenderColorsDark else SenderColorsLight
    val idx = ((hash % palette.size) + palette.size) % palette.size
    return palette[idx]
}
