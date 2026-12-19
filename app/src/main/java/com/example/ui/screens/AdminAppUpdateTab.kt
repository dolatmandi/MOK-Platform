package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.model.AppUpdateConfig
import com.example.data.model.AppUpdateEvaluationResult
import com.example.data.model.AppUpdateMode
import com.example.data.model.AppUpdateRequirementStatus
import com.example.ui.components.MokAdminAccordionSection
import com.example.ui.components.MokAdminInfoRow
import com.example.ui.components.MokAdminStatusBadge
import com.example.ui.theme.MokAdminPalette
import com.example.util.JalaliCalendar
import com.example.util.UrlUtils

fun LazyListScope.adminAppUpdateManagementSection(
    config: AppUpdateConfig,
    evaluation: AppUpdateEvaluationResult,
    isChecking: Boolean,
    onCheckServerNow: () -> Unit,
    onSaveConfig: (
        updated: AppUpdateConfig,
        confirmRollback: Boolean,
        sendNotification: Boolean,
        onComplete: (Result<AppUpdateConfig>) -> Unit
    ) -> Unit
) {
    item {
        AdminAppUpdateManagementContent(
            config = config,
            evaluation = evaluation,
            isChecking = isChecking,
            onCheckServerNow = onCheckServerNow,
            onSaveConfig = onSaveConfig
        )
    }
}

