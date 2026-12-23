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
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldLight
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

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
    val universityOrgs = organizations.filter { it.active && it.resolvedSectorKey() == "UNIVERSITY" }
    val uniOrgIds = universityOrgs.map { it.id }.toSet() + setOf("org_azad_kanoon_honari", "org_azad_university", "org_applied_science")
    val myUniMemberships = memberships.filter { it.organizationId in uniOrgIds }
    val specMembership = myUniMemberships.firstOrNull { it.trackKey.equals("SPECIALIZED", ignoreCase = true) }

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
                    MokText(
                        text = "تشکلهای دانشجویی موسیقی کرمانشاه",
                        style = MaterialTheme.typography.headlineSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "اتصال کانون‌های هنری دانشگاه آزاد اسلامی، علمی‌کاربردی و سایر دانشگاه‌ها به رویدادها، تالارها، نمایشگاه‌ها و هم‌افزایی با کل جامعه موسیقی.",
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
                            MokText("پروفایل هوشمند عضویت در تشکل‌های MOK", fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }

            item {
                OrganizationIntroVideoCard(
                    category = OrgIntroVideoCategory.UNIVERSITY,
                    videoUrl = introVideoUrl,
                    coverUrl = introVideoCoverUrl,
                    accent = ClassicalNavy,
                    isEditor = isEditor,
                    onOpenInAppUrl = onOpenInAppUrl,
                    onUploadMediaFile = onUploadIntroMedia,
                    onSaveVideoSlot = onSaveIntroVideo
                )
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
                OrganizationAtlasAngelsSection(
                    organizationName = "تشکلهای دانشجویی موسیقی کرمانشاه",
                    notableMembers = notableMembers,
                    currentUserName = session.displayName,
                    canManageCards = session.canManageNotableMemberCards,
                    onUploadPhoto = onUploadMemberPhoto,
                    onRegisterMember = onRegisterOrgMemberInGazette,
                    onSaveMember = onSaveNotableMember,
                    onDeleteMember = onDeleteNotableMember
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
    ) -> Unit = { _, _, _, _, _, _, _, onDone -> onDone() },
    onSaveNotableMember: ((NotableMember) -> Unit)? = null,
    onDeleteNotableMember: ((String) -> Unit)? = null
) {
    val targetOrgId = organization?.id ?: "org_azad_kanoon_honari"
    val currentMemberships = memberships.filter { it.organizationId == targetOrgId }
    val specMembership = currentMemberships.firstOrNull { it.trackKey.equals("SPECIALIZED", ignoreCase = true) }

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
                    MokText(
                        text = "کانون هنری دانشگاه آزاد",
                        style = MaterialTheme.typography.headlineSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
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
                        MokText("عضویت عمومی و تخصصی در کانون هنری دانشگاه آزاد", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                        MokText(
                            text = organization?.services?.ifBlank { "برگزاری کارگاه‌های دانشجویی، تشکیل گروه‌های اجرا و معرفی آثار دانشجویی" } ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            LuxuryGoldButton(
                                onClick = {
                                    if (!session.authenticated) onRequireAuth()
                                    else onRequestMembership("PUBLIC", "کانون هنری دانشگاه آزاد")
                                },
                                darkStyle = true,
                                modifier = Modifier.weight(1f).testTag("azad_kanoon_join_public_btn")
                            ) { MokText("عضویت عمومی", fontWeight = FontWeight.Normal) }
                            LuxuryGoldButton(
                                onClick = {
                                    if (!session.authenticated) onRequireAuth()
                                    else onRequestMembership("SPECIALIZED", "کانون هنری دانشگاه آزاد")
                                },
                                darkStyle = false,
                                modifier = Modifier.weight(1f).testTag("azad_kanoon_join_spec_btn")
                            ) { MokText("عضویت تخصصی", fontWeight = FontWeight.Normal) }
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
                    canManageCards = session.canManageNotableMemberCards,
                    onUploadPhoto = onUploadMemberPhoto,
                    onRegisterMember = onRegisterOrgMemberInGazette,
                    onSaveMember = onSaveNotableMember,
                    onDeleteMember = onDeleteNotableMember
                )
            }

            item { BackToOrgTracksButton(onBackToOrgTracks = onBackToOrgTracks, accent = ClassicalNavy) }
            item { BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact) }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}
