package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.OrganizationAtlasAngelsSection
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldLight
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite

@Composable
fun UniversitySectorScreen(
    session: PortalAuthSession,
    organizations: List<OrganizationItem>,
    memberships: List<OrganizationMembershipItem>,
    events: List<MusicEvent>,
    stores: List<Store>,
    venues: List<Venue>,
    mediaItems: List<MediaItem>,
    contactSettings: ContactSettings,
    onOpenAzadKanoon: () -> Unit,
    onOpenOrganization: (String) -> Unit,
    onRequestMembership: (orgId: String, trackKey: String, subUnit: String) -> Unit,
    onRequireAuth: () -> Unit,
    onOpenPrograms: () -> Unit,
    onOpenStores: () -> Unit,
    onOpenPerformances: () -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenContact: () -> Unit,
    onOpenPosition: (UserPosition) -> Unit = {},
    onBackToOrgTracks: () -> Unit = {},
    workshops: List<Workshop> = emptyList(),
    hasVerifiedSpecializedAccess: Boolean = false,
    onOpenHouses: () -> Unit = {},
    onOpenStudentSector: (() -> Unit)? = null,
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
    onOpenSmartMembership: (() -> Unit)? = null
) {
    val universityOrgs = organizations.filter { it.active && it.resolvedSectorKey() == "UNIVERSITY" }
    val uniOrgIds = universityOrgs.map { it.id }.toSet() + setOf("org_azad_kanoon_honari", "org_azad_university", "org_applied_science")
    val myUniMemberships = memberships.filter { it.organizationId in uniOrgIds }
    val specMembership = myUniMemberships.firstOrNull { it.trackKey.equals("SPECIALIZED", ignoreCase = true) }
    var selectedUnit by remember { mutableStateOf("AZAD") }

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
                .testTag("university_sector_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                BetmoSectionHeroCard(
                    accentColor = ClassicalNavy,
                    backgroundImageRes = R.drawable.img_btmo_lobby
                ) {
                    BetmoAccentBadge(text = "شبکه تشکل‌های دانشجویی", accentColor = ClassicalNavy)
                    Text(
                        text = "تشکلهای دانشجویی موسیقی کرمانشاه",
                        style = MaterialTheme.typography.headlineSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "اتصال کانون‌های هنری دانشگاه آزاد اسلامی، علمی‌کاربردی و سایر دانشگاه‌ها به رویدادها، تالارها، فروشگاه‌ها و هم‌افزایی با کل جامعه موسیقی.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmWhite.copy(alpha = 0.92f)
                    )
                    MembershipBadgesSummary(memberships = myUniMemberships, accent = ClassicalNavy)
                    if (onOpenSmartMembership != null) {
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = onOpenSmartMembership,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = com.example.ui.theme.GoldAccent,
                                contentColor = com.example.ui.theme.LuxuryBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("university_sector_smart_profile_btn")
                        ) {
                            Text("پروفایل هوشمند عضویت در تشکل‌های MOK", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                SectorIntroGuideCard(
                    title = "معرفی تشکل‌های دانشجویی",
                    accent = ClassicalNavy,
                    tag = "university_sector_intro_card",
                    details = SectorIntroDetails(
                        suitableFor = "دانشجویان، اعضای کانون‌های هنری دانشگاه‌ها، خانواده‌ها، دوستان و علاقه‌مندان",
                        whoCanJoin = "هم به‌صورت عضویت عمومی (علاقه‌مندان و خانواده‌ها) و هم عضویت تخصصی در کانون‌های دانشگاهی",
                        activities = "برگزاری جشنواره‌های دانشجویی، هم‌نوازی، کارگاه‌ها و تعامل میان دانشگاه‌ها",
                        memberBenefits = "دسترسی به رویدادها، تالارها، فروشگاه‌ها و فضاهای تخصصی تولید اثر",
                        difference = "ساختار مستقل دانشگاهی شامل کانون هنری دانشگاه آزاد، علمی‌کاربردی و سایر دانشگاه‌ها",
                        howToJoin = "واحد دانشگاهی خود را انتخاب کرده و گزینه عضویت عمومی یا تخصصی را بزنید"
                    )
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = selectedUnit == "AZAD",
                        onClick = { selectedUnit = "AZAD" },
                        label = { Text("دانشگاه آزاد اسلامی") },
                        modifier = Modifier.testTag("uni_filter_azad")
                    )
                    FilterChip(
                        selected = selectedUnit == "APPLIED",
                        onClick = { selectedUnit = "APPLIED" },
                        label = { Text("علمی‌کاربردی") },
                        modifier = Modifier.testTag("uni_filter_applied")
                    )
                    FilterChip(
                        selected = selectedUnit == "OTHER",
                        onClick = { selectedUnit = "OTHER" },
                        label = { Text("سایر دانشگاه‌ها") },
                        modifier = Modifier.testTag("uni_filter_other")
                    )
                }
            }

            when (selectedUnit) {
                "AZAD" -> {
                    item {
                        BetmoLuxuryGlassCard(
                            modifier = Modifier.fillMaxWidth().testTag("azad_kanoon_card"),
                            shape = RoundedCornerShape(20.dp),
                            borderStroke = BorderStroke(1.4.dp, ClassicalNavy.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                BetmoAccentBadge(text = "بخش ویژه دانشگاه آزاد", accentColor = ClassicalNavy)
                                Text("کانون هنری دانشگاه آزاد", style = MaterialTheme.typography.titleLarge, color = DarkBrown, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "زیرمجموعه رسمی موسیقی و هنر در دانشگاه آزاد اسلامی با مسیر عضویت عمومی و تخصصی، معرفی آثار و همکاری در رویدادها.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DarkBrown
                                )
                                LuxuryGoldButton(
                                    onClick = onOpenAzadKanoon,
                                    darkStyle = true,
                                    modifier = Modifier.fillMaxWidth().testTag("open_azad_kanoon_btn")
                                ) {
                                    Text("ورود به صفحه کانون هنری دانشگاه آزاد", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                "APPLIED" -> {
                    val appliedOrg = universityOrgs.firstOrNull { it.id == "org_applied_science" || it.name.contains("علمی") }
                    val appliedId = appliedOrg?.id ?: "org_applied_science"
                    val appliedMemberships = memberships.filter { it.organizationId == appliedId }
                    item {
                        BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(appliedOrg?.name ?: "تشکل موسیقی دانشگاه علمی‌کاربردی", style = MaterialTheme.typography.titleLarge, color = DarkBrown, fontWeight = FontWeight.Bold)
                                Text(appliedOrg?.description ?: "مرکز آموزش‌های کاربردی موسیقی و کانون دانشجویان علمی‌کاربردی", style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
                                if (appliedMemberships.isNotEmpty()) {
                                    Text(
                                        text = "عضویت‌های ثبت‌شده شما: ${appliedMemberships.joinToString(" • ") { "${trackTitleFa(it.trackKey)} (${membershipStatusFa(it.status)})" }}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TraditionalJade,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            if (!session.authenticated) onRequireAuth()
                                            else onRequestMembership(appliedId, "PUBLIC", "علمی‌کاربردی")
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = ClassicalNavy, contentColor = WarmWhite),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("applied_join_public_btn")
                                    ) { Text("عضویت عمومی") }
                                    OutlinedButton(
                                        onClick = {
                                            if (!session.authenticated) onRequireAuth()
                                            else onRequestMembership(appliedId, "SPECIALIZED", "علمی‌کاربردی")
                                        },
                                        border = BorderStroke(1.dp, DeepGold),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("applied_join_spec_btn")
                                    ) { Text("عضویت تخصصی", color = DarkBrown) }
                                }
                            }
                        }
                    }
                }
                else -> {
                    val otherUniversities = universityOrgs.filterNot {
                        it.id == "org_azad_kanoon_honari" || it.id == "org_azad_university" || it.id == "org_applied_science"
                    }
                    if (otherUniversities.isEmpty()) {
                        item {
                            BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("سایر دانشگاهها و مراکز آموزشی", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "هر دانشگاه یا مرکز جدیدی که توسط مدیریت در بخش تشکل‌های دانشجویی ثبت شود، به‌صورت خودکار در این صفحه نمایش داده می‌شود.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        items(otherUniversities, key = { it.id }) { uni ->
                            val uniMems = memberships.filter { it.organizationId == uni.id }
                            BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenOrganization(uni.id) }) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(uni.name, style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                                        Text(uni.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2)
                                        if (uniMems.isNotEmpty()) {
                                            Text(
                                                text = "عضویت شما: ${uniMems.joinToString(" • ") { "${trackTitleFa(it.trackKey)} (${membershipStatusFa(it.status)})" }}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TraditionalJade,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = DeepGold)
                                }
                            }
                        }
                    }
                }
            }

            item {
                SpecializedVerificationCard(
                    title = "عضویت تخصصی دانشجویی و احراز کانون‌ها",
                    accent = ClassicalNavy,
                    session = session,
                    hasVerifiedSpecializedAccess = hasVerifiedSpecializedAccess,
                    specMembership = specMembership,
                    whoCanEnter = "دانشجویان فعال موسیقی و اعضای کانون‌های هنری دانشگاه‌ها.",
                    howReviewed = "درخواست شما در پنل مدیریت بررسی و پس از تأیید دسترسی تخصصی فعال می‌شود.",
                    availableSpaces = "پروژه‌های مشترک دانشگاهی، خانه‌های ساز، کلوب‌های تخصصی و استودیوهای تولید.",
                    onRequestSpecialized = { onRequestMembership("org_azad_kanoon_honari", "SPECIALIZED", "بخش دانشجویی") },
                    onRequireAuth = onRequireAuth,
                    onOpenSpecializedSpace = onOpenHouses,
                    buttonTag = "uni_spec_verify_btn"
                )
            }

            item {
                CentralCatalogFeedCard(
                    title = "اتصال مستقیم به رویدادها، کارگاه‌ها، فروشگاه‌ها و تالارها",
                    accent = ClassicalNavy,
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

            item {
                CrossSectorLinksCard(
                    accent = ClassicalNavy,
                    currentSectorKey = "UNIVERSITY",
                    onOpenStudentSector = onOpenStudentSector,
                    onOpenCivicSector = onOpenCivicSector,
                    onOpenMusiciansSector = onOpenMusiciansSector,
                    onOpenIndependentSector = onOpenIndependentSector,
                    onOpenPosition = onOpenPosition,
                    onOpenAboutBtmo = onOpenAboutBtmo
                )
            }

            item {
                OrganizationAtlasAngelsSection(
                    organizationName = "تشکلهای دانشجویی موسیقی کرمانشاه",
                    notableMembers = notableMembers,
                    currentUserName = session.displayName,
                    onUploadPhoto = onUploadMemberPhoto,
                    onRegisterMember = onRegisterOrgMemberInGazette
                )
            }

            item { BackToOrgTracksButton(onBackToOrgTracks = onBackToOrgTracks, accent = ClassicalNavy) }
            item { BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact) }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}

@Composable
fun AzadKanoonScreen(
    session: PortalAuthSession,
    organization: OrganizationItem?,
    memberships: List<OrganizationMembershipItem>,
    events: List<MusicEvent>,
    mediaItems: List<MediaItem>,
    contactSettings: ContactSettings,
    onRequestMembership: (trackKey: String, subUnit: String) -> Unit,
    onRequireAuth: () -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenPrograms: () -> Unit,
    onOpenContact: () -> Unit,
    onBackToOrgTracks: () -> Unit = {},
    workshops: List<Workshop> = emptyList(),
    stores: List<Store> = emptyList(),
    venues: List<Venue> = emptyList(),
    hasVerifiedSpecializedAccess: Boolean = false,
    onOpenPerformances: () -> Unit = {},
    onOpenStores: () -> Unit = {},
    onOpenHouses: () -> Unit = {},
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
    ) -> Unit = { _, _, _, _, _, _, _, onDone -> onDone() }
) {
    val targetOrgId = organization?.id ?: "org_azad_kanoon_honari"
    val currentMemberships = memberships.filter { it.organizationId == targetOrgId }
    val specMembership = currentMemberships.firstOrNull { it.trackKey.equals("SPECIALIZED", ignoreCase = true) }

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
                .testTag("azad_kanoon_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                BetmoSectionHeroCard(
                    accentColor = ClassicalNavy,
                    backgroundImageRes = R.drawable.img_venue_hall_stage
                ) {
                    BetmoAccentBadge(text = "دانشگاه آزاد اسلامی کرمانشاه", accentColor = ClassicalNavy)
                    Text(
                        text = "کانون هنری دانشگاه آزاد",
                        style = MaterialTheme.typography.headlineSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = organization?.description?.ifBlank {
                            "پایگاه هنری و موسیقی دانشجویان دانشگاه آزاد اسلامی برای هم‌نوازی، جشنواره‌ها، آثار دانشجویی و پیوند با شبکه تشکل‌ها."
                        } ?: "پایگاه هنری و موسیقی دانشجویان دانشگاه آزاد اسلامی.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmWhite.copy(alpha = 0.92f)
                    )
                    MembershipBadgesSummary(memberships = currentMemberships, accent = ClassicalNavy)
                }
            }

            item {
                BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("عضویت عمومی و تخصصی در کانون هنری دانشگاه آزاد", style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                        Text(
                            text = organization?.services?.ifBlank { "برگزاری کارگاه‌های دانشجویی، تشکیل گروه‌های اجرا و معرفی آثار دانشجویی" } ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DarkBrown
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            LuxuryGoldButton(
                                onClick = {
                                    if (!session.authenticated) onRequireAuth()
                                    else onRequestMembership("PUBLIC", "کانون هنری دانشگاه آزاد")
                                },
                                darkStyle = true,
                                modifier = Modifier.weight(1f).testTag("azad_kanoon_join_public_btn")
                            ) { Text("عضویت عمومی", fontWeight = FontWeight.Bold) }
                            LuxuryGoldButton(
                                onClick = {
                                    if (!session.authenticated) onRequireAuth()
                                    else onRequestMembership("SPECIALIZED", "کانون هنری دانشگاه آزاد")
                                },
                                darkStyle = false,
                                modifier = Modifier.weight(1f).testTag("azad_kanoon_join_spec_btn")
                            ) { Text("عضویت تخصصی", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }

            item {
                SpecializedVerificationCard(
                    title = "احراز عضویت تخصصی کانون هنری دانشگاه آزاد",
                    accent = ClassicalNavy,
                    session = session,
                    hasVerifiedSpecializedAccess = hasVerifiedSpecializedAccess,
                    specMembership = specMembership,
                    whoCanEnter = "دانشجویان و هنرمندان متقاضی فعالیت تخصصی در کانون هنری دانشگاه آزاد.",
                    howReviewed = "بررسی و تأیید توسط مدیریت در پنل کاربری و ارسال نتیجه عضویت.",
                    availableSpaces = "همکاری با خانه‌های ساز، کلوب‌ها و پروژه‌های اجرایی کانون.",
                    onRequestSpecialized = { onRequestMembership("SPECIALIZED", "کانون هنری دانشگاه آزاد") },
                    onRequireAuth = onRequireAuth,
                    onOpenSpecializedSpace = onOpenHouses,
                    buttonTag = "azad_kanoon_spec_verify_btn"
                )
            }

            if (events.isNotEmpty() || workshops.isNotEmpty() || stores.isNotEmpty() || venues.isNotEmpty() || mediaItems.isNotEmpty()) {
                item {
                    CentralCatalogFeedCard(
                        title = "رویدادها، کارگاه‌ها و آثار متصل به کانون",
                        accent = ClassicalNavy,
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
            }

            item {
                OrganizationAtlasAngelsSection(
                    organizationName = organization?.name ?: "کانون هنری دانشگاه آزاد",
                    notableMembers = notableMembers,
                    currentUserName = session.displayName,
                    onUploadPhoto = onUploadMemberPhoto,
                    onRegisterMember = onRegisterOrgMemberInGazette
                )
            }

            item { BackToOrgTracksButton(onBackToOrgTracks = onBackToOrgTracks, accent = ClassicalNavy) }
            item { BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact) }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}
