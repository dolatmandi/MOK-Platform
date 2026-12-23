package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AngelsStatus
import com.example.data.model.CrmMemberRecord
import com.example.data.model.UserPosition
import com.example.data.model.UserRole
import com.example.ui.theme.MokAdminPalette
import com.example.ui.theme.MokTypography
import com.example.util.IdentityValidators

data class AdminCreateUserProfileFormState(
    val phone: String,
    val firstName: String,
    val lastName: String,
    val publicUsername: String,
    val password: String,
    val city: String,
    val specialty: String,
    val primaryInstrument: String,
    val bio: String,
    val goalSummary: String,
    val position: UserPosition,
    val role: UserRole,
    val angelsStatus: AngelsStatus,
    val attachToExisting: Boolean
)

data class AdminEditUserProfileFormState(
    val targetUserIdOrPhone: String,
    val firstName: String,
    val lastName: String,
    val phone: String,
    val publicUsername: String,
    val city: String,
    val specialty: String,
    val primaryInstrument: String,
    val bio: String,
    val goalSummary: String,
    val position: UserPosition,
    val role: UserRole?,
    val angelsStatus: AngelsStatus
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminCreateUserProfileDialog(
    allowOrgManagerRole: Boolean = false,
    onDismiss: () -> Unit,
    onSubmit: (
        form: AdminCreateUserProfileFormState,
        onResult: (Result<String>) -> Unit
    ) -> Unit
) {
    var attachToExisting by remember { mutableStateOf(false) }
    var phone by remember { mutableStateOf("") }
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var publicUsername by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var specialty by remember { mutableStateOf("") }
    var primaryInstrument by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var selectedPosition by remember { mutableStateOf(UserPosition.PUBLIC) }
    var selectedRole by remember { mutableStateOf(UserRole.USER) }
    var selectedAngels by remember { mutableStateOf(AngelsStatus.NONE) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val availableRoles = remember(allowOrgManagerRole) {
        if (allowOrgManagerRole) {
            listOf(UserRole.USER, UserRole.STUDENT, UserRole.AMBASSADOR, UserRole.ORG_MANAGER)
        } else {
            listOf(UserRole.USER, UserRole.STUDENT, UserRole.AMBASSADOR)
        }
    }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.example.ui.components.MokSafeDialogInsetsFrame(
            scrimAlpha = 0.50f,
            onDismissRequest = { if (!isSubmitting) onDismiss() }
        ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MokAdminPalette.Surface,
                border = BorderStroke(1.dp, MokAdminPalette.BorderStrong),
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .widthIn(max = 680.dp)
                    .padding(vertical = 12.dp)
                    .testTag("admin_create_user_profile_dialog")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Surface(color = MokAdminPalette.Navy900, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Default.PersonAdd,
                                    contentDescription = "ایجاد کاربر یا پروفایل",
                                    tint = MokAdminPalette.TextOnNavy
                                )
                                Column {
                                    MokText(
                                        text = "ایجاد کاربر و تشکیل پروفایل",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MokAdminPalette.TextOnNavy,
                                        fontWeight = FontWeight.Normal
                                    )
                                    MokText(
                                        text = "پروفایل اختیاری و تدریجی برای ثبت و تکمیل اطلاعات عضو",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MokAdminPalette.TextOnNavyMuted,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                            IconButton(
                                onClick = { if (!isSubmitting) onDismiss() },
                                modifier = Modifier.testTag("admin_create_user_profile_close_btn")
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "بستن پنجره ایجاد پروفایل",
                                    tint = MokAdminPalette.TextOnNavy
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 540.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MokText(
                            text = "حالت ثبت:",
                            style = MokTypography.adminLabel,
                            color = MokAdminPalette.Navy900,
                            fontWeight = FontWeight.Normal
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = !attachToExisting,
                                onClick = {
                                    if (!isSubmitting) {
                                        attachToExisting = false
                                        errorMsg = null
                                    }
                                },
                                label = { MokText("کاربر جدید + پروفایل", style = MokTypography.chipLabel) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_create_mode_new_user")
                            )
                            FilterChip(
                                selected = attachToExisting,
                                onClick = {
                                    if (!isSubmitting) {
                                        attachToExisting = true
                                        errorMsg = null
                                    }
                                },
                                label = { MokText("ثبت پروفایل روی کاربر موجود", style = MokTypography.chipLabel) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_create_mode_attach_existing")
                            )
                        }

                        MokText(
                            text = if (attachToExisting) {
                                "شماره موبایل کاربر موجود بدون پروفایل را وارد کنید تا پروفایل برای او تشکیل و با حساب کاربری‌اش همگام شود."
                            } else {
                                "حساب کاربری جدید به همراه پروفایل ایجاد می‌شود. در صورت خالی‌ماندن نام یا فیلدهای اختیاری، پروفایل بعداً قابل تکمیل است."
                            },
                            style = MokTypography.bodySupporting,
                            color = MokAdminPalette.TextSecondary
                        )

                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it; errorMsg = null },
                            enabled = !isSubmitting,
                            label = { MokText("شماره موبایل (الزامی، مثال: 09123456789)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_create_profile_phone_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = firstName,
                                onValueChange = { firstName = it; errorMsg = null },
                                enabled = !isSubmitting,
                                label = { MokText("نام (اختیاری)") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_create_profile_first_name_input")
                            )
                            OutlinedTextField(
                                value = lastName,
                                onValueChange = { lastName = it; errorMsg = null },
                                enabled = !isSubmitting,
                                label = { MokText("نام خانوادگی (اختیاری)") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_create_profile_last_name_input")
                            )
                        }

                        OutlinedTextField(
                            value = publicUsername,
                            onValueChange = { publicUsername = it; errorMsg = null },
                            enabled = !isSubmitting,
                            label = { MokText("نام کاربری عمومی @ (اختیاری)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_create_profile_username_input")
                        )

                        if (!attachToExisting) {
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it; errorMsg = null },
                                enabled = !isSubmitting,
                                label = { MokText("رمز عبور اولیه (اختیاری، در صورت ورود حداقل ۸ کاراکتر)") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_create_profile_password_input")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = city,
                                onValueChange = { city = it },
                                enabled = !isSubmitting,
                                label = { MokText("شهر / محل سکونت (اختیاری)") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_create_profile_city_input")
                            )
                            OutlinedTextField(
                                value = specialty,
                                onValueChange = { specialty = it },
                                enabled = !isSubmitting,
                                label = { MokText("تخصص / زمینه هنری (اختیاری)") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_create_profile_specialty_input")
                            )
                        }

                        OutlinedTextField(
                            value = primaryInstrument,
                            onValueChange = { primaryInstrument = it },
                            enabled = !isSubmitting,
                            label = { MokText("ساز اصلی (اختیاری)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_create_profile_instrument_input")
                        )

                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it },
                            enabled = !isSubmitting,
                            label = { MokText("معرفی کوتاه / بیوگرافی (اختیاری)") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_create_profile_bio_input")
                        )

                        if (!attachToExisting) {
                            MokText(
                                text = "نقش کاربری:",
                                style = MokTypography.adminLabel,
                                color = MokAdminPalette.Navy900
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                availableRoles.forEach { r ->
                                    FilterChip(
                                        selected = selectedRole == r,
                                        onClick = { if (!isSubmitting) selectedRole = r },
                                        label = { MokText(r.persianLabel, style = MokTypography.chipLabel) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }

                        MokText(
                            text = "جایگاه / سطح عضویت:",
                            style = MokTypography.adminLabel,
                            color = MokAdminPalette.Navy900
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            UserPosition.entries.forEach { pos ->
                                FilterChip(
                                    selected = selectedPosition == pos,
                                    onClick = { if (!isSubmitting) selectedPosition = pos },
                                    label = { MokText(pos.titleFa, style = MokTypography.chipLabel) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        MokText(
                            text = "وضعیت انجلس:",
                            style = MokTypography.adminLabel,
                            color = MokAdminPalette.Navy900
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AngelsStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = selectedAngels == st,
                                    onClick = { if (!isSubmitting) selectedAngels = st },
                                    label = { MokText(st.titleFa, style = MokTypography.chipLabel) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        if (!errorMsg.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MokAdminPalette.Danger.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, MokAdminPalette.Danger.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_create_profile_error")
                            ) {
                                MokText(
                                    text = errorMsg.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MokAdminPalette.Danger,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { if (!isSubmitting) onDismiss() },
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_create_profile_cancel_btn")
                        ) {
                            MokText("انصراف", color = MokAdminPalette.TextSecondary, fontWeight = FontWeight.Normal)
                        }
                        Button(
                            onClick = {
                                if (isSubmitting) return@Button
                                val normPhone = IdentityValidators.normalizeIranianMobile(phone)
                                val cleanPass = password
                                val cleanUser = publicUsername.trim()
                                when {
                                    normPhone == null ->
                                        errorMsg = "شماره موبایل معتبر وارد کنید (مثال: 09123456789)."
                                    !attachToExisting && cleanPass.isNotEmpty() && cleanPass.length < 8 ->
                                        errorMsg = "رمز عبور در صورت واردشدن باید حداقل ۸ کاراکتر باشد."
                                    cleanUser.isNotBlank() && !IdentityValidators.isValidPublicUsername(cleanUser) ->
                                        errorMsg = "نام کاربری عمومی باید ۳ تا ۲۴ کاراکتر انگلیسی/عدد یا _ باشد."
                                    else -> {
                                        isSubmitting = true
                                        errorMsg = null
                                        val form = AdminCreateUserProfileFormState(
                                            phone = normPhone,
                                            firstName = firstName.trim(),
                                            lastName = lastName.trim(),
                                            publicUsername = cleanUser,
                                            password = cleanPass,
                                            city = city.trim(),
                                            specialty = specialty.trim(),
                                            primaryInstrument = primaryInstrument.trim(),
                                            bio = bio.trim(),
                                            goalSummary = bio.trim(),
                                            position = selectedPosition,
                                            role = selectedRole,
                                            angelsStatus = selectedAngels,
                                            attachToExisting = attachToExisting
                                        )
                                        onSubmit(form) { res ->
                                            isSubmitting = false
                                            res.onSuccess { onDismiss() }
                                            res.onFailure { err ->
                                                errorMsg = err.localizedMessage ?: "خطا در ثبت کاربر و پروفایل"
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = !isSubmitting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MokAdminPalette.Navy800,
                                contentColor = MokAdminPalette.TextOnNavy
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_create_profile_submit_btn")
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MokAdminPalette.TextOnNavy
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            MokText(
                                text = if (attachToExisting) "ثبت پروفایل روی کاربر" else "ایجاد کاربر و پروفایل",
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminEditUserProfileDialog(
    member: CrmMemberRecord,
    onDismiss: () -> Unit,
    onSubmit: (
        form: AdminEditUserProfileFormState,
        onComplete: (Boolean) -> Unit
    ) -> Unit
) {
    var firstName by remember(member.userId) { mutableStateOf(member.firstName) }
    var lastName by remember(member.userId) { mutableStateOf(member.lastName) }
    var phone by remember(member.userId) { mutableStateOf(member.phone) }
    var publicUsername by remember(member.userId) { mutableStateOf(member.publicUsername) }
    var city by remember(member.userId) { mutableStateOf(member.city) }
    var specialty by remember(member.userId) { mutableStateOf(member.specialty) }
    var primaryInstrument by remember(member.userId) { mutableStateOf(member.primaryInstrument) }
    var bio by remember(member.userId) { mutableStateOf(member.bio) }
    var selectedPosition by remember(member.userId) { mutableStateOf(UserPosition.PUBLIC) }
    var selectedAngels by remember(member.userId) { mutableStateOf(AngelsStatus.fromRaw(member.angelsStatus)) }
    var isSaving by remember(member.userId) { mutableStateOf(false) }
    var errorMsg by remember(member.userId) { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.example.ui.components.MokSafeDialogInsetsFrame(
            scrimAlpha = 0.50f,
            onDismissRequest = { if (!isSaving) onDismiss() }
        ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MokAdminPalette.Surface,
                border = BorderStroke(1.dp, MokAdminPalette.BorderStrong),
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .widthIn(max = 660.dp)
                    .padding(vertical = 12.dp)
                    .testTag("admin_edit_user_profile_dialog")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Surface(color = MokAdminPalette.Navy900, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Default.PersonOutline,
                                    contentDescription = "ویرایش پروفایل کاربر",
                                    tint = MokAdminPalette.TextOnNavy
                                )
                                Column {
                                    MokText(
                                        text = if (member.isProfileCreated) "ویرایش پروفایل کاربر" else "تشکیل پروفایل برای کاربر",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MokAdminPalette.TextOnNavy,
                                        fontWeight = FontWeight.Normal
                                    )
                                    MokText(
                                        text = member.fullName.ifBlank { member.phone.ifBlank { member.userId } },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MokAdminPalette.TextOnNavyMuted,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                            IconButton(
                                onClick = { if (!isSaving) onDismiss() },
                                modifier = Modifier.testTag("admin_edit_profile_close_btn")
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "بستن پنجره ویرایش پروفایل",
                                    tint = MokAdminPalette.TextOnNavy
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 520.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = firstName,
                                onValueChange = { firstName = it; errorMsg = null },
                                enabled = !isSaving,
                                label = { MokText("نام") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_edit_profile_first_name_input")
                            )
                            OutlinedTextField(
                                value = lastName,
                                onValueChange = { lastName = it; errorMsg = null },
                                enabled = !isSaving,
                                label = { MokText("نام خانوادگی") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_edit_profile_last_name_input")
                            )
                        }

                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it; errorMsg = null },
                            enabled = !isSaving && !member.isAdminAccount,
                            label = { MokText("شماره تماس") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_edit_profile_phone_input")
                        )

                        OutlinedTextField(
                            value = publicUsername,
                            onValueChange = { publicUsername = it; errorMsg = null },
                            enabled = !isSaving,
                            label = { MokText("نام کاربری عمومی @ (اختیاری)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_edit_profile_username_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = city,
                                onValueChange = { city = it },
                                enabled = !isSaving,
                                label = { MokText("شهر") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_edit_profile_city_input")
                            )
                            OutlinedTextField(
                                value = specialty,
                                onValueChange = { specialty = it },
                                enabled = !isSaving,
                                label = { MokText("تخصص") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_edit_profile_specialty_input")
                            )
                        }

                        OutlinedTextField(
                            value = primaryInstrument,
                            onValueChange = { primaryInstrument = it },
                            enabled = !isSaving,
                            label = { MokText("ساز اصلی") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_edit_profile_instrument_input")
                        )

                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it },
                            enabled = !isSaving,
                            label = { MokText("معرفی / بیوگرافی") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_edit_profile_bio_input")
                        )

                        MokText(
                            text = "جایگاه عضویت:",
                            style = MokTypography.adminLabel,
                            color = MokAdminPalette.Navy900
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            UserPosition.entries.forEach { pos ->
                                FilterChip(
                                    selected = selectedPosition == pos,
                                    onClick = { if (!isSaving) selectedPosition = pos },
                                    label = { MokText(pos.titleFa, style = MokTypography.chipLabel) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        MokText(
                            text = "وضعیت انجلس:",
                            style = MokTypography.adminLabel,
                            color = MokAdminPalette.Navy900
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AngelsStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = selectedAngels == st,
                                    onClick = { if (!isSaving) selectedAngels = st },
                                    label = { MokText(st.titleFa, style = MokTypography.chipLabel) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        if (!errorMsg.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MokAdminPalette.Danger.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, MokAdminPalette.Danger.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                MokText(
                                    text = errorMsg.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MokAdminPalette.Danger,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { if (!isSaving) onDismiss() },
                            enabled = !isSaving,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_edit_profile_cancel_btn")
                        ) {
                            MokText("انصراف", color = MokAdminPalette.TextSecondary, fontWeight = FontWeight.Normal)
                        }
                        Button(
                            onClick = {
                                if (isSaving) return@Button
                                val normPhone = phone.trim().takeIf { it.isNotBlank() }?.let {
                                    IdentityValidators.normalizeIranianMobile(it)
                                }
                                val cleanUsername = publicUsername.trim()
                                when {
                                    phone.isNotBlank() && normPhone == null ->
                                        errorMsg = "شماره تماس معتبر نیست (نمونه: 09123456789)."
                                    cleanUsername.isNotBlank() && !IdentityValidators.isValidPublicUsername(cleanUsername) ->
                                        errorMsg = "نام کاربری عمومی باید ۳ تا ۲۴ کاراکتر انگلیسی/عدد یا _ باشد."
                                    else -> {
                                        isSaving = true
                                        errorMsg = null
                                        val form = AdminEditUserProfileFormState(
                                            targetUserIdOrPhone = member.userId.ifBlank { member.phone },
                                            firstName = firstName.trim(),
                                            lastName = lastName.trim(),
                                            phone = normPhone ?: phone.trim(),
                                            publicUsername = cleanUsername,
                                            city = city.trim(),
                                            specialty = specialty.trim(),
                                            primaryInstrument = primaryInstrument.trim(),
                                            bio = bio.trim(),
                                            goalSummary = bio.trim(),
                                            position = selectedPosition,
                                            role = null,
                                            angelsStatus = selectedAngels
                                        )
                                        onSubmit(form) { ok ->
                                            isSaving = false
                                            if (ok) {
                                                onDismiss()
                                            } else {
                                                errorMsg = "ذخیره تغییرات پروفایل با خطا مواجه شد."
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = !isSaving,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MokAdminPalette.Navy800,
                                contentColor = MokAdminPalette.TextOnNavy
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_edit_profile_submit_btn")
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MokAdminPalette.TextOnNavy
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            MokText("ذخیره پروفایل", fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }
        }
    }
    }
}
