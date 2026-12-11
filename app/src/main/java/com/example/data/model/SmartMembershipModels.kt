package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

enum class SmartMembershipCategory(
    val key: String,
    val titleFa: String,
    val shortTitleFa: String,
    val subtitleFa: String,
    val organizationId: String
) {
    STUDENT(
        key = "STUDENT",
        titleFa = "تشکل دانش‌آموزی",
        shortTitleFa = "دانش‌آموزی",
        subtitleFa = "ویژه دانش‌آموزان مدارس، هنرستان‌ها و کانون‌های دانش‌آموزی موسیقی کرمانشاه",
        organizationId = "org_student_school"
    ),
    UNIVERSITY(
        key = "UNIVERSITY",
        titleFa = "تشکل دانشجویی",
        shortTitleFa = "دانشجویی",
        subtitleFa = "ویژه دانشجویان، کانون‌های هنری دانشگاه آزاد، علمی‌کاربردی و سایر دانشگاه‌ها",
        organizationId = "org_university_student"
    ),
    FREE_CITIZEN(
        key = "FREE_CITIZEN",
        titleFa = "تشکل شهروندان آزاد",
        shortTitleFa = "شهروندان آزاد",
        subtitleFa = "ویژه عموم شهروندان، علاقه‌مندان موسیقی و فعالان فرهنگی شهر کرمانشاه",
        organizationId = "org_civic"
    ),
    EXTERNAL_MUSICIAN(
        key = "EXTERNAL_MUSICIAN",
        titleFa = "تشکل نوازندگان و موزیسین‌های خارج از مجموعه",
        shortTitleFa = "نوازندگان خارج از مجموعه",
        subtitleFa = "ویژه نوازندگان، خوانندگان و موزیسین‌های مستقل خارج از مجموعه برای فعال‌سازی دسترسی‌های تخصصی",
        organizationId = "org_musicians"
    );

    companion object {
        fun fromKey(raw: String?): SmartMembershipCategory? {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull {
                it.key == clean || it.organizationId.equals(clean, ignoreCase = true)
            }
        }
    }
}

