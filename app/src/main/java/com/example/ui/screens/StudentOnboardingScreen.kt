package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PortalAuthSession
import com.example.data.model.StudentOnboardingData
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.ContemporaryTeal
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

private enum class StudentWizardStep(val stepOrder: Int, val titleFa: String) {
    WELCOME(1, "خوشامدگویی دانش‌آموزی"),
    IDENTITY(2, "نام و نام خانوادگی"),
    GRADE(3, "پایه تحصیلی"),
    SCHOOL(4, "نام مدرسه"),
    MUSIC_FAMILIARITY(5, "آشنایی با موسیقی"),
    SPECIALTY_BRANCH(6, "ساز تخصصی و مسیر گروه‌نوازی"),
    NO_MUSIC_OFFER(6, "آشنایی با MOK و تمایل به یادگیری"),
    CONTACT_AND_AMBASSADOR(7, "شماره تماس و سفیر مدرسه"),
    SUMMARY(8, "ثبت نهایی و خلاصه وضعیت")
}

private fun normalizeStudentDigits(input: String): String = input.map { ch ->
    when (ch) {
        in '۰'..'۹' -> ('0' + (ch - '۰'))
        in '٠'..'٩' -> ('0' + (ch - '٠'))
        else -> ch
    }
}.joinToString("").trim()

