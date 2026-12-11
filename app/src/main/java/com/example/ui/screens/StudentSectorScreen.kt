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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ContactSettings
import com.example.data.model.MediaItem
import com.example.data.model.MusicEvent
import com.example.data.model.NotableMember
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
import com.example.ui.components.OrganizationAtlasAngelsSection
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentSchoolSectorScreen(
    session: PortalAuthSession,
    organizations: List<OrganizationItem>,
    memberships: List<OrganizationMembershipItem>,
    contactSettings: ContactSettings,
    onRequestMembership: (orgId: String, trackKey: String, subUnit: String) -> Unit,
    onRequireAuth: () -> Unit,
    onOpenPosition: (UserPosition) -> Unit,
    onOpenOrganization: (String) -> Unit,
    onOpenPrograms: () -> Unit,
    onOpenBargRizan: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenPerformances: () -> Unit = {},
    onOpenStores: () -> Unit = {},
    onBackToOrgTracks: () -> Unit = {},
    events: List<MusicEvent> = emptyList(),
    workshops: List<Workshop> = emptyList(),
    stores: List<Store> = emptyList(),
    venues: List<Venue> = emptyList(),
    mediaItems: List<MediaItem> = emptyList(),
    hasVerifiedSpecializedAccess: Boolean = false,
    onOpenVideo: (String) -> Unit = {},
    onOpenHouses: () -> Unit = {},
    onOpenUniversitySector: (() -> Unit)? = null,
    onOpenCivicSector: (() -> Unit)? = null,
    onOpenMusiciansSector: (() -> Unit)? = null,
    onOpenIndependentSector: (() -> Unit)? = null,
    onOpenAboutBtmo: (() -> Unit)? = null,
    notableMembers: List<NotableMember> = emptyList(),
    onUploadMemberPhoto: (
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit,
        onFallbackLocal: () -> Unit
    ) -> Unit = { _, _, _, _, onFallback -> onFallback() },
    onRegisterOrgMemberInGazette: (
        firstName: String,
        lastName: String,
        instrument: String,
        description: String,
        organizationName: String,
        trackType: String,
        photoUrl: String,
        onSuccess: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, onDone -> onDone() },
    onOpenStudentOnboarding: (() -> Unit)? = null,
    onOpenSmartMembership: (() -> Unit)? = null
) {
    val studentOrg = organizations.firstOrNull { it.active && it.resolvedSectorKey() == "STUDENT_SCHOOL" }
    val targetOrgId = studentOrg?.id ?: "org_student_school"
    val myStudentMemberships = memberships.filter { it.organizationId == targetOrgId }
    val specMembership = myStudentMemberships.firstOrNull { it.trackKey.equals("SPECIALIZED", ignoreCase = true) }

    val gradeOptions = remember { listOf("همه", "ابتدایی", "متوسطه اول", "متوسطه دوم", "کانون امام") }
    var selectedGrade by remember { mutableStateOf("همه") }

    val studentTracks = listOf(
        Triple(
            "PUBLIC",
            "الف) اعضای عمومی",
            "ویژه والدین هنرجویان، دوستان، آشنایان و علاقه‌مندان؛ بدون نیاز به ثبت‌نام می‌توانید اجراهای دانش‌آموزی، تالارها، فروشگاه‌ها و برنامه‌ها را ببینید یا به‌صورت عمومی عضو شوید."
        ) to UserPosition.PUBLIC,
        Triple(
            "SPECIALIZED",
            "ب) اعضای خصوصی و تخصصی",
            "ویژه دانش‌آموزان مدارس، هنرجویان موسیقی و افراد واجد شرایط برای شرکت در فعالیت‌های تخصصی و گروه‌های تمرینی."
        ) to UserPosition.SPECIALIZED,
        Triple(
            "ATLAS",
            "ج) اعضای اطلس موسیقی",
            "مسیر ویژه علاقه‌مندان به پیگیری جدی‌تر و حرفه‌ای‌تر موسیقی، شناخت استعدادها و همراهی با اساتید. اگر علاقه‌مند هستید در فعالیت‌های تخصصی‌تر موسیقی شرکت کنید، می‌توانید با بخش اطلس موسیقی آشنا شوید."
        ) to UserPosition.ATLAS,
        Triple(
            "ANGELS",
            "د) اعضای انجلز (Angels)",
            "بخش ویژه مشارکت در فعالیت‌ها، برنامه‌ها، مهارت‌آموزی و حمایت از پروژه‌های موسیقی. اگر تمایل دارید در حمایت و اجرای برنامه‌های موسیقی مشارکت داشته باشید، بخش انجلز را مشاهده کنید."
        ) to UserPosition.ANGELS
    )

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
                .testTag("student_sector_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                BetmoSectionHeroCard(
                    accentColor = TraditionalJade,
                    backgroundImageRes = R.drawable.img_hero_music_world
                ) {
                    BetmoAccentBadge(text = "بخش تشکل‌های دانش‌آموزی", accentColor = TraditionalJade)
                    Text(
                        text = "تشکلهای دانشآموزی موسیقی کرمانشاه",
                        style = MaterialTheme.typography.headlineSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = studentOrg?.description?.ifBlank {
                            "پایگاه ویژه دانش‌آموزان، مدارس، هنرستان‌ها و خانواده‌ها با ۴ مسیر شفاف و امکان عضویت هم‌زمان."
                        } ?: "پایگاه ویژه دانش‌آموزان و هنرستان‌های موسیقی با ۴ مسیر عضویت شفاف.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmWhite.copy(alpha = 0.92f)
                    )
                    MembershipBadgesSummary(memberships = myStudentMemberships, accent = TraditionalJade)
                    if (onOpenStudentOnboarding != null) {
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = onOpenStudentOnboarding,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldAccent,
                                contentColor = com.example.ui.theme.LuxuryBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("student_sector_wizard_btn")
                        ) {
                            Text("ثبت‌نام هوشمند و مرحله‌ای دانش‌آموزان", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (onOpenSmartMembership != null) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = onOpenSmartMembership,
                            border = BorderStroke(1.2.dp, GoldLight),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("student_sector_smart_profile_btn")
                        ) {
                            Text("پروفایل هوشمند عضویت در تشکل‌های MOK", color = GoldLight, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                BetmoLuxuryGlassCard(
                    modifier = Modifier.fillMaxWidth().testTag("student_grade_tracks_card"),
                    shape = RoundedCornerShape(18.dp),
                    borderStroke = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.40f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "مقاطع و کانون‌های دانش‌آموزی",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            gradeOptions.forEach { grade ->
                                FilterChip(
                                    selected = selectedGrade == grade,
                                    onClick = { selectedGrade = grade },
                                    label = { Text(grade) },
                                    modifier = Modifier.testTag("student_grade_chip_$grade")
                                )
                            }
                        }
                        val filteredSchoolOrgs = organizations.filter {
                            it.active &&
                                it.resolvedSectorKey() == "STUDENT_SCHOOL" &&
                                (selectedGrade == "همه" ||
                                    it.name.contains(selectedGrade, ignoreCase = true) ||
                                    it.description.contains(selectedGrade, ignoreCase = true))
                        }
                        if (selectedGrade != "همه" && filteredSchoolOrgs.isEmpty()) {
                            Text(
                                text = "زیرساخت مقطع «$selectedGrade» آماده است و مدارس و کانون‌های تأییدشده این مقطع پس از ثبت توسط مدیریت نمایش داده می‌شوند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.testTag("student_grade_empty_notice")
                            )
                        }
                    }
                }
            }

            item {
                SectorIntroGuideCard(
                    title = "معرفی تشکل‌های دانش‌آموزی",
                    accent = TraditionalJade,
                    tag = "student_sector_intro_card",
                    details = SectorIntroDetails(
                        suitableFor = "دانش‌آموزان مدارس، هنرجویان، والدین، دوستان و علاقه‌مندان موسیقی",
                        whoCanJoin = "هر فرد با توجه به نقش خود می‌تواند عضو عمومی، تخصصی، اطلس یا انجلز (یا چند بخش هم‌زمان) شود",
                        activities = "اجراهای دانش‌آموزی، استعدادیابی، آموزش و برنامه‌های فرهنگی مدارس",
                        memberBenefits = "مشاهده اجراها، تالارها، فروشگاه‌ها، برنامه‌ها، کارگاه‌ها و هدایت به مسیر تخصصی",
                        difference = "ساختار چهارمسیره متناسب با والدین، هنرجویان مدارس و استعدادهای ویژه",
                        howToJoin = "از میان ۴ بخش زیر مسیر مناسب را انتخاب و عضویت خود را ثبت کنید"
                    )
                )
            }

            items(studentTracks) { (triple, posEnum) ->
                val (key, title, desc) = triple
                val trackMembership = myStudentMemberships.firstOrNull { it.trackKey.equals(key, ignoreCase = true) }
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_track_$key"),
                    shape = RoundedCornerShape(18.dp),
                    borderStroke = BorderStroke(
                        if (trackMembership != null) 1.6.dp else 1.dp,
                        if (trackMembership != null) GoldAccent else TraditionalJade.copy(alpha = 0.35f)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                        if (trackMembership != null) {
                            Text(
                                text = "وضعیت شما در این مسیر: ${membershipStatusFa(trackMembership.status)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TraditionalJade,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    if (!session.authenticated) onRequireAuth()
                                    else {
                                        val unit = if (selectedGrade == "همه") "دانش‌آموزی" else "دانش‌آموزی - $selectedGrade"
                                        onRequestMembership(targetOrgId, key, unit)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("student_join_$key")
                            ) {
                                Text(if (trackMembership != null) "ثبت‌شده" else "ثبت عضویت", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onOpenPosition(posEnum) },
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("student_guide_$key")
                            ) {
                                Text(
                                    text = when (posEnum) {
                                        UserPosition.ATLAS -> "آشنایی با اطلس"
                                        UserPosition.ANGELS -> "مشاهده بخش انجلز"
                                        else -> "جزئیات مسیر"
                                    },
                                    color = DarkBrown
                                )
                            }
                        }
                    }
                }
            }

            item {
                SpecializedVerificationCard(
                    title = "مسیر تخصصی دانش‌آموزی و وضعیت تأیید",
                    accent = TraditionalJade,
                    session = session,
                    hasVerifiedSpecializedAccess = hasVerifiedSpecializedAccess,
                    specMembership = specMembership,
                    whoCanEnter = "هنرجویان مدارس، هنرستان‌ها و علاقه‌مندان واجد شرایط برای فعالیت تخصصی.",
                    howReviewed = "پس از ثبت درخواست عضویت تخصصی، وضعیت در پنل مدیریت بررسی و تأیید می‌شود.",
                    availableSpaces = "سرای نوازندگان (خانه‌های تخصصی ساز)، کلوب‌ها و باشگاه‌ها و تولید آثار گروهی.",
                    onRequestSpecialized = { onRequestMembership(targetOrgId, "SPECIALIZED", "دانش‌آموزی") },
                    onRequireAuth = onRequireAuth,
                    onOpenSpecializedSpace = onOpenHouses,
                    buttonTag = "student_spec_verify_btn"
                )
            }

            if (events.isNotEmpty() || workshops.isNotEmpty() || stores.isNotEmpty() || venues.isNotEmpty() || mediaItems.isNotEmpty()) {
                item {
                    CentralCatalogFeedCard(
                        title = "اجراها، کارگاه‌ها و فروشگاه‌های متصل به بخش دانش‌آموزی",
                        accent = TraditionalJade,
                        events = events,
                        workshops = workshops,
                        stores = stores,
                        venues = venues,
                        mediaItems = mediaItems,
                        onOpenPrograms = onOpenPrograms,
                        onOpenPerformances = onOpenPerformances,
                        onOpenStores = onOpenStores,
                        onOpenVideo = onOpenVideo
                    )
                }
            } else {
                item {
                    BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "مشاهده آزاد بخش‌های مرتبط (بدون نیاز به ثبت‌نام)",
                                style = MaterialTheme.typography.titleSmall,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = onOpenPerformances,
                                    border = BorderStroke(1.dp, DeepGold),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("اجراها و فضاها", color = DarkBrown, maxLines = 1) }
                                OutlinedButton(
                                    onClick = onOpenStores,
                                    border = BorderStroke(1.dp, DeepGold),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("فروشگاه‌ها", color = DarkBrown, maxLines = 1) }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = onOpenPrograms,
                                    border = BorderStroke(1.dp, DeepGold),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("برنامه‌ها و کارگاه‌ها", color = DarkBrown, maxLines = 1) }
                                OutlinedButton(
                                    onClick = onOpenBargRizan,
                                    border = BorderStroke(1.dp, StageBurgundy),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("برگ\u200Cریزان", color = StageBurgundy, maxLines = 1) }
                            }
                        }
                    }
                }
            }

            val otherStudentOrgs = organizations.filter { it.active && it.resolvedSectorKey() == "STUDENT_SCHOOL" }
            if (otherStudentOrgs.isNotEmpty()) {
                item {
                    MusicalRhythmDivider(accentColor = TraditionalJade)
                    Text("تشکل‌های ثبت‌شده در بخش دانش‌آموزی", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                }
                items(otherStudentOrgs, key = { it.id }) { org ->
                    BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenOrganization(org.id) }) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(org.name, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                                Text(org.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2)
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = DeepGold)
                        }
                    }
                }
            }

            item {
                CrossSectorLinksCard(
                    accent = TraditionalJade,
                    currentSectorKey = "STUDENT_SCHOOL",
                    onOpenUniversitySector = onOpenUniversitySector,
                    onOpenCivicSector = onOpenCivicSector,
                    onOpenMusiciansSector = onOpenMusiciansSector,
                    onOpenIndependentSector = onOpenIndependentSector,
                    onOpenPosition = onOpenPosition,
                    onOpenAboutBtmo = onOpenAboutBtmo
                )
            }

            item {
                OrganizationAtlasAngelsSection(
                    organizationName = studentOrg?.name ?: "تشکلهای دانشآموزی موسیقی کرمانشاه",
                    notableMembers = notableMembers,
                    currentUserName = session.displayName,
                    onUploadPhoto = onUploadMemberPhoto,
                    onRegisterMember = onRegisterOrgMemberInGazette
                )
            }

            item { BackToOrgTracksButton(onBackToOrgTracks = onBackToOrgTracks, accent = TraditionalJade) }
            item { BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact) }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}
