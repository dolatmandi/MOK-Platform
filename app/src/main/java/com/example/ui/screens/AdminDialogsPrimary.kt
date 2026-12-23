package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryNode
import com.example.data.model.CmsPage
import com.example.data.model.MediaItem
import com.example.data.model.MusicEvent
import com.example.data.model.Workshop
import com.example.ui.components.MediaUploadHandler
import com.example.ui.components.MediaUploadKind
import com.example.ui.components.MokFormActionFooter
import com.example.ui.components.MokSafeFormDialog
import com.example.ui.components.UniversalMediaUploadField
import com.example.ui.components.isDirectUploadedOrStreamVideoUrl
import com.example.ui.theme.NavyBlue
import com.example.util.UrlUtils

@Composable
fun CategoryEditDialog(
    initial: CategoryNode?,
    onDismiss: () -> Unit,
    onUploadMedia: MediaUploadHandler? = null,
    onDeleteMedia: ((String) -> Unit)? = null,
    onSave: (CategoryNode) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var parentId by remember { mutableStateOf(initial?.parentId ?: "") }
    var sectionType by remember { mutableStateOf(initial?.sectionType ?: "CUSTOM") }
    var slug by remember { mutableStateOf(initial?.slug ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl ?: "") }
    var sortOrderText by remember { mutableStateOf((initial?.sortOrder ?: 10L).toString()) }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    val types = listOf("MAIN_MENU", "HOME_INSTRUMENT", "COMMUNITY_GROUP", "ARC_MUSIC", "CUSTOM")

    MokSafeFormDialog(
        title = if (initial == null) "افزودن دسته‌بندی / منو" else "ویرایش دسته‌بندی",
        headerColor = NavyBlue,
        onDismiss = onDismiss,
        dialogTestTag = "category_edit_dialog",
        bodyTestTag = "category_edit_body",
        footerContent = {
            MokFormActionFooter(
                cancelLabel = "انصراف",
                submitLabel = "ذخیره",
                accentColor = NavyBlue,
                isSubmitting = false,
                submitEnabled = title.isNotBlank(),
                onCancel = onDismiss,
                onSubmit = {
                    if (title.isNotBlank()) {
                        onSave(
                            CategoryNode(
                                id = initial?.id ?: "",
                                parentId = parentId,
                                sectionType = sectionType,
                                title = title,
                                slug = slug,
                                description = description,
                                imageUrl = imageUrl,
                                sortOrder = sortOrderText.toLongOrNull() ?: 0L,
                                active = active
                            )
                        )
                        onDismiss()
                    }
                },
                cancelTestTag = "category_cancel_btn",
                submitTestTag = "category_save_btn"
            )
        }
    ) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { MokText("عنوان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = parentId, onValueChange = { parentId = it }, label = { MokText("شناسه والد (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        MokText("نوع بخش:", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            types.take(3).forEach { t ->
                FilterChip(selected = sectionType == t, onClick = { sectionType = t }, label = { MokText(t, style = MaterialTheme.typography.labelSmall) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            types.drop(3).forEach { t ->
                FilterChip(selected = sectionType == t, onClick = { sectionType = t }, label = { MokText(t, style = MaterialTheme.typography.labelSmall) })
            }
        }
        OutlinedTextField(value = slug, onValueChange = { slug = it }, label = { MokText("اسلاگ انگلیسی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { MokText("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        UniversalMediaUploadField(
            label = "تصویر دسته‌بندی",
            value = imageUrl,
            onValueChange = { imageUrl = it },
            kind = MediaUploadKind.IMAGE,
            folder = "categories",
            primaryButtonLabel = "بارگذاری تصویر از دستگاه",
            optionalUrlLabel = "یا لینک تصویر (اختیاری)",
            onUpload = onUploadMedia,
            onDeleteRemote = onDeleteMedia,
            testTagPrefix = "category_image"
        )
        OutlinedTextField(value = sortOrderText, onValueChange = { sortOrderText = it }, label = { MokText("ترتیب نمایش") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = active, onCheckedChange = { active = it })
            MokText("فعال و قابل نمایش")
        }
    }
}

@Composable
fun PageEditDialog(
    initial: CmsPage?,
    categories: List<CategoryNode>,
    onDismiss: () -> Unit,
    onUploadMedia: MediaUploadHandler? = null,
    onDeleteMedia: ((String) -> Unit)? = null,
    onSave: (CmsPage) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var categoryId by remember { mutableStateOf(initial?.categoryId ?: (categories.firstOrNull()?.id ?: "menu_home")) }
    var content by remember { mutableStateOf(initial?.content ?: "") }
    var coverImage by remember { mutableStateOf(initial?.coverImage ?: "") }
    var status by remember { mutableStateOf(initial?.status ?: "PUBLISHED") }
    var sortOrderText by remember { mutableStateOf((initial?.sortOrder ?: 1L).toString()) }

    MokSafeFormDialog(
        title = if (initial == null) "ایجاد صفحه جدید" else "ویرایش صفحه",
        headerColor = NavyBlue,
        onDismiss = onDismiss,
        dialogTestTag = "page_edit_dialog",
        bodyTestTag = "page_edit_body",
        footerContent = {
            MokFormActionFooter(
                cancelLabel = "انصراف",
                submitLabel = "ذخیره",
                accentColor = NavyBlue,
                isSubmitting = false,
                submitEnabled = title.isNotBlank() && categoryId.isNotBlank(),
                onCancel = onDismiss,
                onSubmit = {
                    if (title.isNotBlank() && categoryId.isNotBlank()) {
                        onSave(
                            CmsPage(
                                id = initial?.id ?: "",
                                categoryId = categoryId,
                                title = title,
                                content = content,
                                coverImage = coverImage,
                                status = status,
                                sortOrder = sortOrderText.toLongOrNull() ?: 0L
                            )
                        )
                        onDismiss()
                    }
                },
                cancelTestTag = "page_cancel_btn",
                submitTestTag = "page_save_btn"
            )
        }
    ) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { MokText("عنوان صفحه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = categoryId, onValueChange = { categoryId = it }, label = { MokText("شناسه بخش یا دسته مرتبط (مثلاً arc_about یا program_talent)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = content, onValueChange = { content = it }, label = { MokText("متن و محتوای صفحه") }, minLines = 4, modifier = Modifier.fillMaxWidth())
        UniversalMediaUploadField(
            label = "تصویر شاخص صفحه",
            value = coverImage,
            onValueChange = { coverImage = it },
            kind = MediaUploadKind.IMAGE,
            folder = "pages",
            primaryButtonLabel = "بارگذاری تصویر شاخص",
            optionalUrlLabel = "یا لینک تصویر شاخص (اختیاری)",
            onUpload = onUploadMedia,
            onDeleteRemote = onDeleteMedia,
            testTagPrefix = "page_cover"
        )
        OutlinedTextField(value = sortOrderText, onValueChange = { sortOrderText = it }, label = { MokText("ترتیب") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("PUBLISHED", "DRAFT", "DISABLED").forEach { st ->
                FilterChip(selected = status == st, onClick = { status = st }, label = { MokText(st) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaEditDialog(
    initial: MediaItem?,
    onDismiss: () -> Unit,
    categories: List<CategoryNode> = emptyList(),
    onUploadMedia: MediaUploadHandler? = null,
    onDeleteMedia: ((String) -> Unit)? = null,
    onSave: (MediaItem) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var sourceUrl by remember { mutableStateOf(initial?.sourceUrl ?: "") }
    var thumbnailUrl by remember { mutableStateOf(initial?.thumbnailUrl ?: "") }
    var duration by remember { mutableStateOf(initial?.duration ?: "") }
    var categoryId by remember { mutableStateOf(initial?.categoryId ?: "") }
    var sourceSection by remember { mutableStateOf(initial?.sourceSection ?: "ویدئو") }
    var mediaType by remember {
        mutableStateOf(
            initial?.mediaType?.takeIf { it.isNotBlank() }
                ?: if (sourceSection == "تصویر") "IMAGE" else "VIDEO"
        )
    }
    var instrumentTag by remember { mutableStateOf(initial?.instrumentTag ?: "") }
    var genreTag by remember { mutableStateOf(initial?.genreTag ?: "") }
    var sortOrderText by remember { mutableStateOf((initial?.sortOrder ?: 1L).toString()) }
    var approved by remember { mutableStateOf(initial?.approved ?: true) }
    var featured by remember { mutableStateOf(initial?.featured ?: false) }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    val mediaTypeChoices = listOf(
        "VIDEO" to "ویدئو",
        "APARAT" to "آپارات",
        "AUDIO" to "صوت",
        "IMAGE" to "تصویر",
        "BANNER" to "بنر"
    )

    val sourceUploadKind = when (mediaType.uppercase()) {
        "AUDIO" -> MediaUploadKind.AUDIO
        "IMAGE", "BANNER" -> MediaUploadKind.IMAGE
        else -> MediaUploadKind.VIDEO_OR_APARAT
    }
    val sourcePrimaryButtonLabel = when (sourceUploadKind) {
        MediaUploadKind.AUDIO -> "بارگذاری فایل صوتی از دستگاه"
        MediaUploadKind.IMAGE -> "بارگذاری تصویر از دستگاه"
        else -> "بارگذاری ویدئو از دستگاه"
    }
    val sourceOptionalLinkLabel = when (sourceUploadKind) {
        MediaUploadKind.AUDIO -> "یا لینک مستقیم فایل صوتی (اختیاری)"
        MediaUploadKind.IMAGE -> "یا لینک مستقیم تصویر (اختیاری)"
        else -> "یا لینک آپارات / رسانه خارجی (اختیاری)"
    }

    var isSubmitting by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    com.example.ui.components.MokSafeFormDialog(
        title = if (initial == null) "افزودن اثر / رسانه" else "ویرایش اثر / رسانه",
        headerColor = NavyBlue,
        onDismiss = { if (!isSubmitting) onDismiss() },
        dismissEnabled = !isSubmitting,
        dialogTestTag = "barg_media_edit_dialog",
        bodyTestTag = "barg_media_edit_dialog_body",
        footerContent = {
            MokFormActionFooter(
                cancelLabel = "انصراف",
                submitLabel = "ذخیره اثر",
                accentColor = NavyBlue,
                isSubmitting = isSubmitting,
                onCancel = { if (!isSubmitting) onDismiss() },
                onSubmit = {
                    if (title.trim().length < 2) {
                        formError = "عنوان اثر / رسانه الزامی است."
                        return@MokFormActionFooter
                    }
                    isSubmitting = true
                    formError = null
                    val trimmedSource = sourceUrl.trim()
                    val resolvedType = when {
                        trimmedSource.contains("aparat.com", ignoreCase = true) -> "APARAT"
                        isDirectUploadedOrStreamVideoUrl(trimmedSource) && mediaType.equals("APARAT", true) -> "VIDEO"
                        mediaType.isNotBlank() -> mediaType
                        sourceSection == "تصویر" -> "IMAGE"
                        else -> "VIDEO"
                    }
                    onSave(
                        MediaItem(
                            id = initial?.id ?: "",
                            title = title.trim(),
                            description = description.trim(),
                            mediaType = resolvedType,
                            sourceUrl = trimmedSource,
                            embedUrl = if (resolvedType == "APARAT") UrlUtils.toAparatEmbedUrl(trimmedSource) else trimmedSource,
                            thumbnailUrl = thumbnailUrl.trim(),
                            duration = duration.trim(),
                            categoryId = categoryId.trim(),
                            sourceSection = sourceSection.trim(),
                            instrumentTag = instrumentTag.trim(),
                            genreTag = genreTag.trim(),
                            viewCount = initial?.viewCount ?: 0L,
                            approved = approved,
                            featured = featured,
                            active = active,
                            sortOrder = sortOrderText.toLongOrNull() ?: 0L
                        )
                    )
                    isSubmitting = false
                    onDismiss()
                },
                cancelTestTag = "barg_media_cancel_btn",
                submitTestTag = "barg_media_save_btn"
            )
        }
    ) {
        formError?.let { msg ->
            MokText(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { MokText("عنوان اثر / ویدئو / صوت") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("barg_media_title_input")
                )

                MokText("نوع رسانه:", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    mediaTypeChoices.forEach { (mt, faLabel) ->
                        FilterChip(
                            selected = mediaType == mt,
                            onClick = { mediaType = mt },
                            label = { MokText(faLabel, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                // Direct Video / Audio / Image Upload with optional Aparat / external URL
                UniversalMediaUploadField(
                    label = when (sourceUploadKind) {
                        MediaUploadKind.AUDIO -> "فایل صوتی اثر"
                        MediaUploadKind.IMAGE -> "فایل تصویری اثر"
                        else -> "ویدئوی برگ\u200Cریزان"
                    },
                    value = sourceUrl,
                    onValueChange = { nextUrl ->
                        sourceUrl = nextUrl
                        if (nextUrl.contains("aparat.com", ignoreCase = true)) {
                            mediaType = "APARAT"
                        } else if (isDirectUploadedOrStreamVideoUrl(nextUrl) && mediaType == "APARAT") {
                            mediaType = "VIDEO"
                        }
                    },
                    kind = sourceUploadKind,
                    folder = "mok/barg-rizan/videos",
                    primaryButtonLabel = sourcePrimaryButtonLabel,
                    optionalUrlLabel = sourceOptionalLinkLabel,
                    supportingHint = if (sourceUploadKind == MediaUploadKind.VIDEO_OR_APARAT) {
                        "می‌توانید ویدئو را مستقیماً از دستگاه بارگذاری کنید یا به‌صورت اختیاری لینک آپارات وارد نمایید."
                    } else null,
                    showUrlByDefault = mediaType == "APARAT" || sourceUrl.contains("aparat.com", ignoreCase = true),
                    onUpload = onUploadMedia,
                    onDeleteRemote = onDeleteMedia,
                    testTagPrefix = "barg_media_source"
                )

                // Direct Cover Image Upload (replaces mandatory cover URL)
                UniversalMediaUploadField(
                    label = "تصویر کاور",
                    value = thumbnailUrl,
                    onValueChange = { thumbnailUrl = it },
                    kind = MediaUploadKind.IMAGE,
                    folder = "mok/barg-rizan/thumbnails",
                    primaryButtonLabel = "بارگذاری تصویر کاور",
                    optionalUrlLabel = "یا لینک تصویر کاور (اختیاری)",
                    onUpload = onUploadMedia,
                    onDeleteRemote = onDeleteMedia,
                    testTagPrefix = "barg_media_cover"
                )

                OutlinedTextField(
                    value = duration,
                    onValueChange = { duration = it },
                    label = { MokText("مدت زمان (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sourceSection,
                    onValueChange = { sourceSection = it },
                    label = { MokText("بخش مبدأ (ویدئو / صوت / تصویر / اجراها / رویدادها / کلوب)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = instrumentTag,
                    onValueChange = { instrumentTag = it },
                    label = { MokText("برچسب ساز") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = genreTag,
                    onValueChange = { genreTag = it },
                    label = { MokText("برچسب سبک") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Human-readable optional category selector (replaces raw technical category ID text box)
                if (categories.isNotEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("barg_media_category_selector")
                    ) {
                        MokText(
                            text = "دسته‌بندی مرتبط (اختیاری):",
                            style = MaterialTheme.typography.labelMedium
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilterChip(
                                selected = categoryId.isBlank(),
                                onClick = { categoryId = "" },
                                label = { MokText("بدون دسته‌بندی خاص", style = MaterialTheme.typography.labelSmall) }
                            )
                            categories.filter { it.title.isNotBlank() }.take(12).forEach { cat ->
                                FilterChip(
                                    selected = categoryId == cat.id,
                                    onClick = { categoryId = cat.id },
                                    label = { MokText(cat.title, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { MokText("توضیحات") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sortOrderText,
                    onValueChange = { sortOrderText = it },
                    label = { MokText("ترتیب نمایش") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = approved, onCheckedChange = { approved = it })
                    MokText("تأییدشده برای انتشار عمومی در برگ\u200Cریزان")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = featured, onCheckedChange = { featured = it })
                    MokText("اثر منتخب (Featured)")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    MokText("منتشرشده و فعال")
                }
    }
}

@Composable
fun EventEditDialog(
    initial: MusicEvent?,
    onDismiss: () -> Unit,
    onUploadMedia: MediaUploadHandler? = null,
    onDeleteMedia: ((String) -> Unit)? = null,
    onSave: (MusicEvent) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var dateText by remember { mutableStateOf(initial?.dateText ?: "") }
    var timeText by remember { mutableStateOf(initial?.timeText ?: "") }
    var location by remember { mutableStateOf(initial?.location ?: "") }
    var artistsSummary by remember { mutableStateOf(initial?.artistsSummary ?: "") }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl ?: "") }
    var registrationLink by remember { mutableStateOf(initial?.registrationLink ?: "") }
    var videoLink by remember { mutableStateOf(initial?.videoLink ?: "") }
    var participantFormHint by remember { mutableStateOf(initial?.participantFormHint ?: "") }
    var spectatorFormHint by remember { mutableStateOf(initial?.spectatorFormHint ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var active by remember { mutableStateOf((initial?.status ?: "ACTIVE") == "ACTIVE") }

    MokSafeFormDialog(
        title = if (initial == null) "افزودن رویداد موسیقی" else "ویرایش رویداد",
        headerColor = NavyBlue,
        onDismiss = onDismiss,
        dialogTestTag = "event_edit_dialog",
        bodyTestTag = "event_edit_body",
        footerContent = {
            MokFormActionFooter(
                cancelLabel = "انصراف",
                submitLabel = "ذخیره",
                accentColor = NavyBlue,
                isSubmitting = false,
                submitEnabled = title.isNotBlank(),
                onCancel = onDismiss,
                onSubmit = {
                    if (title.isNotBlank()) {
                        onSave(
                            MusicEvent(
                                id = initial?.id ?: "",
                                title = title,
                                description = description,
                                location = location,
                                dateText = dateText,
                                timeText = timeText,
                                artistsSummary = artistsSummary,
                                imageUrl = imageUrl,
                                registrationLink = registrationLink,
                                videoLink = videoLink,
                                participantFormHint = participantFormHint,
                                spectatorFormHint = spectatorFormHint,
                                status = if (active) "ACTIVE" else "INACTIVE"
                            )
                        )
                        onDismiss()
                    }
                },
                cancelTestTag = "event_cancel_btn",
                submitTestTag = "event_save_btn"
            )
        }
    ) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { MokText("عنوان رویداد") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = dateText, onValueChange = { dateText = it }, label = { MokText("تاریخ (شمسی)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = timeText, onValueChange = { timeText = it }, label = { MokText("ساعت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = location, onValueChange = { location = it }, label = { MokText("مکان برگزاری") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = artistsSummary, onValueChange = { artistsSummary = it }, label = { MokText("تشکل‌ها و گروه‌های همکار") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = participantFormHint, onValueChange = { participantFormHint = it }, label = { MokText("راهنمای فرم شرکت‌کننده (نوازنده/گروه)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = spectatorFormHint, onValueChange = { spectatorFormHint = it }, label = { MokText("راهنمای فرم تماشاگر") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        UniversalMediaUploadField(
            label = "تصویر پوستر رویداد",
            value = imageUrl,
            onValueChange = { imageUrl = it },
            kind = MediaUploadKind.IMAGE,
            folder = "events",
            primaryButtonLabel = "بارگذاری پوستر از دستگاه",
            optionalUrlLabel = "یا لینک تصویر پوستر (اختیاری)",
            onUpload = onUploadMedia,
            onDeleteRemote = onDeleteMedia,
            testTagPrefix = "event_poster"
        )
        OutlinedTextField(value = registrationLink, onValueChange = { registrationLink = it }, label = { MokText("لینک ثبت‌نام خارجی (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        UniversalMediaUploadField(
            label = "ویدئوی معرفی رویداد",
            value = videoLink,
            onValueChange = { videoLink = it },
            kind = MediaUploadKind.VIDEO_OR_APARAT,
            folder = "events-video",
            primaryButtonLabel = "بارگذاری ویدئو از دستگاه",
            optionalUrlLabel = "یا لینک آپارات / ویدئو (اختیاری)",
            onUpload = onUploadMedia,
            onDeleteRemote = onDeleteMedia,
            testTagPrefix = "event_video"
        )
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { MokText("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = active, onCheckedChange = { active = it })
            MokText("فعال")
        }
    }
}

@Composable
fun WorkshopEditDialog(
    initial: Workshop?,
    onDismiss: () -> Unit,
    onUploadMedia: MediaUploadHandler? = null,
    onDeleteMedia: ((String) -> Unit)? = null,
    onSave: (Workshop) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var instructor by remember { mutableStateOf(initial?.instructor ?: "") }
    var free by remember { mutableStateOf(initial?.free ?: true) }
    var priceText by remember {
        mutableStateOf(
            initial?.let {
                val raw = it.priceText.trim()
                if (raw == "رایگان" || raw == "غیررایگان" || raw == "غیر رایگان" || raw == "غیر\u200Cرایگان") {
                    it.displayTypeOrPriceLabel()
                } else raw
            } ?: ""
        )
    }
    var dateText by remember { mutableStateOf(initial?.dateText ?: "") }
    var timeText by remember { mutableStateOf(initial?.timeText ?: "") }
    var location by remember { mutableStateOf(initial?.location ?: "") }
    var conditions by remember { mutableStateOf(initial?.conditions ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl ?: "") }
    var registrationLink by remember { mutableStateOf(initial?.registrationLink ?: "") }
    var linkedEventId by remember { mutableStateOf(initial?.linkedEventId ?: "") }
    var capacity by remember { mutableStateOf(initial?.capacity ?: "") }
    var categoryKey by remember { mutableStateOf(initial?.categoryKey ?: "general") }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    MokSafeFormDialog(
        title = if (initial == null) "افزودن کارگاه" else "ویرایش کارگاه",
        headerColor = NavyBlue,
        onDismiss = onDismiss,
        dialogTestTag = "workshop_edit_dialog",
        bodyTestTag = "workshop_edit_body",
        footerContent = {
            MokFormActionFooter(
                cancelLabel = "انصراف",
                submitLabel = "ذخیره",
                accentColor = NavyBlue,
                isSubmitting = false,
                submitEnabled = title.isNotBlank(),
                onCancel = onDismiss,
                onSubmit = {
                    if (title.isNotBlank()) {
                        onSave(
                            Workshop(
                                id = initial?.id ?: "",
                                title = title,
                                instructor = instructor,
                                free = free,
                                priceText = if (free) {
                                    "عمومی"
                                } else {
                                    priceText.trim()
                                        .replace("غیررایگان", "اختصاصی")
                                        .replace("غیر رایگان", "اختصاصی")
                                        .replace("غیر\u200Cرایگان", "اختصاصی")
                                        .replace("رایگان", "عمومی")
                                        .ifBlank { "اختصاصی" }
                                },
                                dateText = dateText,
                                timeText = timeText,
                                location = location,
                                conditions = conditions,
                                description = description,
                                imageUrl = imageUrl,
                                registrationLink = registrationLink,
                                linkedEventId = linkedEventId.trim(),
                                capacity = capacity.trim(),
                                categoryKey = categoryKey.trim().ifBlank { "general" },
                                active = active
                            )
                        )
                        onDismiss()
                    }
                },
                cancelTestTag = "workshop_cancel_btn",
                submitTestTag = "workshop_save_btn"
            )
        }
    ) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { MokText("عنوان کارگاه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = instructor, onValueChange = { instructor = it }, label = { MokText("نام مدرس") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        MokText("نوع کارگاه:", style = MaterialTheme.typography.labelMedium, color = NavyBlue)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = free,
                onClick = { free = true },
                label = { MokText("عمومی") },
                modifier = Modifier.testTag("workshop_category_public_chip")
            )
            FilterChip(
                selected = !free,
                onClick = { free = false },
                label = { MokText("اختصاصی") },
                modifier = Modifier.testTag("workshop_category_exclusive_chip")
            )
        }
        if (!free) {
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it },
                label = { MokText("هزینه / برچسب نمایشی (اختیاری)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        OutlinedTextField(value = dateText, onValueChange = { dateText = it }, label = { MokText("تاریخ (شمسی)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = timeText, onValueChange = { timeText = it }, label = { MokText("ساعت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = location, onValueChange = { location = it }, label = { MokText("محل برگزاری") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = capacity, onValueChange = { capacity = it }, label = { MokText("ظرفیت پذیرش (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = categoryKey, onValueChange = { categoryKey = it }, label = { MokText("دسته / کلید بخش (مثلاً arc_training)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = linkedEventId, onValueChange = { linkedEventId = it }, label = { MokText("شناسه رویداد مرتبط (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = conditions, onValueChange = { conditions = it }, label = { MokText("شرایط شرکت") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { MokText("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        UniversalMediaUploadField(
            label = "تصویر کارگاه",
            value = imageUrl,
            onValueChange = { imageUrl = it },
            kind = MediaUploadKind.IMAGE,
            folder = "workshops",
            primaryButtonLabel = "بارگذاری تصویر کارگاه",
            optionalUrlLabel = "یا لینک تصویر (اختیاری)",
            onUpload = onUploadMedia,
            onDeleteRemote = onDeleteMedia,
            testTagPrefix = "workshop_image"
        )
        OutlinedTextField(value = registrationLink, onValueChange = { registrationLink = it }, label = { MokText("لینک ثبت‌نام") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = active, onCheckedChange = { active = it })
            MokText("فعال")
        }
    }
}

