package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.MainActivity
import com.example.R
import com.example.auth.AdminAuthClient
import com.example.data.model.AppNotification
import com.example.data.model.AppUpdateConfig
import com.example.data.model.AppUpdateRequirementStatus
import com.example.data.model.PortalAuthSession
import com.example.data.model.evaluateAppUpdate
import com.example.data.repository.PreferencesRepository
import com.example.util.JalaliCalendar
import com.example.util.UrlUtils
import kotlinx.coroutines.flow.first
import java.util.UUID
import java.util.concurrent.TimeUnit

data class NotificationLaunchPayload(
    val routeKey: String,
    val notificationId: String = "",
    val fallbackNotification: AppNotification? = null
)

object MokPushNotificationManager {
    const val CHANNEL_ID = "mok_general_notifications"
    const val CHANNEL_NAME = "اعلان‌های MOK"
    const val CHANNEL_DESCRIPTION = "اطلاعیه‌ها، اخبار، رویدادها، فراخوان‌ها، به‌روزرسانی‌های برنامه و پیام‌های مدیریتی MOK"
    const val EXTRA_NOTIFICATION_ROUTE_KEY = "mok_route_key"
    const val EXTRA_NOTIFICATION_ID = "mok_notification_id"
    const val EXTRA_NOTIFICATION_CATEGORY = "mok_notification_category"
    const val EXTRA_NOTIFICATION_TITLE = "mok_notification_title"
    const val EXTRA_NOTIFICATION_BODY = "mok_notification_body"
    const val EXTRA_UPDATE_VERSION_CODE = "mok_update_version_code"
    const val EXTRA_UPDATE_VERSION_NAME = "mok_update_version_name"
    const val EXTRA_UPDATE_DOWNLOAD_URL = "mok_update_download_url"
    const val EXTRA_UPDATE_ACTION_LABEL = "mok_update_action_label"
    const val EXTRA_UPDATE_PUBLISHED_AT = "mok_update_published_at"
    private const val SYNC_WORK_NAME = "mok_notification_periodic_sync"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = CHANNEL_DESCRIPTION
                    enableVibration(true)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun isDeliverableNotification(notif: AppNotification, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (notif.id.isBlank() || notif.title.isBlank()) return false
        if (notif.status.equals("DRAFT", ignoreCase = true)) return false
        if (notif.status.equals("SCHEDULED", ignoreCase = true) || notif.scheduledAt.isNotBlank()) {
            val scheduledMs = JalaliCalendar.parseIsoEpochMs(notif.scheduledAt)
            if (scheduledMs == null || scheduledMs > nowMs) return false
        }
        return true
    }

    suspend fun ensureDevicePushToken(prefs: PreferencesRepository): String {
        val existing = prefs.pushDeviceToken.first().trim()
        if (existing.isNotBlank()) return existing
        val generated = "mok_android_${UUID.randomUUID().toString().replace("-", "")}"
        prefs.savePushDeviceToken(generated)
        return generated
    }

    suspend fun registerDeviceForSession(
        context: Context,
        session: PortalAuthSession,
        prefs: PreferencesRepository
    ) {
        if (!session.authenticated || session.token.isBlank()) return
        ensureChannel(context)
        val deviceToken = ensureDevicePushToken(prefs)
        val deviceId = "android_${deviceToken.takeLast(12)}"
        runCatching {
            AdminAuthClient.registerPushToken(
                token = session.token,
                deviceToken = deviceToken,
                deviceId = deviceId,
                platform = "ANDROID"
            )
        }
        scheduleBackgroundSync(context)
    }

    suspend fun unregisterDeviceForSession(
        context: Context,
        session: PortalAuthSession,
        prefs: PreferencesRepository
    ) {
        val deviceToken = runCatching { prefs.pushDeviceToken.first().trim() }.getOrDefault("")
        if (session.token.isNotBlank() && deviceToken.isNotBlank()) {
            val deviceId = "android_${deviceToken.takeLast(12)}"
            runCatching {
                AdminAuthClient.unregisterPushToken(
                    token = session.token,
                    deviceToken = deviceToken,
                    deviceId = deviceId
                )
            }
        }
        cancelBackgroundSync(context)
    }

    fun scheduleBackgroundSync(context: Context) {
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val workRequest = PeriodicWorkRequestBuilder<MokNotificationSyncWorker>(
                15,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                SYNC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
        }
    }

    fun cancelBackgroundSync(context: Context) {
        runCatching {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(SYNC_WORK_NAME)
        }
    }

