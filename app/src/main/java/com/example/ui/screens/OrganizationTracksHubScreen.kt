package com.example.ui.screens

import com.example.ui.cms.MokText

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ContactSettings
import com.example.data.model.MediaItem
import com.example.data.model.MusicEvent
import com.example.data.model.OrganizationItem
import com.example.data.model.OrganizationMembershipItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.Store
import com.example.data.model.TeamForumAccessStatus
import com.example.data.model.UserPosition
import com.example.data.model.Venue
import com.example.data.model.Workshop
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.ManagementForumEntryCard
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.ContemporaryTeal
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

private data class SectorTrackOverview(
    val key: String,
    val title: String,
    val audience: String,
    val eligibility: String,
    val activities: String,
    val benefits: String,
    val difference: String,
    val accent: Color,
    val icon: ImageVector
)

internal data class SectorIntroDetails(
    val suitableFor: String,
    val whoCanJoin: String,
    val activities: String,
    val memberBenefits: String,
    val difference: String,
    val howToJoin: String
)

@Composable
internal fun SectorIntroGuideCard(
    title: String,
    accent: Color,
    details: SectorIntroDetails,
    tag: String
) {
    BetmoLuxuryGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        shape = RoundedCornerShape(18.dp),
        borderStroke = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MokText(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            SectorGuideRow("۱. مناسب چه افرادی است؟", details.suitableFor)
            SectorGuideRow("۲. چه کسانی می‌توانند وارد شوند؟", details.whoCanJoin)
            SectorGuideRow("۳. چه فعالیت‌هایی انجام می‌شود؟", details.activities)
            SectorGuideRow("۴. چه امکاناتی در اختیار اعضاست؟", details.memberBenefits)
            SectorGuideRow("۵. چه تفاوتی با سایر تشکل‌ها دارد؟", details.difference)
            SectorGuideRow("۶. چگونه می‌توان عضو شد؟", details.howToJoin)
        }
    }
}

@Composable
internal fun SectorGuideRow(question: String, answer: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        MokText(
            text = question,
            style = MaterialTheme.typography.labelMedium,
            color = DeepGold,
            fontWeight = FontWeight.Normal
        )
        MokText(
            text = answer,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary
        )
    }
}

@Composable
internal fun BackToOrgTracksButton(
    onBackToOrgTracks: () -> Unit,
    accent: Color
) {
    OutlinedButton(
        onClick = onBackToOrgTracks,
        border = BorderStroke(1.2.dp, accent),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("back_to_org_tracks_btn")
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = accent)
        Spacer(Modifier.width(8.dp))
        MokText("بازگشت به صفحه انتخاب تشکل", color = TextPrimary, fontWeight = FontWeight.Normal)
    }
}

