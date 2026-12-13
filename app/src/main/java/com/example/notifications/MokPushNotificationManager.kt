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
import com.example.data.model.PortalAuthSession
import com.example.data.repository.PreferencesRepository
import kotlinx.coroutines.flow.first
import java.util.UUID
import java.util.concurrent.TimeUnit

object MokPushNotificationManager {
    const val CHANNEL_ID = "mok_general_notifications"
    const val CHANNEL_NAME = "اعلان‌های MOK"
    const val CHANNEL_DESCRIPTION = "اطلاعیه‌ها، اخبار، رویدادها، فراخوان‌ها و پیام‌های مهم مدیریتی MOK"
    const val EXTRA_NOTIFICATION_ROUTE_KEY = "mok_route_key"
    const val EXTRA_NOTIFICATION_ID = "mok_notification_id"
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
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val shownIds = prefs.shownOsNotificationIds.first()
        val readIds = prefs.readNotificationIds.first()
        val freshUnread = notifications.filter { notif ->
            notif.id.isNotBlank() &&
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

    fun postSystemNotification(context: Context, notification: AppNotification): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val intent = Intent(context.applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NOTIFICATION_ROUTE_KEY, notification.routeKey.ifBlank { "NOTIFICATIONS" })
            putExtra(EXTRA_NOTIFICATION_ID, notification.id)
        }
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
            .setStyle(NotificationCompat.BigTextStyle().bigText(notification.body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        return runCatching {
            NotificationManagerCompat.from(context.applicationContext)
                .notify(requestCode, builder.build())
            true
        }.getOrDefault(false)
    }

    fun notificationCategoryPersian(category: String): String = when (category.trim().uppercase()) {
        "NEWS" -> "اخبار"
        "ANNOUNCEMENT", "OFFICIAL" -> "اطلاعیه رسمی"
        "EVENT", "EVENTS" -> "رویدادها"
        "PROGRAM", "PROGRAMS", "EXECUTIVE" -> "برنامه اجرایی"
        "CALL", "CALLS", "INVITATION" -> "فراخوان"
        "MANAGEMENT", "IMPORTANT", "ADMIN" -> "پیام مهم مدیریتی"
        else -> "اطلاعیه"
    }
}