@Composable
fun AdminAppUpdateManagementContent(
    config: AppUpdateConfig,
    evaluation: AppUpdateEvaluationResult,
    isChecking: Boolean,
    onCheckServerNow: () -> Unit,
    onSaveConfig: (
        updated: AppUpdateConfig,
        confirmRollback: Boolean,
        sendNotification: Boolean,
        onComplete: (Result<AppUpdateConfig>) -> Unit
    ) -> Unit
) {
    var enabled by remember(config) { mutableStateOf(config.enabled) }
    var latestVersionName by remember(config) {
        mutableStateOf(config.latestVersionName.ifBlank { BuildConfig.VERSION_NAME })
    }
    var latestVersionCodeText by remember(config) {
        mutableStateOf((if (config.latestVersionCode > 0) config.latestVersionCode else BuildConfig.VERSION_CODE).toString())
    }
    var minSupportedVersionCodeText by remember(config) {
        mutableStateOf(if (config.minSupportedVersionCode > 0) config.minSupportedVersionCode.toString() else "")
    }
    var minSupportedVersionName by remember(config) { mutableStateOf(config.minSupportedVersionName) }
    var updateMode by remember(config) { mutableStateOf(config.parsedMode) }
    var releaseDateText by remember(config) {
        mutableStateOf(config.releaseDateText.ifBlank { JalaliCalendar.formatEpochJalaliDate(System.currentTimeMillis()) })
    }
    var releaseNotes by remember(config) { mutableStateOf(config.releaseNotes) }
    var downloadUrl by remember(config) { mutableStateOf(config.downloadUrl) }
    var actionLabel by remember(config) {
        mutableStateOf(config.actionLabel.ifBlank { "دریافت نسخه جدید" })
    }
    var sendNotificationOnSave by rememberSaveable { mutableStateOf(true) }
    var formError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    var editorExpanded by rememberSaveable { mutableStateOf(true) }
    var historyExpanded by rememberSaveable { mutableStateOf(false) }
    var pendingRollbackConfig by remember { mutableStateOf<AppUpdateConfig?>(null) }

    LaunchedEffect(config.updatedAtEpochMs) {
        formError = null
    }

    val urlTrimmed = downloadUrl.trim()
    val isUrlValid = urlTrimmed.isBlank() || UrlUtils.isSafeUpdateDownloadUrl(urlTrimmed)

    val buildDraft: () -> AppUpdateConfig = {
        AppUpdateConfig(
            enabled = enabled,
            latestVersionCode = latestVersionCodeText.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0,
            latestVersionName = latestVersionName.trim(),
            minSupportedVersionCode = minSupportedVersionCodeText.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0,
            minSupportedVersionName = minSupportedVersionName.trim(),
            updateMode = updateMode.key,
            releaseDateText = releaseDateText.trim(),
            releaseNotes = releaseNotes.trim(),
            downloadUrl = downloadUrl.trim(),
            actionLabel = actionLabel.trim().ifBlank { "دریافت نسخه جدید" },
            highestPublishedVersionCode = config.highestPublishedVersionCode,
            updatedAtEpochMs = config.updatedAtEpochMs,
            updatedBy = config.updatedBy,
            releaseHistory = config.releaseHistory
        ).sanitized()
    }

    val submitSave: (AppUpdateConfig, Boolean) -> Unit = { draft, confirmRollback ->
        isSaving = true
        formError = null
        onSaveConfig(draft, confirmRollback, sendNotificationOnSave && draft.enabled) { res ->
            isSaving = false
            res.onFailure { err ->
                formError = err.localizedMessage ?: "خطا در ذخیره تنظیمات به‌روزرسانی."
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Summary Status Card
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MokAdminPalette.Surface,
            border = BorderStroke(1.dp, MokAdminPalette.BorderStrong),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_update_admin_status_card")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = "وضعیت به‌روزرسانی برنامه",
                            tint = MokAdminPalette.Navy800,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "مدیریت به‌روزرسانی برنامه MOK",
                            style = MaterialTheme.typography.titleSmall,
                            color = MokAdminPalette.Navy900,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    MokAdminStatusBadge(
                        label = if (config.enabled) "فعال" else "غیرفعال",
                        rawStatus = if (config.enabled) "ACTIVE" else "INACTIVE"
                    )
                }

                HorizontalDivider(color = MokAdminPalette.Border, thickness = 0.8.dp)

                MokAdminInfoRow(
                    label = "نسخه نصب‌شده فعلی",
                    value = "نسخه ${JalaliCalendar.toPersianDigits(BuildConfig.VERSION_NAME)} (کد ${JalaliCalendar.toPersianDigits(BuildConfig.VERSION_CODE.toString())})"
                )
                MokAdminInfoRow(
                    label = "آخرین نسخه سرور",
                    value = if (config.latestVersionCode > 0 || config.latestVersionName.isNotBlank()) {
                        "نسخه ${JalaliCalendar.toPersianDigits(config.latestVersionName.ifBlank { "—" })} (کد ${JalaliCalendar.toPersianDigits(config.latestVersionCode.toString())})"
                    } else {
                        "هنوز ثبت نشده"
                    }
                )
                MokAdminInfoRow(
                    label = "حداقل نسخه مجاز",
                    value = if (config.minSupportedVersionCode > 0 || config.minSupportedVersionName.isNotBlank()) {
                        val verStr = config.minSupportedVersionName.ifBlank { "—" }
                        "نسخه ${JalaliCalendar.toPersianDigits(verStr)} (کد ${JalaliCalendar.toPersianDigits(config.minSupportedVersionCode.toString())})"
                    } else {
                        "محدودیت حداقل نسخه تعیین نشده"
                    }
                )
                MokAdminInfoRow(
                    label = "حالت فعلی",
                    value = if (!config.enabled) "غیرفعال" else config.parsedMode.labelFa
                )
                val serverEvalLabel = when {
                    !evaluation.isServerVerified && evaluation.isOfflineSkipped -> "آفلاین (بدون مسدودسازی)"
                    !evaluation.isServerVerified -> "در انتظار استعلام از سرور"
                    evaluation.status == AppUpdateRequirementStatus.FORCED_REQUIRED -> "نسخه فعلی نیازمند به‌روزرسانی اجباری است"
                    evaluation.status == AppUpdateRequirementStatus.OPTIONAL_AVAILABLE -> "نسخه جدید اختیاری آماده انتشار است"
                    else -> "نسخه فعلی با سرور منطبق است"
                }
                MokAdminInfoRow(
                    label = "ارزیابی سرور",
                    value = serverEvalLabel
                )
                if (config.highestPublishedVersionCode > 0) {
                    MokAdminInfoRow(
                        label = "بالاترین کد ثبت‌شده",
                        value = "کد ${JalaliCalendar.toPersianDigits(config.highestPublishedVersionCode.toString())} (محافظ بازگشت فعال)"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onCheckServerNow,
                        enabled = !isChecking,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("app_update_admin_check_now_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "استعلام وضعیت نسخه از سرور",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isChecking) "در حال استعلام..." else "بررسی وضعیت از سرور",
                            style = com.example.ui.theme.MokTypography.buttonSecondary
                        )
                    }
                }
            }
        }

        // Accordion 1: Configure & Publish Release
        MokAdminAccordionSection(
            title = "تنظیم و انتشار نسخه جدید",
            subtitle = "تعیین شماره نسخه، لینک دانلود، حالت اختیاری/اجباری و حداقل نسخه مجاز",
            expanded = editorExpanded,
            onToggle = { editorExpanded = !editorExpanded },
            icon = Icons.Default.SystemUpdate,
            headerTag = "app_update_admin_editor_accordion"
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MokAdminPalette.SurfaceAlt,
                border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "فعال‌سازی سیستم به‌روزرسانی هوشمند",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MokAdminPalette.Navy900,
                            fontWeight = FontWeight.Normal
                        )
                        Text(
                            text = "در صورت غیرفعال بودن، هیچ پیام به‌روزرسانی به کاربران نمایش داده نمی‌شود.",
                            style = com.example.ui.theme.MokTypography.bodySupporting,
                            color = MokAdminPalette.TextMuted
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MokAdminPalette.TextOnNavy,
                            checkedTrackColor = MokAdminPalette.Navy800
                        ),
                        modifier = Modifier.testTag("app_update_admin_enabled_switch")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = latestVersionName,
                    onValueChange = { latestVersionName = it },
                    label = { Text("نام نسخه جدید (مثلاً ۱.۲)") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("app_update_admin_latest_name_input")
                )
                OutlinedTextField(
                    value = latestVersionCodeText,
                    onValueChange = { input ->
                        latestVersionCodeText = input.filter { it.isDigit() }
                    },
                    label = { Text("کد نسخه جدید (عدد)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("app_update_admin_latest_code_input")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        val nextCode = maxOf(
                            BuildConfig.VERSION_CODE + 1,
                            (latestVersionCodeText.toIntOrNull() ?: BuildConfig.VERSION_CODE) + 1
                        )
                        latestVersionCodeText = nextCode.toString()
                        releaseDateText = JalaliCalendar.formatEpochJalaliDate(System.currentTimeMillis())
                        enabled = true
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("+۱ کد نسخه جدید", style = com.example.ui.theme.MokTypography.buttonSecondary)
                }
                OutlinedButton(
                    onClick = {
                        releaseDateText = JalaliCalendar.formatEpochJalaliDate(System.currentTimeMillis())
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("app_update_admin_today_date_btn")
                ) {
                    Text("ثبت تاریخ امروز", style = com.example.ui.theme.MokTypography.buttonSecondary)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = minSupportedVersionCodeText,
                    onValueChange = { input ->
                        minSupportedVersionCodeText = input.filter { it.isDigit() }
                    },
                    label = { Text("حداقل کد نسخه مجاز") },
                    supportingText = { Text("نسخه‌های کمتر ملزم به آپدیت می‌شوند") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("app_update_admin_min_code_input")
                )
                OutlinedTextField(
                    value = minSupportedVersionName,
                    onValueChange = { minSupportedVersionName = it },
                    label = { Text("حداقل نام نسخه مجاز") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("app_update_admin_min_name_input")
                )
            }

            OutlinedTextField(
                value = releaseDateText,
                onValueChange = { releaseDateText = it },
                label = { Text("تاریخ انتشار نسخه") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_update_admin_release_date_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "نوع به‌روزرسانی برای کاربران دارای نسخه قدیمی‌تر:",
                    style = com.example.ui.theme.MokTypography.adminLabel,
                    color = MokAdminPalette.Navy900
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = updateMode == AppUpdateMode.OPTIONAL,
                        onClick = { updateMode = AppUpdateMode.OPTIONAL },
                        label = { Text("اختیاری (قابل رد کردن)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MokAdminPalette.Navy800,
                            selectedLabelColor = MokAdminPalette.TextOnNavy
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("app_update_admin_mode_optional_chip")
                    )
                    FilterChip(
                        selected = updateMode == AppUpdateMode.FORCED,
                        onClick = { updateMode = AppUpdateMode.FORCED },
                        label = { Text("اجباری (مسدودکننده)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MokAdminPalette.Danger,
                            selectedLabelColor = MokAdminPalette.TextOnNavy
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("app_update_admin_mode_forced_chip")
                    )
                }
            }

            OutlinedTextField(
                value = downloadUrl,
                onValueChange = { downloadUrl = it },
                label = { Text("لینک مستقیم و معتبر دریافت نسخه جدید (HTTPS)") },
                isError = !isUrlValid,
                supportingText = {
                    if (!isUrlValid) {
                        Text(
                            "نشانی باید با https:// یا نشانی رسمی سرور MOK آغاز شود.",
                            color = MokAdminPalette.Danger
                        )
                    } else {
                        Text("لینک دانلود مستقیم APK یا صفحه دریافت نسخه جدید")
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_update_admin_download_url_input")
            )

            OutlinedTextField(
                value = actionLabel,
                onValueChange = { actionLabel = it },
                label = { Text("متن دکمه دریافت نسخه") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_update_admin_action_label_input")
            )

            OutlinedTextField(
                value = releaseNotes,
                onValueChange = { releaseNotes = it },
                label = { Text("توضیحات تغییرات نسخه (Changelog)") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_update_admin_notes_input")
            )

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MokAdminPalette.Navy50,
                border = BorderStroke(0.8.dp, MokAdminPalette.Navy100),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = "ارسال اعلان نسخه جدید",
                            tint = MokAdminPalette.Navy800,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "ارسال هم‌زمان اعلان برای کاربران",
                                style = com.example.ui.theme.MokTypography.adminSectionTitle,
                                color = MokAdminPalette.Navy900
                            )
                            Text(
                                text = "اعلان شامل شماره نسخه، خلاصه تغییرات و دکمه دریافت نسخه جدید منتشر می‌شود.",
                                style = com.example.ui.theme.MokTypography.bodySupporting,
                                color = MokAdminPalette.TextMuted
                            )
                        }
                    }
                    Switch(
                        checked = sendNotificationOnSave,
                        onCheckedChange = { sendNotificationOnSave = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MokAdminPalette.TextOnNavy,
                            checkedTrackColor = MokAdminPalette.Navy800
                        ),
                        modifier = Modifier.testTag("app_update_admin_send_notif_switch")
                    )
                }
            }

            if (!formError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MokAdminPalette.DangerBg,
                    border = BorderStroke(0.8.dp, MokAdminPalette.DangerBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = formError.orEmpty(),
                        color = MokAdminPalette.Danger,
                        style = com.example.ui.theme.MokTypography.bodySecondary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val draft = buildDraft()
                    if (draft.enabled && draft.latestVersionCode <= 0 && draft.latestVersionName.isBlank()) {
                        formError = "لطفاً شماره یا کد نسخه جدید را وارد کنید."
                        return@Button
                    }
                    if (!isUrlValid) {
                        formError = "نشانی دریافت نسخه جدید ایمن و معتبر نیست."
                        return@Button
                    }
                    if (draft.requiresRollbackApproval(config)) {
                        pendingRollbackConfig = draft
                    } else {
                        submitSave(draft, false)
                    }
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MokAdminPalette.Navy800,
                    contentColor = MokAdminPalette.TextOnNavy
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("app_update_admin_save_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Save,
                    contentDescription = "ذخیره تنظیمات به‌روزرسانی",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isSaving) "در حال ذخیره در سرور..." else "ذخیره و اعمال تنظیمات نسخه",
                    fontWeight = FontWeight.Normal
                )
            }
        }

        // Accordion 2: Release History & Rollbacks
        MokAdminAccordionSection(
            title = "تاریخچه نسخه‌ها و بازگشت‌های مدیریتی",
            subtitle = "ثبت خودکار تغییرات نسخه و سوابق تأییدشده روی سرور",
            expanded = historyExpanded,
            onToggle = { historyExpanded = !historyExpanded },
            icon = Icons.Default.History,
            countBadge = config.releaseHistory.size,
            headerTag = "app_update_admin_history_accordion"
        ) {
            if (config.releaseHistory.isEmpty()) {
                Text(
                    text = "هنوز تاریخچه انتشاری ثبت نشده است.",
                    style = com.example.ui.theme.MokTypography.bodySecondary,
                    color = MokAdminPalette.TextMuted
                )
            } else {
                config.releaseHistory.forEach { entry ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MokAdminPalette.SurfaceAlt,
                        border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "نسخه ${JalaliCalendar.toPersianDigits(entry.versionName.ifBlank { "—" })} (کد ${JalaliCalendar.toPersianDigits(entry.versionCode.toString())})",
                                    style = com.example.ui.theme.MokTypography.adminSectionTitle,
                                    color = MokAdminPalette.Navy900
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (entry.isRollback) {
                                        MokAdminStatusBadge(label = "بازگشت تأییدشده", rawStatus = "PENDING")
                                    }
                                    MokAdminStatusBadge(
                                        label = AppUpdateMode.fromRaw(entry.updateMode).labelFa,
                                        rawStatus = if (entry.updateMode == AppUpdateMode.FORCED.key) "REJECTED" else "ACTIVE"
                                    )
                                }
                            }
                            if (entry.releaseNotes.isNotBlank()) {
                                Text(
                                    text = entry.releaseNotes,
                                    style = com.example.ui.theme.MokTypography.bodySecondary,
                                    color = MokAdminPalette.TextSecondary
                                )
                            }
                            val timeMeta = buildString {
                                if (entry.releaseDateText.isNotBlank()) append("تاریخ: ${entry.releaseDateText}")
                                if (entry.publishedBy.isNotBlank()) {
                                    if (isNotEmpty()) append(" • ")
                                    append("مدیر: ${entry.publishedBy}")
                                }
                            }
                            if (timeMeta.isNotBlank()) {
                                Text(
                                    text = timeMeta,
                                    style = com.example.ui.theme.MokTypography.bodySupporting,
                                    color = MokAdminPalette.TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingRollbackConfig?.let { rollbackDraft ->
        AlertDialog(
            onDismissRequest = { pendingRollbackConfig = null },
            containerColor = MokAdminPalette.Surface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("app_update_admin_rollback_dialog")
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = "هشدار بازگشت نسخه",
                        tint = MokAdminPalette.Warning
                    )
                    Text(
                        text = "تأیید بازگشت به نسخه قبلی",
                        color = MokAdminPalette.Navy900,
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            },
            text = {
                Text(
                    text = "کد نسخه یا حداقل نسخه مجاز از مقدار ثبت‌شده قبلی (کد ${
                        JalaliCalendar.toPersianDigits(
                            maxOf(config.highestPublishedVersionCode, config.latestVersionCode).toString()
                        )
                    }) کمتر است. بازگشت به نسخه قبلی بدون تأیید صریح مجاز نیست و در گزارش ممیزی ثبت خواهد شد. آیا مطمئن هستید؟",
                    color = MokAdminPalette.TextPrimary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRollbackConfig = null
                        submitSave(rollbackDraft, true)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MokAdminPalette.Warning,
                        contentColor = MokAdminPalette.TextOnNavy
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("app_update_admin_rollback_confirm_btn")
                ) {
                    Text("تأیید بازگشت نسخه", fontWeight = FontWeight.Normal)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingRollbackConfig = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("انصراف", color = MokAdminPalette.Navy800, fontWeight = FontWeight.Normal)
                }
            }
        )
    }
}
