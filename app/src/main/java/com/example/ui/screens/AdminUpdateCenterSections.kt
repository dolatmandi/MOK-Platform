package com.example.ui.screens

import com.example.ui.cms.MokText

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AppReleaseHistoryEntry
import com.example.data.model.AppUpdateAuditEntry
import com.example.data.model.AppUpdateLifecycleState
import com.example.data.model.AppUpdateTelemetrySummary
import com.example.data.model.DEFAULT_MOK_UPDATE_MAIN_MESSAGE
import com.example.data.model.UpdateAudioSettings
import com.example.data.model.UpdateBuiltInVideoPreset
import com.example.data.model.UpdateDisplayMode
import com.example.data.model.UpdateScreenCopy
import com.example.data.model.UpdateVideoSettings
import com.example.data.model.UpdateVideoSourceType
import com.example.ui.components.MediaUploadHandler
import com.example.ui.components.MediaUploadKind
import com.example.ui.components.UniversalMediaUploadField
import com.example.ui.components.resolveFullUpdateMediaUrl
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MokAdminPalette
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.util.JalaliCalendar

@Composable
internal fun UpdateCenterHeaderCard(
    lifecycleState: AppUpdateLifecycleState,
    isBusy: Boolean,
    onRefresh: () -> Unit
) {
    val badgeColor = when (lifecycleState) {
        AppUpdateLifecycleState.ACTIVE -> Color(0xFF0F766E)
        AppUpdateLifecycleState.SCHEDULED -> Color(0xFF1D4ED8)
        AppUpdateLifecycleState.PAUSED -> Color(0xFFB45309)
        AppUpdateLifecycleState.CANCELLED -> Color(0xFF991B1B)
        AppUpdateLifecycleState.READY -> Color(0xFF0D1F3C)
        AppUpdateLifecycleState.IDLE -> Color(0xFF475569)
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MokDeepNavy,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("update_center_header_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(MokMidnight, MokDeepNavy, Color(0xFF172D52))
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.mok_logo),
                            contentDescription = "لوگوی MOK",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .padding(6.dp)
                                .clip(CircleShape)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        MokText(
                            text = "مدیریت به‌روزرسانی برنامه",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal,
                            color = GoldLight
                        )
                        MokText(
                            text = "مرکز کنترل نسخه، محتوا، پیش‌نمایش و انتشار MOK",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = badgeColor.copy(alpha = 0.92f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        MokText(
                            text = lifecycleState.labelFa,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    TextButton(
                        onClick = onRefresh,
                        enabled = !isBusy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("update_center_refresh_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        MokText("به‌روزرسانی وضعیت", fontSize = 12.sp, fontWeight = FontWeight.Normal, color = GoldLight)
                    }
                }
            }
        }
    }
}

@Composable
internal fun UpdateCenterOverviewGrid(
    readyVersionLabel: String,
    lifecycleState: AppUpdateLifecycleState,
    scheduledAtEpochMs: Long,
    installSuccessCount: Int,
    lastUpdatedEpochMs: Long,
    draftUpdatedEpochMs: Long,
    serverVersionName: String = "",
    serverVersionCode: Int = 0,
    serverReleaseDateText: String = "",
    serverReleaseNotes: String = "",
    serverUpdateMode: String = "",
    isServerLoaded: Boolean = false
) {
    val lastTimeLabel = when {
        lastUpdatedEpochMs > 0L -> JalaliCalendar.formatEpochJalaliDate(lastUpdatedEpochMs)
        draftUpdatedEpochMs > 0L -> JalaliCalendar.formatEpochJalaliDate(draftUpdatedEpochMs)
        else -> "ثبت نشده"
    }
    val scheduleLabel = when {
        lifecycleState == AppUpdateLifecycleState.SCHEDULED && scheduledAtEpochMs > 0L ->
            JalaliCalendar.formatEpochJalaliDate(scheduledAtEpochMs)
        lifecycleState == AppUpdateLifecycleState.ACTIVE -> "فعال برای کاربران"
        lifecycleState == AppUpdateLifecycleState.PAUSED -> "متوقف‌شده موقت"
        lifecycleState == AppUpdateLifecycleState.CANCELLED -> "لغوشده"
        else -> "آماده تنظیم"
    }
    val effectiveServerLabel = when {
        serverVersionName.isNotBlank() && serverVersionCode > 0 -> "$serverVersionName (کد $serverVersionCode)"
        serverVersionName.isNotBlank() -> serverVersionName
        serverVersionCode > 0 -> "کد $serverVersionCode"
        readyVersionLabel.isNotBlank() -> readyVersionLabel
        !isServerLoaded -> "در حال دریافت..."
        else -> "تعریف نشده"
    }
    val isUpdateAvailable = isServerLoaded && (
        serverVersionCode > BuildConfig.VERSION_CODE ||
            (lifecycleState == AppUpdateLifecycleState.ACTIVE && serverVersionName.isNotBlank() && serverVersionName != BuildConfig.VERSION_NAME)
        )
    val availabilityLabel = when {
        !isServerLoaded -> "در حال استعلام از سرور..."
        isUpdateAvailable -> "نسخه جدید موجود است"
        else -> "به‌روز / آماده انتشار"
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            UpdateStatMiniCard(
                label = "نسخه فعلی برنامه",
                value = "${BuildConfig.VERSION_NAME} (کد ${BuildConfig.VERSION_CODE})",
                modifier = Modifier.weight(1f)
            )
            UpdateStatMiniCard(
                label = "آخرین نسخه سرور",
                value = effectiveServerLabel,
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            UpdateStatMiniCard(
                label = "دسترسی آپدیت",
                value = availabilityLabel,
                modifier = Modifier.weight(1f)
            )
            UpdateStatMiniCard(
                label = "وضعیت انتشار",
                value = scheduleLabel,
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            UpdateStatMiniCard(
                label = "نصب موفق ثبت‌شده",
                value = "$installSuccessCount کاربر",
                modifier = Modifier.weight(1f)
            )
            UpdateStatMiniCard(
                label = "آخرین ویرایش",
                value = lastTimeLabel,
                modifier = Modifier.weight(1f)
            )
        }
        if (isServerLoaded || serverReleaseDateText.isNotBlank() || serverReleaseNotes.isNotBlank()) {
            val modeLabel = when (serverUpdateMode.trim().uppercase()) {
                "FORCED" -> "اجباری"
                "OPTIONAL" -> "اختیاری"
                else -> ""
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MokAdminPalette.Surface,
                border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                modifier = Modifier.fillMaxWidth().testTag("update_server_release_info_card")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MokText(
                        text = buildString {
                            append("اطلاعات انتشار سرور")
                            if (serverVersionCode > 0) append(" • کد نسخه ").append(serverVersionCode)
                            if (modeLabel.isNotBlank()) append(" • ").append(modeLabel)
                            if (serverReleaseDateText.isNotBlank()) append(" • ").append(serverReleaseDateText)
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = MokDeepNavy
                    )
                    MokText(
                        text = serverReleaseNotes.ifBlank { "توضیحات انتشاری روی سرور ثبت نشده است." },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = MokAdminPalette.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdateStatMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MokAdminPalette.Surface,
        border = BorderStroke(0.8.dp, MokAdminPalette.Border),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            MokText(label, fontSize = 11.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.TextSecondary)
            MokText(value, fontSize = 13.sp, fontWeight = FontWeight.Normal, color = MokDeepNavy)
        }
    }
}

@Composable
internal fun UpdateVideoManagementCard(
    video: UpdateVideoSettings,
    presets: List<UpdateBuiltInVideoPreset>,
    customVideos: List<UpdateBuiltInVideoPreset> = emptyList(),
    onVideoChange: (UpdateVideoSettings) -> Unit,
    onAddCustomVideo: (UpdateBuiltInVideoPreset, Boolean) -> Unit = { _, _ -> },
    onRemoveCustomVideo: (UpdateBuiltInVideoPreset) -> Unit = {},
    onOpenPreview: () -> Unit,
    onUploadMedia: MediaUploadHandler?
) {
    val allUploadedVideos = remember(customVideos, video.sourceType, video.url) {
        val base = customVideos.toMutableList()
        if (video.parsedSourceType == UpdateVideoSourceType.UPLOADED_URL &&
            video.url.isNotBlank() &&
            base.none { it.url == video.url }
        ) {
            base.add(
                0,
                UpdateBuiltInVideoPreset(
                    sourceType = UpdateVideoSourceType.UPLOADED_URL.key,
                    label = video.fileName.ifBlank { video.url.substringAfterLast('/').take(60) },
                    description = "ویدئوی پس‌زمینه بارگذاری‌شده",
                    url = video.url,
                    sizeBytes = video.sizeBytes,
                    mimeType = video.mimeType.ifBlank { "video/mp4" },
                    available = true
                )
            )
        }
        base
    }

    UpdateSectionShell(
        title = "مدیریت ویدئوی پس‌زمینه",
        subtitle = "انتخاب از میان ویدئوهای پیش‌فرض و بارگذاری‌شده، یا افزودن فایل جدید در بخش مجزای بارگذاری",
        icon = Icons.Default.Videocam
    ) {
        // Section A: Selectable video library (built-in defaults + uploaded custom videos)
        MokText("۱) انتخاب ویدئوی فعال پس‌زمینه:", fontSize = 12.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.TextPrimary)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            presets.forEach { preset ->
                val selected = video.sourceType == preset.sourceType
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MokDeepNavy.copy(alpha = 0.08f) else MokAdminPalette.SurfaceAlt,
                    border = BorderStroke(if (selected) 1.4.dp else 0.8.dp, if (selected) GoldAccent else MokAdminPalette.Border),
                    onClick = {
                        onVideoChange(
                            video.copy(
                                sourceType = preset.sourceType,
                                url = preset.url,
                                fileName = preset.label,
                                sizeBytes = preset.sizeBytes,
                                mimeType = preset.mimeType
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("update_video_preset_${preset.sourceType}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            MokText(preset.label, fontSize = 12.5.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.TextPrimary)
                            MokText("پیش‌فرض برنامه • ${preset.description}", fontSize = 11.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.TextSecondary)
                        }
                        if (selected) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = GoldAccent.copy(alpha = 0.18f),
                                border = BorderStroke(0.8.dp, GoldAccent)
                            ) {
                                MokText(
                                    text = "انتخاب‌شده",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = MokDeepNavy,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (allUploadedVideos.isNotEmpty()) {
                MokText(
                    text = "ویدئوهای بارگذاری‌شده (${allUploadedVideos.size}):",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Normal,
                    color = MokAdminPalette.TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
                allUploadedVideos.forEachIndexed { idx, uploaded ->
                    val selected = video.parsedSourceType == UpdateVideoSourceType.UPLOADED_URL && video.url == uploaded.url
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MokDeepNavy.copy(alpha = 0.08f) else MokAdminPalette.SurfaceAlt,
                        border = BorderStroke(if (selected) 1.4.dp else 0.8.dp, if (selected) GoldAccent else MokAdminPalette.Border),
                        onClick = {
                            onVideoChange(
                                video.copy(
                                    sourceType = UpdateVideoSourceType.UPLOADED_URL.key,
                                    url = uploaded.url,
                                    fileName = uploaded.label,
                                    sizeBytes = uploaded.sizeBytes,
                                    mimeType = uploaded.mimeType.ifBlank { "video/mp4" }
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("update_video_custom_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                MokText(uploaded.label, fontSize = 12.5.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.TextPrimary)
                                MokText(uploaded.description.ifBlank { "ویدئوی پس‌زمینه بارگذاری‌شده" }, fontSize = 11.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.TextSecondary)
                            }
                            if (selected) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = GoldAccent.copy(alpha = 0.18f),
                                    border = BorderStroke(0.8.dp, GoldAccent)
                                ) {
                                    MokText(
                                        text = "انتخاب‌شده",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = MokDeepNavy,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            androidx.compose.material3.IconButton(
                                onClick = { onRemoveCustomVideo(uploaded) },
                                modifier = Modifier.testTag("update_video_remove_custom_$idx")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "حذف ${uploaded.label} از فهرست ویدئوها",
                                    tint = MokAdminPalette.Danger,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MokAdminPalette.Border)

        // Section B: Separate upload action (appends new video to selectable list & selects it)
        MokText("۲) بارگذاری ویدئوی جدید و افزودن به فهرست:", fontSize = 12.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.TextPrimary)
        var lastUploadedVideoUrl by remember { mutableStateOf("") }
        UniversalMediaUploadField(
            label = "آپلود فایل ویدئوی جدید (MP4 / WebM / MOV — حداکثر ۵۰ مگابایت)",
            value = "",
            onValueChange = { url ->
                val cleanUrl = url.trim()
                if (cleanUrl.isNotBlank() && cleanUrl != lastUploadedVideoUrl) {
                    val label = cleanUrl.substringAfterLast('/').substringBefore('?').ifBlank { "ویدئوی جدید" }.take(120)
                    onAddCustomVideo(
                        UpdateBuiltInVideoPreset(
                            sourceType = UpdateVideoSourceType.UPLOADED_URL.key,
                            label = label,
                            description = "ویدئوی پس‌زمینه بارگذاری‌شده توسط مدیریت",
                            url = cleanUrl,
                            mimeType = "video/mp4",
                            available = true
                        ),
                        true
                    )
                }
            },
            onUploadSuccessMetadata = { cleanUrl, rawFileName, sizeBytes, mimeType ->
                lastUploadedVideoUrl = cleanUrl
                val readableName = rawFileName.trim().ifBlank {
                    cleanUrl.substringAfterLast('/').substringBefore('?').ifBlank { "ویدئوی جدید" }
                }.take(120)
                val safeMime = mimeType.trim().ifBlank { "video/mp4" }.take(80)
                onAddCustomVideo(
                    UpdateBuiltInVideoPreset(
                        sourceType = UpdateVideoSourceType.UPLOADED_URL.key,
                        label = readableName,
                        description = "ویدئوی بارگذاری‌شده توسط مدیریت",
                        url = cleanUrl,
                        sizeBytes = sizeBytes.coerceAtLeast(0L),
                        mimeType = safeMime,
                        available = true
                    ),
                    true
                )
            },
            kind = MediaUploadKind.VIDEO,
            folder = "app-update",
            onUpload = onUploadMedia,
            testTagPrefix = "update_video_upload"
        )

        UniversalMediaUploadField(
            label = "تصویر پیش‌نمایش (پوستر) ویدئو (JPG / PNG / WebP)",
            value = video.posterUrl,
            onValueChange = { onVideoChange(video.copy(posterUrl = it)) },
            kind = MediaUploadKind.IMAGE,
            folder = "app-update-poster",
            onUpload = onUploadMedia,
            testTagPrefix = "update_poster_upload"
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MokText("حالت نمایش موبایل", fontSize = 11.5.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.TextSecondary)
                UpdateDisplayModeChips(
                    selected = video.parsedMobileMode,
                    onSelect = { onVideoChange(video.copy(displayModeMobile = it.key)) }
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MokText("حالت نمایش دسکتاپ", fontSize = 11.5.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.TextSecondary)
                UpdateDisplayModeChips(
                    selected = video.parsedDesktopMode,
                    onSelect = { onVideoChange(video.copy(displayModeDesktop = it.key)) }
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            MokText(
                text = "میزان تاریکی لایه روی ویدئو: ${(video.scrimOpacity * 100).toInt()}٪",
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = MokAdminPalette.TextPrimary
            )
            Slider(
                value = video.scrimOpacity,
                onValueChange = { onVideoChange(video.copy(scrimOpacity = it.coerceIn(0f, 0.92f))) },
                valueRange = 0f..0.92f,
                colors = SliderDefaults.colors(
                    thumbColor = GoldAccent,
                    activeTrackColor = MokDeepNavy
                )
            )
        }

        OutlinedButton(
            onClick = onOpenPreview,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            MokText("مشاهده ویدئوی انتخاب‌شده در پیش‌نمایش", fontSize = 12.sp, fontWeight = FontWeight.Normal)
        }
    }
}

@Composable
private fun UpdateDisplayModeChips(
    selected: UpdateDisplayMode,
    onSelect: (UpdateDisplayMode) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(UpdateDisplayMode.COVER to "Cover", UpdateDisplayMode.CONTAIN to "Contain").forEach { (mode, label) ->
            FilterChip(
                selected = selected == mode,
                onClick = { onSelect(mode) },
                label = { MokText(label, fontSize = 11.5.sp, fontWeight = FontWeight.Normal) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MokDeepNavy,
                    selectedLabelColor = GoldLight
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }
}

@Composable
internal fun UpdateMusicManagementCard(
    audio: UpdateAudioSettings,
    onAudioChange: (UpdateAudioSettings) -> Unit,
    onRequestDeleteAudio: () -> Unit,
    onUploadMedia: MediaUploadHandler?
) {
    val isInTest = LocalInspectionMode.current || Build.FINGERPRINT.contains("robolectric", ignoreCase = true)
    var isPlayingPreview by remember { mutableStateOf(false) }
    var previewPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(audio.url) {
        onDispose {
            runCatching {
                previewPlayer?.stop()
                previewPlayer?.release()
            }
            previewPlayer = null
            isPlayingPreview = false
        }
    }

    UpdateSectionShell(
        title = "مدیریت موسیقی پس‌زمینه",
        subtitle = "بارگذاری، جایگزینی، حذف، تنظیم میزان صدا و فعال یا غیرفعال‌سازی موسیقی پیانو",
        icon = Icons.Default.AudioFile
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MokText("پخش موسیقی در صفحه به‌روزرسانی", fontSize = 12.5.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.TextPrimary)
            Switch(
                checked = audio.enabled,
                onCheckedChange = { onAudioChange(audio.copy(enabled = it)) },
                colors = SwitchDefaults.colors(checkedTrackColor = MokDeepNavy, checkedThumbColor = GoldLight)
            )
        }

        UniversalMediaUploadField(
            label = "بارگذاری یا جایگزینی فایل موسیقی (MP3 / M4A / OGG / WAV — حداکثر ۱۵ مگابایت)",
            value = audio.url,
            onValueChange = { url ->
                onAudioChange(
                    audio.copy(
                        url = url,
                        fileName = if (url.isNotBlank()) url.substringAfterLast('/').take(120) else ""
                    )
                )
            },
            kind = MediaUploadKind.AUDIO,
            folder = "app-update-audio",
            onUpload = onUploadMedia,
            testTagPrefix = "update_audio_upload"
        )

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            MokText(
                text = "میزان صدای پیش‌فرض: ${(audio.defaultVolume * 100).toInt()}٪",
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = MokAdminPalette.TextPrimary
            )
            Slider(
                value = audio.defaultVolume,
                onValueChange = { vol ->
                    val clamped = vol.coerceIn(0f, 1f)
                    onAudioChange(audio.copy(defaultVolume = clamped))
                    runCatching { previewPlayer?.setVolume(clamped, clamped) }
                },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(thumbColor = GoldAccent, activeTrackColor = MokDeepNavy)
            )
        }

        if (audio.url.isNotBlank()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (isPlayingPreview) {
                            runCatching { previewPlayer?.stop(); previewPlayer?.release() }
                            previewPlayer = null
                            isPlayingPreview = false
                        } else if (!isInTest) {
                            val resolved = resolveFullUpdateMediaUrl(audio.url)
                            runCatching {
                                val mp = MediaPlayer().apply {
                                    setAudioAttributes(
                                        AudioAttributes.Builder()
                                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                            .setUsage(AudioAttributes.USAGE_MEDIA)
                                            .build()
                                    )
                                    setDataSource(resolved)
                                    setVolume(audio.defaultVolume, audio.defaultVolume)
                                    setOnCompletionListener { isPlayingPreview = false }
                                    setOnPreparedListener { it.start(); isPlayingPreview = true }
                                    setOnErrorListener { _, _, _ -> isPlayingPreview = false; true }
                                    prepareAsync()
                                }
                                previewPlayer = mp
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(if (isPlayingPreview) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    MokText(if (isPlayingPreview) "توقف پخش" else "شنیدن پیش‌نمایش", fontSize = 12.sp, fontWeight = FontWeight.Normal)
                }
                OutlinedButton(
                    onClick = onRequestDeleteAudio,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MokAdminPalette.Danger),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    MokText("حذف موسیقی", fontSize = 12.sp, fontWeight = FontWeight.Normal)
                }
            }
        }
    }
}

@Composable
internal fun UpdateCopyManagementCard(
    copy: UpdateScreenCopy,
    onCopyChange: (UpdateScreenCopy) -> Unit
) {
    UpdateSectionShell(
        title = "مدیریت متن‌های صفحه به‌روزرسانی",
        subtitle = "ویرایش زنده عنوان، پیام اصلی و متن دکمه‌ها بدون نیاز به تغییر کد یا ساخت مجدد برنامه",
        icon = Icons.Default.TextFields
    ) {
        OutlinedTextField(
            value = copy.title,
            onValueChange = { onCopyChange(copy.copy(title = it)) },
            label = { MokText("عنوان MOK", fontWeight = FontWeight.Normal) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = copy.mainMessage,
            onValueChange = { onCopyChange(copy.copy(mainMessage = it)) },
            label = { MokText("پیام اصلی به کاربران", fontWeight = FontWeight.Normal) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("update_copy_main_message_input")
        )
        TextButton(
            onClick = { onCopyChange(copy.copy(mainMessage = DEFAULT_MOK_UPDATE_MAIN_MESSAGE)) },
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            MokText("بازگردانی پیام اصلی پیش‌فرض MOK", fontSize = 11.5.sp, fontWeight = FontWeight.Normal, color = MokDeepNavy)
        }
        OutlinedTextField(
            value = copy.description,
            onValueChange = { onCopyChange(copy.copy(description = it)) },
            label = { MokText("توضیحات تکمیلی", fontWeight = FontWeight.Normal) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = copy.downloadingText,
            onValueChange = { onCopyChange(copy.copy(downloadingText = it)) },
            label = { MokText("پیام وضعیت در حال دریافت", fontWeight = FontWeight.Normal) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = copy.successText,
            onValueChange = { onCopyChange(copy.copy(successText = it)) },
            label = { MokText("پیام موفقیت", fontWeight = FontWeight.Normal) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = copy.errorText,
            onValueChange = { onCopyChange(copy.copy(errorText = it)) },
            label = { MokText("پیام خطا", fontWeight = FontWeight.Normal) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = copy.primaryButtonText,
                onValueChange = { onCopyChange(copy.copy(primaryButtonText = it)) },
                label = { MokText("دکمه اصلی", fontWeight = FontWeight.Normal) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = copy.laterButtonText,
                onValueChange = { onCopyChange(copy.copy(laterButtonText = it)) },
                label = { MokText("دکمه بعداً", fontWeight = FontWeight.Normal) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = copy.retryButtonText,
            onValueChange = { onCopyChange(copy.copy(retryButtonText = it)) },
            label = { MokText("دکمه تلاش مجدد", fontWeight = FontWeight.Normal) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
internal fun UpdateTelemetryReportCard(telemetry: AppUpdateTelemetrySummary) {
    UpdateSectionShell(
        title = "گزارش واقعی به‌روزرسانی کاربران",
        subtitle = "تمامی اعداد مستقیماً از رویدادهای واقعی ثبت‌شده در سرور هستند (بدون آمار تخمینی یا نمایشی)",
        icon = Icons.Default.Insights
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UpdateStatMiniCard("اطلاع‌رسانی‌شده", "${telemetry.notifiedCount}", Modifier.weight(1f))
            UpdateStatMiniCard("شروع دریافت", "${telemetry.downloadStartedCount}", Modifier.weight(1f))
            UpdateStatMiniCard("دریافت کامل", "${telemetry.downloadCompletedCount}", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UpdateStatMiniCard("نصب موفق", "${telemetry.installSuccessCount}", Modifier.weight(1f))
            UpdateStatMiniCard("خطای ثبت‌شده", "${telemetry.errorCount}", Modifier.weight(1f))
            UpdateStatMiniCard("دستگاه ثبت‌شده", "${telemetry.totalRecordedDevices}", Modifier.weight(1f))
        }
        HorizontalDivider(color = MokAdminPalette.Border)
        MokText("توزیع نسخه‌های فعال کاربران", fontSize = 12.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.TextSecondary)
        if (telemetry.activeVersionBreakdown.isEmpty()) {
            MokText(
                text = "هنوز آماری از نسخه‌های کاربران روی سرور ثبت نشده است.",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Normal,
                color = MokAdminPalette.TextSecondary
            )
        } else {
            telemetry.activeVersionBreakdown.forEach { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MokText("نسخه ${entry.versionLabel}", fontSize = 12.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.TextPrimary)
                    MokText("${entry.count} دستگاه", fontSize = 12.sp, fontWeight = FontWeight.Normal, color = MokDeepNavy)
                }
            }
        }
        if (telemetry.recentErrors.isNotEmpty()) {
            HorizontalDivider(color = MokAdminPalette.Border)
            MokText("آخرین خطاهای ثبت‌شده", fontSize = 12.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.Danger)
            telemetry.recentErrors.take(5).forEach { err ->
                MokText(
                    text = "• نسخه ${err.versionName.ifBlank { "-" }}: ${err.message}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                    color = MokAdminPalette.TextSecondary
                )
            }
        }
    }
}

@Composable
internal fun UpdateHistoryAndAuditCard(
    history: List<AppReleaseHistoryEntry>,
    auditLogs: List<AppUpdateAuditEntry>,
    onRequestRollback: (AppReleaseHistoryEntry) -> Unit
) {
    UpdateSectionShell(
        title = "تاریخچه نسخه‌ها و لاگ عملیات",
        subtitle = "مشاهده نسخه‌های پیشین و بازگشت کنترل‌شده به نسخه سالم قبلی با تأیید مدیر",
        icon = Icons.Default.History
    ) {
        if (history.isEmpty()) {
            MokText("هنوز نسخه‌ای در تاریخچه انتشار ثبت نشده است.", fontSize = 12.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.TextSecondary)
        } else {
            history.forEach { entry ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MokAdminPalette.SurfaceAlt,
                    border = BorderStroke(0.8.dp, MokAdminPalette.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MokText(
                                text = "نسخه ${entry.versionName.ifBlank { entry.versionCode.toString() }} (کد ${entry.versionCode})",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = MokDeepNavy
                            )
                            MokText(
                                text = if (entry.isRollback) "بازگشت" else if (entry.updateMode == "FORCED") "اجباری" else "اختیاری",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal,
                                color = GoldAccent
                            )
                        }
                        if (entry.releaseNotes.isNotBlank()) {
                            MokText(entry.releaseNotes, fontSize = 11.5.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.TextSecondary)
                        }
                        Button(
                            onClick = { onRequestRollback(entry) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MokDeepNavy, contentColor = GoldLight),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            MokText("انتخاب برای بازگشت", fontSize = 11.5.sp, fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }
        }

        if (auditLogs.isNotEmpty()) {
            HorizontalDivider(color = MokAdminPalette.Border)
            MokText("ثبت اقدامات حساس مدیران", fontSize = 12.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.TextSecondary)
            auditLogs.take(8).forEach { log ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    MokText(log.summary, fontSize = 11.5.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.TextPrimary)
                    MokText(
                        text = "${log.actorUsername.ifBlank { "system" }} • ${if (log.timestampMs > 0L) JalaliCalendar.formatEpochJalaliDate(log.timestampMs) else ""}",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = MokAdminPalette.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
internal fun UpdateSectionShell(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MokAdminPalette.Surface,
        border = BorderStroke(0.9.dp, MokAdminPalette.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MokDeepNavy.copy(alpha = 0.08f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = MokDeepNavy, modifier = Modifier.size(20.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    MokText(title, fontSize = 14.sp, fontWeight = FontWeight.Normal, color = MokDeepNavy)
                    MokText(subtitle, fontSize = 11.sp, fontWeight = FontWeight.Normal, color = MokAdminPalette.TextSecondary)
                }
            }
            content()
        }
    }
}
