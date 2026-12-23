package com.example.ui.components

import com.example.ui.cms.MokText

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppUpdateEvaluationResult
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.GoldLight
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar
import com.example.util.UrlUtils

@Composable
fun OptionalAppUpdateDialog(
    evaluation: AppUpdateEvaluationResult,
    onDismissLater: () -> Unit
) {
    val context = LocalContext.current
    val cfg = evaluation.config
    val hasValidUrl = UrlUtils.isSafeUpdateDownloadUrl(cfg.downloadUrl)
    val latestVerDisplay = cfg.latestVersionName.ifBlank {
        if (cfg.latestVersionCode > 0) cfg.latestVersionCode.toString() else "جدید"
    }

    AlertDialog(
        onDismissRequest = onDismissLater,
        containerColor = WarmWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("app_update_optional_dialog")
            ) {
                Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = "به‌روزرسانی جدید برنامه",
                    tint = TraditionalJade
                )
                Column {
                    MokText(
                        text = "نسخه جدید برنامه MOK منتشر شد",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "نسخه ${JalaliCalendar.toPersianDigits(latestVerDisplay)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TraditionalJade,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TraditionalJade.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MokText(
                            text = "نسخه فعلی شما: ${JalaliCalendar.toPersianDigits(evaluation.installedVersionName)} (کد ${JalaliCalendar.toPersianDigits(evaluation.installedVersionCode.toString())})",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                        MokText(
                            text = "نسخه جدید سرور: ${JalaliCalendar.toPersianDigits(latestVerDisplay)}${
                                if (cfg.latestVersionCode > 0) " (کد ${JalaliCalendar.toPersianDigits(cfg.latestVersionCode.toString())})" else ""
                            }",
                            style = MaterialTheme.typography.labelMedium,
                            color = TraditionalJade,
                            fontWeight = FontWeight.Normal
                        )
                        if (cfg.releaseDateText.isNotBlank()) {
                            MokText(
                                text = "تاریخ انتشار: ${cfg.releaseDateText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown.copy(alpha = 0.75f)
                            )
                        }
                    }
                }

                if (cfg.releaseNotes.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MokText(
                            text = "تغییرات این نسخه:",
                            style = MaterialTheme.typography.labelMedium,
                            color = ClassicalNavy,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = cfg.releaseNotes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                } else {
                    MokText(
                        text = "بهبود عملکرد، پایداری و امکانات جدید در نسخه تازه‌ی پلتفرم MOK آماده دریافت است.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GoldLight.copy(alpha = 0.22f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MokText(
                        text = "پس از نصب نسخه جدید، حساب کاربری و اطلاعات شما کاملاً حفظ شده و نسخه جدید به‌صورت خودکار بررسی می‌شود.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            if (hasValidUrl) {
                Button(
                    onClick = {
                        UrlUtils.downloadAppUpdate(
                            context = context,
                            rawUrl = cfg.downloadUrl,
                            title = "به‌روزرسانی برنامه MOK $latestVerDisplay",
                            versionName = cfg.latestVersionName
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TraditionalJade,
                        contentColor = WarmWhite
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("app_update_optional_download_btn")
                ) {
                    Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    MokText(cfg.actionLabel.ifBlank { "دریافت نسخه جدید" }, fontWeight = FontWeight.Normal)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissLater,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("app_update_optional_dismiss_btn")
            ) {
                MokText("بعداً یادآوری کن", color = TextPrimary, fontWeight = FontWeight.Normal)
            }
        }
    )
}

@Composable
fun ForcedAppUpdateBlockingDialog(
    evaluation: AppUpdateEvaluationResult,
    isChecking: Boolean,
    canOpenAdminSettings: Boolean,
    onRecheckServer: () -> Unit,
    onOpenAdminSettings: () -> Unit
) {
    val context = LocalContext.current
    val cfg = evaluation.config
    val hasValidUrl = UrlUtils.isSafeUpdateDownloadUrl(cfg.downloadUrl)
    val latestVerDisplay = cfg.latestVersionName.ifBlank {
        if (cfg.latestVersionCode > 0) cfg.latestVersionCode.toString() else "جدید"
    }

    AlertDialog(
        onDismissRequest = { /* Mandatory update cannot be dismissed */ },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        ),
        containerColor = WarmWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("app_update_forced_dialog")
            ) {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = "به‌روزرسانی اجباری برنامه",
                    tint = StageBurgundy
                )
                Column {
                    MokText(
                        text = "به‌روزرسانی ضروری برنامه MOK",
                        style = MaterialTheme.typography.titleMedium,
                        color = StageBurgundy,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "برای ادامه استفاده، نسخه ${JalaliCalendar.toPersianDigits(latestVerDisplay)} الزامی است",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StageBurgundy.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, StageBurgundy.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MokText(
                            text = "نسخه نصب‌شده فعلی: ${JalaliCalendar.toPersianDigits(evaluation.installedVersionName)} (کد ${JalaliCalendar.toPersianDigits(evaluation.installedVersionCode.toString())})",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                        MokText(
                            text = "نسخه جدید مورد نیاز: ${JalaliCalendar.toPersianDigits(latestVerDisplay)}${
                                if (cfg.latestVersionCode > 0) " (کد ${JalaliCalendar.toPersianDigits(cfg.latestVersionCode.toString())})" else ""
                            }",
                            style = MaterialTheme.typography.labelMedium,
                            color = StageBurgundy,
                            fontWeight = FontWeight.Normal
                        )
                        if (cfg.minSupportedVersionCode > 0 || cfg.minSupportedVersionName.isNotBlank()) {
                            val minStr = cfg.minSupportedVersionName.ifBlank { cfg.minSupportedVersionCode.toString() }
                            MokText(
                                text = "حداقل نسخه مجاز سرور: ${JalaliCalendar.toPersianDigits(minStr)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                        if (cfg.releaseDateText.isNotBlank()) {
                            MokText(
                                text = "تاریخ انتشار: ${cfg.releaseDateText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkBrown.copy(alpha = 0.78f)
                            )
                        }
                    }
                }

                if (cfg.releaseNotes.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MokText(
                            text = "توضیحات نسخه جدید:",
                            style = MaterialTheme.typography.labelMedium,
                            color = ClassicalNavy,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = cfg.releaseNotes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                } else {
                    MokText(
                        text = "نسخه فعلی شما دیگر پشتیبانی نمی‌شود. لطفاً برای دسترسی امن و کامل، آخرین نسخه برنامه MOK را دریافت و نصب کنید.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hasValidUrl) {
                        Button(
                            onClick = {
                                UrlUtils.downloadAppUpdate(
                                    context = context,
                                    rawUrl = cfg.downloadUrl,
                                    title = "به‌روزرسانی ضروری MOK $latestVerDisplay",
                                    versionName = cfg.latestVersionName
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TraditionalJade,
                                contentColor = WarmWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("app_update_forced_download_btn")
                        ) {
                            Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            MokText(cfg.actionLabel.ifBlank { "دریافت نسخه جدید" }, fontWeight = FontWeight.Normal)
                        }
                        OutlinedButton(
                            onClick = { UrlUtils.openExternalBrowser(context, cfg.downloadUrl) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            MokText("باز کردن لینک در مرورگر", style = com.example.ui.theme.MokTypography.buttonSecondary)
                        }
                    } else {
                        MokText(
                            text = "لینک دریافت نسخه جدید هنوز توسط مدیریت ثبت نشده است؛ پس از ثبت لینک، دکمه دانلود فعال خواهد شد.",
                            style = MaterialTheme.typography.labelSmall,
                            color = StageBurgundy
                        )
                    }

                    OutlinedButton(
                        onClick = onRecheckServer,
                        enabled = !isChecking,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("app_update_forced_recheck_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        MokText(
                            text = if (isChecking) "در حال استعلام از سرور..." else "بررسی مجدد وضعیت نسخه از سرور",
                            style = com.example.ui.theme.MokTypography.buttonSecondary
                        )
                    }

                    if (canOpenAdminSettings) {
                        TextButton(
                            onClick = onOpenAdminSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("app_update_forced_admin_bypass_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = ClassicalNavy,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            MokText(
                                text = "تنظیمات به‌روزرسانی مدیران",
                                color = ClassicalNavy,
                                style = com.example.ui.theme.MokTypography.buttonSecondary,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {}
    )
}
