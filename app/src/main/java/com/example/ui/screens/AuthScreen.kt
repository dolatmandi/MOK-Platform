package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.AdminAuthClient
import com.example.auth.BackendHttpException
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.RecoveryVerificationBundle
import com.example.data.model.RegistrationFormConfig
import com.example.data.model.SeedData
import com.example.data.model.UserPosition
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoMusicalLoader
import com.example.ui.components.FloatingMusicalAtmosphere
import com.example.ui.components.LuxuryDarkGoldBrush
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.goldShimmerSweep
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.IdentityValidators
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    overrideBaseUrl: String? = null,
    organizations: List<OrganizationItem> = emptyList(),
    initialRegisterMode: Boolean = false,
    registrationFormConfig: RegistrationFormConfig = SeedData.defaultRegistrationFormConfig,
    onAuthenticated: (PortalAuthSession) -> Unit,
    onContinueAsVisitor: () -> Unit,
    focusAdminSection: Boolean = false,
    onOpenStudentOnboarding: (() -> Unit)? = null,
    onRecoveredBundle: ((RecoveryVerificationBundle) -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val authScrollState = rememberScrollState()
    androidx.compose.runtime.LaunchedEffect(focusAdminSection) {
        if (focusAdminSection) {
            authScrollState.animateScrollTo(authScrollState.maxValue)
        }
    }

    // User Card State (Mobile + Password, Zero Google / Zero OTP)
    var userIsRegisterMode by remember(initialRegisterMode) { mutableStateOf(initialRegisterMode) }
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var registerPublicUsername by remember { mutableStateOf("") }
    var userPhone by remember { mutableStateOf("") }
    var userNationalId by remember { mutableStateOf("") }
    var userPassword by remember { mutableStateOf("") }
    var userConfirmPassword by remember { mutableStateOf("") }
    var showOptionalOrgStep by remember { mutableStateOf(false) }
    var showStep3Profile by remember { mutableStateOf(false) }
    var selectedOrgId by remember { mutableStateOf("") }
    var orgExpanded by remember { mutableStateOf(false) }
    var selectedPosition by remember { mutableStateOf(UserPosition.PUBLIC) }
    var ageGroup by remember { mutableStateOf("") }
    var primaryInstrument by remember { mutableStateOf("") }
    var goalSummary by remember { mutableStateOf("") }
    var dynamicFieldValues by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var showUserPass by remember { mutableStateOf(false) }
    var userLoading by remember { mutableStateOf(false) }
    var userError by remember { mutableStateOf<String?>(null) }

    // Passwordless Identity Account Recovery Dialog State
    var showRecoveryDialog by remember { mutableStateOf(false) }
    var recoveryTab by remember { mutableStateOf("IDENTITY") } // "IDENTITY" | "CHANGE"
    var recoveryPhone by remember { mutableStateOf("") }
    var recoveryNationalId by remember { mutableStateOf("") }
    var recoverySetNewPassword by remember { mutableStateOf(false) }
    var recoveryNewPassword by remember { mutableStateOf("") }
    var recoveryConfirmPassword by remember { mutableStateOf("") }
    var recoveryRequiresStepUp by remember { mutableStateOf(false) }
    var recoveryStepUpFullName by remember { mutableStateOf("") }
    var recoveryRetryAfterSeconds by remember { mutableStateOf(0) }
    var recoveryLoading by remember { mutableStateOf(false) }
    var recoveryResultText by remember { mutableStateOf<String?>(null) }
    var recoveryIsError by remember { mutableStateOf(false) }

    // Identity-Change Request State (for changed phone/identity info)
    var changeOldPhone by remember { mutableStateOf("") }
    var changeNewPhone by remember { mutableStateOf("") }
    var changeFirstName by remember { mutableStateOf("") }
    var changeLastName by remember { mutableStateOf("") }
    var changeNationalId by remember { mutableStateOf("") }
    var changeReason by remember { mutableStateOf("") }
    var changeNote by remember { mutableStateOf("") }
    var changeLoading by remember { mutableStateOf(false) }
    var changeResultText by remember { mutableStateOf<String?>(null) }
    var changeIsError by remember { mutableStateOf(false) }

    // Admin Card State (Separated Username + Password)
    var adminUsername by remember { mutableStateOf("") }
    var adminPassword by remember { mutableStateOf("") }
    var showAdminPass by remember { mutableStateOf(false) }
    var adminLoading by remember { mutableStateOf(false) }
    var adminError by remember { mutableStateOf<String?>(null) }

    val hasScreenBg = com.example.ui.theme.LocalMokScreenComponentId.current != null
    val authScreenColors = com.example.ui.theme.rememberMokResolvedColors(
        componentId = "screen_auth",
        sectionId = com.example.ui.theme.MokThemeSections.ACCESS,
        defaultContainerColor = WarmWhite,
        defaultBackgroundColor = CreamBg,
        defaultTitleColor = DarkBrown,
        defaultSubtitleColor = DeepGold,
        defaultTextColor = DarkBrown
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (hasScreenBg && (authScreenColors.hasBackgroundOverride || authScreenColors.hasSurfaceOverride || authScreenColors.hasCustomGradient)) {
                    Modifier
                } else {
                    Modifier.background(Brush.verticalGradient(listOf(WarmWhite, CreamBg, WarmWhite)))
                }
            )
    ) {
        FloatingMusicalAtmosphere(darkTheme = false)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(authScrollState)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Identity Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 540.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(2.dp, MetallicGoldBrush),
                    color = LuxuryBlack,
                    shadowElevation = 6.dp,
                    modifier = Modifier.goldShimmerSweep()
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.mok_logo),
                        contentDescription = "لوگوی MOK",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(76.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.btmo_english_title),
                    fontFamily = CinzelFontFamily,
                    style = MaterialTheme.typography.titleSmall,
                    color = DeepGold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = com.example.ui.cms.mokCmsText("auth.hero.title", stringResource(R.string.btmo_signin_title)),
                    style = MaterialTheme.typography.headlineSmall,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = com.example.ui.cms.mokCmsText("auth.hero.subtitle", stringResource(R.string.btmo_signin_subtitle)),
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBrown.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center
                )
            }

            // =========================================================================
            // CARD 1: «ورود و عضویت کاربران» (Mobile + Password, NO Google, NO OTP)
            // =========================================================================
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .testTag("user_auth_card"),
                cardId = "auth_user_card",
                sectionId = com.example.ui.theme.MokThemeSections.ACCESS,
                shape = RoundedCornerShape(24.dp),
                containerColor = WarmWhite.copy(alpha = 0.94f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = GoldLight.copy(alpha = 0.30f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhoneAndroid,
                                contentDescription = null,
                                tint = DeepGold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "ورود و عضویت کاربران",
                                style = MaterialTheme.typography.titleMedium,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "احراز هویت مستقل با شماره موبایل و رمز عبور",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !userIsRegisterMode,
                            onClick = { userIsRegisterMode = false; userError = null },
                            label = { Text(com.example.ui.cms.mokCmsText("auth.tab.login", "ورود کاربر")) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DarkBrown,
                                selectedLabelColor = GoldLight
                            ),
                            modifier = Modifier.testTag("user_login_tab")
                        )
                        FilterChip(
                            selected = userIsRegisterMode,
                            onClick = { userIsRegisterMode = true; userError = null },
                            label = { Text(com.example.ui.cms.mokCmsText("auth.tab.register", "ثبت‌نام عضو جدید")) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DarkBrown,
                                selectedLabelColor = GoldLight
                            ),
                            modifier = Modifier.testTag("user_register_tab")
                        )
                    }

                    if (userIsRegisterMode) {
                        val activeStepLabel = when {
                            showStep3Profile -> 3
                            showOptionalOrgStep -> 2
                            else -> 1
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().testTag("register_step_indicator"),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                1 to "۱. مشخصات پایه",
                                2 to "۲. تشکل",
                                3 to "۳. ساز و هدف"
                            ).forEach { (stepNum, stepTitle) ->
                                FilterChip(
                                    selected = activeStepLabel == stepNum,
                                    onClick = {
                                        when (stepNum) {
                                            1 -> {
                                                showOptionalOrgStep = false
                                                showStep3Profile = false
                                            }
                                            2 -> showOptionalOrgStep = true
                                            3 -> showStep3Profile = true
                                        }
                                    },
                                    label = { Text(stepTitle, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Text(
                            text = "گام ۱ (اجباری): نام، نام خانوادگی، شماره موبایل، کد ملی و رمز عبور | گام ۲ و ۳ (اختیاری)",
                            style = MaterialTheme.typography.labelMedium,
                            color = DeepGold,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedTextField(
                            value = firstName,
                            onValueChange = { firstName = it; userError = null },
                            label = { Text("نام") },
                            singleLine = true,
                            enabled = !userLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_first_name_input")
                        )
                        OutlinedTextField(
                            value = lastName,
                            onValueChange = { lastName = it; userError = null },
                            label = { Text("نام خانوادگی") },
                            singleLine = true,
                            enabled = !userLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_last_name_input")
                        )
                        val usernameLiveError = if (registerPublicUsername.isNotBlank()) {
                            IdentityValidators.validatePublicUsername(registerPublicUsername).second
                        } else null
                        OutlinedTextField(
                            value = registerPublicUsername,
                            onValueChange = {
                                registerPublicUsername = it.lowercase()
                                userError = null
                            },
                            label = { Text("نام کاربری عمومی (اختیاری، مثال: soheil_mok)") },
                            prefix = { Text("@", fontWeight = FontWeight.Bold, color = DeepGold) },
                            supportingText = {
                                Text(
                                    text = usernameLiveError
                                        ?: "برای نمایش کنار پیام‌ها و پروفایل عمومی (حروف انگلیسی، اعداد و زیرخط)"
                                )
                            },
                            isError = usernameLiveError != null,
                            singleLine = true,
                            enabled = !userLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_public_username_input")
                        )
                    }

                    OutlinedTextField(
                        value = userPhone,
                        onValueChange = { userPhone = it; userError = null },
                        label = { Text("شماره موبایل (مثال: 09123456789)") },
                        singleLine = true,
                        enabled = !userLoading,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("user_phone_input")
                    )

                    if (userIsRegisterMode) {
                        val normalizedNidInput = IdentityValidators.normalizeNationalId(userNationalId)
                        val nidHasLiveError = normalizedNidInput.length >= 10 &&
                            !IdentityValidators.isValidIranianNationalId(normalizedNidInput)
                        OutlinedTextField(
                            value = userNationalId,
                            onValueChange = {
                                val filtered = IdentityValidators.normalizeDigits(it).filter { ch -> ch.isDigit() }.take(10)
                                userNationalId = filtered
                                userError = null
                            },
                            label = { Text("کد ملی (۱۰ رقمی، اجباری)") },
                            supportingText = {
                                if (nidHasLiveError) {
                                    Text("کد ملی واردشده با رقم کنترلی استاندارد ۱۰ رقمی مطابقت ندارد.")
                                } else {
                                    Text("برای جلوگیری از ثبت‌نام تکراری، کد ملی معتبر الزامی است.")
                                }
                            },
                            isError = nidHasLiveError,
                            singleLine = true,
                            enabled = !userLoading,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_national_id_input")
                        )
                    }

                    OutlinedTextField(
                        value = userPassword,
                        onValueChange = { userPassword = it; userError = null },
                        label = { Text("رمز عبور") },
                        singleLine = true,
                        enabled = !userLoading,
                        visualTransformation = if (showUserPass) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showUserPass = !showUserPass }) {
                                Icon(
                                    imageVector = if (showUserPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showUserPass) "پنهان کردن رمز" else "نمایش رمز"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("user_password_input")
                    )

                    if (!userIsRegisterMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    recoveryPhone = userPhone
                                    recoveryNationalId = ""
                                    recoveryStepUpFullName = ""
                                    recoveryRequiresStepUp = false
                                    recoveryRetryAfterSeconds = 0
                                    recoverySetNewPassword = false
                                    recoveryNewPassword = ""
                                    recoveryConfirmPassword = ""
                                    recoveryResultText = null
                                    recoveryIsError = false
                                    changeResultText = null
                                    changeIsError = false
                                    recoveryTab = "IDENTITY"
                                    showRecoveryDialog = true
                                },
                                modifier = Modifier.testTag("forgot_password_button")
                            ) {
                                Text(
                                    text = com.example.ui.cms.mokCmsText("auth.btn.forgot_password", "بازیابی حساب / فراموشی رمز (بدون پیامک)"),
                                    color = DeepGold,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (userIsRegisterMode) {
                        OutlinedTextField(
                            value = userConfirmPassword,
                            onValueChange = { userConfirmPassword = it; userError = null },
                            label = { Text("تکرار رمز عبور") },
                            singleLine = true,
                            enabled = !userLoading,
                            visualTransformation = if (showUserPass) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_confirm_password_input")
                        )
                        TextButton(
                            onClick = { showOptionalOrgStep = !showOptionalOrgStep },
                            modifier = Modifier.testTag("register_optional_org_toggle")
                        ) {
                            Text(
                                text = if (showOptionalOrgStep) "بستن بخش تشکل و جایگاه (اختیاری)" else "افزودن تشکل و جایگاه موسیقی (اختیاری)",
                                color = DeepGold,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (showOptionalOrgStep) {
                            if (organizations.isNotEmpty()) {
                                val selectedOrgTitle = organizations.firstOrNull { it.id == selectedOrgId }?.name
                                    ?: "هنوز عضو هیچ تشکلی نیستم"
                                ExposedDropdownMenuBox(
                                    expanded = orgExpanded,
                                    onExpandedChange = { orgExpanded = !orgExpanded },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = selectedOrgTitle,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("تشکل موسیقی (اختیاری)") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = orgExpanded) },
                                        modifier = Modifier
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                            .fillMaxWidth()
                                    )
                                    ExposedDropdownMenu(expanded = orgExpanded, onDismissRequest = { orgExpanded = false }) {
                                        DropdownMenuItem(
                                            text = { Text("هنوز عضو هیچ تشکلی نیستم") },
                                            onClick = { selectedOrgId = ""; orgExpanded = false }
                                        )
                                        organizations.filter { it.active }.forEach { org ->
                                            DropdownMenuItem(
                                                text = { Text(org.name) },
                                                onClick = { selectedOrgId = org.id; orgExpanded = false }
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(UserPosition.PUBLIC, UserPosition.SPECIALIZED).forEach { pos ->
                                    FilterChip(
                                        selected = selectedPosition == pos,
                                        onClick = { selectedPosition = pos },
                                        label = { Text(pos.titleFa, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            if (registrationFormConfig.enabled) {
                                registrationFormConfig.fields.filter { it.active && it.step == 2 }.forEach { field ->
                                    OutlinedTextField(
                                        value = dynamicFieldValues[field.id].orEmpty(),
                                        onValueChange = { v ->
                                            dynamicFieldValues = dynamicFieldValues + (field.id to v)
                                        },
                                        label = { Text(field.label) },
                                        placeholder = { Text(field.placeholder) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        TextButton(
                            onClick = { showStep3Profile = !showStep3Profile },
                            modifier = Modifier.testTag("register_step3_profile_toggle")
                        ) {
                            Text(
                                text = if (showStep3Profile) "بستن گام ۳ (ساز، رده سنی و هدف)" else "تکمیل گام ۳: رده سنی، ساز تخصصی و هدف (اختیاری)",
                                color = DeepGold,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (showStep3Profile) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("کودک/نوجوان", "دانش‌آموزی", "دانشجویی", "بزرگسال").forEach { grp ->
                                    FilterChip(
                                        selected = ageGroup == grp,
                                        onClick = { ageGroup = if (ageGroup == grp) "" else grp },
                                        label = { Text(grp, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = primaryInstrument,
                                onValueChange = { primaryInstrument = it },
                                label = { Text("ساز تخصصی یا حوزه علاقه (اختیاری)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("register_instrument_input")
                            )
                            OutlinedTextField(
                                value = goalSummary,
                                onValueChange = { goalSummary = it },
                                label = { Text("هدف از پیوستن به جامعه موسیقی") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("register_goal_input")
                            )
                            if (registrationFormConfig.enabled) {
                                registrationFormConfig.fields.filter { it.active && it.step >= 3 }.forEach { field ->
                                    OutlinedTextField(
                                        value = dynamicFieldValues[field.id].orEmpty(),
                                        onValueChange = { v ->
                                            dynamicFieldValues = dynamicFieldValues + (field.id to v)
                                        },
                                        label = { Text(field.label) },
                                        placeholder = { Text(field.placeholder) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            if (selectedOrgId.isNotBlank() || primaryInstrument.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = GoldLight.copy(alpha = 0.25f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "مسیر پیشنهادی شما پس از ورود: تشکل‌های ${ageGroup.ifBlank { "موسیقی" }} و سرای نوازندگان (${primaryInstrument.ifBlank { "انتخاب آزاد ساز" }})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DarkBrown,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "ثبت‌نام سریع با گام ۱ انجام می‌شود؛ گام‌های تشکل و ساز در پروفایل شما نیز قابل ویرایش هستند.",
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkBrown.copy(alpha = 0.72f)
                        )
                    }

                    if (!userError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = userError!!,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    LuxuryGoldButton(
                        onClick = {
                            userError = null
                            if (userIsRegisterMode) {
                                val normalizedMobile = IdentityValidators.normalizeIranianMobile(userPhone)
                                val normalizedNid = IdentityValidators.normalizeNationalId(userNationalId)
                                val normalizedUsername = if (registerPublicUsername.isNotBlank()) {
                                    IdentityValidators.normalizePublicUsername(registerPublicUsername)
                                } else ""
                                val usernameValidationErr = if (registerPublicUsername.isNotBlank()) {
                                    IdentityValidators.validatePublicUsername(registerPublicUsername).second
                                } else null
                                when {
                                    firstName.trim().length < 2 || lastName.trim().length < 2 ->
                                        userError = "نام و نام خانوادگی معتبر وارد کنید."
                                    usernameValidationErr != null ->
                                        userError = usernameValidationErr
                                    normalizedMobile == null ->
                                        userError = "شماره موبایل معتبر ۱۱ رقمی (شروع با 09) وارد کنید."
                                    !IdentityValidators.isValidIranianNationalId(normalizedNid) ->
                                        userError = "کد ملی معتبر ۱۰ رقمی الزامی است."
                                    userPassword.length < 8 ->
                                        userError = "رمز عبور باید حداقل ۸ کاراکتر باشد."
                                    userPassword != userConfirmPassword ->
                                        userError = "رمز عبور و تکرار آن مطابقت ندارند."
                                    else -> {
                                        userLoading = true
                                        scope.launch {
                                            val registerResult = if (AdminAuthClient.isConfigured(overrideBaseUrl)) {
                                                AdminAuthClient.registerUser(
                                                    firstName = firstName,
                                                    lastName = lastName,
                                                    phone = normalizedMobile,
                                                    nationalId = normalizedNid,
                                                    password = userPassword,
                                                    confirmPassword = userConfirmPassword,
                                                    organizationId = selectedOrgId,
                                                    position = selectedPosition.key,
                                                    ageGroup = ageGroup,
                                                    primaryInstrument = primaryInstrument,
                                                    goalSummary = goalSummary,
                                                    profileMeta = dynamicFieldValues.filterValues { it.isNotBlank() },
                                                    publicUsername = normalizedUsername,
                                                    overrideBaseUrl = overrideBaseUrl
                                                )
                                            } else {
                                                Result.failure(
                                                    IllegalStateException("نشانی سرور احراز هویت تنظیم نشده است.")
                                                )
                                            }
                                            registerResult.fold(
                                                onSuccess = { session ->
                                                    userLoading = false
                                                    onAuthenticated(session)
                                                },
                                                onFailure = { err ->
                                                    userLoading = false
                                                    userError = err.localizedMessage
                                                }
                                            )
                                        }
                                    }
                                }
                            } else {
                                if (userPhone.trim().length < 10 || userPassword.isBlank()) {
                                    userError = "شماره موبایل و رمز عبور را وارد کنید."
                                } else {
                                    userLoading = true
                                    scope.launch {
                                        val loginResult = if (AdminAuthClient.isConfigured(overrideBaseUrl)) {
                                            AdminAuthClient.loginUser(
                                                phone = userPhone,
                                                password = userPassword,
                                                overrideBaseUrl = overrideBaseUrl
                                            )
                                        } else {
                                            Result.failure(
                                                IllegalStateException("نشانی سرور احراز هویت تنظیم نشده است.")
                                            )
                                        }
                                        loginResult.fold(
                                            onSuccess = { session ->
                                                userLoading = false
                                                onAuthenticated(session)
                                            },
                                            onFailure = { err ->
                                                userLoading = false
                                                userError = err.localizedMessage
                                            }
                                        )
                                    }
                                }
                            }
                        },
                        enabled = !userLoading,
                        darkStyle = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("user_auth_submit_button")
                    ) {
                        if (userLoading) {
                            BetmoMusicalLoader()
                            Spacer(Modifier.width(8.dp))
                            Text("در حال بررسی...")
                        } else {
                            Icon(Icons.Default.Person, contentDescription = null, tint = GoldAccent)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (userIsRegisterMode) {
                                    com.example.ui.cms.mokCmsText("auth.btn.submit_register", "ثبت‌نام و ورود کاربر")
                                } else {
                                    com.example.ui.cms.mokCmsText("auth.btn.submit_login", "ورود با شماره موبایل")
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (onOpenStudentOnboarding != null) {
                        OutlinedButton(
                            onClick = onOpenStudentOnboarding,
                            border = BorderStroke(1.2.dp, DeepGold),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("auth_student_onboarding_btn")
                        ) {
                            Text(
                                text = "دانش‌آموز هستید؟ ثبت‌نام هوشمند و مرحله‌ای",
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // CARD 2: «ورود مدیریت BETMO» (Separated Admin Username + Password Route)
            // =========================================================================
            val adminCardColors = com.example.ui.theme.rememberMokResolvedColors(
                componentId = "auth_admin_card",
                sectionId = com.example.ui.theme.MokThemeSections.ADMIN,
                defaultContainerColor = LuxuryBlack,
                defaultTitleColor = GoldLight,
                defaultSubtitleColor = WarmWhite,
                defaultTextColor = WarmWhite,
                defaultIconColor = GoldLight,
                defaultBorderColor = GoldAccent
            )
            val adminBg = if (adminCardColors.hasSurfaceOverride || adminCardColors.hasBackgroundOverride) adminCardColors.containerColor else LuxuryBlack
            val adminTitleColor = if (adminCardColors.hasTitleOverride || adminCardColors.hasSurfaceOverride) adminCardColors.titleColor else GoldLight
            val adminSubtitleColor = if (adminCardColors.hasSubtitleOverride || adminCardColors.hasSurfaceOverride) adminCardColors.subtitleColor else WarmWhite.copy(alpha = 0.78f)
            val adminIconTint = if (adminCardColors.hasIconOverride || adminCardColors.hasSurfaceOverride) adminCardColors.iconTintColor else GoldLight
            val adminBorderBrush = if (adminCardColors.hasBorderOverride) androidx.compose.ui.graphics.SolidColor(adminCardColors.borderColor) else MetallicGoldBrush
            val adminCardGrad = adminCardColors.surfaceGradientBrush()
                ?: if (adminCardColors.hasSurfaceOverride || adminCardColors.hasBackgroundOverride) null else LuxuryDarkGoldBrush

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .testTag("admin_auth_card"),
                shape = RoundedCornerShape(24.dp),
                color = adminBg,
                border = BorderStroke(1.5.dp, adminBorderBrush),
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (adminCardGrad != null) Modifier.background(adminCardGrad) else Modifier)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = GoldAccent.copy(alpha = 0.22f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = adminIconTint,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "ورود مدیریت MOK",
                                style = MaterialTheme.typography.titleMedium,
                                color = adminTitleColor,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "مسیر اختصاصی مالک (Owner)، ادمین و مدیر محتوا",
                                style = MaterialTheme.typography.labelSmall,
                                color = adminSubtitleColor
                            )
                        }
                    }

                    val darkFieldColors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = WarmWhite,
                        unfocusedTextColor = WarmWhite,
                        focusedBorderColor = GoldAccent,
                        unfocusedBorderColor = GoldLight.copy(alpha = 0.45f),
                        focusedLabelColor = GoldLight,
                        unfocusedLabelColor = WarmWhite.copy(alpha = 0.7f),
                        cursorColor = GoldLight
                    )

                    OutlinedTextField(
                        value = adminUsername,
                        onValueChange = { adminUsername = it; adminError = null },
                        label = { Text("نام کاربری مدیریت") },
                        singleLine = true,
                        enabled = !adminLoading,
                        colors = darkFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_login_username")
                    )

                    OutlinedTextField(
                        value = adminPassword,
                        onValueChange = { adminPassword = it; adminError = null },
                        label = { Text("رمز عبور") },
                        singleLine = true,
                        enabled = !adminLoading,
                        visualTransformation = if (showAdminPass) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = darkFieldColors,
                        trailingIcon = {
                            IconButton(onClick = { showAdminPass = !showAdminPass }) {
                                Icon(
                                    imageVector = if (showAdminPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showAdminPass) "پنهان کردن رمز" else "نمایش رمز",
                                    tint = GoldLight
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_login_password")
                    )

                    if (!adminError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = adminError!!,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    LuxuryGoldButton(
                        onClick = {
                            adminError = null
                            if (adminUsername.isBlank() || adminPassword.isBlank()) {
                                adminError = "نام کاربری و رمز عبور مدیریت را وارد کنید."
                            } else {
                                adminLoading = true
                                scope.launch {
                                    val adminLoginResult = if (AdminAuthClient.isConfigured(overrideBaseUrl)) {
                                        AdminAuthClient.loginAdmin(
                                            username = adminUsername,
                                            password = adminPassword,
                                            overrideBaseUrl = overrideBaseUrl
                                        )
                                    } else {
                                        Result.failure(
                                            IllegalStateException(
                                                "برای ورود مدیر، سرویس احراز هویت (ADMIN_AUTH_URL) باید پیکربندی شده باشد."
                                            )
                                        )
                                    }
                                    adminLoginResult.fold(
                                        onSuccess = { session ->
                                            adminLoading = false
                                            onAuthenticated(session)
                                        },
                                        onFailure = { err ->
                                            adminLoading = false
                                            adminError = err.localizedMessage
                                        }
                                    )
                                }
                            }
                        },
                        enabled = !adminLoading,
                        darkStyle = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_login_submit")
                    ) {
                        if (adminLoading) {
                            BetmoMusicalLoader()
                            Spacer(Modifier.width(8.dp))
                            Text("در حال بررسی...", color = LuxuryBlack)
                        } else {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = LuxuryBlack)
                            Spacer(Modifier.width(8.dp))
                            Text("ورود به پنل مدیریت", fontWeight = FontWeight.Bold, color = LuxuryBlack)
                        }
                    }
                }
            }

            // Clear Free Visitor Entry (Zero Forced Login, Zero Admin Privileges)
            OutlinedButton(
                onClick = onContinueAsVisitor,
                border = BorderStroke(1.4.dp, DeepGold),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .height(52.dp)
                    .testTag("continue_as_visitor_button")
            ) {
                Text(
                    text = com.example.ui.cms.mokCmsText("auth.btn.guest_back", "ورود آزاد (مشاهده عمومی بدون ثبت‌نام)"),
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showRecoveryDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!recoveryLoading && !changeLoading) showRecoveryDialog = false
            },
            containerColor = WarmWhite,
            title = {
                Text(
                    text = "بازیابی حساب اصلی MOK",
                    style = MaterialTheme.typography.titleLarge,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = recoveryTab == "IDENTITY",
                            onClick = { recoveryTab = "IDENTITY" },
                            label = {
                                Text(
                                    text = "شماره و کد ملی",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DarkBrown,
                                selectedLabelColor = GoldLight
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("recovery_tab_identity")
                        )
                        FilterChip(
                            selected = recoveryTab == "CHANGE",
                            onClick = { recoveryTab = "CHANGE" },
                            label = {
                                Text(
                                    text = "تغییر اطلاعات هویتی",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DarkBrown,
                                selectedLabelColor = GoldLight
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("recovery_tab_identity_change")
                        )
                    }

                    if (recoveryTab == "IDENTITY") {
                        Text(
                            text = "برای بازیابی حساب پس از نصب مجدد یا تغییر گوشی (بدون نیاز به کد پیامکی)، شماره موبایل و کد ملی ثبت‌شده را وارد کنید. تمام سوابق و عضویت‌های قبلی شما روی حساب اصلی‌تان بازگردانی می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown
                        )
                        OutlinedTextField(
                            value = recoveryPhone,
                            onValueChange = {
                                recoveryPhone = it
                                recoveryResultText = null
                                recoveryIsError = false
                            },
                            label = { Text("شماره موبایل ثبت‌شده") },
                            placeholder = { Text("09123456789") },
                            singleLine = true,
                            enabled = !recoveryLoading,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recovery_phone_input")
                        )
                        OutlinedTextField(
                            value = recoveryNationalId,
                            onValueChange = { raw ->
                                recoveryNationalId = raw.filter { it.isDigit() || it in '۰'..'۹' }.take(10)
                                recoveryResultText = null
                                recoveryIsError = false
                            },
                            label = { Text("کد ملی ثبت‌شده (۱۰ رقمی)") },
                            singleLine = true,
                            enabled = !recoveryLoading,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recovery_national_id_input")
                        )

                        if (recoveryRequiresStepUp) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = GoldLight.copy(alpha = 0.28f),
                                border = BorderStroke(1.dp, GoldAccent),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "برای محافظت بیشتر، نام و نام خانوادگی ثبت‌شده در حساب کاربری را نیز وارد کنید.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            OutlinedTextField(
                                value = recoveryStepUpFullName,
                                onValueChange = { recoveryStepUpFullName = it; recoveryResultText = null },
                                label = { Text("نام و نام خانوادگی کامل ثبت‌شده") },
                                singleLine = true,
                                enabled = !recoveryLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recovery_step_up_input")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = recoverySetNewPassword,
                                onClick = { recoverySetNewPassword = !recoverySetNewPassword },
                                label = { Text("تنظیم رمز عبور جدید (اختیاری)") },
                                modifier = Modifier.testTag("recovery_set_password_toggle")
                            )
                        }

                        if (recoverySetNewPassword) {
                            OutlinedTextField(
                                value = recoveryNewPassword,
                                onValueChange = { recoveryNewPassword = it; recoveryResultText = null },
                                label = { Text("رمز عبور جدید (حداقل ۸ کاراکتر)") },
                                singleLine = true,
                                enabled = !recoveryLoading,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recovery_new_password_input")
                            )
                            OutlinedTextField(
                                value = recoveryConfirmPassword,
                                onValueChange = { recoveryConfirmPassword = it; recoveryResultText = null },
                                label = { Text("تکرار رمز عبور جدید") },
                                singleLine = true,
                                enabled = !recoveryLoading,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recovery_confirm_password_input")
                            )
                        }

                        if (recoveryRetryAfterSeconds > 0) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recovery_lockout_banner")
                            ) {
                                Text(
                                    text = "به دلیل تلاش‌های ناموفق متعدد، این بخش موقتاً مسدود شده است (حدود $recoveryRetryAfterSeconds ثانیه دیگر تلاش کنید).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (!recoveryResultText.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (recoveryIsError) MaterialTheme.colorScheme.errorContainer else TraditionalJade.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = recoveryResultText!!,
                                    color = if (recoveryIsError) MaterialTheme.colorScheme.onErrorContainer else DarkBrown,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .testTag("recovery_result_text")
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "اگر شماره موبایل یا مشخصات هویتی شما تغییر کرده است، فرم زیر را ثبت کنید تا تیم امنیت پس از تطبیق، دسترسی حساب اصلی شما را بدون ایجاد حساب تکراری منتقل کند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown
                        )
                        OutlinedTextField(
                            value = changeOldPhone,
                            onValueChange = { changeOldPhone = it; changeResultText = null },
                            label = { Text("شماره موبایل قبلی (اختیاری)") },
                            singleLine = true,
                            enabled = !changeLoading,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("identity_change_old_phone_input")
                        )
                        OutlinedTextField(
                            value = changeNewPhone,
                            onValueChange = { changeNewPhone = it; changeResultText = null },
                            label = { Text("شماره موبایل جدید (۱۱ رقمی با 09)") },
                            singleLine = true,
                            enabled = !changeLoading,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("identity_change_new_phone_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = changeFirstName,
                                onValueChange = { changeFirstName = it; changeResultText = null },
                                label = { Text("نام") },
                                singleLine = true,
                                enabled = !changeLoading,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("identity_change_first_name_input")
                            )
                            OutlinedTextField(
                                value = changeLastName,
                                onValueChange = { changeLastName = it; changeResultText = null },
                                label = { Text("نام خانوادگی") },
                                singleLine = true,
                                enabled = !changeLoading,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("identity_change_last_name_input")
                            )
                        }
                        OutlinedTextField(
                            value = changeNationalId,
                            onValueChange = { raw ->
                                changeNationalId = raw.filter { it.isDigit() || it in '۰'..'۹' }.take(10)
                                changeResultText = null
                            },
                            label = { Text("کد ملی (۱۰ رقمی)") },
                            singleLine = true,
                            enabled = !changeLoading,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("identity_change_national_id_input")
                        )
                        OutlinedTextField(
                            value = changeReason,
                            onValueChange = { changeReason = it; changeResultText = null },
                            label = { Text("علت درخواست (مثلاً تغییر شماره موبایل)") },
                            singleLine = true,
                            enabled = !changeLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("identity_change_reason_input")
                        )
                        OutlinedTextField(
                            value = changeNote,
                            onValueChange = { changeNote = it },
                            label = { Text("توضیحات تکمیلی (اختیاری)") },
                            minLines = 2,
                            enabled = !changeLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("identity_change_note_input")
                        )
                        if (!changeResultText.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (changeIsError) MaterialTheme.colorScheme.errorContainer else TraditionalJade.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = changeResultText!!,
                                    color = if (changeIsError) MaterialTheme.colorScheme.onErrorContainer else DarkBrown,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .testTag("identity_change_result_text")
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (recoveryTab == "IDENTITY") {
                    Button(
                        onClick = {
                            val normPhone = IdentityValidators.normalizeIranianMobile(recoveryPhone)
                            val normNid = IdentityValidators.normalizeNationalId(recoveryNationalId)
                            when {
                                normPhone == null -> {
                                    recoveryIsError = true
                                    recoveryResultText = "شماره موبایل معتبر ۱۱ رقمی (شروع با 09) وارد کنید."
                                }
                                !IdentityValidators.isValidIranianNationalId(normNid) -> {
                                    recoveryIsError = true
                                    recoveryResultText = "کد ملی معتبر ۱۰ رقمی وارد کنید."
                                }
                                recoverySetNewPassword && recoveryNewPassword.length < 8 -> {
                                    recoveryIsError = true
                                    recoveryResultText = "رمز عبور جدید باید حداقل ۸ کاراکتر باشد."
                                }
                                recoverySetNewPassword && recoveryNewPassword != recoveryConfirmPassword -> {
                                    recoveryIsError = true
                                    recoveryResultText = "رمز عبور جدید و تکرار آن مطابقت ندارند."
                                }
                                recoveryRequiresStepUp && recoveryStepUpFullName.trim().length < 3 -> {
                                    recoveryIsError = true
                                    recoveryResultText = "برای تکمیل تأیید امنیتی، نام و نام خانوادگی ثبت‌شده در حساب را وارد کنید."
                                }
                                !AdminAuthClient.isConfigured(overrideBaseUrl) -> {
                                    recoveryIsError = true
                                    recoveryResultText = "سرویس بازیابی هویت (admin-auth-backend) متصل نیست؛ با پشتیبانی تماس بگیرید."
                                }
                                else -> {
                                    recoveryLoading = true
                                    recoveryResultText = null
                                    recoveryIsError = false
                                    scope.launch {
                                        AdminAuthClient.verifyIdentityRecovery(
                                            phone = normPhone,
                                            nationalId = normNid,
                                            newPassword = if (recoverySetNewPassword) recoveryNewPassword else "",
                                            confirmPassword = if (recoverySetNewPassword) recoveryConfirmPassword else "",
                                            stepUpFullName = if (recoveryRequiresStepUp) recoveryStepUpFullName else "",
                                            overrideBaseUrl = overrideBaseUrl
                                        ).fold(
                                            onSuccess = { bundle ->
                                                recoveryLoading = false
                                                recoveryRequiresStepUp = false
                                                recoveryRetryAfterSeconds = 0
                                                recoveryIsError = false
                                                val restoredSession = bundle.session.copy(nationalId = "")
                                                val restoredCount = bundle.restoredSectionMemberships.size +
                                                    bundle.restoredMemberships.size +
                                                    bundle.restoredSpaceMemberships.size
                                                recoveryResultText = "حساب اصلی «${restoredSession.displayName.ifBlank { restoredSession.phone }}» با $restoredCount سابقه عضویت با موفقیت بازیابی شد."
                                                onRecoveredBundle?.invoke(bundle)
                                                showRecoveryDialog = false
                                                onAuthenticated(restoredSession)
                                            },
                                            onFailure = { err ->
                                                recoveryLoading = false
                                                recoveryIsError = true
                                                val httpErr = err as? BackendHttpException
                                                if (httpErr?.requiresStepUp == true || httpErr?.errorCode == "STEP_UP_REQUIRED") {
                                                    recoveryRequiresStepUp = true
                                                }
                                                if (httpErr != null && httpErr.retryAfterSeconds > 0) {
                                                    recoveryRetryAfterSeconds = httpErr.retryAfterSeconds
                                                }
                                                recoveryResultText = err.localizedMessage
                                                    ?: "اطلاعات واردشده با سوابق حساب تطابق نداشت."
                                            }
                                        )
                                    }
                                }
                            }
                        },
                        enabled = !recoveryLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                        modifier = Modifier.testTag("recovery_submit_button")
                    ) {
                        Text(if (recoveryLoading) "در حال تطبیق هویت..." else "تأیید هویت و بازیابی حساب")
                    }
                } else {
                    Button(
                        onClick = {
                            val normNewPhone = IdentityValidators.normalizeIranianMobile(changeNewPhone)
                            val normNid = IdentityValidators.normalizeNationalId(changeNationalId)
                            when {
                                normNewPhone == null -> {
                                    changeIsError = true
                                    changeResultText = "شماره موبایل جدید معتبر (۱۱ رقم با 09) وارد کنید."
                                }
                                changeFirstName.trim().length < 2 || changeLastName.trim().length < 2 -> {
                                    changeIsError = true
                                    changeResultText = "نام و نام خانوادگی معتبر الزامی است."
                                }
                                !IdentityValidators.isValidIranianNationalId(normNid) -> {
                                    changeIsError = true
                                    changeResultText = "کد ملی ۱۰ رقمی معتبر وارد کنید."
                                }
                                changeReason.trim().length < 3 -> {
                                    changeIsError = true
                                    changeResultText = "علت تغییر اطلاعات را کوتاه بنویسید."
                                }
                                !AdminAuthClient.isConfigured(overrideBaseUrl) -> {
                                    changeIsError = true
                                    changeResultText = "سرویس بررسی هویت متصل نیست."
                                }
                                else -> {
                                    changeLoading = true
                                    changeResultText = null
                                    changeIsError = false
                                    scope.launch {
                                        AdminAuthClient.submitIdentityChangeRequest(
                                            oldPhone = changeOldPhone.trim(),
                                            newPhone = normNewPhone,
                                            firstName = changeFirstName.trim(),
                                            lastName = changeLastName.trim(),
                                            nationalId = normNid,
                                            reason = changeReason.trim(),
                                            note = changeNote.trim(),
                                            overrideBaseUrl = overrideBaseUrl
                                        ).fold(
                                            onSuccess = { item ->
                                                changeLoading = false
                                                changeIsError = false
                                                changeResultText = "درخواست بررسی تغییر اطلاعات هویتی با کد پیگیری ${item.id} ثبت شد. پس از تأیید مدیریت، حساب اصلی شما منتقل خواهد شد."
                                            },
                                            onFailure = { err ->
                                                changeLoading = false
                                                changeIsError = true
                                                changeResultText = err.localizedMessage ?: "ثبت درخواست ناموفق بود."
                                            }
                                        )
                                    }
                                }
                            }
                        },
                        enabled = !changeLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                        modifier = Modifier.testTag("identity_change_submit_button")
                    ) {
                        Text(if (changeLoading) "در حال ثبت..." else "ثبت درخواست تغییر هویت")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRecoveryDialog = false },
                    enabled = !recoveryLoading && !changeLoading
                ) {
                    Text("بستن", color = DeepGold)
                }
            }
        )
    }
}
