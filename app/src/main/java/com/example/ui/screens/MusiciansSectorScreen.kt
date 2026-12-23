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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

@Composable
fun MusiciansSectorScreen(
    session: PortalAuthSession,
    organizations: List<OrganizationItem>,
    memberships: List<OrganizationMembershipItem>,
    events: List<MusicEvent>,
    workshops: List<Workshop>,
    stores: List<Store>,
    venues: List<Venue>,
    mediaItems: List<MediaItem>,
    contactSettings: ContactSettings,
    hasVerifiedSpecializedAccess: Boolean,
    onRequestMembership: (orgId: String, trackKey: String, subUnit: String) -> Unit,
    onRequireAuth: () -> Unit,
    onOpenBand: () -> Unit,
    onOpenClubs: () -> Unit,
    onOpenSaraye: () -> Unit,
    onOpenPrograms: () -> Unit,
    onOpenPerformances: () -> Unit,
    onOpenStores: () -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenPosition: (UserPosition) -> Unit,
    onBackToOrgTracks: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenStudentSector: (() -> Unit)? = null,
    onOpenUniversitySector: (() -> Unit)? = null,
    onOpenCivicSector: (() -> Unit)? = null,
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
    isAuthenticated: Boolean = session.authenticated,
    onOpenAuth: (Boolean) -> Unit = {},
    onOpenProfile: () -> Unit = {},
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
    onOpenOrganization: ((String) -> Unit)? = null,
    onSaveNotableMember: ((NotableMember) -> Unit)? = null,
    onDeleteNotableMember: ((String) -> Unit)? = null
) {
    val sectorOrgs = organizations.filter { it.active && it.resolvedSectorKey() == "MUSICIANS" }
    val musiciansOrg = sectorOrgs.firstOrNull { it.id == "org_musicians" } ?: sectorOrgs.firstOrNull()
    val targetOrgId = musiciansOrg?.id ?: "org_musicians"
    val partnerExternalOrgs = sectorOrgs.filter { it.id != targetOrgId }
    val myMemberships = memberships.filter {
        it.organizationId == targetOrgId || it.organizationId in partnerExternalOrgs.map { org -> org.id }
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
                .testTag("musicians_sector_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                BetmoSectionHeroCard(
                    accentColor = StageBurgundy,
                    backgroundImageRes = R.drawable.img_inst_tar_setar
                ) {
                    BetmoAccentBadge(text = "تشکل یکپارچه هنرمندان و موزیسین‌ها", accentColor = StageBurgundy)
                    MokText(
                        text = musiciansOrg?.name?.ifBlank { "تشکل نوازندگان و موزیسین‌های خارج از مجموعه" }
                            ?: "تشکل نوازندگان و موزیسین‌های خارج از مجموعه",
                        style = MaterialTheme.typography.headlineSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = musiciansOrg?.description?.ifBlank {
                            "خانه یکپارچه نوازندگان، خوانندگان، آموزشگاه‌های آزاد همکار و موزیسین‌های خارج از مجموعه با اتصال مستقیم به گروه‌نوازی، کلوب‌ها و سراهای نوازندگان."
                        } ?: "مسیر یکپارچه نوازندگان و موزیسین‌های خارج از مجموعه در شبکه MOK.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmWhite.copy(alpha = 0.92f)
                    )
                    MembershipBadgesSummary(memberships = myMemberships, accent = StageBurgundy)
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
                                .testTag("musicians_sector_smart_profile_btn")
                        ) {
                            MokText("پروفایل هوشمند عضویت در تشکل‌های MOK", fontWeight = FontWeight.Normal)
                        }
                    }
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
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("musicians_connections_card"),
                    shape = RoundedCornerShape(18.dp),
                    borderStroke = BorderStroke(1.2.dp, StageBurgundy.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MokText(
                            text = "مسیرهای متصل به تشکل نوازندگان و موزیسین‌ها",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        MokText(
                            text = "تشکل نوازندگان مستقیماً به سه بخش مستقل گروه‌نوازی، کلوب‌ها و سراهای نوازندگان متصل است (بدون ادغام کلوپ‌ها و تالارها در گروه‌نوازی).",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Button(
                            onClick = onOpenBand,
                            colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("musicians_open_band_btn")
                        ) {
                            Icon(Icons.Default.Layers, contentDescription = null, tint = GoldLight)
                            Spacer(Modifier.width(8.dp))
                            MokText("۱. ورود به گروه‌نوازی", fontWeight = FontWeight.Normal)
                        }
                        OutlinedButton(
                            onClick = onOpenClubs,
                            border = BorderStroke(1.2.dp, ClassicalNavy),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("musicians_open_clubs_btn")
                        ) {
                            Icon(Icons.Default.Groups, contentDescription = null, tint = ClassicalNavy)
                            Spacer(Modifier.width(8.dp))
                            MokText("۲. ورود به کلوب‌های موسیقی (۶ سبک مستقل)", color = ClassicalNavy, fontWeight = FontWeight.Normal)
                        }
                        OutlinedButton(
                            onClick = onOpenSaraye,
                            border = BorderStroke(1.2.dp, TraditionalJade),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("musicians_open_saraye_btn")
                        ) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = TraditionalJade)
                            Spacer(Modifier.width(8.dp))
                            MokText("۳. ورود به سراهای نوازندگان (۹ خانه ساز)", color = TraditionalJade, fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }

            item {
                BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MokText(
                            text = "عضویت در تشکل نوازندگان و موزیسین‌های خارج از مجموعه",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            LuxuryGoldButton(
                                onClick = {
                                    if (!session.authenticated) onRequireAuth()
                                    else onRequestMembership(targetOrgId, "PUBLIC", "نوازندگان و موزیسین‌های خارج از مجموعه")
                                },
                                darkStyle = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("musicians_join_public_btn")
                            ) { MokText("عضویت عمومی", fontWeight = FontWeight.Normal) }
                            LuxuryGoldButton(
                                onClick = {
                                    if (!session.authenticated) onRequireAuth()
                                    else onRequestMembership(targetOrgId, "SPECIALIZED", "نوازندگان و موزیسین‌های خارج از مجموعه")
                                },
                                darkStyle = false,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("musicians_join_spec_btn")
                            ) { MokText("عضویت تخصصی", fontWeight = FontWeight.Normal) }
                        }
                    }
                }
            }

            if (partnerExternalOrgs.isNotEmpty()) {
                item(key = "musicians_partner_external_orgs") {
                    BetmoLuxuryGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("musicians_external_partner_orgs_card"),
                        shape = RoundedCornerShape(18.dp),
                        borderStroke = BorderStroke(1.dp, DeepGold.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            MokText(
                                text = "آموزشگاه‌های همکار و مجموعه‌های مستقل (${partnerExternalOrgs.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "مجموعه‌ها، آموزشگاه‌ها و کانون‌های موسیقی خارج از مجموعه در قالب همین تشکل یکپارچه نگهداری و پیگیری می‌شوند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            partnerExternalOrgs.forEach { partnerOrg ->
                                OutlinedButton(
                                    onClick = { onOpenOrganization?.invoke(partnerOrg.id) },
                                    border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("musicians_partner_org_${partnerOrg.id}")
                                ) {
                                    MokText(
                                        text = "${partnerOrg.name} (${partnerOrg.categoryType})",
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                OrganizationAtlasAngelsSection(
                    organizationName = musiciansOrg?.name?.ifBlank { "تشکل نوازندگان و موزیسین‌های خارج از مجموعه" }
                        ?: "تشکل نوازندگان و موزیسین‌های خارج از مجموعه",
                    notableMembers = notableMembers,
                    currentUserName = session.displayName,
                    canManageCards = session.canManageNotableMemberCards,
                    onUploadPhoto = onUploadMemberPhoto,
                    onRegisterMember = onRegisterOrgMemberInGazette,
                    onSaveMember = onSaveNotableMember,
                    onDeleteMember = onDeleteNotableMember
                )
            }

            item {
                CrossSectorLinksCard(
                    currentSectorKey = "MUSICIANS",
                    accent = StageBurgundy,
                    onOpenStudentSector = onOpenStudentSector,
                    onOpenUniversitySector = onOpenUniversitySector,
                    onOpenCivicSector = onOpenCivicSector,
                    onOpenPosition = onOpenPosition,
                    onOpenAboutBtmo = onOpenAboutBtmo
                )
            }

            item { BackToOrgTracksButton(onBackToOrgTracks = onBackToOrgTracks, accent = StageBurgundy) }
            item { BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact) }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}