enum class SmartAccessSection(
    val key: String,
    val titleFa: String,
    val shortDescriptionFa: String,
    val destinationPathFa: String
) {
    ATLAS_MEMBERSHIP(
        key = "ATLAS_MEMBERSHIP",
        titleFa = "عضویت در اطلس",
        shortDescriptionFa = "پورتال اطلس موسیقی MOK برای شناخت مسیر حرفه‌ای، اساتید و فعالیت‌های تخصصی.",
        destinationPathFa = "پورتال اطلس موسیقی"
    ),
    GENERAL_CLUB(
        key = "GENERAL_CLUB",
        titleFa = "باشگاه عمومی",
        shortDescriptionFa = "دسترسی به باشگاه عمومی علاقه‌مندان موسیقی در بخش اجراها و باشگاه‌ها.",
        destinationPathFa = "اجراها ← باشگاه‌ها ← باشگاه عمومی"
    ),
    SPECIALIZED_CLUB(
        key = "SPECIALIZED_CLUB",
        titleFa = "باشگاه تخصصی",
        shortDescriptionFa = "دسترسی به باشگاه‌های تخصصی سبک‌های موسیقی (پاپ، سنتی، کلاسیک، راک، تلفیقی و کودک).",
        destinationPathFa = "اجراها ← باشگاه‌ها ← باشگاه تخصصی"
    ),
    WORKSHOPS(
        key = "WORKSHOPS",
        titleFa = "کارگاه‌های آموزشی",
        shortDescriptionFa = "مشاهده و دسترسی به کارگاه‌های آموزشی رایگان و تخصصی موسیقی MOK.",
        destinationPathFa = "برنامه‌ها ← کارگاه‌ها"
    ),
    BTMO_INTRO(
        key = "BTMO_INTRO",
        titleFa = "آشنایی با BTMO",
        shortDescriptionFa = "معرفی ساختار استانداردسازی، آموزش و مسیر اجرایی BTMO در پلتفرم MOK.",
        destinationPathFa = "آشنایی با BTMO"
    ),
    EVENT_WINDOW(
        key = "EVENT_WINDOW",
        titleFa = "پنجره رویداد",
        shortDescriptionFa = "مشاهده رویدادهای پیش‌رو، فراخوان‌ها و برنامه‌های انگیزشی شروع مسیر موسیقی.",
        destinationPathFa = "برنامه‌ها ← پنجره رویداد"
    ),
    AMBASSADOR_PORTAL(
        key = "AMBASSADOR_PORTAL",
        titleFa = "پورتال سفیران",
        shortDescriptionFa = "همکاری به‌عنوان سفیر و رابط فرهنگی تشکل‌های موسیقی کرمانشاه.",
        destinationPathFa = "پورتال سفیران MOK"
    ),
    GOLDEN_ANGELS_PORTAL(
        key = "GOLDEN_ANGELS_PORTAL",
        titleFa = "پورتال گلدن انجلز",
        shortDescriptionFa = "مشارکت در برنامه‌ریزی، اجرا و حمایت غیرنوازندگی در شبکه گلدن انجلز.",
        destinationPathFa = "پورتال گلدن انجلز"
    ),
    SUGGESTIONS(
        key = "SUGGESTIONS",
        titleFa = "پیشنهادات",
        shortDescriptionFa = "ارسال دیدگاه‌ها، ایده‌های مشارکتی و پیشنهادات به تیم مدیریت MOK.",
        destinationPathFa = "انتقادات و پیشنهادات"
    ),
    GROUP_PLAYING(
        key = "GROUP_PLAYING",
        titleFa = "گروه‌نوازی",
        shortDescriptionFa = "ورود به ساختار گروه‌نوازی (Band) و فعالیت گروهی نوازندگان و خوانندگان.",
        destinationPathFa = "گروه‌نوازی (Band)"
    ),
    CONTEST(
        key = "CONTEST",
        titleFa = "مسابقه",
        shortDescriptionFa = "مشاهده فراخوان مسابقات موسیقی MOK، شرایط شرکت و آثار برگزیده.",
        destinationPathFa = "ARC MUSIC ← مسابقه"
    ),
    FREE_THINKING_CHAIRS(
        key = "FREE_THINKING_CHAIRS",
        titleFa = "کرسی آزاداندیشی",
        shortDescriptionFa = "مشارکت در نشست‌ها، گفتگوها و کرسی‌های آزاداندیشی موسیقی کرمانشاه.",
        destinationPathFa = "کرسی‌های آزاداندیشی"
    ),
    MUSIC_CLINIC(
        key = "MUSIC_CLINIC",
        titleFa = "کلینیک موسیقی",
        shortDescriptionFa = "ارزیابی تخصصی، مشاوره آموزشی و رفع چالش‌های فنی نوازندگی و آواز.",
        destinationPathFa = "کلینیک موسیقی"
    ),
    ART_MUSIC(
        key = "ART_MUSIC",
        titleFa = "ART MUSIC",
        shortDescriptionFa = "مسیر کشف استعداد، شکوفایی، برندینگ هنری و معرفی آثار در ART MUSIC (ARC MUSIC).",
        destinationPathFa = "ART MUSIC / ARC MUSIC"
    ),
    KERMANSHAH_MUSIC_NIGHTS(
        key = "KERMANSHAH_MUSIC_NIGHTS",
        titleFa = "شب‌های موسیقی کرمانشاه",
        shortDescriptionFa = "بستر اجراهای صحنه‌ای، جشنواره و فراخوان شب‌های موسیقی کرمانشاه.",
        destinationPathFa = "جشنواره شب‌های موسیقی کرمانشاه"
    ),
    NEWS(
        key = "NEWS",
        titleFa = "اخبار",
        shortDescriptionFa = "پیگیری اخبار روزانه فعالیت‌ها، اجراها و اطلاعیه‌های تشکل‌های MOK.",
        destinationPathFa = "اخبار MOK"
    ),
    HALL(
        key = "HALL",
        titleFa = "تالار",
        shortDescriptionFa = "آشنایی با تالارهای اجرا و فضاهای هم‌نوازی موسیقی استان کرمانشاه.",
        destinationPathFa = "اجراها ← تالارها"
    ),
    CLUBS(
        key = "CLUBS",
        titleFa = "کلوب‌ها",
        shortDescriptionFa = "دسترسی به کلوب‌های موسیقی و فضاهای تعامل نوازندگان در سبک‌های مختلف.",
        destinationPathFa = "اجراها ← کلوب‌ها"
    ),
    SARAYE_NAVAZANDEGAN(
        key = "SARAYE_NAVAZANDEGAN",
        titleFa = "سرای نوازندگان",
        shortDescriptionFa = "ورود به خانه‌های ساز و سرای نوازندگان برای آشنایی و هم‌نوازی تخصصی.",
        destinationPathFa = "سرای نوازندگان"
    );

    companion object {
        fun fromKey(raw: String?): SmartAccessSection? {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.key == clean }
        }
    }
}

