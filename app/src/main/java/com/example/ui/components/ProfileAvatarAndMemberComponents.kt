package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.PublicMemberProfile
import com.example.data.model.SeedData
import com.example.ui.screens.ProfileAvatarImage
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.BetmoViewModel
import com.example.util.IdentityValidators
import com.example.util.ProfileMediaActions
import kotlinx.coroutines.launch

@Composable
fun TelegramAvatarActionSheetDialog(
    avatarUrl: String,
    displayName: String,
    publicUsername: String,
    isUploading: Boolean,
    onViewFullScreen: () -> Unit,
    onChangePhoto: () -> Unit,
    onDeletePhoto: () -> Unit,
    onFeedbackMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmDelete by remember { mutableStateOf(false) }
    var busyAction by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = { if (!busyAction) onDismiss() }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        com.example.ui.components.MokSafeDialogInsetsFrame(
            scrimAlpha = 0.50f,
            onDismissRequest = { if (!busyAction) onDismiss() },
            outerHorizontalPadding = 16.dp,
            outerVerticalPadding = 12.dp
        ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = WarmWhite,
                border = BorderStroke(1.2.dp, GoldAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_avatar_options_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MokDeepNavy),
                            contentAlignment = Alignment.Center
                        ) {
                            ProfileAvatarImage(
                                avatarUrl = avatarUrl,
                                modifier = Modifier.fillMaxSize(),
                                applyDefaultTag = false
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            MokText(
                                text = displayName.ifBlank { "تصویر پروفایل" },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            if (publicUsername.isNotBlank()) {
                                MokText(
                                    text = "@${publicUsername.removePrefix("@")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DeepGold,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "بستن", tint = DarkBrown)
                        }
                    }

                    HorizontalDivider(color = GoldHairline)

                    if (avatarUrl.isNotBlank()) {
                        AvatarOptionRow(
                            icon = Icons.Default.Fullscreen,
                            label = "مشاهده تصویر پروفایل",
                            tint = DarkBrown,
                            testTag = "avatar_action_view",
                            onClick = {
                                onDismiss()
                                onViewFullScreen()
                            }
                        )
                    }

                    AvatarOptionRow(
                        icon = Icons.Default.CameraAlt,
                        label = if (avatarUrl.isBlank()) "انتخاب تصویر پروفایل" else "تغییر تصویر پروفایل",
                        tint = DeepGold,
                        enabled = !isUploading && !busyAction,
                        testTag = "avatar_action_change",
                        onClick = {
                            onDismiss()
                            onChangePhoto()
                        }
                    )

                    if (avatarUrl.isNotBlank()) {
                        AvatarOptionRow(
                            icon = Icons.Default.Download,
                            label = "ذخیره تصویر در گالری",
                            tint = TraditionalJade,
                            enabled = !busyAction,
                            testTag = "avatar_action_save",
                            onClick = {
                                busyAction = true
                                scope.launch {
                                    ProfileMediaActions.saveProfileImageToGallery(
                                        context = context,
                                        imageSource = avatarUrl,
                                        displayName = publicUsername.ifBlank { displayName }
                                    ).fold(
                                        onSuccess = { msg -> onFeedbackMessage(msg) },
                                        onFailure = { err ->
                                            onFeedbackMessage(err.localizedMessage ?: "ذخیره تصویر ناموفق بود.")
                                        }
                                    )
                                    busyAction = false
                                    onDismiss()
                                }
                            }
                        )

                        AvatarOptionRow(
                            icon = Icons.Default.Share,
                            label = "اشتراک‌گذاری تصویر پروفایل",
                            tint = MokDeepNavy,
                            enabled = !busyAction,
                            testTag = "avatar_action_share",
                            onClick = {
                                busyAction = true
                                scope.launch {
                                    ProfileMediaActions.shareProfileImage(
                                        context = context,
                                        imageSource = avatarUrl,
                                        displayName = displayName,
                                        publicUsername = publicUsername
                                    ).onFailure { err ->
                                        onFeedbackMessage(err.localizedMessage ?: "امکان اشتراک‌گذاری تصویر وجود ندارد.")
                                    }
                                    busyAction = false
                                    onDismiss()
                                }
                            }
                        )

                        AvatarOptionRow(
                            icon = Icons.Default.Delete,
                            label = "حذف تصویر پروفایل",
                            tint = ErrorRed,
                            enabled = !isUploading && !busyAction,
                            testTag = "avatar_action_delete",
                            onClick = { confirmDelete = true }
                        )
                    }
                }
            }
        }
    }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = WarmWhite,
            title = { MokText("حذف تصویر پروفایل", color = TextPrimary, fontWeight = FontWeight.Normal) },
            text = { MokText("آیا مطمئن هستید که می‌خواهید تصویر پروفایل خود را حذف کنید؟", color = TextPrimary) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDismiss()
                        onDeletePhoto()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = WarmWhite),
                    modifier = Modifier.testTag("avatar_action_delete_confirm")
                ) {
                    MokText("حذف تصویر", fontWeight = FontWeight.Normal)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    MokText("انصراف", color = TextPrimary)
                }
            }
        )
    }
}

