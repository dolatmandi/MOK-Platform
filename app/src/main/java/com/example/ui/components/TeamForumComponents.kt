package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppUser
import com.example.data.model.TeamForumAccessStatus
import com.example.data.model.TeamForumMemberRecord
import com.example.data.model.TeamForumMemberStatus
import com.example.data.model.TeamForumUserLookupResult
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.ForumShieldBlue
import com.example.ui.theme.ForumShieldBlueSoft
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokNavySlate
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar

/**
 * Publicly visible card for "تالار هم‌اندیشی و مدیریت MOK" shown to ALL users
 * inside Organizations ("تشکل‌ها").
 *
 * Public Visibility != Public Access:
 * - Unauthorized users see the card with a clear restricted status and a disabled entry button.
 * - Authorized users (verified by backend) see "دسترسی مجاز" and an enabled entry button.
 */
@Composable
fun ManagementForumEntryCard(
    canAccessTeamForum: Boolean,
    accessStatus: TeamForumAccessStatus = TeamForumAccessStatus.NONE,
    onOpenTeamForum: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    cardTestTag: String = "organizations_team_forum_card",
    buttonTestTag: String = "open_team_forum_btn",
    statusTestTag: String = "team_forum_access_status_badge"
) {
    val canEnter = canAccessTeamForum && onOpenTeamForum != null
    val statusText = when {
        canAccessTeamForum -> "دسترسی مجاز"
        accessStatus == TeamForumAccessStatus.DISABLED -> "دسترسی موقتاً غیرفعال شده است"
        accessStatus == TeamForumAccessStatus.REVOKED -> "مخصوص اعضای مجاز مدیریت MOK"
        else -> "مخصوص اعضای مجاز مدیریت MOK"
    }
    val helperNote = when {
        canAccessTeamForum -> null
        accessStatus == TeamForumAccessStatus.DISABLED -> "ورود فعلاً غیرفعال است؛ برای فعال‌سازی مجدد با مدیریت تماس بگیرید."
        accessStatus == TeamForumAccessStatus.REVOKED -> "دسترسی شما لغو شده است. ورود فعلاً غیرفعال است."
        else -> null
    }
    val statusAccent = when {
        canAccessTeamForum -> SuccessGreen
        accessStatus == TeamForumAccessStatus.DISABLED -> FestivalAmber
        accessStatus == TeamForumAccessStatus.REVOKED -> ErrorRed
        else -> ForumShieldBlue
    }
    val borderColor = if (canAccessTeamForum) GoldAccent else ForumShieldBlue.copy(alpha = 0.72f)
    val gradientColors = if (canAccessTeamForum) {
        listOf(MokDeepNavy.copy(alpha = 0.96f), MokRoyalNavy.copy(alpha = 0.94f))
    } else {
        listOf(MokRoyalNavy.copy(alpha = 0.92f), MokNavySlate.copy(alpha = 0.88f))
    }

    BetmoLuxuryGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag(cardTestTag),
        shape = RoundedCornerShape(18.dp),
        borderStroke = BorderStroke(1.4.dp, borderColor),
        onClick = if (canEnter) onOpenTeamForum else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(gradientColors))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ForumShieldBlue.copy(alpha = 0.28f),
                    border = BorderStroke(1.2.dp, ForumShieldBlueSoft.copy(alpha = 0.75f)),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "آیکون سپر آبی تالار هم‌اندیشی و مدیریت MOK",
                            tint = ForumShieldBlueSoft,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MokText(
                        text = "تالار هم‌اندیشی و مدیریت MOK",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (canAccessTeamForum) GoldLight else WarmWhite,
                        fontWeight = FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    MokText(
                        text = "فضای اختصاصی تعامل، هم‌اندیشی و هماهنگی مالک و اعضای مجاز مدیریت MOK",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmWhite.copy(alpha = 0.90f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = statusAccent.copy(alpha = 0.24f),
                border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.75f)),
                modifier = Modifier.testTag(statusTestTag)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (canAccessTeamForum) Icons.Default.VerifiedUser else Icons.Default.Lock,
                        contentDescription = statusText,
                        tint = WarmWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    MokText(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmWhite,
                        fontWeight = FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (helperNote != null) {
                MokText(
                    text = helperNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = ForumShieldBlueSoft.copy(alpha = 0.92f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = { if (canEnter) onOpenTeamForum?.invoke() },
                enabled = canEnter,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldAccent,
                    contentColor = LuxuryBlack,
                    disabledContainerColor = WarmWhite.copy(alpha = 0.14f),
                    disabledContentColor = WarmWhite.copy(alpha = 0.78f)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(buttonTestTag)
            ) {
                Icon(
                    imageVector = if (canAccessTeamForum) Icons.Default.Shield else Icons.Default.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                MokText(
                    text = if (canAccessTeamForum) "ورود به تالار" else "ورود فعلاً غیرفعال است",
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Shared management component for looking up real database users (by phone,
 * username, or User ID), verifying their identity before confirming, and
 * managing ACTIVE / DISABLED / REVOKED members (preserving history).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeamForumAccessManagementSection(
    teamForumAuthorizedUserIds: Set<String>,
    teamForumMembers: List<TeamForumMemberRecord> = emptyList(),
    managedUsers: List<AppUser> = emptyList(),
    lookupResults: List<TeamForumUserLookupResult> = emptyList(),
    lookupLoading: Boolean = false,
    lookupError: String? = null,
    onLookupUsers: ((String) -> Unit)? = null,
    onClearLookup: (() -> Unit)? = null,
    onUpdateTeamForumAccess: ((userId: String, grant: Boolean) -> Unit)? = null,
    onChangeMemberAccess: ((userId: String, action: String) -> Unit)? = null,
    inputTestTag: String = "admin_team_forum_uid_input",
    searchButtonTestTag: String = "admin_team_forum_search_btn",
    grantButtonTestTag: String = "admin_grant_team_forum_btn",
    revokeTagPrefix: String = "admin_revoke_team_forum_",
    disableTagPrefix: String = "admin_disable_team_forum_",
    enableTagPrefix: String = "admin_enable_team_forum_",
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var hasSearched by remember { mutableStateOf(false) }
    var localOfflineMatches by remember { mutableStateOf<List<TeamForumUserLookupResult>>(emptyList()) }
    var selectedCandidate by remember { mutableStateOf<TeamForumUserLookupResult?>(null) }

    val effectiveResults = if (onLookupUsers != null) lookupResults else localOfflineMatches

    // Auto-select when a search returns a single exact real account so the admin
    // still verifies full identity details and explicitly clicks the confirm button.
    LaunchedEffect(effectiveResults, hasSearched) {
        if (hasSearched) {
            selectedCandidate = when {
                effectiveResults.size == 1 -> effectiveResults.first()
                selectedCandidate != null && effectiveResults.any { it.userId == selectedCandidate?.userId } -> selectedCandidate
                else -> null
            }
        }
    }

    val dispatchAction: (String, String) -> Unit = { uid, action ->
        if (onChangeMemberAccess != null) {
            onChangeMemberAccess(uid, action)
        } else {
            onUpdateTeamForumAccess?.invoke(uid, action == "GRANT" || action == "ENABLE")
        }
    }

    val mergedMembers = remember(teamForumMembers, teamForumAuthorizedUserIds, managedUsers) {
        val byId = linkedMapOf<String, TeamForumMemberRecord>()
        teamForumMembers.forEach { byId[it.userId.trim()] = it }
        teamForumAuthorizedUserIds.sorted().forEach { uid ->
            val clean = uid.trim()
            if (clean.isNotBlank() && !byId.containsKey(clean)) {
                val matched = managedUsers.firstOrNull {
                    it.id.equals(clean, ignoreCase = true) || it.userId.equals(clean, ignoreCase = true)
                }
                byId[clean] = TeamForumMemberRecord(
                    userId = clean,
                    fullName = matched?.name?.trim().orEmpty(),
                    username = matched?.publicUsername?.trim().orEmpty(),
                    phone = matched?.phone?.trim().orEmpty(),
                    role = matched?.role?.trim().orEmpty(),
                    status = TeamForumMemberStatus.ACTIVE
                )
            }
        }
        val order = mapOf(
            TeamForumMemberStatus.ACTIVE to 0,
            TeamForumMemberStatus.DISABLED to 1,
            TeamForumMemberStatus.REVOKED to 2
        )
        byId.values.sortedWith(
            compareBy<TeamForumMemberRecord> { order[it.status] ?: 9 }
                .thenByDescending { it.updatedAtMs }
                .thenBy { it.userId }
        )
    }

    val runSearch: () -> Unit = {
        val clean = searchQuery.trim()
        selectedCandidate = null
        if (clean.length >= 2) {
            hasSearched = true
            if (onLookupUsers != null) {
                onLookupUsers(clean)
            } else {
                val lower = clean.lowercase()
                val noAt = lower.removePrefix("@")
                localOfflineMatches = managedUsers.filter { u ->
                    val uid = u.userId.ifBlank { u.id }.trim()
                    uid.lowercase().contains(lower) ||
                        u.id.trim().lowercase().contains(lower) ||
                        u.phone.trim().contains(clean) ||
                        u.publicUsername.trim().removePrefix("@").lowercase().contains(noAt)
                }.map { u ->
                    val canonicalId = u.userId.ifBlank { u.id }.trim()
                    val existingStatus = mergedMembers.firstOrNull { it.userId == canonicalId }?.status?.wireValue ?: "NONE"
                    TeamForumUserLookupResult(
                        userId = canonicalId,
                        fullName = u.name.trim(),
                        username = u.publicUsername.trim(),
                        phone = u.phone.trim(),
                        role = u.role.trim(),
                        isRevoked = u.isRevoked,
                        currentForumStatus = existingStatus
                    )
                }.take(10)
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MokText(
            text = "جست‌وجو و دعوت کاربر واقعی",
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
            fontWeight = FontWeight.Normal
        )
        MokText(
            text = "کاربر را با شماره موبایل، نام کاربری یا شناسه کاربری (User ID) جست‌وجو کرده، مشخصات حساب را بررسی و سپس دسترسی را تأیید کنید.",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    if (it.isBlank()) {
                        hasSearched = false
                        selectedCandidate = null
                        localOfflineMatches = emptyList()
                        onClearLookup?.invoke()
                    }
                },
                label = { MokText("موبایل، نام کاربری یا User ID", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag(inputTestTag)
            )
            Button(
                onClick = runSearch,
                enabled = searchQuery.trim().length >= 2 && !lookupLoading,
                colors = ButtonDefaults.buttonColors(containerColor = ForumShieldBlue, contentColor = WarmWhite),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(searchButtonTestTag)
            ) {
                if (lookupLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = WarmWhite)
                } else {
                    Icon(Icons.Default.Search, contentDescription = "جست‌وجوی کاربر", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    MokText("جست‌وجو")
                }
            }
        }

        if (!lookupError.isNullOrBlank()) {
            MokText(
                text = lookupError,
                style = MaterialTheme.typography.labelSmall,
                color = ErrorRed
            )
        } else if (hasSearched && !lookupLoading && effectiveResults.isEmpty()) {
            MokText(
                text = "هیچ حساب کاربری واقعی با این مشخصات یافت نشد.",
                style = MaterialTheme.typography.labelSmall,
                color = ErrorRed,
                modifier = Modifier.testTag("${inputTestTag}_empty")
            )
        }

        if (effectiveResults.size > 1) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MokText(
                    text = "نتایج یافت‌شده (${effectiveResults.size}) — یک حساب را انتخاب کنید:",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                effectiveResults.forEach { candidate ->
                    val isSelected = selectedCandidate?.userId == candidate.userId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) ForumShieldBlueSoft else CreamBg,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) ForumShieldBlue else GoldHairline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { selectedCandidate = candidate }
                            .testTag("team_forum_lookup_item_${candidate.userId}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            MokText(
                                text = candidate.fullName.ifBlank { candidate.userId },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            val metaLine = buildList {
                                if (candidate.username.isNotBlank()) add("@${candidate.username.removePrefix("@")}")
                                if (candidate.phone.isNotBlank()) add(candidate.phone)
                                add("ID: ${candidate.userId}")
                            }.joinToString(" • ")
                            MokText(
                                text = metaLine,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        selectedCandidate?.let { candidate ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ForumShieldBlueSoft.copy(alpha = 0.65f),
                border = BorderStroke(1.3.dp, ForumShieldBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("team_forum_verified_candidate_card")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (candidate.isRevoked) Icons.Default.Warning else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (candidate.isRevoked) ErrorRed else ForumShieldBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        MokText(
                            text = if (candidate.isRevoked) "هشدار: این حساب غیرفعال یا لغو شده است" else "حساب کاربری شناسایی‌شده (لطفاً بررسی کنید)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (candidate.isRevoked) ErrorRed else DarkBrown,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    if (candidate.fullName.isNotBlank()) {
                        MokText("نام و نام خانوادگی: ${candidate.fullName}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    if (candidate.phone.isNotBlank()) {
                        MokText("شماره موبایل: ${candidate.phone}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    if (candidate.username.isNotBlank()) {
                        MokText("نام کاربری: @${candidate.username.removePrefix("@")}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    MokText("شناسه کاربری: ${candidate.userId}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    if (candidate.role.isNotBlank()) {
                        MokText("نقش حساب: ${candidate.role}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    Button(
                        onClick = {
                            dispatchAction(candidate.userId, "GRANT")
                            searchQuery = ""
                            hasSearched = false
                            selectedCandidate = null
                            localOfflineMatches = emptyList()
                            onClearLookup?.invoke()
                        },
                        enabled = !candidate.isRevoked && candidate.currentForumStatus != "ACTIVE",
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag(grantButtonTestTag)
                    ) {
                        MokText(
                            text = if (candidate.currentForumStatus == "ACTIVE") {
                                "این کاربر هم‌اکنون دسترسی فعال دارد"
                            } else {
                                "تأیید و فعال‌سازی دسترسی تالار"
                            },
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = GoldHairline.copy(alpha = 0.8f))

        MokText(
            text = "فهرست اعضای مجاز و سابقه دسترسی (${mergedMembers.size})",
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
            fontWeight = FontWeight.Normal
        )
        if (mergedMembers.isEmpty()) {
            MokText(
                text = "هیچ کاربر اجرایی خارج از نقش‌های مدیریتی به‌صورت اختصاصی ثبت نشده است.",
                style = MaterialTheme.typography.labelSmall,
                color = DeepGold
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                mergedMembers.forEach { member ->
                    val statusColor = when (member.status) {
                        TeamForumMemberStatus.ACTIVE -> SuccessGreen
                        TeamForumMemberStatus.DISABLED -> FestivalAmber
                        TeamForumMemberStatus.REVOKED -> ErrorRed
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WarmWhite,
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("team_forum_member_row_${member.userId}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MokText(
                                    text = member.fullName.ifBlank { member.userId },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = statusColor.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, statusColor.copy(alpha = 0.65f))
                                ) {
                                    MokText(
                                        text = member.status.labelFa,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            val details = buildList {
                                if (member.phone.isNotBlank()) add("تلفن: ${member.phone}")
                                if (member.username.isNotBlank()) add("@${member.username.removePrefix("@")}")
                                add("شناسه: ${member.userId}")
                            }.joinToString(" • ")
                            MokText(
                                text = details,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (member.grantedAtMs > 0L) {
                                val dateStr = remember(member.grantedAtMs) {
                                    JalaliCalendar.formatEpochJalaliDate(member.grantedAtMs)
                                }
                                MokText(
                                    text = "تاریخ اعطا: $dateStr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            if (!member.isPrimaryOwner && (onChangeMemberAccess != null || onUpdateTeamForumAccess != null)) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    when (member.status) {
                                        TeamForumMemberStatus.ACTIVE -> {
                                            OutlinedButton(
                                                onClick = { dispatchAction(member.userId, "DISABLE") },
                                                border = BorderStroke(1.dp, FestivalAmber),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("${disableTagPrefix}${member.userId}")
                                            ) {
                                                MokText("غیرفعال‌سازی", color = FestivalAmber, style = MaterialTheme.typography.labelMedium)
                                            }
                                            TextButton(
                                                onClick = { dispatchAction(member.userId, "REVOKE") },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("${revokeTagPrefix}${member.userId}")
                                            ) {
                                                MokText("لغو دسترسی", color = ErrorRed, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                        TeamForumMemberStatus.DISABLED -> {
                                            OutlinedButton(
                                                onClick = { dispatchAction(member.userId, "ENABLE") },
                                                border = BorderStroke(1.dp, SuccessGreen),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("${enableTagPrefix}${member.userId}")
                                            ) {
                                                MokText("فعال‌سازی مجدد", color = SuccessGreen, style = MaterialTheme.typography.labelMedium)
                                            }
                                            TextButton(
                                                onClick = { dispatchAction(member.userId, "REVOKE") },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("${revokeTagPrefix}${member.userId}")
                                            ) {
                                                MokText("لغو دسترسی", color = ErrorRed, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                        TeamForumMemberStatus.REVOKED -> {
                                            OutlinedButton(
                                                onClick = { dispatchAction(member.userId, "GRANT") },
                                                border = BorderStroke(1.dp, ForumShieldBlue),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("${enableTagPrefix}${member.userId}")
                                            ) {
                                                MokText("فعال‌سازی مجدد", color = ForumShieldBlue, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}
