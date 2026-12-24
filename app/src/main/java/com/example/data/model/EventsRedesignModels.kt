package com.example.data.model

import androidx.compose.runtime.Immutable

/**
 * Six core events under Programs -> Events (رویدادها).
 * All internal identifiers remain in English; user-facing copy is strictly Persian (Farsi).
 */
enum class MokEventKey(
    val key: String,
    val titleFa: String,
    val defaultDescriptionFa: String,
    val badgeFa: String,
    val supportsCalendar: Boolean = false
) {
    ORG_MUSIC_EVENTS(
        key = "ORG_MUSIC_EVENTS",
        titleFa = "رویدادهای موسیقی تشکل",
        defaultDescriptionFa = "رویدادهای موسیقی تشکل با ثبت‌نام مجزا برای نوازندگان و گروه‌های اجرایی و تماشاگران علاقه‌مند.",
        badgeFa = "صحنه و اجراهای تشکل",
        supportsCalendar = false
    ),
    FREE_THINKING_CHAIRS(
        key = "FREE_THINKING_CHAIRS",
        titleFa = "کرسی‌های آزاداندیشی",
        defaultDescriptionFa = "در این رویداد یک دیدگاه مورد بررسی و مناظره قرار می‌گیرد. افراد نظر موافق یا مخالف خود را بیان می‌کنند و علاقه‌مندان به شرکت در مناظره، پس از اعلام آمادگی به‌عنوان سخنران و محقق، تیم خود را تشکیل می‌دهند و در حضور داوران به مناظره می‌پردازند. در نهایت، داوران برنده مناظره را اعلام می‌کنند و این کرسی به پایان می‌رسد.",
        badgeFa = "گفتگو و مناظره علمی و هنری",
        supportsCalendar = false
    ),
    OUN_BA_MAN(
        key = "OUN_BA_MAN",
        titleFa = "پویش اون با من",
        defaultDescriptionFa = "در این پویش قصد داریم کاستی‌های کرمانشاه را در زمینه موسیقی پوشش دهیم. در اینجا کاستی‌ها عنوان می‌شوند و هر کس برحسب توانایی و علاقه‌مندی خود می‌تواند با فشردن دکمه \"اون با من\"، مسئولیت برطرف‌کردن آن کاستی را بر عهده بگیرد.\n\nنیازمندی‌های این شهر در زمینه گروه‌نوازی نیز در این بخش نمایش داده می‌شوند.",
        badgeFa = "مسئولیت‌پذیری اجتماعی و هنری",
        supportsCalendar = false
    ),
    NO_WINNER_CONTEST(
        key = "NO_WINNER_CONTEST",
        titleFa = "مسابقه بی‌برنده",
        defaultDescriptionFa = "این مسابقه میان نوازندگانی برگزار می‌شود که به درک بالایی از توانایی رسیده‌اند که توانسته‌اند جنبهی مسابقه و برنده بودن را از میان بردارند و با تبادل توانایی و هنر موسیقی خود حال دل مردم و خودشان را خوب کنند. آنها نیاز از جایزه و دریافت حس خوب برنده شدن با تماشاچیان بدون نگرانی از قضاوت شدن ارتباط مستقیم برقرار میکنند.",
        badgeFa = "تبادل هنر بدون قضاوت",
        supportsCalendar = true
    ),
    PANJEREH(
        key = "PANJEREH",
        titleFa = "رویداد پنجره",
        defaultDescriptionFa = "پنجره نام بخشی از خانه است که با وجود یک کارایی اما دو نقش متفاوت را ایفا می‌نماید. به طوری که اگر از بیرون به داخل نگاه کنیم چیزهایی می‌بینیم که هیچ اشتراکی جز پنجره برای آنها با نگاه از داخل به بیرون پنجره ندارد. این رویداد همانند پنجره هر تماشاگری را به دیدی منتقل می‌کند که به آن تعلق دارد.",
        badgeFa = "دریچه دو سویه نگاه و تجربه",
        supportsCalendar = true
    ),
    MUSIC_NIGHTS(
        key = "MUSIC_NIGHTS",
        titleFa = "شب‌های موسیقی",
        defaultDescriptionFa = "این رویداد مناسب هنرجویان و افراد با استعدادی است که میخواهند با اجرای نیمه رسمی به این درک برسند که نظر افرادی که با آنها آشنایی ندارند درباره اجرایشان چیست.",
        badgeFa = "اجرای نیمه‌رسمی و بازخورد مخاطب",
        supportsCalendar = true
    );

    companion object {
        fun fromKey(raw: String?): MokEventKey? =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class EventParticipationRole(
    val key: String,
    val titleFa: String,
    val actionLabelFa: String,
    val sqlRequestType: String,
    val entitlementKey: String = "",
    val isOpenRole: Boolean = false,
    val requiresExpertApproval: Boolean = false
) {
    MUSICIAN(
        key = "MUSICIAN",
        titleFa = "نوازندگان",
        actionLabelFa = "ثبت درخواست برای نوازندگان",
        sqlRequestType = "EVENT_PARTICIPANT"
    ),
    ENSEMBLE(
        key = "ENSEMBLE",
        titleFa = "گروه‌های اجرایی",
        actionLabelFa = "ثبت درخواست برای گروه‌های اجرایی",
        sqlRequestType = "EVENT_PARTICIPANT"
    ),
    INTERESTED_SPECTATOR(
        key = "INTERESTED_SPECTATOR",
        titleFa = "تماشاگران علاقه‌مند",
        actionLabelFa = "ثبت درخواست برای تماشاگران علاقه‌مند",
        sqlRequestType = "EVENT_SPECTATOR",
        isOpenRole = true
    ),
    DEBATE_VOTE_AGREE(
        key = "DEBATE_VOTE_AGREE",
        titleFa = "رای موافق",
        actionLabelFa = "رای موافق",
        sqlRequestType = "CHAIR_ATTENDEE",
        entitlementKey = "CHAIR_VOTER",
        isOpenRole = true
    ),
    DEBATE_VOTE_DISAGREE(
        key = "DEBATE_VOTE_DISAGREE",
        titleFa = "رای مخالف",
        actionLabelFa = "رای مخالف",
        sqlRequestType = "CHAIR_ATTENDEE",
        entitlementKey = "CHAIR_VOTER",
        isOpenRole = true
    ),
    DEBATER_AGREE(
        key = "DEBATER_AGREE",
        titleFa = "مناظره‌کننده موافق",
        actionLabelFa = "درخواست شرکت به عنوان مناظره کننده موافق",
        sqlRequestType = "CHAIR_SPEAKER",
        entitlementKey = "CHAIR_SPEAKER",
        requiresExpertApproval = true
    ),
    DEBATER_OPPOSE(
        key = "DEBATER_OPPOSE",
        titleFa = "مناظره‌کننده مخالف",
        actionLabelFa = "درخواست شرکت به عنوان مناظره کننده مخالف",
        sqlRequestType = "CHAIR_SPEAKER",
        entitlementKey = "CHAIR_SPEAKER",
        requiresExpertApproval = true
    ),
    DEBATER_AMBASSADOR(
        key = "DEBATER_AMBASSADOR",
        titleFa = "سفیر کرسی آزاداندیشی",
        actionLabelFa = "درخواست نقش سفیر کرسی آزاداندیشی",
        sqlRequestType = "CHAIR_AMBASSADOR",
        entitlementKey = "CHAIR_AMBASSADOR",
        requiresExpertApproval = true
    ),
    DEBATER_RESEARCHER(
        key = "DEBATER_RESEARCHER",
        titleFa = "محقق کرسی آزاداندیشی",
        actionLabelFa = "درخواست نقش محقق کرسی آزاداندیشی",
        sqlRequestType = "CHAIR_RESEARCHER",
        entitlementKey = "CHAIR_RESEARCHER",
        requiresExpertApproval = true
    ),
    OUN_BA_MAN_COMMITMENT(
        key = "OUN_BA_MAN_COMMITMENT",
        titleFa = "پذیرش مسئولیت «اون با من»",
        actionLabelFa = "اون با من",
        sqlRequestType = "CAMPAIGN"
    ),
    PERFORMER(
        key = "PERFORMER",
        titleFa = "اجراکننده",
        actionLabelFa = "درخواست شرکت به عنوان اجراکننده",
        sqlRequestType = "EVENT_PARTICIPANT",
        requiresExpertApproval = true
    ),
    SPECTATOR(
        key = "SPECTATOR",
        titleFa = "تماشاگر",
        actionLabelFa = "حضور آزاد به عنوان تماشاگر",
        sqlRequestType = "EVENT_SPECTATOR",
        isOpenRole = true
    ),
    PANJEREH_BUILDER(
        key = "PANJEREH_BUILDER",
        titleFa = "سازنده رویداد پنجره",
        actionLabelFa = "حضور آزاد به عنوان سازنده رویداد پنجره",
        sqlRequestType = "PANJEREH_BUILDER",
        entitlementKey = "PANJEREH_BUILDER",
        isOpenRole = true
    ),
    SUSPEND(
        key = "SUSPEND",
        titleFa = "ساسپند",
        actionLabelFa = "درخواست شرکت به عنوان ساسپند",
        sqlRequestType = "EVENT_PARTICIPANT"
    );

    companion object {
        fun fromKey(raw: String?): EventParticipationRole? =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) }

        fun entitlementKeyFor(eventKey: MokEventKey, role: EventParticipationRole, subRole: String = ""): String {
            if (role.entitlementKey.isNotBlank() && role != DEBATER_AGREE && role != DEBATER_OPPOSE) {
                return role.entitlementKey
            }
            return when (eventKey) {
                MokEventKey.FREE_THINKING_CHAIRS -> when {
                    subRole.equals("AMBASSADOR", true) -> "CHAIR_AMBASSADOR"
                    subRole.equals("RESEARCHER", true) -> "CHAIR_RESEARCHER"
                    role == DEBATER_AMBASSADOR -> "CHAIR_AMBASSADOR"
                    role == DEBATER_RESEARCHER -> "CHAIR_RESEARCHER"
                    role == DEBATER_AGREE || role == DEBATER_OPPOSE -> "CHAIR_SPEAKER"
                    else -> "CHAIR_VOTER"
                }
                MokEventKey.MUSIC_NIGHTS -> when (role) {
                    PERFORMER, MUSICIAN, ENSEMBLE -> "MUSIC_NIGHTS_PERFORMER"
                    else -> "MUSIC_NIGHTS_VIEWER"
                }
                MokEventKey.NO_WINNER_CONTEST -> when (role) {
                    PERFORMER, MUSICIAN, ENSEMBLE -> "BIBARANDEH_PERFORMER"
                    else -> "BIBARANDEH_VIEWER"
                }
                MokEventKey.PANJEREH -> when (role) {
                    PERFORMER, MUSICIAN, ENSEMBLE -> "PANJEREH_PERFORMER"
                    PANJEREH_BUILDER, SUSPEND -> "PANJEREH_BUILDER"
                    else -> "PANJEREH_VIEWER"
                }
                else -> role.entitlementKey
            }
        }
    }
}

