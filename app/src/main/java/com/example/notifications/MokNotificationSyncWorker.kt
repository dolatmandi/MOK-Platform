package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.BuildConfig
import com.example.auth.AdminAuthClient
import com.example.data.repository.PreferencesRepository
import kotlinx.coroutines.flow.first

/**
 * Periodic background worker that polls MOK notifications and server app-update status
 * when the app is backgrounded or closed, and delivers Android OS notifications cleanly.
 */
class MokNotificationSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = PreferencesRepository(applicationContext)
        if (AdminAuthClient.isConfigured()) {
            AdminAuthClient.fetchAppUpdateStatus(
                installedVersionCode = BuildConfig.VERSION_CODE,
                installedVersionName = BuildConfig.VERSION_NAME
            ).onSuccess { serverUpdateCfg ->
                prefs.saveAppUpdateConfig(serverUpdateCfg)
                MokPushNotificationManager.showAppUpdateAvailableIfNew(
                    context = applicationContext,
                    config = serverUpdateCfg,
                    installedVersionCode = BuildConfig.VERSION_CODE,
                    installedVersionName = BuildConfig.VERSION_NAME,
                    prefs = prefs
                )
            }
        }

        val rawSession = runCatching { prefs.savedSessionJson.first() }.getOrDefault("")
        if (rawSession.isBlank()) return Result.success()

        val session = PreferencesRepository.decodePortalSession(rawSession)
            ?: return Result.success()
        if (!session.authenticated || session.token.isBlank()) return Result.success()

        val fetched = AdminAuthClient.listNotifications(
            token = session.token,
            limit = 20,
            offset = 0
        )
        return fetched.fold(
            onSuccess = { list ->
                MokPushNotificationManager.showNotificationsIfNew(
                    context = applicationContext,
                    notifications = list,
                    prefs = prefs,
                    userId = session.userId
                )
                Result.success()
            },
            onFailure = {
                Result.retry()
            }
        )
    }
}
