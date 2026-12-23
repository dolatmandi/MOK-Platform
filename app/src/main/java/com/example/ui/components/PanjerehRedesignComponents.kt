package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Window
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.BargRizanVideoSort
import com.example.data.model.BargRizanVideoSorter
import com.example.data.model.MediaItem
import com.example.data.model.PortalAuthSession
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.IdentityValidators
import com.example.util.UrlUtils

val PANJEREH_VIDEO_CATEGORIES = listOf(
    "ALL" to "همه",
    "اجرای زنده" to "اجرای زنده",
    "مستند و روایت" to "مستند و روایت",
    "ساخت و اجرا" to "ساخت و اجرا",
    "برگزیده پنجره" to "برگزیده پنجره"
)

data class PanjerehPerformerSubmission(
    val firstName: String,
    val lastName: String,
    val phone: String,
    val city: String,
    val experience: String
) {
    val fullName: String get() = "$firstName $lastName".trim()
}

/**
 * Clean Performer Application Form for Panjereh Event.
 * Collects First Name, Last Name, Phone Number, City, and Experience/Description/Message.
 * Contains no extra login/registration/complete-profile gates.
 */
@Composable
fun PanjerehPerformerApplicationDialog(
    session: PortalAuthSession,
    selectedDateLabel: String,
    verifiedBtmoProfile: com.example.data.model.BtmoVerifiedProfileSummary? = null,
    onDismiss: () -> Unit,
    onSubmit: (PanjerehPerformerSubmission) -> Unit
) {
    val hasVerified = verifiedBtmoProfile != null &&
        (verifiedBtmoProfile.fullName.isNotBlank() || verifiedBtmoProfile.phone.isNotBlank())
    var firstName by remember(session.userId, verifiedBtmoProfile) {
        mutableStateOf(
            verifiedBtmoProfile?.firstName?.takeIf { it.isNotBlank() }
                ?: verifiedBtmoProfile?.fullName?.trim()?.substringBefore(" ")?.takeIf { it.isNotBlank() }
                ?: session.firstName.ifBlank {
                    session.displayName.trim().substringBefore(" ").trim()
                }
        )
    }
    var lastName by remember(session.userId, verifiedBtmoProfile) {
        mutableStateOf(
            verifiedBtmoProfile?.lastName?.takeIf { it.isNotBlank() }
                ?: verifiedBtmoProfile?.fullName?.trim()?.substringAfter(" ", "")?.takeIf { it.isNotBlank() }
                ?: session.lastName.ifBlank {
                    session.displayName.trim().substringAfter(" ", "").trim()
                }
        )
    }
    var phone by remember(session.authenticated, session.userId, session.phone, verifiedBtmoProfile) {
        mutableStateOf(
            verifiedBtmoProfile?.phone?.takeIf { it.isNotBlank() }
                ?: if (session.authenticated) session.phone else ""
        )
    }
    var city by remember(session.userId, verifiedBtmoProfile) {
        mutableStateOf(
            verifiedBtmoProfile?.city?.takeIf { it.isNotBlank() }
                ?: session.resolvedCity.ifBlank { "کرمانشاه" }
        )
    }
    var experience by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.example.ui.components.MokSafeDialogInsetsFrame(
            scrimAlpha = 0.50f,
            onDismissRequest = onDismiss
        ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = WarmWhite,
                border = BorderStroke(1.2.dp, MetallicGoldBrush),
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 560.dp)
                    .testTag("panjereh_performer_dialog")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MokDeepNavy)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Window,
                            contentDescription = null,
                            tint = GoldLight,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            MokText(
                                text = "فرم درخواست اجراکننده — رویداد پنجره",
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldLight,
                                fontWeight = FontWeight.Normal
                            )
                            if (selectedDateLabel.isNotBlank()) {
                                MokText(
                                    text = "تاریخ انتخابی: $selectedDateLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmWhite.copy(alpha = 0.85f)
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "بستن",
                                tint = WarmWhite
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (hasVerified) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = com.example.ui.theme.TraditionalJade.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, com.example.ui.theme.TraditionalJade.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("panjereh_btmo_verified_banner")
                            ) {
                                MokText(
                                    text = "اطلاعات هویتی شما به‌صورت خودکار از عضویت تأییدشده BTMO تکمیل شده است.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = com.example.ui.theme.TraditionalJade,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = firstName,
                            onValueChange = { if (!(hasVerified && verifiedBtmoProfile?.firstName?.isNotBlank() == true)) { firstName = it; errorMsg = null } },
                            readOnly = hasVerified && verifiedBtmoProfile?.firstName?.isNotBlank() == true,
                            label = { MokText(if (hasVerified && verifiedBtmoProfile?.firstName?.isNotBlank() == true) "نام (تأییدشده در BTMO)" else "نام") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("panjereh_first_name_input")
                        )
                        OutlinedTextField(
                            value = lastName,
                            onValueChange = { if (!(hasVerified && verifiedBtmoProfile?.lastName?.isNotBlank() == true)) { lastName = it; errorMsg = null } },
                            readOnly = hasVerified && verifiedBtmoProfile?.lastName?.isNotBlank() == true,
                            label = { MokText(if (hasVerified && verifiedBtmoProfile?.lastName?.isNotBlank() == true) "نام خانوادگی (تأییدشده در BTMO)" else "نام خانوادگی") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("panjereh_last_name_input")
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { if (!(hasVerified && verifiedBtmoProfile?.phone?.isNotBlank() == true)) { phone = it; errorMsg = null } },
                            readOnly = hasVerified && verifiedBtmoProfile?.phone?.isNotBlank() == true,
                            label = { MokText(if (hasVerified && verifiedBtmoProfile?.phone?.isNotBlank() == true) "شماره تماس (تأییدشده در BTMO)" else "شماره تماس") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("panjereh_phone_input")
                        )
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it; errorMsg = null },
                            label = { MokText("شهر") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("panjereh_city_input")
                        )
                        OutlinedTextField(
                            value = experience,
                            onValueChange = { experience = it; errorMsg = null },
                            label = { MokText("سوابق و توضیحات / پیام") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("panjereh_experience_input")
                        )
                        if (errorMsg != null) {
                            MokText(
                                text = errorMsg.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = GoldHairline)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .weight(0.75f)
                                    .heightIn(min = 48.dp)
                            ) {
                                MokText("انصراف", color = DeepGold)
                            }
                            Button(
                                onClick = {
                                    val fn = firstName.trim()
                                    val ln = lastName.trim()
                                    val ph = IdentityValidators.normalizeDigits(phone.trim())
                                    val ct = city.trim()
                                    val ex = experience.trim()
                                    when {
                                        fn.length < 2 -> errorMsg = "نام معتبر وارد کنید."
                                        ln.length < 2 -> errorMsg = "نام خانوادگی معتبر وارد کنید."
                                        ph.length < 8 -> errorMsg = "شماره تماس معتبر وارد کنید."
                                        ct.length < 2 -> errorMsg = "نام شهر را وارد کنید."
                                        ex.length < 3 -> errorMsg = "لطفاً سوابق یا توضیحات اجرای خود را بنویسید."
                                        else -> onSubmit(PanjerehPerformerSubmission(fn, ln, ph, ct, ex))
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MokDeepNavy,
                                    contentColor = GoldLight
                                ),
                                modifier = Modifier
                                    .weight(1.35f)
                                    .heightIn(min = 48.dp)
                                    .testTag("panjereh_submit_performer_btn")
                            ) {
                                MokText("ارسال درخواست اجراکننده", maxLines = 2)
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }
    }
    }
}


