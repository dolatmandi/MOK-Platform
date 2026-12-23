package com.example.ui.screens

import com.example.ui.cms.MokText

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppReleaseManifest
import com.example.data.model.AppUpdateMode
import com.example.data.model.ReleaseRepositorySnapshot
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokAdminPalette
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.util.JalaliCalendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private fun formatBytesFa(bytes: Long): String {
    if (bytes <= 0L) return "۰ کیلوبایت"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return "${kb.toInt().coerceAtLeast(1)} کیلوبایت"
    return String.format(Locale.US, "%.1f مگابایت", kb / 1024.0)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminReleaseRepositorySection(
    snapshot: ReleaseRepositorySnapshot,
    isBusy: Boolean,
    uploadProgress: Float,
    onRefreshRepository: () -> Unit,
    onUploadPackage: (
        fileName: String,
        bytes: ByteArray,
        versionCode: Int,
        versionName: String,
        minSupportedVersionCode: Int,
        updateMode: String,
        releaseNotes: String,
        expectedSha256: String
    ) -> Unit,
    onVerifyRelease: (String) -> Unit,
    onPromoteRelease: (
        releaseId: String,
        confirmPublish: Boolean,
        confirmRollback: Boolean,
        updateMode: String,
        minSupportedVersionCode: Int,
        releaseNotes: String
    ) -> Unit,
    onRollbackRelease: (releaseId: String, confirmRollback: Boolean) -> Unit,
    onDeleteStagedRelease: (releaseId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedFileName by remember { mutableStateOf("") }
    var selectedFileBytes by remember { mutableStateOf<ByteArray?>(null) }
    var uploadVersionName by remember { mutableStateOf("") }
    var uploadVersionCodeText by remember { mutableStateOf("") }
    var uploadMinCodeText by remember { mutableStateOf("") }
    var uploadMode by remember { mutableStateOf(AppUpdateMode.OPTIONAL) }
    var uploadNotes by remember { mutableStateOf("") }
    var uploadExpectedSha by remember { mutableStateOf("") }
    var localUploadError by remember { mutableStateOf<String?>(null) }

    var pendingPromote by remember { mutableStateOf<AppReleaseManifest?>(null) }
    var pendingDelete by remember { mutableStateOf<AppReleaseManifest?>(null) }
    var pendingRollback by remember { mutableStateOf<AppReleaseManifest?>(null) }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        localUploadError = null
        scope.launch {
            val readResult = withContext(Dispatchers.IO) {
                runCatching {
                    var displayName = "mok-release.apk"
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) {
                            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) {
                                val candidate = c.getString(idx).orEmpty().trim()
                                if (candidate.isNotBlank()) displayName = candidate
                            }
                        }
                    }
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("امکان خواندن فایل انتخاب‌شده وجود ندارد.")
                    displayName to bytes
                }
            }
            readResult.fold(
                onSuccess = { (name, bytes) ->
                    val maxBytes = snapshot.maxReleaseBytes.coerceAtLeast(10L * 1024L * 1024L)
                    when {
                        bytes.isEmpty() -> localUploadError = "فایل انتخاب‌شده خالی است."
                        bytes.size.toLong() > maxBytes -> localUploadError = "حجم فایل از سقف مجاز سرور (${formatBytesFa(maxBytes)}) بیشتر است."
                        !name.lowercase(Locale.US).let { it.endsWith(".apk") || it.endsWith(".aab") || it.endsWith(".zip") } ->
                            localUploadError = "فرمت فایل مجاز نیست؛ فقط APK، AAB یا ZIP پذیرفته می‌شود."
                        else -> {
                            selectedFileName = name
                            selectedFileBytes = bytes
                        }
                    }
                },
                onFailure = { err ->
                    localUploadError = err.localizedMessage ?: "خطا در انتخاب فایل نسخه"
                }
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MokAdminPalette.Surface,
        border = BorderStroke(1.dp, MokAdminPalette.Border),
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_release_repo_section")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(20.dp))
                    Column {
                        MokText(
                            text = "مخزن مرکزی نسخه‌ها روی سرور",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = MokDeepNavy
                        )
                        MokText(
                            text = "نگهداری امن فایل‌ها، بررسی SHA-256 و بازگشت اضطراری",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = MokAdminPalette.TextSecondary
                        )
                    }
                }
                OutlinedButton(
                    onClick = onRefreshRepository,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("release_repo_refresh_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "به‌روزرسانی مخزن", modifier = Modifier.size(16.dp))
                }
            }

            // Folder Status Chips + Backup & Storage Summary
            if (snapshot.folders.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    snapshot.folders.forEach { folder ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (folder.exists) Color(0xFFEAF7F0) else Color(0xFFFEECEC),
                            border = BorderStroke(
                                0.8.dp,
                                if (folder.exists) Color(0xFF9CD4B6) else Color(0xFFF5B5B5)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (folder.exists) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = if (folder.exists) Color(0xFF1F6F5B) else MokAdminPalette.Danger,
                                    modifier = Modifier.size(13.dp)
                                )
                                MokText(
                                    text = folder.name,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = MokDeepNavy
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MokAdminPalette.SurfaceAlt,
                border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MokText(
                        text = "حجم ذخیره‌شده: ${formatBytesFa(snapshot.totalStoredBytes)}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = MokAdminPalette.TextPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(15.dp))
                        MokText(
                            text = "${snapshot.backups.size} پشتیبان آماده بازگشت",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = MokAdminPalette.TextSecondary
                        )
                    }
                }
            }

            HorizontalDivider(color = MokAdminPalette.Border)

            // Upload Candidate Release to staging/
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MokText(
                    text = "بارگذاری نسخه جدید در فضای انتظار (staging)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = MokDeepNavy
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GoldAccent.copy(alpha = 0.09f),
                    border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MokText(
                        text = "بارگذاری فایل فقط نسخه را در پوشه staging ذخیره می‌کند و برای کاربران فعال نمی‌شود؛ پس از بررسی صحت فایل و تأیید نهایی شما منتشر خواهد شد.",
                        fontSize = 11.5.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Normal,
                        color = MokAdminPalette.TextPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                OutlinedButton(
                    onClick = {
                        documentPicker.launch(
                            arrayOf(
                                "application/vnd.android.package-archive",
                                "application/zip",
                                "application/octet-stream"
                            )
                        )
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("release_repo_pick_file_btn")
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    MokText(
                        text = if (selectedFileBytes != null) {
                            "$selectedFileName (${formatBytesFa(selectedFileBytes!!.size.toLong())})"
                        } else {
                            "انتخاب فایل نسخه (APK / AAB / ZIP)"
                        },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Normal
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = uploadVersionName,
                        onValueChange = { uploadVersionName = it },
                        label = { MokText("نام نسخه (مثلاً 1.3)", fontSize = 11.5.sp, fontWeight = FontWeight.Normal) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("release_repo_version_name_input")
                    )
                    OutlinedTextField(
                        value = uploadVersionCodeText,
                        onValueChange = { v -> uploadVersionCodeText = v.filter { it.isDigit() } },
                        label = { MokText("کد نسخه (عدد)", fontSize = 11.5.sp, fontWeight = FontWeight.Normal) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("release_repo_version_code_input")
                    )
                }

                OutlinedTextField(
                    value = uploadMinCodeText,
                    onValueChange = { v -> uploadMinCodeText = v.filter { it.isDigit() } },
                    label = { MokText("حداقل کد نسخه مجاز (اختیاری)", fontSize = 11.5.sp, fontWeight = FontWeight.Normal) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AppUpdateMode.entries.forEach { mode ->
                        FilterChip(
                            selected = uploadMode == mode,
                            onClick = { uploadMode = mode },
                            label = { MokText(mode.labelFa, fontSize = 11.5.sp, fontWeight = FontWeight.Normal) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MokDeepNavy,
                                selectedLabelColor = GoldLight
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = uploadNotes,
                    onValueChange = { uploadNotes = it },
                    label = { MokText("توضیحات تغییرات این نسخه", fontSize = 11.5.sp, fontWeight = FontWeight.Normal) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = uploadExpectedSha,
                    onValueChange = { uploadExpectedSha = it },
                    label = { MokText("امضای SHA-256 مورد انتظار (اختیاری)", fontSize = 11.5.sp, fontWeight = FontWeight.Normal) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!localUploadError.isNullOrBlank()) {
                    MokText(
                        text = localUploadError!!,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = MokAdminPalette.Danger
                    )
                }

                if (uploadProgress > 0f) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { uploadProgress.coerceIn(0f, 1f) },
                            color = GoldAccent,
                            trackColor = MokAdminPalette.Border,
                            modifier = Modifier.fillMaxWidth().height(6.dp)
                        )
                        MokText(
                            text = "در حال ارسال به فضای انتظار سرور: ${(uploadProgress * 100f).toInt()}٪",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal,
                            color = MokAdminPalette.TextSecondary
                        )
                    }
                }

                Button(
                    onClick = {
                        val bytes = selectedFileBytes
                        val vCode = uploadVersionCodeText.toIntOrNull() ?: 0
                        when {
                            bytes == null || bytes.isEmpty() -> localUploadError = "ابتدا فایل نسخه را انتخاب کنید."
                            uploadVersionName.isBlank() -> localUploadError = "نام نسخه را وارد کنید."
                            vCode <= 0 -> localUploadError = "کد نسخه باید یک عدد مثبت باشد."
                            else -> {
                                localUploadError = null
                                onUploadPackage(
                                    selectedFileName,
                                    bytes,
                                    vCode,
                                    uploadVersionName.trim(),
                                    uploadMinCodeText.toIntOrNull() ?: 0,
                                    uploadMode.key,
                                    uploadNotes.trim(),
                                    uploadExpectedSha.trim().lowercase(Locale.US)
                                )
                                selectedFileBytes = null
                                selectedFileName = ""
                                uploadExpectedSha = ""
                            }
                        }
                    },
                    enabled = !isBusy && selectedFileBytes != null,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("release_repo_upload_btn")
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    MokText("بارگذاری در staging (بدون فعال‌سازی)", fontSize = 13.sp, fontWeight = FontWeight.Normal)
                }
            }

            HorizontalDivider(color = MokAdminPalette.Border)

            // Staged / Verified Candidates awaiting approval
            MokText(
                text = "نسخه‌های در انتظار بررسی و تأیید (${snapshot.stagedReleases.size})",
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                color = MokDeepNavy
            )
            if (snapshot.stagedReleases.isEmpty()) {
                MokText(
                    text = "در حال حاضر هیچ فایل نسخه‌ای در فضای staging وجود ندارد.",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = MokAdminPalette.TextSecondary
                )
            } else {
                snapshot.stagedReleases.forEach { rel ->
                    ReleaseManifestRowCard(
                        manifest = rel,
                        isBusy = isBusy,
                        isPublishedArea = false,
                        onVerify = { onVerifyRelease(rel.releaseId) },
                        onPromote = { pendingPromote = rel },
                        onDelete = { pendingDelete = rel },
                        onRollback = null
                    )
                }
            }

            HorizontalDivider(color = MokAdminPalette.Border)

            // Published & Healthy Archived Releases
            MokText(
                text = "نسخه فعال و نسخه‌های سالم قبلی (${snapshot.publishedReleases.size})",
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                color = MokDeepNavy
            )
            if (snapshot.publishedReleases.isEmpty()) {
                MokText(
                    text = "هنوز هیچ فایل نسخه‌ای در پوشه releases منتشر نشده است.",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = MokAdminPalette.TextSecondary
                )
            } else {
                snapshot.publishedReleases.forEach { rel ->
                    val isActive = rel.releaseId == snapshot.activeRelease?.releaseId || rel.status == "PUBLISHED"
                    ReleaseManifestRowCard(
                        manifest = rel,
                        isBusy = isBusy,
                        isPublishedArea = true,
                        onVerify = { onVerifyRelease(rel.releaseId) },
                        onPromote = null,
                        onDelete = null,
                        onRollback = if (!isActive && rel.integrityVerified) {
                            { pendingRollback = rel }
                        } else null
                    )
                }
            }
        }
    }

    // Confirmation: Promote verified staged release to production
    pendingPromote?.let { rel ->
        AlertDialog(
            onDismissRequest = { pendingPromote = null },
            modifier = Modifier.testTag("release_repo_promote_dialog"),
            title = { MokText("تأیید نهایی انتشار رسمی نسخه", fontWeight = FontWeight.Normal, color = MokDeepNavy) },
            text = {
                MokText(
                    text = "نسخه ${rel.versionName.ifBlank { rel.versionCode.toString() }} (کد ${rel.versionCode}) پس از ذخیره خودکار نسخه پشتیبان به پوشه releases منتقل شده و برای کاربران فعال می‌شود. امضای SHA-256: ${rel.shortSha256}",
                    fontSize = 12.5.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Normal
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = rel
                        pendingPromote = null
                        val needsRollbackConfirm = (snapshot.activeRelease?.versionCode ?: 0) > target.versionCode
                        onPromoteRelease(
                            target.releaseId,
                            true,
                            needsRollbackConfirm,
                            target.updateMode,
                            target.minSupportedVersionCode,
                            target.releaseNotes
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = MokMidnight),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("release_repo_promote_confirm_btn")
                ) { MokText("تأیید و انتشار رسمی", fontWeight = FontWeight.Normal) }
            },
            dismissButton = {
                TextButton(onClick = { pendingPromote = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    MokText("انصراف", fontWeight = FontWeight.Normal)
                }
            }
        )
    }

    // Confirmation: Delete staged release
    pendingDelete?.let { rel ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { MokText("حذف فایل نسخه در انتظار", fontWeight = FontWeight.Normal, color = MokDeepNavy) },
            text = {
                MokText(
                    text = "آیا از حذف فایل ${rel.fileName} از فضای انتظار (staging) اطمینان دارید؟",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Normal
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = rel
                        pendingDelete = null
                        onDeleteStagedRelease(target.releaseId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Danger, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { MokText("حذف فایل", fontWeight = FontWeight.Normal) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    MokText("انصراف", fontWeight = FontWeight.Normal)
                }
            }
        )
    }

    // Confirmation: Rollback to healthy archived release
    pendingRollback?.let { rel ->
        AlertDialog(
            onDismissRequest = { pendingRollback = null },
            modifier = Modifier.testTag("release_repo_rollback_dialog"),
            title = { MokText("تأیید بازگشت به نسخه سالم قبلی", fontWeight = FontWeight.Normal, color = MokDeepNavy) },
            text = {
                MokText(
                    text = "آیا مطمئن هستید که مخزن مرکزی و وضعیت انتشار کاربران به نسخه سالم ${rel.versionName.ifBlank { rel.versionCode.toString() }} بازگردانده شود؟ پیش از بازگشت، از وضعیت فعلی پشتیبان گرفته می‌شود.",
                    fontSize = 12.5.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Normal
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = rel
                        pendingRollback = null
                        onRollbackRelease(target.releaseId, true)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("release_repo_rollback_confirm_btn")
                ) { MokText("تأیید بازگشت", fontWeight = FontWeight.Normal) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRollback = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    MokText("انصراف", fontWeight = FontWeight.Normal)
                }
            }
        )
    }
}

@Composable
private fun ReleaseManifestRowCard(
    manifest: AppReleaseManifest,
    isBusy: Boolean,
    isPublishedArea: Boolean,
    onVerify: () -> Unit,
    onPromote: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    onRollback: (() -> Unit)?
) {
    val isActive = manifest.status == "PUBLISHED"
    val dateLabel = remember(manifest.publishedAtMs, manifest.uploadedAtMs) {
        val ts = if (manifest.publishedAtMs > 0L) manifest.publishedAtMs else manifest.uploadedAtMs
        if (ts > 0L) JalaliCalendar.formatEpochJalaliDate(ts) else ""
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) GoldAccent.copy(alpha = 0.08f) else MokAdminPalette.SurfaceAlt,
        border = BorderStroke(
            0.9.dp,
            when {
                isActive -> GoldAccent.copy(alpha = 0.6f)
                manifest.status == "CORRUPTED" -> MokAdminPalette.Danger.copy(alpha = 0.5f)
                else -> MokAdminPalette.Border
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("release_item_${manifest.releaseId}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    text = "نسخه ${manifest.versionName.ifBlank { manifest.versionCode.toString() }} (کد ${manifest.versionCode})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = MokDeepNavy
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = when (manifest.status) {
                        "PUBLISHED" -> Color(0xFF1F6F5B)
                        "VERIFIED" -> Color(0xFF1D4E89)
                        "CORRUPTED" -> MokAdminPalette.Danger
                        else -> MokAdminPalette.Surface
                    },
                    border = if (manifest.status in listOf("STAGED", "ARCHIVED")) BorderStroke(0.7.dp, MokAdminPalette.Border) else null
                ) {
                    MokText(
                        text = manifest.statusLabelFa,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = if (manifest.status in listOf("PUBLISHED", "VERIFIED", "CORRUPTED")) Color.White else MokAdminPalette.TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            MokText(
                text = "${manifest.fileName} • ${manifest.sizeLabelFa}" + if (dateLabel.isNotBlank()) " • $dateLabel" else "",
                fontSize = 11.sp,
                fontWeight = FontWeight.Normal,
                color = MokAdminPalette.TextSecondary
            )
            if (manifest.sha256.isNotBlank()) {
                MokText(
                    text = "SHA-256: ${manifest.shortSha256}",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Normal,
                    color = MokAdminPalette.TextSecondary
                )
            }
            if (manifest.releaseNotes.isNotBlank()) {
                MokText(
                    text = manifest.releaseNotes,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Normal,
                    color = MokAdminPalette.TextPrimary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onVerify,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    MokText("بررسی صحت", fontSize = 11.5.sp, fontWeight = FontWeight.Normal)
                }

                if (!isPublishedArea && onPromote != null) {
                    Button(
                        onClick = onPromote,
                        enabled = !isBusy && manifest.integrityVerified && manifest.status == "VERIFIED",
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = MokMidnight),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("release_promote_btn_${manifest.releaseId}")
                    ) {
                        Icon(Icons.Default.Publish, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        MokText("انتشار رسمی", fontSize = 11.5.sp, fontWeight = FontWeight.Normal)
                    }
                }

                if (isPublishedArea && onRollback != null) {
                    Button(
                        onClick = onRollback,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("release_rollback_btn_${manifest.releaseId}")
                    ) {
                        Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        MokText("بازگشت نسخه", fontSize = 11.5.sp, fontWeight = FontWeight.Normal)
                    }
                }

                if (!isPublishedArea && onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MokAdminPalette.Danger),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف فایل نسخه", modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
    }
}
