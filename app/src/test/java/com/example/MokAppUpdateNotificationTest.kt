package com.example

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppNotification
import com.example.data.model.PortalAuthSession
import com.example.data.model.UserRole
import com.example.data.repository.PreferencesRepository
import com.example.data.mapper.PortalJsonMappers
import com.example.notifications.MokPushNotificationManager
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.adminSupportAndNotifsSection
import com.example.ui.theme.BetmoTheme
import com.example.util.UrlUtils
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class MokAppUpdateNotificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun buildConfig_preservesApplicationIdAndIncrementsVersion() {
        assertEquals("com.aistudio.betmo.mqrxpk", BuildConfig.APPLICATION_ID)
        assertEquals(2, BuildConfig.VERSION_CODE)
        assertEquals("1.1", BuildConfig.VERSION_NAME)
    }

    @Test
    fun urlUtils_validatesSafeUpdateDownloadUrls() {
        assertTrue(UrlUtils.isSafeUpdateDownloadUrl("https://cdn.example.org/mok-v1.2.apk"))
        assertTrue(UrlUtils.isSafeUpdateDownloadUrl("http://5.160.203.192:8080/releases/mok-1.2.apk"))
        assertFalse(UrlUtils.isSafeUpdateDownloadUrl("http://untrusted.example.com/mok.apk"))
        assertFalse(UrlUtils.isSafeUpdateDownloadUrl("javascript:alert(1)"))
        assertFalse(UrlUtils.isSafeUpdateDownloadUrl("file:///sdcard/mok.apk"))
        assertFalse(UrlUtils.isSafeUpdateDownloadUrl(""))
    }

    @Test
    fun portalJsonMappers_decodesAppUpdateMetadataAndDeliveryStatus() {
        val raw = JSONArray().put(
            JSONObject().apply {
                put("id", "notif_upd_1")
                put("title", "نسخه ۱.۲ منتشر شد")
                put("body", "بهبود پایداری و اعلان‌های نسخه جدید")
                put("category", "APP_UPDATE")
                put("route_key", "APP_UPDATE")
                put("status", "PUBLISHED")
                put("delivery_status", "SENT")
                put("delivered_count", 42)
                put("target_version_code", 3)
                put("target_version_name", "1.2")
                put("download_url", "https://cdn.mok.ir/mok-v1.2.apk")
                put("action_label", "دریافت نسخه ۱.۲")
                put("published_at", "2026-12-13T12:00:00Z")
                put("created_at", "2026-12-13T11:55:00Z")
            }
        )

        val parsed = PortalJsonMappers.mapNotifications(raw)
        assertEquals(1, parsed.size)
        val item = parsed[0]
        assertTrue(item.isAppUpdate)
        assertEquals("APP_UPDATE", item.category)
        assertEquals("APP_UPDATE", item.routeKey)
        assertEquals(3, item.targetVersionCode)
        assertEquals("1.2", item.targetVersionName)
        assertEquals("https://cdn.mok.ir/mok-v1.2.apk", item.downloadUrl)
        assertEquals("دریافت نسخه ۱.۲", item.actionLabel)
        assertEquals("2026-12-13T12:00:00Z", item.publishedAtText)
        assertEquals("SENT", item.deliveryStatus)
        assertEquals(42, item.deliveredCount)
    }

    @Test
    fun pushManager_roundTripsLaunchPayloadAndFiltersDeliverableNotifications() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val updateNotif = AppNotification(
            id = "upd_99",
            title = "به‌روزرسانی مهم MOK",
            body = "امکانات تازه اضافه شد.",
            category = "APP_UPDATE",
            routeKey = "APP_UPDATE",
            status = "PUBLISHED",
            targetVersionCode = 3,
            targetVersionName = "1.2",
            downloadUrl = "https://cdn.mok.ir/mok-1.2.apk",
            actionLabel = "دانلود نسخه جدید",
            publishedAtText = "2026-12-13T15:00:00Z"
        )

        val launchIntent = MokPushNotificationManager.buildLaunchIntent(context, updateNotif)
        val payload = MokPushNotificationManager.extractLaunchPayload(launchIntent)
        assertNotNull(payload)
        assertEquals("APP_UPDATE", payload?.routeKey)
        assertEquals("upd_99", payload?.notificationId)
        val fallback = payload?.fallbackNotification
        assertNotNull(fallback)
        assertTrue(fallback!!.isAppUpdate)
        assertEquals(3, fallback.targetVersionCode)
        assertEquals("1.2", fallback.targetVersionName)
        assertEquals("https://cdn.mok.ir/mok-1.2.apk", fallback.downloadUrl)
        assertEquals("دانلود نسخه جدید", fallback.actionLabel)

        val nowMs = 1_765_638_000_000L
        assertTrue(MokPushNotificationManager.isDeliverableNotification(updateNotif, nowMs))
        assertFalse(
            MokPushNotificationManager.isDeliverableNotification(
                updateNotif.copy(status = "DRAFT"),
                nowMs
            )
        )
        assertFalse(
            MokPushNotificationManager.isDeliverableNotification(
                updateNotif.copy(
                    status = "SCHEDULED",
                    scheduledAt = "2099-01-01T00:00:00Z"
                ),
                nowMs
            )
        )
    }

    @Test
    fun pushManager_respectsOptOutAndDeduplicatesOsNotifications() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = shadowOf(nm)

        val prefs = PreferencesRepository(context)
        val updateNotif = AppNotification(
            id = "os_dedup_upd_1",
            title = "به‌روزرسانی نسخه ۱.۲",
            body = "بسته جدید آماده دانلود است.",
            category = "APP_UPDATE",
            routeKey = "APP_UPDATE",
            status = "PUBLISHED",
            targetVersionCode = 3,
            targetVersionName = "1.2"
        )

        prefs.setNotificationsEnabled(false)
        MokPushNotificationManager.showNotificationsIfNew(context, listOf(updateNotif), prefs, "user_a")
        assertEquals(0, shadowNm.allNotifications.size)

        prefs.setNotificationsEnabled(true)
        MokPushNotificationManager.showNotificationsIfNew(context, listOf(updateNotif), prefs, "user_a")
        assertEquals(1, shadowNm.allNotifications.size)

        // Second call with the same notification must be deduplicated
        MokPushNotificationManager.showNotificationsIfNew(context, listOf(updateNotif), prefs, "user_a")
        assertEquals(1, shadowNm.allNotifications.size)
    }

    @Test
    fun notificationCenter_filtersUpdateAndOpensUpdateDetailsDialog() {
        val session = PortalAuthSession(
            authenticated = true,
            userId = "user_42",
            displayName = "کاربر آزمون",
            role = UserRole.USER
        )
        val newsNotif = AppNotification(
            id = "n_news",
            title = "خبر تازه جشنواره",
            body = "متن خبر",
            category = "NEWS",
            routeKey = "HOME",
            isRead = true
        )
        val updateNotif = AppNotification(
            id = "n_upd",
            title = "انتشار نسخه ۱.۲",
            body = "افزودن بهبودهای مهم در ثبت‌نام و اعلان‌ها",
            category = "APP_UPDATE",
            routeKey = "APP_UPDATE",
            targetVersionCode = 3,
            targetVersionName = "1.2",
            downloadUrl = "https://cdn.mok.ir/mok-1.2.apk",
            actionLabel = "دریافت نسخه ۱.۲",
            publishedAtText = "2026-12-13T10:00:00Z",
            isRead = false
        )
        var markedId = ""
        var toggledState: Boolean? = null

        composeRule.setContent {
            BetmoTheme {
                NotificationsScreen(
                    portalSession = session,
                    notifications = listOf(newsNotif, updateNotif),
                    onMarkRead = { markedId = it },
                    onOpenRoute = {},
                    notificationsEnabled = true,
                    onToggleNotificationsEnabled = { toggledState = it }
                )
            }
        }

        composeRule.onNodeWithTag("notifications_enabled_switch").assertIsDisplayed().performClick()
        assertEquals(false, toggledState)

        composeRule.onNodeWithTag("notif_filter_dropdown").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("notif_filter_APP_UPDATE").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("notification_card_n_news").assertDoesNotExist()
        composeRule.onNodeWithTag("notification_card_n_upd").assertIsDisplayed()

        composeRule.onNodeWithTag("notif_update_details_btn_n_upd").assertIsDisplayed().performClick()
        assertEquals("n_upd", markedId)
        composeRule.onNodeWithTag("app_update_details_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("app_update_download_btn").assertIsDisplayed()
        composeRule.onAllNodes(androidx.compose.ui.test.hasText("دریافت نسخه ۱.۲", substring = true))[0].assertExists()
    }

    @Test
    fun adminSupportAndNotifsSection_allowsAppUpdateFieldsAndHonorsNotificationRbac() {
        var capturedCategory = ""
        var capturedRoute = ""
        var capturedVerCode = 0
        var capturedVerName = ""
        var capturedUrl = ""
        var capturedActionLabel = ""

        composeRule.setContent {
            BetmoTheme {
                LazyColumn {
                    adminSupportAndNotifsSection(
                        tickets = emptyList(),
                        ticketMessages = emptyList(),
                        notifications = emptyList(),
                        onReplyTicket = { _, _ -> },
                        onUpdateTicketStatus = { _, _ -> },
                        onSendNotification = { _, _, _, _ -> },
                        canManageNotifications = true,
                        canManageTickets = false,
                        onSendNotificationWithUpdate = { _, _, category, routeKey, _, _, _, _, _, _, targetVersionCode, targetVersionName, downloadUrl, actionLabel ->
                            capturedCategory = category
                            capturedRoute = routeKey
                            capturedVerCode = targetVersionCode
                            capturedVerName = targetVersionName
                            capturedUrl = downloadUrl
                            capturedActionLabel = actionLabel
                        }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("admin_notif_cat_dropdown").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_notif_cat_APP_UPDATE").performClick()
        composeRule.onNodeWithTag("admin_notif_title_input").performTextInput("نسخه ۱.۲ آماده است")
        composeRule.onNodeWithTag("admin_notif_body_input").performTextInput("لطفاً نسخه جدید را نصب کنید.")
        composeRule.onNodeWithTag("admin_notif_version_name_input").performTextInput("1.2")
        composeRule.onNodeWithTag("admin_notif_version_code_input").performTextInput("3")
        composeRule.onNodeWithTag("admin_notif_download_url_input").performTextInput("https://cdn.mok.ir/mok-1.2.apk")
        composeRule.onNodeWithTag("admin_notif_action_label_input").performTextInput("دانلود نسخه جدید")
        composeRule.onNodeWithTag("admin_send_notification_btn").performScrollTo().performClick()

        assertEquals("APP_UPDATE", capturedCategory)
        assertEquals("APP_UPDATE", capturedRoute)
        assertEquals(3, capturedVerCode)
        assertEquals("1.2", capturedVerName)
        assertEquals("https://cdn.mok.ir/mok-1.2.apk", capturedUrl)
        assertEquals("دانلود نسخه جدید", capturedActionLabel)
    }

    @Test
    fun adminSupportAndNotifsSection_hidesNotificationComposerWhenNotPermitted() {
        composeRule.setContent {
            BetmoTheme {
                LazyColumn {
                    adminSupportAndNotifsSection(
                        tickets = emptyList(),
                        ticketMessages = emptyList(),
                        notifications = emptyList(),
                        onReplyTicket = { _, _ -> },
                        onUpdateTicketStatus = { _, _ -> },
                        onSendNotification = { _, _, _, _ -> },
                        canManageNotifications = false,
                        canManageTickets = true
                    )
                }
            }
        }

        composeRule.onNodeWithTag("admin_notification_composer_card").assertDoesNotExist()
    }
}