enum class EventApplicationStatus(
    val key: String,
    val labelFa: String
) {
    PENDING("PENDING", "در انتظار بررسی"),
    APPROVED("APPROVED", "تأیید شده"),
    REJECTED("REJECTED", "رد شده"),
    SUSPENDED("SUSPENDED", "معلق");

    companion object {
        fun fromKey(raw: String?): EventApplicationStatus = when (raw?.trim()?.uppercase()) {
            "APPROVED" -> APPROVED
            "REJECTED" -> REJECTED
            "SUSPENDED" -> SUSPENDED
            else -> PENDING
        }
    }
}

@Immutable
data class EventCustomContentBlock(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val body: String = "",
    val imageUrl: String = "",
    val buttonLabel: String = "",
    val enabled: Boolean = true,
    val order: Int = 0
)

@Immutable
data class EventBannerConfig(
    val eventKey: String = "",
    val headline: String = "",
    val subtitle: String = "",
    val imageUrl: String = "",
    val badgeText: String = "",
    val ctaText: String = "",
    val descriptionOverride: String = "",
    val pageTitle: String = "",
    val extraDescription: String = "",
    val announcementText: String = "",
    val accordionTitle: String = "",
    val buttonLabels: Map<String, String> = emptyMap(),
    val sectionOrder: List<String> = emptyList(),
    val disabledSections: List<String> = emptyList(),
    val customSections: List<EventCustomContentBlock> = emptyList(),
    val active: Boolean = true
) {
    fun isSectionEnabled(sectionId: String): Boolean =
        disabledSections.none { it.equals(sectionId, ignoreCase = true) }

    fun buttonLabelOr(key: String, default: String): String =
        buttonLabels[key]?.takeIf { it.isNotBlank() } ?: default

    fun resolvedTitle(defaultTitle: String): String =
        pageTitle.takeIf { it.isNotBlank() } ?: defaultTitle

    fun orderedCustomSections(): List<EventCustomContentBlock> =
        customSections.filter { it.enabled }.sortedBy { it.order }
}

