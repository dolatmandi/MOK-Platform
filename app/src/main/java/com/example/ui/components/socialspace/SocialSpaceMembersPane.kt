package com.example.ui.components.socialspace

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.SocialSpaceBlockedMember
import com.example.data.model.SocialSpaceMember
import com.example.data.model.SocialSpacePendingRequest
import com.example.data.model.SocialSpacePermissions
import com.example.ui.screens.ProfileAvatarImage

private enum class MemberFilterTab(val labelFa: String) {
    ALL("همه"),
    STAFF("مدیران"),
    ACTIVE("اعضای فعال"),
    PENDING("در انتظار تأیید"),
    BLOCKED("مسدودشده‌ها")
}

@Composable
fun SocialSpaceMembersPane(
    members: List<SocialSpaceMember>,
    pendingRequests: List<SocialSpacePendingRequest>,
    blockedMembers: List<SocialSpaceBlockedMember>,
    permissions: SocialSpacePermissions,
    currentUserId: String,
    isMutating: Boolean,
    palette: SocialSpacePalette,
    onOpenProfile: (SocialSpaceMember) -> Unit,
    onChangeRoleClick: (SocialSpaceMember) -> Unit,
    onRemoveClick: (SocialSpaceMember) -> Unit,
    onBlockClick: (SocialSpaceMember) -> Unit,
    onUnblockClick: (SocialSpaceBlockedMember) -> Unit,
    onReviewRequest: (SocialSpacePendingRequest, approve: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(MemberFilterTab.ALL) }

    val availableFilters = remember(permissions.canReviewRequests, permissions.canManageMembers, permissions.canBlockMembers) {
        buildList {
            add(MemberFilterTab.ALL)
            add(MemberFilterTab.STAFF)
            add(MemberFilterTab.ACTIVE)
            if (permissions.canReviewRequests) add(MemberFilterTab.PENDING)
            if (permissions.canManageMembers || permissions.canBlockMembers) add(MemberFilterTab.BLOCKED)
        }
    }

    val q = query.trim().lowercase()
    val filteredMembers = remember(members, q, filter) {
        members.filter { m ->
            val matchesQ = q.isEmpty() ||
                m.displayName.lowercase().contains(q) ||
                m.publicUsername.lowercase().contains(q) ||
                m.primaryInstrument.lowercase().contains(q)
            val matchesF = when (filter) {
                MemberFilterTab.ALL -> !m.isBlocked
                MemberFilterTab.STAFF -> m.isStaff && !m.isBlocked
                MemberFilterTab.ACTIVE -> !m.isStaff && !m.isBlocked
                MemberFilterTab.PENDING, MemberFilterTab.BLOCKED -> false
            }
            matchesQ && matchesF
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("social_space_members_pane"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("social_space_members_search"),
            placeholder = { MokText("جستجو در اعضا...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "پاک کردن جستجو")
                    }
                }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(availableFilters, key = { it.name }) { tab ->
                val selected = tab == filter
                val count = when (tab) {
                    MemberFilterTab.ALL -> members.count { !it.isBlocked }
                    MemberFilterTab.STAFF -> members.count { it.isStaff && !it.isBlocked }
                    MemberFilterTab.ACTIVE -> members.count { !it.isStaff && !it.isBlocked }
                    MemberFilterTab.PENDING -> pendingRequests.size
                    MemberFilterTab.BLOCKED -> blockedMembers.size
                }
                val shape = RoundedCornerShape(999.dp)
                Surface(
                    shape = shape,
                    color = if (selected) palette.activeBlue else palette.cardBackground,
                    border = BorderStroke(1.dp, if (selected) palette.activeBlue else palette.cardBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(shape)
                        .clickable { filter = tab }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MokText(
                            text = tab.labelFa,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) palette.onActiveBlue else palette.textPrimary,
                            fontWeight = if (selected) FontWeight.Normal else FontWeight.Normal
                        )
                        if (count > 0) {
                            MokText(
                                text = formatPersianNumber(count),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) palette.onActiveBlue else palette.activeBlue,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        // Pending Requests section
        if ((filter == MemberFilterTab.PENDING || (filter == MemberFilterTab.ALL && pendingRequests.isNotEmpty())) && permissions.canReviewRequests) {
            if (pendingRequests.isEmpty() && filter == MemberFilterTab.PENDING) {
                SocialSpaceEmptyCard(
                    icon = Icons.Default.Group,
                    title = "درخواست در انتظار بررسی وجود ندارد",
                    subtitle = "درخواست‌های عضویت جدید در این بخش نمایش داده می‌شوند.",
                    palette = palette
                )
            } else if (pendingRequests.isNotEmpty()) {
                MokText(
                    text = "درخواست‌های عضویت (${formatPersianNumber(pendingRequests.size)})",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Normal
                )
                pendingRequests.forEach { req ->
                    PendingRequestCard(
                        request = req,
                        isMutating = isMutating,
                        palette = palette,
                        onApprove = { onReviewRequest(req, true) },
                        onReject = { onReviewRequest(req, false) }
                    )
                }
            }
        }

        // Blocked members section
        if (filter == MemberFilterTab.BLOCKED && (permissions.canManageMembers || permissions.canBlockMembers)) {
            if (blockedMembers.isEmpty()) {
                SocialSpaceEmptyCard(
                    icon = Icons.Default.Block,
                    title = "کاربر مسدودشده‌ای وجود ندارد",
                    subtitle = "فهرست اعضای مسدودشده در این بخش نمایش داده می‌شود.",
                    palette = palette
                )
            } else {
                blockedMembers.forEach { blk ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = palette.cardBackground,
                        border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MemberAvatarCircle(blk.avatarUrl, blk.displayName, palette.danger.copy(alpha = 0.14f), palette.danger)
                            Column(modifier = Modifier.weight(1f)) {
                                MokText(blk.displayName, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary, fontWeight = FontWeight.Normal)
                                if (blk.reason.isNotBlank()) {
                                    MokText(blk.reason, style = MaterialTheme.typography.bodySmall, color = palette.textMuted, maxLines = 2)
                                }
                            }
                            OutlinedButton(
                                onClick = { onUnblockClick(blk) },
                                enabled = !isMutating,
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("رفع مسدودیت", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // Main members list
        if (filter != MemberFilterTab.PENDING && filter != MemberFilterTab.BLOCKED) {
            if (filteredMembers.isEmpty()) {
                SocialSpaceEmptyCard(
                    icon = Icons.Default.Group,
                    title = "عضوی یافت نشد",
                    subtitle = "عبارت جستجو یا فیلتر انتخاب‌شده را تغییر دهید.",
                    palette = palette
                )
            } else {
                filteredMembers.forEach { member ->
                    MemberRowCard(
                        member = member,
                        permissions = permissions,
                        isSelf = member.id.isNotBlank() && (member.id == currentUserId || member.id == "admin:$currentUserId"),
                        isMutating = isMutating,
                        palette = palette,
                        onOpenProfile = { onOpenProfile(member) },
                        onChangeRole = { onChangeRoleClick(member) },
                        onRemove = { onRemoveClick(member) },
                        onBlock = { onBlockClick(member) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MemberRowCard(
    member: SocialSpaceMember,
    permissions: SocialSpacePermissions,
    isSelf: Boolean,
    isMutating: Boolean,
    palette: SocialSpacePalette,
    onOpenProfile: () -> Unit,
    onChangeRole: () -> Unit,
    onRemove: () -> Unit,
    onBlock: () -> Unit
) {
    val (badgeBg, badgeFg) = roleBadgeColors(member.communityRole, palette)
    val canAct = !isSelf && member.actionTargetId.isNotBlank() && permissions.canActOn(member.communityRole)
    val showRoleAction = canAct && (permissions.canAssignChatModerator || permissions.canAssignCommunityManager)
    val showRemoveAction = canAct && permissions.canRemoveMembers
    val showBlockAction = canAct && permissions.canBlockMembers
    val hasActions = showRoleAction || showRemoveAction || showBlockAction
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenProfile() },
        shape = RoundedCornerShape(16.dp),
        color = palette.cardBackground,
        border = BorderStroke(1.dp, palette.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MemberAvatarCircle(member.avatarUrl, member.displayName, badgeBg, badgeFg)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MokText(
                        text = member.displayName.ifBlank { "عضو MOK" },
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                        MokText(
                            text = member.customTitle.ifBlank { member.roleLabelFa },
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeFg,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                val meta = listOfNotNull(
                    member.publicUsername.takeIf { it.isNotBlank() }?.let { "@${it.removePrefix("@")}" },
                    member.primaryInstrument.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                if (meta.isNotBlank()) {
                    MokText(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (hasActions) {
                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        enabled = !isMutating
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "مدیریت عضو", tint = palette.textSecondary)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        if (showRoleAction) {
                            DropdownMenuItem(
                                text = { MokText("تغییر نقش") },
                                leadingIcon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    onChangeRole()
                                }
                            )
                        }
                        if (showRemoveAction) {
                            DropdownMenuItem(
                                text = { MokText("حذف از مجموعه", color = palette.danger) },
                                leadingIcon = { Icon(Icons.Default.PersonRemove, contentDescription = null, tint = palette.danger) },
                                onClick = {
                                    menuOpen = false
                                    onRemove()
                                }
                            )
                        }
                        if (showBlockAction) {
                            DropdownMenuItem(
                                text = { MokText("مسدودسازی", color = palette.danger) },
                                leadingIcon = { Icon(Icons.Default.Block, contentDescription = null, tint = palette.danger) },
                                onClick = {
                                    menuOpen = false
                                    onBlock()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingRequestCard(
    request: SocialSpacePendingRequest,
    isMutating: Boolean,
    palette: SocialSpacePalette,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = palette.cardBackground,
        border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MemberAvatarCircle(request.avatarUrl, request.displayName, palette.warning.copy(alpha = 0.16f), palette.warning)
                Column(modifier = Modifier.weight(1f)) {
                    MokText(request.displayName, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary, fontWeight = FontWeight.Normal)
                    val sub = listOfNotNull(
                        request.publicUsername.takeIf { it.isNotBlank() }?.let { "@${it.removePrefix("@")}" },
                        request.primaryInstrument.takeIf { it.isNotBlank() },
                        request.maskedPhone.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    if (sub.isNotBlank()) {
                        MokText(sub, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                    }
                }
            }
            if (request.requestNote.isNotBlank()) {
                MokText(request.requestNote, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onApprove,
                    enabled = !isMutating,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.success, contentColor = Color.White)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    MokText("تأیید", fontWeight = FontWeight.Normal)
                }
                OutlinedButton(
                    onClick = onReject,
                    enabled = !isMutating,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.danger)
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    MokText("رد", fontWeight = FontWeight.Normal)
                }
            }
        }
    }
}

@Composable
private fun MemberAvatarCircle(
    avatarUrl: String,
    displayName: String,
    bg: Color,
    fg: Color
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        if (avatarUrl.isNotBlank()) {
            ProfileAvatarImage(
                avatarUrl = avatarUrl,
                modifier = Modifier.fillMaxSize(),
                applyDefaultTag = false
            )
        } else {
            MokText(
                text = displayName.trim().take(1).ifBlank { "ع" },
                style = MaterialTheme.typography.titleMedium,
                color = fg,
                fontWeight = FontWeight.Normal
            )
        }
    }
}
