package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PortalAuthSession
import com.example.data.model.SmartAccessEngine
import com.example.data.model.SmartAccessSection
import com.example.data.model.SmartMembershipCategory
import com.example.data.model.SmartMembershipDemographics
import com.example.data.model.SmartMembershipSubmission
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

private enum class SmartProfilePhase(val order: Int, val labelFa: String) {
    CATEGORY(1, "انتخاب تشکل"),
    PERSONAL_INFO(2, "اطلاعات فردی"),
    QUESTIONNAIRE(3, "پرسشنامه هوشمند"),
    RESULTS(4, "دسترسی‌های فعال‌شده شما")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartMembershipScreen(
    portalSession: PortalAuthSession = PortalAuthSession(),
    savedSubmission: SmartMembershipSubmission? = null,
    initialCategoryKey: String? = null,
    startOnResults: Boolean = false,
    onSubmitSmartMembership: (
        submission: SmartMembershipSubmission,
        onSaved: (SmartMembershipSubmission) -> Unit
    ) -> Unit,
    onOpenSection: (SmartAccessSection) -> Unit,
    onOpenLegacyStudentQuestionnaire: (() -> Unit)? = null,
    onNavigateBack: () -> Unit = {}
) {
    val reduceMotion = LocalReduceMotion.current
    val initialCategory = remember(initialCategoryKey, savedSubmission?.category) {
        SmartMembershipCategory.fromKey(initialCategoryKey)
            ?: savedSubmission?.category
            ?: SmartMembershipCategory.STUDENT
    }
    val initialPhase = remember(initialCategoryKey, startOnResults, savedSubmission) {
        when {
            startOnResults && savedSubmission != null -> SmartProfilePhase.RESULTS
            SmartMembershipCategory.fromKey(initialCategoryKey) != null -> SmartProfilePhase.PERSONAL_INFO
            else -> SmartProfilePhase.CATEGORY
        }
    }

    var phaseName by rememberSaveable { mutableStateOf(initialPhase.name) }
    val currentPhase = SmartProfilePhase.entries.firstOrNull { it.name == phaseName } ?: SmartProfilePhase.CATEGORY

    var selectedCategoryKey by rememberSaveable { mutableStateOf(initialCategory.key) }
    val selectedCategory = SmartMembershipCategory.fromKey(selectedCategoryKey) ?: SmartMembershipCategory.STUDENT

    val seedDemo = savedSubmission?.demographics
    var firstName by rememberSaveable(portalSession.userId, savedSubmission?.submittedAtEpochMs) {
        mutableStateOf(seedDemo?.firstName?.ifBlank { portalSession.firstName } ?: portalSession.firstName)
    }
    var lastName by rememberSaveable(portalSession.userId, savedSubmission?.submittedAtEpochMs) {
        mutableStateOf(seedDemo?.lastName?.ifBlank { portalSession.lastName } ?: portalSession.lastName)
    }
    var phone by rememberSaveable(portalSession.userId, savedSubmission?.submittedAtEpochMs) {
        mutableStateOf(seedDemo?.phone?.ifBlank { portalSession.phone } ?: portalSession.phone)
    }
    var age by rememberSaveable(portalSession.userId, savedSubmission?.submittedAtEpochMs) {
        mutableStateOf(seedDemo?.age.orEmpty())
    }
    var gender by rememberSaveable(portalSession.userId, savedSubmission?.submittedAtEpochMs) {
        mutableStateOf(seedDemo?.gender.orEmpty())
    }
    var schoolGrade by rememberSaveable(portalSession.userId, savedSubmission?.submittedAtEpochMs) {
        mutableStateOf(seedDemo?.schoolGrade?.ifBlank { portalSession.profileMeta["student_grade"].orEmpty() }.orEmpty())
    }
    var degreeLevel by rememberSaveable(portalSession.userId, savedSubmission?.submittedAtEpochMs) {
        mutableStateOf(seedDemo?.degreeLevel.orEmpty())
    }
    var studyMajor by rememberSaveable(portalSession.userId, savedSubmission?.submittedAtEpochMs) {
        mutableStateOf(seedDemo?.studyMajor.orEmpty())
    }
    var universityName by rememberSaveable(portalSession.userId, savedSubmission?.submittedAtEpochMs) {
        mutableStateOf(seedDemo?.universityName.orEmpty())
    }
    var educationLevel by rememberSaveable(portalSession.userId, savedSubmission?.submittedAtEpochMs) {
        mutableStateOf(seedDemo?.educationLevel.orEmpty())
    }

    val answersMap = remember(portalSession.userId, savedSubmission?.submittedAtEpochMs) {
        mutableStateMapOf<String, Boolean>().apply {
            savedSubmission?.answers?.forEach { (k, v) -> put(k, v) }
        }
    }
    var instrumentName by rememberSaveable(portalSession.userId, savedSubmission?.submittedAtEpochMs) {
        mutableStateOf(savedSubmission?.instrumentName?.ifBlank { portalSession.primaryInstrument } ?: portalSession.primaryInstrument)
    }
    var musicStyle by rememberSaveable(portalSession.userId, savedSubmission?.submittedAtEpochMs) {
        mutableStateOf(savedSubmission?.musicStyle.orEmpty())
    }

    var questionIndex by rememberSaveable { mutableIntStateOf(0) }
    var formError by remember { mutableStateOf<String?>(null) }
    var activeResultSubmission by remember(savedSubmission) { mutableStateOf(savedSubmission) }

    val liveEvaluation = remember(answersMap.toMap()) {
        SmartAccessEngine.evaluate(answersMap.toMap())
    }

    val currentDemographics = SmartMembershipDemographics(
        firstName = firstName,
        lastName = lastName,
        phone = phone,
        age = age,
        gender = gender,
        schoolGrade = schoolGrade,
        degreeLevel = degreeLevel,
        studyMajor = studyMajor,
        universityName = universityName,
        educationLevel = educationLevel
    )

    val totalQuestions = SmartAccessEngine.questions.size
    val targetProgress = when (currentPhase) {
        SmartProfilePhase.CATEGORY -> 0.12f
        SmartProfilePhase.PERSONAL_INFO -> 0.28f
        SmartProfilePhase.QUESTIONNAIRE -> 0.30f + ((questionIndex + 1).toFloat() / totalQuestions.toFloat()) * 0.62f
        SmartProfilePhase.RESULTS -> 1f
    }.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 280),
        label = "smart_progress"
    )

    val goBackStep: () -> Unit = {
        formError = null
        when (currentPhase) {
            SmartProfilePhase.CATEGORY -> onNavigateBack()
            SmartProfilePhase.PERSONAL_INFO -> phaseName = SmartProfilePhase.CATEGORY.name
            SmartProfilePhase.QUESTIONNAIRE -> {
                if (questionIndex > 0) {
                    questionIndex -= 1
                } else {
                    phaseName = SmartProfilePhase.PERSONAL_INFO.name
                }
            }
            SmartProfilePhase.RESULTS -> {
                questionIndex = totalQuestions - 1
                phaseName = SmartProfilePhase.QUESTIONNAIRE.name
            }
        }
    }

    BackHandler(enabled = currentPhase != SmartProfilePhase.CATEGORY) {
        goBackStep()
    }

    val accent = categoryAccentColor(selectedCategory)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(com.example.ui.theme.mokScreenBackgroundFallback()),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("smart_membership_screen"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    BetmoSectionHeroCard(
                        accentColor = accent,
                        backgroundImageRes = R.drawable.img_hero_music_world
                    ) {
                        BetmoAccentBadge(text = "سیستم هوشمند عضویت و ارزیابی MOK", accentColor = accent)
                        MokText(
                            text = "پروفایل هوشمند عضویت در تشکل‌های MOK",
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldLight,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.testTag("smart_profile_main_title")
                        )
                        MokText(
                            text = "گام ${currentPhase.order} از ۴ — ${currentPhase.labelFa}" +
                                if (currentPhase == SmartProfilePhase.QUESTIONNAIRE) " (پرسش ${questionIndex + 1} از $totalQuestions)" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmWhite.copy(alpha = 0.92f),
                            modifier = Modifier.testTag("smart_profile_step_subtitle")
                        )
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            color = GoldAccent,
                            trackColor = WarmWhite.copy(alpha = 0.25f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .testTag("smart_profile_progress_bar")
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SmartProfilePhase.entries.forEach { phase ->
                                val isActive = phase == currentPhase
                                val isDone = phase.order < currentPhase.order
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = when {
                                        isActive -> GoldAccent
                                        isDone -> WarmWhite.copy(alpha = 0.24f)
                                        else -> WarmWhite.copy(alpha = 0.10f)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    MokText(
                                        text = "${phase.order}. ${phase.labelFa}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isActive) LuxuryBlack else WarmWhite,
                                        fontWeight = if (isActive) FontWeight.Normal else FontWeight.Normal,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (currentPhase != SmartProfilePhase.CATEGORY) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = goBackStep,
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("smart_profile_back_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "مرحله قبل", tint = DarkBrown)
                                Spacer(Modifier.width(6.dp))
                                MokText("مرحله قبل", color = TextPrimary, fontWeight = FontWeight.Normal)
                            }
                            if (currentPhase == SmartProfilePhase.QUESTIONNAIRE) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = accent.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                                    modifier = Modifier.testTag("smart_live_unlocked_badge")
                                ) {
                                    MokText(
                                        text = "دسترسی‌های فعال: ${liveEvaluation.activatedSections.size} بخش",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accent,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    AnimatedContent(
                        targetState = Pair(currentPhase, questionIndex),
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                            }
                        },
                        label = "smart_membership_phase_transition"
                    ) { (phase, qIdx) ->
                        when (phase) {
                            SmartProfilePhase.CATEGORY -> {
                                CategorySelectionCard(
                                    selectedCategory = selectedCategory,
                                    onSelectCategory = { cat ->
                                        selectedCategoryKey = cat.key
                                        formError = null
                                    },
                                    onContinue = {
                                        formError = null
                                        phaseName = SmartProfilePhase.PERSONAL_INFO.name
                                    },
                                    onOpenLegacyStudentQuestionnaire = onOpenLegacyStudentQuestionnaire,
                                    hasSavedResults = activeResultSubmission != null,
                                    onOpenSavedResults = { phaseName = SmartProfilePhase.RESULTS.name }
                                )
                            }

                            SmartProfilePhase.PERSONAL_INFO -> {
                                PersonalInfoFormCard(
                                    category = selectedCategory,
                                    firstName = firstName,
                                    onFirstNameChange = { firstName = it; formError = null },
                                    lastName = lastName,
                                    onLastNameChange = { lastName = it; formError = null },
                                    phone = phone,
                                    onPhoneChange = { phone = it; formError = null },
                                    age = age,
                                    onAgeChange = { age = it; formError = null },
                                    gender = gender,
                                    onGenderChange = { gender = it; formError = null },
                                    schoolGrade = schoolGrade,
                                    onSchoolGradeChange = { schoolGrade = it; formError = null },
                                    degreeLevel = degreeLevel,
                                    onDegreeLevelChange = { degreeLevel = it; formError = null },
                                    studyMajor = studyMajor,
                                    onStudyMajorChange = { studyMajor = it; formError = null },
                                    universityName = universityName,
                                    onUniversityNameChange = { universityName = it; formError = null },
                                    educationLevel = educationLevel,
                                    onEducationLevelChange = { educationLevel = it; formError = null },
                                    formError = formError,
                                    onContinueToQuestionnaire = {
                                        val err = currentDemographics.validateForCategory(selectedCategory)
                                        if (err != null) {
                                            formError = err
                                        } else {
                                            formError = null
                                            questionIndex = 0
                                            phaseName = SmartProfilePhase.QUESTIONNAIRE.name
                                        }
                                    }
                                )
                            }

                            SmartProfilePhase.QUESTIONNAIRE -> {
                                val question = SmartAccessEngine.questions[qIdx.coerceIn(0, totalQuestions - 1)]
                                SmartQuestionStepCard(
                                    category = selectedCategory,
                                    questionIndex = qIdx,
                                    totalQuestions = totalQuestions,
                                    question = question,
                                    selectedBooleanAnswer = answersMap[question.key],
                                    instrumentName = instrumentName,
                                    musicStyle = musicStyle,
                                    onSelectBoolean = { value ->
                                        answersMap[question.key] = value
                                        formError = null
                                    },
                                    onInstrumentChange = { instrumentName = it; formError = null },
                                    onMusicStyleChange = { musicStyle = it; formError = null },
                                    onJumpToQuestion = { targetIdx ->
                                        formError = null
                                        questionIndex = targetIdx.coerceIn(0, totalQuestions - 1)
                                    },
                                    answeredKeys = answersMap.keys,
                                    formError = formError,
                                    onNextOrSubmit = {
                                        if (!question.isTextInput && answersMap[question.key] == null) {
                                            formError = "لطفاً یکی از گزینه‌های «بله» یا «خیر» را انتخاب کنید."
                                            return@SmartQuestionStepCard
                                        }
                                        formError = null
                                        if (qIdx < totalQuestions - 1) {
                                            questionIndex = qIdx + 1
                                        } else {
                                            val missingQuestion = SmartAccessEngine.questions.firstOrNull {
                                                !it.isTextInput && answersMap[it.key] == null
                                            }
                                            if (missingQuestion != null) {
                                                formError = "لطفاً به سوال ${missingQuestion.number} پاسخ دهید."
                                                questionIndex = missingQuestion.number - 1
                                                return@SmartQuestionStepCard
                                            }
                                            val demoErr = currentDemographics.validateForCategory(selectedCategory)
                                            if (demoErr != null) {
                                                formError = demoErr
                                                phaseName = SmartProfilePhase.PERSONAL_INFO.name
                                                return@SmartQuestionStepCard
                                            }
                                            val snapshotAnswers = answersMap.toMap()
                                            val eval = SmartAccessEngine.evaluate(snapshotAnswers)
                                            val payload = SmartMembershipSubmission(
                                                userId = portalSession.userId,
                                                category = selectedCategory,
                                                demographics = currentDemographics,
                                                answers = snapshotAnswers,
                                                instrumentName = instrumentName.trim(),
                                                musicStyle = musicStyle.trim(),
                                                activatedSections = eval.activatedSections,
                                                membershipStatus = "ACTIVE"
                                            )
                                            onSubmitSmartMembership(payload) { saved ->
                                                activeResultSubmission = saved
                                                phaseName = SmartProfilePhase.RESULTS.name
                                            }
                                        }
                                    }
                                )
                            }

                            SmartProfilePhase.RESULTS -> {
                                val resolved = activeResultSubmission ?: SmartMembershipSubmission(
                                    userId = portalSession.userId,
                                    category = selectedCategory,
                                    demographics = currentDemographics,
                                    answers = answersMap.toMap(),
                                    instrumentName = instrumentName.trim(),
                                    musicStyle = musicStyle.trim(),
                                    activatedSections = liveEvaluation.activatedSections,
                                    membershipStatus = "ACTIVE"
                                )
                                SmartMembershipResultsSection(
                                    submission = resolved,
                                    evaluation = SmartAccessEngine.evaluate(resolved.answers),
                                    onOpenSection = onOpenSection,
                                    onEditAnswers = {
                                        questionIndex = 0
                                        formError = null
                                        phaseName = SmartProfilePhase.QUESTIONNAIRE.name
                                    },
                                    onEditCategoryOrInfo = {
                                        formError = null
                                        phaseName = SmartProfilePhase.PERSONAL_INFO.name
                                    }
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }
}

@Composable
private fun CategorySelectionCard(
    selectedCategory: SmartMembershipCategory,
    onSelectCategory: (SmartMembershipCategory) -> Unit,
    onContinue: () -> Unit,
    onOpenLegacyStudentQuestionnaire: (() -> Unit)?,
    hasSavedResults: Boolean,
    onOpenSavedResults: () -> Unit
) {
    BetmoLuxuryGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("smart_category_step_card"),
        shape = RoundedCornerShape(20.dp),
        borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MokText(
                text = "دسته عضویت خود در تشکل‌های MOK را انتخاب کنید",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            MokText(
                text = "فرم اطلاعات فردی و مسیر دسترسی‌ها بر اساس تشکل انتخابی و پاسخ‌های شما تنظیم می‌شود.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            SmartMembershipCategory.entries.forEach { category ->
                val isSelected = category == selectedCategory
                val accent = categoryAccentColor(category)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) accent.copy(alpha = 0.14f) else WarmWhite,
                    border = BorderStroke(
                        width = if (isSelected) 1.8.dp else 1.dp,
                        color = if (isSelected) accent else GoldAccent.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectCategory(category) }
                        .testTag("smart_cat_${category.key}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                        ) {
                            Icon(
                                imageVector = categoryIcon(category),
                                contentDescription = category.titleFa,
                                tint = accent,
                                modifier = Modifier
                                    .padding(9.dp)
                                    .size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            MokText(
                                text = category.titleFa,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = category.subtitleFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "انتخاب‌شده",
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            LuxuryGoldButton(
                onClick = onContinue,
                darkStyle = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("smart_cat_continue_btn")
            ) {
                MokText("ادامه به فرم اطلاعات فردی", fontWeight = FontWeight.Normal, color = TextPrimary)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = LuxuryBlack)
            }

            if (hasSavedResults) {
                OutlinedButton(
                    onClick = onOpenSavedResults,
                    border = BorderStroke(1.2.dp, TraditionalJade),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("smart_cat_view_saved_results_btn")
                ) {
                    MokText("مشاهده دسترسی‌های فعال‌شده شما", color = TraditionalJade, fontWeight = FontWeight.Normal)
                }
            }

            if (selectedCategory == SmartMembershipCategory.STUDENT && onOpenLegacyStudentQuestionnaire != null) {
                OutlinedButton(
                    onClick = onOpenLegacyStudentQuestionnaire,
                    border = BorderStroke(1.dp, ClassicalNavy.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("smart_open_legacy_student_wizard_btn")
                ) {
                    Icon(Icons.Default.School, contentDescription = null, tint = ClassicalNavy, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    MokText("ورود به پرسشنامه تکمیلی مدارس دانش‌آموزی", color = ClassicalNavy, fontWeight = FontWeight.Normal)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonalInfoFormCard(
    category: SmartMembershipCategory,
    firstName: String,
    onFirstNameChange: (String) -> Unit,
    lastName: String,
    onLastNameChange: (String) -> Unit,
    phone: String,
    onPhoneChange: (String) -> Unit,
    age: String,
    onAgeChange: (String) -> Unit,
    gender: String,
    onGenderChange: (String) -> Unit,
    schoolGrade: String,
    onSchoolGradeChange: (String) -> Unit,
    degreeLevel: String,
    onDegreeLevelChange: (String) -> Unit,
    studyMajor: String,
    onStudyMajorChange: (String) -> Unit,
    universityName: String,
    onUniversityNameChange: (String) -> Unit,
    educationLevel: String,
    onEducationLevelChange: (String) -> Unit,
    formError: String?,
    onContinueToQuestionnaire: () -> Unit
) {
    val accent = categoryAccentColor(category)
    BetmoLuxuryGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("smart_personal_info_card"),
        shape = RoundedCornerShape(20.dp),
        borderStroke = BorderStroke(1.2.dp, accent.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Person, contentDescription = null, tint = accent)
                Column {
                    MokText(
                        text = "اطلاعات فردی — ${category.titleFa}",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "ابتدا مشخصات فردی را تکمیل کنید، سپس وارد پرسشنامه هوشمند ارزیابی علاقه‌مندی‌ها شوید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            OutlinedTextField(
                value = firstName,
                onValueChange = onFirstNameChange,
                label = { MokText("نام") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("smart_field_first_name")
            )
            OutlinedTextField(
                value = lastName,
                onValueChange = onLastNameChange,
                label = { MokText("نام خانوادگی") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("smart_field_last_name")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = onPhoneChange,
                label = { MokText("شماره تماس") },
                placeholder = { MokText("مثال: 09181234567") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("smart_field_phone")
            )
            OutlinedTextField(
                value = age,
                onValueChange = onAgeChange,
                label = { MokText("سن") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("smart_field_age")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MokText(
                    text = "جنسیت",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf("زن", "مرد").forEach { option ->
                        FilterChip(
                            selected = gender == option,
                            onClick = { onGenderChange(option) },
                            label = { MokText(option, fontWeight = FontWeight.Normal) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MokDeepNavy,
                                selectedLabelColor = GoldLight
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("smart_gender_$option")
                        )
                    }
                }
            }

            when (category) {
                SmartMembershipCategory.STUDENT -> {
                    MokText(
                        text = "پایه تحصیلی",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("ابتدایی", "هفتم", "هشتم", "نهم", "دهم", "یازدهم", "دوازدهم", "هنرستان").forEach { preset ->
                            FilterChip(
                                selected = schoolGrade == preset,
                                onClick = { onSchoolGradeChange(preset) },
                                label = { MokText(preset) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MokDeepNavy,
                                    selectedLabelColor = GoldLight
                                ),
                                modifier = Modifier.testTag("smart_grade_chip_$preset")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = schoolGrade,
                        onValueChange = onSchoolGradeChange,
                        label = { MokText("پایه تحصیلی") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("smart_field_school_grade")
                    )
                }

                SmartMembershipCategory.UNIVERSITY -> {
                    MokText(
                        text = "مقطع تحصیلی",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("کاردانی", "کارشناسی", "کارشناسی ارشد", "دکتری").forEach { preset ->
                            FilterChip(
                                selected = degreeLevel == preset,
                                onClick = { onDegreeLevelChange(preset) },
                                label = { MokText(preset) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MokDeepNavy,
                                    selectedLabelColor = GoldLight
                                ),
                                modifier = Modifier.testTag("smart_degree_chip_$preset")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = degreeLevel,
                        onValueChange = onDegreeLevelChange,
                        label = { MokText("مقطع تحصیلی") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("smart_field_degree_level")
                    )
                    OutlinedTextField(
                        value = studyMajor,
                        onValueChange = onStudyMajorChange,
                        label = { MokText("رشته تحصیلی") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("smart_field_study_major")
                    )
                    OutlinedTextField(
                        value = universityName,
                        onValueChange = onUniversityNameChange,
                        label = { MokText("نام دانشگاه") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("smart_field_university_name")
                    )
                }

                SmartMembershipCategory.FREE_CITIZEN,
                SmartMembershipCategory.EXTERNAL_MUSICIAN -> {
                    MokText(
                        text = "میزان تحصیلات",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("زیر دیپلم", "دیپلم", "کاردانی", "کارشناسی", "کارشناسی ارشد", "دکتری").forEach { preset ->
                            FilterChip(
                                selected = educationLevel == preset,
                                onClick = { onEducationLevelChange(preset) },
                                label = { MokText(preset) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MokDeepNavy,
                                    selectedLabelColor = GoldLight
                                ),
                                modifier = Modifier.testTag("smart_edu_chip_$preset")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = educationLevel,
                        onValueChange = onEducationLevelChange,
                        label = { MokText("میزان تحصیلات") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("smart_field_education_level")
                    )
                }
            }

            if (!formError.isNullOrBlank()) {
                ErrorNoticeBox(message = formError)
            }

            LuxuryGoldButton(
                onClick = onContinueToQuestionnaire,
                darkStyle = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("smart_personal_next_btn")
            ) {
                MokText("شروع پرسشنامه هوشمند (۱۳ سوال)", fontWeight = FontWeight.Normal, color = GoldLight)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = GoldLight)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SmartQuestionStepCard(
    category: SmartMembershipCategory,
    questionIndex: Int,
    totalQuestions: Int,
    question: com.example.data.model.SmartQuestionDef,
    selectedBooleanAnswer: Boolean?,
    instrumentName: String,
    musicStyle: String,
    onSelectBoolean: (Boolean) -> Unit,
    onInstrumentChange: (String) -> Unit,
    onMusicStyleChange: (String) -> Unit,
    onJumpToQuestion: (Int) -> Unit,
    answeredKeys: Set<String>,
    formError: String?,
    onNextOrSubmit: () -> Unit
) {
    val accent = categoryAccentColor(category)
    BetmoLuxuryGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("smart_question_card_${question.number}"),
        shape = RoundedCornerShape(20.dp),
        borderStroke = BorderStroke(1.3.dp, GoldAccent.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BetmoAccentBadge(text = "سوال ${question.number} از $totalQuestions", accentColor = accent)
                MokText(
                    text = category.shortTitleFa,
                    style = MaterialTheme.typography.labelMedium,
                    color = DeepGold,
                    fontWeight = FontWeight.Normal
                )
            }

            MokText(
                text = question.textFa,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.testTag("smart_question_text_${question.number}")
            )

            if (category == SmartMembershipCategory.EXTERNAL_MUSICIAN) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StageBurgundy.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, StageBurgundy.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MokText(
                        text = "ویژه نوازندگان و موزیسین‌های خارج از مجموعه: پاسخ‌های شما تنها دسترسی بخش‌های مرتبط را فعال می‌کند و عضویت خودکار در باشگاه‌ها یا پورتال‌ها انجام نمی‌شود.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (question.isTextInput) {
                MokText(
                    text = "نام ساز (یا آواز) و سبک موسیقی مورد علاقه یا تخصصی خود را بنویسید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = instrumentName,
                    onValueChange = onInstrumentChange,
                    label = { MokText("نام ساز") },
                    placeholder = { MokText("مثال: تار، پیانو، ویولن، گیتار، تنبور، دف، آواز...") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.MusicNote, contentDescription = null, tint = accent) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smart_q7_instrument_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("تار و سه‌تار", "تنبور", "پیانو", "گیتار", "ویولن", "سنتور", "دف و تنبک", "آواز").forEach { inst ->
                        FilterChip(
                            selected = instrumentName == inst,
                            onClick = { onInstrumentChange(inst) },
                            label = { MokText(inst) },
                            modifier = Modifier.testTag("smart_q7_inst_chip_$inst")
                        )
                    }
                }
                OutlinedTextField(
                    value = musicStyle,
                    onValueChange = onMusicStyleChange,
                    label = { MokText("سبک موسیقی") },
                    placeholder = { MokText("مثال: سنتی، پاپ، کلاسیک، راک، تلفیقی، مقامی...") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = DeepGold) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smart_q7_style_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("سنتی", "پاپ", "کلاسیک", "راک", "تلفیقی", "مقامی", "کودک").forEach { st ->
                        FilterChip(
                            selected = musicStyle == st,
                            onClick = { onMusicStyleChange(st) },
                            label = { MokText(st) },
                            modifier = Modifier.testTag("smart_q7_style_chip_$st")
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    YesNoChoiceCard(
                        label = "بله",
                        isSelected = selectedBooleanAnswer == true,
                        isPositive = true,
                        onClick = { onSelectBoolean(true) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("smart_q${question.number}_yes_btn")
                    )
                    YesNoChoiceCard(
                        label = "خیر",
                        isSelected = selectedBooleanAnswer == false,
                        isPositive = false,
                        onClick = { onSelectBoolean(false) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("smart_q${question.number}_no_btn")
                    )
                }

                if (selectedBooleanAnswer == true && question.grantedSections.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SuccessGreen.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("smart_q${question.number}_preview_grants")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MokText(
                                text = "بخش‌های فعال‌شده با این پاسخ:",
                                style = MaterialTheme.typography.labelMedium,
                                color = SuccessGreen,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = question.grantedSections.joinToString(" • ") { it.titleFa },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
            }

            if (!formError.isNullOrBlank()) {
                ErrorNoticeBox(message = formError)
            }

            val isLast = questionIndex == totalQuestions - 1
            LuxuryGoldButton(
                onClick = onNextOrSubmit,
                darkStyle = !isLast,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag(if (isLast) "smart_submit_questionnaire_btn" else "smart_question_next_btn")
            ) {
                if (isLast) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = LuxuryBlack)
                    Spacer(Modifier.width(8.dp))
                    MokText("ثبت نهایی و مشاهده دسترسی‌های فعال‌شده شما", fontWeight = FontWeight.Normal, color = TextPrimary)
                } else {
                    MokText("سوال بعدی", fontWeight = FontWeight.Normal, color = GoldLight)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = GoldLight)
                }
            }

            // Quick jump strip for editing any of the 13 questions
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SmartAccessEngine.questions.forEachIndexed { idx, q ->
                    val isCurrent = idx == questionIndex
                    val isAnswered = q.isTextInput || q.key in answeredKeys
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            isCurrent -> MokDeepNavy
                            isAnswered -> TraditionalJade.copy(alpha = 0.16f)
                            else -> WarmWhite
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = when {
                                isCurrent -> GoldAccent
                                isAnswered -> TraditionalJade.copy(alpha = 0.5f)
                                else -> GoldAccent.copy(alpha = 0.3f)
                            }
                        ),
                        modifier = Modifier
                            .size(width = 36.dp, height = 34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onJumpToQuestion(idx) }
                            .testTag("smart_q_jump_${q.number}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            MokText(
                                text = q.number.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    isCurrent -> GoldLight
                                    isAnswered -> TraditionalJade
                                    else -> DarkBrown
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

@Composable
private fun YesNoChoiceCard(
    label: String,
    isSelected: Boolean,
    isPositive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (isPositive) SuccessGreen else StageBurgundy
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) activeColor else WarmWhite,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.2.dp,
            color = if (isSelected) activeColor else GoldAccent.copy(alpha = 0.45f)
        ),
        modifier = modifier
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isPositive) Icons.Default.Check else Icons.Default.Close,
                contentDescription = label,
                tint = if (isSelected) WarmWhite else activeColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            MokText(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = if (isSelected) WarmWhite else DarkBrown,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

@Composable
private fun ErrorNoticeBox(message: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ErrorRed.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, ErrorRed),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("smart_profile_error_box")
    ) {
        MokText(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = ErrorRed,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.padding(12.dp)
        )
    }
}
