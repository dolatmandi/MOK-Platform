package com.example.ui.components

import com.example.ui.cms.MokText

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.NotableMember
import com.example.data.model.NotableMemberSector
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * بخش داخلی «اطلس و انجلس» در تشکل‌ها:
 * شامل دو تب اطلس (Atlas) و انجلس (Angels)، نمایش زنده روزنامه افتخار کارت‌عکسی
 * و ابزار مدیریت کارت‌ها (افزودن، ویرایش، حذف و بارگذاری عکس) صرفاً برای مدیران احرازشده MOK.
 */
@Composable
fun OrganizationAtlasAngelsSection(
    organizationName: String,
    notableMembers: List<NotableMember>,
    currentUserName: String = "",
    onUploadPhoto: (
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit,
        onFallbackLocal: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onRegisterMember: (
        firstName: String,
        lastName: String,
        instrument: String,
        description: String,
        organizationName: String,
        trackType: String,
        photoUrl: String,
        onSuccess: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    modifier: Modifier = Modifier,
    canManageCards: Boolean = false,
    onSaveMember: ((NotableMember) -> Unit)? = null,
    onDeleteMember: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTrack by remember { mutableStateOf("ATLAS") } // "ATLAS" or "ANGELS"
    var showForm by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<NotableMember?>(null) }
    var deletingMemberTarget by remember { mutableStateOf<NotableMember?>(null) }

    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var instrument by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var photoUrl by remember { mutableStateOf("") }
    var uploadStatus by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(canManageCards) {
        if (!canManageCards) {
            showForm = false
            editingMember = null
            deletingMemberTarget = null
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && canManageCards) {
            scope.launch {
                val readResult = withContext(Dispatchers.IO) {
                    runCatching {
                        val cr = context.contentResolver
                        val mime = cr.getType(uri) ?: "image/jpeg"
                        var name = "member_photo.jpg"
                        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                            if (c.moveToFirst()) {
                                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                if (idx >= 0) name = c.getString(idx) ?: name
                            }
                        }
                        val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                        Triple(name, bytes, mime)
                    }
                }
                readResult.fold(
                    onSuccess = { (name, bytes, mime) ->
                        if (bytes.isEmpty()) {
                            formError = "خواندن فایل تصویر انتخاب‌شده ناموفق بود."
                        } else {
                            uploadStatus = "در حال بارگذاری تصویر..."
                            formError = null
                            onUploadPhoto(
                                name,
                                bytes,
                                mime,
                                { uploadedUrl ->
                                    photoUrl = uploadedUrl
                                    uploadStatus = "تصویر با موفقیت بارگذاری و آماده ذخیره در کارت شد."
                                },
                                {
                                    uploadStatus = ""
                                    formError = "بارگذاری تصویر روی سرور انجام نشد."
                                }
                            )
                        }
                    },
                    onFailure = {
                        formError = "امکان خواندن تصویر انتخاب‌شده وجود ندارد."
                    }
                )
            }
        }
    }

    val targetSector = if (selectedTrack == "ANGELS") NotableMemberSector.GOLDEN_ANGELS else NotableMemberSector.ATLAS
    val filteredMembers = remember(notableMembers, selectedTrack, organizationName) {
        val sectorMatches = notableMembers.filter {
            NotableMemberSector.fromKey(it.sector) == targetSector
        }
        val orgMatches = sectorMatches.filter { m ->
            m.organizationOrGroup.isBlank() ||
                m.organizationOrGroup.contains(organizationName, ignoreCase = true) ||
                organizationName.contains(m.organizationOrGroup, ignoreCase = true)
        }
        if (orgMatches.isNotEmpty()) orgMatches else sectorMatches
    }

    val beginCreateCard = {
        editingMember = null
        firstName = ""
        lastName = ""
        instrument = ""
        description = ""
        photoUrl = ""
        uploadStatus = ""
        formError = null
        showForm = true
    }

    val beginEditCard: (NotableMember) -> Unit = { member ->
        val parts = member.fullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        editingMember = member
        firstName = parts.firstOrNull().orEmpty()
        lastName = parts.drop(1).joinToString(" ")
        instrument = member.instrumentOrSpecialty
        description = member.story.ifBlank { member.achievementQuote }
        photoUrl = member.photoUrl
        uploadStatus = ""
        formError = null
        showForm = true
    }

    BetmoLuxuryGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("org_atlas_angels_section"),
        cardId = "org_atlas_angels_card",
        sectionId = com.example.ui.theme.MokThemeSections.ORGANIZATIONS,
        shape = RoundedCornerShape(20.dp),
        borderStroke = BorderStroke(1.4.dp, GoldAccent)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Newspaper, contentDescription = null, tint = StageBurgundy)
                Column(modifier = Modifier.weight(1f)) {
                    MokText(
                        text = "اطلس و انجلس — روزنامه افتخار $organizationName",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "معرفی تصویری اعضای اطلس و انجلس این تشکل همراه با ثبت‌نام مستقیم",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedTrack == "ATLAS",
                    onClick = { selectedTrack = "ATLAS" },
                    label = { MokText("اطلس (Atlas)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ClassicalNavy,
                        selectedLabelColor = GoldLight
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("org_gazette_tab_atlas")
                )
                FilterChip(
                    selected = selectedTrack == "ANGELS",
                    onClick = { selectedTrack = "ANGELS" },
                    label = { MokText("Angels") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StageBurgundy,
                        selectedLabelColor = GoldLight
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("org_gazette_tab_angels")
                )
            }

            // Honor Gazette Photo-Card Grid (Photo on Top, Full Name Underneath)
            if (filteredMembers.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ParchmentCream,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("org_gazette_empty_notice")
                ) {
                    val atlasEmptyDefault = "هنوز عضوی در بخش اتلس این تشکل ثبت نشده است. اولین عضو ثبت‌شده بلافاصله در قالب کارت عکسی روزنامه در این بخش نمایش داده می‌شود."
                    val angelsEmptyDefault = "هنوز عضوی در بخش انجلز این تشکل ثبت نشده است. اولین عضو ثبت‌شده بلافاصله در قالب کارت عکسی روزنامه در این بخش نمایش داده می‌شود."
                    MokText(
                        text = if (selectedTrack == "ATLAS") {
                            com.example.ui.cms.mokCmsText("orgs.atlas.empty_state", atlasEmptyDefault)
                        } else {
                            com.example.ui.cms.mokCmsText("orgs.angels.empty_state", angelsEmptyDefault)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("org_gazette_grid"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    filteredMembers.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { member ->
                                OrgGazettePhotoCard(
                                    member = member,
                                    badgeLabel = if (selectedTrack == "ATLAS") "اتلس" else "انجلز",
                                    accentColor = if (selectedTrack == "ATLAS") ClassicalNavy else StageBurgundy,
                                    canManageCards = canManageCards,
                                    onEdit = { beginEditCard(member) },
                                    onDelete = { deletingMemberTarget = member },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            if (canManageCards) {
                HorizontalDivider(color = GoldAccent.copy(alpha = 0.45f))

                OutlinedButton(
                    onClick = {
                        if (showForm) {
                            showForm = false
                            editingMember = null
                        } else {
                            beginCreateCard()
                        }
                    },
                    border = BorderStroke(1.2.dp, DeepGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("org_gazette_toggle_form_btn")
                ) {
                    Icon(
                        imageVector = if (showForm) Icons.Default.Close else Icons.Default.AddCircleOutline,
                        contentDescription = null,
                        tint = DarkBrown
                    )
                    Spacer(Modifier.width(6.dp))
                    val atlasAddBtnLabel = com.example.ui.cms.mokCmsText("orgs.atlas.btn_add", "افزودن کارت در اتلس")
                    val angelsAddBtnLabel = com.example.ui.cms.mokCmsText("orgs.angels.btn_add", "افزودن کارت در انجلز")
                    MokText(
                        text = if (showForm) {
                            "بستن فرم کارت"
                        } else if (selectedTrack == "ATLAS") {
                            atlasAddBtnLabel
                        } else {
                            angelsAddBtnLabel
                        },
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                }

                if (showForm) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = WarmWhite,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("org_gazette_form")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val trackTitleFa = if (selectedTrack == "ATLAS") "اتلس" else "انجلز"
                            MokText(
                                text = if (editingMember != null) {
                                    "ویرایش کارت در $trackTitleFa ($organizationName)"
                                } else {
                                    "افزودن کارت در $trackTitleFa ($organizationName)"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = firstName,
                                    onValueChange = { firstName = it; formError = null },
                                    label = { MokText("نام") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("org_gazette_first_name")
                                )
                                OutlinedTextField(
                                    value = lastName,
                                    onValueChange = { lastName = it; formError = null },
                                    label = { MokText("نام خانوادگی") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("org_gazette_last_name")
                                )
                            }
                            OutlinedTextField(
                                value = instrument,
                                onValueChange = { instrument = it; formError = null },
                                label = { MokText("ساز یا تخصص (مثلاً ویولن، تار، آواز)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("org_gazette_instrument")
                            )
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { MokText("توضیحات و سوابق کوتاه") },
                                minLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("org_gazette_notes")
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    border = BorderStroke(1.dp, TraditionalJade),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("org_gazette_pick_photo_btn")
                                ) {
                                    Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = TraditionalJade)
                                    Spacer(Modifier.width(6.dp))
                                    MokText(
                                        text = if (photoUrl.isBlank()) "انتخاب عکس کارت" else "تغییر عکس",
                                        color = TraditionalJade,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                                if (photoUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = photoUrl,
                                        contentDescription = "پیش‌نمایش عکس عضو",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                            }
                            if (uploadStatus.isNotBlank()) {
                                MokText(
                                    text = uploadStatus,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TraditionalJade
                                )
                            }
                            if (formError != null) {
                                MokText(
                                    text = formError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Button(
                                onClick = {
                                    val f = firstName.trim()
                                    val l = lastName.trim()
                                    val inst = instrument.trim()
                                    when {
                                        f.isEmpty() || l.isEmpty() -> formError = "نام و نام خانوادگی را وارد کنید."
                                        inst.isEmpty() -> formError = "نام ساز یا تخصص را وارد کنید."
                                        else -> {
                                            val currentEditing = editingMember
                                            val isAngels = selectedTrack == "ANGELS"
                                            val categoryLabel = if (isAngels) "انجلز (Angels)" else "اتلس (Atlas)"
                                            val resetForm = {
                                                editingMember = null
                                                firstName = ""
                                                lastName = ""
                                                instrument = ""
                                                description = ""
                                                photoUrl = ""
                                                uploadStatus = ""
                                                formError = null
                                                showForm = false
                                            }
                                            if (onSaveMember != null) {
                                                val memberToSave = NotableMember(
                                                    id = currentEditing?.id.orEmpty(),
                                                    fullName = "$f $l".trim(),
                                                    titleOrRole = currentEditing?.titleOrRole?.takeIf { it.isNotBlank() }
                                                        ?: "$categoryLabel — $organizationName",
                                                    sector = if (isAngels) {
                                                        NotableMemberSector.GOLDEN_ANGELS.key
                                                    } else {
                                                        NotableMemberSector.ATLAS.key
                                                    },
                                                    organizationOrGroup = currentEditing?.organizationOrGroup?.takeIf { it.isNotBlank() }
                                                        ?: organizationName,
                                                    instrumentOrSpecialty = inst,
                                                    achievementQuote = description.trim(),
                                                    story = description.trim(),
                                                    photoUrl = photoUrl.trim(),
                                                    editionTitle = currentEditing?.editionTitle?.takeIf { it.isNotBlank() }
                                                        ?: "روزنامه افتخار $organizationName",
                                                    featured = currentEditing?.featured ?: false,
                                                    published = currentEditing?.published ?: true,
                                                    sortOrder = currentEditing?.sortOrder ?: (notableMembers.size + 1L),
                                                    createdAtText = currentEditing?.createdAtText?.takeIf { it.isNotBlank() }
                                                        ?: "منتشرشده در $categoryLabel"
                                                )
                                                onSaveMember(memberToSave)
                                                resetForm()
                                            } else {
                                                onRegisterMember(
                                                    f,
                                                    l,
                                                    inst,
                                                    description.trim(),
                                                    organizationName,
                                                    selectedTrack,
                                                    photoUrl,
                                                    resetForm
                                                )
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DarkBrown,
                                    contentColor = GoldLight
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("org_gazette_submit_btn")
                            ) {
                                MokText(
                                    text = if (editingMember != null) {
                                        "ذخیره تغییرات کارت"
                                    } else {
                                        "ذخیره کارت در $trackTitleFa"
                                    },
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val deleteTarget = deletingMemberTarget
    if (canManageCards && deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { deletingMemberTarget = null },
            containerColor = WarmWhite,
            modifier = Modifier.testTag("org_gazette_delete_dialog"),
            title = {
                MokText(
                    text = "حذف کارت عضو",
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            },
            text = {
                MokText(
                    text = "آیا از حذف کارت «${deleteTarget.fullName}» مطمئن هستید؟",
                    color = TextPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMember?.invoke(deleteTarget.id)
                        if (editingMember?.id == deleteTarget.id) {
                            editingMember = null
                            showForm = false
                        }
                        deletingMemberTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = WarmWhite
                    ),
                    modifier = Modifier.testTag("org_gazette_confirm_delete_btn")
                ) {
                    MokText("حذف کارت")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deletingMemberTarget = null },
                    modifier = Modifier.testTag("org_gazette_cancel_delete_btn")
                ) {
                    MokText("انصراف", color = TextPrimary)
                }
            }
        )
    }
}

@Composable
private fun OrgGazettePhotoCard(
    member: NotableMember,
    badgeLabel: String,
    accentColor: Color,
    canManageCards: Boolean = false,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.testTag("org_gazette_member_card_${member.id}"),
        shape = RoundedCornerShape(16.dp),
        color = WarmWhite,
        border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.75f)),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                shape = RoundedCornerShape(12.dp),
                color = LuxuryBlack,
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                if (member.photoUrl.isNotBlank()) {
                    AsyncImage(
                        model = member.photoUrl,
                        contentDescription = "تصویر ${member.fullName}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(accentColor.copy(alpha = 0.85f), LuxuryBlack)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = GoldLight.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, GoldLight)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "تصویر ${member.fullName}",
                                tint = GoldLight,
                                modifier = Modifier
                                    .padding(12.dp)
                                    .size(28.dp)
                            )
                        }
                    }
                }
            }
            MokText(
                text = member.fullName,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (member.instrumentOrSpecialty.isNotBlank()) {
                MokText(
                    text = member.instrumentOrSpecialty,
                    style = MaterialTheme.typography.labelMedium,
                    color = DeepGold,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BetmoAccentBadge(text = badgeLabel, accentColor = accentColor)
            if (member.story.isNotBlank()) {
                MokText(
                    text = member.story,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (canManageCards) {
                HorizontalDivider(color = GoldAccent.copy(alpha = 0.3f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("org_gazette_edit_card_${member.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "ویرایش کارت ${member.fullName}",
                            tint = DarkBrown,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("org_gazette_delete_card_${member.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "حذف کارت ${member.fullName}",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