data class SmartQuestionDef(
    val number: Int,
    val key: String,
    val textFa: String,
    val isTextInput: Boolean = false,
    val grantedSections: List<SmartAccessSection> = emptyList()
)

data class SmartMembershipDemographics(
    val firstName: String = "",
    val lastName: String = "",
    val phone: String = "",
    val age: String = "",
    val gender: String = "",
    val schoolGrade: String = "",
    val degreeLevel: String = "",
    val studyMajor: String = "",
    val universityName: String = "",
    val educationLevel: String = ""
) {
    val fullName: String
        get() = "${firstName.trim()} ${lastName.trim()}".trim()

    fun normalizedPhone(): String = normalizeSmartDigits(phone)
    fun normalizedAge(): String = normalizeSmartDigits(age)

    fun validateForCategory(category: SmartMembershipCategory): String? {
        if (firstName.trim().length < 2) return "لطفاً نام خود را به‌صورت کامل وارد کنید."
        if (lastName.trim().length < 2) return "لطفاً نام خانوادگی خود را به‌صورت کامل وارد کنید."
        val cleanPhone = normalizedPhone()
        if (!Regex("^09\\d{9}$").matches(cleanPhone)) {
            return "لطفاً شماره تماس معتبر ۱۱ رقمی با شروع 09 وارد کنید."
        }
        val parsedAge = normalizedAge().toIntOrNull()
        if (parsedAge == null || parsedAge !in 5..110) {
            return "لطفاً سن معتبر وارد کنید."
        }
        if (gender.trim().isBlank()) return "لطفاً جنسیت را انتخاب کنید."

        return when (category) {
            SmartMembershipCategory.STUDENT -> {
                if (schoolGrade.trim().isBlank()) "لطفاً پایه تحصیلی را انتخاب یا وارد کنید." else null
            }
            SmartMembershipCategory.UNIVERSITY -> {
                when {
                    degreeLevel.trim().isBlank() -> "لطفاً مقطع تحصیلی را انتخاب یا وارد کنید."
                    studyMajor.trim().length < 2 -> "لطفاً رشته تحصیلی خود را وارد کنید."
                    universityName.trim().length < 2 -> "لطفاً نام دانشگاه خود را وارد کنید."
                    else -> null
                }
            }
            SmartMembershipCategory.FREE_CITIZEN,
            SmartMembershipCategory.EXTERNAL_MUSICIAN -> {
                if (educationLevel.trim().isBlank()) "لطفاً میزان تحصیلات را انتخاب یا وارد کنید." else null
            }
        }
    }
}

data class SmartAccessEvaluation(
    val activatedSections: List<SmartAccessSection>,
    val grantingQuestionsBySection: Map<SmartAccessSection, List<Int>>
) {
    val activatedKeySet: Set<String>
        get() = activatedSections.mapTo(linkedSetOf()) { it.key }

    fun hasAccess(section: SmartAccessSection): Boolean = section in grantingQuestionsBySection
}

data class SmartMembershipSubmission(
    val userId: String = "",
    val category: SmartMembershipCategory = SmartMembershipCategory.STUDENT,
    val demographics: SmartMembershipDemographics = SmartMembershipDemographics(),
    val answers: Map<String, Boolean> = emptyMap(),
    val instrumentName: String = "",
    val musicStyle: String = "",
    val activatedSections: List<SmartAccessSection> = emptyList(),
    val submittedAtText: String = "",
    val submittedAtEpochMs: Long = 0L,
    val membershipStatus: String = "ACTIVE"
) {
    val instrumentAndStyleSummary: String
        get() = listOfNotNull(
            instrumentName.trim().takeIf { it.isNotBlank() }?.let { "ساز: $it" },
            musicStyle.trim().takeIf { it.isNotBlank() }?.let { "سبک: $it" }
        ).joinToString(" | ")
}

fun normalizeSmartDigits(input: String): String = input.map { ch ->
    when (ch) {
        in '۰'..'۹' -> ('0' + (ch - '۰'))
        in '٠'..'٩' -> ('0' + (ch - '٠'))
        else -> ch
    }
}.joinToString("").trim()

object SmartAccessEngine {

    const val META_STATUS = "smart_membership_status"
    const val META_CATEGORY = "smart_membership_category"
    const val META_PAYLOAD_JSON = "smart_membership_payload"
    const val META_PERMISSIONS = "smart_membership_permissions"
    const val META_SUBMITTED_AT = "smart_membership_submitted_at"