@Immutable
data class EventCalendarEntry(
    val id: String = "",
    val eventKey: String = "", // NO_WINNER_CONTEST, PANJEREH, MUSIC_NIGHTS
    val jalaliYear: Int = 1405,
    val jalaliMonth: Int = 1, // 1..12
    val jalaliDay: Int = 1,   // 1..31
    val title: String = "",
    val description: String = "",
    val timeText: String = "",
    val endTimeText: String = "",
    val location: String = "",
    val exactAddress: String = "",
    val extraInfo: String = "",
    val bannerImageUrl: String = "",
    val active: Boolean = true
) {
    fun formattedJalaliDateFa(): String {
        val mName = com.example.util.JalaliCalendar.persianMonthName(jalaliMonth)
        return com.example.util.JalaliCalendar.toPersianDigits("$jalaliDay $mName $jalaliYear")
    }

    fun formattedTimeRangeFa(): String {
        val start = timeText.trim()
        val end = endTimeText.trim()
        val raw = when {
            start.isNotBlank() && end.isNotBlank() && end != start -> "$start تا $end"
            else -> start.ifBlank { end }
        }
        return com.example.util.JalaliCalendar.toPersianDigits(raw)
    }
}

@Immutable
data class DebateTopicConfig(
    val chairId: String = "debate_main",
    val title: String = "کرسی آزاداندیشی موسیقی کرمانشاه",
    val viewpointTitle: String = "",
    val viewpointText: String = "",
    val agreeTeamName: String = "تیم موافق دیدگاه",
    val opposeTeamName: String = "تیم مخالف دیدگاه",
    val scheduleText: String = "",
    val judgesSummary: String = "",
    val status: String = "OPEN", // OPEN, IN_DEBATE, COMPLETED
    val winnerSide: String = "",   // "", "AGREE", "OPPOSE", "DRAW"
    val finalResultText: String = "",
    val active: Boolean = true
)

