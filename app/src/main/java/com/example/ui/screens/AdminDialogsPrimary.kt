package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryNode
import com.example.data.model.CmsPage
import com.example.data.model.MediaItem
import com.example.data.model.MusicEvent
import com.example.data.model.Workshop
import com.example.ui.theme.NavyBlue
import com.example.util.UrlUtils

@Composable
fun CategoryEditDialog(
    initial: CategoryNode?,
    onDismiss: () -> Unit,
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "افزودن دسته‌بندی / منو" else "ویرایش دسته‌بندی", color = NavyBlue) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = parentId, onValueChange = { parentId = it }, label = { Text("شناسه والد (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("نوع بخش:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    types.take(3).forEach { t ->
                        FilterChip(selected = sectionType == t, onClick = { sectionType = t }, label = { Text(t, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    types.drop(3).forEach { t ->
                        FilterChip(selected = sectionType == t, onClick = { sectionType = t }, label = { Text(t, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                OutlinedTextField(value = slug, onValueChange = { slug = it }, label = { Text("اسلاگ انگلیسی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("لینک تصویر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sortOrderText, onValueChange = { sortOrderText = it }, label = { Text("ترتیب نمایش") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("فعال و قابل نمایش")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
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
            }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun PageEditDialog(
    initial: CmsPage?,
    categories: List<CategoryNode>,
    onDismiss: () -> Unit,
    onSave: (CmsPage) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var categoryId by remember { mutableStateOf(initial?.categoryId ?: (categories.firstOrNull()?.id ?: "menu_home")) }
    var content by remember { mutableStateOf(initial?.content ?: "") }
    var coverImage by remember { mutableStateOf(initial?.coverImage ?: "") }
    var status by remember { mutableStateOf(initial?.status ?: "PUBLISHED") }
    var sortOrderText by remember { mutableStateOf((initial?.sortOrder ?: 1L).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "ایجاد صفحه جدید" else "ویرایش صفحه", color = NavyBlue) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان صفحه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = categoryId, onValueChange = { categoryId = it }, label = { Text("شناسه بخش یا دسته مرتبط (مثلاً arc_about یا program_talent)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("متن و محتوای صفحه") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = coverImage, onValueChange = { coverImage = it }, label = { Text("لینک تصویر شاخص") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sortOrderText, onValueChange = { sortOrderText = it }, label = { Text("ترتیب") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PUBLISHED", "DRAFT", "DISABLED").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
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
            }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun MediaEditDialog(
    initial: MediaItem?,
    onDismiss: () -> Unit,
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
                ?: if (sourceSection == "تصویر") "IMAGE" else "APARAT"
        )
    }
    var instrumentTag by remember { mutableStateOf(initial?.instrumentTag ?: "") }
    var genreTag by remember { mutableStateOf(initial?.genreTag ?: "") }
    var sortOrderText by remember { mutableStateOf((initial?.sortOrder ?: 1L).toString()) }
    var approved by remember { mutableStateOf(initial?.approved ?: true) }
    var featured by remember { mutableStateOf(initial?.featured ?: false) }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    val mediaTypes = listOf("APARAT", "VIDEO", "AUDIO", "IMAGE", "BANNER")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "افزودن اثر / رسانه" else "ویرایش اثر / رسانه", color = NavyBlue) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان اثر / ویدئو / صوت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("نوع رسانه:", style = MaterialTheme.typography.labelMedium)
                mediaTypes.chunked(3).forEach { rowTypes ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        rowTypes.forEach { mt ->
                            FilterChip(
                                selected = mediaType == mt,
                                onClick = { mediaType = mt },
                                label = { Text(mt, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                OutlinedTextField(value = sourceUrl, onValueChange = { sourceUrl = it }, label = { Text("لینک آپارات یا رسانه (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = thumbnailUrl, onValueChange = { thumbnailUrl = it }, label = { Text("لینک تصویر کاور") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("مدت زمان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sourceSection, onValueChange = { sourceSection = it }, label = { Text("بخش مبدأ (ویدئو / صوت / تصویر / اجراها / رویدادها / کلوب)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instrumentTag, onValueChange = { instrumentTag = it }, label = { Text("برچسب ساز") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = genreTag, onValueChange = { genreTag = it }, label = { Text("برچسب سبک") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = categoryId, onValueChange = { categoryId = it }, label = { Text("شناسه دسته‌بندی مرتبط") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sortOrderText, onValueChange = { sortOrderText = it }, label = { Text("ترتیب نمایش") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = approved, onCheckedChange = { approved = it })
                    Text("تأییدشده برای انتشار عمومی در برگ\u200Cریزان")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = featured, onCheckedChange = { featured = it })
                    Text("اثر منتخب (Featured)")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("فعال")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    onSave(
                        MediaItem(
                            id = initial?.id ?: "",
                            title = title,
                            description = description,
                            mediaType = mediaType.ifBlank {
                                if (sourceSection == "تصویر") "IMAGE" else "APARAT"
                            },
                            sourceUrl = sourceUrl,
                            embedUrl = if (mediaType == "APARAT") UrlUtils.toAparatEmbedUrl(sourceUrl) else sourceUrl.trim(),
                            thumbnailUrl = thumbnailUrl,
                            duration = duration,
                            categoryId = categoryId,
                            sourceSection = sourceSection,
                            instrumentTag = instrumentTag,
                            genreTag = genreTag,
                            viewCount = initial?.viewCount ?: 0L,
                            approved = approved,
                            featured = featured,
                            active = active,
                            sortOrder = sortOrderText.toLongOrNull() ?: 0L
                        )
                    )
                    onDismiss()
                }
            }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun EventEditDialog(
    initial: MusicEvent?,
    onDismiss: () -> Unit,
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "افزودن رویداد موسیقی" else "ویرایش رویداد", color = NavyBlue) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان رویداد") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dateText, onValueChange = { dateText = it }, label = { Text("تاریخ (شمسی)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = timeText, onValueChange = { timeText = it }, label = { Text("ساعت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("مکان برگزاری") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = artistsSummary, onValueChange = { artistsSummary = it }, label = { Text("تشکل‌ها و گروه‌های همکار") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = participantFormHint, onValueChange = { participantFormHint = it }, label = { Text("راهنمای فرم شرکت‌کننده (نوازنده/گروه)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = spectatorFormHint, onValueChange = { spectatorFormHint = it }, label = { Text("راهنمای فرم تماشاگر") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("لینک تصویر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = registrationLink, onValueChange = { registrationLink = it }, label = { Text("لینک ثبت‌نام خارجی (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = videoLink, onValueChange = { videoLink = it }, label = { Text("لینک ویدئو آپارات") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("فعال")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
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
            }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun WorkshopEditDialog(
    initial: Workshop?,
    onDismiss: () -> Unit,
    onSave: (Workshop) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var instructor by remember { mutableStateOf(initial?.instructor ?: "") }
    var free by remember { mutableStateOf(initial?.free ?: true) }
    var priceText by remember { mutableStateOf(initial?.priceText ?: "") }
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "افزودن کارگاه" else "ویرایش کارگاه", color = NavyBlue) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان کارگاه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instructor, onValueChange = { instructor = it }, label = { Text("نام مدرس") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = free, onCheckedChange = { free = it })
                    Text("کارگاه رایگان است")
                }
                if (!free) {
                    OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text("هزینه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = dateText, onValueChange = { dateText = it }, label = { Text("تاریخ (شمسی)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = timeText, onValueChange = { timeText = it }, label = { Text("ساعت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("محل برگزاری") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = capacity, onValueChange = { capacity = it }, label = { Text("ظرفیت پذیرش (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = categoryKey, onValueChange = { categoryKey = it }, label = { Text("دسته / کلید بخش (مثلاً arc_training)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = linkedEventId, onValueChange = { linkedEventId = it }, label = { Text("شناسه رویداد مرتبط (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = conditions, onValueChange = { conditions = it }, label = { Text("شرایط شرکت") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("لینک تصویر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = registrationLink, onValueChange = { registrationLink = it }, label = { Text("لینک ثبت‌نام") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("فعال")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    onSave(
                        Workshop(
                            id = initial?.id ?: "",
                            title = title,
                            instructor = instructor,
                            free = free,
                            priceText = if (free) "رایگان" else priceText,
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
            }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
