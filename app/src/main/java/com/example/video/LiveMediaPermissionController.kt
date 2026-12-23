package com.example.video

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite

data class LiveMediaPermissionStatus(
    val hasCamera: Boolean,
    val hasAudio: Boolean
) {
    fun satisfiedFor(requireCamera: Boolean): Boolean =
        hasAudio && (!requireCamera || hasCamera)
}

fun checkLiveMediaPermissions(context: Context): LiveMediaPermissionStatus {
    val cam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    val mic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    return LiveMediaPermissionStatus(hasCamera = cam, hasAudio = mic)
}

fun openAppPermissionSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

class LiveMediaPermissionController(
    val status: LiveMediaPermissionStatus,
    val requestPermissions: (requireCamera: Boolean) -> Unit,
    val openSettings: () -> Unit
)

/**
 * Compose controller for runtime `CAMERA` + `RECORD_AUDIO` permissions with rationale dialog,
 * explicit denied state, and direct "Open App Settings" fallback.
 */
@Composable
fun rememberLiveMediaPermissionController(
    onResult: (LiveMediaPermissionStatus) -> Unit = {}
): LiveMediaPermissionController {
    val context = LocalContext.current
    var status by remember { mutableStateOf(checkLiveMediaPermissions(context)) }
    var showRationaleForCamera by remember { mutableStateOf<Boolean?>(null) }
    var showDeniedDialog by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val latest = checkLiveMediaPermissions(context)
        status = latest
        onResult(latest)
        val requiredDenied = results.entries.any { !it.value }
        if (requiredDenied) {
            showDeniedDialog = true
        }
    }

    val controller = remember(status) {
        LiveMediaPermissionController(
            status = status,
            requestPermissions = { requireCamera ->
                val current = checkLiveMediaPermissions(context)
                status = current
                if (current.satisfiedFor(requireCamera)) {
                    onResult(current)
                } else {
                    showRationaleForCamera = requireCamera
                }
            },
            openSettings = { openAppPermissionSettings(context) }
        )
    }

    showRationaleForCamera?.let { requireCam ->
        AlertDialog(
            onDismissRequest = { showRationaleForCamera = null },
            containerColor = WarmWhite,
            title = {
                Text(
                    text = if (requireCam) "دسترسی دوربین و میکروفون" else "دسترسی میکروفون",
                    color = MokDeepNavy
                )
            },
            text = {
                Text(
                    text = if (requireCam) {
                        "برای شرکت فعال و پخش تصویر و صدا در اتاق زنده، اجازه دسترسی به دوربین و میکروفون مورد نیاز است."
                    } else {
                        "برای صحبت کردن در این اتاق زنده صوتی، اجازه دسترسی به میکروفون مورد نیاز است."
                    },
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRationaleForCamera = null
                        val perms = if (requireCam) {
                            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                        } else {
                            arrayOf(Manifest.permission.RECORD_AUDIO)
                        }
                        launcher.launch(perms)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TraditionalJade, contentColor = WarmWhite),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("live_perm_rationale_allow_btn")
                ) {
                    Text("تأیید و ادامه")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRationaleForCamera = null },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("live_perm_rationale_cancel_btn")
                ) {
                    Text("فعلاً نه", color = TextPrimary)
                }
            }
        )
    }

    if (showDeniedDialog) {
        AlertDialog(
            onDismissRequest = { showDeniedDialog = false },
            containerColor = WarmWhite,
            title = { Text("مجوز دسترسی رد شد", color = MokDeepNavy) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "بدون مجوز میکروفون یا دوربین امکان ارسال صدا/تصویر وجود ندارد. می‌توانید همچنان به‌عنوان شنونده/تماشاگر در اتاق بمانید یا مجوزها را از تنظیمات برنامه فعال کنید.",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeniedDialog = false
                        openAppPermissionSettings(context)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = WarmWhite),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("live_perm_open_settings_btn")
                ) {
                    Text("باز کردن تنظیمات")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = { showDeniedDialog = false },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("ادامه به‌عنوان تماشاگر", color = TextPrimary)
                    }
                }
            }
        )
    }

    return controller
}