@Immutable
data class DebateParticipantRecord(
    val id: String = "",
    val chairId: String = "debate_main",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val side: String = "AGREE", // AGREE, OPPOSE
    val participationKind: String = "VOTER", // VOTER, DEBATER
    val debaterSubRole: String = "", // SPEAKER (سخنران), RESEARCHER (محقق)
    val teamName: String = "",
    val statement: String = "",
    val statusKey: String = EventApplicationStatus.PENDING.key,
    val adminNote: String = "",
    val createdAtText: String = ""
)

@Immutable
data class OunBaManViewpoint(
    val id: String = "",
    val authorUserId: String = "",
    val authorName: String = "",
    val authorPhone: String = "",
    val title: String = "",
    val statement: String = "",
    val approved: Boolean = true,
    val visibility: String = "VISIBLE", // VISIBLE | HIDDEN
    val createdAtText: String = "",
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    val adminReply: OunBaManAdminReply? = null
) {
    val isHidden: Boolean
        get() = visibility.equals("HIDDEN", ignoreCase = true) || !approved
}

enum class OunBaManNeedStatus(val key: String, val labelFa: String) {
    OPEN("OPEN", "نیازمند داوطلب"),
    ACCEPTED("ACCEPTED", "پذیرفته‌شده با «اون با من»"),
    IN_PROGRESS("IN_PROGRESS", "در حال پیگیری و اجرا"),
    COMPLETED("COMPLETED", "برطرف‌شده و تکمیل");

    companion object {
        fun fromKey(raw: String?): OunBaManNeedStatus =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: OPEN
    }
}

