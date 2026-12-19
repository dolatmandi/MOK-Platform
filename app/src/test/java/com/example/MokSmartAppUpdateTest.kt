package com.example

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppNotification
import com.example.data.model.AppUpdateConfig
import com.example.data.model.AppUpdateEvaluationResult
import com.example.data.model.AppUpdateMode
import com.example.data.model.AppUpdateRequirementStatus
import com.example.data.model.evaluateAppUpdate
import com.example.notifications.MokPushNotificationManager
import com.example.ui.components.ForcedAppUpdateBlockingDialog
import com.example.ui.components.OptionalAppUpdateDialog
import com.example.ui.screens.AdminAppUpdateManagementContent
import com.example.ui.theme.BetmoTheme
import com.example.ui.theme.MokAdminTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class MokSmartAppUpdateTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun evaluateAppUpdate_neverBlocksWhenOfflineOrUnverifiedByServer() {
        val forcedConfig = AppUpdateConfig(
            enabled = true,
            latestVersionCode = 5,
            latestVersionName = "2.0",
            minSupportedVersionCode = 4,
            updateMode = AppUpdateMode.FORCED.key,
            downloadUrl = "https://cdn.mok.ir/mok-2.0.apk"
        )

        val offlineEval = evaluateAppUpdate(
            config = forcedConfig,
            installedVersionCode = 2,
            installedVersionName = "1.1",
            isServerVerified = false,
            isNetworkAvailable = false
        )
        assertEquals(AppUpdateRequirementStatus.UP_TO_DATE, offlineEval.status)
        assertFalse(offlineEval.shouldForceBlock)
        assertFalse(offlineEval.shouldShowOptionalPrompt)
        assertTrue(offlineEval.isOfflineSkipped)
    }

    @Test
    fun evaluateAppUpdate_handlesOptionalDismissalNewerVersionAndPostInstallUpgrade() {
        val optionalV3 = AppUpdateConfig(
            enabled = true,
            latestVersionCode = 3,
            latestVersionName = "1.2",
            minSupportedVersionCode = 2,
            updateMode = AppUpdateMode.OPTIONAL.key,
            downloadUrl = "https://cdn.mok.ir/mok-1.2.apk"
        )

        // Prompt appears before dismissal
        val promptEval = evaluateAppUpdate(
            config = optionalV3,
            installedVersionCode = 2,
            installedVersionName = "1.1",
            isServerVerified = true,
            isNetworkAvailable = true
        )
        assertEquals(AppUpdateRequirementStatus.OPTIONAL_AVAILABLE, promptEval.status)
        assertTrue(promptEval.shouldShowOptionalPrompt)
        assertFalse(promptEval.shouldForceBlock)

        // Dismissed for version 3 -> suppressed
        val dismissedEval = evaluateAppUpdate(
            config = optionalV3,
            installedVersionCode = 2,
            installedVersionName = "1.1",
            isServerVerified = true,
            isNetworkAvailable = true,
            dismissedOptionalVersionCode = 3,
            dismissedOptionalVersionName = "1.2"
        )
        assertEquals(AppUpdateRequirementStatus.OPTIONAL_AVAILABLE, dismissedEval.status)
        assertFalse(dismissedEval.shouldShowOptionalPrompt)

        // Even newer release v4 -> re-prompts automatically
        val optionalV4 = optionalV3.copy(latestVersionCode = 4, latestVersionName = "1.3")
        val newerEval = evaluateAppUpdate(
            config = optionalV4,
            installedVersionCode = 2,
            installedVersionName = "1.1",
            isServerVerified = true,
            isNetworkAvailable = true,
            dismissedOptionalVersionCode = 3,
            dismissedOptionalVersionName = "1.2"
        )
        assertTrue(newerEval.shouldShowOptionalPrompt)

        // After user installs version 4 -> UP_TO_DATE
        val upgradedEval = evaluateAppUpdate(
            config = optionalV4,
            installedVersionCode = 4,
            installedVersionName = "1.3",
            isServerVerified = true,
            isNetworkAvailable = true
        )
        assertEquals(AppUpdateRequirementStatus.UP_TO_DATE, upgradedEval.status)
        assertFalse(upgradedEval.shouldShowOptionalPrompt)
        assertFalse(upgradedEval.shouldForceBlock)
    }

    @Test
    fun evaluateAppUpdate_enforcesForcedWhenBelowMinSupportedEvenIfModeOptional() {
        val cfg = AppUpdateConfig(
            enabled = true,
            latestVersionCode = 5,
            latestVersionName = "2.0",
            minSupportedVersionCode = 3,
            updateMode = AppUpdateMode.OPTIONAL.key,
            downloadUrl = "https://cdn.mok.ir/mok-2.0.apk"
        )
        val eval = evaluateAppUpdate(
            config = cfg,
            installedVersionCode = 2,
            installedVersionName = "1.1",
            isServerVerified = true,
            isNetworkAvailable = true,
            dismissedOptionalVersionCode = 5
        )
        assertEquals(AppUpdateRequirementStatus.FORCED_REQUIRED, eval.status)
        assertTrue(eval.shouldForceBlock)
        assertFalse(eval.shouldShowOptionalPrompt)
    }

    @Test
    fun appUpdateConfig_detectsRollbackWhenVersionLowered() {
        val current = AppUpdateConfig(
            enabled = true,
            latestVersionCode = 5,
            minSupportedVersionCode = 3,
            highestPublishedVersionCode = 5
        )
        val downgradeLatest = current.copy(latestVersionCode = 4)
        val downgradeMin = current.copy(minSupportedVersionCode = 2)
        val upgrade = current.copy(latestVersionCode = 6, minSupportedVersionCode = 3)

        assertTrue(downgradeLatest.requiresRollbackApproval(current))
        assertTrue(downgradeMin.requiresRollbackApproval(current))
        assertFalse(upgrade.requiresRollbackApproval(current))
    }

    @Test
    fun pushManager_addsDownloadActionButtonForAppUpdateNotification() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = shadowOf(nm)

        val updateNotif = AppNotification(
            id = "upd_action_test_1",
            title = "نسخه ۱.۳ منتشر شد",
            body = "به‌روزرسانی هوشمند با رفع خطاها",
            category = "APP_UPDATE",
            routeKey = "APP_UPDATE",
            targetVersionCode = 4,
            targetVersionName = "1.3",
            downloadUrl = "https://cdn.mok.ir/mok-1.3.apk",
            actionLabel = "دریافت نسخه جدید"
        )
        val posted = MokPushNotificationManager.postSystemNotification(context, updateNotif)
        assertTrue(posted)
        val active = shadowNm.getNotification("upd_action_test_1".hashCode())
        assertTrue(active != null)
        assertTrue((active?.actions?.size ?: 0) >= 1)
        assertEquals("دریافت نسخه جدید", active?.actions?.first()?.title?.toString())
    }

    @Test
    fun optionalAndForcedDialogs_renderCorrectControls() {
        var dismissed = false
        val evalOptional = AppUpdateEvaluationResult(
            status = AppUpdateRequirementStatus.OPTIONAL_AVAILABLE,
            config = AppUpdateConfig(
                enabled = true,
                latestVersionCode = 3,
                latestVersionName = "1.2",
                releaseDateText = "28 آذر 1405",
                releaseNotes = "بهبود رابط کاربری و سرعت تالارها",
                downloadUrl = "https://cdn.mok.ir/mok-1.2.apk"
            ),
            installedVersionCode = 2,
            installedVersionName = "1.1",
            isServerVerified = true,
            shouldShowOptionalPrompt = true
        )

        composeRule.setContent {
            BetmoTheme {
                OptionalAppUpdateDialog(
                    evaluation = evalOptional,
                    onDismissLater = { dismissed = true }
                )
            }
        }
        composeRule.onNodeWithTag("app_update_optional_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("app_update_optional_download_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("app_update_optional_dismiss_btn").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun forcedDialog_hidesAdminOverrideForRegularUsers() {
        var recheckClicked = false
        val evalForced = AppUpdateEvaluationResult(
            status = AppUpdateRequirementStatus.FORCED_REQUIRED,
            config = AppUpdateConfig(
                enabled = true,
                latestVersionCode = 4,
                latestVersionName = "1.3",
                minSupportedVersionCode = 3,
                updateMode = AppUpdateMode.FORCED.key,
                downloadUrl = "https://cdn.mok.ir/mok-1.3.apk"
            ),
            installedVersionCode = 2,
            installedVersionName = "1.1",
            isServerVerified = true,
            shouldForceBlock = true
        )
        composeRule.setContent {
            BetmoTheme {
                ForcedAppUpdateBlockingDialog(
                    evaluation = evalForced,
                    isChecking = false,
                    canOpenAdminSettings = false,
                    onRecheckServer = { recheckClicked = true },
                    onOpenAdminSettings = {}
                )
            }
        }
        composeRule.onNodeWithTag("app_update_forced_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("app_update_forced_download_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("app_update_forced_admin_bypass_btn").assertDoesNotExist()
        composeRule.onNodeWithTag("app_update_forced_recheck_btn").performClick()
        assertTrue(recheckClicked)
    }

    @Test
    fun adminAppUpdateTab_requiresExplicitConfirmationOnVersionRollback() {
        var savedCode = 0
        var confirmedRollback = false
        val currentCfg = AppUpdateConfig(
            enabled = true,
            latestVersionCode = 5,
            latestVersionName = "2.0",
            minSupportedVersionCode = 3,
            minSupportedVersionName = "1.2",
            updateMode = AppUpdateMode.OPTIONAL.key,
            downloadUrl = "https://cdn.mok.ir/mok-2.0.apk",
            highestPublishedVersionCode = 5
        )
        composeRule.setContent {
            MokAdminTheme {
                androidx.compose.foundation.lazy.LazyColumn {
                    item {
                        AdminAppUpdateManagementContent(
                            config = currentCfg,
                            evaluation = AppUpdateEvaluationResult(
                                status = AppUpdateRequirementStatus.FORCED_REQUIRED,
                                config = currentCfg,
                                installedVersionCode = 2,
                                installedVersionName = "1.1",
                                isServerVerified = true
                            ),
                            isChecking = false,
                            onCheckServerNow = {},
                            onSaveConfig = { updated, confirmRb, _, onComplete ->
                                savedCode = updated.latestVersionCode
                                confirmedRollback = confirmRb
                                onComplete(Result.success(updated))
                            }
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("app_update_admin_latest_code_input").performScrollTo()
        composeRule.onNodeWithTag("app_update_admin_latest_code_input").performTextReplacement("4")
        composeRule.onNodeWithTag("app_update_admin_save_btn").performScrollTo()
        composeRule.onNodeWithTag("app_update_admin_save_btn").performClick()

        // Rollback confirmation dialog must appear
        composeRule.onNodeWithTag("app_update_admin_rollback_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("app_update_admin_rollback_confirm_btn").performClick()

        assertEquals(4, savedCode)
        assertTrue(confirmedRollback)
    }
}