@Composable
internal fun MembershipBadgesSummary(
    memberships: List<OrganizationMembershipItem>,
    accent: Color
) {
    if (memberships.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        memberships.forEach { mem ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, GoldLight)
            ) {
                MokText(
                    text = "عضویت ثبت‌شده: ${trackTitleFa(mem.trackKey)}${if (mem.subUnit.isNotBlank()) " (${mem.subUnit})" else ""} • ${membershipStatusFa(mem.status)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldLight,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

internal fun trackTitleFa(trackKey: String): String = when (trackKey.uppercase()) {
    "PUBLIC" -> "عضو عمومی"
    "SPECIALIZED" -> "عضو تخصصی"
    "ATLAS" -> "اطلس موسیقی"
    "ANGELS" -> "Angels"
    else -> trackKey
}

internal fun membershipStatusFa(status: String): String = when (status.uppercase()) {
    "APPROVED" -> "تأییدشده"
    "REJECTED" -> "نیاز به بررسی"
    else -> "در انتظار تأیید"
}

@Composable
internal fun SpecializedVerificationCard(
    title: String = "راهنمای مسیر تخصصی و وضعیت احراز",
    accent: Color,
    session: PortalAuthSession,
    hasVerifiedSpecializedAccess: Boolean,
    specMembership: OrganizationMembershipItem?,
    whoCanEnter: String,
    howReviewed: String,
    availableSpaces: String,
    onRequestSpecialized: () -> Unit,
    onRequireAuth: () -> Unit,
    onOpenSpecializedSpace: (() -> Unit)? = null,
    buttonTag: String = "spec_verify_request_btn"
) {
    val statusText = when {
        !session.authenticated -> "ثبت‌نشده (نیازمند ورود و ارسال درخواست تخصصی)"
        hasVerifiedSpecializedAccess -> "تأییدشده — دسترسی تخصصی فعال است"
        specMembership?.status.equals("PENDING", ignoreCase = true) -> "در انتظار بررسی و تأیید مدیریت"
        specMembership?.status.equals("REJECTED", ignoreCase = true) -> "نیازمند بررسی مجدد توسط مدیریت"
        else -> "ثبت‌نشده"
    }
    val statusColor = when {
        hasVerifiedSpecializedAccess -> SuccessGreen
        specMembership?.status.equals("PENDING", ignoreCase = true) -> DeepGold
        else -> StageBurgundy
    }

    BetmoLuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        borderStroke = BorderStroke(1.2.dp, statusColor.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = when {
                        hasVerifiedSpecializedAccess -> Icons.Default.Verified
                        specMembership?.status.equals("PENDING", ignoreCase = true) -> Icons.Default.HourglassTop
                        else -> Icons.Default.Lock
                    },
                    contentDescription = null,
                    tint = statusColor
                )
                MokText(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
            }
            SectorGuideRow("۱. چه کسانی می‌توانند وارد شوند؟", whoCanEnter)
            SectorGuideRow("۲. نحوه درخواست یا بررسی عضویت", howReviewed)
            SectorGuideRow("۳. چه امکاناتی در دسترس قرار می‌گیرد؟", availableSpaces)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = statusColor.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                MokText(
                    text = "۴. وضعیت عضویت شما در این بخش: $statusText",
                    style = MaterialTheme.typography.labelMedium,
                    color = statusColor,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            if (hasVerifiedSpecializedAccess && onOpenSpecializedSpace != null) {
                Button(
                    onClick = onOpenSpecializedSpace,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = WarmWhite),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    MokText("ورود به فضای تخصصی و خانه‌های ساز", fontWeight = FontWeight.Normal)
                }
            } else {
                OutlinedButton(
                    onClick = {
                        if (!session.authenticated) onRequireAuth() else onRequestSpecialized()
                    },
                    border = BorderStroke(1.dp, accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag(buttonTag)
                ) {
                    MokText(
                        text = if (specMembership?.status.equals("PENDING", ignoreCase = true)) {
                            "درخواست تخصصی ثبت شده است (به‌روزرسانی)"
                        } else {
                            "ثبت درخواست عضویت تخصصی برای بررسی مدیریت"
                        },
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
internal fun CentralCatalogFeedCard(
    title: String,
    accent: Color,
    events: List<MusicEvent>,
    workshops: List<Workshop>,
    stores: List<Store>,
    venues: List<Venue>,
    mediaItems: List<MediaItem>,
    onOpenPrograms: () -> Unit,
    onOpenPerformances: () -> Unit,
    onOpenStores: () -> Unit,
    onOpenVideo: (String) -> Unit
) {
    val activeEvents = events.filter { it.status.equals("ACTIVE", ignoreCase = true) || it.status.isBlank() }
    val activeWorkshops = workshops.filter { it.active }
    val activeStores = stores.filter { it.active }
    val activeVenues = venues.filter { it.active }
    val approvedVideos = mediaItems.filter { it.approved && it.active }

    BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MokText(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
            MokText(
                text = "داده‌های زنده از بخش‌های مرکزی: اجراها و رویدادها (${activeEvents.size}) • کارگاه‌ها (${activeWorkshops.size}) • تالارها و باشگاه‌ها (${activeVenues.size}) • نمایشگاه‌ها (${activeStores.size}) • ویدئوهای آپارات (${approvedVideos.size})",
                style = MaterialTheme.typography.labelMedium,
                color = DeepGold
            )

            if (activeEvents.isNotEmpty()) {
                MusicalRhythmDivider(accentColor = accent)
                MokText("اجراها و برنامه‌های جاری", style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Normal)
                activeEvents.take(2).forEach { ev ->
                    MokText("• ${ev.title} — ${ev.dateText} (${ev.location})", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                }
            }

            if (activeWorkshops.isNotEmpty()) {
                MokText("کارگاه‌های آموزشی متصل", style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Normal)
                activeWorkshops.take(2).forEach { ws ->
                    MokText("• ${ws.title} • استاد: ${ws.instructor} (${ws.displayTypeOrPriceLabel()})", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                }
            }

            if (activeStores.isNotEmpty()) {
                MokText("نمایشگاه‌ها و آثار همکار", style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Normal)
                activeStores.take(2).forEach { st ->
                    val prod = st.products.ifBlank { st.services }
                    MokText(
                        text = "• ${st.name}${if (prod.isNotBlank()) " — محصولات: $prod" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }

            if (activeVenues.isNotEmpty()) {
                MokText("فضاهای اجرا (تالارها، کلوب‌ها، باشگاه‌ها و خانه‌ها)", style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Normal)
                activeVenues.take(2).forEach { v ->
                    MokText("• ${v.name} (${v.address.ifBlank { v.activityType }})", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onOpenPerformances,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { MokText("اجراها و فضاها", color = TextPrimary, maxLines = 1) }
                OutlinedButton(
                    onClick = onOpenPrograms,
                    border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { MokText("برنامه‌ها و کارگاه‌ها", color = TextPrimary, maxLines = 1) }
                OutlinedButton(
                    onClick = onOpenStores,
                    border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { MokText("نمایشگاه موسیقی", color = TextPrimary, maxLines = 1) }
            }

            approvedVideos.firstOrNull()?.let { video ->
                Button(
                    onClick = { onOpenVideo(video.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = GoldAccent)
                    Spacer(Modifier.width(8.dp))
                    MokText("تماشای ویدئوی آپارات: ${video.title}", fontWeight = FontWeight.Normal, maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CrossSectorLinksCard(
    accent: Color,
    currentSectorKey: String,
    onOpenStudentSector: (() -> Unit)? = null,
    onOpenUniversitySector: (() -> Unit)? = null,
    onOpenCivicSector: (() -> Unit)? = null,
    onOpenMusiciansSector: (() -> Unit)? = null,
    onOpenIndependentSector: (() -> Unit)? = null,
    onOpenPosition: (UserPosition) -> Unit,
    onOpenAboutBtmo: (() -> Unit)? = null
) {
    BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MokText(
                text = "پیوند طبیعی با سایر بخش‌های جامعه موسیقی",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            MokText(
                text = "بدون محدودیت می‌توانید میان تشکل‌های دیگر، اطلس موسیقی، بخش انجلز و معرفی MOK جابه‌جا شوید.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (currentSectorKey != "STUDENT_SCHOOL" && onOpenStudentSector != null) {
                    AssistChip(onClick = onOpenStudentSector, label = { MokText("تشکل دانش‌آموزی") })
                }
                if (currentSectorKey != "UNIVERSITY" && onOpenUniversitySector != null) {
                    AssistChip(onClick = onOpenUniversitySector, label = { MokText("تشکل‌های دانشجویی") })
                }
                if (currentSectorKey != "CIVIC" && onOpenCivicSector != null) {
                    AssistChip(onClick = onOpenCivicSector, label = { MokText("تشکل شهروندی") })
                }
                if (currentSectorKey != "MUSICIANS" && onOpenMusiciansSector != null) {
                    AssistChip(onClick = onOpenMusiciansSector, label = { MokText("تشکل نوازندگان و موزیسین‌های خارج از مجموعه") })
                }
                AssistChip(
                    onClick = { onOpenPosition(UserPosition.ATLAS) },
                    leadingIcon = { Icon(Icons.Default.Explore, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp)) },
                    label = { MokText("اطلس موسیقی") }
                )
                AssistChip(
                    onClick = { onOpenPosition(UserPosition.ANGELS) },
                    label = { MokText("بخش انجلز") }
                )
                if (onOpenAboutBtmo != null) {
                    AssistChip(onClick = onOpenAboutBtmo, label = { MokText("آشنایی با MOK") })
                }
            }
        }
    }
}

@Composable
fun OrganizationCategoryHubScreen(
    organizations: List<OrganizationItem>,
    memberships: List<OrganizationMembershipItem>,
    contactSettings: ContactSettings,
    onOpenStudentSector: () -> Unit,
    onOpenUniversitySector: () -> Unit,
    onOpenCivicSector: () -> Unit,
    onOpenIndependentSector: () -> Unit = {},
    onOpenContact: () -> Unit,
    onOpenMusiciansSector: () -> Unit = {},
    canAccessTeamForum: Boolean = false,
    teamForumAccessStatus: TeamForumAccessStatus = TeamForumAccessStatus.NONE,
    onOpenTeamForum: (() -> Unit)? = null
) {
    val tracks = remember {
        listOf(
            SectorTrackOverview(
                key = "STUDENT_SCHOOL",
                title = "تشکل دانش‌آموزی",
                audience = "دانش‌آموزان مدارس، هنرستان‌ها، والدین و علاقه‌مندان نوجوان موسیقی",
                eligibility = "حضور در فعالیت‌های مدارس یا عضویت عمومی/تخصصی با امکان عضویت هم‌زمان",
                activities = "استعدادیابی، آموزش پایه، اجراهای مدرسه‌ای، اطلس موسیقی و بخش انجلز",
                benefits = "پرورش منظم استعداد، اتصال به خانه‌های ساز و مسیر مهارت‌آموزی",
                difference = "ساختار چهارگانه ویژه سنین دانش‌آموزی با راهنمایی آموزشی",
                accent = TraditionalJade,
                icon = Icons.Default.School
            ),
            SectorTrackOverview(
                key = "UNIVERSITY",
                title = "تشکل‌های دانشجویی",
                audience = "دانشجویان دانشگاه آزاد اسلامی، علمی‌کاربردی، سایر دانشگاه‌ها و خانواده‌ها",
                eligibility = "عضویت عمومی برای علاقه‌مندان و عضویت تخصصی در کانون‌های هنری و دانشگاهی",
                activities = "کانون هنری دانشگاه آزاد، رویدادهای دانشجویی، آثار و همکاری‌های بین‌دانشگاهی",
                benefits = "همکاری میان دانشگاه‌ها، نمایشگاه‌ها، تالارها و رویدادهای مشترک",
                difference = "دارای زیرمجموعه کانون هنری دانشگاه آزاد و صفحه پویای دانشگاه‌های جدید",
                accent = ClassicalNavy,
                icon = Icons.Default.Apartment
            ),
            SectorTrackOverview(
                key = "CIVIC",
                title = "تشکل شهروندی",
                audience = "عموم شهروندان کرمانشاه، مخاطبان کنسرت‌ها و هنردوستان شهری",
                eligibility = "عضویت آزاد عمومی و امکان مشارکت تخصصی در کلوب‌ها و رویدادها",
                activities = "هماهنگی اجراها، معرفی تالارها، نمایشگاه‌ها، برنامه‌ها، پویش‌ها و برگ\u200Cریزان",
                benefits = "پیوند مستقیم با رویدادهای شهر و مشارکت فرهنگی در جامعه موسیقی",
                difference = "نقطه اتصال زیست فرهنگی شهر با تمام تالارها، خانه‌ها و پویش‌ها",
                accent = ContemporaryTeal,
                icon = Icons.Default.Groups
            ),
            SectorTrackOverview(
                key = "MUSICIANS",
                title = "تشکل نوازندگان و موزیسین‌های خارج از مجموعه",
                audience = "نوازندگان، خوانندگان، مدرسان، آموزشگاه‌های آزاد همکار و موزیسین‌های مستقل استان کرمانشاه",
                eligibility = "عضویت عمومی و تخصصی یکپارچه برای نوازندگان و موزیسین‌های خارج از مجموعه",
                activities = "اتصال مستقیم به گروه‌نوازی، کلوب‌های ۶ سبک، سراهای نوازندگان (۹ خانه ساز) و آموزشگاه‌های همکار",
                benefits = "دسترسی یکپارچه به گروه‌نوازی، کلوب‌ها، سراهای نوازندگان، کانون‌های مستقل و برگ\u200Cریزان",
                difference = "مرکز یکپارچه نوازندگان و موزیسین‌های خارج از مجموعه با اتصال کامل به کل زیست‌بوم MOK",
                accent = StageBurgundy,
                icon = Icons.Default.MusicNote
            )
        )
    }

    val openAction: (String) -> Unit = { key ->
        when (key) {
            "STUDENT_SCHOOL" -> onOpenStudentSector()
            "UNIVERSITY" -> onOpenUniversitySector()
            "CIVIC" -> onOpenCivicSector()
            else -> onOpenMusiciansSector()
        }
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
                .widthIn(max = 760.dp)
                .testTag("org_tracks_hub_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MokText(
                        text = "تشکل مناسب خود را انتخاب کنید",
                        contentKey = "orgs.hub.title",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.testTag("org_tracks_title")
                    )
                    MokText(
                        text = "می‌توانید هم‌زمان در چند تشکل یا مسیر مختلف عضو شوید.",
                        contentKey = "orgs.hub.subtitle",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    if (memberships.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = GoldAccent.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, GoldAccent)
                        ) {
                            MokText(
                                text = "تعداد عضویت‌ها / درخواست‌های فعال شما: ${memberships.size} مورد",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("multi_membership_count_badge")
                            )
                        }
                    }
                }
            }

            items(tracks, key = { it.key }) { track ->
                val countInSector = organizations.count { it.active && it.resolvedSectorKey() == track.key }
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sector_card_${track.key}"),
                    shape = RoundedCornerShape(20.dp),
                    borderStroke = BorderStroke(1.2.dp, track.accent.copy(alpha = 0.45f)),
                    onClick = { openAction(track.key) }
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = track.accent,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(track.icon, contentDescription = null, tint = GoldLight)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                MokText(track.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                                MokText("تشکل‌های ثبت‌شده در این بخش: $countInSector", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = track.accent)
                        }
                        MokText("مخاطب: ${track.audience}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        MokText("شرایط عضویت: ${track.eligibility}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        MokText("فعالیت‌ها و خدمات: ${track.activities}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        MokText("مزایا: ${track.benefits}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        MokText("تفاوت کلیدی: ${track.difference}", style = MaterialTheme.typography.labelMedium, color = track.accent, fontWeight = FontWeight.Normal)
                        Button(
                            onClick = { openAction(track.key) },
                            colors = ButtonDefaults.buttonColors(containerColor = track.accent, contentColor = WarmWhite),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_sector_btn_${track.key}")
                        ) {
                            MokText("ورود به ${track.title}", fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }

            item(key = "org_hub_private_team_forum") {
                ManagementForumEntryCard(
                    canAccessTeamForum = canAccessTeamForum,
                    accessStatus = teamForumAccessStatus,
                    onOpenTeamForum = onOpenTeamForum,
                    cardTestTag = "org_hub_team_forum_card",
                    buttonTestTag = "org_hub_open_team_forum_btn",
                    statusTestTag = "org_hub_team_forum_status"
                )
            }

            item { BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact) }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}
