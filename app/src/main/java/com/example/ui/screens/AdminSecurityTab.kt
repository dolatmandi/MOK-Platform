package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminSecuritySession
import com.example.data.model.AppUser
import com.example.data.model.BackendAdminAccount
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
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
    onEditBackendAdmin: (BackendAdminAccount) -> Unit = {},
    onRevokeOrRestoreAdmin: (account: BackendAdminAccount, revoke: Boolean) -> Unit = { _, _ -> },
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
    onRefreshAuditLogs: () -> Unit = {}
) {
    val isOwner = portalSession.role == UserRole.OWNER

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

    if (!isOwner) {
        item {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                Text(
                    text = "شما مجوز دسترسی به این بخش را ندارید.\nمدیریت مدیران، سطوح دسترسی و گزارش‌های امنیتی فقط توسط مالک (Owner) قابل انجام است.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DarkBrown,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
        return
    }

    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onOpenAddAdminDialog,
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("add_admin_account_button")
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null, tint = GoldLight)
                Spacer(Modifier.width(8.dp))
                Text("افزودن مدیر / مدیر تشکل جدید")
            }
            IconButton(
                onClick = onRefreshAdmins,
                modifier = Modifier.testTag("refresh_admins_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "بروزرسانی فهرست مدیران", tint = DarkBrown)
            }
        }
    }

    item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "سلسله‌مراتب مدیران (Owner / Admin / مدیر تشکل / Content Manager)",
                style = MaterialTheme.typography.titleMedium,
                color = DarkBrown,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isOwner) {
                    "مالک (Owner) می‌تواند حساب‌های مدیر محتوا، مدیر تشکل و ادمین را بسازد، دسترسی ماژول‌ها را تغییر دهد یا لغو/بازیابی کند."
                } else {
                    "شما می‌توانید تنها مدیران زیرمجموعه خود (Content Manager) را مدیریت کنید؛ ارتقا به Owner یا Admin مجاز نیست."
                },
                style = MaterialTheme.typography.bodySmall,
                color = DeepGold
            )
        }
    }

    if (backendAdmins.isEmpty()) {
        item {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                Text(
                    text = "فهرست حساب‌های مدیریتی دریافت نشد یا فقط حساب فعلی شما فعال است.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    } else {
        items(backendAdmins, key = { it.username }) { account ->
            val isTargetOwner = account.parsedRole == UserRole.OWNER
            val isSelf = account.username.equals(portalSession.username, ignoreCase = true)
            val canModifyAccount = isOwner || (!isTargetOwner && account.parsedRole == UserRole.EDITOR)
            val orgName = organizations.firstOrNull { it.id == account.managedOrganizationId }?.name
                ?: account.managedOrganizationId

            BetmoLuxuryGlassCard(
                shape = RoundedCornerShape(16.dp),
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
                                    append(account.username)
                                    if (account.displayTitle.isNotBlank()) append(" (${account.displayTitle})")
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = buildString {
                                    append(account.parsedRole.persianLabel)
                                    if (orgName.isNotBlank()) append(" • تشکل: $orgName")
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepGold
                            )
                        }

                        if (account.isRevoked) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "لغو شده",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        } else if (isTargetOwner) {
                            Surface(
                                color = GoldLight.copy(alpha = 0.30f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, GoldAccent)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Shield, contentDescription = null, tint = DarkBrown)
                                    Text(
                                        text = if (isSelf) "مالک فعال" else "Owner",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DarkBrown,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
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

                    if (account.permissions.isNotEmpty()) {
                        Text(
                            text = "دسترسی‌ها: ${account.permissions.joinToString("، ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val roleChoices = listOf(
                        UserRole.EDITOR to "Content Manager",
                        UserRole.ORG_MANAGER to "Org Manager",
                        UserRole.ADMIN to "Admin",
                        UserRole.OWNER to "Owner"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        roleChoices.forEach { (roleEnum, backendRole) ->
                            val chipEnabled = canModifyAccount &&
                                !(isSelf && isTargetOwner && roleEnum != UserRole.OWNER) &&
                                (isOwner || roleEnum == UserRole.EDITOR)
                            FilterChip(
                                selected = account.parsedRole == roleEnum,
                                enabled = chipEnabled,
                                onClick = {
                                    if (account.parsedRole != roleEnum) {
                                        val defaultPerms = when (roleEnum) {
                                            UserRole.EDITOR -> SeedData.adminPermissionOptions.map { it.first }
                                            UserRole.ORG_MANAGER -> listOf("PAGES", "MEDIA", "EVENTS", "REQUESTS", "CHAIRS", "TIMERS")
                                            else -> listOf("ALL")
                                        }
                                        onUpdateBackendAdminRole(
                                            account.username,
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

                    if (canModifyAccount && !isSelf) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onEditBackendAdmin(account) },
                                border = BorderStroke(1.dp, GoldAccent),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("edit_admin_perms_btn_${account.username}")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = DarkBrown)
                                Spacer(Modifier.width(4.dp))
                                Text("ویرایش دسترسی‌ها", color = DarkBrown, style = MaterialTheme.typography.labelMedium)
                            }
                            if (!isTargetOwner) {
                                OutlinedButton(
                                    onClick = { onRevokeOrRestoreAdmin(account, !account.isRevoked) },
                                    border = BorderStroke(
                                        1.dp,
                                        if (account.isRevoked) TraditionalJade else MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("revoke_admin_btn_${account.username}")
                                ) {
                                    Icon(
                                        imageVector = if (account.isRevoked) Icons.Default.CheckCircle else Icons.Default.Block,
                                        contentDescription = null,
                                        tint = if (account.isRevoked) TraditionalJade else MaterialTheme.colorScheme.error
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (account.isRevoked) "بازیابی دسترسی" else "لغو دسترسی",
                                        color = if (account.isRevoked) TraditionalJade else MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (managedUsers.isNotEmpty() && isOwner) {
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
        items(managedUsers, key = { "sec_user_${it.id}" }) { appUser ->
            val currentOrgName = organizations.firstOrNull { it.id == appUser.managedOrganizationId }?.shortTitle.orEmpty()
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
                            modifier = Modifier.testTag("toggle_user_revoke_${appUser.id}")
                        ) {
                            Text(
                                text = if (appUser.isRevoked) "رفع لغو" else "لغو دسترسی",
                                color = if (appUser.isRevoked) TraditionalJade else MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    val sixRoles = listOf(
                        UserRole.GUEST,
                        UserRole.USER,
                        UserRole.STUDENT,
                        UserRole.AMBASSADOR,
                        UserRole.ORG_MANAGER,
                        UserRole.OWNER
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        sixRoles.forEach { roleOption ->
                            FilterChip(
                                selected = appUser.parsedRole == roleOption,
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

    if (isOwner) {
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
                        text = "گزارش ممیزی تغییرات مدیران (${auditLogs.size})",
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
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "${log.actionType} • ${log.targetType} (${log.targetId})",
                            style = MaterialTheme.typography.labelLarge,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        if (log.summary.isNotBlank()) {
                            Text(log.summary, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                        }
                        Text(
                            text = "توسط: ${log.actorUsername} (${log.actorRole}) • ${log.createdAt}",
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
    onDismiss: () -> Unit,
    onCreateBackendAdmin: (
        username: String,
        password: String,
        role: String,
        permissions: List<String>,
        managedOrganizationId: String,
        displayTitle: String
    ) -> Unit
) {
    val isOwner = creatorRole == UserRole.OWNER
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayTitle by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("Content Manager") }
    var managedOrgId by remember { mutableStateOf(organizations.firstOrNull()?.id.orEmpty()) }
    val selectedPermissions = remember {
        mutableStateListOf<String>().apply {
            addAll(SeedData.adminPermissionOptions.map { it.first })
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = {
            Text(
                text = "افزودن حساب مدیریتی MOK",
                color = DarkBrown,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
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
                        onClick = { selectedRole = "Content Manager" },
                        label = { Text("Content Manager") }
                    )
                    FilterChip(
                        selected = selectedRole == "Org Manager",
                        enabled = isOwner,
                        onClick = { selectedRole = "Org Manager" },
                        label = { Text("مدیر تشکل") }
                    )
                    FilterChip(
                        selected = selectedRole == "Admin",
                        enabled = isOwner,
                        onClick = { selectedRole = "Admin" },
                        label = { Text("Admin") }
                    )
                    FilterChip(
                        selected = selectedRole == "Owner",
                        enabled = isOwner,
                        onClick = { selectedRole = "Owner" },
                        label = { Text("Owner") }
                    )
                }

                if (!isOwner) {
                    Text(
                        text = "توجه: فقط حساب Owner می‌تواند نقش مدیر تشکل، Admin یا Owner ایجاد کند.",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepGold
                    )
                }

                if (selectedRole == "Org Manager" && organizations.isNotEmpty()) {
                    Text("تشکل تحت مدیریت:", style = MaterialTheme.typography.labelLarge, color = DarkBrown)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        organizations.take(10).forEach { org ->
                            FilterChip(
                                selected = managedOrgId == org.id,
                                onClick = { managedOrgId = org.id },
                                label = { Text(org.shortTitle.ifBlank { org.name }, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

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
        },
        confirmButton = {
            Button(
                onClick = {
                    val perms = if (selectedRole == "Content Manager" || selectedRole == "Org Manager") {
                        selectedPermissions.toList().ifEmpty { listOf("PAGES") }
                    } else {
                        listOf("ALL")
                    }
                    onCreateBackendAdmin(
                        username.trim(),
                        password,
                        selectedRole,
                        perms,
                        if (selectedRole == "Org Manager") managedOrgId else "",
                        displayTitle.trim()
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
                enabled = username.trim().length >= 3 && password.length >= 12
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("ایجاد حساب")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = DeepGold)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditBackendAdminDialog(
    account: BackendAdminAccount,
    creatorRole: UserRole,
    organizations: List<OrganizationItem>,
    onDismiss: () -> Unit,
    onSave: (
        targetUsername: String,
        newRole: String,
        permissions: List<String>,
        managedOrganizationId: String,
        displayTitle: String
    ) -> Unit
) {
    val isOwner = creatorRole == UserRole.OWNER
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
    var managedOrgId by remember(account) {
        mutableStateOf(account.managedOrganizationId.ifBlank { organizations.firstOrNull()?.id.orEmpty() })
    }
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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhite,
        title = {
            Text(
                text = "ویرایش دسترسی‌های ${account.username}",
                color = DarkBrown,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = displayTitle,
                    onValueChange = { displayTitle = it },
                    label = { Text("عنوان نمایشی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("نقش مدیر:", style = MaterialTheme.typography.labelLarge, color = DarkBrown)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedRole == "Content Manager",
                        onClick = { selectedRole = "Content Manager" },
                        label = { Text("Content Manager") }
                    )
                    FilterChip(
                        selected = selectedRole == "Org Manager",
                        enabled = isOwner,
                        onClick = { selectedRole = "Org Manager" },
                        label = { Text("مدیر تشکل") }
                    )
                    FilterChip(
                        selected = selectedRole == "Admin",
                        enabled = isOwner,
                        onClick = { selectedRole = "Admin" },
                        label = { Text("Admin") }
                    )
                }
                if (selectedRole == "Org Manager" && organizations.isNotEmpty()) {
                    Text("تشکل تحت مدیریت:", style = MaterialTheme.typography.labelLarge, color = DarkBrown)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        organizations.take(10).forEach { org ->
                            FilterChip(
                                selected = managedOrgId == org.id,
                                onClick = { managedOrgId = org.id },
                                label = { Text(org.shortTitle.ifBlank { org.name }, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                if (selectedRole == "Content Manager" || selectedRole == "Org Manager") {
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val perms = if (selectedRole == "Content Manager" || selectedRole == "Org Manager") {
                        selectedPermissions.toList().ifEmpty { listOf("PAGES") }
                    } else {
                        listOf("ALL")
                    }
                    onSave(
                        account.username,
                        selectedRole,
                        perms,
                        if (selectedRole == "Org Manager") managedOrgId else "",
                        displayTitle.trim()
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
                modifier = Modifier.testTag("save_edit_admin_perms_btn")
            ) {
                Text("ذخیره دسترسی‌ها")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = DeepGold) }
        }
    )
}
