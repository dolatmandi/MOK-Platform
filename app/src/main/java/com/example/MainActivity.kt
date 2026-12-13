package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.notifications.MokPushNotificationManager
import com.example.notifications.NotificationLaunchPayload
import com.example.ui.navigation.BetmoRootApp
import com.example.ui.theme.BetmoTheme

class MainActivity : ComponentActivity() {
  private var pendingNotificationPayload by mutableStateOf<NotificationLaunchPayload?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    MokPushNotificationManager.ensureChannel(this)
    extractNotificationRoute(intent)
    setContent {
      BetmoTheme {
        BetmoRootApp(
          initialNotificationPayload = pendingNotificationPayload,
          onConsumeNotificationPayload = { pendingNotificationPayload = null }
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    extractNotificationRoute(intent)
  }

  private fun extractNotificationRoute(intent: Intent?) {
    val payload = MokPushNotificationManager.extractLaunchPayload(intent)
    if (payload != null) {
      pendingNotificationPayload = payload
    }
  }
}

