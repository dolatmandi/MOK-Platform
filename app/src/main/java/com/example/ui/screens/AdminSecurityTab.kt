package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.auth.AdminAuthClient
import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminSecuritySession
import com.example.data.model.AppUser
import com.example.data.model.BackendAdminAccount
import com.example.data.model.IdentityChangeRequestItem
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.RecoveryAuditLogItem
import com.example.data.model.SeedData
import com.example.data.model.UserRole
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite

data class AdminProfileDraft(
    val displayTitle: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val phone: String = "",
    val nationalCode: String = "",
    val membershipCategory: String = "",
    val userLevel: String = "",
    val membershipStatus: String = "ACTIVE",
    val notes: String = "",
    val newUsername: String = ""
)

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.adminSecurityAndUsersSection(
    portalSession: PortalAuthSession,
    adminSession: AdminSecuritySession,
    backendAdmins: List<BackendAdminAccount>,
    organizations: List<OrganizationItem> = emptyList(),
    managedUsers: List<AppUser> = emptyList(),
    auditLogs: List<AdminAuditLog> = emptyList(),
    onLogoutAllSessions: () -> Unit,
    onSignOutAdmin: () -> Unit,
    onRefreshAdmins: () -> Unit,
    onOpenAddAdminDialog: () -> Unit,
    onOpenOwnProfileEdit: () -> Unit = {},
    onEditBackendAdmin: (BackendAdminAccount) -> Unit = {},
    onRevokeOrRestoreAdmin: (account: BackendAdminAccount, revoke: Boolean) -> Unit = { _, _ -> },
    onRemoveBackendAdmin: (account: BackendAdminAccount) -> Unit = {},
    onUpdateBackendAdminRole: (
        targetUsername: String,
        newRole: String,
        permissions: List<String>?,
        managedOrgId: String?,
        displayTitle: String?
    ) -> Unit,
    onUpdateManagedUser: (
        userId: String,
        newRole: UserRole,
        managedOrgId: String,
        isRevoked: Boolean
    ) -> Unit = { _, _, _, _ -> },
    onRefreshAuditLogs: () -> Unit = {},
    identityChangeRequests: List<IdentityChangeRequestItem> = emptyList(),
    recoveryAuditLogs: List<RecoveryAuditLogItem> = emptyList(),
    onReviewIdentityChangeRequest: (requestId: String, approve: Boolean, adminNote: String) -> Unit = { _, _, _ -> },
    onRefreshRecoveryAdminData: () -> Unit = {},
    isAdminMutationInProgress: Boolean = false,
    onViewAdminDetails: (BackendAdminAccount) -> Unit = {},
    onOpenResetPassword: (BackendAdminAccount) -> Unit = {},
    onSuspendOrRestoreAdmin: (account: BackendAdminAccount, suspend: Boolean) -> Unit = { _, _ -> }
) {
    val isPrimaryOwner = portalSession.resolvedIsPrimaryOwner
    val isOwner = portalSession.role == UserRole.OWNER
    val isOwnerOrAdmin = isOwner || portalSession.role == UserRole.ADMIN
    val canManageAdmins = portalSession.canAccessAdminManagement || isOwnerOrAdmin
    val canEditPermissionsAndAdmins = portalSession.canAccessAdminManagement

    item {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = LuxuryBlack,
            border = BorderStroke(1.4.dp, MetallicGoldBrush),
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = GoldLight)
                    Text(
                        text = "امنیت مدیریت MOK، دسترسی ۶گانه و نشست‌ها",
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold
                    )
                }

                val statusText = when {
                    adminSession.authenticated ->
                        "کاربر: ${portalSession.username} • نقش: ${portalSession.role.persianLabel} • نسخه نشست: ${portalSession.tokenVersion}"
                    adminSession.backendConfigured ->
                        "در انتظار اعتبارسنجی سرور احراز هویت"
                    else ->
                        "سرور احراز هویت (ADMIN_AUTH_URL) پیکربندی نشده است؛ مدیریت محلی فعال است."
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmWhite.copy(alpha = 0.9f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onLogoutAllSessions,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldAccent,
                            contentColor = LuxuryBlack
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("logout_all_sessions_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("خروج از تمام نشست‌های قبلی", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onSignOutAdmin,
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_lock_signout_button")
                    ) {
                        Text("خروج مدیریت")
                    }
                }
            }
        }
    }

    if (!canEditPermissionsAndAdmins) {
        item {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                Text(
                    text = "مدیریت سلسله‌مراتب مدیران و دسترسی‌ها فقط برای مالک اصلی، مالک فرعی و ادمین دارای مجوز مدیریت مدیران قابل انجام است.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DarkBrown,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    } else {

    item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onOpenAddAdminDialog,
                    enabled = !isAdminMutationInProgress,
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("add_admin_account_button")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, tint = GoldLight)
                    Spacer(Modifier.width(8.dp))
                    Text("افزودن مدیر جدید")
                }
                OutlinedButton(
                    onClick = onOpenOwnProfileEdit,
                    enabled = !isAdminMutationInProgress,
                    border = BorderStroke(1.dp, GoldAccent),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("edit_own_admin_profile_btn")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = DarkBrown)
                    Spacer(Modifier.width(4.dp))
                    Text("پروفایل من", color = DarkBrown)
                }
                IconButton(
                    onClick = onRefreshAdmins,
                    modifier = Modifier.testTag("refresh_admins_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "بروزرسانی فهرست مدیران", tint = DarkBrown)
                }
            }
        }
    }

    item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "سلسله‌مراتب مدیران و سطوح دسترسی (RBAC)",
                style = MaterialTheme.typography.titleMedium,
                color = DarkBrown,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = when {
                    isPrimaryOwner ->
                        "مالک اصلی سیستم (soheildolatmandi • @admin): کنترل کامل روی تمام مدیران و سایر حساب‌های Owner، تغییر رمز، تعلیق موقت و حذف ایمن."
                    isOwner ->
                        "مالک فرعی: امکان مدیریت مدیران رده پایین‌تر (ادمین، مدیر تشکل، مدیر محتوا). حساب مالک اصلی و مالک‌های هم‌سطح محافظت‌شده‌اند."
                    else ->
                        "ادمین سطح ۱: فقط امکان مشاهده و مدیریت مدیران رده پایین‌تر (مدیر تشکل و مدیر محتوا) را دارید؛ ارتقا به Admin یا Owner مسدود است."
                },
                style = MaterialTheme.typography.bodySmall,
                color = DeepGold
            )
        }
    }

    if (backendAdmins.isEmpty()) {
        item {
            BetmoLuxuryGlassCard(
                shape = RoundedCornerShape(14.dp),
                sectionId = "ADMIN",
                cardId = "admin_security_card"
            ) {
                Text(
                    text = "فهرست حساب‌های مدیریتی قابل مدیریت برای سطح فعلی شما خالی است.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    } else {
        itemsIndexed(
            backendAdmins,
            key = { idx, it -> "${it.accountSource}_${it.id.ifBlank { it.username }}_$idx" }
        ) { _, account ->
            val isTargetPrimaryOwner = account.resolvedIsPrimaryOwner
            val isTargetOwner = account.parsedRole == UserRole.OWNER
            val isSelf = account.isSelfFor(portalSession)
            val canModifyAccount = account.canActorManage(portalSession)
            val acctStatus = account.resolvedAccountStatus
            val orgName = organizations.firstOrNull { it.id == account.managedOrganizationId }?.name
                ?: account.managedOrganizationId

            BetmoLuxuryGlassCard(
                shape = RoundedCornerShape(16.dp),
                sectionId = "ADMIN",
                cardId = "admin_security_card",
                borderStroke = BorderStroke(
                    width = if (isTargetOwner) 1.5.dp else 1.dp,
                    color = when {
                        account.isRevoked -> MaterialTheme.colorScheme.error
                        isTargetOwner -> GoldAccent
                        else -> GoldHairline
                    }
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = buildString {
                                    append(account.fullName)
                                    if (!account.fullName.equals(account.username, ignoreCase = true)) {
                                        append(" • @${account.username}")
                                    }
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = buildString {
                                    when {
                                        isTargetPrimaryOwner -> append("مالک اصلی سیستم (رتبه ۱۰۰)")
                                        isTargetOwner -> append("مالک فرعی (رتبه ۸۵)")
                                        else -> append("${account.parsedRole.persianLabel} (رتبه ${account.resolvedTierRank})")
                                    }
                                    if (account.displayTitle.isNotBlank() && account.displayTitle != account.fullName) {
                                        append(" • ${account.displayTitle}")
                                    }
                                    if (orgName.isNotBlank()) append(" • تشکل: $orgName")
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepGold
                            )
                            val detailBits = buildList {
                                if (account.phone.isNotBlank()) add("تماس: ${account.phone}")
                                if (account.nationalCode.isNotBlank()) add("کد ملی: ${account.nationalCode}")
                                if (account.membershipCategory.isNotBlank()) add("دسته: ${account.membershipCategory}")
                                if (account.suspendedReason.isNotBlank()) add("علت تعلیق: ${account.suspendedReason}")
                                add("وضعیت: ${account.resolvedAccountStatusPersian}")
                            }
                            if (detailBits.isNotEmpty()) {
                                Text(
                                    text = detailBits.joinToString(" | "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            when {
                                acctStatus == "SUSPENDED" -> {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "معلق موقت",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                account.isRevoked || acctStatus == "INACTIVE" -> {
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "غیرفعال / لغوشده",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                isTargetPrimaryOwner -> {
                                    Surface(
                                        color = GoldLight.copy(alpha = 0.36f),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.2.dp, GoldAccent)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = DarkBrown)
                                            Text(
                                                text = "مالک اصلی",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DarkBrown,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                isTargetOwner -> {
                                    Surface(
                                        color = GoldLight.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.6f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.Shield, contentDescription = null, tint = DeepGold)
                                            Text(
                                                text = if (isSelf) "مالک فرعی (شما)" else "مالک فرعی",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DarkBrown,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                else -> {
                                    Surface(
                                        color = TraditionalJade.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = if (account.mustChangePassword) "تغییر رمز اولیه" else "فعال",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TraditionalJade,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            if (canModifyAccount || isSelf) {
                                IconButton(
                                    onClick = { onViewAdminDetails(account) },
                                    modifier = Modifier.testTag("admin_details_btn_${account.username}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Visibility,
                                        contentDescription = "مشاهده جزئیات کامل و سوابق",
                                        tint = DarkBrown
                                    )
                                }
                            }
                        }
                    }

                    if (account.permissions.isNotEmpty()) {
                        Text(
                            text = "دسترسی‌ها: ${account.permissions.joinToString("، ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (!isTargetPrimaryOwner) {
                        val roleChoices = listOf(
                            UserRole.EDITOR to "Content Manager",
                            UserRole.ORG_MANAGER to "Org Manager",
                            UserRole.ADMIN to "Admin"
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            roleChoices.forEach { (roleEnum, backendRole) ->
                                val targetRoleRank = when (roleEnum) {
                                    UserRole.ADMIN -> 70
                                    UserRole.ORG_MANAGER -> 50
                                    else -> 30
                                }
                                val chipEnabled = !isAdminMutationInProgress &&
                                    canModifyAccount &&
                                    portalSession.resolvedAdminTierRank > targetRoleRank
                                FilterChip(
                                    selected = account.parsedRole == roleEnum,
                                    enabled = chipEnabled,
                                    onClick = {
                                        if (account.parsedRole != roleEnum) {
                                            val defaultPerms = when (roleEnum) {
                                                UserRole.EDITOR -> SeedData.adminPermissionOptions.map { it.first }.filterNot { it == "TEAM_FORUM" }
                                                UserRole.ORG_MANAGER -> listOf("PAGES", "MEDIA", "EVENTS", "REQUESTS", "CHAIRS", "TIMERS")
                                                else -> SeedData.adminPermissionOptions.map { it.first }.filterNot { it == "TEAM_FORUM" } + listOf("USERS")
                                            }
                                            onUpdateBackendAdminRole(
                                                account.targetIdentifier,
                                                backendRole,
                                                defaultPerms,
                                                account.managedOrganizationId,
                                                account.displayTitle
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            if (roleEnum == UserRole.ORG_MANAGER) "مدیر تشکل" else backendRole,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.testTag("admin_role_chip_${account.username}_${roleEnum.name}")
                                )
                            }
                        }
                    }

                    if (canModifyAccount && !isSelf && !isTargetPrimaryOwner) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onEditBackendAdmin(account) },
                                    enabled = !isAdminMutationInProgress,
                                    border = BorderStroke(1.dp, GoldAccent),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("edit_admin_perms_btn_${account.username}")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, tint = DarkBrown)
                                    Spacer(Modifier.width(4.dp))
                                    Text("ویرایش / نام کاربری", color = DarkBrown, style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { onOpenResetPassword(account) },
                                    enabled = !isAdminMutationInProgress,
                                    border = BorderStroke(1.dp, DeepGold),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("reset_admin_password_btn_${account.username}")
                                ) {
                                    Icon(Icons.Default.Key, contentDescription = null, tint = DeepGold)
                                    Spacer(Modifier.width(4.dp))
                                    Text("بازنشانی رمز", color = DarkBrown, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val isSuspended = acctStatus == "SUSPENDED"
                                OutlinedButton(
                                    onClick = { onSuspendOrRestoreAdmin(account, !isSuspended) },
                                    enabled = !isAdminMutationInProgress,
                                    border = BorderStroke(1.dp, if (isSuspended) TraditionalJade else DeepGold),
                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("suspend_admin_btn_${account.username}")
                                ) {
                                    Icon(
                                        imageVector = if (isSuspended) Icons.Default.PlayCircle else Icons.Default.PauseCircle,
                                        contentDescription = null,
                                        tint = if (isSuspended) TraditionalJade else DeepGold
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = if (isSuspended) "رفع تعلیق" else "تعلیق",
                                        color = if (isSuspended) TraditionalJade else DeepGold,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onRevokeOrRestoreAdmin(account, !account.isRevoked) },
                                    enabled = !isAdminMutationInProgress,
                                    border = BorderStroke(
                                        1.dp,
                                        if (account.isRevoked) TraditionalJade else DeepGold
                                    ),
                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("revoke_admin_btn_${account.username}")
                                ) {
                                    Icon(
                                        imageVector = if (account.isRevoked) Icons.Default.CheckCircle else Icons.Default.Block,
                                        contentDescription = null,
                                        tint = if (account.isRevoked) TraditionalJade else DeepGold
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = if (account.isRevoked) "فعال" else "غیرفعال",
                                        color = if (account.isRevoked) TraditionalJade else DeepGold,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onRemoveBackendAdmin(account) },
                                    enabled = !isAdminMutationInProgress,
                                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.error),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("remove_admin_btn_${account.username}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteForever,
                                        contentDescription = "برکناری یا حذف حساب مدیر",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "برکناری/حذف",
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (managedUsers.isNotEmpty() && isPrimaryOwner) {
        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = GoldAccent.copy(alpha = 0.4f))
            Text(
                text = "تخصیص نقش ۶گانه به اعضای اپلیکیشن (${managedUsers.size})",
                style = MaterialTheme.typography.titleMedium,
                color = DarkBrown,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "انتساب مستقیم نقش مهمان، عضو، دانش‌آموز، سفیر، مدیر تشکل و مالک روی پروفایل کاربران ثبت‌شده.",
                style = MaterialTheme.typography.bodySmall,
                color = DeepGold
            )
        }
        itemsIndexed(
            managedUsers,
            key = { idx, it -> "sec_user_${it.id.ifBlank { it.phone }}_$idx" }
        ) { _, appUser ->
            val currentOrgName = organizations.firstOrNull { it.id == appUser.managedOrganizationId }?.shortTitle.orEmpty()
            val normalizedUserPhone = com.example.util.IdentityValidators.normalizeIranianMobile(appUser.phone) ?: appUser.phone.trim()
            val isPrimaryUser = appUser.id.equals(com.example.data.model.PRIMARY_OWNER_STABLE_ID, ignoreCase = true) ||
                (appUser.parsedRole == UserRole.OWNER && normalizedUserPhone == com.example.data.model.PRIMARY_OWNER_PHONE)
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "${appUser.name.ifBlank { appUser.userId }} (${appUser.phone.ifBlank { "بدون شماره" }})",
                                style = MaterialTheme.typography.titleSmall,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = buildString {
                                    append("نقش فعلی: ${appUser.parsedRole.persianLabel}")
                                    if (isPrimaryUser) append(" • مالک اصلی (محافظت‌شده)")
                                    if (currentOrgName.isNotBlank()) append(" • تشکل: $currentOrgName")
                                    if (appUser.isRevoked) append(" • مسدود/لغو شده")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (appUser.isRevoked) MaterialTheme.colorScheme.error else DeepGold
                            )
                        }
                        TextButton(
                            onClick = {
                                onUpdateManagedUser(
                                    appUser.id,
                                    appUser.parsedRole,
                                    appUser.managedOrganizationId,
                                    !appUser.isRevoked
                                )
                            },
                            enabled = !isPrimaryUser,
                            modifier = Modifier.testTag("toggle_user_revoke_${appUser.id}")
                        ) {
                            Text(
                                text = if (appUser.isRevoked) "رفع لغو" else "لغو دسترسی",
                                color = if (isPrimaryUser) MaterialTheme.colorScheme.onSurfaceVariant
                                else if (appUser.isRevoked) TraditionalJade
                                else MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    val assignableRoles = listOf(
                        UserRole.GUEST,
                        UserRole.USER,
                        UserRole.STUDENT,
                        UserRole.AMBASSADOR,
                        UserRole.ORG_MANAGER
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        assignableRoles.forEach { roleOption ->
                            FilterChip(
                                selected = appUser.parsedRole == roleOption,
                                enabled = !isPrimaryUser,
                                onClick = {
                                    val defaultOrg = if (roleOption == UserRole.ORG_MANAGER && appUser.managedOrganizationId.isBlank()) {
                                        organizations.firstOrNull()?.id.orEmpty()
                                    } else {
                                        appUser.managedOrganizationId
                                    }
                                    onUpdateManagedUser(appUser.id, roleOption, defaultOrg, appUser.isRevoked)
                                },
                                label = { Text(roleOption.persianLabel, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("user_role_${appUser.id}_${roleOption.name}")
                            )
                        }
                    }

                    if (appUser.parsedRole == UserRole.ORG_MANAGER && organizations.isNotEmpty()) {
                        Text("انتخاب تشکل تحت مدیریت:", style = MaterialTheme.typography.labelSmall, color = DarkBrown)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            organizations.take(8).forEach { org ->
                                FilterChip(
                                    selected = appUser.managedOrganizationId == org.id,
                                    enabled = !isPrimaryUser,
                                    onClick = {
                                        onUpdateManagedUser(appUser.id, UserRole.ORG_MANAGER, org.id, appUser.isRevoked)
                                    },
                                    label = { Text(org.shortTitle.ifBlank { org.name }, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (isPrimaryOwner) {
        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = GoldAccent.copy(alpha = 0.4f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.History, contentDescription = null, tint = DarkBrown)
                    Text(
                        text = "گزارش ممیزی امنیتی مدیران (${auditLogs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onRefreshAuditLogs,
                    modifier = Modifier.testTag("refresh_audit_logs_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "بروزرسانی گزارش ممیزی", tint = DarkBrown)
                }
            }
        }
        if (auditLogs.isEmpty()) {
            item {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                    Text(
                        text = "هنوز رویدادی در گزارش ممیزی ثبت نشده است.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(auditLogs.take(40), key = { "audit_${it.id}_${it.createdAt}" }) { log ->
                val isFailure = log.result.equals("FAILURE", ignoreCase = true)
                BetmoLuxuryGlassCard(
                    shape = RoundedCornerShape(12.dp),
                    borderStroke = BorderStroke(
                        1.dp,
                        if (isFailure) MaterialTheme.colorScheme.error.copy(alpha = 0.6f) else GoldHairline
                    )
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${log.actionType} • ${log.targetType} (${log.targetId})",
                                style = MaterialTheme.typography.labelLarge,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = if (isFailure) MaterialTheme.colorScheme.errorContainer else TraditionalJade.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (isFailure) "ناموفق / مسدود" else "موفق",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isFailure) MaterialTheme.colorScheme.error else TraditionalJade,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (log.summary.isNotBlank()) {
                            Text(log.summary, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                        }
                        if (log.metadataSummary.isNotBlank()) {
                            Text(
                                text = log.metadataSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "عامل: ${log.actorUsername} (${log.actorRole}${if (log.actorId.isNotBlank()) " • ${log.actorId}" else ""}) • ${log.createdAt}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepGold
                        )
                    }
                }
            }
        }
    }
    }

    if (isOwnerOrAdmin) {
        val pendingChangeCount = identityChangeRequests.count { it.status.equals("PENDING", true) }
        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = GoldAccent.copy(alpha = 0.4f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "درخواست‌های تغییر اطلاعات هویتی و بازیابی استثنایی ($pendingChangeCount در انتظار)",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "بررسی و تأیید درخواست کاربرانی که شماره تماس یا اطلاعات هویتی ثبت‌شده آن‌ها تغییر کرده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepGold
                    )
                }
                IconButton(
                    onClick = onRefreshRecoveryAdminData,
                    modifier = Modifier.testTag("refresh_recovery_admin_data_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "بروزرسانی درخواست‌های هویتی", tint = DarkBrown)
                }
            }
        }
        if (identityChangeRequests.isEmpty()) {
            item {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                    Text(
                        text = "درخواست تغییر اطلاعات هویتی برای بررسی ثبت نشده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(identityChangeRequests, key = { "id_chg_${it.id}" }) { req ->
                var showReviewDialog by remember(req.id) { mutableStateOf<Boolean?>(null) }
                var adminNoteInput by remember(req.id) { mutableStateOf(req.adminNote) }
                val isPending = req.status.equals("PENDING", true)
                val statusLabel = when (req.status.uppercase()) {
                    "APPROVED" -> "تأیید و اعمال‌شده"
                    "REJECTED" -> "رد شده"
                    else -> "در انتظار بررسی"
                }
                val statusColor = when (req.status.uppercase()) {
                    "APPROVED" -> Color(0xFF1B8E3E)
                    "REJECTED" -> Color(0xFFC62828)
                    else -> Color(0xFF1565C0)
                }
                BetmoLuxuryGlassCard(
                    shape = RoundedCornerShape(14.dp),
                    borderStroke = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${req.requestedFirstName} ${req.requestedLastName}".trim()
                                    .ifBlank { req.claimedFullName }
                                    .ifBlank { "درخواست ${req.id}" },
                                style = MaterialTheme.typography.titleSmall,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = statusColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (req.oldPhone.isNotBlank() || req.newPhone.isNotBlank()) {
                            Text(
                                text = "شماره قبلی: ${req.oldPhone.ifBlank { "—" }}  ←  شماره جدید: ${req.newPhone.ifBlank { "—" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown
                            )
                        }
                        if (req.reason.isNotBlank()) {
                            Text(
                                text = "دلیل تغییر: ${req.reason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DeepGold
                            )
                        }
                        if (req.evidenceNote.isNotBlank()) {
                            Text(
                                text = "توضیحات کاربر: ${req.evidenceNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown
                            )
                        }
                        if (req.adminNote.isNotBlank()) {
                            Text(
                                text = "یادداشت مدیر: ${req.adminNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor
                            )
                        }
                        if (isPending) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { showReviewDialog = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF1B8E3E),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("id_change_approve_btn_${req.id}")
                                ) {
                                    Text("تأیید و اعمال", fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { showReviewDialog = false },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFC62828),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("id_change_reject_btn_${req.id}")
                                ) {
                                    Text("رد درخواست", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                showReviewDialog?.let { approve ->
                    AlertDialog(
                        onDismissRequest = { showReviewDialog = null },
                        containerColor = WarmWhite,
                        title = {
                            Text(
                                text = if (approve) "تأیید تغییر اطلاعات هویتی" else "رد درخواست تغییر هویت",
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (approve) {
                                        "با تأیید این درخواست، شماره تماس جدید بر روی حساب اصلی کاربر اعمال می‌شود و امکان بازیابی برای کاربر فعال خواهد شد."
                                    } else {
                                        "آیا از رد کردن این درخواست مطمئن هستید؟"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown
                                )
                                OutlinedTextField(
                                    value = adminNoteInput,
                                    onValueChange = { adminNoteInput = it },
                                    label = { Text("یادداشت مدیریتی (اختیاری)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    onReviewIdentityChangeRequest(req.id, approve, adminNoteInput)
                                    showReviewDialog = null
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (approve) Color(0xFF1B8E3E) else Color(0xFFC62828),
                                    contentColor = Color.White
                                )
                            ) {
                                Text(if (approve) "تأیید نهایی" else "رد نهایی")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showReviewDialog = null }) {
                                Text("انصراف", color = DarkBrown)
                            }
                        }
                    )
                }
            }
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = GoldAccent.copy(alpha = 0.4f))
            Text(
                text = "گزارش امنیتی عملیات بازیابی (${recoveryAuditLogs.size})",
                style = MaterialTheme.typography.titleMedium,
                color = DarkBrown,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "تمامی تلاش‌ها، خطاها، مسدودسازی‌های موقت و بازیابی‌های موفق بدون افشای کد ملی ثبت می‌شوند.",
                style = MaterialTheme.typography.bodySmall,
                color = DeepGold
            )
        }
        if (recoveryAuditLogs.isEmpty()) {
            item {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                    Text(
                        text = "هنوز رویدادی در گزارش بازیابی ثبت نشده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(recoveryAuditLogs.take(40), key = { "rec_audit_${it.id}" }) { log ->
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "${log.eventType} • ${log.phone.ifBlank { log.userId }}",
                            style = MaterialTheme.typography.labelLarge,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "IP: ${log.clientIp.ifBlank { "—" }} • دستگاه: ${log.deviceHint.ifBlank { "—" }} • ${log.createdAt}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepGold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddBackendAdminDialog(
    creatorRole: UserRole,
    organizations: List<OrganizationItem> = emptyList(),
    creatorTierRank: Int = if (creatorRole == UserRole.OWNER) 85 else 70,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onCreateBackendAdmin: (
        username: String,
        password: String,
        role: String,
        permissions: List<String>,
        managedOrganizationId: String,
        profile: AdminProfileDraft
    ) -> Unit
) {
    val canCreateOrgManager = creatorTierRank > 50
    val canCreateAdmin = creatorTierRank > 70
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var nationalCode by remember { mutableStateOf("") }
    var membershipCategory by remember { mutableStateOf("") }
    var displayTitle by remember { mutableStateOf("") }
    var membershipStatus by remember { mutableStateOf("ACTIVE") }
    var notes by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("Content Manager") }
    var managedOrgId by remember { mutableStateOf(organizations.firstOrNull()?.id.orEmpty()) }
    val selectedPermissions = remember {
        mutableStateListOf<String>().apply {
            addAll(SeedData.adminPermissionOptions.map { it.first })
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = WarmWhite,
                border = BorderStroke(1.2.dp, GoldAccent),
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 520.dp)
                    .heightIn(max = 700.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "افزودن مدیر جدید MOK",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("نام کاربری مدیر (حداقل ۳ کاراکتر)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_create_username_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it },
                        label = { Text("نام") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("admin_create_firstname_input")
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it },
                        label = { Text("نام خانوادگی") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("admin_create_lastname_input")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("شماره تماس") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = nationalCode,
                        onValueChange = { nationalCode = it },
                        label = { Text("کد ملی") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = membershipCategory,
                    onValueChange = { membershipCategory = it },
                    label = { Text("دسته‌بندی عضویت (مثلاً هیئت اجرایی / مدرس / دبیر تشکل)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = displayTitle,
                    onValueChange = { displayTitle = it },
                    label = { Text("عنوان نمایشی (مثلاً مدیر تشکل دانشجویی)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("رمز عبور اولیه (حداقل ۱۲ کاراکتر)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_create_password_input")
                )

                Text("نقش در سلسله‌مراتب مدیریت:", style = MaterialTheme.typography.labelLarge, color = DarkBrown)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedRole == "Content Manager",
                        enabled = creatorTierRank > 30,
                        onClick = { selectedRole = "Content Manager" },
                        label = { Text("Content Manager") },
                        modifier = Modifier.testTag("add_admin_role_chip_ContentManager")
                    )
                    FilterChip(
                        selected = selectedRole == "Org Manager",
                        enabled = canCreateOrgManager,
                        onClick = { selectedRole = "Org Manager" },
                        label = { Text("مدیر تشکل") },
                        modifier = Modifier.testTag("add_admin_role_chip_OrgManager")
                    )
                    FilterChip(
                        selected = selectedRole == "Admin",
                        enabled = canCreateAdmin,
                        onClick = { selectedRole = "Admin" },
                        label = { Text("Admin (ادمین سطح ۱)") },
                        modifier = Modifier.testTag("add_admin_role_chip_Admin")
                    )
                }

                Text(
                    text = if (canCreateAdmin) {
                        "توجه: حساب مالک (Owner) یکتا و محافظت‌شده است و امکان ساخت مالک جدید وجود ندارد."
                    } else {
                        "توجه: در سطح دسترسی ادمین سطح ۱ فقط مجاز به ایجاد مدیر تشکل یا مدیر محتوا هستید."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepGold
                )

                if (organizations.isNotEmpty()) {
                    Text("تشکل فعال / تحت مدیریت:", style = MaterialTheme.typography.labelLarge, color = DarkBrown)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = managedOrgId.isBlank(),
                            onClick = { managedOrgId = "" },
                            label = { Text("بدون تشکل خاص", style = MaterialTheme.typography.labelSmall) }
                        )
                        organizations.take(10).forEach { org ->
                            FilterChip(
                                selected = managedOrgId == org.id,
                                onClick = { managedOrgId = org.id },
                                label = { Text(org.shortTitle.ifBlank { org.name }, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                Text("وضعیت حساب و عضویت:", style = MaterialTheme.typography.labelLarge, color = DarkBrown)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ACTIVE" to "فعال", "SUSPENDED" to "معلق", "INACTIVE" to "غیرفعال").forEach { (k, label) ->
                        FilterChip(
                            selected = membershipStatus == k,
                            onClick = { membershipStatus = k },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("یادداشت مدیریتی (اختیاری)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedRole == "Content Manager" || selectedRole == "Org Manager") {
                    Text("دسترسی ماژول‌ها:", style = MaterialTheme.typography.labelLarge, color = DarkBrown)
                    SeedData.adminPermissionOptions.forEach { (key, label) ->
                        val checked = key in selectedPermissions
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedPermissions.remove(key)
                                    else selectedPermissions.add(key)
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked && key !in selectedPermissions) selectedPermissions.add(key)
                                    else if (!isChecked) selectedPermissions.remove(key)
                                }
                            )
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("انصراف", color = DeepGold)
                        }
                        Button(
                            onClick = {
                                val perms = if (selectedRole == "Content Manager" || selectedRole == "Org Manager") {
                                    selectedPermissions.toList().ifEmpty { listOf("PAGES") }
                                } else {
                                    (selectedPermissions.toList() + SeedData.adminPermissionOptions.map { it.first }.filterNot { it == "TEAM_FORUM" } + listOf("USERS")).distinct()
                                }
                                onCreateBackendAdmin(
                                    username.trim(),
                                    password,
                                    selectedRole,
                                    perms,
                                    managedOrgId,
                                    AdminProfileDraft(
                                        displayTitle = displayTitle.trim(),
                                        firstName = firstName.trim(),
                                        lastName = lastName.trim(),
                                        phone = phone.trim(),
                                        nationalCode = nationalCode.trim(),
                                        membershipCategory = membershipCategory.trim(),
                                        userLevel = selectedRole,
                                        membershipStatus = membershipStatus,
                                        notes = notes.trim()
                                    )
                                )
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
                            enabled = !isSubmitting && username.trim().length >= 3 && password.length >= 12,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("confirm_create_admin_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("ایجاد حساب")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditBackendAdminDialog(
    account: BackendAdminAccount,
    creatorRole: UserRole,
    organizations: List<OrganizationItem>,
    creatorTierRank: Int = if (creatorRole == UserRole.OWNER) 85 else 70,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onRequestRemove: (BackendAdminAccount) -> Unit = {},
    onSave: (
        targetUsername: String,
        newRole: String,
        permissions: List<String>,
        managedOrganizationId: String,
        isRevoked: Boolean,
        profile: AdminProfileDraft
    ) -> Unit
) {
    val isTargetPrimaryOwner = account.resolvedIsPrimaryOwner
    val isTargetOwner = account.parsedRole == UserRole.OWNER
    val canManageThisTarget = !isTargetPrimaryOwner &&
        (!isTargetOwner || creatorTierRank >= 100) &&
        creatorTierRank > account.resolvedTierRank
    var editedUsername by remember(account) { mutableStateOf(account.username) }
    var selectedRole by remember(account) {
        mutableStateOf(
            when (account.parsedRole) {
                UserRole.OWNER -> "Owner"
                UserRole.ADMIN -> "Admin"
                UserRole.ORG_MANAGER -> "Org Manager"
                else -> "Content Manager"
            }
        )
    }
    var displayTitle by remember(account) { mutableStateOf(account.displayTitle) }
    var firstName by remember(account) { mutableStateOf(account.firstName) }
    var lastName by remember(account) { mutableStateOf(account.lastName) }
    var phone by remember(account) { mutableStateOf(account.phone) }
    var nationalCode by remember(account) { mutableStateOf(account.nationalCode) }
    var membershipCategory by remember(account) { mutableStateOf(account.membershipCategory) }
    var userLevel by remember(account) { mutableStateOf(account.userLevel.ifBlank { account.role }) }
    var membershipStatus by remember(account) { mutableStateOf(account.resolvedAccountStatus) }
    var notes by remember(account) { mutableStateOf(account.notes) }
    var isRevoked by remember(account) { mutableStateOf(account.isRevoked) }
    var managedOrgId by remember(account) { mutableStateOf(account.managedOrganizationId) }
    val selectedPermissions = remember(account) {
        mutableStateListOf<String>().apply {
            val initialPerms = if (account.permissions.any { it.equals("ALL", true) }) {
                SeedData.adminPermissionOptions.map { it.first }
            } else {
                account.permissions
            }
            addAll(initialPerms)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = WarmWhite,
                border = BorderStroke(1.2.dp, GoldAccent),
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 520.dp)
                    .heightIn(max = 700.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "ویرایش کامل مدیر: ${account.fullName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                if (account.accountSource == "ADMIN_ACCOUNT" && !isTargetPrimaryOwner) {
                    OutlinedTextField(
                        value = editedUsername,
                        onValueChange = { editedUsername = it },
                        label = { Text("نام کاربری (در صورت تغییر، نشست‌های قبلی باطل می‌شوند)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_admin_username_input")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it },
                        label = { Text("نام") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("edit_admin_firstname_input")
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it },
                        label = { Text("نام خانوادگی") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("edit_admin_lastname_input")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("شماره تماس") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("edit_admin_phone_input")
                    )
                    OutlinedTextField(
                        value = nationalCode,
                        onValueChange = { nationalCode = it },
                        label = { Text("کد ملی") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("edit_admin_national_code_input")
                    )
                }
                OutlinedTextField(
                    value = membershipCategory,
                    onValueChange = { membershipCategory = it },
                    label = { Text("دسته‌بندی عضویت") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = userLevel,
                    onValueChange = { userLevel = it },
                    label = { Text("سطح کاربری") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = displayTitle,
                    onValueChange = { displayTitle = it },
                    label = { Text("عنوان نمایشی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("نقش و سطح مدیریتی:", style = MaterialTheme.typography.labelLarge, color = DarkBrown)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedRole == "Content Manager",
                        enabled = canManageThisTarget && creatorTierRank > 30,
                        onClick = { selectedRole = "Content Manager" },
                        label = { Text("Content Manager") },
                        modifier = Modifier.testTag("edit_admin_role_chip_ContentManager")
                    )
                    FilterChip(
                        selected = selectedRole == "Org Manager",
                        enabled = canManageThisTarget && creatorTierRank > 50,
                        onClick = { selectedRole = "Org Manager" },
                        label = { Text("مدیر تشکل") },
                        modifier = Modifier.testTag("edit_admin_role_chip_OrgManager")
                    )
                    FilterChip(
                        selected = selectedRole == "Admin",
                        enabled = canManageThisTarget && creatorTierRank > 70,
                        onClick = { selectedRole = "Admin" },
                        label = { Text("Admin") },
                        modifier = Modifier.testTag("edit_admin_role_chip_Admin")
                    )
                }
                if (isTargetOwner && !isTargetPrimaryOwner && creatorTierRank >= 100) {
                    Text(
                        text = "مالک اصلی می‌تواند سطح این حساب Owner فرعی را به Admin یا رده پایین‌تر تنزل دهد.",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepGold
                    )
                }

                if (organizations.isNotEmpty()) {
                    Text("تشکل فعال / تحت مدیریت:", style = MaterialTheme.typography.labelLarge, color = DarkBrown)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = managedOrgId.isBlank(),
                            onClick = { managedOrgId = "" },
                            label = { Text("بدون تشکل", style = MaterialTheme.typography.labelSmall) }
                        )
                        organizations.take(10).forEach { org ->
                            FilterChip(
                                selected = managedOrgId == org.id,
                                onClick = { managedOrgId = org.id },
                                label = { Text(org.shortTitle.ifBlank { org.name }, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                Text("وضعیت عضویت و فعالیت حساب:", style = MaterialTheme.typography.labelLarge, color = DarkBrown)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ACTIVE" to "فعال", "SUSPENDED" to "معلق موقت", "INACTIVE" to "غیرفعال").forEach { (k, label) ->
                        FilterChip(
                            selected = membershipStatus == k,
                            enabled = canManageThisTarget,
                            onClick = {
                                membershipStatus = k
                                isRevoked = k != "ACTIVE"
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    if (!isTargetPrimaryOwner) {
                        FilterChip(
                            selected = !isRevoked,
                            enabled = canManageThisTarget,
                            onClick = {
                                isRevoked = !isRevoked
                                membershipStatus = if (isRevoked) "INACTIVE" else "ACTIVE"
                            },
                            label = {
                                Text(
                                    if (isRevoked) "حساب غیرفعال است" else "حساب فعال است",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("یادداشت مدیریتی") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedRole == "Content Manager" || selectedRole == "Org Manager" || selectedRole == "Admin") {
                    Text("ماژول‌های مجاز:", style = MaterialTheme.typography.labelLarge, color = DarkBrown)
                    SeedData.adminPermissionOptions.forEach { (key, label) ->
                        val checked = key in selectedPermissions
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedPermissions.remove(key)
                                    else selectedPermissions.add(key)
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked && key !in selectedPermissions) selectedPermissions.add(key)
                                    else if (!isChecked) selectedPermissions.remove(key)
                                }
                            )
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                if (canManageThisTarget) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.error.copy(alpha = 0.25f))
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onRequestRemove(account)
                        },
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dialog_remove_admin_btn")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(6.dp))
                        Text("برکناری و حذف کامل مدیر", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("انصراف", color = DeepGold)
                        }
                        Button(
                            onClick = {
                                val perms = when (selectedRole) {
                                    "Content Manager", "Org Manager" -> selectedPermissions.toList().ifEmpty { listOf("PAGES") }
                                    "Admin" -> (selectedPermissions.toList() + listOf("USERS")).distinct()
                                    else -> listOf("ALL")
                                }
                                val trimmedNewUsername = editedUsername.trim()
                                onSave(
                                    account.targetIdentifier,
                                    selectedRole,
                                    perms,
                                    managedOrgId,
                                    if (isTargetPrimaryOwner) false else isRevoked,
                                    AdminProfileDraft(
                                        displayTitle = displayTitle.trim(),
                                        firstName = firstName.trim(),
                                        lastName = lastName.trim(),
                                        phone = phone.trim(),
                                        nationalCode = nationalCode.trim(),
                                        membershipCategory = membershipCategory.trim(),
                                        userLevel = userLevel.trim(),
                                        membershipStatus = membershipStatus,
                                        notes = notes.trim(),
                                        newUsername = if (
                                            account.accountSource == "ADMIN_ACCOUNT" &&
                                            trimmedNewUsername.length >= 3 &&
                                            !trimmedNewUsername.equals(account.username, ignoreCase = true)
                                        ) {
                                            trimmedNewUsername
                                        } else {
                                            ""
                                        }
                                    )
                                )
                                onDismiss()
                            },
                            enabled = !isSubmitting && (account.accountSource != "ADMIN_ACCOUNT" || editedUsername.trim().length >= 3),
                            colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("save_edit_admin_perms_btn")
                        ) {
                            Text("ذخیره تغییرات")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmRemoveAdminDialog(
    account: BackendAdminAccount,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onConfirmWithMode: ((mode: String) -> Unit)? = null,
    onConfirmRemove: (preserveUserAccount: Boolean) -> Unit = {}
) {
    var selectedMode by remember(account) { mutableStateOf("REMOVE") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = {
            Text(
                text = "تأیید برکناری یا حذف حساب مدیر",
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "آیا از عملیات روی حساب مدیر «${account.fullName}» (@${account.username}) مطمئن هستید؟",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DarkBrown,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "بلافاصله تمامی نشست‌ها و توکن‌های فعال این حساب باطل می‌شوند و گزارش ممیزی بدون حذف سوابق تاریخی ثبت خواهد شد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedMode = "REMOVE" }
                        .padding(vertical = 4.dp)
                        .testTag("remove_mode_revoke_radio"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedMode == "REMOVE",
                        onClick = { selectedMode = "REMOVE" }
                    )
                    Text(
                        text = "برکناری از سمت مدیریتی (لغو نقش مدیریت و حفظ حساب عادی در صورت وجود)",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedMode = "DELETE_ACCOUNT" }
                        .padding(vertical = 4.dp)
                        .testTag("remove_mode_delete_radio"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedMode == "DELETE_ACCOUNT",
                        onClick = { selectedMode = "DELETE_ACCOUNT" }
                    )
                    Text(
                        text = "حذف کامل حساب مدیر (در صورت وجود سابقه در دیتابیس، حذف نرم ایمن برای حفظ تاریخچه انجام می‌شود)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (onConfirmWithMode != null) {
                        onConfirmWithMode(selectedMode)
                    } else {
                        onConfirmRemove(selectedMode == "REMOVE")
                    }
                    onDismiss()
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = WarmWhite
                ),
                modifier = Modifier.testTag("confirm_remove_admin_btn")
            ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(if (selectedMode == "DELETE_ACCOUNT") "حذف حساب مدیر" else "برکناری سمت")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_remove_admin_btn")
            ) {
                Text("انصراف", color = DeepGold)
            }
        }
    )
}

@Composable
fun OwnAdminProfileDialog(
    session: PortalAuthSession,
    existingRecord: BackendAdminAccount?,
    onDismiss: () -> Unit,
    onSave: (AdminProfileDraft) -> Unit
) {
    var firstName by remember(session, existingRecord) {
        mutableStateOf(existingRecord?.firstName?.ifBlank { session.firstName } ?: session.firstName)
    }
    var lastName by remember(session, existingRecord) {
        mutableStateOf(existingRecord?.lastName?.ifBlank { session.lastName } ?: session.lastName)
    }
    var displayTitle by remember(session, existingRecord) {
        mutableStateOf(existingRecord?.displayTitle?.ifBlank { session.displayTitle } ?: session.displayTitle)
    }
    var phone by remember(session, existingRecord) {
        mutableStateOf(existingRecord?.phone?.ifBlank { session.phone } ?: session.phone)
    }
    var nationalCode by remember(existingRecord) { mutableStateOf(existingRecord?.nationalCode.orEmpty()) }
    var membershipCategory by remember(existingRecord) { mutableStateOf(existingRecord?.membershipCategory.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = {
            Text("ویرایش اطلاعات پروفایل مدیریت", color = DarkBrown, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "شناسه کاربری: ${session.username.ifBlank { session.phone }} • نقش: ${session.roleLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = DeepGold
                )
                OutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it },
                    label = { Text("نام") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it },
                    label = { Text("نام خانوادگی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = displayTitle,
                    onValueChange = { displayTitle = it },
                    label = { Text("عنوان نمایشی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("شماره تماس") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nationalCode,
                    onValueChange = { nationalCode = it },
                    label = { Text("کد ملی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = membershipCategory,
                    onValueChange = { membershipCategory = it },
                    label = { Text("دسته‌بندی عضویت") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        AdminProfileDraft(
                            displayTitle = displayTitle.trim(),
                            firstName = firstName.trim(),
                            lastName = lastName.trim(),
                            phone = phone.trim(),
                            nationalCode = nationalCode.trim(),
                            membershipCategory = membershipCategory.trim()
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
                modifier = Modifier.testTag("save_own_admin_profile_btn")
            ) {
                Text("ذخیره پروفایل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = DeepGold) }
        }
    )
}

@Composable
fun AdminAccountDetailsDialog(
    payload: AdminAuthClient.AdminDetailsPayload?,
    fallbackAccount: BackendAdminAccount,
    isLoading: Boolean,
    organizations: List<OrganizationItem> = emptyList(),
    onDismiss: () -> Unit
) {
    val admin = payload?.admin ?: fallbackAccount
    val orgName = organizations.firstOrNull { it.id == admin.managedOrganizationId }?.name
        ?: admin.managedOrganizationId
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = {
            Text(
                text = "جزئیات کامل حساب مدیر",
                color = DarkBrown,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("admin_account_details_dialog"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isLoading && payload == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = DeepGold)
                    }
                }
                Text(
                    text = "${admin.fullName} (@${admin.username})",
                    style = MaterialTheme.typography.titleMedium,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
                )
                val roleDisplay = when {
                    admin.resolvedIsPrimaryOwner -> "مالک اصلی سیستم (رتبه ۱۰۰)"
                    admin.parsedRole == UserRole.OWNER -> "مالک فرعی (رتبه ۸۵)"
                    else -> "${admin.parsedRole.persianLabel} (رتبه ${admin.resolvedTierRank})"
                }
                Text("نقش و رتبه: $roleDisplay", style = MaterialTheme.typography.bodySmall, color = DeepGold)
                Text("وضعیت حساب: ${admin.resolvedAccountStatusPersian}", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                if (admin.id.isNotBlank()) {
                    Text("شناسه پایدار: ${admin.id}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (admin.phone.isNotBlank()) {
                    Text("شماره تماس: ${admin.phone}", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                }
                if (admin.nationalCode.isNotBlank()) {
                    Text("کد ملی: ${admin.nationalCode}", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                }
                if (orgName.isNotBlank()) {
                    Text("تشکل تحت مدیریت: $orgName", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                }
                if (admin.membershipCategory.isNotBlank()) {
                    Text("دسته‌بندی عضویت: ${admin.membershipCategory}", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                }
                if (admin.suspendedReason.isNotBlank()) {
                    Text("علت تعلیق: ${admin.suspendedReason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (admin.permissions.isNotEmpty()) {
                    Text(
                        text = "مجوزهای دسترسی: ${admin.permissions.joinToString("، ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown
                    )
                }
                if (admin.createdAt.isNotBlank()) {
                    Text("زمان ایجاد: ${admin.createdAt}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (admin.updatedAt.isNotBlank()) {
                    Text("آخرین بروزرسانی: ${admin.updatedAt}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (payload != null) {
                    HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                    Text(
                        text = "وابستگی‌های دیتابیس (تیکت‌ها: ${payload.ticketsCount} • درخواست‌ها: ${payload.requestsCount} • پیام‌ها: ${payload.messagesCount})",
                        style = MaterialTheme.typography.labelMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (payload.totalDependencies > 0) {
                            "به دلیل وجود ${payload.totalDependencies} سابقه مرتبط، هنگام حذف کامل از روش Soft Delete برای حفظ تاریخچه استفاده می‌شود."
                        } else {
                            "وابستگی فعالی یافت نشد؛ حذف فیزیکی بدون آسیب به سوابق امکان‌پذیر است."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepGold
                    )
                    if (payload.recentAuditLogs.isNotEmpty()) {
                        HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                        Text("آخرین رویدادهای ممیزی مرتبط:", style = MaterialTheme.typography.labelMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                        payload.recentAuditLogs.take(5).forEach { log ->
                            Text(
                                text = "• ${log.actionType} (${log.result}) • ${log.summary.ifBlank { log.createdAt }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن", color = DarkBrown, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun ResetAdminPasswordDialog(
    account: BackendAdminAccount,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onSubmit: (newPassword: String, confirmPassword: String, requirePasswordChange: Boolean) -> Unit
) {
    var newPassword by remember(account) { mutableStateOf("") }
    var confirmPassword by remember(account) { mutableStateOf("") }
    var requireChange by remember(account) { mutableStateOf(true) }
    val tooShort = newPassword.isNotEmpty() && newPassword.length < 12
    val mismatch = confirmPassword.isNotEmpty() && newPassword != confirmPassword

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = WarmWhite,
                border = BorderStroke(1.2.dp, GoldAccent),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 480.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(18.dp)
                        .testTag("reset_admin_password_dialog"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "تعیین و بازنشانی رمز مدیر: ${account.fullName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "رمز قبلی هرگز نمایش داده نمی‌شود و رمز جدید به‌صورت رمزنگاری‌شده ذخیره می‌گردد. با تأیید این عملیات، تمام نشست‌های فعال (@${account.username}) فوراً باطل می‌شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("رمز عبور جدید (حداقل ۱۲ کاراکتر)") },
                        singleLine = true,
                        isError = tooShort,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_admin_new_password_input")
                    )
                    if (tooShort) {
                        Text(
                            text = "رمز عبور باید حداقل ۱۲ کاراکتر باشد.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("تکرار رمز عبور جدید") },
                        singleLine = true,
                        isError = mismatch,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_admin_confirm_password_input")
                    )
                    if (mismatch) {
                        Text(
                            text = "رمز عبور و تکرار آن مطابقت ندارند.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { requireChange = !requireChange }
                            .testTag("reset_admin_require_change_checkbox"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = requireChange,
                            onCheckedChange = { requireChange = it }
                        )
                        Text(
                            text = "الزام به تغییر رمز در اولین ورود بعدی مدیر",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("انصراف", color = DeepGold)
                        }
                        Button(
                            onClick = {
                                onSubmit(newPassword, confirmPassword, requireChange)
                                onDismiss()
                            },
                            enabled = !isSubmitting && newPassword.length >= 12 && newPassword == confirmPassword,
                            colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("confirm_reset_admin_password_btn")
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("ثبت رمز و ابطال نشست‌ها")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmSuspendAdminDialog(
    account: BackendAdminAccount,
    suspend: Boolean,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit
) {
    var reason by remember(account, suspend) { mutableStateOf("") }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = WarmWhite,
                border = BorderStroke(1.2.dp, GoldAccent),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(18.dp)
                        .testTag("confirm_suspend_admin_dialog"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (suspend) "تعلیق موقت حساب مدیر" else "رفع تعلیق و فعال‌سازی مجدد",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (suspend) MaterialTheme.colorScheme.error else TraditionalJade,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (suspend) {
                            "آیا مطمئن هستید که می‌خواهید حساب «${account.fullName}» (@${account.username}) را موقتاً تعلیق کنید؟ تمام نشست‌های فعلی این مدیر فوراً باطل می‌شوند."
                        } else {
                            "حساب «${account.fullName}» (@${account.username}) مجدداً فعال شده و امکان ورود به پنل مدیریت را خواهد داشت."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown
                    )
                    if (suspend) {
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it },
                            label = { Text("دلیل تعلیق (اختیاری)") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("suspend_admin_reason_input")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("انصراف", color = DeepGold)
                        }
                        Button(
                            onClick = {
                                onConfirm(reason.trim())
                                onDismiss()
                            },
                            enabled = !isSubmitting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (suspend) MaterialTheme.colorScheme.error else TraditionalJade,
                                contentColor = WarmWhite
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("confirm_suspend_admin_btn")
                        ) {
                            Text(if (suspend) "تأیید تعلیق" else "تأیید فعال‌سازی")
                        }
                    }
                }
            }
        }
    }
}