@Immutable
data class OunBaManNeedItem(
    val id: String = "",
    val title: String = "",
    val shortDescription: String = "",
    val city: String = "کرمانشاه",
    val category: String = "نیازمندی موسیقی",
    val contentType: String = OunBaManContentType.TEXT.key,
    val urgencyLevel: String = OunBaManUrgencyLevel.NORMAL.key,
    val publicationStatus: String = OunBaManPublicationStatus.PUBLISHED.key,
    val description: String = "",
    val requiredSkills: String = "",
    val requiredEquipment: String = "",
    val opportunities: String = "",
    val additionalInfo: String = "",
    val participationRequirements: String = "",
    val contactPhone: String = "",
    val externalLink: String = "",
    val coverImageUrl: String = "",
    val mediaItems: List<OunBaManMediaItem> = emptyList(),
    val imageUrls: List<String> = emptyList(),
    val videoUrl: String = "",
    val videoTitle: String = "",
    val videoDescription: String = "",
    val videoCoverUrl: String = "",
    val promoText: String = "",
    val invitationText: String = "",
    val linkedNeedId: String = "",
    val linkedNeedTitle: String = "",
    val isBandRequirement: Boolean = false,
    val totalCapacity: Int = 0,
    val registeredCount: Int = 0,
    val viewCount: Long = 0L,
    val isArchived: Boolean = false,
    val campaignStatusKey: String = OunBaManCampaignStatus.ACTIVE.key,
    val statusKey: String = OunBaManNeedStatus.OPEN.key,
    val responsibleUserId: String = "",
    val responsibleName: String = "",
    val responsiblePhone: String = "",
    val acceptanceNote: String = "",
    val adminNotes: String = "",
    val createdByAdminName: String = "",
    val updatedByAdminName: String = "",
    val publishedAtMs: Long = 0L,
    val sortOrder: Long = 1L,
    val active: Boolean = true,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    val parsedCampaignStatus: OunBaManCampaignStatus
        get() = if (!active) OunBaManCampaignStatus.HIDDEN else OunBaManCampaignStatus.fromKey(campaignStatusKey)

    val parsedContentType: OunBaManContentType
        get() = OunBaManContentType.fromKey(contentType)

    val parsedUrgencyLevel: OunBaManUrgencyLevel
        get() = OunBaManUrgencyLevel.fromKey(urgencyLevel)

    val parsedPublicationStatus: OunBaManPublicationStatus
        get() = OunBaManPublicationStatus.fromKey(publicationStatus.ifBlank { campaignStatusKey })

    val resolvedCoverUrl: String
        get() = coverImageUrl.ifBlank { mediaItems.firstOrNull { it.isFeatured }?.url ?: imageUrls.firstOrNull().orEmpty() }

    val remainingCapacity: Int
        get() = if (totalCapacity > 0) (totalCapacity - registeredCount).coerceAtLeast(0) else -1

    val isFull: Boolean
        get() = parsedCampaignStatus == OunBaManCampaignStatus.FULL ||
            (totalCapacity > 0 && registeredCount >= totalCapacity)

    val isParticipationOpen: Boolean
        get() = parsedCampaignStatus == OunBaManCampaignStatus.ACTIVE && !isFull &&
            parsedPublicationStatus == OunBaManPublicationStatus.PUBLISHED && !isArchived
}

@Immutable
data class EventRegistrationApplication(
    val id: String = "",
    val eventKey: String = "",
    val eventTitle: String = "",
    val participationRoleKey: String = "",
    val participationRoleLabel: String = "",
    val applicantUserId: String = "",
    val applicantName: String = "",
    val phone: String = "",
    val city: String = "کرمانشاه",
    val instrumentOrSkill: String = "",
    val ensembleName: String = "",
    val ensembleMemberCount: String = "",
    val debaterSubRole: String = "", // سخنران / محقق
    val relatedNeedId: String = "",
    val relatedNeedTitle: String = "",
    val selectedDateLabel: String = "",
    val notes: String = "",
    val statusKey: String = EventApplicationStatus.PENDING.key,
    val adminNotes: String = "",
    val submittedAtText: String = "",
    val createdAtEpochMs: Long = 0L
)

