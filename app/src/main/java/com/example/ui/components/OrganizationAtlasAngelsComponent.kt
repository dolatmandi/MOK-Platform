package com.example.ui.components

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
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * بخش داخلی «اطلس و انجلس» در تشکل‌ها:
 * شامل دو تب اطلس (Atlas) و انجلس (Angels)، نمایش زنده روزنامه افتخار کارت‌عکسی
 * (عکس در بالا، نام و نام خانوادگی در زیر، ساز و دسته‌بندی) و فرم ثبت‌نام مستقیم.
 */
@Composable
fun OrganizationAtlasAngelsSection(
    organizationName: String,
    notableMembers: List<NotableMember>,
    currentUserName: String,
    onUploadPhoto: (
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit,
        onFallbackLocal: () -> Unit
    ) -> Unit,
    onRegisterMember: (
        firstName: String,
        lastName: String,
        instrument: String,
        description: String,
        organizationName: String,
        trackType: String,
        photoUrl: String,
        onSuccess: () -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTrack by remember { mutableStateOf("ATLAS") } // "ATLAS" or "ANGELS"
    var showForm by remember { mutableStateOf(false) }

    val nameParts = remember(currentUserName) {
        val parts = currentUserName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        (parts.firstOrNull() ?: "") to parts.drop(1).joinToString(" ")
    }
    var firstName by remember(currentUserName) { mutableStateOf(nameParts.first) }
    var lastName by remember(currentUserName) { mutableStateOf(nameParts.second) }
    var instrument by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var photoUrl by remember { mutableStateOf("") }
    var uploadStatus by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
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
                            photoUrl = uri.toString()
                            uploadStatus = "تصویر برای پیش‌نمایش کارت انتخاب شد."
                        } else {
                            uploadStatus = "در حال بارگذاری تصویر..."
                            onUploadPhoto(
                                name,
                                bytes,
                                mime,
                                { uploadedUrl ->
                                    photoUrl = uploadedUrl
                                    uploadStatus = "تصویر با موفقیت بارگذاری و آماده ثبت در روزنامه شد."
                                },
                                {
                                    photoUrl = uri.toString()
                                    uploadStatus = "تصویر انتخاب‌شده برای کارت عضویت آماده شد."
                                }
                            )
                        }
                    },
                    onFailure = {
                        photoUrl = uri.toString()
                        uploadStatus = "تصویر انتخاب شد."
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

    BetmoLuxuryGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("org_atlas_angels_section"),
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
                    Text(
                        text = "اطلس و انجلس — روزنامه افتخار $organizationName",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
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
                    label = { Text("اطلس (Atlas)") },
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
                    label = { Text("انجلس (Angels)") },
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
                    Text(
                        text = "هنوز عضوی در بخش ${if (selectedTrack == "ATLAS") "اطلس" else "انجلس"} این تشکل ثبت نشده است. اولین عضو ثبت‌شده بلافاصله در قالب کارت عکسی روزنامه در این بخش نمایش داده می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown,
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
                                    badgeLabel = if (selectedTrack == "ATLAS") "اطلس" else "انجلس",
                                    accentColor = if (selectedTrack == "ATLAS") ClassicalNavy else StageBurgundy,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            HorizontalDivider(color = GoldAccent.copy(alpha = 0.45f))

            OutlinedButton(
                onClick = { showForm = !showForm },
                border = BorderStroke(1.2.dp, DeepGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("org_gazette_toggle_form_btn")
            ) {
                Icon(Icons.Default.HowToReg, contentDescription = null, tint = DarkBrown)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (showForm) "بستن فرم ثبت‌نام" else "ثبت‌نام و افزودن کارت در ${if (selectedTrack == "ATLAS") "اطلس" else "انجلس"}",
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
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
                        Text(
                            text = "فرم عضویت ${if (selectedTrack == "ATLAS") "اطلس" else "انجلس"} ($organizationName)",
                            style = MaterialTheme.typography.titleSmall,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = firstName,
                                onValueChange = { firstName = it; formError = null },
                                label = { Text("نام") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("org_gazette_first_name")
                            )
                            OutlinedTextField(
                                value = lastName,
                                onValueChange = { lastName = it; formError = null },
                                label = { Text("نام خانوادگی") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("org_gazette_last_name")
                            )
                        }
                        OutlinedTextField(
                            value = instrument,
                            onValueChange = { instrument = it; formError = null },
                            label = { Text("ساز یا تخصص (مثلاً ویولن، تار، آواز)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("org_gazette_instrument")
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("توضیحات و سوابق کوتاه") },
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
                                Text(
                                    text = if (photoUrl.isBlank()) "انتخاب عکس کارت" else "تغییر عکس",
                                    color = TraditionalJade,
                                    fontWeight = FontWeight.SemiBold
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
                            Text(
                                text = uploadStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = TraditionalJade
                            )
                        }
                        if (formError != null) {
                            Text(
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
                                        onRegisterMember(
                                            f,
                                            l,
                                            inst,
                                            description.trim(),
                                            organizationName,
                                            selectedTrack,
                                            photoUrl
                                        ) {
                                            instrument = ""
                                            description = ""
                                            photoUrl = ""
                                            uploadStatus = ""
                                            showForm = false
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
                            Text("ثبت در روزنامه افتخار تشکل", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrgGazettePhotoCard(
    member: NotableMember,
    badgeLabel: String,
    accentColor: Color,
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
            Text(
                text = member.fullName,
                style = MaterialTheme.typography.titleSmall,
                color = DarkBrown,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (member.instrumentOrSpecialty.isNotBlank()) {
                Text(
                    text = member.instrumentOrSpecialty,
                    style = MaterialTheme.typography.labelMedium,
                    color = DeepGold,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BetmoAccentBadge(text = badgeLabel, accentColor = accentColor)
            if (member.story.isNotBlank()) {
                Text(
                    text = member.story,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