@Composable
private fun AvatarOptionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    enabled: Boolean = true,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CreamBg,
        border = BorderStroke(0.8.dp, GoldHairline),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (enabled) tint else tint.copy(alpha = 0.45f), modifier = Modifier.size(22.dp))
            MokText(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) DarkBrown else DarkBrown.copy(alpha = 0.5f),
                fontWeight = FontWeight.Normal
            )
        }
    }
}

@Composable
fun ProfileAvatarFullscreenViewerDialog(
    avatarUrl: String,
    displayName: String,
    publicUsername: String,
    canEdit: Boolean,
    onChangePhoto: (() -> Unit)? = null,
    onDeletePhoto: (() -> Unit)? = null,
    onFeedbackMessage: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var scale by remember { mutableStateOf(1f) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.example.ui.components.MokSafeDialogInsetsFrame(scrimAlpha = 0f, backdropColor = LuxuryBlack) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                color = LuxuryBlack,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("profile_avatar_fullscreen_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            MokText(
                                text = displayName.ifBlank { "تصویر پروفایل" },
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal
                            )
                            if (publicUsername.isNotBlank()) {
                                MokText(
                                    text = "@${publicUsername.removePrefix("@")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = WarmWhite.copy(alpha = 0.8f)
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("profile_avatar_fullscreen_close")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "بستن نمایش تصویر", tint = WarmWhite)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .pointerInput(avatarUrl) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 4f)
                                    scale = newScale
                                    if (newScale > 1f) {
                                        offsetX += pan.x
                                        offsetY += pan.y
                                    } else {
                                        offsetX = 0f
                                        offsetY = 0f
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        ProfileAvatarImage(
                            avatarUrl = avatarUrl,
                            contentScale = ContentScale.Fit,
                            applyDefaultTag = false,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offsetX,
                                    translationY = offsetY
                                )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    ProfileMediaActions.saveProfileImageToGallery(
                                        context = context,
                                        imageSource = avatarUrl,
                                        displayName = publicUsername.ifBlank { displayName }
                                    ).fold(
                                        onSuccess = { msg -> onFeedbackMessage(msg) },
                                        onFailure = { err ->
                                            onFeedbackMessage(err.localizedMessage ?: "خطا در ذخیره تصویر")
                                        }
                                    )
                                }
                            },
                            border = BorderStroke(1.dp, GoldLight),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("fullscreen_avatar_save_btn")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = GoldLight, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            MokText("ذخیره", color = GoldLight)
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    ProfileMediaActions.shareProfileImage(
                                        context = context,
                                        imageSource = avatarUrl,
                                        displayName = displayName,
                                        publicUsername = publicUsername
                                    ).onFailure { err ->
                                        onFeedbackMessage(err.localizedMessage ?: "خطا در اشتراک‌گذاری")
                                    }
                                }
                            },
                            border = BorderStroke(1.dp, GoldLight),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("fullscreen_avatar_share_btn")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = GoldLight, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            MokText("اشتراک", color = GoldLight)
                        }
                        if (canEdit && onChangePhoto != null) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onChangePhoto()
                                },
                                border = BorderStroke(1.dp, GoldLight),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("fullscreen_avatar_change_btn")
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = GoldLight, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("تغییر", color = GoldLight)
                            }
                        }
                        if (canEdit && onDeletePhoto != null) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onDeletePhoto()
                                },
                                border = BorderStroke(1.dp, ErrorRed),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("fullscreen_avatar_delete_btn")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                MokText("حذف", color = ErrorRed)
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
fun PublicUsernameEditDialog(
    currentUsername: String,
    onSaveUsername: (newUsername: String, onDone: (Boolean, String?) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember(currentUsername) { mutableStateOf(currentUsername.removePrefix("@")) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    val liveNormalized = IdentityValidators.normalizePublicUsername(input)
    val liveValidationError = if (input.isNotBlank()) IdentityValidators.validatePublicUsername(input).second else null

    Dialog(
        onDismissRequest = { if (!saving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.example.ui.components.MokSafeDialogInsetsFrame(
            scrimAlpha = 0.50f,
            onDismissRequest = { if (!saving) onDismiss() }
        ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = WarmWhite,
                border = BorderStroke(1.2.dp, GoldAccent),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 460.dp)
                    .testTag("public_username_edit_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.AlternateEmail, contentDescription = null, tint = DeepGold)
                            MokText(
                                text = "تنظیم نام کاربری عمومی",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        IconButton(
                            enabled = !saving,
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "بستن", tint = DarkBrown)
                        }
                    }

                    MokText(
                        text = "نام کاربری عمومی (مانند @soheil_mok) شناسه قابل مشاهده شما در پروفایل و گفتگوهاست و باید یکتا باشد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.8f)
                    )

                    OutlinedTextField(
                        value = input,
                        onValueChange = {
                            input = it.lowercase()
                            errorText = null
                        },
                        label = { MokText("نام کاربری عمومی") },
                        leadingIcon = { MokText("@", fontWeight = FontWeight.Normal, color = DeepGold) },
                        singleLine = true,
                        isError = liveValidationError != null || errorText != null,
                        supportingText = {
                            MokText(
                                text = errorText ?: liveValidationError
                                ?: "فقط حروف کوچک انگلیسی (a-z)، اعداد (0-9) و زیرخط (_)؛ ۳ تا ۲۴ کاراکتر"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("public_username_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            enabled = !saving,
                            onClick = onDismiss,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            MokText("انصراف", color = TextPrimary)
                        }
                        Button(
                            enabled = !saving && liveValidationError == null && liveNormalized.length >= 3,
                            onClick = {
                                val err = IdentityValidators.validatePublicUsername(input).second
                                if (err != null) {
                                    errorText = err
                                } else {
                                    saving = true
                                    onSaveUsername(liveNormalized) { ok, msg ->
                                        saving = false
                                        if (ok) onDismiss() else errorText = msg ?: "خطا در ثبت نام کاربری"
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("public_username_save_btn")
                        ) {
                            MokText(if (saving) "در حال بررسی..." else "ثبت نام کاربری")
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
fun PublicMemberProfileDialog(
    state: BetmoViewModel.PublicMemberProfileUiState,
    viewerIsAdminOrOwner: Boolean,
    canStartDirectChat: Boolean = false,
    onStartDirectChat: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var showFullAvatar by remember { mutableStateOf(false) }
    val profile: PublicMemberProfile = state.profile ?: return

    Dialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        com.example.ui.components.MokSafeDialogInsetsFrame(
            scrimAlpha = 0.50f,
            onDismissRequest = onDismiss,
            outerHorizontalPadding = 16.dp,
            outerVerticalPadding = 12.dp
        ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = WarmWhite,
                border = BorderStroke(1.3.dp, GoldAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("public_member_profile_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MokText(
                            text = "پروفایل عمومی عضو",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("public_member_profile_close")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "بستن پروفایل", tint = DarkBrown)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(MokDeepNavy)
                                .then(
                                    if (profile.avatarUrl.isNotBlank()) Modifier.clickable { showFullAvatar = true }
                                    else Modifier
                                )
                                .testTag("public_member_profile_avatar"),
                            contentAlignment = Alignment.Center
                        ) {
                            ProfileAvatarImage(
                                avatarUrl = profile.avatarUrl,
                                modifier = Modifier.fillMaxSize(),
                                applyDefaultTag = false
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            MokText(
                                text = profile.displayName.ifBlank { "عضو جامعه MOK" },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.testTag("public_member_display_name")
                            )
                            if (profile.formattedUsername.isNotBlank()) {
                                MokText(
                                    text = profile.formattedUsername,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DeepGold,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.testTag("public_member_username")
                                )
                            }
                            if (profile.roleLabel.isNotBlank()) {
                                BetmoAccentBadge(
                                    text = profile.roleLabel,
                                    accentColor = MokDeepNavy
                                )
                            }
                        }
                    }

                    if (state.loading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = DeepGold, strokeWidth = 2.dp)
                            MokText("در حال دریافت اطلاعات عمومی...", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                        }
                    }

                    HorizontalDivider(color = GoldHairline)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (profile.positionLabel.isNotBlank()) {
                            PublicProfileInfoRow("جایگاه عضویت", profile.positionLabel)
                        }
                        val resolvedOrgTitle = remember(profile.organizationId) {
                            SeedData.defaultOrganizations.firstOrNull { it.id == profile.organizationId }?.name.orEmpty()
                        }
                        if (resolvedOrgTitle.isNotBlank()) {
                            PublicProfileInfoRow("تشکل فعال", resolvedOrgTitle)
                        }
                        if (profile.primaryInstrument.isNotBlank()) {
                            PublicProfileInfoRow("ساز / تخصص", profile.primaryInstrument)
                        }
                        if (profile.ageGroup.isNotBlank()) {
                            PublicProfileInfoRow("رده سنی", profile.ageGroup)
                        }
                        if (profile.goalSummary.isNotBlank()) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                MokText("معرفی و هدف هنری", style = MaterialTheme.typography.labelSmall, color = DarkBrown.copy(alpha = 0.7f))
                                MokText(profile.goalSummary, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                        if (viewerIsAdminOrOwner && profile.internalUserId.isNotBlank()) {
                            PublicProfileInfoRow("شناسه داخلی سیستم (مدیریت)", profile.internalUserId)
                        }
                    }

                    if (!state.errorMessage.isNullOrBlank() && profile.positionLabel.isBlank() && profile.primaryInstrument.isBlank()) {
                        MokText(
                            text = "جزئیات تکمیلی در حال حاضر در دسترس نیست.",
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkBrown.copy(alpha = 0.65f)
                        )
                    }

                    if (canStartDirectChat && onStartDirectChat != null) {
                        Button(
                            onClick = {
                                onDismiss()
                                onStartDirectChat()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DarkBrown,
                                contentColor = GoldLight
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("public_member_direct_chat_btn")
                        ) {
                            MokText("ارسال پیام خصوصی", fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }
        }
    }
    }

    if (showFullAvatar && profile.avatarUrl.isNotBlank()) {
        ProfileAvatarFullscreenViewerDialog(
            avatarUrl = profile.avatarUrl,
            displayName = profile.displayName,
            publicUsername = profile.publicUsername,
            canEdit = false,
            onDismiss = { showFullAvatar = false }
        )
    }
}

@Composable
private fun PublicProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MokText(text = label, style = MaterialTheme.typography.bodySmall, color = DarkBrown.copy(alpha = 0.72f))
        MokText(text = value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
    }
}