private fun isValidIranMobile(raw: String): Boolean {
    val normalized = normalizeStudentDigits(raw)
    return Regex("^09\\d{9}$").matches(normalized)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentOnboardingScreen(
    portalSession: PortalAuthSession = PortalAuthSession(),
    onSubmitOnboarding: (data: StudentOnboardingData, isPartial: Boolean, onComplete: () -> Unit) -> Unit,
    onOpenBand: () -> Unit = {},
    onOpenArcMusic: () -> Unit = {},
    onOpenClubs: () -> Unit = {},
    onOpenMusicEducation: () -> Unit = {},
    onOpenAmbassadorPortal: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onNavigateBack: () -> Unit = {}
) {
    val meta = portalSession.profileMeta
    var stepName by rememberSaveable { mutableStateOf(StudentWizardStep.WELCOME.name) }
    val currentStep = StudentWizardStep.entries.firstOrNull { it.name == stepName } ?: StudentWizardStep.WELCOME

    var firstName by rememberSaveable(portalSession.userId) {
        mutableStateOf(portalSession.firstName)
    }
    var lastName by rememberSaveable(portalSession.userId) {
        mutableStateOf(portalSession.lastName)
    }
    var gradeLevel by rememberSaveable(portalSession.userId) {
        mutableStateOf(meta["student_grade"].orEmpty())
    }
    var schoolName by rememberSaveable(portalSession.userId) {
        mutableStateOf(meta["student_school"].orEmpty())
    }
    var knowsMusic by rememberSaveable(portalSession.userId) {
        mutableStateOf<Boolean?>(
            when (meta["student_knows_music"]) {
                "YES" -> true
                "NO" -> false
                else -> null
            }
        )
    }
    var specialtyInstrument by rememberSaveable(portalSession.userId) {
        mutableStateOf(meta["student_instrument"].orEmpty().ifBlank { portalSession.primaryInstrument })
    }
    var wantsToLearn by rememberSaveable(portalSession.userId) {
        mutableStateOf<Boolean?>(
            when (meta["student_wants_to_learn"]) {
                "YES" -> true
                "NO" -> false
                else -> null
            }
        )
    }
    var phone by rememberSaveable(portalSession.userId) {
        mutableStateOf(meta["student_phone"].orEmpty().ifBlank { portalSession.phone })
    }
    var wantsAmbassador by rememberSaveable(portalSession.userId) {
        mutableStateOf<Boolean?>(
            when (meta["student_ambassador_interest"]) {
                "YES" -> true
                "NO" -> false
                else -> null
            }
        )
    }
    var stepError by remember { mutableStateOf<String?>(null) }

    val previousStep: () -> StudentWizardStep? = {
        when (currentStep) {
            StudentWizardStep.WELCOME -> null
            StudentWizardStep.IDENTITY -> StudentWizardStep.WELCOME
            StudentWizardStep.GRADE -> StudentWizardStep.IDENTITY
            StudentWizardStep.SCHOOL -> StudentWizardStep.GRADE
            StudentWizardStep.MUSIC_FAMILIARITY -> StudentWizardStep.SCHOOL
            StudentWizardStep.SPECIALTY_BRANCH -> StudentWizardStep.MUSIC_FAMILIARITY
            StudentWizardStep.NO_MUSIC_OFFER -> StudentWizardStep.MUSIC_FAMILIARITY
            StudentWizardStep.CONTACT_AND_AMBASSADOR ->
                if (knowsMusic == true) StudentWizardStep.SPECIALTY_BRANCH else StudentWizardStep.NO_MUSIC_OFFER
            StudentWizardStep.SUMMARY -> StudentWizardStep.CONTACT_AND_AMBASSADOR
        }
    }

    BackHandler(enabled = currentStep != StudentWizardStep.WELCOME) {
        stepError = null
        val prev = previousStep()
        if (prev != null) {
            stepName = prev.name
        } else {
            onNavigateBack()
        }
    }

    val totalSteps = 8
    val progress = (currentStep.stepOrder.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f)
    val buildPayload = {
        StudentOnboardingData(
            firstName = firstName.trim(),
            lastName = lastName.trim(),
            gradeLevel = gradeLevel.trim(),
            schoolName = schoolName.trim(),
            knowsMusic = knowsMusic,
            specialtyInstrument = specialtyInstrument.trim(),
            wantsToLearn = wantsToLearn,
            phone = normalizeStudentDigits(phone),
            wantsAmbassador = wantsAmbassador
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback()),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("student_onboarding_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                BetmoSectionHeroCard(
                    accentColor = TraditionalJade,
                    backgroundImageRes = R.drawable.img_hero_music_world
                ) {
                    BetmoAccentBadge(text = "مسیر هوشمند دانش‌آموزی MOK", accentColor = TraditionalJade)
                    MokText(
                        text = "ثبت‌نام هوشمند و مرحله‌ای دانش‌آموزان",
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "مرحله ${currentStep.stepOrder} از $totalSteps — ${currentStep.titleFa}",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmWhite.copy(alpha = 0.92f)
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        color = GoldAccent,
                        trackColor = WarmWhite.copy(alpha = 0.25f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .testTag("student_wiz_progress")
                    )
                }
            }

            if (currentStep != StudentWizardStep.WELCOME) {
                item {
                    OutlinedButton(
                        onClick = {
                            stepError = null
                            previousStep()?.let { stepName = it.name } ?: onNavigateBack()
                        },
                        border = BorderStroke(1.dp, DeepGold),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("student_wiz_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "مرحله قبل", tint = DarkBrown)
                        Spacer(Modifier.width(6.dp))
                        MokText("مرحله قبل (ویرایش پاسخ)", color = TextPrimary, fontWeight = FontWeight.Normal)
                    }
                }
            }

            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (currentStep) {
                            StudentWizardStep.WELCOME -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.School, contentDescription = null, tint = TraditionalJade)
                                    MokText(
                                        text = "به خانواده دانش‌آموزی موسیقی کرمانشاه خوش آمدید",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                                MokText(
                                    text = "این مسیر کوتاه با توجه به سطح آشنایی شما با موسیقی، بهترین بخش‌های MOK (گروه‌نوازی، ARC MUSIC، آموزش پایه یا باشگاه‌های شنیداری) را پیشنهاد می‌دهد و امکان مشارکت به عنوان سفیر مدرسه را فراهم می‌کند.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                                LuxuryGoldButton(
                                    onClick = {
                                        stepError = null
                                        stepName = StudentWizardStep.IDENTITY.name
                                    },
                                    darkStyle = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_wiz_start_btn")
                                ) {
                                    MokText("شروع ثبت‌نام هوشمند", fontWeight = FontWeight.Normal, color = TextPrimary)
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = LuxuryBlack)
                                }
                            }

                            StudentWizardStep.IDENTITY -> {
                                MokText(
                                    text = "نام و نام خانوادگی دانش‌آموز",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                OutlinedTextField(
                                    value = firstName,
                                    onValueChange = { firstName = it; stepError = null },
                                    label = { MokText("نام") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_wiz_first_name")
                                )
                                OutlinedTextField(
                                    value = lastName,
                                    onValueChange = { lastName = it; stepError = null },
                                    label = { MokText("نام خانوادگی") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_wiz_last_name")
                                )
                                LuxuryGoldButton(
                                    onClick = {
                                        if (firstName.trim().length < 2 || lastName.trim().length < 2) {
                                            stepError = "لطفاً نام و نام خانوادگی را به‌صورت کامل وارد کنید."
                                        } else {
                                            stepError = null
                                            stepName = StudentWizardStep.GRADE.name
                                        }
                                    },
                                    darkStyle = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_wiz_next_identity")
                                ) {
                                    MokText("ادامه به پایه تحصیلی", fontWeight = FontWeight.Normal)
                                }
                            }

                            StudentWizardStep.GRADE -> {
                                MokText(
                                    text = "پایه و مقطع تحصیلی خود را انتخاب یا وارد کنید",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                val presetGrades = listOf(
                                    "ابتدایی",
                                    "هفتم",
                                    "هشتم",
                                    "نهم",
                                    "دهم",
                                    "یازدهم",
                                    "دوازدهم",
                                    "هنرستان موسیقی"
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    presetGrades.forEach { preset ->
                                        FilterChip(
                                            selected = gradeLevel == preset,
                                            onClick = { gradeLevel = preset; stepError = null },
                                            label = { MokText(preset) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MokDeepNavy,
                                                selectedLabelColor = GoldLight
                                            ),
                                            modifier = Modifier.testTag("student_wiz_grade_$preset")
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = gradeLevel,
                                    onValueChange = { gradeLevel = it; stepError = null },
                                    label = { MokText("یا وارد کردن دقیق پایه تحصیلی") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_wiz_grade_input")
                                )
                                LuxuryGoldButton(
                                    onClick = {
                                        if (gradeLevel.trim().isBlank()) {
                                            stepError = "انتخاب یا وارد کردن پایه تحصیلی الزامی است."
                                        } else {
                                            stepError = null
                                            stepName = StudentWizardStep.SCHOOL.name
                                        }
                                    },
                                    darkStyle = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_wiz_next_grade")
                                ) {
                                    MokText("ادامه به نام مدرسه", fontWeight = FontWeight.Normal)
                                }
                            }

                            StudentWizardStep.SCHOOL -> {
                                MokText(
                                    text = "نام مدرسه یا هنرستان محل تحصیل",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                OutlinedTextField(
                                    value = schoolName,
                                    onValueChange = { schoolName = it; stepError = null },
                                    label = { MokText("نام مدرسه / کانون دانش‌آموزی") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_wiz_school_input")
                                )
                                LuxuryGoldButton(
                                    onClick = {
                                        if (schoolName.trim().length < 2) {
                                            stepError = "لطفاً نام مدرسه را وارد کنید."
                                        } else {
                                            stepError = null
                                            stepName = StudentWizardStep.MUSIC_FAMILIARITY.name
                                        }
                                    },
                                    darkStyle = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_wiz_next_school")
                                ) {
                                    MokText("ادامه", fontWeight = FontWeight.Normal)
                                }
                            }

                            StudentWizardStep.MUSIC_FAMILIARITY -> {
                                MokText(
                                    text = "آیا تا کنون با موسیقی آشنایی داشته‌اید یا سازی می‌نوازید؟",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                MokText(
                                    text = "پاسخ شما مسیر پیشنهادی MOK را به‌صورت هوشمند تنظیم می‌کند.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DeepGold
                                )
                                LuxuryGoldButton(
                                    onClick = {
                                        knowsMusic = true
                                        wantsToLearn = true
                                        stepError = null
                                        stepName = StudentWizardStep.SPECIALTY_BRANCH.name
                                    },
                                    darkStyle = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_wiz_knows_yes")
                                ) {
                                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = GoldLight)
                                    Spacer(Modifier.width(8.dp))
                                    MokText("بله، آشنایی دارم یا ساز می‌نوازم", fontWeight = FontWeight.Normal)
                                }
                                OutlinedButton(
                                    onClick = {
                                        knowsMusic = false
                                        stepError = null
                                        stepName = StudentWizardStep.NO_MUSIC_OFFER.name
                                    },
                                    border = BorderStroke(1.3.dp, ClassicalNavy),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("student_wiz_knows_no")
                                ) {
                                    MokText("خیر، تجربه قبلی ندارم", color = ClassicalNavy, fontWeight = FontWeight.Normal)
                                }
                            }

                            StudentWizardStep.SPECIALTY_BRANCH -> {
                                MokText(
                                    text = "ساز تخصصی یا رشته موسیقی شما چیست؟",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                val instruments = listOf(
                                    "پیانو",
                                    "ویولن",
                                    "تار و سه‌تار",
                                    "سنتور",
                                    "گیتار",
                                    "دف و تنبک",
                                    "تنبور",
                                    "آواز"
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    instruments.forEach { inst ->
                                        FilterChip(
                                            selected = specialtyInstrument == inst,
                                            onClick = { specialtyInstrument = inst; stepError = null },
                                            label = { MokText(inst) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MokDeepNavy,
                                                selectedLabelColor = GoldLight
                                            ),
                                            modifier = Modifier.testTag("student_wiz_inst_$inst")
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = specialtyInstrument,
                                    onValueChange = { specialtyInstrument = it; stepError = null },
                                    label = { MokText("نام ساز یا گرایش تخصصی") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_wiz_instrument_input")
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MokDeepNavy.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, ClassicalNavy.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_wiz_band_arc_suggestion")
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MokText(
                                            text = "پیشنهاد اختصاصی MOK برای شما:",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ClassicalNavy,
                                            fontWeight = FontWeight.Normal
                                        )
                                        MokText(
                                            text = "بر اساس آشنایی شما با موسیقی، عضویت در «گروه‌نوازی (Band)» و برنامه «ARC MUSIC» به شما پیشنهاد می‌شود.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary
                                        )
                                    }
                                }
                                LuxuryGoldButton(
                                    onClick = {
                                        if (specialtyInstrument.trim().isBlank()) {
                                            stepError = "لطفاً ساز یا رشته مورد علاقه خود را انتخاب یا وارد کنید."
                                        } else {
                                            stepError = null
                                            stepName = StudentWizardStep.CONTACT_AND_AMBASSADOR.name
                                        }
                                    },
                                    darkStyle = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_wiz_next_specialty")
                                ) {
                                    MokText("ادامه به شماره تماس و سفیر مدرسه", fontWeight = FontWeight.Normal)
                                }
                            }

                            StudentWizardStep.NO_MUSIC_OFFER -> {
                                MokText(
                                    text = "آشنایی با MOK و دعوت به یادگیری موسیقی",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                MokText(
                                    text = "در MOK می‌توانید بدون پیش‌زمینه قبلی، آموزش اصولی ساز و آواز را با مربیان تأییدشده آغاز کنید یا همین الان به «باشگاه‌ها» بروید و به تولیدات موسیقی کرمانشاه گوش بسپارید.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                                LuxuryGoldButton(
                                    onClick = {
                                        wantsToLearn = true
                                        stepError = null
                                        stepName = StudentWizardStep.CONTACT_AND_AMBASSADOR.name
                                    },
                                    darkStyle = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_wiz_learn_yes")
                                ) {
                                    Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = LuxuryBlack)
                                    Spacer(Modifier.width(8.dp))
                                    MokText("بله، تمایل به یادگیری موسیقی دارم", fontWeight = FontWeight.Normal, color = TextPrimary)
                                }
                                OutlinedButton(
                                    onClick = {
                                        wantsToLearn = false
                                        stepError = null
                                        onSubmitOnboarding(buildPayload(), true) {
                                            onOpenClubs()
                                        }
                                    },
                                    border = BorderStroke(1.3.dp, ContemporaryTeal),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ContemporaryTeal),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("student_wiz_partial_clubs_btn")
                                ) {
                                    Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = ContemporaryTeal)
                                    Spacer(Modifier.width(8.dp))
                                    MokText("فعلاً خیر؛ ذخیره موقت و ورود به باشگاه‌ها", fontWeight = FontWeight.Normal)
                                }
                            }

                            StudentWizardStep.CONTACT_AND_AMBASSADOR -> {
                                MokText(
                                    text = "شماره تماس و علاقه‌مندی به سفیر مدرسه",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = { phone = it; stepError = null },
                                    label = { MokText("شماره موبایل معتبر (مثال: 09181234567)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_wiz_phone_input")
                                )
                                MokText(
                                    text = "آیا علاقه‌مندید نماینده یا «سفیر موسیقی مدرسه» خود در شبکه MOK باشید؟",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = wantsAmbassador == true,
                                        onClick = { wantsAmbassador = true; stepError = null },
                                        label = { MokText("بله، سفیر مدرسه") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MokDeepNavy,
                                            selectedLabelColor = GoldLight
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("student_wiz_ambassador_yes")
                                    )
                                    FilterChip(
                                        selected = wantsAmbassador == false,
                                        onClick = { wantsAmbassador = false; stepError = null },
                                        label = { MokText("خیر، دانش‌آموز") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = DarkBrown,
                                            selectedLabelColor = GoldLight
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("student_wiz_ambassador_no")
                                    )
                                }
                                LuxuryGoldButton(
                                    onClick = {
                                        when {
                                            !isValidIranMobile(phone) ->
                                                stepError = "لطفاً شماره موبایل ۱۱ رقمی معتبر با شروع 09 وارد کنید."
                                            wantsAmbassador == null ->
                                                stepError = "لطفاً گزینه علاقه‌مندی به سفیر مدرسه را انتخاب کنید."
                                            else -> {
                                                stepError = null
                                                onSubmitOnboarding(buildPayload(), false) {
                                                    stepName = StudentWizardStep.SUMMARY.name
                                                }
                                            }
                                        }
                                    },
                                    darkStyle = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_wiz_submit_btn")
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = LuxuryBlack)
                                    Spacer(Modifier.width(8.dp))
                                    MokText("تکمیل و ثبت نهایی اطلاعات", fontWeight = FontWeight.Normal, color = TextPrimary)
                                }
                            }

                            StudentWizardStep.SUMMARY -> {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = TraditionalJade.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, TraditionalJade),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_wiz_summary_card")
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MokText(
                                            text = "ثبت‌نام هوشمند شما با موفقیت ذخیره شد",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TraditionalJade,
                                            fontWeight = FontWeight.Normal
                                        )
                                        MokText("نام دانش‌آموز: ${firstName.trim()} ${lastName.trim()}", color = TextPrimary)
                                        MokText("پایه: ${gradeLevel.trim()} | مدرسه: ${schoolName.trim()}", color = TextPrimary)
                                        if (specialtyInstrument.isNotBlank()) {
                                            MokText("ساز / علاقه تخصصی: $specialtyInstrument", color = TextPrimary)
                                        }
                                        MokText("شماره تماس: ${normalizeStudentDigits(phone)}", color = TextPrimary)
                                    }
                                }

                                if (knowsMusic == true) {
                                    LuxuryGoldButton(
                                        onClick = onOpenBand,
                                        darkStyle = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("student_wiz_summary_band_btn")
                                    ) {
                                        Icon(Icons.Default.Groups, contentDescription = null, tint = GoldLight)
                                        Spacer(Modifier.width(6.dp))
                                        MokText("مشاهده گروه‌نوازی (Band)", fontWeight = FontWeight.Normal)
                                    }
                                    OutlinedButton(
                                        onClick = onOpenArcMusic,
                                        border = BorderStroke(1.2.dp, ClassicalNavy),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("student_wiz_summary_arc_btn")
                                    ) {
                                        MokText("ورود به ARC MUSIC", color = ClassicalNavy, fontWeight = FontWeight.Normal)
                                    }
                                } else if (wantsToLearn == true) {
                                    LuxuryGoldButton(
                                        onClick = onOpenMusicEducation,
                                        darkStyle = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("student_wiz_summary_edu_btn")
                                    ) {
                                        Icon(Icons.Default.School, contentDescription = null, tint = GoldLight)
                                        Spacer(Modifier.width(6.dp))
                                        MokText("شروع از بخش آموزش موسیقی", fontWeight = FontWeight.Normal)
                                    }
                                }

                                if (wantsAmbassador == true) {
                                    LuxuryGoldButton(
                                        onClick = onOpenAmbassadorPortal,
                                        darkStyle = false,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("student_wiz_summary_ambassador_btn")
                                    ) {
                                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = LuxuryBlack)
                                        Spacer(Modifier.width(6.dp))
                                        MokText("ادامه در پورتال سفیران مدرسه", fontWeight = FontWeight.Normal, color = TextPrimary)
                                    }
                                }

                                OutlinedButton(
                                    onClick = onOpenProfile,
                                    border = BorderStroke(1.dp, DeepGold),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("student_wiz_summary_profile_btn")
                                ) {
                                    MokText("بازگشت به پروفایل کاربری", color = TextPrimary, fontWeight = FontWeight.Normal)
                                }
                            }
                        }

                        if (!stepError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ErrorRed.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, ErrorRed),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("student_wiz_error")
                            ) {
                                MokText(
                                    text = stepError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ErrorRed,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
