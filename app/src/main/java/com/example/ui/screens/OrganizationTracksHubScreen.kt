package com.example.ui.screens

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
import com.example.data.model.UserPosition
import com.example.data.model.Venue
import com.example.data.model.Workshop
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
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
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = DarkBrown,
                fontWeight = FontWeight.Bold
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
        Text(
            text = question,
            style = MaterialTheme.typography.labelMedium,
            color = DeepGold,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = answer,
            style = MaterialTheme.typography.bodySmall,
            color = DarkBrown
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
        Text("بازگشت به صفحه انتخاب تشکل", color = DarkBrown, fontWeight = FontWeight.Bold)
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
                Text(
                    text = "عضویت ثبت‌شده: ${trackTitleFa(mem.trackKey)}${if (mem.subUnit.isNotBlank()) " (${mem.subUnit})" else ""} • ${membershipStatusFa(mem.status)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold,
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
    "ANGELS" -> "انجلز (Angels)"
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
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
                Text(
                    text = "۴. وضعیت عضویت شما در این بخش: $statusText",
                    style = MaterialTheme.typography.labelMedium,
                    color = statusColor,
                    fontWeight = FontWeight.Bold,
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
                    Text("ورود به فضای تخصصی و خانه‌های ساز", fontWeight = FontWeight.Bold)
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
                    Text(
                        text = if (specMembership?.status.equals("PENDING", ignoreCase = true)) {
                            "درخواست تخصصی ثبت شده است (به‌روزرسانی)"
                        } else {
                            "ثبت درخواست عضویت تخصصی برای بررسی مدیریت"
                        },
                        color = DarkBrown,
                        fontWeight = FontWeight.SemiBold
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
            Text(title, style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
            Text(
                text = "داده‌های زنده از بخش‌های مرکزی: اجراها و رویدادها (${activeEvents.size}) • کارگاه‌ها (${activeWorkshops.size}) • تالارها و باشگاه‌ها (${activeVenues.size}) • فروشگاه‌ها (${activeStores.size}) • ویدئوهای آپارات (${approvedVideos.size})",
                style = MaterialTheme.typography.labelMedium,
                color = DeepGold
            )

            if (activeEvents.isNotEmpty()) {
                MusicalRhythmDivider(accentColor = accent)
                Text("اجراها و برنامه‌های جاری", style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Bold)
                activeEvents.take(2).forEach { ev ->
                    Text("• ${ev.title} — ${ev.dateText} (${ev.location})", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                }
            }

            if (activeWorkshops.isNotEmpty()) {
                Text("کارگاه‌های آموزشی متصل", style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Bold)
                activeWorkshops.take(2).forEach { ws ->
                    Text("• ${ws.title} • استاد: ${ws.instructor} (${ws.priceText})", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                }
            }

            if (activeStores.isNotEmpty()) {
                Text("فروشگاه‌ها و محصولات همکار", style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Bold)
                activeStores.take(2).forEach { st ->
                    val prod = st.products.ifBlank { st.services }
                    Text(
                        text = "• ${st.name}${if (prod.isNotBlank()) " — محصولات: $prod" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown
                    )
                }
            }

            if (activeVenues.isNotEmpty()) {
                Text("فضاهای اجرا (تالارها، کلوب‌ها، باشگاه‌ها و خانه‌ها)", style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Bold)
                activeVenues.take(2).forEach { v ->
                    Text("• ${v.name} (${v.address.ifBlank { v.activityType }})", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onOpenPerformances,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("اجراها و فضاها", color = DarkBrown, maxLines = 1) }
                OutlinedButton(
                    onClick = onOpenPrograms,
                    border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("برنامه‌ها و کارگاه‌ها", color = DarkBrown, maxLines = 1) }
                OutlinedButton(
                    onClick = onOpenStores,
                    border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("فروشگاه‌ها", color = DarkBrown, maxLines = 1) }
            }

            approvedVideos.firstOrNull()?.let { video ->
                Button(
                    onClick = { onOpenVideo(video.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = GoldAccent)
                    Spacer(Modifier.width(8.dp))
                    Text("تماشای ویدئوی آپارات: ${video.title}", fontWeight = FontWeight.Bold, maxLines = 1)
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
            Text(
                text = "پیوند طبیعی با سایر بخش‌های جامعه موسیقی",
                style = MaterialTheme.typography.titleSmall,
                color = DarkBrown,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "بدون محدودیت می‌توانید میان تشکل‌های دیگر، اطلس موسیقی، بخش انجلز و معرفی MOK جابه‌جا شوید.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (currentSectorKey != "STUDENT_SCHOOL" && onOpenStudentSector != null) {
                    AssistChip(onClick = onOpenStudentSector, label = { Text("تشکل دانش‌آموزی") })
                }
                if (currentSectorKey != "UNIVERSITY" && onOpenUniversitySector != null) {
                    AssistChip(onClick = onOpenUniversitySector, label = { Text("تشکل‌های دانشجویی") })
                }
                if (currentSectorKey != "CIVIC" && onOpenCivicSector != null) {
                    AssistChip(onClick = onOpenCivicSector, label = { Text("تشکل شهروندان آزاد") })
                }
                if (currentSectorKey != "MUSICIANS" && onOpenMusiciansSector != null) {
                    AssistChip(onClick = onOpenMusiciansSector, label = { Text("تشکل نوازندگان و موزیسین‌های خارج از مجموعه") })
                }
                AssistChip(
                    onClick = { onOpenPosition(UserPosition.ATLAS) },
                    leadingIcon = { Icon(Icons.Default.Explore, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp)) },
                    label = { Text("اطلس موسیقی") }
                )
                AssistChip(
                    onClick = { onOpenPosition(UserPosition.ANGELS) },
                    label = { Text("بخش انجلز") }
                )
                if (onOpenAboutBtmo != null) {
                    AssistChip(onClick = onOpenAboutBtmo, label = { Text("آشنایی با MOK") })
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
                benefits = "همکاری میان دانشگاه‌ها، فروشگاه‌ها، تالارها و رویدادهای مشترک",
                difference = "دارای زیرمجموعه کانون هنری دانشگاه آزاد و صفحه پویای دانشگاه‌های جدید",
                accent = ClassicalNavy,
                icon = Icons.Default.Apartment
            ),
            SectorTrackOverview(
                key = "CIVIC",
                title = "تشکل شهروندان آزاد",
                audience = "عموم شهروندان کرمانشاه، مخاطبان کنسرت‌ها و هنردوستان شهری",
                eligibility = "عضویت آزاد عمومی و امکان مشارکت تخصصی در کلوب‌ها و رویدادها",
                activities = "هماهنگی اجراها، معرفی تالارها، فروشگاه‌ها، برنامه‌ها، پویش‌ها و برگ\u200Cریزان",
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
            .background(CreamBg),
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
                    Text(
                        text = "تشکل مناسب خود را انتخاب کنید",
                        style = MaterialTheme.typography.headlineSmall,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("org_tracks_title")
                    )
                    Text(
                        text = "می‌توانید هم‌زمان در چند تشکل یا مسیر مختلف عضو شوید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    if (memberships.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = GoldAccent.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, GoldAccent)
                        ) {
                            Text(
                                text = "تعداد عضویت‌ها / درخواست‌های فعال شما: ${memberships.size} مورد",
                                style = MaterialTheme.typography.labelMedium,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold,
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
                                Text(track.title, style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                                Text("تشکل‌های ثبت‌شده در این بخش: $countInSector", style = MaterialTheme.typography.labelSmall, color = DeepGold)
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = track.accent)
                        }
                        Text("مخاطب: ${track.audience}", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                        Text("شرایط عضویت: ${track.eligibility}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("فعالیت‌ها و خدمات: ${track.activities}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("مزایا: ${track.benefits}", style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                        Text("تفاوت کلیدی: ${track.difference}", style = MaterialTheme.typography.labelMedium, color = track.accent, fontWeight = FontWeight.Bold)
                        Button(
                            onClick = { openAction(track.key) },
                            colors = ButtonDefaults.buttonColors(containerColor = track.accent, contentColor = WarmWhite),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_sector_btn_${track.key}")
                        ) {
                            Text("ورود به ${track.title}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (canAccessTeamForum && onOpenTeamForum != null) {
                item(key = "org_hub_private_team_forum") {
                    BetmoLuxuryGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("org_hub_team_forum_card"),
                        shape = RoundedCornerShape(20.dp),
                        borderStroke = BorderStroke(1.4.dp, GoldAccent),
                        onClick = onOpenTeamForum
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(LuxuryBlack.copy(alpha = 0.94f))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "تالار هم‌اندیشی و مدیریت MOK",
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldLight,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "فضای اختصاصی تعامل، هم‌اندیشی و هماهنگی مالک و اعضای مجاز مدیریت MOK",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmWhite.copy(alpha = 0.92f)
                            )
                            Button(
                                onClick = onOpenTeamForum,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldAccent,
                                    contentColor = LuxuryBlack
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("org_hub_open_team_forum_btn")
                            ) {
                                Text("ورود به تالار (مخصوص اعضای مجاز)", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item { BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact) }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}
