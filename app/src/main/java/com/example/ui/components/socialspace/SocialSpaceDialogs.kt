package com.example.ui.components.socialspace

import com.example.ui.cms.MokText

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CommunityRole
import com.example.data.model.SocialSpaceActivityStatus
import com.example.data.model.SocialSpaceMember
import com.example.data.model.SocialSpaceOverview
import com.example.data.model.SocialSpacePermissions
import org.json.JSONObject

internal data class PickedUriMeta(
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long
)

internal fun queryPickedUriMeta(context: Context, uri: Uri): PickedUriMeta {
    var name = "file_${System.currentTimeMillis()}"
    var size = 0L
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) name = c.getString(nameIdx).orEmpty().ifBlank { name }
                if (sizeIdx >= 0 && !c.isNull(sizeIdx)) size = c.getLong(sizeIdx).coerceAtLeast(0L)
            }
        }
    }
    val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty().ifBlank { "application/octet-stream" }
    return PickedUriMeta(fileName = name, mimeType = mime, sizeBytes = size)
}

internal fun readUriBytesBounded(context: Context, uri: Uri, maxBytes: Int = 12 * 1024 * 1024): ByteArray? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buf = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val n = input.read(chunk)
                if (n <= 0) break
                total += n
                if (total > maxBytes) return null
                buf.write(chunk, 0, n)
            }
            buf.toByteArray()
        }
    }.getOrNull()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditSocialSpaceInfoDialog(
    overview: SocialSpaceOverview,
    palette: SocialSpacePalette,
    onUploadSpaceMedia: (fileName: String, bytes: ByteArray, mime: String, onUploaded: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (JSONObject) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(overview.name) }
    var subtitle by remember { mutableStateOf(overview.subtitle) }
    var description by remember { mutableStateOf(overview.description) }
    var address by remember { mutableStateOf(overview.address) }
    var rulesText by remember { mutableStateOf(overview.rulesText) }
    var logoUrl by remember { mutableStateOf(overview.logoUrl) }
    var bannerUrl by remember { mutableStateOf(overview.bannerUrl) }
    var activityStatus by remember { mutableStateOf(overview.activityStatus) }
    var uploadingLogo by remember { mutableStateOf(false) }
    var uploadingBanner by remember { mutableStateOf(false) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val meta = queryPickedUriMeta(context, uri)
            val bytes = readUriBytesBounded(context, uri) ?: return@rememberLauncherForActivityResult
            uploadingLogo = true
            onUploadSpaceMedia(meta.fileName, bytes, meta.mimeType) { url ->
                logoUrl = url
                uploadingLogo = false
            }
        }
    }
    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val meta = queryPickedUriMeta(context, uri)
            val bytes = readUriBytesBounded(context, uri) ?: return@rememberLauncherForActivityResult
            uploadingBanner = true
            onUploadSpaceMedia(meta.fileName, bytes, meta.mimeType) { url ->
                bannerUrl = url
                uploadingBanner = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { MokText("ویرایش اطلاعات مجموعه", fontWeight = FontWeight.Normal) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { MokText("نام مجموعه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { MokText("زیرعنوان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { MokText("توضیحات") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                MokText("وضعیت فعالیت", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SocialSpaceActivityStatus.entries.forEach { st ->
                        FilterChip(
                            selected = activityStatus == st,
                            onClick = { activityStatus = st },
                            label = { MokText(st.labelFa) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !uploadingLogo,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        MokText(if (uploadingLogo) "در حال ارسال..." else "تغییر لوگو", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !uploadingBanner,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        MokText(if (uploadingBanner) "در حال ارسال..." else "تغییر بنر", style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { MokText("نشانی یا راه ارتباطی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = rulesText, onValueChange = { rulesText = it }, label = { MokText("قوانین مجموعه") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) return@Button
                    val patch = JSONObject().apply {
                        put("name", name.trim())
                        put("subtitle", subtitle.trim())
                        put("description", description.trim())
                        put("address", address.trim())
                        put("rulesText", rulesText.trim())
                        put("logoUrl", logoUrl.trim())
                        put("bannerUrl", bannerUrl.trim())
                        put("activityStatus", activityStatus.wireValue)
                    }
                    onSave(patch)
                },
                enabled = name.isNotBlank() && !uploadingLogo && !uploadingBanner,
                colors = ButtonDefaults.buttonColors(containerColor = palette.activeBlue, contentColor = palette.onActiveBlue)
            ) {
                MokText("ذخیره تغییرات", fontWeight = FontWeight.Normal)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { MokText("انصراف") }
        }
    )
}

@Composable
fun CreateAnnouncementDialog(
    palette: SocialSpacePalette,
    onUploadSpaceMedia: (fileName: String, bytes: ByteArray, mime: String, onUploaded: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (title: String, body: String, attachmentUrl: String, attachmentName: String, attachmentMime: String, isPinned: Boolean, alsoPostToChat: Boolean) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var attachmentUrl by remember { mutableStateOf("") }
    var attachmentName by remember { mutableStateOf("") }
    var attachmentMime by remember { mutableStateOf("") }
    var isPinned by remember { mutableStateOf(false) }
    var alsoPostToChat by remember { mutableStateOf(true) }
    var uploading by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val meta = queryPickedUriMeta(context, uri)
            val bytes = readUriBytesBounded(context, uri) ?: return@rememberLauncherForActivityResult
            uploading = true
            onUploadSpaceMedia(meta.fileName, bytes, meta.mimeType) { url ->
                attachmentUrl = url
                attachmentName = meta.fileName
                attachmentMime = meta.mimeType
                uploading = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { MokText("انتشار اطلاعیه جدید", fontWeight = FontWeight.Normal) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { MokText("عنوان اطلاعیه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { MokText("متن اطلاعیه") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                    enabled = !uploading,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    MokText(if (uploading) "در حال بارگذاری..." else attachmentName.ifBlank { "افزودن پیوست (اختیاری)" })
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { isPinned = !isPinned }) {
                    Checkbox(checked = isPinned, onCheckedChange = { isPinned = it })
                    MokText("سنجاق در بالای فهرست اطلاعیه‌ها")
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { alsoPostToChat = !alsoPostToChat }) {
                    Checkbox(checked = alsoPostToChat, onCheckedChange = { alsoPostToChat = it })
                    MokText("ارسال هم‌زمان در گفتگوی عمومی")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(title.trim(), body.trim(), attachmentUrl, attachmentName, attachmentMime, isPinned, alsoPostToChat) },
                enabled = title.isNotBlank() && body.isNotBlank() && !uploading,
                colors = ButtonDefaults.buttonColors(containerColor = palette.activeBlue, contentColor = palette.onActiveBlue)
            ) { MokText("انتشار", fontWeight = FontWeight.Normal) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { MokText("انصراف") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateExclusiveContentDialog(
    initialContentType: String = "POST",
    palette: SocialSpacePalette,
    onUploadSpaceMedia: (fileName: String, bytes: ByteArray, mime: String, onUploaded: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (title: String, body: String, contentType: String, mediaUrl: String, fileName: String, fileMime: String, membersOnly: Boolean) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var contentType by remember { mutableStateOf(initialContentType) }
    var mediaUrl by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf("") }
    var fileMime by remember { mutableStateOf("") }
    var membersOnly by remember { mutableStateOf(true) }
    var uploading by remember { mutableStateOf(false) }

    val types = listOf(
        "POST" to "مطلب",
        "ARTICLE" to "مقاله",
        "IMAGE" to "تصویر",
        "VIDEO" to "ویدئو",
        "AUDIO" to "صوت",
        "DOCUMENT" to "سند"
    )
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val meta = queryPickedUriMeta(context, uri)
            val bytes = readUriBytesBounded(context, uri) ?: return@rememberLauncherForActivityResult
            uploading = true
            onUploadSpaceMedia(meta.fileName, bytes, meta.mimeType) { url ->
                mediaUrl = url
                fileName = meta.fileName
                fileMime = meta.mimeType
                uploading = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { MokText("افزودن محتوای اختصاصی", fontWeight = FontWeight.Normal) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { MokText("عنوان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { MokText("توضیحات یا متن") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    types.forEach { (key, label) ->
                        FilterChip(selected = contentType == key, onClick = { contentType = key }, label = { MokText(label) })
                    }
                }
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                    enabled = !uploading,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    MokText(if (uploading) "در حال بارگذاری..." else fileName.ifBlank { "انتخاب فایل یا رسانه" })
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { membersOnly = !membersOnly }) {
                    Checkbox(checked = membersOnly, onCheckedChange = { membersOnly = it })
                    MokText("فقط قابل مشاهده برای اعضای فعال")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(title.trim(), body.trim(), contentType, mediaUrl, fileName, fileMime, membersOnly) },
                enabled = title.isNotBlank() && !uploading,
                colors = ButtonDefaults.buttonColors(containerColor = palette.activeBlue, contentColor = palette.onActiveBlue)
            ) { MokText("ثبت محتوا", fontWeight = FontWeight.Normal) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { MokText("انصراف") } }
    )
}

@Composable
fun SocialSpaceRolePickerDialog(
    member: SocialSpaceMember,
    permissions: SocialSpacePermissions,
    palette: SocialSpacePalette,
    onDismiss: () -> Unit,
    onConfirm: (CommunityRole) -> Unit
) {
    val assignable = remember(permissions.canAssignCommunityManager, permissions.canAssignChatModerator) {
        buildList {
            if (permissions.canAssignCommunityManager) add(CommunityRole.COMMUNITY_MANAGER)
            if (permissions.canAssignChatModerator) add(CommunityRole.CHAT_MODERATOR)
            add(CommunityRole.MEMBER)
        }
    }
    var selected by remember {
        mutableStateOf(if (member.communityRole in assignable) member.communityRole else assignable.last())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { MokText("تغییر نقش ${member.displayName}", fontWeight = FontWeight.Normal) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                assignable.forEach { role ->
                    val desc = when (role) {
                        CommunityRole.COMMUNITY_MANAGER -> "مدیریت اطلاعات، اعضا، درخواست‌ها، اطلاعیه‌ها و محتوا"
                        CommunityRole.CHAT_MODERATOR -> "مدیریت و سنجاق پیام‌ها و مسدودسازی اعضای عادی"
                        CommunityRole.MEMBER -> "عضویت عادی و مشارکت در گفتگوی عمومی"
                        else -> ""
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (selected == role) palette.activeBlue else palette.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable { selected = role }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selected == role, onClick = { selected = role })
                            Column {
                                MokText(role.labelFa, fontWeight = FontWeight.Normal, style = MaterialTheme.typography.bodyMedium)
                                if (desc.isNotBlank()) {
                                    MokText(desc, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selected) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.activeBlue, contentColor = palette.onActiveBlue)
            ) { MokText("ذخیره نقش", fontWeight = FontWeight.Normal) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { MokText("انصراف") } }
    )
}

@Composable
fun SocialSpaceConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    requireReason: Boolean = false,
    isDestructive: Boolean = true,
    palette: SocialSpacePalette,
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { MokText(title, fontWeight = FontWeight.Normal) },
        text = {
            androidx.compose.foundation.layout.Column(
                modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MokText(message, style = MaterialTheme.typography.bodyMedium)
                if (requireReason) {
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { MokText("دلیل (اختیاری)") },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason.trim()) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) palette.danger else palette.activeBlue,
                    contentColor = if (isDestructive) androidx.compose.ui.graphics.Color.White else palette.onActiveBlue
                )
            ) { MokText(confirmLabel, fontWeight = FontWeight.Normal) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { MokText("انصراف") } }
    )
}
