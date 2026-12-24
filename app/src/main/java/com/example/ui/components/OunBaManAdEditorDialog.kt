package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.OunBaManCampaignStatus
import com.example.data.model.OunBaManContentType
import com.example.data.model.OunBaManMediaItem
import com.example.data.model.OunBaManNeedItem
import com.example.data.model.OunBaManPublicationStatus
import com.example.data.model.OunBaManUrgencyLevel
import com.example.ui.cms.MokCmsTextRole
import com.example.ui.cms.MokText
import com.example.ui.cms.ProvideMokScreenScope
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.util.JalaliCalendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Comprehensive admin-only On Ba Man ad creation & editing dialog.
 *
 * Features:
 * - Zero-permission Android Photo Picker (`PickMultipleVisualMedia` / `PickVisualMedia`)
 * - Up to 4 images with preview, remove, replace, and select-cover controls
 * - OR 1 video with dedicated title, full Persian description, cover picker, and preview
 * - Optional contact phone, external link, capacity, additional info, invitation text
 * - Real link to an existing need (`linkedNeedId` / `linkedNeedTitle`)
 * - Live preview using the redesigned light `OunBaManNeedDetailDialog`
 * - Full CMS `MokText` integration under `ProvideMokScreenScope("oun_ba_man")`
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OunBaManAdEditorDialog(
    initial: OunBaManNeedItem = OunBaManNeedItem(),
    availableNeeds: List<OunBaManNeedItem> = emptyList(),
    onUploadMediaBytes: ((folder: String, fileName: String, bytes: ByteArray, mimeType: String, onUploaded: (Result<String>) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (OunBaManNeedItem, (Boolean, String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember(initial) { mutableStateOf(initial.title) }
    var description by remember(initial) { mutableStateOf(initial.description) }
    var promoText by remember(initial) { mutableStateOf(initial.promoText) }
    var category by remember(initial) { mutableStateOf(initial.category.ifBlank { "نیازمندی موسیقی" }) }
    var city by remember(initial) { mutableStateOf(initial.city.ifBlank { "کرمانشاه" }) }
    var publicationStatus by remember(initial) { mutableStateOf(initial.parsedPublicationStatus) }
    var urgencyLevel by remember(initial) { mutableStateOf(initial.parsedUrgencyLevel) }

    // Media mode: IMAGES (up to 4) vs VIDEO (1 video)
    var isVideoMode by remember(initial) {
        mutableStateOf(initial.parsedContentType == OunBaManContentType.VIDEO || initial.videoUrl.isNotBlank())
    }
    val initialImages = remember(initial) {
        buildList {
            if (initial.coverImageUrl.isNotBlank()) add(initial.coverImageUrl)
            initial.imageUrls.forEach { if (it.isNotBlank() && it !in this) add(it) }
            initial.mediaItems.forEach { if (it.url.isNotBlank() && it.url !in this) add(it.url) }
        }.take(4)
    }
    val images = remember(initial) { mutableStateListOf<String>().apply { addAll(initialImages) } }
    var coverIndex by remember(initial) { mutableIntStateOf(0) }
    var replacingImageIndex by remember { mutableIntStateOf(-1) }
    var manualImageUrl by remember { mutableStateOf("") }

    var videoUrl by remember(initial) { mutableStateOf(initial.videoUrl) }
    var videoTitle by remember(initial) { mutableStateOf(initial.videoTitle) }
    var videoDescription by remember(initial) { mutableStateOf(initial.videoDescription) }
    var videoCoverUrl by remember(initial) { mutableStateOf(initial.videoCoverUrl) }

    // Optional fields
    var contactPhone by remember(initial) { mutableStateOf(initial.contactPhone) }
    var externalLink by remember(initial) { mutableStateOf(initial.externalLink) }
    var capacityText by remember(initial) { mutableStateOf(if (initial.totalCapacity > 0) initial.totalCapacity.toString() else "") }
    var additionalInfo by remember(initial) { mutableStateOf(initial.additionalInfo) }
    var invitationText by remember(initial) { mutableStateOf(initial.invitationText) }
    var isBandRequirement by remember(initial) { mutableStateOf(initial.isBandRequirement) }

    // Real link to existing requirement
    val linkableNeeds = remember(availableNeeds, initial.id) {
        availableNeeds.filter { it.id.isNotBlank() && it.id != initial.id }
    }
    var linkToNeedEnabled by remember(initial) { mutableStateOf(initial.linkedNeedId.isNotBlank()) }
    var linkedNeedId by remember(initial) { mutableStateOf(initial.linkedNeedId) }

    var uploadingCount by remember { mutableIntStateOf(0) }
    var uploadStatusText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var previewItem by remember { mutableStateOf<OunBaManNeedItem?>(null) }

    fun uploadPickedUri(
        uri: android.net.Uri,
        folder: String,
        defaultMime: String,
        ext: String,
        onUrlReady: (String) -> Unit
    ) {
        if (onUploadMediaBytes == null) {
            errorMsg = "سرویس آپلود رسانه در حال حاضر در دسترس نیست؛ می‌توانید نشانی مستقیم وارد کنید."
            return
        }
        uploadingCount++
        uploadStatusText = "در حال بارگذاری رسانه..."
        errorMsg = null
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val mime = context.contentResolver.getType(uri) ?: defaultMime
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    bytes?.let { Triple("obm_${System.currentTimeMillis()}_${images.size}.$ext", it, mime) }
                }.getOrNull()
            }
            if (loaded == null) {
                uploadingCount = (uploadingCount - 1).coerceAtLeast(0)
                uploadStatusText = ""
                errorMsg = "خواندن فایل انتخاب‌شده ناموفق بود."
            } else {
                onUploadMediaBytes(folder, loaded.first, loaded.second, loaded.third) { result ->
                    uploadingCount = (uploadingCount - 1).coerceAtLeast(0)
                    result.fold(
                        onSuccess = { url ->
                            onUrlReady(url)
                            uploadStatusText = if (uploadingCount == 0) "رسانه با موفقیت بارگذاری شد." else uploadStatusText
                        },
                        onFailure = { err ->
                            uploadStatusText = ""
                            errorMsg = err.localizedMessage ?: "خطا در بارگذاری فایل."
                        }
                    )
                }
            }
        }
    }

    val multiImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(4)
    ) { uris ->
        val remaining = (4 - images.size).coerceAtLeast(0)
        uris.take(remaining).forEach { uri ->
            uploadPickedUri(uri, "mok/events/oun-ba-man/images", "image/jpeg", "jpg") { url ->
                if (images.size < 4 && url !in images) images.add(url)
            }
        }
    }

    val replaceImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetIdx = replacingImageIndex
        replacingImageIndex = -1
        if (uri != null && targetIdx in images.indices) {
            uploadPickedUri(uri, "mok/events/oun-ba-man/images", "image/jpeg", "jpg") { url ->
                if (targetIdx in images.indices) images[targetIdx] = url
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            uploadPickedUri(uri, "mok/events/oun-ba-man/videos", "video/mp4", "mp4") { url ->
                videoUrl = url
            }
        }
    }

    val videoCoverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            uploadPickedUri(uri, "mok/events/oun-ba-man/images", "image/jpeg", "jpg") { url ->
                videoCoverUrl = url
            }
        }
    }

    fun buildAdDraft(): OunBaManNeedItem {
        val safeCoverIndex = if (images.isNotEmpty()) coverIndex.coerceIn(0, images.lastIndex) else 0
        val resolvedContentType = when {
            isVideoMode -> OunBaManContentType.VIDEO
            images.size >= 2 -> OunBaManContentType.GALLERY
            images.size == 1 -> OunBaManContentType.IMAGE
            else -> OunBaManContentType.TEXT
        }
        val mediaItemsList = if (!isVideoMode) {
            images.mapIndexed { idx, url ->
                OunBaManMediaItem(url = url, caption = "", order = idx, isFeatured = idx == safeCoverIndex)
            }
        } else emptyList()
        val chosenCover = if (isVideoMode) videoCoverUrl.trim() else images.getOrNull(safeCoverIndex).orEmpty()
        val chosenLinkId = if (linkToNeedEnabled) linkedNeedId else ""
        val chosenLinkTitle = if (chosenLinkId.isNotBlank()) linkableNeeds.firstOrNull { it.id == chosenLinkId }?.title.orEmpty() else ""
        val campaignKey = when (publicationStatus) {
            OunBaManPublicationStatus.DRAFT -> OunBaManCampaignStatus.HIDDEN.key
            OunBaManPublicationStatus.PAUSED -> OunBaManCampaignStatus.PAUSED.key
            OunBaManPublicationStatus.COMPLETED -> OunBaManCampaignStatus.CLOSED.key
            OunBaManPublicationStatus.PUBLISHED -> OunBaManCampaignStatus.ACTIVE.key
        }
        return initial.copy(
            title = title.trim(),
            shortDescription = promoText.trim().ifBlank { description.trim().take(180) },
            description = description.trim(),
            promoText = promoText.trim(),
            invitationText = invitationText.trim(),
            category = category.trim().ifBlank { "نیازمندی موسیقی" },
            city = city.trim().ifBlank { "کرمانشاه" },
            contentType = resolvedContentType.key,
            urgencyLevel = urgencyLevel.key,
            publicationStatus = publicationStatus.key,
            campaignStatusKey = campaignKey,
            coverImageUrl = chosenCover,
            imageUrls = if (isVideoMode) emptyList() else images.toList(),
            mediaItems = mediaItemsList,
            videoUrl = if (isVideoMode) videoUrl.trim() else "",
            videoTitle = if (isVideoMode) videoTitle.trim() else "",
            videoDescription = if (isVideoMode) videoDescription.trim() else "",
            videoCoverUrl = if (isVideoMode) videoCoverUrl.trim() else "",
            contactPhone = contactPhone.trim(),
            externalLink = externalLink.trim(),
            totalCapacity = capacityText.toIntOrNull() ?: 0,
            additionalInfo = additionalInfo.trim(),
            linkedNeedId = chosenLinkId,
            linkedNeedTitle = chosenLinkTitle,
            isBandRequirement = isBandRequirement,
            active = publicationStatus == OunBaManPublicationStatus.PUBLISHED
        )
    }

    fun validateDraft(): String? {
        if (title.trim().length < 3) return "عنوان آگهی باید حداقل ۳ کاراکتر باشد."
        if (uploadingCount > 0) return "لطفاً تا پایان بارگذاری رسانه صبر کنید."
        if (isVideoMode && videoUrl.trim().isBlank()) return "در حالت ویدئو، بارگذاری فایل یا وارد کردن نشانی ویدئو الزامی است."
        if (!isVideoMode && images.isEmpty() && description.trim().length < 10) {
            return "لطفاً حداقل یک تصویر بارگذاری کنید یا حداقل ۱۰ کاراکتر توضیحات بنویسید."
        }
        return null
    }

    ProvideMokScreenScope("oun_ba_man") {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            MokSafeFormDialog(
                title = if (initial.id.isBlank()) "ثبت آگهی جدید پویش «اون با من»" else "ویرایش آگهی پویش «اون با من»",
                headerColor = TraditionalJade,
                onDismiss = { if (!isSubmitting) onDismiss() },
                dismissEnabled = !isSubmitting,
                dialogTestTag = "obm_ad_editor_dialog",
                bodyTestTag = "obm_ad_editor_body",
                footerContent = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { previewItem = buildAdDraft() },
                            border = BorderStroke(1.dp, DeepGold),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("obm_ad_preview_btn")
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, tint = DeepGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            MokText("پیش‌نمایش آگهی", color = DeepGold, cmsRole = MokCmsTextRole.BUTTON_LABEL)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MokFormActionFooter(
                                cancelLabel = "انصراف",
                                submitLabel = if (initial.id.isBlank()) "انتشار آگهی" else "ذخیره تغییرات",
                                accentColor = TraditionalJade,
                                isSubmitting = isSubmitting,
                                onCancel = { if (!isSubmitting) onDismiss() },
                                onSubmit = {
                                    val err = validateDraft()
                                    if (err != null) {
                                        errorMsg = err
                                        return@MokFormActionFooter
                                    }
                                    isSubmitting = true
                                    errorMsg = null
                                    onSave(buildAdDraft()) { ok, msg ->
                                        isSubmitting = false
                                        if (!ok) errorMsg = msg.ifBlank { "ذخیره آگهی ناموفق بود." }
                                    }
                                },
                                cancelTestTag = "obm_ad_cancel_btn",
                                submitTestTag = "obm_ad_save_btn"
                            )
                        }
                    }
                }
            ) {
                // Core Fields
                MokText("اطلاعات اصلی آگهی", style = MaterialTheme.typography.titleSmall, color = MokDeepNavy, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { MokText("عنوان آگهی *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("obm_ad_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; errorMsg = null },
                    label = { MokText("توضیحات کامل فارسی") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("obm_ad_desc_input")
                )
                OutlinedTextField(
                    value = promoText,
                    onValueChange = { promoText = it },
                    label = { MokText("متن تبلیغاتی یا متن معرفی (اختیاری)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { MokText("دسته‌بندی") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { MokText("شهر") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                MokText("وضعیت انتشار:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OunBaManPublicationStatus.entries.forEach { ps ->
                        FilterChip(
                            selected = publicationStatus == ps,
                            onClick = { publicationStatus = ps },
                            label = { MokText(ps.labelFa, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TraditionalJade.copy(alpha = 0.16f),
                                selectedLabelColor = TraditionalJade
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                MokText("میزان فوریت / اولویت:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OunBaManUrgencyLevel.entries.forEach { ul ->
                        FilterChip(
                            selected = urgencyLevel == ul,
                            onClick = { urgencyLevel = ul },
                            label = { MokText(ul.labelFa, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                HorizontalDivider(color = GoldHairline)

                // Media Section: Toggle Images (max 4) vs Video (1)
                MokText("تصاویر یا ویدئوی آگهی", style = MaterialTheme.typography.titleSmall, color = MokDeepNavy, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isVideoMode,
                        onClick = { isVideoMode = false; errorMsg = null },
                        leadingIcon = { Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { MokText("تصاویر (تا ۴ عکس)", style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TraditionalJade.copy(alpha = 0.16f),
                            selectedLabelColor = TraditionalJade
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("obm_mode_images_chip")
                    )
                    FilterChip(
                        selected = isVideoMode,
                        onClick = { isVideoMode = true; errorMsg = null },
                        leadingIcon = { Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { MokText("ویدئو (۱ فایل)", style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MokDeepNavy.copy(alpha = 0.14f),
                            selectedLabelColor = MokDeepNavy
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("obm_mode_video_chip")
                    )
                }

                if (uploadingCount > 0) {
                    LinearProgressIndicator(
                        color = TraditionalJade,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))
                    )
                }
                if (uploadStatusText.isNotBlank()) {
                    MokText(uploadStatusText, style = MaterialTheme.typography.labelSmall, color = TraditionalJade)
                }

                if (!isVideoMode) {
                    OutlinedButton(
                        onClick = {
                            if (images.size >= 4) {
                                errorMsg = "حداکثر ۴ تصویر مجاز است."
                            } else {
                                multiImagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        enabled = images.size < 4 && uploadingCount == 0,
                        border = BorderStroke(1.dp, TraditionalJade),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("obm_pick_images_btn")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = TraditionalJade, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        MokText("انتخاب تصویر از گالری", color = TraditionalJade)
                        Spacer(Modifier.width(4.dp))
                        MokText(
                            "(${JalaliCalendar.toPersianDigits("${images.size}/۴")})",
                            color = TraditionalJade,
                            cmsEditable = false
                        )
                    }

                    if (images.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            itemsIndexed(images) { idx, url ->
                                val isCover = idx == coverIndex.coerceIn(0, images.lastIndex)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CreamBg,
                                    border = BorderStroke(if (isCover) 2.dp else 1.dp, if (isCover) GoldAccent else GoldHairline),
                                    modifier = Modifier.width(108.dp)
                                ) {
                                    Column {
                                        Box(modifier = Modifier.fillMaxWidth().height(86.dp)) {
                                            AsyncImage(
                                                model = url,
                                                contentDescription = "تصویر آگهی",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                                            )
                                            IconButton(
                                                onClick = {
                                                    images.removeAt(idx)
                                                    if (coverIndex >= images.size) coverIndex = 0
                                                },
                                                modifier = Modifier.align(Alignment.TopEnd)
                                            ) {
                                                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.62f), modifier = Modifier.size(22.dp)) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(Icons.Rounded.Close, contentDescription = "حذف تصویر", tint = Color.White, modifier = Modifier.size(14.dp))
                                                    }
                                                }
                                            }
                                            if (isCover) {
                                                Surface(
                                                    color = GoldAccent,
                                                    shape = RoundedCornerShape(bottomEnd = 8.dp),
                                                    modifier = Modifier.align(Alignment.TopStart)
                                                ) {
                                                    MokText("کاور", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            IconButton(
                                                onClick = { coverIndex = idx },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Star,
                                                    contentDescription = "انتخاب به عنوان کاور",
                                                    tint = if (isCover) DeepGold else TextSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    replacingImageIndex = idx
                                                    replaceImagePicker.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.SwapHoriz,
                                                    contentDescription = "جایگزینی تصویر",
                                                    tint = MokDeepNavy,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Optional direct image URL adder
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = manualImageUrl,
                            onValueChange = { manualImageUrl = it },
                            label = { MokText("افزودن لینک تصویر (اختیاری)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val u = manualImageUrl.trim()
                                if (u.isNotBlank() && images.size < 4) {
                                    images.add(u)
                                    manualImageUrl = ""
                                }
                            },
                            enabled = images.size < 4 && manualImageUrl.isNotBlank(),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { MokText("افزودن") }
                    }
                } else {
                    // Video Mode (1 video + title + description + cover)
                    OutlinedButton(
                        onClick = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        enabled = uploadingCount == 0,
                        border = BorderStroke(1.dp, MokDeepNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("obm_pick_video_btn")
                    ) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = MokDeepNavy, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        MokText("انتخاب و بارگذاری ویدئو", color = MokDeepNavy)
                    }
                    OutlinedTextField(
                        value = videoUrl,
                        onValueChange = { videoUrl = it; errorMsg = null },
                        label = { MokText("نشانی فایل ویدئو (URL)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = videoTitle,
                        onValueChange = { videoTitle = it },
                        label = { MokText("عنوان اختصاصی ویدئو") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = videoDescription,
                        onValueChange = { videoDescription = it },
                        label = { MokText("توضیحات کامل فارسی ویدئو") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = {
                                videoCoverPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = uploadingCount == 0,
                            border = BorderStroke(1.dp, DeepGold),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = DeepGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            MokText("انتخاب کاور ویدئو", color = DeepGold)
                        }
                        if (videoCoverUrl.isNotBlank()) {
                            AsyncImage(
                                model = videoCoverUrl,
                                contentDescription = "کاور ویدئو",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp))
                            )
                        }
                    }
                    if (videoUrl.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MokDeepNavy.copy(alpha = 0.06f),
                            border = BorderStroke(0.8.dp, MokDeepNavy.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = TraditionalJade, modifier = Modifier.size(28.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    MokText("ویدئو آماده انتشار است", color = TraditionalJade, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    MokText(videoUrl, color = TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, cmsEditable = false)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = GoldHairline)

                // Link to existing requirement
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = DeepGold, modifier = Modifier.size(18.dp))
                        MokText("اتصال این آگهی به یک نیازمندی", color = TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                    Switch(
                        checked = linkToNeedEnabled,
                        onCheckedChange = {
                            linkToNeedEnabled = it
                            if (!it) linkedNeedId = ""
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = TraditionalJade),
                        modifier = Modifier.testTag("obm_link_need_switch")
                    )
                }

                AnimatedVisibility(visible = linkToNeedEnabled) {
                    if (linkableNeeds.isEmpty()) {
                        MokText("نیازمندی فعالی برای اتصال یافت نشد.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            linkableNeeds.forEach { n ->
                                FilterChip(
                                    selected = linkedNeedId == n.id,
                                    onClick = { linkedNeedId = if (linkedNeedId == n.id) "" else n.id },
                                    label = { MokText(n.title, style = MaterialTheme.typography.labelSmall, cmsEditable = false) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = GoldAccent.copy(alpha = 0.22f),
                                        selectedLabelColor = MokDeepNavy
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = GoldHairline)

                // Optional extra fields
                MokText("اطلاعات تکمیلی (همه اختیاری)", style = MaterialTheme.typography.titleSmall, color = MokDeepNavy, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = contactPhone,
                        onValueChange = { contactPhone = it },
                        label = { MokText("شماره تماس") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = capacityText,
                        onValueChange = { capacityText = it.filter { ch -> ch.isDigit() } },
                        label = { MokText("ظرفیت (۰=نامحدود)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = externalLink,
                    onValueChange = { externalLink = it },
                    label = { MokText("لینک اختصاصی یا خارجی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = invitationText,
                    onValueChange = { invitationText = it },
                    label = { MokText("متن دعوت به مشارکت") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = additionalInfo,
                    onValueChange = { additionalInfo = it },
                    label = { MokText("توضیحات تکمیلی") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { isBandRequirement = !isBandRequirement }
                ) {
                    Checkbox(
                        checked = isBandRequirement,
                        onCheckedChange = { isBandRequirement = it },
                        colors = CheckboxDefaults.colors(checkedColor = TraditionalJade)
                    )
                    MokText("مرتبط با نیازمندی گروه‌نوازی کرمانشاه", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                }

                errorMsg?.let {
                    MokText(it, color = ErrorRed, style = MaterialTheme.typography.bodySmall, cmsEditable = false)
                }
            }
        }
    }

    previewItem?.let { draft ->
        OunBaManNeedDetailDialog(
            need = draft,
            accent = TraditionalJade,
            isPreviewMode = true,
            onDismiss = { previewItem = null },
            onTakeResponsibility = { previewItem = null }
        )
    }
}
