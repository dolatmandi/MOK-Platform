package com.example.ui.screens

import com.example.ui.cms.MokText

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Campaign
import com.example.data.model.ContactSettings
import com.example.data.model.MediaItem
import com.example.data.model.MusicEvent
import com.example.data.model.NotableMember
import com.example.data.model.OrgIntroVideoCategory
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
import com.example.ui.components.OrganizationIntroVideoCard
import com.example.ui.theme.ContemporaryTeal
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldLight
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

@Composable
fun CivicSectorScreen(
    session: PortalAuthSession,
    organizations: List<OrganizationItem>,
    memberships: List<OrganizationMembershipItem>,
    events: List<MusicEvent>,
    campaigns: List<Campaign>,
    stores: List<Store>,
    venues: List<Venue>,
    contactSettings: ContactSettings,
    onRequestMembership: (orgId: String, trackKey: String, subUnit: String) -> Unit,
    onRequireAuth: () -> Unit,
    onOpenPerformances: () -> Unit,
    onOpenStores: () -> Unit,
    onOpenPrograms: () -> Unit,
    onOpenCampaigns: () -> Unit,
    onOpenBargRizan: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenPosition: (UserPosition) -> Unit = {},
    onBackToOrgTracks: () -> Unit = {},
    workshops: List<Workshop> = emptyList(),
    mediaItems: List<MediaItem> = emptyList(),
    hasVerifiedSpecializedAccess: Boolean = false,
    onOpenVideo: (String) -> Unit = {},
    onOpenHouses: () -> Unit = {},
    onOpenStudentSector: (() -> Unit)? = null,
    onOpenUniversitySector: (() -> Unit)? = null,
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
    onOpenSmartMembership: (() -> Unit)? = null,
    introVideoUrl: String = "",
    introVideoCoverUrl: String = "",
    isEditor: Boolean = false,
    onOpenInAppUrl: (String, String) -> Unit = { _, _ -> },
    onUploadIntroMedia: (
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onSaveIntroVideo: (newVideoUrl: String, newCoverUrl: String) -> Unit = { _, _ -> },
    onSaveNotableMember: ((NotableMember) -> Unit)? = null,
    onDeleteNotableMember: ((String) -> Unit)? = null
) {
    val civicOrg = organizations.firstOrNull { it.active && it.resolvedSectorKey() == "CIVIC" }
    val targetOrgId = civicOrg?.id ?: "org_civic"
    val myCivicMemberships = memberships.filter { it.organizationId == targetOrgId }
    val specMembership = myCivicMemberships.firstOrNull { it.trackKey.equals("SPECIALIZED", ignoreCase = true) }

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
                .testTag("civic_sector_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                BetmoSectionHeroCard(
                    accentColor = ContemporaryTeal,
                    backgroundImageRes = R.drawable.img_venue_hall_stage
                ) {
                    BetmoAccentBadge(text = "زیست فرهنگی شهر کرمانشاه", accentColor = ContemporaryTeal)
                    MokText(
                        text = "تشکلهای شهروندی موسیقی",
                        style = MaterialTheme.typography.headlineSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = civicOrg?.description?.ifBlank {
                            "اتصال شهروندان و علاقه‌مندان موسیقی به اجراها، تالارها، نمایشگاه‌ها، پویش‌ها و برگ\u200Cریزان."
                        } ?: "اتصال شهروندان و علاقه‌مندان موسیقی به زیست فرهنگی شهر.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmWhite.copy(alpha = 0.92f)
                    )
                    MembershipBadgesSummary(memberships = myCivicMemberships, accent = ContemporaryTeal)
                    if (onOpenSmartMembership != null) {
                        Spacer(Modifier.height(6.dp))
                        androidx.compose.material3.Button(
                            onClick = onOpenSmartMembership,
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = com.example.ui.theme.GoldAccent,
                                contentColor = com.example.ui.theme.LuxuryBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("civic_sector_smart_profile_btn")
                        ) {
                            MokText("پروفایل هوشمند عضویت در تشکل‌های MOK", fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }

            item {
                OrganizationIntroVideoCard(
                    category = OrgIntroVideoCategory.CIVIC,
                    videoUrl = introVideoUrl,
                    coverUrl = introVideoCoverUrl,
                    accent = ContemporaryTeal,
                    isEditor = isEditor,
                    onOpenInAppUrl = onOpenInAppUrl,
                    onUploadMediaFile = onUploadIntroMedia,
                    onSaveVideoSlot = onSaveIntroVideo
                )
            }

            item {
                BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MokText("عضویت عمومی و تخصصی شهروندی", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            LuxuryGoldButton(
                                onClick = {
                                    if (!session.authenticated) onRequireAuth()
                                    else onRequestMembership(targetOrgId, "PUBLIC", "شهروندی")
                                },
                                darkStyle = true,
                                modifier = Modifier.weight(1f).testTag("civic_join_public_btn")
                            ) { MokText("عضویت عمومی", fontWeight = FontWeight.Normal) }
                            LuxuryGoldButton(
                                onClick = {
                                    if (!session.authenticated) onRequireAuth()
                                    else onRequestMembership(targetOrgId, "SPECIALIZED", "شهروندی")
                                },
                                darkStyle = false,
                                modifier = Modifier.weight(1f).testTag("civic_join_spec_btn")
                            ) { MokText("عضویت تخصصی", fontWeight = FontWeight.Normal) }
                        }
                    }
                }
            }

            item {
                SpecializedVerificationCard(
                    title = "احراز عضویت تخصصی تشکل‌های شهروندی",
                    accent = ContemporaryTeal,
                    session = session,
                    hasVerifiedSpecializedAccess = hasVerifiedSpecializedAccess,
                    specMembership = specMembership,
                    whoCanEnter = "فعالان فرهنگی، برگزارکنندگان برنامه‌های شهری و هنرمندان متقاضی مشارکت تخصصی.",
                    howReviewed = "پس از ثبت درخواست تخصصی، مدیریت صلاحیت عضویت را بررسی و تأیید می‌کند.",
                    availableSpaces = "کلوب‌های تخصصی، اتاق‌های گفتگو، هماهنگی رویدادها و همکاری با تالارها.",
                    onRequestSpecialized = { onRequestMembership(targetOrgId, "SPECIALIZED", "شهروندی") },
                    onRequireAuth = onRequireAuth,
                    onOpenSpecializedSpace = onOpenHouses,
                    buttonTag = "civic_spec_verify_btn"
                )
            }

            item {
                OrganizationAtlasAngelsSection(
                    organizationName = civicOrg?.name ?: "تشکلهای شهروندی موسیقی",
                    notableMembers = notableMembers,
                    currentUserName = session.displayName,
                    canManageCards = session.canManageNotableMemberCards,
                    onUploadPhoto = onUploadMemberPhoto,
                    onRegisterMember = onRegisterOrgMemberInGazette,
                    onSaveMember = onSaveNotableMember,
                    onDeleteMember = onDeleteNotableMember
                )
            }

            item { BackToOrgTracksButton(onBackToOrgTracks = onBackToOrgTracks, accent = ContemporaryTeal) }
            item { BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact) }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}

@Composable
fun IndependentSectorScreen(
    organizations: List<OrganizationItem>,
    memberships: List<OrganizationMembershipItem>,
    contactSettings: ContactSettings,
    onOpenOrganization: (String) -> Unit,
    onOpenContact: () -> Unit,
    onOpenPosition: (UserPosition) -> Unit = {},
    onBackToOrgTracks: () -> Unit = {},
    events: List<MusicEvent> = emptyList(),
    workshops: List<Workshop> = emptyList(),
    stores: List<Store> = emptyList(),
    venues: List<Venue> = emptyList(),
    mediaItems: List<MediaItem> = emptyList(),
    onOpenPrograms: () -> Unit = {},
    onOpenPerformances: () -> Unit = {},
    onOpenStores: () -> Unit = {},
    onOpenVideo: (String) -> Unit = {},
    onOpenStudentSector: (() -> Unit)? = null,
    onOpenUniversitySector: (() -> Unit)? = null,
    onOpenCivicSector: (() -> Unit)? = null,
    onOpenMusiciansSector: (() -> Unit)? = null,
    onOpenAboutBtmo: (() -> Unit)? = null,
    notableMembers: List<NotableMember> = emptyList(),
    currentUserName: String = "",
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
    introVideoUrl: String = "",
    introVideoCoverUrl: String = "",
    isEditor: Boolean = false,
    onOpenInAppUrl: (String, String) -> Unit = { _, _ -> },
    onUploadIntroMedia: (
        folder: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        onUploaded: (String) -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onSaveIntroVideo: (newVideoUrl: String, newCoverUrl: String) -> Unit = { _, _ -> }
) {
    val independentOrgs = organizations.filter { it.active && it.resolvedSectorKey() == "MUSICIANS" }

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
                .testTag("independent_sector_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                BetmoSectionHeroCard(
                    accentColor = StageBurgundy,
                    backgroundImageRes = R.drawable.img_inst_tar_setar
                ) {
                    BetmoAccentBadge(text = "تشکل یکپارچه نوازندگان و موزیسین‌ها", accentColor = StageBurgundy)
                    MokText(
                        text = "تشکل نوازندگان و موزیسین‌های خارج از مجموعه",
                        style = MaterialTheme.typography.headlineSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "تمامی نوازندگان و موزیسین‌های خارج از مجموعه، انجمن‌ها، آموزشگاه‌ها و کانون‌های مستقل در یک ساختار یکپارچه زیرمجموعه این تشکل مدیریت و نمایش داده می‌شوند.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmWhite.copy(alpha = 0.92f)
                    )
                }
            }

            item {
                OrganizationIntroVideoCard(
                    category = OrgIntroVideoCategory.MUSICIANS,
                    videoUrl = introVideoUrl,
                    coverUrl = introVideoCoverUrl,
                    accent = StageBurgundy,
                    isEditor = isEditor,
                    onOpenInAppUrl = onOpenInAppUrl,
                    onUploadMediaFile = onUploadIntroMedia,
                    onSaveVideoSlot = onSaveIntroVideo
                )
            }

            item {
                SectorIntroGuideCard(
                    title = "معرفی تشکل‌های آزاد",
                    accent = StageBurgundy,
                    tag = "independent_sector_intro_card",
                    details = SectorIntroDetails(
                        suitableFor = "آموزشگاه‌های موسیقی، انجمن‌ها، گروه‌های مستقل و هنرجویان هر مجموعه",
                        whoCanJoin = "اعضای فعلی یا متقاضیان عضویت در هر تشکل مستقل (با امکان عضویت در چند تشکل)",
                        activities = "فعالیت‌های مستقل تشکل‌ها، برنامه‌های مشترک، هم‌نوازی و تولید آثار گروهی",
                        memberBenefits = "حفظ هویت مستقل مجموعه در عین بهره‌مندی از شبکه ارتباطی و اجراهای MOK",
                        difference = "فهرست پویا بر اساس تشکل‌های ثبت‌شده توسط مدیریت، هر تشکل با صفحه اختصاصی خود",
                        howToJoin = "تشکل موردنظر را از فهرست زیر باز کنید و درخواست عضویت خود را ثبت نمایید"
                    )
                )
            }

            if (independentOrgs.isEmpty()) {
                item {
                    BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth()) {
                        MokText(
                            text = "هنوز تشکل مستقلی توسط مدیریت اضافه نشده است.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(independentOrgs, key = { it.id }) { org ->
                    val orgMems = memberships.filter { it.organizationId == org.id }
                    BetmoLuxuryGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("indep_org_${org.id}"),
                        shape = RoundedCornerShape(18.dp),
                        onClick = { onOpenOrganization(org.id) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StageBurgundy.copy(alpha = 0.14f),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.HowToReg, contentDescription = null, tint = StageBurgundy)
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                MokText(org.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                                MokText(org.categoryType, style = MaterialTheme.typography.labelSmall, color = DeepGold)
                                MokText(org.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2)
                                if (orgMems.isNotEmpty()) {
                                    MokText(
                                        text = "عضویت شما: ${orgMems.joinToString(" • ") { "${trackTitleFa(it.trackKey)} (${membershipStatusFa(it.status)})" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TraditionalJade,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = DeepGold)
                        }
                    }
                }
            }

            if (events.isNotEmpty() || workshops.isNotEmpty() || stores.isNotEmpty() || venues.isNotEmpty() || mediaItems.isNotEmpty()) {
                item {
                    CentralCatalogFeedCard(
                        title = "برنامه‌ها، کارگاه‌ها و فضاهای متصل به تشکل‌های آزاد",
                        accent = StageBurgundy,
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
                OutlinedButton(
                    onClick = { onOpenPosition(UserPosition.ATLAS) },
                    border = BorderStroke(1.dp, DeepGold),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.Explore, contentDescription = null, tint = DeepGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    MokText("آشنایی با مسیر تخصصی اطلس موسیقی", color = TextPrimary, fontWeight = FontWeight.Normal)
                }
            }

            item {
                CrossSectorLinksCard(
                    accent = StageBurgundy,
                    currentSectorKey = "INDEPENDENT",
                    onOpenStudentSector = onOpenStudentSector,
                    onOpenUniversitySector = onOpenUniversitySector,
                    onOpenCivicSector = onOpenCivicSector,
                    onOpenMusiciansSector = onOpenMusiciansSector,
                    onOpenPosition = onOpenPosition,
                    onOpenAboutBtmo = onOpenAboutBtmo
                )
            }

            item {
                OrganizationAtlasAngelsSection(
                    organizationName = "تشکلهای آزاد موسیقی کرمانشاه",
                    notableMembers = notableMembers,
                    currentUserName = currentUserName,
                    onUploadPhoto = onUploadMemberPhoto,
                    onRegisterMember = onRegisterOrgMemberInGazette
                )
            }

            item { BackToOrgTracksButton(onBackToOrgTracks = onBackToOrgTracks, accent = StageBurgundy) }
            item { BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact) }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}