    val questions: List<SmartQuestionDef> = listOf(
        SmartQuestionDef(
            number = 1,
            key = "q1",
            textFa = "آیا تاکنون موسیقی کار کرده‌اید؟",
            grantedSections = listOf(SmartAccessSection.ATLAS_MEMBERSHIP)
        ),
        SmartQuestionDef(
            number = 2,
            key = "q2",
            textFa = "آیا به موسیقی علاقه دارید؟",
            grantedSections = listOf(SmartAccessSection.GENERAL_CLUB)
        ),
        SmartQuestionDef(
            number = 3,
            key = "q3",
            textFa = "آیا در موسیقی سبک خاصی را دنبال می‌کنید؟",
            grantedSections = listOf(SmartAccessSection.SPECIALIZED_CLUB)
        ),
        SmartQuestionDef(
            number = 4,
            key = "q4",
            textFa = "آیا به یادگیری ساز علاقه دارید؟",
            grantedSections = listOf(SmartAccessSection.WORKSHOPS, SmartAccessSection.BTMO_INTRO)
        ),
        SmartQuestionDef(
            number = 5,
            key = "q5",
            textFa = "آیا می‌ترسید یادگیری ساز را آغاز کنید؟",
            grantedSections = listOf(SmartAccessSection.EVENT_WINDOW)
        ),
        SmartQuestionDef(
            number = 6,
            key = "q6",
            textFa = "آیا تمایل دارید به‌عنوان فعال غیرموزیسین با تشکل همکاری کنید؟",
            grantedSections = listOf(
                SmartAccessSection.AMBASSADOR_PORTAL,
                SmartAccessSection.GOLDEN_ANGELS_PORTAL,
                SmartAccessSection.SUGGESTIONS
            )
        ),
        SmartQuestionDef(
            number = 7,
            key = "q7",
            textFa = "لطفاً نام ساز و سبک موسیقی خود را بنویسید.",
            isTextInput = true,
            grantedSections = emptyList()
        ),
        SmartQuestionDef(
            number = 8,
            key = "q8",
            textFa = "آیا علاقه‌مند به شرکت در فعالیت‌های موسیقی تشکل هستید؟",
            grantedSections = listOf(
                SmartAccessSection.ATLAS_MEMBERSHIP,
                SmartAccessSection.GROUP_PLAYING,
                SmartAccessSection.CONTEST,
                SmartAccessSection.FREE_THINKING_CHAIRS
            )
        ),
        SmartQuestionDef(
            number = 9,
            key = "q9",
            textFa = "آیا دوست دارید در موسیقی به شهرت برسید؟",
            grantedSections = listOf(
                SmartAccessSection.MUSIC_CLINIC,
                SmartAccessSection.ART_MUSIC,
                SmartAccessSection.KERMANSHAH_MUSIC_NIGHTS
            )
        ),
        SmartQuestionDef(
            number = 10,
            key = "q10",
            textFa = "آیا تمایل دارید آموزش موسیقی خود را در اینجا آغاز کنید؟",
            grantedSections = listOf(
                SmartAccessSection.MUSIC_CLINIC,
                SmartAccessSection.BTMO_INTRO
            )
        ),
        SmartQuestionDef(
            number = 11,
            key = "q11",
            textFa = "آیا دوست دارید به‌عنوان نوازنده یا خواننده در تشکل فعالیت کنید؟",
            grantedSections = listOf(SmartAccessSection.GROUP_PLAYING)
        ),
        SmartQuestionDef(
            number = 12,
            key = "q12",
            textFa = "دوست دارید اخبار هر روز فعالیت‌های تشکل را دنبال کنید؟",
            grantedSections = listOf(SmartAccessSection.NEWS)
        ),
        SmartQuestionDef(
            number = 13,
            key = "q13",
            textFa = "دوست دارید با سایر نوازندگان تشکل آشنا شوید و هم‌نوازی کنید؟",
            grantedSections = listOf(
                SmartAccessSection.HALL,
                SmartAccessSection.CLUBS,
                SmartAccessSection.SARAYE_NAVAZANDEGAN
            )
        )
    )

    val booleanQuestionKeys: List<String> = questions.filterNot { it.isTextInput }.map { it.key }

