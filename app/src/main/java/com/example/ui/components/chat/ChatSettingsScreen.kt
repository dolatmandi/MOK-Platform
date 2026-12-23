package com.example.ui.components.chat

import com.example.ui.cms.MokText

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ChatAppearancePreferences
import com.example.data.model.ChatBackgroundPresets
import java.io.InputStream

@Composable
fun ChatSettingsScreenDialog(
    currentPreferences: ChatAppearancePreferences,
    onApplyPreferences: (ChatAppearancePreferences) -> Unit,
    onUploadCustomBackground: (
        fileName: String,
        sizeBytes: Long,
        mimeType: String,
        openStream: () -> InputStream?
    ) -> Unit,
    onDismiss: () -> Unit,
    authToken: String = "",
    pendingUploadedCustomUrl: String? = null,
    onClearPendingCustomUrl: () -> Unit = {}
) {
    val context = LocalContext.current
    var draftPrefs by remember(currentPreferences) { mutableStateOf(currentPreferences) }

    val dismissWithoutApplying = {
        onClearPendingCustomUrl()
        onDismiss()
    }

    // Reflect newly uploaded customBackgroundUrl returned asynchronously from ViewModel into draft preview
    LaunchedEffect(pendingUploadedCustomUrl, currentPreferences.customBackgroundUrl) {
        val uploaded = pendingUploadedCustomUrl?.takeIf { it.isNotBlank() }
            ?: currentPreferences.customBackgroundUrl.takeIf {
                it.isNotBlank() && it != draftPrefs.customBackgroundUrl
            }
        if (!uploaded.isNullOrBlank() && uploaded != draftPrefs.customBackgroundUrl) {
            draftPrefs = draftPrefs.copy(
                backgroundId = ChatBackgroundPresets.CUSTOM_GALLERY_ID,
                customBackgroundUrl = uploaded
            )
        }
    }

    val draftPalette = rememberChatPalette(draftPrefs.themeMode)

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            var fileName = "chat_wallpaper_${System.currentTimeMillis()}.jpg"
            var sizeBytes = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) fileName = cursor.getString(nameIdx).orEmpty().ifBlank { fileName }
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
            val mimeType = context.contentResolver.getType(uri).orEmpty().ifBlank { "image/jpeg" }
            draftPrefs = draftPrefs.copy(
                backgroundId = ChatBackgroundPresets.CUSTOM_GALLERY_ID,
                customBackgroundUrl = uri.toString()
            )
            onUploadCustomBackground(fileName, sizeBytes, mimeType) {
                context.contentResolver.openInputStream(uri)
            }
        }
    }

    Dialog(
        onDismissRequest = dismissWithoutApplying,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.example.ui.components.MokSafeDialogInsetsFrame(scrimAlpha = 0f, backdropColor = draftPalette.composerFieldBg) {
        BackHandler(onBack = dismissWithoutApplying)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                color = draftPalette.composerFieldBg,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("chat_settings_screen")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header
                    Surface(
                        color = draftPalette.headerBackground,
                        border = BorderStroke(0.6.dp, draftPalette.headerBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = dismissWithoutApplying,
                                    modifier = Modifier.size(48.dp).testTag("chat_settings_back_btn")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "بازگشت",
                                        tint = draftPalette.headerContent
                                    )
                                }
                                MokText(
                                    text = "ظاهر و پس‌زمینه گفتگو",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = draftPalette.headerContent,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            Button(
                                onClick = {
                                    onApplyPreferences(draftPrefs)
                                    onClearPendingCustomUrl()
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = draftPalette.accent,
                                    contentColor = draftPalette.onAccent
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("chat_settings_apply_btn")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                MokText(" اعمال", fontWeight = FontWeight.Normal)
                            }
                        }
                    }

                    // Scrollable Settings Body
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        MokText(
                            text = "پیش‌نمایش زنده گفتگو",
                            style = MaterialTheme.typography.titleSmall,
                            color = draftPalette.headerContent,
                            fontWeight = FontWeight.Normal
                        )

                        ChatLivePreviewCard(
                            preferences = draftPrefs,
                            previewPalette = draftPalette,
                            authToken = authToken
                        )

                        ChatThemeModeSection(
                            selectedMode = draftPrefs.themeMode,
                            palette = draftPalette,
                            onSelectMode = { mode ->
                                draftPrefs = draftPrefs.copy(themeMode = mode)
                            },
                            patternEnabled = draftPrefs.patternEnabled,
                            onTogglePattern = { enabled ->
                                draftPrefs = draftPrefs.copy(patternEnabled = enabled)
                            },
                            dimAmount = draftPrefs.dimAmount,
                            onDimChange = { dim ->
                                draftPrefs = draftPrefs.copy(dimAmount = dim)
                            }
                        )

                        ChatBackgroundPickerSection(
                            preferences = draftPrefs,
                            palette = draftPalette,
                            authToken = authToken,
                            onSelectPreset = { preset ->
                                draftPrefs = draftPrefs.copy(backgroundId = preset.id)
                            },
                            onPickCustomGallery = {
                                galleryPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRestoreDefault = {
                                draftPrefs = draftPrefs.copy(
                                    backgroundId = ChatBackgroundPresets.DEFAULT_ID,
                                    patternEnabled = true,
                                    dimAmount = 0.15f
                                )
                            }
                        )

                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
        }
    }
}
