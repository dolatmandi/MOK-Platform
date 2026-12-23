package com.example.ui.components

import com.example.ui.cms.MokText

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.PortalAuthSession
import com.example.data.model.RequestAttachment
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.MokRoyalNavy
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmWhite
import com.example.util.IdentityValidators
import com.example.util.JalaliCalendar

private val ALLOWED_RESEARCHER_DOC_MIMES = arrayOf(
    "application/pdf",
    "application/msword",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "image/jpeg",
    "image/png",
    "image/webp"
)

private val FAKE_GUEST_IDENTITY_SET = setOf(
    "مهمان",
    "mok",
    "مهمان mok",
    "کاربر مهمان",
    "بازدیدکننده مهمان mok",
    "بازدیدکننده مهمان"
)

private fun sanitizePrefill(raw: String): String {
    val clean = raw.trim()
    return if (clean.lowercase() in FAKE_GUEST_IDENTITY_SET) "" else clean
}

private fun readPickedDocument(context: Context, uri: Uri): Triple<String, String, ByteArray>? {
    val resolver = context.contentResolver
    val mimeType = resolver.getType(uri)?.trim()?.lowercase() ?: "application/octet-stream"
    var displayName = "attachment"
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) {
                displayName = cursor.getString(idx).orEmpty().trim().ifBlank { "attachment" }
            }
        }
    }
    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
    return Triple(displayName, mimeType, bytes)
}

/**
 * Clean, guest-friendly Researcher Application dialog for Free-Thinking Chairs.
 * Uses Android's zero-permission OpenDocument picker for optional resume and supporting files.
 * Leaves all fields empty for unauthenticated guests and prefills real profile values for signed-in users.
 */
