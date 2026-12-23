package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppReleaseHistoryEntry
import com.example.data.model.AppUpdateCenterState
import com.example.data.model.AppUpdateConfig
import com.example.data.model.AppUpdateEvaluationResult
import com.example.data.model.AppUpdateLifecycleState
import com.example.data.model.AppUpdateMode
import com.example.data.model.AppUpdateScheduleMode
import com.example.data.model.UpdateDraftConfig
import com.example.data.model.UpdateVideoSourceType
import com.example.ui.components.MediaUploadHandler
import com.example.ui.components.MokUpdateLivePreviewOverlay
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokAdminPalette
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.util.UrlUtils

fun LazyListScope.adminAppUpdateManagementSection(
    config: AppUpdateConfig,
    evaluation: AppUpdateEvaluationResult,
    isChecking: Boolean,
    onCheckServerNow: () -> Unit,
    onSaveConfig: (AppUpdateConfig, Boolean, Boolean, (Result<AppUpdateConfig>) -> Unit) -> Unit,
    centerState: AppUpdateCenterState = AppUpdateCenterState(published = config, draft = UpdateDraftConfig.fromPublished(config)),
    isCenterBusy: Boolean = false,
    onRefreshCenter: () -> Unit = onCheckServerNow,
    onSaveDraft: (UpdateDraftConfig, (Result<AppUpdateCenterState>) -> Unit) -> Unit = { _, cb ->
        cb(Result.failure(IllegalStateException("سرویس ذخیره پیش‌نویس در دسترس نیست.")))
    },
    onPublishCenterConfig: (UpdateDraftConfig, Boolean, (Result<AppUpdateCenterState>) -> Unit) -> Unit = { draft, confirmRollback, cb ->
        val legacy = config.copy(
            latestVersionCode = draft.latestVersionCode,
            latestVersionName = draft.latestVersionName,
            minSupportedVersionCode = draft.minSupportedVersionCode,
            minSupportedVersionName = draft.minSupportedVersionName,
            updateMode = draft.updateMode,
            releaseDateText = draft.releaseDateText,
            releaseNotes = draft.releaseNotes,
            downloadUrl = draft.downloadUrl,
            actionLabel = draft.actionLabel,
            video = draft.video,
            audio = draft.audio,
            copy = draft.copy
        )
        onSaveConfig(legacy, confirmRollback, false) { res ->
            res.fold(
                onSuccess = { cb(Result.success(centerState.copy(published = it, draft = draft))) },
                onFailure = { cb(Result.failure(it)) }
            )
        }
    },
    onStartRollout: (Boolean, Boolean, String, Long, UpdateDraftConfig, (Result<AppUpdateCenterState>) -> Unit) -> Unit = { _, _, _, _, _, cb ->
        cb(Result.failure(IllegalStateException("سرویس شروع به‌روزرسانی در دسترس نیست.")))
    },
    onPauseRollout: ((Result<AppUpdateCenterState>) -> Unit) -> Unit = { cb ->
        cb(Result.failure(IllegalStateException("سرویس توقف موقت در دسترس نیست.")))
    },
    onCancelRollout: (Boolean, (Result<AppUpdateCenterState>) -> Unit) -> Unit = { _, cb ->
        cb(Result.failure(IllegalStateException("سرویس لغو به‌روزرسانی در دسترس نیست.")))
    },
    onRollbackVersion: (Int, String, Boolean, (Result<AppUpdateCenterState>) -> Unit) -> Unit = { _, _, _, cb ->
        cb(Result.failure(IllegalStateException("سرویس بازگشت نسخه در دسترس نیست.")))
    },
    onUploadMedia: MediaUploadHandler? = null,
    releaseRepository: com.example.data.model.ReleaseRepositorySnapshot = com.example.data.model.ReleaseRepositorySnapshot(),
    releaseUploadProgress: Float = 0f,
    onRefreshReleaseRepository: () -> Unit = {},
    onUploadReleasePackage: (
        fileName: String,
        bytes: ByteArray,
        versionCode: Int,
        versionName: String,
        minSupportedVersionCode: Int,
        updateMode: String,
        releaseNotes: String,
        expectedSha256: String
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onVerifyStagedRelease: (String) -> Unit = {},
    onPromoteCentralRelease: (String, Boolean, Boolean, String, Int, String) -> Unit = { _, _, _, _, _, _ -> },
    onRollbackCentralRelease: (String, Boolean) -> Unit = { _, _ -> },
    onDeleteStagedRelease: (String) -> Unit = {}
) {
    item(key = "mok_update_center_root") {
        MokUpdateCenterPanel(
            fallbackConfig = config,
            centerState = centerState,
            isBusy = isChecking || isCenterBusy,
            onRefreshCenter = onRefreshCenter,
            onSaveDraft = onSaveDraft,
            onPublishCenterConfig = onPublishCenterConfig,
            onStartRollout = onStartRollout,
            onPauseRollout = onPauseRollout,
            onCancelRollout = onCancelRollout,
            onRollbackVersion = onRollbackVersion,
            onUploadMedia = onUploadMedia,
            releaseRepository = releaseRepository,
            releaseUploadProgress = releaseUploadProgress,
            onRefreshReleaseRepository = onRefreshReleaseRepository,
            onUploadReleasePackage = onUploadReleasePackage,
            onVerifyStagedRelease = onVerifyStagedRelease,
            onPromoteCentralRelease = onPromoteCentralRelease,
            onRollbackCentralRelease = onRollbackCentralRelease,
            onDeleteStagedRelease = onDeleteStagedRelease
        )
    }
}

@Composable
fun MokUpdateCenterPanel(
    fallbackConfig: AppUpdateConfig,
    centerState: AppUpdateCenterState,
    isBusy: Boolean,
    onRefreshCenter: () -> Unit,
    onSaveDraft: (UpdateDraftConfig, (Result<AppUpdateCenterState>) -> Unit) -> Unit,
    onPublishCenterConfig: (UpdateDraftConfig, Boolean, (Result<AppUpdateCenterState>) -> Unit) -> Unit,
    onStartRollout: (Boolean, Boolean, String, Long, UpdateDraftConfig, (Result<AppUpdateCenterState>) -> Unit) -> Unit,
    onPauseRollout: ((Result<AppUpdateCenterState>) -> Unit) -> Unit,
    onCancelRollout: (Boolean, (Result<AppUpdateCenterState>) -> Unit) -> Unit,
    onRollbackVersion: (Int, String, Boolean, (Result<AppUpdateCenterState>) -> Unit) -> Unit,
    onUploadMedia: MediaUploadHandler?,
    releaseRepository: com.example.data.model.ReleaseRepositorySnapshot = com.example.data.model.ReleaseRepositorySnapshot(),
    releaseUploadProgress: Float = 0f,
    onRefreshReleaseRepository: () -> Unit = {},
    onUploadReleasePackage: (
        fileName: String,
        bytes: ByteArray,
        versionCode: Int,
        versionName: String,
        minSupportedVersionCode: Int,
        updateMode: String,
        releaseNotes: String,
        expectedSha256: String
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onVerifyStagedRelease: (String) -> Unit = {},
    onPromoteCentralRelease: (String, Boolean, Boolean, String, Int, String) -> Unit = { _, _, _, _, _, _ -> },
    onRollbackCentralRelease: (String, Boolean) -> Unit = { _, _ -> },
    onDeleteStagedRelease: (String) -> Unit = {}
) {
    val activePublished = if (centerState.isServerLoaded) centerState.published else fallbackConfig
    var draft by remember {
        mutableStateOf(
            if (centerState.isServerLoaded) centerState.draft else UpdateDraftConfig.fromPublished(fallbackConfig)
        )
    }
    var latestCodeText by remember { mutableStateOf(draft.latestVersionCode.takeIf { it > 0 }?.toString().orEmpty()) }
    var minCodeText by remember { mutableStateOf(draft.minSupportedVersionCode.takeIf { it > 0 }?.toString().orEmpty()) }
    var scheduleMinutesText by rememberSaveable { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    // Hydrate from server on initial load and merge server-side customVideos on subsequent refreshes
    var lastLoadedStamp by remember { mutableStateOf(0L) }
    var lastCustomSyncStamp by remember { mutableStateOf(0L) }
    LaunchedEffect(
        centerState.isServerLoaded,
        centerState.published.updatedAtEpochMs,
        centerState.published.draftUpdatedAtEpochMs,
        centerState.serverNowMs
    ) {
        val stamp = maxOf(centerState.published.updatedAtEpochMs, centerState.published.draftUpdatedAtEpochMs, centerState.serverNowMs)
        if (centerState.isServerLoaded && lastLoadedStamp == 0L) {
            draft = centerState.draft
            latestCodeText = centerState.draft.latestVersionCode.takeIf { it > 0 }?.toString().orEmpty()
            minCodeText = centerState.draft.minSupportedVersionCode.takeIf { it > 0 }?.toString().orEmpty()
            lastLoadedStamp = stamp
            lastCustomSyncStamp = stamp
        } else if (centerState.isServerLoaded && stamp > lastCustomSyncStamp) {
            val serverCustoms = centerState.customVideos.ifEmpty { centerState.draft.customVideos }
            if (serverCustoms.isNotEmpty()) {
                val merged = (draft.customVideos + serverCustoms)
                    .distinctBy { it.url }
                    .take(24)
                if (merged != draft.customVideos) {
                    draft = draft.copy(customVideos = merged)
                }
            }
            lastCustomSyncStamp = stamp
        }
    }

    var showPreviewDialog by remember { mutableStateOf(false) }
    var showStartConfirmDialog by remember { mutableStateOf(false) }
    var showCancelConfirmDialog by remember { mutableStateOf(false) }
    var pendingRemoveCustomVideo by remember { mutableStateOf<com.example.data.model.UpdateBuiltInVideoPreset?>(null) }
    var showDeleteAudioConfirm by remember { mutableStateOf(false) }
    var pendingRollbackEntry by remember { mutableStateOf<AppReleaseHistoryEntry?>(null) }

    fun buildCurrentDraft(): UpdateDraftConfig {
        val code = latestCodeText.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
        val minCode = minCodeText.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
        return draft.copy(
            latestVersionCode = code,
            minSupportedVersionCode = minCode
        )
    }

    fun resolveScheduledEpochMs(currentDraft: UpdateDraftConfig): Long {
        if (currentDraft.parsedScheduleMode != AppUpdateScheduleMode.SCHEDULED) return 0L
        val mins = scheduleMinutesText.trim().toLongOrNull() ?: 0L
        if (mins > 0L) {
            val baseNow = if (centerState.serverNowMs > 0L) centerState.serverNowMs else System.currentTimeMillis()
            return baseNow + (mins * 60_000L)
        }
        return currentDraft.scheduledAtEpochMs
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Dedicated Header with MOK Logo
        UpdateCenterHeaderCard(
            lifecycleState = centerState.lifecycleState,
            isBusy = isBusy,
            onRefresh = onRefreshCenter
        )

        // 2. Overall Status & Current Version KPIs
        UpdateCenterOverviewGrid(
            readyVersionLabel = draft.latestVersionName.ifBlank {
                latestCodeText.takeIf { it.isNotBlank() }?.let { "کد $it" }.orEmpty()
            },
            lifecycleState = centerState.lifecycleState,
            scheduledAtEpochMs = centerState.scheduledAtEpochMs,
            installSuccessCount = centerState.telemetry.installSuccessCount,
            lastUpdatedEpochMs = activePublished.updatedAtEpochMs,
            draftUpdatedEpochMs = activePublished.draftUpdatedAtEpochMs,
            serverVersionName = activePublished.latestVersionName.ifBlank { draft.latestVersionName },
            serverVersionCode = if (activePublished.latestVersionCode > 0) activePublished.latestVersionCode else draft.latestVersionCode,
            serverReleaseDateText = activePublished.releaseDateText.ifBlank { draft.releaseDateText },
            serverReleaseNotes = activePublished.releaseNotes.ifBlank { draft.releaseNotes },
            serverUpdateMode = activePublished.updateMode.ifBlank { draft.updateMode },
            isServerLoaded = centerState.isServerLoaded
        )

        if (!localError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MokAdminPalette.Danger.copy(alpha = 0.08f),
                border = BorderStroke(0.8.dp, MokAdminPalette.Danger.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                MokText(
                    text = localError.orEmpty(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = MokAdminPalette.Danger,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // 3. Content Management: Video, Music, Editable Texts
        UpdateVideoManagementCard(
            video = draft.video,
            presets = centerState.builtInVideoPresets,
            customVideos = draft.customVideos,
            onVideoChange = { draft = draft.copy(video = it); localError = null },
            onAddCustomVideo = { item, selectImmediately ->
                val updatedList = (listOf(item) + draft.customVideos.filterNot { it.url == item.url })
                    .distinctBy { it.url }
                    .take(24)
                val updatedVideo = if (selectImmediately) {
                    draft.video.copy(
                        sourceType = UpdateVideoSourceType.UPLOADED_URL.key,
                        url = item.url,
                        fileName = item.label,
                        sizeBytes = item.sizeBytes,
                        mimeType = item.mimeType.ifBlank { "video/mp4" }
                    )
                } else {
                    draft.video
                }
                val nextDraft = buildCurrentDraft().copy(
                    customVideos = updatedList,
                    video = updatedVideo
                )
                draft = nextDraft
                localError = null
                onSaveDraft(nextDraft) {}
            },
            onRemoveCustomVideo = { preset ->
                pendingRemoveCustomVideo = preset
            },
            onOpenPreview = { showPreviewDialog = true },
            onUploadMedia = onUploadMedia
        )

        UpdateMusicManagementCard(
            audio = draft.audio,
            onAudioChange = { draft = draft.copy(audio = it); localError = null },
            onRequestDeleteAudio = { showDeleteAudioConfirm = true },
            onUploadMedia = onUploadMedia
        )

        UpdateCopyManagementCard(
            copy = draft.copy,
            onCopyChange = { draft = draft.copy(copy = it); localError = null }
        )

        // 4. Live Preview (Strictly isolated from real users)
        UpdateSectionShell(
            title = "پیش‌نمایش زنده صفحه به‌روزرسانی",
            subtitle = "مشاهده دقیق ظاهر نهایی در ابعاد موبایل و دسکتاپ بدون فعال‌سازی آپدیت برای کاربران",
            icon = Icons.Default.Visibility
        ) {
            Button(
                onClick = { showPreviewDialog = true },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("open_update_preview_button")
            ) {
                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                MokText("پیش‌نمایش صفحه به‌روزرسانی", fontSize = 13.5.sp, fontWeight = FontWeight.Normal)
            }
        }

        // 5. Version Management & Release Scheduling
        UpdateSectionShell(
            title = "مدیریت نسخه‌های برنامه و زمان‌بندی",
            subtitle = "تعریف نسخه جدید، حداقل نسخه مجاز، توضیحات تغییرات و انتخاب انتشار فوری یا زمان‌بندی‌شده",
            icon = Icons.Default.Schedule
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft.latestVersionName,
                    onValueChange = { draft = draft.copy(latestVersionName = it) },
                    label = { MokText("نام نسخه جدید (مثلاً 1.3)", fontWeight = FontWeight.Normal) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("update_version_name_input")
                )
                OutlinedTextField(
                    value = latestCodeText,
                    onValueChange = { latestCodeText = it.filter(Char::isDigit) },
                    label = { MokText("کد نسخه", fontWeight = FontWeight.Normal) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.75f).testTag("update_version_code_input")
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft.minSupportedVersionName,
                    onValueChange = { draft = draft.copy(minSupportedVersionName = it) },
                    label = { MokText("حداقل نسخه مجاز", fontWeight = FontWeight.Normal) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = minCodeText,
                    onValueChange = { minCodeText = it.filter(Char::isDigit) },
                    label = { MokText("کد حداقل نسخه", fontWeight = FontWeight.Normal) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.75f)
                )
            }
            OutlinedTextField(
                value = draft.downloadUrl,
                onValueChange = { draft = draft.copy(downloadUrl = it); localError = null },
                label = { MokText("نشانی امن دانلود نسخه جدید (HTTPS)", fontWeight = FontWeight.Normal) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = draft.releaseNotes,
                onValueChange = { draft = draft.copy(releaseNotes = it) },
                label = { MokText("توضیحات تغییرات نسخه (Changelog)", fontWeight = FontWeight.Normal) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            MokText("نوع به‌روزرسانی:", fontSize = 12.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppUpdateMode.entries.forEach { mode ->
                    FilterChip(
                        selected = draft.parsedMode == mode,
                        onClick = { draft = draft.copy(updateMode = mode.key) },
                        label = { MokText(mode.labelFa, fontSize = 12.sp, fontWeight = FontWeight.Normal) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MokDeepNavy,
                            selectedLabelColor = GoldLight
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            MokText("حالت زمان‌بندی انتشار:", fontSize = 12.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppUpdateScheduleMode.entries.forEach { sMode ->
                    FilterChip(
                        selected = draft.parsedScheduleMode == sMode,
                        onClick = { draft = draft.copy(scheduleMode = sMode.key) },
                        label = { MokText(sMode.labelFa, fontSize = 12.sp, fontWeight = FontWeight.Normal) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldAccent,
                            selectedLabelColor = MokMidnight
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            if (draft.parsedScheduleMode == AppUpdateScheduleMode.SCHEDULED) {
                OutlinedTextField(
                    value = scheduleMinutesText,
                    onValueChange = { scheduleMinutesText = it.filter(Char::isDigit) },
                    label = { MokText("زمان فعال‌سازی از الان (به دقیقه، مطابق ساعت سرور)", fontWeight = FontWeight.Normal) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 6. Four Strictly Independent Operations + Pause / Cancel / Restore
        UpdateSectionShell(
            title = "کنترل عملیات و انتشار",
            subtitle = "ذخیره پیش‌نویس، پیش‌نمایش، انتشار تنظیمات و شروع رسمی به‌روزرسانی کاملاً مجزا هستند.",
            icon = Icons.Default.SystemUpdate
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val current = buildCurrentDraft()
                        if (current.downloadUrl.isNotBlank() && !UrlUtils.isSafeUpdateDownloadUrl(current.downloadUrl)) {
                            localError = "نشانی دانلود نامعتبر است. فقط HTTPS یا سرور رسمی MOK مجاز است."
                            return@OutlinedButton
                        }
                        localError = null
                        onSaveDraft(current) {}
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("save_update_draft_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    MokText("ذخیره پیش‌نویس", fontSize = 12.sp, fontWeight = FontWeight.Normal)
                }
                OutlinedButton(
                    onClick = {
                        val current = buildCurrentDraft()
                        if (current.downloadUrl.isNotBlank() && !UrlUtils.isSafeUpdateDownloadUrl(current.downloadUrl)) {
                            localError = "نشانی دانلود نامعتبر است."
                            return@OutlinedButton
                        }
                        localError = null
                        onPublishCenterConfig(current, false) {}
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("publish_update_config_button")
                ) {
                    Icon(Icons.Default.CloudDone, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    MokText("انتشار تنظیمات", fontSize = 12.sp, fontWeight = FontWeight.Normal)
                }
            }

            // Primary prominent Start Update button
            Button(
                onClick = {
                    val current = buildCurrentDraft()
                    if (current.latestVersionCode <= 0 && current.latestVersionName.isBlank()) {
                        localError = "ابتدا نام یا کد نسخه جدید را در بخش مدیریت نسخه‌ها وارد کنید."
                        return@Button
                    }
                    if (current.downloadUrl.isNotBlank() && !UrlUtils.isSafeUpdateDownloadUrl(current.downloadUrl)) {
                        localError = "نشانی دانلود معتبر نیست (فقط HTTPS یا سرور رسمی MOK مجاز است)."
                        return@Button
                    }
                    if (current.parsedScheduleMode == AppUpdateScheduleMode.SCHEDULED && resolveScheduledEpochMs(current) <= System.currentTimeMillis()) {
                        localError = "برای انتشار زمان‌بندی‌شده، حداقل چند دقیقه آینده را وارد کنید."
                        return@Button
                    }
                    localError = null
                    showStartConfirmDialog = true
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldAccent,
                    contentColor = MokMidnight
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("start_app_update_button")
            ) {
                Icon(Icons.Default.PlayCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                MokText("شروع به‌روزرسانی برنامه", fontSize = 14.5.sp, fontWeight = FontWeight.Normal)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onPauseRollout {} },
                    enabled = !isBusy && centerState.lifecycleState == AppUpdateLifecycleState.ACTIVE,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pause_app_update_button")
                ) {
                    Icon(Icons.Default.PauseCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    MokText("توقف موقت", fontSize = 12.sp, fontWeight = FontWeight.Normal)
                }
                OutlinedButton(
                    onClick = { showCancelConfirmDialog = true },
                    enabled = !isBusy && centerState.lifecycleState != AppUpdateLifecycleState.IDLE,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MokAdminPalette.Danger),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cancel_app_update_button")
                ) {
                    Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    MokText("لغو / عادی‌سازی", fontSize = 12.sp, fontWeight = FontWeight.Normal)
                }
            }
        }

        // 6. Central Release Repository on Server (Part 15)
        AdminReleaseRepositorySection(
            snapshot = releaseRepository,
            isBusy = isBusy,
            uploadProgress = releaseUploadProgress,
            onRefreshRepository = onRefreshReleaseRepository,
            onUploadPackage = onUploadReleasePackage,
            onVerifyRelease = onVerifyStagedRelease,
            onPromoteRelease = onPromoteCentralRelease,
            onRollbackRelease = onRollbackCentralRelease,
            onDeleteStagedRelease = onDeleteStagedRelease
        )

        // 7. Real Telemetry & Release History / Audit Log
        UpdateTelemetryReportCard(telemetry = centerState.telemetry)
        UpdateHistoryAndAuditCard(
            history = activePublished.releaseHistory,
            auditLogs = centerState.auditLogs,
            onRequestRollback = { pendingRollbackEntry = it }
        )
    }

    // Live Preview Modal (Zero Side Effects)
    if (showPreviewDialog) {
        val current = buildCurrentDraft()
        Dialog(
            onDismissRequest = { showPreviewDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false, decorFitsSystemWindows = false)
        ) {
            com.example.ui.components.MokSafeDialogInsetsFrame(
                scrimAlpha = 0f,
                backdropColor = androidx.compose.ui.graphics.Color(0xFF0A0D12)
            ) {
                MokUpdateLivePreviewOverlay(
                    video = current.video,
                    audio = current.audio,
                    copy = current.copy,
                    versionLabel = current.latestVersionName.ifBlank { current.latestVersionCode.takeIf { it > 0 }?.toString().orEmpty() },
                    downloadUrl = current.downloadUrl,
                    onClose = { showPreviewDialog = false }
                )
            }
        }
    }

    // Final Confirmation: Start Real Update
    if (showStartConfirmDialog) {
        val current = buildCurrentDraft()
        val schedMs = resolveScheduledEpochMs(current)
        AlertDialog(
            onDismissRequest = { showStartConfirmDialog = false },
            title = { MokText("تأیید شروع به‌روزرسانی برنامه", fontWeight = FontWeight.Normal, color = MokDeepNavy) },
            text = {
                MokText(
                    text = if (current.parsedScheduleMode == AppUpdateScheduleMode.SCHEDULED) {
                        "نسخه ${current.latestVersionName.ifBlank { current.latestVersionCode.toString() }} برای انتشار خودکار زمان‌بندی شود؟"
                    } else {
                        "آیا مطمئن هستید که به‌روزرسانی نسخه ${current.latestVersionName.ifBlank { current.latestVersionCode.toString() }} هم‌اکنون برای کاربران فعال شود؟"
                    },
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showStartConfirmDialog = false
                        onStartRollout(true, false, current.scheduleMode, schedMs, current) {}
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = MokMidnight),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_start_update_button")
                ) {
                    MokText("تأیید و شروع", fontWeight = FontWeight.Normal)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartConfirmDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    MokText("انصراف", fontWeight = FontWeight.Normal)
                }
            }
        )
    }

    // Confirmation: Cancel / Restore Normal
    if (showCancelConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showCancelConfirmDialog = false },
            title = { MokText("بازگردانی برنامه به حالت عادی", fontWeight = FontWeight.Normal, color = MokDeepNavy) },
            text = {
                MokText(
                    text = "فرآیند به‌روزرسانی متوقف و برنامه به حالت عادی بازمی‌گردد. دانلودهای جاری کاربران مختل نمی‌شود.",
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelConfirmDialog = false
                        onCancelRollout(true) {}
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Danger, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    MokText("بازگردانی حالت عادی", fontWeight = FontWeight.Normal)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirmDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    MokText("انصراف", fontWeight = FontWeight.Normal)
                }
            }
        )
    }

    // Confirmation: Remove Custom Video from selectable library
    pendingRemoveCustomVideo?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingRemoveCustomVideo = null },
            title = { MokText("حذف ویدئو از فهرست", fontWeight = FontWeight.Normal) },
            text = {
                val isCurrentlyActive = draft.video.parsedSourceType == UpdateVideoSourceType.UPLOADED_URL && draft.video.url == target.url
                MokText(
                    text = if (isCurrentlyActive) {
                        "«${target.label}» از فهرست حذف شده و ویدئوی پیش‌فرض پیانو به عنوان پس‌زمینه فعال انتخاب شود؟"
                    } else {
                        "آیا «${target.label}» از فهرست ویدئوهای قابل انتخاب حذف شود؟"
                    },
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRemoveCustomVideo = null
                        val remaining = draft.customVideos.filterNot { it.url == target.url }
                        val nextVideo = if (draft.video.url == target.url) {
                            draft.video.copy(
                                sourceType = UpdateVideoSourceType.BUILTIN_PIANO.key,
                                url = "",
                                fileName = "bg_piano_mok.mp4",
                                sizeBytes = 0L
                            )
                        } else {
                            draft.video
                        }
                        val nextDraft = buildCurrentDraft().copy(customVideos = remaining, video = nextVideo)
                        draft = nextDraft
                        onSaveDraft(nextDraft) {}
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Danger, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { MokText("حذف", fontWeight = FontWeight.Normal) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoveCustomVideo = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    MokText("انصراف", fontWeight = FontWeight.Normal)
                }
            }
        )
    }

    // Confirmation: Delete Music
    if (showDeleteAudioConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAudioConfirm = false },
            title = { MokText("حذف موسیقی پس‌زمینه", fontWeight = FontWeight.Normal) },
            text = { MokText("آیا از حذف فایل موسیقی پس‌زمینه اطمینان دارید؟", fontWeight = FontWeight.Normal, fontSize = 13.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAudioConfirm = false
                        draft = draft.copy(audio = draft.audio.copy(url = "", fileName = "", sizeBytes = 0L))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MokAdminPalette.Danger, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { MokText("حذف", fontWeight = FontWeight.Normal) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAudioConfirm = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    MokText("انصراف", fontWeight = FontWeight.Normal)
                }
            }
        )
    }

    // Confirmation: Rollback to healthy previous version
    pendingRollbackEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { pendingRollbackEntry = null },
            title = { MokText("تأیید بازگشت به نسخه قبلی", fontWeight = FontWeight.Normal, color = MokDeepNavy) },
            text = {
                MokText(
                    text = "آیا مطمئن هستید که تنظیمات انتشار به نسخه سالم ${entry.versionName.ifBlank { entry.versionCode.toString() }} بازگردانده شود؟",
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = entry
                        pendingRollbackEntry = null
                        onRollbackVersion(target.versionCode, target.versionName, true) {}
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { MokText("تأیید بازگشت", fontWeight = FontWeight.Normal) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRollbackEntry = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    MokText("انصراف", fontWeight = FontWeight.Normal)
                }
            }
        )
    }
}

@Composable
fun AdminAppUpdateManagementContent(
    config: AppUpdateConfig,
    evaluation: AppUpdateEvaluationResult,
    isChecking: Boolean,
    onCheckServerNow: () -> Unit,
    onSaveConfig: (AppUpdateConfig, Boolean, Boolean, (Result<AppUpdateConfig>) -> Unit) -> Unit
) {
    var latestCodeText by remember(config.latestVersionCode) {
        mutableStateOf(config.latestVersionCode.takeIf { it > 0 }?.toString().orEmpty())
    }
    var pendingRollbackConfig by remember { mutableStateOf<AppUpdateConfig?>(null) }
    val centerState = remember(config) {
        AppUpdateCenterState(
            published = config,
            draft = UpdateDraftConfig.fromPublished(config),
            lifecycleState = config.parsedLifecycleState,
            scheduleMode = config.parsedScheduleMode,
            scheduledAtEpochMs = config.scheduledAtEpochMs,
            isServerLoaded = true
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = latestCodeText,
            onValueChange = { latestCodeText = it.filter(Char::isDigit) },
            label = { MokText("کد نسخه جدید", fontWeight = FontWeight.Normal) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("app_update_admin_latest_code_input")
        )
        Button(
            onClick = {
                val nextCode = latestCodeText.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
                val candidate = config.copy(latestVersionCode = nextCode).sanitized()
                if (candidate.requiresRollbackApproval(config)) {
                    pendingRollbackConfig = candidate
                } else {
                    onSaveConfig(candidate, false, false) {}
                }
            },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(min = 48.dp)
                .testTag("app_update_admin_save_btn")
        ) {
            MokText("ذخیره تنظیمات نسخه", fontWeight = FontWeight.Normal)
        }
        MokUpdateCenterPanel(
            fallbackConfig = config,
            centerState = centerState,
            isBusy = isChecking,
            onRefreshCenter = onCheckServerNow,
            onSaveDraft = { draft, cb ->
                val mapped = config.copy(latestVersionCode = draft.latestVersionCode, latestVersionName = draft.latestVersionName)
                onSaveConfig(mapped, false, false) { res ->
                    res.fold(onSuccess = { cb(Result.success(centerState.copy(published = it, draft = draft))) }, onFailure = { cb(Result.failure(it)) })
                }
            },
            onPublishCenterConfig = { draft, confirmRb, cb ->
                val mapped = config.copy(latestVersionCode = draft.latestVersionCode, latestVersionName = draft.latestVersionName)
                onSaveConfig(mapped, confirmRb, false) { res ->
                    res.fold(onSuccess = { cb(Result.success(centerState.copy(published = it, draft = draft))) }, onFailure = { cb(Result.failure(it)) })
                }
            },
            onStartRollout = { confirmStart, confirmRb, _, _, draft, cb ->
                if (!confirmStart) {
                    cb(Result.failure(IllegalStateException("تأیید مدیر الزامی است")))
                } else {
                    val mapped = config.copy(enabled = true, latestVersionCode = draft.latestVersionCode, latestVersionName = draft.latestVersionName)
                    onSaveConfig(mapped, confirmRb, false) { res ->
                        res.fold(onSuccess = { cb(Result.success(centerState.copy(published = it, draft = draft))) }, onFailure = { cb(Result.failure(it)) })
                    }
                }
            },
            onPauseRollout = { cb -> cb(Result.success(centerState)) },
            onCancelRollout = { _, cb -> cb(Result.success(centerState)) },
            onRollbackVersion = { code, name, confirmRb, cb ->
                val mapped = config.copy(latestVersionCode = code, latestVersionName = name)
                onSaveConfig(mapped, confirmRb, false) { res ->
                    res.fold(onSuccess = { cb(Result.success(centerState.copy(published = it))) }, onFailure = { cb(Result.failure(it)) })
                }
            },
            onUploadMedia = null
        )
    }

    pendingRollbackConfig?.let { rollbackCandidate ->
        AlertDialog(
            onDismissRequest = { pendingRollbackConfig = null },
            title = {
                MokText(
                    "تأیید بازگشت به نسخه قبلی",
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.testTag("app_update_admin_rollback_dialog")
                )
            },
            text = {
                MokText(
                    "کد نسخه جدید پایین‌تر از آخرین نسخه منتشرشده است. آیا بازگشت تأیید می‌شود؟",
                    fontWeight = FontWeight.Normal
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRollbackConfig = null
                        onSaveConfig(rollbackCandidate, true, false) {}
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("app_update_admin_rollback_confirm_btn")
                ) {
                    MokText("تأیید بازگشت", fontWeight = FontWeight.Normal)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRollbackConfig = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    MokText("انصراف", fontWeight = FontWeight.Normal)
                }
            }
        )
    }
}

