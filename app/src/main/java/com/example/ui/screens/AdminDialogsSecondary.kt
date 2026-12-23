package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.data.model.Artist
import com.example.data.model.Campaign
import com.example.data.model.CategoryNode
import com.example.data.model.ExternalLink
import com.example.data.model.NewsCategory
import com.example.data.model.NewsPost
import com.example.data.model.SeedData
import com.example.data.model.Store
import com.example.data.model.Venue
import com.example.ui.components.MediaUploadHandler
import com.example.ui.components.MediaUploadKind
import com.example.ui.components.MokFormActionFooter
import com.example.ui.components.MokSafeFormDialog
import com.example.ui.components.UniversalMediaUploadField
import com.example.ui.theme.CreamBg
import com.example.ui.theme.NavyBlue

@Composable
fun ArtistEditDialog(
    initial: Artist?,
    instrumentCategories: List<CategoryNode>,
    onDismiss: () -> Unit,
    onUploadMedia: MediaUploadHandler? = null,
    onDeleteMedia: ((String) -> Unit)? = null,
    onSave: (Artist) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var instrument by remember { mutableStateOf(initial?.instrument ?: "") }
    var categoryId by remember { mutableStateOf(initial?.categoryId ?: (instrumentCategories.firstOrNull()?.id ?: "inst_pianists")) }
    var biography by remember { mutableStateOf(initial?.biography ?: "") }
    var resume by remember { mutableStateOf(initial?.resume ?: "") }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl ?: "") }
    var aparatLink by remember { mutableStateOf(initial?.aparatLink ?: "") }
    var socialLinks by remember { mutableStateOf(initial?.socialLinks ?: "") }
    var contactInfo by remember { mutableStateOf(initial?.contactInfo ?: "") }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    MokSafeFormDialog(
        title = if (initial == null) "افزودن هنرمند" else "ویرایش هنرمند",
        headerColor = NavyBlue,
        onDismiss = onDismiss,
        dialogTestTag = "artist_edit_dialog",
        bodyTestTag = "artist_edit_body",
        footerContent = {
            MokFormActionFooter(
                cancelLabel = "انصراف",
                submitLabel = "ذخیره",
                accentColor = NavyBlue,
                isSubmitting = false,
                submitEnabled = name.isNotBlank() && instrument.isNotBlank(),
                onCancel = onDismiss,
                onSubmit = {
                    if (name.isNotBlank() && instrument.isNotBlank()) {
                        onSave(
                            Artist(
                                id = initial?.id ?: "",
                                categoryId = categoryId,
                                name = name,
                                instrument = instrument,
                                biography = biography,
                                resume = resume,
                                imageUrl = imageUrl,
                                aparatLink = aparatLink,
                                socialLinks = socialLinks,
                                contactInfo = contactInfo,
                                active = active
                            )
                        )
                        onDismiss()
                    }
                },
                cancelTestTag = "artist_edit_cancel_btn",
                submitTestTag = "artist_edit_save_btn"
            )
        }
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { MokText("نام و نام خانوادگی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = instrument, onValueChange = { instrument = it }, label = { MokText("ساز یا تخصص") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        MokText("دسته‌بندی:", style = MaterialTheme.typography.labelMedium)
        instrumentCategories.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { cat ->
                    FilterChip(
                        selected = categoryId == cat.id,
                        onClick = { categoryId = cat.id },
                        label = { MokText(cat.title, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
        OutlinedTextField(value = biography, onValueChange = { biography = it }, label = { MokText("بیوگرافی") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = resume, onValueChange = { resume = it }, label = { MokText("سوابق هنری و نمونه اجرا") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        UniversalMediaUploadField(
            label = "تصویر هنرمند",
            value = imageUrl,
            onValueChange = { imageUrl = it },
            kind = MediaUploadKind.IMAGE,
            folder = "artists",
            primaryButtonLabel = "بارگذاری تصویر هنرمند",
            optionalUrlLabel = "یا لینک تصویر (اختیاری)",
            onUpload = onUploadMedia,
            onDeleteRemote = onDeleteMedia,
            testTagPrefix = "artist_image"
        )
        UniversalMediaUploadField(
            label = "ویدئوی نمونه اجرا",
            value = aparatLink,
            onValueChange = { aparatLink = it },
            kind = MediaUploadKind.VIDEO_OR_APARAT,
            folder = "artists-video",
            primaryButtonLabel = "بارگذاری ویدئو از دستگاه",
            optionalUrlLabel = "یا لینک آپارات (اختیاری)",
            onUpload = onUploadMedia,
            onDeleteRemote = onDeleteMedia,
            testTagPrefix = "artist_video"
        )
        OutlinedTextField(value = socialLinks, onValueChange = { socialLinks = it }, label = { MokText("لینک شبکه‌های اجتماعی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = contactInfo, onValueChange = { contactInfo = it }, label = { MokText("اطلاعات تماس مجاز") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = active, onCheckedChange = { active = it })
            MokText("فعال")
        }
    }
}

@Composable
fun VenueEditDialog(
    initial: Venue?,
    onDismiss: () -> Unit,
    onUploadMedia: MediaUploadHandler? = null,
    onDeleteMedia: ((String) -> Unit)? = null,
    onSave: (Venue) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var venueType by remember { mutableStateOf(initial?.venueType ?: "HALL") }
    var genreKey by remember { mutableStateOf(initial?.genreKey ?: "intro") }
    var activityType by remember { mutableStateOf(initial?.activityType ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var capacity by remember { mutableStateOf(initial?.capacity ?: "") }
    var styles by remember { mutableStateOf(initial?.styles ?: "") }
    var upcomingPrograms by remember { mutableStateOf(initial?.upcomingPrograms ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl ?: "") }
    var registrationLink by remember { mutableStateOf(initial?.registrationLink ?: "") }
    var reservationLink by remember { mutableStateOf(initial?.reservationLink ?: "") }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    MokSafeFormDialog(
        title = if (initial == null) "افزودن مکان اجرا" else "ویرایش مکان اجرا",
        headerColor = NavyBlue,
        onDismiss = onDismiss,
        dialogTestTag = "venue_edit_dialog",
        bodyTestTag = "venue_edit_dialog_body",
        footerContent = {
            MokFormActionFooter(
                cancelLabel = "انصراف",
                submitLabel = "ذخیره مکان اجرا",
                accentColor = NavyBlue,
                isSubmitting = false,
                submitEnabled = name.isNotBlank(),
                onCancel = onDismiss,
                onSubmit = {
                    if (name.isNotBlank()) {
                        onSave(
                            Venue(
                                id = initial?.id ?: "",
                                venueType = venueType,
                                genreKey = genreKey,
                                name = name,
                                activityType = activityType,
                                address = address,
                                phone = phone,
                                capacity = capacity,
                                styles = styles,
                                upcomingPrograms = upcomingPrograms,
                                description = description,
                                imageUrl = imageUrl,
                                registrationLink = registrationLink,
                                reservationLink = reservationLink,
                                active = active
                            )
                        )
                        onDismiss()
                    }
                },
                cancelTestTag = "venue_edit_cancel_btn",
                submitTestTag = "venue_edit_save_btn"
            )
        }
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { MokText("نام تالار / کلوب / باشگاه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SeedData.venueTypes.forEach { (code, label) ->
                FilterChip(selected = venueType == code, onClick = { venueType = code }, label = { MokText(label) })
            }
        }
        SeedData.performanceGenres.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { (gk, gl) ->
                    FilterChip(selected = genreKey == gk, onClick = { genreKey = gk }, label = { MokText(gl, style = MaterialTheme.typography.labelSmall) })
                }
            }
        }
        OutlinedTextField(value = activityType, onValueChange = { activityType = it }, label = { MokText("نوع فعالیت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { MokText("نشانی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { MokText("شماره تماس") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = capacity, onValueChange = { capacity = it }, label = { MokText("ظرفیت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = styles, onValueChange = { styles = it }, label = { MokText("سبک‌های موسیقی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = upcomingPrograms, onValueChange = { upcomingPrograms = it }, label = { MokText("برنامه‌های آینده") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { MokText("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        UniversalMediaUploadField(
            label = "تصویر مکان اجرا",
            value = imageUrl,
            onValueChange = { imageUrl = it },
            kind = MediaUploadKind.IMAGE,
            folder = "venues",
            primaryButtonLabel = "بارگذاری تصویر مکان اجرا",
            optionalUrlLabel = "یا لینک تصویر (اختیاری)",
            onUpload = onUploadMedia,
            onDeleteRemote = onDeleteMedia,
            testTagPrefix = "venue_image"
        )
        OutlinedTextField(value = registrationLink, onValueChange = { registrationLink = it }, label = { MokText("لینک ثبت‌نام") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = reservationLink, onValueChange = { reservationLink = it }, label = { MokText("لینک رزرو") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = active, onCheckedChange = { active = it })
            MokText("فعال")
        }
    }
}

@Composable
fun StoreEditDialog(
    initial: Store?,
    onDismiss: () -> Unit,
    onUploadMedia: MediaUploadHandler? = null,
    onDeleteMedia: ((String) -> Unit)? = null,
    onSave: (Store) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var logoUrl by remember { mutableStateOf(initial?.logoUrl ?: "") }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var products by remember { mutableStateOf(initial?.products ?: "") }
    var services by remember { mutableStateOf(initial?.services ?: "") }
    var website by remember { mutableStateOf(initial?.website ?: "") }
    var socialLinks by remember { mutableStateOf(initial?.socialLinks ?: "") }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    MokSafeFormDialog(
        title = if (initial == null) "افزودن نمایشگاه" else "ویرایش نمایشگاه",
        headerColor = NavyBlue,
        onDismiss = onDismiss,
        dialogTestTag = "store_edit_dialog",
        bodyTestTag = "store_edit_body",
        footerContent = {
            MokFormActionFooter(
                cancelLabel = "انصراف",
                submitLabel = "ذخیره",
                accentColor = NavyBlue,
                isSubmitting = false,
                submitEnabled = name.isNotBlank(),
                onCancel = onDismiss,
                onSubmit = {
                    if (name.isNotBlank()) {
                        onSave(
                            Store(
                                id = initial?.id ?: "",
                                name = name,
                                description = description,
                                logoUrl = logoUrl,
                                imageUrl = imageUrl,
                                address = address,
                                phone = phone,
                                products = products,
                                services = services,
                                website = website,
                                socialLinks = socialLinks,
                                active = active
                            )
                        )
                        onDismiss()
                    }
                },
                cancelTestTag = "store_edit_cancel_btn",
                submitTestTag = "store_edit_save_btn"
            )
        }
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { MokText("نام نمایشگاه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { MokText("نشانی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { MokText("شماره تماس") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = products, onValueChange = { products = it }, label = { MokText("محصولات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = services, onValueChange = { services = it }, label = { MokText("خدمات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { MokText("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        UniversalMediaUploadField(
            label = "لوگوی نمایشگاه",
            value = logoUrl,
            onValueChange = { logoUrl = it },
            kind = MediaUploadKind.IMAGE,
            folder = "stores-logo",
            primaryButtonLabel = "بارگذاری لوگو از دستگاه",
            optionalUrlLabel = "یا لینک لوگو (اختیاری)",
            onUpload = onUploadMedia,
            onDeleteRemote = onDeleteMedia,
            testTagPrefix = "store_logo"
        )
        UniversalMediaUploadField(
            label = "تصویر نمایشگاه",
            value = imageUrl,
            onValueChange = { imageUrl = it },
            kind = MediaUploadKind.IMAGE,
            folder = "stores",
            primaryButtonLabel = "بارگذاری تصویر نمایشگاه",
            optionalUrlLabel = "یا لینک تصویر (اختیاری)",
            onUpload = onUploadMedia,
            onDeleteRemote = onDeleteMedia,
            testTagPrefix = "store_image"
        )
        OutlinedTextField(value = website, onValueChange = { website = it }, label = { MokText("وب‌سایت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = socialLinks, onValueChange = { socialLinks = it }, label = { MokText("شبکه‌های اجتماعی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = active, onCheckedChange = { active = it })
            MokText("فعال")
        }
    }
}

@Composable
fun CampaignEditDialog(
    initial: Campaign?,
    onDismiss: () -> Unit,
    onUploadMedia: MediaUploadHandler? = null,
    onDeleteMedia: ((String) -> Unit)? = null,
    onSave: (Campaign) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var colorCategory by remember { mutableStateOf(initial?.colorCategory ?: "RED") }
    var ounBaMan by remember { mutableStateOf(initial?.ounBaMan ?: false) }
    var summary by remember { mutableStateOf(initial?.summary ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var goals by remember { mutableStateOf(initial?.goals ?: "") }
    var conditions by remember { mutableStateOf(initial?.conditions ?: "") }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl ?: "") }
    var startDate by remember { mutableStateOf(initial?.startDate ?: "") }
    var endDate by remember { mutableStateOf(initial?.endDate ?: "") }
    var registrationLink by remember { mutableStateOf(initial?.registrationLink ?: "") }
    var participationLink by remember { mutableStateOf(initial?.participationLink ?: "") }
    var contactInfo by remember { mutableStateOf(initial?.contactInfo ?: "+989183596901") }
    var active by remember { mutableStateOf(initial?.isActiveCampaign ?: true) }
    var linkedVenuesText by remember { mutableStateOf(initial?.linkedVenueNames?.joinToString("، ") ?: "") }
    var requirements by remember { mutableStateOf(initial?.requirements ?: emptyList()) }
    var newReqInstrument by remember { mutableStateOf("") }
    var newReqCountText by remember { mutableStateOf("1") }
    var newReqPartsText by remember { mutableStateOf("") }

    MokSafeFormDialog(
        title = if (initial == null) "افزودن پویش" else "ویرایش پویش",
        headerColor = NavyBlue,
        onDismiss = onDismiss,
        dialogTestTag = "campaign_edit_dialog",
        bodyTestTag = "campaign_edit_body",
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
                        val venuesList = linkedVenuesText.split(",", "،")
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                        onSave(
                            Campaign(
                                id = initial?.id ?: "",
                                title = title,
                                colorCategory = colorCategory,
                                ounBaMan = ounBaMan,
                                summary = summary,
                                description = description,
                                goals = goals,
                                conditions = conditions,
                                imageUrl = imageUrl,
                                startDate = startDate,
                                endDate = endDate,
                                registrationLink = registrationLink,
                                participationLink = participationLink,
                                contactInfo = contactInfo,
                                status = if (active) "ACTIVE" else "INACTIVE",
                                requirements = requirements,
                                linkedVenueNames = venuesList
                            )
                        )
                        onDismiss()
                    }
                },
                cancelTestTag = "campaign_edit_cancel_btn",
                submitTestTag = "campaign_edit_save_btn"
            )
        }
    ) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { MokText("عنوان پویش") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("RED", "DARK", "BLUE", "GREEN").forEach { c ->
                FilterChip(selected = colorCategory == c, onClick = { colorCategory = c }, label = { MokText(c) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = ounBaMan, onCheckedChange = { ounBaMan = it })
            MokText("مرتبط با ساختار «اون با من»")
        }
        OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { MokText("معرفی کوتاه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { MokText("توضیحات کامل") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = goals, onValueChange = { goals = it }, label = { MokText("اهداف") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = conditions, onValueChange = { conditions = it }, label = { MokText("شرایط مشارکت") }, minLines = 2, modifier = Modifier.fillMaxWidth())

        MokText("نیازمندی‌های ساز و پارت‌بندی:", style = MaterialTheme.typography.labelLarge, color = NavyBlue)
        requirements.forEachIndexed { idx, req ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CreamBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        MokText("${req.instrument} — ${req.count} نفر")
                        if (req.parts.isNotEmpty()) {
                            MokText(req.parts.joinToString("، "), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    TextButton(onClick = {
                        requirements = requirements.filterIndexed { i, _ -> i != idx }
                    }) { MokText("حذف") }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = newReqInstrument,
                onValueChange = { newReqInstrument = it },
                label = { MokText("نام ساز (مثلاً ویولن)") },
                singleLine = true,
                modifier = Modifier.weight(2f)
            )
            OutlinedTextField(
                value = newReqCountText,
                onValueChange = { newReqCountText = it.filter { ch -> ch.isDigit() } },
                label = { MokText("تعداد") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = newReqPartsText,
            onValueChange = { newReqPartsText = it },
            label = { MokText("پارت‌ها با ویرگول (مثلاً ویولن ۱، ویولن ۲، ویولن ۳)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedButton(
            onClick = {
                val inst = newReqInstrument.trim()
                if (inst.isNotEmpty()) {
                    val cnt = newReqCountText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                    val parts = newReqPartsText.split(",", "،")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                    requirements = requirements + com.example.data.model.CampaignRequirement(
                        id = "req_${System.currentTimeMillis()}_${requirements.size}",
                        instrument = inst,
                        count = cnt,
                        parts = parts
                    )
                    newReqInstrument = ""
                    newReqCountText = "1"
                    newReqPartsText = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { MokText("افزودن نیازمندی ساز") }

        OutlinedTextField(
            value = linkedVenuesText,
            onValueChange = { linkedVenuesText = it },
            label = { MokText("تالارهای همکار (با ویرگول جدا شود)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { MokText("تاریخ شروع") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = endDate, onValueChange = { endDate = it }, label = { MokText("تاریخ پایان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = registrationLink, onValueChange = { registrationLink = it }, label = { MokText("لینک ثبت‌نام") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = participationLink, onValueChange = { participationLink = it }, label = { MokText("لینک مشارکت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        UniversalMediaUploadField(
            label = "پوستر / تصویر پویش",
            value = imageUrl,
            onValueChange = { imageUrl = it },
            kind = MediaUploadKind.IMAGE,
            folder = "campaigns",
            primaryButtonLabel = "بارگذاری پوستر پویش",
            optionalUrlLabel = "یا لینک پوستر / تصویر (اختیاری)",
            onUpload = onUploadMedia,
            onDeleteRemote = onDeleteMedia,
            testTagPrefix = "campaign_image"
        )
        OutlinedTextField(value = contactInfo, onValueChange = { contactInfo = it }, label = { MokText("اطلاعات تماس") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = active, onCheckedChange = { active = it })
            MokText("فعال (ACTIVE) — در صورت غیرفعال بودن، کدر و مشارکت بسته می‌شود")
        }
    }
}

@Composable
fun ExternalLinkEditDialog(
    initial: ExternalLink?,
    onDismiss: () -> Unit,
    onSave: (ExternalLink) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var url by remember { mutableStateOf(initial?.url ?: "") }
    var linkType by remember { mutableStateOf(initial?.linkType ?: "REGISTRATION") }
    var openMode by remember { mutableStateOf(initial?.openMode ?: "IN_APP") }
    var categoryId by remember { mutableStateOf(initial?.categoryId ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var publishDate by remember { mutableStateOf(initial?.publishDate ?: "") }
    var expiresAt by remember { mutableStateOf(initial?.expiresAt ?: "") }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    val types = listOf("REGISTRATION", "SURVEY", "MEMBERSHIP", "REQUEST", "APARAT", "WEBSITE", "SOCIAL", "DOCUMENT", "OTHER")

    MokSafeFormDialog(
        title = if (initial == null) "افزودن لینک خارجی / نظرسنجی" else "ویرایش لینک",
        headerColor = NavyBlue,
        onDismiss = onDismiss,
        dialogTestTag = "external_link_edit_dialog",
        bodyTestTag = "external_link_edit_body",
        footerContent = {
            MokFormActionFooter(
                cancelLabel = "انصراف",
                submitLabel = "ذخیره",
                accentColor = NavyBlue,
                isSubmitting = false,
                submitEnabled = title.isNotBlank() && url.isNotBlank(),
                onCancel = onDismiss,
                onSubmit = {
                    if (title.isNotBlank() && url.isNotBlank()) {
                        onSave(
                            ExternalLink(
                                id = initial?.id ?: "",
                                title = title,
                                url = url,
                                linkType = linkType,
                                description = description,
                                categoryId = categoryId,
                                openMode = openMode,
                                publishDate = publishDate,
                                expiresAt = expiresAt,
                                active = active
                            )
                        )
                        onDismiss()
                    }
                },
                cancelTestTag = "external_link_cancel_btn",
                submitTestTag = "external_link_save_btn"
            )
        }
    ) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { MokText("عنوان لینک") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = url, onValueChange = { url = it }, label = { MokText("نشانی URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        types.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { t ->
                    FilterChip(selected = linkType == t, onClick = { linkType = t }, label = { MokText(t, style = MaterialTheme.typography.labelSmall) })
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = openMode == "IN_APP", onClick = { openMode = "IN_APP" }, label = { MokText("باز شدن درون برنامه") })
            FilterChip(selected = openMode == "EXTERNAL", onClick = { openMode = "EXTERNAL" }, label = { MokText("مرورگر اصلی") })
        }
        OutlinedTextField(value = categoryId, onValueChange = { categoryId = it }, label = { MokText("شناسه بخش یا صفحه مرتبط") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { MokText("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = publishDate, onValueChange = { publishDate = it }, label = { MokText("تاریخ انتشار (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = expiresAt, onValueChange = { expiresAt = it }, label = { MokText("تاریخ انقضا (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = active, onCheckedChange = { active = it })
            MokText("فعال")
        }
    }
}

@Composable
fun NewsPostEditDialog(
    initial: NewsPost?,
    onDismiss: () -> Unit,
    onUploadMedia: MediaUploadHandler? = null,
    onDeleteMedia: ((String) -> Unit)? = null,
    onSave: (NewsPost) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var summary by remember { mutableStateOf(initial?.summary ?: "") }
    var body by remember { mutableStateOf(initial?.body ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: NewsCategory.PROGRAMS.key) }
    var mediaType by remember { mutableStateOf(initial?.mediaType ?: "TEXT") }
    var publisherName by remember { mutableStateOf(initial?.publisherName ?: "روابط عمومی MOK") }
    var publishedAtText by remember { mutableStateOf(initial?.publishedAtText ?: "امروز") }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl ?: "") }
    var albumDrafts by remember(initial?.id) {
        val seedUrls = initial?.resolvedImageUrls().orEmpty()
        mutableStateOf(
            seedUrls.mapIndexed { idx, url ->
                com.example.data.model.AlbumImageDraft(
                    localId = "news_img_${idx}_${url.hashCode()}",
                    remoteUrl = url,
                    status = com.example.data.model.AlbumUploadStatus.UPLOADED,
                    progress = 1f
                )
            }
        )
    }
    var videoUrl by remember { mutableStateOf(initial?.videoUrl ?: "") }
    var downloadUrl by remember { mutableStateOf(initial?.downloadUrl ?: "") }
    var externalLink by remember { mutableStateOf(initial?.externalLink ?: "") }
    var pinned by remember { mutableStateOf(initial?.pinned ?: false) }
    var published by remember { mutableStateOf(initial?.published ?: true) }

    val cats = NewsCategory.entries.filterNot { it == NewsCategory.ALL }
    val mediaTypes = listOf("TEXT", "IMAGE", "APARAT", "VIDEO")

    MokSafeFormDialog(
        title = if (initial == null) "افزودن خبر جدید" else "ویرایش خبر",
        headerColor = NavyBlue,
        onDismiss = onDismiss,
        dialogTestTag = "news_post_edit_dialog",
        bodyTestTag = "news_post_edit_body",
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
                        val uploadedAlbumUrls = albumDrafts
                            .filter { it.status == com.example.data.model.AlbumUploadStatus.UPLOADED && it.remoteUrl.isNotBlank() }
                            .map { it.remoteUrl.trim() }
                        val finalAlbumUrls = (if (uploadedAlbumUrls.isNotEmpty()) uploadedAlbumUrls else listOfNotNull(imageUrl.trim().takeIf { it.isNotBlank() }))
                            .distinct()
                        val finalCover = finalAlbumUrls.firstOrNull().orEmpty().ifBlank { imageUrl.trim() }
                        onSave(
                            NewsPost(
                                id = initial?.id ?: "",
                                title = title,
                                summary = summary,
                                body = body,
                                category = category,
                                publisherName = publisherName,
                                publishedAtText = publishedAtText,
                                mediaType = if (finalAlbumUrls.isNotEmpty() && mediaType == "TEXT") "IMAGE" else mediaType,
                                imageUrl = finalCover,
                                imageUrls = finalAlbumUrls,
                                videoUrl = videoUrl,
                                downloadUrl = downloadUrl,
                                externalLink = externalLink,
                                likesCount = initial?.likesCount ?: 0,
                                commentsCount = initial?.commentsCount ?: 0,
                                published = published,
                                pinned = pinned,
                                sortOrder = initial?.sortOrder ?: 10L
                            )
                        )
                        onDismiss()
                    }
                },
                cancelTestTag = "news_post_cancel_btn",
                submitTestTag = "news_post_save_btn"
            )
        }
    ) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { MokText("عنوان خبر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { MokText("خلاصه خبر") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = body, onValueChange = { body = it }, label = { MokText("متن کامل خبر") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        MokText("دسته‌بندی خبر:", style = MaterialTheme.typography.labelMedium)
        cats.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { c ->
                    FilterChip(
                        selected = category == c.key,
                        onClick = { category = c.key },
                        label = { MokText(c.titleFa, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
        MokText("نوع رسانه:", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            mediaTypes.forEach { mt ->
                FilterChip(selected = mediaType == mt, onClick = { mediaType = mt }, label = { MokText(mt, style = MaterialTheme.typography.labelSmall) })
            }
        }
        OutlinedTextField(value = publisherName, onValueChange = { publisherName = it }, label = { MokText("منتشرکننده") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = publishedAtText, onValueChange = { publishedAtText = it }, label = { MokText("تاریخ / برچسب زمان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        com.example.ui.components.social.MultiImagePickerAndPreview(
            label = "آلبوم تصاویر خبر",
            folder = "news-images",
            drafts = albumDrafts,
            onDraftsChange = { next ->
                albumDrafts = next
                val firstUploaded = next.firstOrNull {
                    it.status == com.example.data.model.AlbumUploadStatus.UPLOADED && it.remoteUrl.isNotBlank()
                }?.remoteUrl
                if (!firstUploaded.isNullOrBlank()) {
                    imageUrl = firstUploaded
                }
            },
            onUploadMedia = onUploadMedia,
            maxItems = com.example.data.model.DEFAULT_MAX_ALBUM_IMAGES,
            testTagPrefix = "news_album_picker"
        )
        UniversalMediaUploadField(
            label = "تصویر شاخص / افزودن با لینک",
            value = imageUrl,
            onValueChange = { imageUrl = it },
            kind = MediaUploadKind.IMAGE,
            folder = "news-images",
            primaryButtonLabel = "بارگذاری تصویر شاخص",
            optionalUrlLabel = "یا لینک تصویر خبر (اختیاری)",
            onUpload = onUploadMedia,
            onDeleteRemote = onDeleteMedia,
            testTagPrefix = "news_image"
        )
        UniversalMediaUploadField(
            label = "ویدئوی خبر",
            value = videoUrl,
            onValueChange = { videoUrl = it },
            kind = MediaUploadKind.VIDEO_OR_APARAT,
            folder = "news-videos",
            primaryButtonLabel = "بارگذاری ویدئو از دستگاه",
            optionalUrlLabel = "یا لینک ویدئو / آپارات (اختیاری)",
            onUpload = onUploadMedia,
            onDeleteRemote = onDeleteMedia,
            testTagPrefix = "news_video"
        )
        UniversalMediaUploadField(
            label = "فایل پیوست / سند قابل دانلود",
            value = downloadUrl,
            onValueChange = { downloadUrl = it },
            kind = MediaUploadKind.DOCUMENT,
            folder = "news-files",
            primaryButtonLabel = "بارگذاری فایل پیوست از دستگاه",
            optionalUrlLabel = "یا لینک فایل قابل دانلود (اختیاری)",
            onUpload = onUploadMedia,
            onDeleteRemote = onDeleteMedia,
            testTagPrefix = "news_document"
        )
        OutlinedTextField(value = externalLink, onValueChange = { externalLink = it }, label = { MokText("لینک خارجی خبر (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = pinned, onCheckedChange = { pinned = it })
            MokText("خبر برگزیده / سنجاق‌شده")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = published, onCheckedChange = { published = it })
            MokText("منتشر شده")
        }
    }
}