    /**
     * Evaluates every YES/NO answer independently and computes the exact set of
     * activated access sections.
     *
     * Rules:
     * - YES activates the corresponding access permissions for that question.
     * - NO (or missing) never activates permissions.
     * - Multiple YES answers activate the union of their permissions.
     * - Shared permissions remain active as long as AT LEAST ONE granting question is YES.
     */
    fun evaluate(answers: Map<String, Boolean>): SmartAccessEvaluation {
        val grants = linkedMapOf<SmartAccessSection, MutableList<Int>>()
        for (q in questions) {
            if (q.isTextInput) continue
            if (answers[q.key] == true) {
                for (section in q.grantedSections) {
                    grants.getOrPut(section) { mutableListOf() }.add(q.number)
                }
            }
        }
        val ordered = SmartAccessSection.entries.filter { it in grants }
        val immutableGrants = ordered.associateWith { grants[it].orEmpty().toList() }
        return SmartAccessEvaluation(
            activatedSections = ordered,
            grantingQuestionsBySection = immutableGrants
        )
    }

    fun updateAnswer(
        currentAnswers: Map<String, Boolean>,
        questionKey: String,
        value: Boolean
    ): Pair<Map<String, Boolean>, SmartAccessEvaluation> {
        val next = currentAnswers.toMutableMap().apply { put(questionKey, value) }
        return next to evaluate(next)
    }

    fun encodeSubmissionJson(submission: SmartMembershipSubmission): String {
        val evaluation = evaluate(submission.answers)
        val root = JSONObject()
        root.put("userId", submission.userId)
        root.put("category", submission.category.key)
        root.put("instrumentName", submission.instrumentName.trim())
        root.put("musicStyle", submission.musicStyle.trim())
        root.put("submittedAtText", submission.submittedAtText)
        root.put("submittedAtEpochMs", submission.submittedAtEpochMs)
        root.put("membershipStatus", submission.membershipStatus.ifBlank { "ACTIVE" })

        val demo = JSONObject().apply {
            put("firstName", submission.demographics.firstName.trim())
            put("lastName", submission.demographics.lastName.trim())
            put("phone", submission.demographics.normalizedPhone())
            put("age", submission.demographics.normalizedAge())
            put("gender", submission.demographics.gender.trim())
            put("schoolGrade", submission.demographics.schoolGrade.trim())
            put("degreeLevel", submission.demographics.degreeLevel.trim())
            put("studyMajor", submission.demographics.studyMajor.trim())
            put("universityName", submission.demographics.universityName.trim())
            put("educationLevel", submission.demographics.educationLevel.trim())
        }
        root.put("demographics", demo)

        val answersJson = JSONObject()
        booleanQuestionKeys.forEach { key ->
            submission.answers[key]?.let { answersJson.put(key, it) }
        }
        root.put("answers", answersJson)

        val permsArray = JSONArray()
        evaluation.activatedSections.forEach { permsArray.put(it.key) }
        root.put("activatedSections", permsArray)
        return root.toString()
    }

    fun decodeSubmissionJson(rawJson: String?): SmartMembershipSubmission? {
        if (rawJson.isNullOrBlank()) return null
        return runCatching {
            val root = JSONObject(rawJson)
            val category = SmartMembershipCategory.fromKey(root.optString("category"))
                ?: SmartMembershipCategory.STUDENT
            val demoObj = root.optJSONObject("demographics") ?: JSONObject()
            val demographics = SmartMembershipDemographics(
                firstName = demoObj.optString("firstName"),
                lastName = demoObj.optString("lastName"),
                phone = demoObj.optString("phone"),
                age = demoObj.optString("age"),
                gender = demoObj.optString("gender"),
                schoolGrade = demoObj.optString("schoolGrade"),
                degreeLevel = demoObj.optString("degreeLevel"),
                studyMajor = demoObj.optString("studyMajor"),
                universityName = demoObj.optString("universityName"),
                educationLevel = demoObj.optString("educationLevel")
            )
            val answersObj = root.optJSONObject("answers") ?: JSONObject()
            val answers = linkedMapOf<String, Boolean>()
            booleanQuestionKeys.forEach { key ->
                if (answersObj.has(key)) {
                    answers[key] = answersObj.optBoolean(key, false)
                }
            }
            val evaluated = evaluate(answers)
            SmartMembershipSubmission(
                userId = root.optString("userId"),
                category = category,
                demographics = demographics,
                answers = answers,
                instrumentName = root.optString("instrumentName"),
                musicStyle = root.optString("musicStyle"),
                activatedSections = evaluated.activatedSections,
                submittedAtText = root.optString("submittedAtText"),
                submittedAtEpochMs = root.optLong("submittedAtEpochMs", 0L),
                membershipStatus = root.optString("membershipStatus", "ACTIVE").ifBlank { "ACTIVE" }
            )
        }.getOrNull()
    }