    suspend fun showNotificationsIfNew(
        context: Context,
        notifications: List<AppNotification>,
        prefs: PreferencesRepository,
        userId: String
    ) {
        if (notifications.isEmpty()) return
        val enabled = runCatching { prefs.notificationsEnabled.first() }.getOrDefault(true)
        if (!enabled) return
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val shownIds = prefs.shownOsNotificationIds.first()
        val readIds = prefs.readNotificationIds.first()
        val nowMs = System.currentTimeMillis()
        val freshUnread = notifications.filter { notif ->
            isDeliverableNotification(notif, nowMs) &&
                notif.id !in shownIds &&
                notif.id !in readIds &&
                !notif.isRead &&
                (userId.isBlank() || userId !in notif.readBy)
        }.take(5)

        if (freshUnread.isEmpty()) return

        val deliveredIds = mutableListOf<String>()
        freshUnread.forEach { notif ->
            val posted = postSystemNotification(context, notif)
            if (posted) {
                deliveredIds.add(notif.id)
            }
        }
        if (deliveredIds.isNotEmpty()) {
            prefs.addShownOsNotificationIds(deliveredIds)
        }
    }

    suspend fun showAppUpdateAvailableIfNew(
        context: Context,
        config: AppUpdateConfig,
        installedVersionCode: Int,
        installedVersionName: String,
        prefs: PreferencesRepository
    ) {
        val eval = evaluateAppUpdate(
            config = config,
            installedVersionCode = installedVersionCode,
            installedVersionName = installedVersionName,
            isServerVerified = true,
            isNetworkAvailable = true
        )
        if (eval.status == AppUpdateRequirementStatus.UP_TO_DATE) return
        val enabled = runCatching { prefs.notificationsEnabled.first() }.getOrDefault(true)
        if (!enabled || !hasNotificationPermission(context)) return

        val verTag = config.latestVersionCode.takeIf { it > 0 }?.toString()
            ?: config.latestVersionName.ifBlank { "latest" }
        val dedupId = "mok_auto_update_${verTag}_${config.updateMode}"
        val shownIds = runCatching { prefs.shownOsNotificationIds.first() }.getOrDefault(emptySet())
        if (dedupId in shownIds) return

        val verLabel = config.latestVersionName.ifBlank { verTag }
        val shortDesc = config.releaseNotes.trim().lineSequence().firstOrNull()?.take(180).orEmpty()
            .ifBlank { "نسخه جدید برنامه MOK برای دریافت آماده است." }
        val syntheticNotif = AppNotification(
            id = dedupId,
            title = if (eval.status == AppUpdateRequirementStatus.FORCED_REQUIRED) {
                "به‌روزرسانی ضروری نسخه $verLabel"
            } else {
                "نسخه جدید $verLabel منتشر شد"
            },
            body = shortDesc,
            category = "APP_UPDATE",
            routeKey = "APP_UPDATE",
            targetVersionCode = config.latestVersionCode,
            targetVersionName = config.latestVersionName,
            downloadUrl = config.downloadUrl,
            actionLabel = config.actionLabel.ifBlank { "دریافت نسخه جدید" },
            publishedAtText = config.releaseDateText
        )
        if (postSystemNotification(context, syntheticNotif)) {
            prefs.addShownOsNotificationIds(listOf(dedupId))
        }
    }