@Composable
fun ChairResearcherApplicationDialog(
    session: PortalAuthSession,
    onDismiss: () -> Unit,
    onUploadAttachment: (
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        kind: String,
        onResult: (Result<RequestAttachment>) -> Unit
    ) -> Unit,
    onSubmit: (
        firstName: String,
        lastName: String,
        phone: String,
        specialty: String,
        description: String,
        resumeText: String,
        attachments: List<RequestAttachment>,
        onResult: (Result<Unit>) -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val initialFirst = if (session.authenticated) sanitizePrefill(session.firstName) else ""
    val initialLast = if (session.authenticated) sanitizePrefill(session.lastName) else ""
    val initialPhone = if (session.authenticated) session.phone.trim() else ""

    var firstName by remember(session.authenticated, initialFirst) { mutableStateOf(initialFirst) }
    var lastName by remember(session.authenticated, initialLast) { mutableStateOf(initialLast) }
    var phone by remember(session.authenticated, initialPhone) { mutableStateOf(initialPhone) }
    var specialty by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var resumeText by remember { mutableStateOf("") }
    val attachments = remember { mutableStateListOf<RequestAttachment>() }

    var firstNameError by remember { mutableStateOf<String?>(null) }
    var lastNameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var specialtyError by remember { mutableStateOf<String?>(null) }
    var descriptionError by remember { mutableStateOf<String?>(null) }
    var attachmentError by remember { mutableStateOf<String?>(null) }
    var submitError by remember { mutableStateOf<String?>(null) }

    var uploadingKind by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var submitSuccess by remember { mutableStateOf(false) }

    fun handlePickedUri(uri: Uri?, kind: String) {
        if (uri == null) return
        attachmentError = null
        if (attachments.size >= 6) {
            attachmentError = "حداکثر ۶ فایل پیوست مجاز است."
            return
        }
        val doc = readPickedDocument(context, uri)
        if (doc == null) {
            attachmentError = "خواندن فایل انتخاب‌شده ممکن نشد."
            return
        }
        val (fileName, mimeType, bytes) = doc
        if (mimeType !in ALLOWED_RESEARCHER_DOC_MIMES) {
            attachmentError = "فقط فایل‌های PDF، Word یا تصویر (JPG/PNG/WEBP) مجاز هستند."
            return
        }
        if (bytes.isEmpty() || bytes.size > 5 * 1024 * 1024) {
            attachmentError = "حجم هر فایل پیوست باید حداکثر ۵ مگابایت باشد."
            return
        }
        uploadingKind = kind
        onUploadAttachment(fileName, mimeType, bytes, kind) { res ->
            uploadingKind = null
            res.fold(
                onSuccess = { uploaded -> attachments.add(uploaded) },
                onFailure = { err -> attachmentError = err.message ?: "بارگذاری فایل انجام نشد." }
            )
        }
    }

    val resumePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        handlePickedUri(uri, "RESUME")
    }
    val docsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        handlePickedUri(uri, "DOCUMENT")
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting && uploadingKind == null) onDismiss() },
        containerColor = ParchmentCream,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.testTag("chair_researcher_application_dialog"),
        title = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MokRoyalNavy,
                        border = BorderStroke(1.dp, GoldAccent),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = "محقق کرسی آزاداندیشی",
                                tint = WarmWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        MokText(
                            text = "درخواست همکاری به‌عنوان محقق",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = "کرسی‌های آزاداندیشی MOK",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepGold,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        },
        text = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (submitSuccess) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SuccessGreen.copy(alpha = 0.12f),
                            border = BorderStroke(1.2.dp, SuccessGreen.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chair_researcher_success_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "ثبت موفق",
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(36.dp)
                                )
                                MokText(
                                    text = "درخواست شما با موفقیت ثبت شد",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.Normal,
                                    textAlign = TextAlign.Center
                                )
                                MokText(
                                    text = "اطلاعات و مستندات شما برای بررسی کارشناسان کرسی‌های آزاداندیشی ارسال شد.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        MokText(
                            text = "لطفاً مشخصات و سوابق پژوهشی خود را وارد کنید. پس از ثبت، کارشناس نتیجه بررسی را اعلام خواهد کرد.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            fontWeight = FontWeight.Normal
                        )

                        OutlinedTextField(
                            value = firstName,
                            onValueChange = {
                                firstName = it
                                firstNameError = null
                                submitError = null
                            },
                            label = { MokText("نام *", fontWeight = FontWeight.Normal) },
                            isError = firstNameError != null,
                            supportingText = firstNameError?.let { msg -> { MokText(msg, color = ErrorRed) } },
                            singleLine = true,
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("researcher_first_name_input")
                        )

                        OutlinedTextField(
                            value = lastName,
                            onValueChange = {
                                lastName = it
                                lastNameError = null
                                submitError = null
                            },
                            label = { MokText("نام خانوادگی *", fontWeight = FontWeight.Normal) },
                            isError = lastNameError != null,
                            supportingText = lastNameError?.let { msg -> { MokText(msg, color = ErrorRed) } },
                            singleLine = true,
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("researcher_last_name_input")
                        )

                        OutlinedTextField(
                            value = phone,
                            onValueChange = {
                                phone = it
                                phoneError = null
                                submitError = null
                            },
                            label = { MokText("شماره تماس *", fontWeight = FontWeight.Normal) },
                            placeholder = { MokText("09123456789") },
                            isError = phoneError != null,
                            supportingText = phoneError?.let { msg -> { MokText(msg, color = ErrorRed) } },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("researcher_phone_input")
                        )

                        OutlinedTextField(
                            value = specialty,
                            onValueChange = {
                                specialty = it
                                specialtyError = null
                                submitError = null
                            },
                            label = { MokText("موضوع یا زمینه تخصصی فعالیت *", fontWeight = FontWeight.Normal) },
                            isError = specialtyError != null,
                            supportingText = specialtyError?.let { msg -> { MokText(msg, color = ErrorRed) } },
                            singleLine = true,
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("researcher_specialty_input")
                        )

                        OutlinedTextField(
                            value = description,
                            onValueChange = {
                                description = it
                                descriptionError = null
                                submitError = null
                            },
                            label = { MokText("توضیحات و معرفی متقاضی *", fontWeight = FontWeight.Normal) },
                            isError = descriptionError != null,
                            supportingText = descriptionError?.let { msg -> { MokText(msg, color = ErrorRed) } },
                            minLines = 3,
                            maxLines = 5,
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("researcher_description_input")
                        )

                        OutlinedTextField(
                            value = resumeText,
                            onValueChange = { resumeText = it },
                            label = { MokText("رزومه یا سوابق علمی و پژوهشی (اختیاری)", fontWeight = FontWeight.Normal) },
                            minLines = 2,
                            maxLines = 5,
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("researcher_resume_text_input")
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WarmWhite,
                            border = BorderStroke(1.dp, GoldHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MokText(
                                    text = "پیوست فایل (اختیاری • PDF، Word یا تصویر تا ۵ مگابایت)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    fontWeight = FontWeight.Normal
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { resumePicker.launch(ALLOWED_RESEARCHER_DOC_MIMES) },
                                        enabled = !isSubmitting && uploadingKind == null,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("researcher_pick_resume_button")
                                    ) {
                                        if (uploadingKind == "RESUME") {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        Spacer(Modifier.width(4.dp))
                                        MokText("فایل رزومه", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Normal)
                                    }

                                    OutlinedButton(
                                        onClick = { docsPicker.launch(ALLOWED_RESEARCHER_DOC_MIMES) },
                                        enabled = !isSubmitting && uploadingKind == null,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("researcher_pick_docs_button")
                                    ) {
                                        if (uploadingKind == "DOCUMENT") {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        Spacer(Modifier.width(4.dp))
                                        MokText("مدارک مرتبط", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Normal)
                                    }
                                }

                                attachments.forEachIndexed { idx, att ->
                                    val sizeKb = ((att.sizeBytes + 1023L) / 1024L).coerceAtLeast(1L)
                                    val kindFa = if (att.kind.equals("RESUME", ignoreCase = true)) "رزومه" else "مدرک"
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ParchmentCream.copy(alpha = 0.7f),
                                        border = BorderStroke(0.6.dp, GoldHairline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                MokText(
                                                    text = att.name,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    fontWeight = FontWeight.Normal
                                                )
                                                MokText(
                                                    text = "$kindFa • ${JalaliCalendar.toPersianDigits(sizeKb.toString())} کیلوبایت",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary,
                                                    fontWeight = FontWeight.Normal
                                                )
                                            }
                                            IconButton(
                                                onClick = { if (!isSubmitting) attachments.removeAt(idx) },
                                                modifier = Modifier.testTag("researcher_remove_attachment_$idx")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "حذف پیوست",
                                                    tint = ErrorRed,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (!attachmentError.isNullOrBlank()) {
                            MokText(
                                text = attachmentError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = ErrorRed,
                                fontWeight = FontWeight.Normal
                            )
                        }

                        if (!submitError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ErrorRed.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                MokText(
                                    text = submitError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ErrorRed,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (submitSuccess) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = MokRoyalNavy, contentColor = WarmWhite),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("researcher_close_success_button")
                ) {
                    MokText("بستن", fontWeight = FontWeight.Normal)
                }
            } else {
                Button(
                    onClick = {
                        if (isSubmitting || uploadingKind != null) return@Button
                        val f = firstName.trim()
                        val l = lastName.trim()
                        val normPhone = IdentityValidators.normalizeIranianMobile(phone)
                        val sp = specialty.trim()
                        val d = description.trim()

                        firstNameError = when {
                            f.isBlank() -> "وارد کردن نام الزامی است."
                            sanitizePrefill(f).isBlank() -> "لطفاً نام واقعی خود را وارد کنید."
                            else -> null
                        }
                        lastNameError = when {
                            l.isBlank() -> "وارد کردن نام خانوادگی الزامی است."
                            sanitizePrefill(l).isBlank() -> "لطفاً نام خانوادگی واقعی خود را وارد کنید."
                            else -> null
                        }
                        phoneError = if (normPhone.isNullOrBlank()) "شماره موبایل معتبر وارد کنید (مثال: 09123456789)." else null
                        specialtyError = if (sp.length < 2) "لطفاً موضوع یا زمینه تخصصی فعالیت را وارد کنید." else null
                        descriptionError = if (d.length < 5) "لطفاً معرفی و توضیحات خود را وارد کنید." else null

                        if (firstNameError != null || lastNameError != null || phoneError != null || specialtyError != null || descriptionError != null) {
                            return@Button
                        }

                        isSubmitting = true
                        submitError = null
                        onSubmit(
                            f,
                            l,
                            normPhone!!,
                            sp,
                            d,
                            resumeText.trim(),
                            attachments.toList()
                        ) { res ->
                            isSubmitting = false
                            res.fold(
                                onSuccess = { submitSuccess = true },
                                onFailure = { err ->
                                    submitError = err.message ?: "ارسال درخواست انجام نشد. لطفاً دوباره تلاش کنید."
                                }
                            )
                        }
                    },
                    enabled = !isSubmitting && uploadingKind == null,
                    colors = ButtonDefaults.buttonColors(containerColor = MokRoyalNavy, contentColor = WarmWhite),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("researcher_submit_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            color = WarmWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    MokText(if (isSubmitting) "در حال ارسال..." else "ارسال درخواست", fontWeight = FontWeight.Normal)
                }
            }
        },
        dismissButton = {
            if (!submitSuccess) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isSubmitting && uploadingKind == null,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("researcher_cancel_button")
                ) {
                    MokText("انصراف", color = TextSecondary, fontWeight = FontWeight.Normal)
                }
            }
        }
    )
}