object EventsRedesignSeedData {
    val defaultBannerConfigs: List<EventBannerConfig> = listOf(
        EventBannerConfig(
            eventKey = MokEventKey.ORG_MUSIC_EVENTS.key,
            headline = "صحنه تخصصی اجراهای تشکل‌های موسیقی MOK",
            subtitle = "فراخوان حضور نوازندگان مستقل، گروه‌های اجرایی و تماشاگران علاقه‌مند در رویدادهای تشکل.",
            badgeText = "رویداد ۱ • موسیقی تشکل",
            ctaText = "انتخاب دسته‌بندی مشارکت",
            active = true
        ),
        EventBannerConfig(
            eventKey = MokEventKey.FREE_THINKING_CHAIRS.key,
            headline = "تالار گفتگوی آزاد و مناظره تخصصی موسیقی",
            subtitle = "دیدگاه محوری را بررسی کنید، موضع خود را ثبت کنید یا در تیم سخنرانان و محققان شرکت نمایید.",
            badgeText = "رویداد ۲ • کرسی‌های آزاداندیشی",
            ctaText = "ورود به مناظره",
            active = true
        ),
        EventBannerConfig(
            eventKey = MokEventKey.OUN_BA_MAN.key,
            headline = "پویش مردمی و تخصصی رفع کاستی‌های موسیقی کرمانشاه",
            subtitle = "کاستی‌های شهر را ببینید، دیدگاه خود را بنویسید و با دکمه «اون با من» مسئولیت اجرا را بر عهده بگیرید.",
            badgeText = "رویداد ۳ • پویش اون با من",
            ctaText = "پذیرش مسئولیت",
            active = true
        ),
        EventBannerConfig(
            eventKey = MokEventKey.NO_WINNER_CONTEST.key,
            headline = "رویداد «مسابقه بی‌برنده» — تبادل خالصانه هنر موسیقی",
            subtitle = "اجرای بدون رقابت و بدون قضاوت برای حال خوش هنرمندان و مخاطبان کرمانشاه.",
            badgeText = "رویداد ۴ • مسابقه بی‌برنده",
            ctaText = "مشاهده تقویم و ثبت درخواست",
            active = true
        ),
        EventBannerConfig(
            eventKey = MokEventKey.PANJEREH.key,
            headline = "رویداد هنری «پنجره» — یک قاب و دو نگاه متفاوت",
            subtitle = "تجربه‌ای دو سویه از بیرون به درون و از درون به بیرون؛ تماشاگران به دیدگاه متناسب خود منتقل می‌شوند.",
            badgeText = "رویداد ۵ • پنجره",
            ctaText = "بررسی تقویم و درخواست مشارکت",
            active = true
        ),
        EventBannerConfig(
            eventKey = MokEventKey.MUSIC_NIGHTS.key,
            headline = "رویداد «شب‌های موسیقی» کرمانشاه",
            subtitle = "فرصت اجرای نیمه‌رسمی برای هنرجویان و استعدادهای تازه و دریافت بازخورد واقعی از تماشاگران.",
            badgeText = "رویداد ۶ • شب‌های موسیقی",
            ctaText = "انتخاب تاریخ و ثبت درخواست",
            active = true
        )
    )

    // Note: PANJEREH must start with ZERO calendar dates so NO fictional dates are ever rendered.
    val defaultCalendarEntries: List<EventCalendarEntry> = listOf(
        EventCalendarEntry(
            id = "cal_nowinner_1",
            eventKey = MokEventKey.NO_WINNER_CONTEST.key,
            jalaliYear = 1405,
            jalaliMonth = 1,
            jalaliDay = 18,
            title = "نشست تبادل نغمه‌های سنتی و کُردی — مسابقه بی‌برنده",
            description = "هم‌نوازی و تبادل هنر میان نوازندگان بدون امتیازدهی و رتبه‌بندی.",
            timeText = "۱۸:۳۰",
            location = "تالار فرهنگ و هنر کرمانشاه",
            active = true
        ),
        EventCalendarEntry(
            id = "cal_nights_1",
            eventKey = MokEventKey.MUSIC_NIGHTS.key,
            jalaliYear = 1405,
            jalaliMonth = 1,
            jalaliDay = 25,
            title = "شب‌های موسیقی کرمانشاه — اجرای نیمه‌رسمی هنرجویان",
            description = "اجرای آزاد هنرجویان مستعد در برابر مخاطبان تازه و دریافت بازخورد بی‌واسطه.",
            timeText = "۱۹:۰۰",
            location = "سالن انتظار کرمانشاه",
            active = true
        )
    )

    val defaultDebateTopic = DebateTopicConfig(
        chairId = "debate_main",
        title = "کرسی آزاداندیشی موسیقی کرمانشاه",
        viewpointTitle = "",
        viewpointText = "",
        agreeTeamName = "تیم موافق دیدگاه",
        opposeTeamName = "تیم مخالف دیدگاه",
        scheduleText = "",
        judgesSummary = "",
        status = "OPEN",
        winnerSide = "",
        finalResultText = ""
    )

    val defaultOunBaManViewpoints: List<OunBaManViewpoint> = emptyList()

    val defaultOunBaManNeeds: List<OunBaManNeedItem> = emptyList()
}