    fun buildLaunchIntent(context: Context, notification: AppNotification): Intent {
        val defaultRoute = if (notification.isAppUpdate) "APP_UPDATE" else "NOTIFICATIONS"
        val resolvedRoute = notification.routeKey.ifBlank { defaultRoute }
        return Intent(context.applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NOTIFICATION_ROUTE_KEY, resolvedRoute)
            putExtra(EXTRA_NOTIFICATION_ID, notification.id)
            putExtra(EXTRA_NOTIFICATION_CATEGORY, notification.category)
            putExtra(EXTRA_NOTIFICATION_TITLE, notification.title)
            putExtra(EXTRA_NOTIFICATION_BODY, notification.body)
            putExtra(EXTRA_UPDATE_VERSION_CODE, notification.targetVersionCode)
            putExtra(EXTRA_UPDATE_VERSION_NAME, notification.targetVersionName)
            putExtra(EXTRA_UPDATE_DOWNLOAD_URL, notification.downloadUrl)
            putExtra(EXTRA_UPDATE_ACTION_LABEL, notification.actionLabel)
            putExtra(
                EXTRA_UPDATE_PUBLISHED_AT,
                notification.publishedAtText.ifBlank { notification.createdAtText }
            )
        }
    }

    fun extractLaunchPayload(intent: Intent?): NotificationLaunchPayload? {
        if (intent == null) return null
        val routeKey = intent.getStringExtra(EXTRA_NOTIFICATION_ROUTE_KEY)?.trim().orEmpty()
        val notificationId = intent.getStringExtra(EXTRA_NOTIFICATION_ID)?.trim().orEmpty()
        if (routeKey.isBlank() && notificationId.isBlank()) return null

        val category = intent.getStringExtra(EXTRA_NOTIFICATION_CATEGORY)?.trim().orEmpty()
        val title = intent.getStringExtra(EXTRA_NOTIFICATION_TITLE)?.trim().orEmpty()
        val body = intent.getStringExtra(EXTRA_NOTIFICATION_BODY)?.trim().orEmpty()
        val versionCode = intent.getIntExtra(EXTRA_UPDATE_VERSION_CODE, 0).coerceAtLeast(0)
        val versionName = intent.getStringExtra(EXTRA_UPDATE_VERSION_NAME)?.trim().orEmpty()
        val downloadUrl = intent.getStringExtra(EXTRA_UPDATE_DOWNLOAD_URL)?.trim().orEmpty()
        val actionLabel = intent.getStringExtra(EXTRA_UPDATE_ACTION_LABEL)?.trim().orEmpty()
        val publishedAt = intent.getStringExtra(EXTRA_UPDATE_PUBLISHED_AT)?.trim().orEmpty()

        val fallback = if (title.isNotBlank() || notificationId.isNotBlank()) {
            AppNotification(
                id = notificationId,
                title = title.ifBlank { "اطلاعیه نسخه جدید MOK" },
                body = body,
                category = category.ifBlank { if (routeKey.equals("APP_UPDATE", true)) "APP_UPDATE" else "ANNOUNCEMENT" },
                routeKey = routeKey.ifBlank { "NOTIFICATIONS" },
                targetVersionCode = versionCode,
                targetVersionName = versionName,
                downloadUrl = downloadUrl,
                actionLabel = actionLabel,
                publishedAtText = publishedAt,
                createdAtText = publishedAt
            )
        } else {
            null
        }
        return NotificationLaunchPayload(
            routeKey = routeKey.ifBlank { "NOTIFICATIONS" },
            notificationId = notificationId,
            fallbackNotification = fallback
        )
    }

    fun postSystemNotification(context: Context, notification: AppNotification): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val intent = buildLaunchIntent(context, notification)
        val requestCode = notification.id.hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context.applicationContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val categoryLabel = notificationCategoryPersian(notification.category)
        val contentTitle = if (categoryLabel.isNotBlank()) {
            "$categoryLabel • ${notification.title}"
        } else {
            notification.title
        }

        val builder = NotificationCompat.Builder(context.applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(contentTitle)
            .setContentText(notification.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                if (notification.isAppUpdate && notification.targetVersionName.isNotBlank()) {
                    "نسخه ${notification.targetVersionName} • ${notification.body}"
                } else {
                    notification.body
                }
            ))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (notification.isAppUpdate) {
            val actionTitle = notification.actionLabel.ifBlank { "دریافت نسخه جدید" }
            val actionIntent = if (UrlUtils.isSafeUpdateDownloadUrl(notification.downloadUrl)) {
                pendingIntent
            } else {
                pendingIntent
            }
            builder.addAction(
                R.mipmap.ic_launcher,
                actionTitle,
                actionIntent
            )
        }

        return runCatching {
            NotificationManagerCompat.from(context.applicationContext)
                .notify(requestCode, builder.build())
            true
        }.getOrDefault(false)
    }

    fun notificationCategoryPersian(category: String): String = when (category.trim().uppercase()) {
        "APP_UPDATE", "UPDATE" -> "به‌روزرسانی برنامه"
        "NEWS" -> "اخبار"
        "ANNOUNCEMENT", "OFFICIAL" -> "اطلاعیه رسمی"
        "EVENT", "EVENTS" -> "رویدادها"
        "PROGRAM", "PROGRAMS", "EXECUTIVE" -> "برنامه اجرایی"
        "CALL", "CALLS", "INVITATION" -> "فراخوان"
        "MANAGEMENT", "IMPORTANT", "ADMIN" -> "پیام مهم مدیریتی"
        else -> "اطلاعیه"
    }
}

