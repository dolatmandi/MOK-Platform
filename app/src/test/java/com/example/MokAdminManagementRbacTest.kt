package com.example

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.auth.AdminAuthClient
import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminSecuritySession
import com.example.data.model.AuthAudience
import com.example.data.model.BackendAdminAccount
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.UserRole
import com.example.ui.screens.AddBackendAdminDialog
import com.example.ui.screens.AdminAccountDetailsDialog
import com.example.ui.screens.AdminProfileDraft
import com.example.ui.screens.ConfirmRemoveAdminDialog
import com.example.ui.screens.ConfirmSuspendAdminDialog
import com.example.ui.screens.EditBackendAdminDialog
import com.example.ui.screens.ResetAdminPasswordDialog
import com.example.ui.screens.adminSecurityAndUsersSection
import com.example.ui.theme.BetmoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class MokAdminManagementRbacTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun primaryOwnerSession() = PortalAuthSession(
        authenticated = true,
        audience = AuthAudience.ADMIN,
        userId = "owner_primary_admin",
        username = "admin",
        displayName = "soheildolatmandi",
        firstName = "soheildolatmandi",
        phone = "09189282867",
        role = UserRole.OWNER,
        permissions = listOf("ALL"),
        isPrimaryOwner = true,
        adminTier = 100
    )

    private fun primaryOwnerAccount() = BackendAdminAccount(
        id = "owner_primary_admin",
        username = "admin",
        role = "Owner",
        permissions = listOf("ALL"),
        mustChangePassword = false,
        firstName = "soheildolatmandi",
        phone = "09189282867",
        isPrimaryOwner = true,
        adminTier = 100,
        accountStatus = "ACTIVE"
    )

    private fun secondaryOwnerAccount() = BackendAdminAccount(
        id = "adm_sub_owner",
        username = "sub_owner",
        role = "Owner",
        permissions = listOf("ALL"),
        mustChangePassword = false,
        firstName = "مالک",
        lastName = "فرعی",
        phone = "09120001122",
        isPrimaryOwner = false,
        adminTier = 85,
        accountStatus = "ACTIVE"
    )

    @Test
    fun primaryOwner_hierarchyRules_subordinateSecondaryOwnerAndProtectPrimary() {
        val primary = primaryOwnerSession()
        val secondarySession = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            userId = "adm_sub_owner",
            username = "sub_owner",
            role = UserRole.OWNER,
            permissions = listOf("ALL"),
            isPrimaryOwner = false,
            adminTier = 85
        )
        val tier1AdminSession = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            userId = "adm_t1",
            username = "tier1",
            role = UserRole.ADMIN,
            permissions = listOf("USERS", "PAGES"),
            isPrimaryOwner = false,
            adminTier = 70
        )
        val scopedEventsAdmin = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            userId = "adm_events",
            username = "events_only",
            role = UserRole.ADMIN,
            permissions = listOf("EVENTS"),
            isPrimaryOwner = false,
            adminTier = 70
        )

        assertTrue(primary.resolvedIsPrimaryOwner)
        assertEquals(100, primary.resolvedAdminTierRank)
        assertFalse(secondarySession.resolvedIsPrimaryOwner)
        assertEquals(85, secondarySession.resolvedAdminTierRank)
        assertTrue(tier1AdminSession.canAccessAdminManagement)
        assertFalse(scopedEventsAdmin.canAccessAdminManagement)

        val primaryAcct = primaryOwnerAccount()
        val secondaryAcct = secondaryOwnerAccount()
        val editorAcct = BackendAdminAccount(
            id = "adm_editor",
            username = "editor1",
            role = "Content Manager",
            permissions = listOf("PAGES"),
            mustChangePassword = false,
            adminTier = 30
        )

        assertFalse(primaryAcct.canActorManage(primary))
        assertFalse(primaryAcct.canActorManage(secondarySession))
        assertTrue(secondaryAcct.canActorManage(primary))
        assertFalse(secondaryAcct.canActorManage(tier1AdminSession))
        assertTrue(editorAcct.canActorManage(tier1AdminSession))
    }

    @Test
    fun primaryOwnerView_protectsPrimaryOwnerAndAllowsManagingSecondaryOwner() {
        val primary = primaryOwnerSession()
        var resetTarget = ""
        var detailsTarget = ""

        composeRule.setContent {
            BetmoTheme {
                LazyColumn(modifier = Modifier.testTag("admin_sec_test_list")) {
                    adminSecurityAndUsersSection(
                        portalSession = primary,
                        adminSession = AdminSecuritySession(authenticated = true, username = "admin"),
                        backendAdmins = listOf(primaryOwnerAccount(), secondaryOwnerAccount()),
                        auditLogs = listOf(
                            AdminAuditLog(
                                id = "log_1",
                                actorId = "owner_primary_admin",
                                actorUsername = "admin",
                                actorRole = "Owner",
                                actionType = "ADMIN_PASSWORD_RESET",
                                targetType = "ADMIN",
                                targetId = "editor1",
                                result = "SUCCESS",
                                summary = "بازنشانی رمز",
                                metadataSummary = "target=editor1",
                                createdAt = "2026-01-01T10:00:00Z"
                            )
                        ),
                        onLogoutAllSessions = {},
                        onSignOutAdmin = {},
                        onRefreshAdmins = {},
                        onOpenAddAdminDialog = {},
                        onUpdateBackendAdminRole = { _, _, _, _, _ -> },
                        onViewAdminDetails = { detailsTarget = it.username },
                        onOpenResetPassword = { resetTarget = it.username }
                    )
                }
            }
        }

        // Primary Owner must NEVER expose destructive/edit controls on itself
        composeRule.onNodeWithTag("edit_admin_perms_btn_admin").assertDoesNotExist()
        composeRule.onNodeWithTag("reset_admin_password_btn_admin").assertDoesNotExist()
        composeRule.onNodeWithTag("suspend_admin_btn_admin").assertDoesNotExist()
        composeRule.onNodeWithTag("revoke_admin_btn_admin").assertDoesNotExist()
        composeRule.onNodeWithTag("remove_admin_btn_admin").assertDoesNotExist()

        // Secondary Owner MUST be manageable by Primary Owner
        composeRule.onNodeWithTag("admin_details_btn_sub_owner").assertIsDisplayed().performClick()
        assertEquals("sub_owner", detailsTarget)
        composeRule.onNodeWithTag("edit_admin_perms_btn_sub_owner").assertIsDisplayed()
        composeRule.onNodeWithTag("reset_admin_password_btn_sub_owner").assertIsDisplayed().performClick()
        assertEquals("sub_owner", resetTarget)
        composeRule.onNodeWithTag("suspend_admin_btn_sub_owner").assertIsDisplayed()
        composeRule.onNodeWithTag("remove_admin_btn_sub_owner").assertIsDisplayed()

        // Audit logs section visible for Primary Owner after scrolling LazyColumn
        composeRule.onNodeWithTag("admin_sec_test_list")
            .performScrollToNode(hasTestTag("refresh_audit_logs_button"))
        composeRule.onNodeWithTag("refresh_audit_logs_button").assertIsDisplayed()
    }

    @Test
    fun tier1AdminView_hidesAuditLogs_andDisablesEqualOrHigherRoleCreation() {
        val tier1 = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            userId = "adm_t1",
            username = "tier1",
            role = UserRole.ADMIN,
            permissions = listOf("USERS", "PAGES"),
            isPrimaryOwner = false,
            adminTier = 70
        )

        composeRule.setContent {
            BetmoTheme {
                LazyColumn {
                    adminSecurityAndUsersSection(
                        portalSession = tier1,
                        adminSession = AdminSecuritySession(authenticated = true, username = "tier1"),
                        backendAdmins = listOf(
                            BackendAdminAccount(
                                id = "adm_mgr",
                                username = "org_mgr",
                                role = "Org Manager",
                                permissions = listOf("PAGES"),
                                mustChangePassword = false,
                                adminTier = 50
                            )
                        ),
                        onLogoutAllSessions = {},
                        onSignOutAdmin = {},
                        onRefreshAdmins = {},
                        onOpenAddAdminDialog = {},
                        onUpdateBackendAdminRole = { _, _, _, _, _ -> }
                    )
                }
            }
        }

        // Audit log section is restricted to Primary Owner
        composeRule.onNodeWithTag("refresh_audit_logs_button").assertDoesNotExist()
        // Tier-1 Admin can manage Org Manager, and Content Manager chip is enabled, Admin chip disabled
        composeRule.onNodeWithTag("edit_admin_perms_btn_org_mgr").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_role_chip_org_mgr_ADMIN").assertIsNotEnabled()
        composeRule.onNodeWithTag("admin_role_chip_org_mgr_EDITOR").assertIsEnabled()
    }

    @Test
    fun addAdminDialog_disallowsCreatingOwner_andEnforcesTierHierarchy() {
        composeRule.setContent {
            BetmoTheme {
                AddBackendAdminDialog(
                    creatorRole = UserRole.ADMIN,
                    creatorTierRank = 70,
                    onDismiss = {},
                    onCreateBackendAdmin = { _, _, _, _, _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("add_admin_role_chip_Admin").assertIsNotEnabled()
        composeRule.onNodeWithTag("add_admin_role_chip_OrgManager").assertIsEnabled()
        composeRule.onNodeWithTag("add_admin_role_chip_ContentManager").assertIsEnabled()
        composeRule.onNodeWithText("Owner").assertDoesNotExist()
    }

    @Test
    fun resetPasswordDialog_enforces12CharsAndMatch_andSubmits() {
        var submittedPass = ""
        var submittedRequireChange = false
        val target = BackendAdminAccount(
            id = "adm_2",
            username = "staff_admin",
            role = "Content Manager",
            permissions = listOf("PAGES"),
            mustChangePassword = false
        )

        composeRule.setContent {
            BetmoTheme {
                ResetAdminPasswordDialog(
                    account = target,
                    onDismiss = {},
                    onSubmit = { pass, _, req ->
                        submittedPass = pass
                        submittedRequireChange = req
                    }
                )
            }
        }

        composeRule.onNodeWithTag("confirm_reset_admin_password_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("reset_admin_new_password_input").performTextInput("ShortPass1")
        composeRule.onNodeWithTag("reset_admin_confirm_password_input").performTextInput("ShortPass1")
        composeRule.onNodeWithTag("confirm_reset_admin_password_btn").assertIsNotEnabled()

        composeRule.onNodeWithTag("reset_admin_new_password_input").performTextClearance()
        composeRule.onNodeWithTag("reset_admin_confirm_password_input").performTextClearance()
        composeRule.onNodeWithTag("reset_admin_new_password_input").performTextInput("ValidStrongPass#2026")
        composeRule.onNodeWithTag("reset_admin_confirm_password_input").performTextInput("ValidStrongPass#2026")
        composeRule.onNodeWithTag("confirm_reset_admin_password_btn")
            .assertIsEnabled()
            .performClick()

        assertEquals("ValidStrongPass#2026", submittedPass)
        assertTrue(submittedRequireChange)
    }

    @Test
    fun editAdminDialog_forwardsNewUsername() {
        var savedNewUsername = ""
        val target = BackendAdminAccount(
            id = "adm_edit",
            username = "old_mgr",
            role = "Content Manager",
            permissions = listOf("PAGES"),
            mustChangePassword = false,
            accountSource = "ADMIN_ACCOUNT",
            adminTier = 30
        )

        composeRule.setContent {
            BetmoTheme {
                EditBackendAdminDialog(
                    account = target,
                    creatorRole = UserRole.OWNER,
                    creatorTierRank = 100,
                    organizations = emptyList(),
                    onDismiss = {},
                    onSave = { _, _, _, _, _, draft: AdminProfileDraft ->
                        savedNewUsername = draft.newUsername
                    }
                )
            }
        }
        composeRule.onNodeWithTag("edit_admin_username_input").performTextClearance()
        composeRule.onNodeWithTag("edit_admin_username_input").performTextInput("renamed_mgr")
        composeRule.onNodeWithTag("save_edit_admin_perms_btn").performClick()
        assertEquals("renamed_mgr", savedNewUsername)
    }

    @Test
    fun removeAdminDialog_supportsDeleteAccountMode() {
        var removeMode = ""
        val target = BackendAdminAccount(
            id = "adm_del",
            username = "old_mgr",
            role = "Content Manager",
            permissions = listOf("PAGES"),
            mustChangePassword = false
        )

        composeRule.setContent {
            BetmoTheme {
                ConfirmRemoveAdminDialog(
                    account = target,
                    onDismiss = {},
                    onConfirmWithMode = { removeMode = it }
                )
            }
        }
        composeRule.onNodeWithTag("remove_mode_delete_radio").performClick()
        composeRule.onNodeWithTag("confirm_remove_admin_btn").performClick()
        assertEquals("DELETE_ACCOUNT", removeMode)
    }

    @Test
    fun suspendAdminDialog_passesOptionalReason() {
        var suspendReason = ""
        val target = BackendAdminAccount(
            id = "adm_susp",
            username = "old_mgr",
            role = "Content Manager",
            permissions = listOf("PAGES"),
            mustChangePassword = false
        )

        composeRule.setContent {
            BetmoTheme {
                ConfirmSuspendAdminDialog(
                    account = target,
                    suspend = true,
                    onDismiss = {},
                    onConfirm = { suspendReason = it }
                )
            }
        }
        composeRule.onNodeWithTag("suspend_admin_reason_input").performTextInput("بررسی امنیتی")
        composeRule.onNodeWithTag("confirm_suspend_admin_btn").performClick()
        assertEquals("بررسی امنیتی", suspendReason)
    }

    @Test
    fun adminDetailsDialog_rendersDependencySummaryAndAuditLogs() {
        val target = BackendAdminAccount(
            id = "adm_det",
            username = "old_mgr",
            role = "Content Manager",
            permissions = listOf("PAGES"),
            mustChangePassword = false
        )

        composeRule.setContent {
            BetmoTheme {
                AdminAccountDetailsDialog(
                    payload = AdminAuthClient.AdminDetailsPayload(
                        admin = target,
                        ticketsCount = 3,
                        requestsCount = 2,
                        messagesCount = 1,
                        totalDependencies = 6,
                        recentAuditLogs = listOf(
                            AdminAuditLog(
                                id = "a1",
                                actionType = "ADMIN_CREATED",
                                result = "SUCCESS",
                                summary = "ایجاد حساب"
                            )
                        )
                    ),
                    fallbackAccount = target,
                    isLoading = false,
                    organizations = listOf(OrganizationItem(id = "o1", name = "سازمان ۱")),
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithTag("admin_account_details_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("• ADMIN_CREATED (SUCCESS) • ایجاد حساب").assertIsDisplayed()
    }

    @Test
    fun backendAdminAccount_targetIdentifierAndMatchesIdentifier_handleIdUsernameAndNormalizedPhone() {
        val account = BackendAdminAccount(
            id = "adm_stable_42",
            linkedUserId = "usr_linked_42",
            username = "old_mgr",
            publicUsername = "pub_mgr",
            phone = "09123334455",
            role = "Content Manager",
            permissions = listOf("PAGES"),
            mustChangePassword = false
        )
        assertEquals("adm_stable_42", account.targetIdentifier)
        assertTrue(account.matchesIdentifier("adm_stable_42"))
        assertTrue(account.matchesIdentifier("usr_linked_42"))
        assertTrue(account.matchesIdentifier("@old_mgr"))
        assertTrue(account.matchesIdentifier("pub_mgr"))
        assertTrue(account.matchesIdentifier("+989123334455"))
        assertFalse(account.matchesIdentifier("other_admin"))

        val fallbackOnlyPhone = BackendAdminAccount(
            id = "",
            linkedUserId = "",
            username = "",
            phone = "09129998877",
            role = "Admin",
            permissions = listOf("PAGES"),
            mustChangePassword = false
        )
        assertEquals("09129998877", fallbackOnlyPhone.targetIdentifier)
    }

    @Test
    fun viewModelRemoveBackendAdmin_removesActiveCard_andCleansOnlyStaleCardOn404WithoutTouchingValidOn500() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = com.example.data.repository.BetmoRepository(context)
        val server = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0)
        val activeAdminsJson = java.util.concurrent.CopyOnWriteArrayList(
            listOf(
                org.json.JSONObject().apply {
                    put("id", "owner_primary_admin")
                    put("username", "admin")
                    put("role", "Owner")
                    put("isPrimaryOwner", true)
                    put("adminTier", 100)
                },
                org.json.JSONObject().apply {
                    put("id", "adm_active_1")
                    put("username", "active_mgr")
                    put("role", "Content Manager")
                    put("adminTier", 30)
                },
                org.json.JSONObject().apply {
                    put("id", "adm_valid_keep")
                    put("username", "valid_mgr")
                    put("role", "Org Manager")
                    put("adminTier", 50)
                },
                org.json.JSONObject().apply {
                    put("id", "adm_ghost_404")
                    put("username", "ghost_mgr")
                    put("role", "Content Manager")
                    put("adminTier", 30)
                }
            )
        )
        val capturedDeletePaths = mutableListOf<String>()

        server.createContext("/api/admin/admins") { exchange ->
            val path = exchange.requestURI.rawPath ?: ""
            val query = exchange.requestURI.rawQuery ?: ""
            val method = exchange.requestMethod.uppercase()
            val responsePair: Pair<Int, String> = when {
                method == "GET" && (path == "/api/admin/admins" || path == "/api/admin/admins/") -> {
                    val arr = org.json.JSONArray()
                    activeAdminsJson.forEach { arr.put(it) }
                    200 to org.json.JSONObject().put("admins", arr).toString()
                }
                method == "DELETE" -> {
                    capturedDeletePaths.add("$path?$query")
                    val targetSegment = path.removePrefix("/api/admin/admins/").trimEnd('/')
                    when (targetSegment) {
                        "adm_active_1" -> {
                            activeAdminsJson.removeIf { it.optString("id") == "adm_active_1" }
                            200 to org.json.JSONObject()
                                .put("ok", true)
                                .put("message", "مدیر برکنار شد")
                                .put("removedAccount", org.json.JSONObject().put("id", "adm_active_1").put("username", "active_mgr"))
                                .toString()
                        }
                        "adm_ghost_404" -> {
                            404 to org.json.JSONObject()
                                .put("code", "ADMIN_NOT_FOUND")
                                .put("error", "حساب مدیر یافت نشد.")
                                .toString()
                        }
                        "adm_valid_keep" -> {
                            500 to org.json.JSONObject()
                                .put("code", "SERVER_ERROR")
                                .put("error", "خطای موقت سرور")
                                .toString()
                        }
                        else -> {
                            404 to org.json.JSONObject().put("code", "ADMIN_NOT_FOUND").toString()
                        }
                    }
                }
                else -> 404 to org.json.JSONObject().put("code", "NOT_FOUND").toString()
            }
            val bytes = responsePair.second.toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
            exchange.sendResponseHeaders(responsePair.first, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        val baseUrl = "http://127.0.0.1:${server.address.port}"

        try {
            val ownerSession = primaryOwnerSession().copy(token = "tok_test_owner")
            val vm = com.example.ui.viewmodel.BetmoViewModel(
                repository = repo,
                initialSession = ownerSession,
                appContext = context
            )
            // Initial refresh loads primary + adm_active_1 + adm_valid_keep + adm_ghost_404
            vm.refreshBackendAdmins(overrideBaseUrl = baseUrl)
            val deadline1 = System.currentTimeMillis() + 5000
            while (vm.backendAdmins.value.size < 4 && System.currentTimeMillis() < deadline1) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                Thread.sleep(30)
            }
            assertEquals(4, vm.backendAdmins.value.size)

            // 1. Delete active admin by stable ID
            vm.removeBackendAdmin(
                targetUsername = "adm_active_1",
                preserveUserAccount = true,
                mode = "REMOVE",
                targetId = "adm_active_1",
                overrideBaseUrl = baseUrl
            )
            val deadline2 = System.currentTimeMillis() + 5000
            while ((vm.adminMutationInProgress.value || vm.backendAdmins.value.any { it.id == "adm_active_1" }) && System.currentTimeMillis() < deadline2) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                Thread.sleep(30)
            }
            assertFalse(vm.backendAdmins.value.any { it.id == "adm_active_1" })
            assertTrue(capturedDeletePaths.any { it.contains("/api/admin/admins/adm_active_1") && it.contains("targetId=adm_active_1") })

            // 2. Simulate out-of-band server deletion of adm_ghost_404 while stale card is still visible on client
            assertTrue(vm.backendAdmins.value.any { it.id == "adm_ghost_404" })
            activeAdminsJson.removeIf { it.optString("id") == "adm_ghost_404" }
            vm.removeBackendAdmin(
                targetUsername = "adm_ghost_404",
                preserveUserAccount = false,
                mode = "DELETE_ACCOUNT",
                targetId = "adm_ghost_404",
                overrideBaseUrl = baseUrl
            )
            val deadline3 = System.currentTimeMillis() + 5000
            while ((vm.adminMutationInProgress.value || vm.backendAdmins.value.any { it.id == "adm_ghost_404" }) && System.currentTimeMillis() < deadline3) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                Thread.sleep(30)
            }
            assertFalse(vm.backendAdmins.value.any { it.id == "adm_ghost_404" })
            assertTrue(vm.backendAdmins.value.any { it.id == "adm_valid_keep" })

            // 3. On 500 server error, valid card remains intact in backendAdmins
            vm.removeBackendAdmin(
                targetUsername = "adm_valid_keep",
                preserveUserAccount = true,
                mode = "REMOVE",
                targetId = "adm_valid_keep",
                overrideBaseUrl = baseUrl
            )
            val deadline4 = System.currentTimeMillis() + 5000
            while (vm.adminMutationInProgress.value && System.currentTimeMillis() < deadline4) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                Thread.sleep(30)
            }
            assertTrue(vm.backendAdmins.value.any { it.id == "adm_valid_keep" })
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun corruptSecondaryOwners_withStalePrimaryFlagsAndCollidingPhone_neverMasqueradeAsPrimary() {
        val primary = primaryOwnerSession()
        val phonePrimary = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            userId = "u_soheil",
            username = "09189282867",
            phone = "09189282867",
            role = UserRole.OWNER,
            permissions = listOf("ALL"),
            isPrimaryOwner = false,
            adminTier = 0 // legacy tier rank 0 must still resolve to 100
        )
        val secondaryActor = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            userId = "adm_sec_1",
            username = "sec_1",
            phone = "09189282867",
            role = UserRole.OWNER,
            permissions = listOf("ALL"),
            isPrimaryOwner = true, // stale flag
            adminTier = 100
        )
        val tier1Admin = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.ADMIN,
            userId = "adm_tier1",
            username = "tier1",
            role = UserRole.ADMIN,
            permissions = listOf("USERS"),
            isPrimaryOwner = false,
            adminTier = 70
        )
        val legacyUserSession = PortalAuthSession(
            authenticated = true,
            audience = AuthAudience.USER,
            userId = "u_regular",
            role = UserRole.USER,
            adminTier = 99 // legacy USER tier value must resolve to 10
        )

        assertTrue(phonePrimary.resolvedIsPrimaryOwner)
        assertEquals(100, phonePrimary.resolvedAdminTierRank)
        assertFalse(secondaryActor.resolvedIsPrimaryOwner)
        assertEquals(85, secondaryActor.resolvedAdminTierRank)
        assertEquals(10, legacyUserSession.resolvedAdminTierRank)

        val sec1 = BackendAdminAccount(
            id = "adm_sec_1",
            username = "sec_1",
            role = "Owner",
            permissions = listOf("ALL"),
            mustChangePassword = false,
            phone = "09189282867",
            linkedUserId = "u_soheil",
            isPrimaryOwner = true,
            adminTier = 100,
            canManage = false
        )
        val sec2 = BackendAdminAccount(
            id = "adm_sec_2",
            username = "sec_2",
            role = "Owner",
            permissions = listOf("ALL"),
            mustChangePassword = false,
            phone = "09189282867",
            isPrimaryOwner = true,
            adminTier = 100,
            canManage = false
        )
        val secWithCollidingId = BackendAdminAccount(
            id = "owner_primary_admin",
            username = "sec_spoof",
            role = "Owner",
            permissions = listOf("ALL"),
            mustChangePassword = false,
            isPrimaryOwner = true,
            adminTier = 100
        )

        listOf(sec1, sec2, secWithCollidingId).forEach { target ->
            assertFalse("${target.username} must not resolve as Primary Owner", target.resolvedIsPrimaryOwner)
            assertEquals(85, target.resolvedTierRank)
            assertFalse(target.isSelfFor(phonePrimary))
            assertTrue(target.canActorManage(primary))
            assertTrue(target.canActorManage(phonePrimary))
            assertFalse(target.canActorManage(secondaryActor))
            assertFalse(target.canActorManage(tier1Admin))
        }
    }

    @Test
    fun primaryOwnerUi_deletesBothCorruptSecondaryOwnersViaDeleteAccount_andKeepsPrimaryIntact() {
        val primary = primaryOwnerSession()
        val submittedDeletions = mutableListOf<Pair<String, String>>()
        val sec1 = BackendAdminAccount(
            id = "adm_sec_1",
            username = "sec_1",
            firstName = "مالک فرعی یک",
            role = "Owner",
            permissions = listOf("ALL"),
            mustChangePassword = false,
            phone = "09189282867",
            isPrimaryOwner = true,
            adminTier = 100,
            canManage = false
        )
        val sec2 = BackendAdminAccount(
            id = "adm_sec_2",
            username = "sec_2",
            firstName = "مالک فرعی دو",
            role = "Owner",
            permissions = listOf("ALL"),
            mustChangePassword = false,
            phone = "09123334455",
            isPrimaryOwner = true,
            adminTier = 100,
            canManage = false
        )

        composeRule.setContent {
            BetmoTheme {
                var admins by remember { mutableStateOf(listOf(primaryOwnerAccount(), sec1, sec2)) }
                var pendingRemove by remember { mutableStateOf<BackendAdminAccount?>(null) }

                LazyColumn(modifier = Modifier.testTag("admin_sec_delete_two_list")) {
                    adminSecurityAndUsersSection(
                        portalSession = primary,
                        adminSession = AdminSecuritySession(authenticated = true, username = "admin"),
                        backendAdmins = admins,
                        onLogoutAllSessions = {},
                        onSignOutAdmin = {},
                        onRefreshAdmins = {},
                        onOpenAddAdminDialog = {},
                        onRemoveBackendAdmin = { pendingRemove = it },
                        onUpdateBackendAdminRole = { _, _, _, _, _ -> }
                    )
                }

                pendingRemove?.let { target ->
                    ConfirmRemoveAdminDialog(
                        account = target,
                        onDismiss = { pendingRemove = null },
                        onConfirmWithMode = { mode ->
                            submittedDeletions.add(target.id to mode)
                            admins = admins.filterNot { it.id == target.id }
                        }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Both Secondary Owners expose full delete flow while Primary Owner stays protected
        composeRule.onNodeWithTag("remove_admin_btn_admin").assertDoesNotExist()
        composeRule.onNodeWithTag("admin_sec_delete_two_list")
            .performScrollToNode(hasTestTag("remove_admin_btn_sec_1"))
        composeRule.onNodeWithTag("remove_admin_btn_sec_1").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("remove_mode_delete_radio").performClick()
        composeRule.onNodeWithTag("confirm_remove_admin_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("remove_admin_btn_sec_1").assertDoesNotExist()

        composeRule.onNodeWithTag("admin_sec_delete_two_list")
            .performScrollToNode(hasTestTag("remove_admin_btn_sec_2"))
        composeRule.onNodeWithTag("remove_admin_btn_sec_2").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("remove_mode_delete_radio").performClick()
        composeRule.onNodeWithTag("confirm_remove_admin_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("remove_admin_btn_sec_2").assertDoesNotExist()

        assertEquals(listOf("adm_sec_1" to "DELETE_ACCOUNT", "adm_sec_2" to "DELETE_ACCOUNT"), submittedDeletions)
        // Primary Owner & management screen remain intact
        composeRule.onNodeWithTag("admin_details_btn_admin").assertIsDisplayed()
        composeRule.onNodeWithText("مالک اصلی سیستم (رتبه ۱۰۰)").assertIsDisplayed()
        composeRule.onNodeWithText("امنیت مدیریت MOK، دسترسی ۶گانه و نشست‌ها").assertIsDisplayed()
    }
}

