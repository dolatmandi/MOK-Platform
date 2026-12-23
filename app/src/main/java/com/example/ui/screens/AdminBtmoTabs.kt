package com.example.ui.screens

import com.example.ui.cms.MokText

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AngelsColorGroup
import com.example.data.model.AngelsStatus
import com.example.data.model.AppUser
import com.example.data.model.BtmoShowcaseConfig
import com.example.data.model.ChatReport
import com.example.data.model.ClubPublicProgram
import com.example.data.model.ElevatorFloor
import com.example.data.model.GenreClub
import com.example.data.model.GroupProductionRequest
import com.example.data.model.InstrumentHouse
import com.example.data.model.OrgIntroVideoCategory
import com.example.data.model.OrganizationItem
import com.example.data.model.PositionConfig
import com.example.data.model.SocialLinkItem
import com.example.data.model.UserRole
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun LazyListScope.adminOrganizationsFloorsPositionsSocialSection(
    organizations: List<OrganizationItem>,
    floors: List<ElevatorFloor>,
    positions: List<PositionConfig>,
    socialLinks: List<SocialLinkItem>,
    onAddOrg: () -> Unit,
    onEditOrg: (OrganizationItem) -> Unit,
    onDeleteOrg: (String) -> Unit,
    onAddFloor: () -> Unit,
    onEditFloor: (ElevatorFloor) -> Unit,
    onEditPosition: (PositionConfig) -> Unit,
    onAddSocial: () -> Unit,
    onEditSocial: (SocialLinkItem) -> Unit,
    onDeleteSocial: (String) -> Unit,
    showcaseConfig: BtmoShowcaseConfig = BtmoShowcaseConfig(),
    onSaveShowcase: (BtmoShowcaseConfig) -> Unit = {},
    onUploadMediaFile: (
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) -> Unit = { _, _, _, _, _ -> }
) {
    item {
        BtmoShowcaseAdminCard(
            current = showcaseConfig,
            onSave = onSaveShowcase,
            onUploadMediaFile = onUploadMediaFile
        )
    }
    item {
        OrgIntroVideosAdminCard(
            current = showcaseConfig,
            onSave = onSaveShowcase,
            onUploadMediaFile = onUploadMediaFile
        )
    }
    item {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = GoldAccent.copy(alpha = 0.4f))
        Button(
            onClick = onAddOrg,
            colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_add_org_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = GoldLight)
            Spacer(Modifier.width(6.dp))
            MokText("افزودن تشکل موسیقی جدید (منوی انتخاب اولیه)", fontWeight = FontWeight.Normal)
        }
    }
    items(organizations, key = { "org_${it.id}" }) { org ->
        val cmsConfig = com.example.ui.cms.LocalMokCmsConfig.current
        val cmsEditor = com.example.ui.cms.LocalMokCmsAdminEditor.current
        val orgVisId = "org_card_${org.id}"
        val isOrgHidden = cmsConfig.isHidden(orgVisId)
        BetmoLuxuryGlassCard(
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.alpha(if (isOrgHidden) 0.50f else 1f)
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    MokText(org.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    MokText(
                        text = "${org.categoryType} • ${if (isOrgHidden) "مخفی از کاربران" else if (org.active) "فعال" else "غیرفعال"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOrgHidden) MaterialTheme.colorScheme.error else DeepGold
                    )
                }
                IconButton(onClick = { onEditOrg(org) }) { Icon(Icons.Default.Edit, contentDescription = "ویرایش") }
                IconButton(
                    onClick = { cmsEditor.onToggleVisibility(orgVisId, org.name) },
                    modifier = Modifier.testTag("admin_org_eye_${org.id}")
                ) {
                    Icon(
                        imageVector = if (isOrgHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (isOrgHidden) "نمایان کردن تشکل" else "مخفی کردن تشکل",
                        tint = if (isOrgHidden) MaterialTheme.colorScheme.error else DarkBrown
                    )
                }
            }
        }
    }

    item {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = GoldAccent.copy(alpha = 0.4f))
        Button(
            onClick = onAddFloor,
            colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = GoldLight)
            Spacer(Modifier.width(6.dp))
            MokText("افزودن / ویرایش طبقات آسانسور", fontWeight = FontWeight.Normal)
        }
    }
    items(floors, key = { "floor_${it.id}" }) { fl ->
        BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    MokText("طبقه ${fl.floorNumber}: ${fl.title}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    MokText("بخش: ${fl.sectionName} | مسیر: ${fl.routeKey}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                }
                IconButton(onClick = { onEditFloor(fl) }) { Icon(Icons.Default.Edit, contentDescription = "ویرایش") }
            }
        }
    }

    item {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = GoldAccent.copy(alpha = 0.4f))
        MokText("تنظیمات ۴ دسته‌بندی اصلی (عمومی، تخصصی، اطلس، انجلس)", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
    }
    items(positions, key = { "pos_${it.id}" }) { pos ->
        BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    MokText(pos.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    MokText(pos.subtitle, style = MaterialTheme.typography.labelSmall, color = DeepGold)
                }
                IconButton(onClick = { onEditPosition(pos) }) { Icon(Icons.Default.Edit, contentDescription = "ویرایش") }
            }
        }
    }

    item {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = GoldAccent.copy(alpha = 0.4f))
        Button(
            onClick = onAddSocial,
            colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_add_social_btn")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = GoldLight)
            Spacer(Modifier.width(6.dp))
            MokText("افزودن لینک «ما را دنبال کنید» (شبکه‌های اجتماعی)", fontWeight = FontWeight.Normal)
        }
    }
    items(socialLinks, key = { "soc_${it.id}" }) { link ->
        BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    MokText("${link.platform}: ${link.title}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    MokText(link.url, style = MaterialTheme.typography.labelSmall, color = DeepGold)
                }
                IconButton(onClick = { onEditSocial(link) }) { Icon(Icons.Default.Edit, contentDescription = "ویرایش") }
                IconButton(onClick = { onDeleteSocial(link.id) }) { Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

@Composable
private fun BtmoShowcaseAdminCard(
    current: BtmoShowcaseConfig,
    onSave: (BtmoShowcaseConfig) -> Unit,
    onUploadMediaFile: (
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var conceptText by remember(current) { mutableStateOf(current.conceptText) }
    var goldenAngelsText by remember(current) { mutableStateOf(current.goldenAngelsText) }
    var colorfulText by remember(current) { mutableStateOf(current.colorfulText) }
    var goalsAndStructureText by remember(current) { mutableStateOf(current.goalsAndStructureText) }
    var introVideoTitle by remember(current) { mutableStateOf(current.introVideoTitle) }
    var introVideoUrl by remember(current) { mutableStateOf(current.introVideoUrl) }
    var introVideoCoverUrl by remember(current) { mutableStateOf(current.introVideoCoverUrl) }
    var introCardVideoUrl by remember(current) { mutableStateOf(current.introCardVideoUrl) }
    var introCardCoverUrl by remember(current) { mutableStateOf(current.introCardCoverUrl) }
    var hybridEducationVideoUrl by remember(current) { mutableStateOf(current.hybridEducationVideoUrl) }
    var hybridEducationCoverUrl by remember(current) { mutableStateOf(current.hybridEducationCoverUrl) }
    var colorfulAngelsVideoUrl by remember(current) { mutableStateOf(current.colorfulAngelsVideoUrl) }
    var colorfulAngelsCoverUrl by remember(current) { mutableStateOf(current.colorfulAngelsCoverUrl) }
    var departureVideoUrl by remember(current) { mutableStateOf(current.departureVideoUrl) }
    var departureCoverUrl by remember(current) { mutableStateOf(current.departureCoverUrl) }
    var activeMediaTarget by remember { mutableStateOf("INTRO") }
    var uploadFeedback by remember { mutableStateOf("") }

    fun readUriBytes(uri: Uri, defaultExt: String, defaultMime: String): Triple<String, ByteArray, String>? {
        val mime = context.contentResolver.getType(uri) ?: defaultMime
        val name = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull().orEmpty().ifBlank { "btmo_${System.currentTimeMillis()}.$defaultExt" }
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        return Triple(name, bytes, mime)
    }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) { readUriBytes(uri, "jpg", "image/jpeg") }
                if (loaded != null) {
                    val (fname, bytes, mime) = loaded
                    if (bytes.size > 10 * 1024 * 1024) {
                        uploadFeedback = "حجم تصویر کاور نباید بیشتر از ۱۰ مگابایت باشد."
                    } else {
                        onUploadMediaFile("btmo", fname, bytes, mime) { url ->
                            when (activeMediaTarget) {
                                "INTRO_CARD" -> {
                                    introCardCoverUrl = url
                                    uploadFeedback = "کاور کارت آشنایی با BTMO بارگذاری شد."
                                }
                                "HYBRID" -> {
                                    hybridEducationCoverUrl = url
                                    uploadFeedback = "کاور کارت آموزش هیبریدی بارگذاری شد."
                                }
                                "COLORFUL_ANGELS" -> {
                                    colorfulAngelsCoverUrl = url
                                    uploadFeedback = "کاور کارت COLORFUL ANGELS بارگذاری شد."
                                }
                                "DEPARTURE" -> {
                                    departureCoverUrl = url
                                    uploadFeedback = "کاور کارت عزیمت بارگذاری شد."
                                }
                                else -> {
                                    introVideoCoverUrl = url
                                    uploadFeedback = "کاور ویدئوی معرفی BTMO بارگذاری شد."
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) { readUriBytes(uri, "mp4", "video/mp4") }
                if (loaded != null) {
                    val (fname, bytes, mime) = loaded
                    if (bytes.size > 50 * 1024 * 1024) {
                        uploadFeedback = "حجم ویدئو نباید بیشتر از ۵۰ مگابایت باشد."
                    } else {
                        onUploadMediaFile("btmo", fname, bytes, mime) { url ->
                            when (activeMediaTarget) {
                                "INTRO_CARD" -> {
                                    introCardVideoUrl = url
                                    uploadFeedback = "ویدئوی کارت آشنایی با BTMO بارگذاری شد."
                                }
                                "HYBRID" -> {
                                    hybridEducationVideoUrl = url
                                    uploadFeedback = "ویدئوی کارت آموزش هیبریدی بارگذاری شد."
                                }
                                "COLORFUL_ANGELS" -> {
                                    colorfulAngelsVideoUrl = url
                                    uploadFeedback = "ویدئوی کارت COLORFUL ANGELS بارگذاری شد."
                                }
                                "DEPARTURE" -> {
                                    departureVideoUrl = url
                                    uploadFeedback = "ویدئوی کارت عزیمت بارگذاری شد."
                                }
                                else -> {
                                    introVideoUrl = url
                                    uploadFeedback = "ویدئوی معرفی BTMO بارگذاری شد."
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.testTag("admin_btmo_showcase_card")
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MokText(
                text = "مدیریت محتوا و ویدئوهای صفحه BTMO | آموزش موسیقی",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            OutlinedTextField(
                value = goalsAndStructureText,
                onValueChange = { goalsAndStructureText = it },
                label = { MokText("اهداف و ساختار تکمیلی BTMO") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = introVideoTitle,
                onValueChange = { introVideoTitle = it },
                label = { MokText("عنوان ویدئوی معرفی رسمی BTMO") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            BtmoVideoSlotEditor(
                title = "ویدئوی معرفی رسمی BTMO",
                videoUrlValue = introVideoUrl,
                onVideoUrlChange = { introVideoUrl = it },
                coverUrlValue = introVideoCoverUrl,
                onCoverUrlChange = { introVideoCoverUrl = it },
                onUploadVideoClick = {
                    activeMediaTarget = "INTRO"
                    videoPicker.launch("video/*")
                },
                onUploadCoverClick = {
                    activeMediaTarget = "INTRO"
                    coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            )
            BtmoVideoSlotEditor(
                title = "آشنایی با BTMO",
                videoUrlValue = introCardVideoUrl,
                onVideoUrlChange = { introCardVideoUrl = it },
                coverUrlValue = introCardCoverUrl,
                onCoverUrlChange = { introCardCoverUrl = it },
                onUploadVideoClick = {
                    activeMediaTarget = "INTRO_CARD"
                    videoPicker.launch("video/*")
                },
                onUploadCoverClick = {
                    activeMediaTarget = "INTRO_CARD"
                    coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            )
            BtmoVideoSlotEditor(
                title = "آموزش هیبریدی",
                videoUrlValue = hybridEducationVideoUrl,
                onVideoUrlChange = { hybridEducationVideoUrl = it },
                coverUrlValue = hybridEducationCoverUrl,
                onCoverUrlChange = { hybridEducationCoverUrl = it },
                onUploadVideoClick = {
                    activeMediaTarget = "HYBRID"
                    videoPicker.launch("video/*")
                },
                onUploadCoverClick = {
                    activeMediaTarget = "HYBRID"
                    coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            )
            BtmoVideoSlotEditor(
                title = "COLORFUL ANGELS",
                videoUrlValue = colorfulAngelsVideoUrl,
                onVideoUrlChange = { colorfulAngelsVideoUrl = it },
                coverUrlValue = colorfulAngelsCoverUrl,
                onCoverUrlChange = { colorfulAngelsCoverUrl = it },
                onUploadVideoClick = {
                    activeMediaTarget = "COLORFUL_ANGELS"
                    videoPicker.launch("video/*")
                },
                onUploadCoverClick = {
                    activeMediaTarget = "COLORFUL_ANGELS"
                    coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            )
            BtmoVideoSlotEditor(
                title = "عزیمت",
                videoUrlValue = departureVideoUrl,
                onVideoUrlChange = { departureVideoUrl = it },
                coverUrlValue = departureCoverUrl,
                onCoverUrlChange = { departureCoverUrl = it },
                onUploadVideoClick = {
                    activeMediaTarget = "DEPARTURE"
                    videoPicker.launch("video/*")
                },
                onUploadCoverClick = {
                    activeMediaTarget = "DEPARTURE"
                    coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            )
            if (uploadFeedback.isNotBlank()) {
                MokText(uploadFeedback, style = MaterialTheme.typography.labelSmall, color = TraditionalJade)
            }
            Button(
                onClick = {
                    onSave(
                        current.copy(
                            conceptText = conceptText.trim(),
                            goldenAngelsText = goldenAngelsText.trim(),
                            colorfulText = colorfulText.trim(),
                            goalsAndStructureText = goalsAndStructureText.trim(),
                            introVideoTitle = introVideoTitle.trim(),
                            introVideoUrl = introVideoUrl.trim(),
                            introVideoCoverUrl = introVideoCoverUrl.trim(),
                            introCardVideoUrl = introCardVideoUrl.trim(),
                            introCardCoverUrl = introCardCoverUrl.trim(),
                            hybridEducationVideoUrl = hybridEducationVideoUrl.trim(),
                            hybridEducationCoverUrl = hybridEducationCoverUrl.trim(),
                            colorfulAngelsVideoUrl = colorfulAngelsVideoUrl.trim(),
                            colorfulAngelsCoverUrl = colorfulAngelsCoverUrl.trim(),
                            departureVideoUrl = departureVideoUrl.trim(),
                            departureCoverUrl = departureCoverUrl.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_btmo_showcase_save_btn")
            ) {
                MokText("ذخیره محتوا و ویدئوهای BTMO", fontWeight = FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun OrgIntroVideosAdminCard(
    current: BtmoShowcaseConfig,
    onSave: (BtmoShowcaseConfig) -> Unit,
    onUploadMediaFile: (
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var videoUrls by remember(current) {
        mutableStateOf(OrgIntroVideoCategory.entries.associateWith { current.orgVideoUrl(it) })
    }
    var coverUrls by remember(current) {
        mutableStateOf(OrgIntroVideoCategory.entries.associateWith { current.orgCoverUrl(it) })
    }
    var activeCategory by remember { mutableStateOf(OrgIntroVideoCategory.STUDENT_SCHOOL) }
    var uploadFeedback by remember { mutableStateOf("") }

    fun buildUpdatedConfig(
        vMap: Map<OrgIntroVideoCategory, String> = videoUrls,
        cMap: Map<OrgIntroVideoCategory, String> = coverUrls
    ): BtmoShowcaseConfig {
        var updated = current
        OrgIntroVideoCategory.entries.forEach { cat ->
            updated = updated.withOrgVideo(
                category = cat,
                videoUrl = vMap[cat].orEmpty().trim(),
                coverUrl = cMap[cat].orEmpty().trim()
            )
        }
        return updated
    }

    fun readUriBytes(uri: Uri, defaultExt: String, defaultMime: String): Triple<String, ByteArray, String>? {
        val mime = context.contentResolver.getType(uri) ?: defaultMime
        val name = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull().orEmpty().ifBlank { "org_intro_${System.currentTimeMillis()}.$defaultExt" }
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        return Triple(name, bytes, mime)
    }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val targetCat = activeCategory
            scope.launch {
                val loaded = withContext(Dispatchers.IO) { readUriBytes(uri, "jpg", "image/jpeg") }
                if (loaded != null) {
                    val (fname, bytes, mime) = loaded
                    if (bytes.size > 10 * 1024 * 1024) {
                        uploadFeedback = "حجم تصویر کاور نباید بیشتر از ۱۰ مگابایت باشد."
                    } else {
                        onUploadMediaFile("org_intro_${targetCat.key}", fname, bytes, mime) { url ->
                            if (url.isNotBlank()) {
                                val nextCovers = coverUrls.toMutableMap().apply { put(targetCat, url) }
                                coverUrls = nextCovers
                                onSave(buildUpdatedConfig(videoUrls, nextCovers))
                                uploadFeedback = "کاور «${targetCat.titleFa}» بارگذاری و ذخیره شد."
                            } else {
                                uploadFeedback = "بارگذاری کاور «${targetCat.titleFa}» ناموفق بود."
                            }
                        }
                    }
                }
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val targetCat = activeCategory
            scope.launch {
                val loaded = withContext(Dispatchers.IO) { readUriBytes(uri, "mp4", "video/mp4") }
                if (loaded != null) {
                    val (fname, bytes, mime) = loaded
                    if (bytes.size > 50 * 1024 * 1024) {
                        uploadFeedback = "حجم ویدیو نباید بیشتر از ۵۰ مگابایت باشد."
                    } else {
                        onUploadMediaFile("org_intro_${targetCat.key}", fname, bytes, mime) { url ->
                            if (url.isNotBlank()) {
                                val nextVideos = videoUrls.toMutableMap().apply { put(targetCat, url) }
                                videoUrls = nextVideos
                                onSave(buildUpdatedConfig(nextVideos, coverUrls))
                                uploadFeedback = "ویدیوی معرفی «${targetCat.titleFa}» بارگذاری و ذخیره شد."
                            } else {
                                uploadFeedback = "بارگذاری ویدیوی معرفی «${targetCat.titleFa}» ناموفق بود."
                            }
                        }
                    }
                }
            }
        }
    }

    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.testTag("admin_org_intro_videos_card")
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MokText(
                text = "مدیریت ویدیوهای معرفی ۴ دسته تشکل‌ها",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            MokText(
                text = "هر یک از ۴ دسته‌بندی اصلی تشکل‌ها دارای ویدیو و تصویر کاور کاملاً مستقل است؛ بارگذاری، جایگزینی یا حذف هر دسته بدون اثر بر سایر دسته‌ها ذخیره می‌شود.",
                style = MaterialTheme.typography.bodySmall,
                color = DeepGold
            )
            OrgIntroVideoCategory.entries.forEach { category ->
                val vUrl = videoUrls[category].orEmpty()
                val cUrl = coverUrls[category].orEmpty()
                BtmoVideoSlotEditor(
                    title = category.titleFa,
                    videoUrlValue = vUrl,
                    onVideoUrlChange = { next ->
                        videoUrls = videoUrls.toMutableMap().apply { put(category, next) }
                    },
                    coverUrlValue = cUrl,
                    onCoverUrlChange = { next ->
                        coverUrls = coverUrls.toMutableMap().apply { put(category, next) }
                    },
                    onUploadVideoClick = {
                        activeCategory = category
                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    onUploadCoverClick = {
                        activeCategory = category
                        coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onDeleteClick = if (vUrl.isNotBlank() || cUrl.isNotBlank()) {
                        {
                            val nextVideos = videoUrls.toMutableMap().apply { put(category, "") }
                            val nextCovers = coverUrls.toMutableMap().apply { put(category, "") }
                            videoUrls = nextVideos
                            coverUrls = nextCovers
                            onSave(buildUpdatedConfig(nextVideos, nextCovers))
                            uploadFeedback = "ویدیوی معرفی «${category.titleFa}» حذف شد."
                        }
                    } else {
                        null
                    },
                    testTagPrefix = "admin_org_video_${category.key}"
                )
            }
            if (uploadFeedback.isNotBlank()) {
                MokText(uploadFeedback, style = MaterialTheme.typography.labelSmall, color = TraditionalJade)
            }
            Button(
                onClick = {
                    onSave(buildUpdatedConfig())
                    uploadFeedback = "تنظیمات ویدیوهای معرفی تشکل‌ها ذخیره شد."
                },
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_org_intro_videos_save_btn")
            ) {
                MokText("ذخیره ویدیوهای معرفی تشکل‌ها", fontWeight = FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun BtmoVideoSlotEditor(
    title: String,
    videoUrlValue: String,
    onVideoUrlChange: (String) -> Unit,
    coverUrlValue: String,
    onCoverUrlChange: (String) -> Unit,
    onUploadVideoClick: () -> Unit,
    onUploadCoverClick: () -> Unit,
    onDeleteClick: (() -> Unit)? = null,
    testTagPrefix: String? = null
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WarmWhite,
        border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_slot") else Modifier)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MokText(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )
                if (onDeleteClick != null) {
                    TextButton(
                        onClick = onDeleteClick,
                        modifier = if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_delete_btn") else Modifier
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف ویدیو", tint = ErrorRed)
                        Spacer(Modifier.width(4.dp))
                        MokText("حذف ویدیو", color = ErrorRed, fontWeight = FontWeight.Normal)
                    }
                }
            }
            OutlinedTextField(
                value = videoUrlValue,
                onValueChange = onVideoUrlChange,
                label = { MokText("نشانی ویدئو ($title)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_url_input") else Modifier)
            )
            OutlinedTextField(
                value = coverUrlValue,
                onValueChange = onCoverUrlChange,
                label = { MokText("نشانی تصویر کاور ($title)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_cover_input") else Modifier)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onUploadVideoClick,
                    border = BorderStroke(1.dp, DeepGold),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .then(if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_upload_btn") else Modifier)
                ) {
                    Icon(Icons.Default.VideoFile, contentDescription = null, tint = DarkBrown)
                    Spacer(Modifier.width(4.dp))
                    MokText(if (videoUrlValue.isBlank()) "آپلود ویدئو" else "جایگزینی ویدئو", color = TextPrimary)
                }
                OutlinedButton(
                    onClick = onUploadCoverClick,
                    border = BorderStroke(1.dp, DeepGold),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .then(if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_cover_upload_btn") else Modifier)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = DarkBrown)
                    Spacer(Modifier.width(4.dp))
                    MokText("آپلود کاور", color = TextPrimary)
                }
            }
        }
    }
}

fun LazyListScope.adminHousesClubsAndUsersSection(
    houses: List<InstrumentHouse>,
    clubs: List<GenreClub>,
    managedUsers: List<AppUser>,
    onAddHouse: () -> Unit,
    onEditHouse: (InstrumentHouse) -> Unit,
    onAddClub: () -> Unit,
    onEditClub: (GenreClub) -> Unit,
    onSetUserRole: (userId: String, newRole: UserRole) -> Unit,
    onSetAngelsStatus: (userId: String, newStatus: AngelsStatus) -> Unit,
    onSetAngelsColorGroup: (userId: String, newStatus: AngelsStatus, colorGroup: AngelsColorGroup) -> Unit = { uid, st, _ ->
        onSetAngelsStatus(uid, st)
    },
    clubPublicPrograms: List<ClubPublicProgram> = emptyList(),
    onAddClubPublicProgram: () -> Unit = {},
    onEditClubPublicProgram: (ClubPublicProgram) -> Unit = {},
    onDeleteClubPublicProgram: (String) -> Unit = {},
    canManageUserPin: Boolean = false,
    onAdminResetUserPin: (userIdOrPhone: String, newPin: String, onResult: (Boolean, String?, String) -> Unit) -> Unit = { _, _, cb -> cb(false, null, "مجاز نیست.") },
    onAdminDisableUserPin: (userIdOrPhone: String, onResult: (Boolean, String) -> Unit) -> Unit = { _, cb -> cb(false, "مجاز نیست.") }
) {
    item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onAddHouse,
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
                modifier = Modifier.weight(1f).height(48.dp)
            ) { MokText("افزودن خانه ساز") }
            Button(
                onClick = onAddClub,
                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
                modifier = Modifier.weight(1f).height(48.dp)
            ) { MokText("افزودن کلوب موسیقی") }
        }
    }
    items(houses, key = { "house_${it.id}" }) { house ->
        val cmsConfig = com.example.ui.cms.LocalMokCmsConfig.current
        val cmsEditor = com.example.ui.cms.LocalMokCmsAdminEditor.current
        val houseVisId = "house_card_${house.id}"
        val isHouseHidden = cmsConfig.isHidden(houseVisId) || !house.active
        BetmoLuxuryGlassCard(
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.alpha(if (isHouseHidden) 0.50f else 1f)
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    MokText("${house.name} (${if (!isHouseHidden) "فعال" else "مخفی از کاربران"})", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    MokText("ساز: ${house.instrumentName}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                }
                IconButton(onClick = { onEditHouse(house) }) { Icon(Icons.Default.Edit, contentDescription = "ویرایش") }
                IconButton(
                    onClick = { cmsEditor.onToggleVisibility(houseVisId, house.name) },
                    modifier = Modifier.testTag("admin_house_eye_${house.id}")
                ) {
                    Icon(
                        imageVector = if (isHouseHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (isHouseHidden) "نمایان کردن خانه ساز" else "مخفی کردن خانه ساز",
                        tint = if (isHouseHidden) MaterialTheme.colorScheme.error else DarkBrown
                    )
                }
            }
        }
    }
    items(clubs, key = { "club_${it.id}" }) { club ->
        val cmsConfig = com.example.ui.cms.LocalMokCmsConfig.current
        val cmsEditor = com.example.ui.cms.LocalMokCmsAdminEditor.current
        val clubVisId = "club_card_${club.id}"
        val isClubHidden = cmsConfig.isHidden(clubVisId) || !club.active
        BetmoLuxuryGlassCard(
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.alpha(if (isClubHidden) 0.50f else 1f)
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    MokText("${club.name} (${if (!isClubHidden) "فعال" else "مخفی از کاربران"})", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    MokText("سبک: ${club.genreName}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                }
                IconButton(onClick = { onEditClub(club) }) { Icon(Icons.Default.Edit, contentDescription = "ویرایش") }
                IconButton(
                    onClick = { cmsEditor.onToggleVisibility(clubVisId, club.name) },
                    modifier = Modifier.testTag("admin_club_eye_${club.id}")
                ) {
                    Icon(
                        imageVector = if (isClubHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (isClubHidden) "نمایان کردن کلوب" else "مخفی کردن کلوب",
                        tint = if (isClubHidden) MaterialTheme.colorScheme.error else DarkBrown
                    )
                }
            }
        }
    }

    item {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = GoldAccent.copy(alpha = 0.4f))
        MokText(
            text = "برنامه‌های عمومی باشگاه‌ها (۱. کلوب‌ها)",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Normal
        )
        Spacer(Modifier.height(6.dp))
        Button(
            onClick = onAddClubPublicProgram,
            colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_add_club_program_btn")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = GoldLight)
            Spacer(Modifier.width(6.dp))
            MokText("افزودن برنامه عمومی باشگاه", fontWeight = FontWeight.Normal)
        }
    }
    if (clubPublicPrograms.isEmpty()) {
        item {
            MokText(
                text = "هنوز برنامه عمومی‌ای برای بخش باشگاه‌ها ثبت نشده است.",
                style = MaterialTheme.typography.bodySmall,
                color = DeepGold
            )
        }
    } else {
        items(clubPublicPrograms, key = { "club_pub_${it.id}" }) { prog ->
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        MokText(
                            text = "${prog.title} (${if (prog.active) "فعال" else "غیرفعال"})",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        val meta = listOf(prog.dateTimeText, prog.location).filter { it.isNotBlank() }.joinToString(" • ")
                        if (meta.isNotBlank()) {
                            MokText(meta, style = MaterialTheme.typography.labelSmall, color = DeepGold)
                        }
                    }
                    IconButton(onClick = { onEditClubPublicProgram(prog) }) {
                        Icon(Icons.Default.Edit, contentDescription = "ویرایش برنامه باشگاه")
                    }
                    IconButton(onClick = { onDeleteClubPublicProgram(prog.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف برنامه باشگاه", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    item {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = GoldAccent.copy(alpha = 0.4f))
        MokText("مدیریت کاربران، سفیران و تأییدیه انجلز (Angels)", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
    }
    if (managedUsers.isEmpty()) {
        item {
            MokText("فهرست کاربران ثبت‌شده پس از ورود یا ثبت درخواست در اینجا نمایش داده می‌شود.", style = MaterialTheme.typography.bodySmall)
        }
    } else {
        items(managedUsers, key = { "user_${it.id}" }) { u ->
            val currentColor = AngelsColorGroup.fromRaw(u.angelsColorGroup)
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp), borderStroke = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f))) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MokText("${u.name.ifBlank { u.userId }} (${u.phone})", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    MokText(
                        "نقش: ${u.role} • وضعیت انجلز: ${u.angelsStatus} • رنگ انجلز: ${currentColor.titleFa}",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepGold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = u.role.equals("AMBASSADOR", ignoreCase = true),
                            onClick = {
                                val next = if (u.role.equals("AMBASSADOR", true)) UserRole.USER else UserRole.AMBASSADOR
                                onSetUserRole(u.id, next)
                            },
                            label = { MokText(if (u.role.equals("AMBASSADOR", true)) "سفیر فعال" else "ارتقا به سفیر") }
                        )
                        FilterChip(
                            selected = u.angelsStatus == "APPROVED",
                            onClick = { onSetAngelsColorGroup(u.id, AngelsStatus.APPROVED, currentColor) },
                            label = { MokText("تأیید انجلز") },
                            modifier = Modifier.testTag("approve_angels_${u.id}")
                        )
                        FilterChip(
                            selected = u.angelsStatus == "REJECTED",
                            onClick = { onSetAngelsColorGroup(u.id, AngelsStatus.REJECTED, AngelsColorGroup.NONE) },
                            label = { MokText("رد انجلز") }
                        )
                    }
                    MokText("تعیین گروه رنگی انجلسها:", style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    AngelsColorGroup.entries.chunked(3).forEach { rowColors ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            rowColors.forEach { cg ->
                                FilterChip(
                                    selected = currentColor == cg,
                                    onClick = {
                                        val nextStatus = if (cg == AngelsColorGroup.NONE) u.parsedAngelsStatus else AngelsStatus.APPROVED
                                        onSetAngelsColorGroup(u.id, nextStatus, cg)
                                    },
                                    label = { MokText(cg.titleFa, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                    modifier = Modifier.weight(1f).testTag("angels_color_${u.id}_${cg.key}")
                                )
                            }
                            repeat(3 - rowColors.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    if (canManageUserPin) {
                        AdminUserPinControls(
                            user = u,
                            onAdminResetUserPin = onAdminResetUserPin,
                            onAdminDisableUserPin = onAdminDisableUserPin
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminUserPinControls(
    user: AppUser,
    onAdminResetUserPin: (userIdOrPhone: String, newPin: String, onResult: (Boolean, String?, String) -> Unit) -> Unit,
    onAdminDisableUserPin: (userIdOrPhone: String, onResult: (Boolean, String) -> Unit) -> Unit
) {
    var effectiveHasPin by remember(user.id, user.pinEnabled) { mutableStateOf(user.pinEnabled) }
    var showResetDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinDialogError by remember { mutableStateOf<String?>(null) }
    var pinDialogBusy by remember { mutableStateOf(false) }
    var assignedPinOnce by remember { mutableStateOf<String?>(null) }

    val pinLabel = when {
        user.isPinLocked -> "موقتاً قفل"
        effectiveHasPin -> "فعال"
        else -> "تنظیم‌نشده"
    }
    HorizontalDivider(color = GoldAccent.copy(alpha = 0.25f))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(Modifier.weight(1f)) {
            MokText(
                text = "پین شخصی: $pinLabel",
                style = MaterialTheme.typography.labelSmall,
                color = if (effectiveHasPin) TraditionalJade else DeepGold
            )
            if (user.pinUpdatedAt.isNotBlank()) {
                MokText(
                    text = "آخرین تغییر: ${user.pinUpdatedAt.take(19).replace('T', ' ')}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary.copy(alpha = 0.65f)
                )
            }
        }
        OutlinedButton(
            onClick = {
                pinInput = ""
                pinDialogError = null
                showResetDialog = true
            },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("admin_user_pin_reset_${user.id}")
        ) { MokText(if (effectiveHasPin) "بازنشانی پین" else "تخصیص پین") }
        if (effectiveHasPin) {
            OutlinedButton(
                onClick = {
                    onAdminDisableUserPin(user.id.ifBlank { user.phone }) { ok, _ ->
                        if (ok) effectiveHasPin = false
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("admin_user_pin_disable_${user.id}")
            ) { MokText("غیرفعال", color = MaterialTheme.colorScheme.error) }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { if (!pinDialogBusy) showResetDialog = false },
            title = { MokText("تخصیص / بازنشانی پین برای ${user.name.ifBlank { user.phone }}") },
            text = {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MokText(
                        text = "پین به‌صورت یک‌طرفه (هش bcrypt) ذخیره می‌شود و بعد از بستن این پنجره دیگر قابل مشاهده نخواهد بود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepGold
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            pinInput = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' || ch in '٠'..'٩' }.take(8)
                            pinDialogError = null
                        },
                        label = { MokText("پین جدید (۴ تا ۸ رقم)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_pin_dialog_input")
                    )
                    if (pinDialogError != null) {
                        MokText(pinDialogError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
                }
            },
            confirmButton = {
                Button(
                    enabled = !pinDialogBusy && pinInput.trim().length in 4..8,
                    onClick = {
                        pinDialogBusy = true
                        pinDialogError = null
                        onAdminResetUserPin(user.id.ifBlank { user.phone }, pinInput.trim()) { ok, onceVal, msg ->
                            pinDialogBusy = false
                            if (ok) {
                                effectiveHasPin = true
                                showResetDialog = false
                                if (!onceVal.isNullOrBlank()) assignedPinOnce = onceVal
                            } else {
                                pinDialogError = msg
                            }
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_pin_dialog_confirm")
                ) { MokText("ثبت پین") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetDialog = false },
                    enabled = !pinDialogBusy,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { MokText("انصراف") }
            }
        )
    }

    assignedPinOnce?.let { oncePin ->
        AlertDialog(
            onDismissRequest = { assignedPinOnce = null },
            title = { MokText("پین جدید تنظیم شد (نمایش یک‌باره)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MokText("پین تخصیص‌یافته برای ${user.name.ifBlank { user.phone }}:")
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CreamBg,
                        border = BorderStroke(1.dp, GoldAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MokText(
                            text = oncePin,
                            style = MaterialTheme.typography.headlineSmall,
                            color = DarkBrown,
                            modifier = Modifier.padding(12.dp).testTag("admin_pin_once_value")
                        )
                    }
                    MokText(
                        text = "این مقدار فقط هم‌اکنون نمایش داده می‌شود و در سرور به‌صورت هش یک‌طرفه ذخیره شده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepGold
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { assignedPinOnce = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { MokText("متوجه شدم") }
            }
        )
    }
}

fun LazyListScope.adminModerationAndProductionsSection(
    chatReports: List<ChatReport>,
    groupProductions: List<GroupProductionRequest>,
    onUpdateReportStatus: (reportId: String, status: String) -> Unit,
    onUpdateProductionStatus: (prodId: String, status: String, adminNote: String) -> Unit
) {
    item {
        MokText("گزارش‌های تخلف قوانین ۷گانه گفتگو", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
    }
    if (chatReports.isEmpty()) {
        item { MokText("گزارش تخلفی ثبت نشده است.", style = MaterialTheme.typography.bodySmall) }
    } else {
        items(chatReports, key = { "rep_${it.id}" }) { rep ->
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MokText("گزارش علیه ${rep.reportedUserName} (${rep.status})", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    MokText("گزارش‌دهنده: ${rep.reporterName} • دلیل: ${rep.reason}", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("NEW", "REVIEWED", "RESOLVED", "DISMISSED").forEach { st ->
                            FilterChip(selected = rep.status == st, onClick = { onUpdateReportStatus(rep.id, st) }, label = { MokText(st, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                }
            }
        }
    }

    item {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = GoldAccent.copy(alpha = 0.4f))
        MokText("درخواست‌های تولید آثار گروهی تحت نظارت تشکل‌ها", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
    }
    if (groupProductions.isEmpty()) {
        item { MokText("هنوز پروژه گروهی‌ای ثبت نشده است.", style = MaterialTheme.typography.bodySmall) }
    } else {
        items(groupProductions, key = { "gp_${it.id}" }) { prod ->
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MokText("${prod.title} (${prod.status})", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    MokText("اعضا: ${prod.membersSummary.ifBlank { prod.userId }} • تشکل ناظر: ${prod.organizationTitle}", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                    MokText("اعضا: ${prod.membersSummary} • سبک: ${prod.genre}", style = MaterialTheme.typography.bodySmall)
                    MokText(prod.projectDetails, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("PENDING", "APPROVED", "REJECTED", "COMPLETED").forEach { st ->
                            FilterChip(
                                selected = prod.status == st,
                                onClick = { onUpdateProductionStatus(prod.id, st, "به‌روزرسانی توسط مدیریت") },
                                label = { MokText(st, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrganizationEditDialog(initial: OrganizationItem?, onDismiss: () -> Unit, onSave: (OrganizationItem) -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var shortTitle by remember { mutableStateOf(initial?.shortTitle ?: "") }
    var categoryType by remember { mutableStateOf(initial?.categoryType ?: "انجمن") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var services by remember { mutableStateOf(initial?.services ?: "") }
    var activities by remember { mutableStateOf(initial?.activities ?: "") }
    var contactInfo by remember { mutableStateOf(initial?.contactInfo ?: "") }
    var sectorKey by remember { mutableStateOf(initial?.resolvedSectorKey() ?: "MUSICIANS") }
    var sortOrderText by remember { mutableStateOf((initial?.sortOrder ?: 10L).toString()) }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    val sectors = listOf(
        "STUDENT_SCHOOL" to "تشکل دانش‌آموزی",
        "UNIVERSITY" to "تشکل‌های دانشجویی",
        "CIVIC" to "تشکل شهروندی",
        "MUSICIANS" to "نوازندگان و موزیسین‌های خارج از مجموعه"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { MokText(if (initial == null) "افزودن تشکل موسیقی" else "ویرایش تشکل", color = NavyBlue) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { MokText("نام تشکل") }, modifier = Modifier.fillMaxWidth().testTag("org_edit_name_input"))
                OutlinedTextField(value = shortTitle, onValueChange = { shortTitle = it }, label = { MokText("عنوان کوتاه") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = categoryType, onValueChange = { categoryType = it }, label = { MokText("نوع (انجمن / آموزشگاه / دانشگاه)") }, modifier = Modifier.fillMaxWidth())
                MokText("بخش ۴گانه تشکل:", style = MaterialTheme.typography.labelMedium, color = NavyBlue, fontWeight = FontWeight.Normal)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    sectors.take(2).forEach { (key, label) ->
                        FilterChip(selected = sectorKey == key, onClick = { sectorKey = key }, label = { MokText(label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    sectors.drop(2).forEach { (key, label) ->
                        FilterChip(selected = sectorKey == key, onClick = { sectorKey = key }, label = { MokText(label) })
                    }
                }
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { MokText("توضیحات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = services, onValueChange = { services = it }, label = { MokText("خدمات") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = activities, onValueChange = { activities = it }, label = { MokText("فعالیت‌ها") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contactInfo, onValueChange = { contactInfo = it }, label = { MokText("اطلاعات تماس") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sortOrderText, onValueChange = { sortOrderText = it }, label = { MokText("ترتیب") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = active, onCheckedChange = { active = it }); MokText("فعال در لیست انتخاب") }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank()) {
                    onSave(
                        OrganizationItem(
                            id = initial?.id ?: "",
                            name = name,
                            shortTitle = shortTitle.ifBlank { name },
                            categoryType = categoryType,
                            description = description,
                            services = services,
                            activities = activities,
                            contactInfo = contactInfo,
                            sectorKey = sectorKey,
                            sortOrder = sortOrderText.toLongOrNull() ?: 10L,
                            active = active
                        )
                    )
                    onDismiss()
                }
            }) { MokText("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { MokText("انصراف") } }
    )
}

@Composable
fun FloorEditDialog(initial: ElevatorFloor?, onDismiss: () -> Unit, onSave: (ElevatorFloor) -> Unit) {
    var floorNum by remember { mutableStateOf((initial?.floorNumber ?: 11L).toString()) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var sectionName by remember { mutableStateOf(initial?.sectionName ?: "") }
    var intro by remember { mutableStateOf(initial?.intro ?: "") }
    var services by remember { mutableStateOf(initial?.services ?: "") }
    var audience by remember { mutableStateOf(initial?.audience ?: "") }
    var routeKey by remember { mutableStateOf(initial?.routeKey ?: "HOME") }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { MokText("ویرایش طبقه آسانسور", color = NavyBlue) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = floorNum, onValueChange = { floorNum = it }, label = { MokText("شماره طبقه") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { MokText("عنوان طبقه") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sectionName, onValueChange = { sectionName = it }, label = { MokText("نام بخش") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = intro, onValueChange = { intro = it }, label = { MokText("معرفی کوتاه") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = services, onValueChange = { services = it }, label = { MokText("خدمات") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = audience, onValueChange = { audience = it }, label = { MokText("مخاطب هدف") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = routeKey, onValueChange = { routeKey = it }, label = { MokText("کلید مسیر (مثلاً PERFORMANCES یا BARG_RIZAN)") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = active, onCheckedChange = { active = it }); MokText("فعال") }
            }
        },
        confirmButton = {
            Button(onClick = {
                val f = floorNum.toLongOrNull() ?: 1L
                if (title.isNotBlank()) {
                    onSave(ElevatorFloor(initial?.id ?: "", f, title, sectionName, intro, services, audience, routeKey, f, active))
                    onDismiss()
                }
            }) { MokText("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { MokText("انصراف") } }
    )
}

@Composable
fun PositionEditDialog(initial: PositionConfig, onDismiss: () -> Unit, onSave: (PositionConfig) -> Unit) {
    var title by remember { mutableStateOf(initial.title) }
    var subtitle by remember { mutableStateOf(initial.subtitle) }
    var intro by remember { mutableStateOf(initial.intro) }
    var conditions by remember { mutableStateOf(initial.conditions) }
    var services by remember { mutableStateOf(initial.services) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { MokText("ویرایش جایگاه ${initial.positionKey}", color = NavyBlue) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { MokText("عنوان") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { MokText("زیرعنوان") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = intro, onValueChange = { intro = it }, label = { MokText("معرفی") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = conditions, onValueChange = { conditions = it }, label = { MokText("شرایط") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = services, onValueChange = { services = it }, label = { MokText("خدمات") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(initial.copy(title = title, subtitle = subtitle, intro = intro, conditions = conditions, services = services))
                onDismiss()
            }) { MokText("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { MokText("انصراف") } }
    )
}

@Composable
fun SocialLinkEditDialog(initial: SocialLinkItem?, onDismiss: () -> Unit, onSave: (SocialLinkItem) -> Unit) {
    var platform by remember { mutableStateOf(initial?.platform ?: "اینستاگرام") }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var url by remember { mutableStateOf(initial?.url ?: "") }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { MokText("افزودن / ویرایش لینک شبکه اجتماعی", color = NavyBlue) },
        text = {
            androidx.compose.foundation.layout.Column(
                modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = platform, onValueChange = { platform = it }, label = { MokText("پلتفرم (اینستاگرام، تلگرام، آپارات...)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { MokText("عنوان نمایشی") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { MokText("نشانی URL (https://...)") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = active, onCheckedChange = { active = it }); MokText("فعال") }
            }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank() && url.isNotBlank()) {
                    onSave(SocialLinkItem(id = initial?.id ?: "", platform = platform, title = title, url = url, iconKey = initial?.iconKey ?: "link", sortOrder = initial?.sortOrder ?: 1L, active = active))
                    onDismiss()
                }
            }) { MokText("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { MokText("انصراف") } }
    )
}

@Composable
fun HouseOrClubEditDialog(
    initialHouse: InstrumentHouse?,
    initialClub: GenreClub?,
    isHouse: Boolean,
    onDismiss: () -> Unit,
    onSaveHouse: (InstrumentHouse) -> Unit,
    onSaveClub: (GenreClub) -> Unit
) {
    var title by remember { mutableStateOf(if (isHouse) initialHouse?.name.orEmpty() else initialClub?.name.orEmpty()) }
    var tag by remember { mutableStateOf(if (isHouse) initialHouse?.instrumentName.orEmpty() else initialClub?.genreName.orEmpty()) }
    var desc by remember { mutableStateOf(if (isHouse) initialHouse?.description.orEmpty() else initialClub?.description.orEmpty()) }
    var notes by remember { mutableStateOf(if (isHouse) initialHouse?.internalSpaceNote.orEmpty() else initialClub?.internalSpaceNote.orEmpty()) }
    var imageUrl by remember { mutableStateOf(if (isHouse) initialHouse?.imageUrl.orEmpty() else initialClub?.imageUrl.orEmpty()) }
    var active by remember { mutableStateOf(if (isHouse) (initialHouse?.active ?: true) else (initialClub?.active ?: true)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { MokText(if (isHouse) "خانه تخصصی ساز" else "کلوب و باشگاه موسیقی", color = NavyBlue) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { MokText("عنوان") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tag, onValueChange = { tag = it }, label = { MokText(if (isHouse) "نام ساز" else "سبک موسیقی") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { MokText("معرفی") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { MokText("توضیحات فضای داخلی") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { MokText("نشانی تصویر شاخص اختصاصی (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = active, onCheckedChange = { active = it }); MokText("فعال و قابل نمایش") }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    if (isHouse) {
                        onSaveHouse((initialHouse ?: InstrumentHouse()).copy(name = title.trim(), instrumentName = tag.trim(), description = desc.trim(), internalSpaceNote = notes.trim(), imageUrl = imageUrl.trim(), active = active))
                    } else {
                        onSaveClub((initialClub ?: GenreClub()).copy(name = title.trim(), genreName = tag.trim(), description = desc.trim(), internalSpaceNote = notes.trim(), imageUrl = imageUrl.trim(), active = active))
                    }
                    onDismiss()
                }
            }) { MokText("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { MokText("انصراف") } }
    )
}

@Composable
fun ClubPublicProgramEditDialog(
    initial: ClubPublicProgram?,
    onDismiss: () -> Unit,
    onSave: (ClubPublicProgram) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var dateTimeText by remember { mutableStateOf(initial?.dateTimeText.orEmpty()) }
    var location by remember { mutableStateOf(initial?.location.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var details by remember { mutableStateOf(initial?.details.orEmpty()) }
    var sortOrderText by remember { mutableStateOf((initial?.sortOrder ?: 1L).toString()) }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            MokText(
                text = if (initial == null) "افزودن برنامه عمومی باشگاه" else "ویرایش برنامه باشگاه",
                color = NavyBlue
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { MokText("عنوان برنامه") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("club_program_title_input")
                )
                OutlinedTextField(
                    value = dateTimeText,
                    onValueChange = { dateTimeText = it },
                    label = { MokText("زمان برگزاری") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { MokText("مکان برگزاری") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { MokText("معرفی کوتاه") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { MokText("جزئیات و شرایط حضور") },
                    minLines = 2,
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
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    MokText("فعال در تب باشگاه‌ها")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            ClubPublicProgram(
                                id = initial?.id.orEmpty(),
                                title = title.trim(),
                                dateTimeText = dateTimeText.trim(),
                                location = location.trim(),
                                description = description.trim(),
                                details = details.trim(),
                                active = active,
                                sortOrder = sortOrderText.toLongOrNull() ?: 1L
                            )
                        )
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("club_program_save_btn")
            ) { MokText("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { MokText("انصراف") } }
    )
}