    fun mergeIntoProfileMeta(
        existingMeta: Map<String, String>,
        submission: SmartMembershipSubmission
    ): Map<String, String> {
        val evaluation = evaluate(submission.answers)
        val normalizedSubmission = submission.copy(activatedSections = evaluation.activatedSections)
        return existingMeta.toMutableMap().apply {
            put(META_STATUS, normalizedSubmission.membershipStatus.ifBlank { "ACTIVE" })
            put(META_CATEGORY, normalizedSubmission.category.key)
            put(META_PERMISSIONS, evaluation.activatedSections.joinToString(",") { it.key })
            put(META_SUBMITTED_AT, normalizedSubmission.submittedAtText)
            put(META_PAYLOAD_JSON, encodeSubmissionJson(normalizedSubmission))
        }
    }

    fun fromProfileMeta(
        profileMeta: Map<String, String>,
        fallbackUserId: String = ""
    ): SmartMembershipSubmission? {
        val decoded = decodeSubmissionJson(profileMeta[META_PAYLOAD_JSON])
        if (decoded != null) {
            return if (decoded.userId.isBlank() && fallbackUserId.isNotBlank()) {
                decoded.copy(userId = fallbackUserId)
            } else {
                decoded
            }
        }
        return null
    }

    fun buildAdminSummaryDescription(submission: SmartMembershipSubmission): String {
        val evaluation = evaluate(submission.answers)
        val demo = submission.demographics
        return buildString {
            appendLine("پروفایل هوشمند عضویت در تشکل‌های MOK")
            appendLine("دسته عضویت: ${submission.category.titleFa}")
            appendLine("وضعیت عضویت: ${membershipStatusLabelFa(submission.membershipStatus)}")
            if (submission.submittedAtText.isNotBlank()) {
                appendLine("تاریخ ثبت: ${submission.submittedAtText}")
            }
            appendLine("نام و نام خانوادگی: ${demo.fullName}")
            appendLine("شماره تماس: ${demo.normalizedPhone()} | سن: ${demo.normalizedAge()} | جنسیت: ${demo.gender}")
            when (submission.category) {
                SmartMembershipCategory.STUDENT -> {
                    appendLine("پایه تحصیلی: ${demo.schoolGrade}")
                }
                SmartMembershipCategory.UNIVERSITY -> {
                    appendLine("مقطع تحصیلی: ${demo.degreeLevel} | رشته تحصیلی: ${demo.studyMajor} | دانشگاه: ${demo.universityName}")
                }
                SmartMembershipCategory.FREE_CITIZEN,
                SmartMembershipCategory.EXTERNAL_MUSICIAN -> {
                    appendLine("میزان تحصیلات: ${demo.educationLevel}")
                }
            }
            if (submission.instrumentName.isNotBlank() || submission.musicStyle.isNotBlank()) {
                appendLine("ساز: ${submission.instrumentName.ifBlank { "-" }} | سبک موسیقی: ${submission.musicStyle.ifBlank { "-" }}")
            }
            appendLine("--- پاسخ‌های پرسشنامه هوشمند ---")
            questions.forEach { q ->
                if (q.isTextInput) {
                    appendLine("${q.number}. ${q.textFa}: ${submission.instrumentAndStyleSummary.ifBlank { "ثبت نشده" }}")
                } else {
                    val ans = when (submission.answers[q.key]) {
                        true -> "بله"
                        false -> "خیر"
                        null -> "بی‌پاسخ"
                    }
                    appendLine("${q.number}. ${q.textFa}: $ans")
                }
            }
            appendLine("--- دسترسی‌های فعال‌شده (${evaluation.activatedSections.size} بخش) ---")
            if (evaluation.activatedSections.isEmpty()) {
                append("هیچ دسترسی فعالی انتخاب نشده است.")
            } else {
                append(evaluation.activatedSections.joinToString("، ") { it.titleFa })
            }
        }.trim()
    }

    fun membershipStatusLabelFa(status: String): String = when (status.trim().uppercase()) {
        "ACTIVE", "APPROVED" -> "فعال"
        "PENDING", "PENDING_REVIEW" -> "در حال بررسی مدیریت"
        "UPDATED" -> "به‌روزرسانی‌شده"
        else -> "فعال"
    }
}
