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
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.components.OrganizationAtlasAngelsSection
import com.example.ui.components.OrganizationIntroVideoCard
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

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
    val studentOrg = organizations.firstOrNull { it.active && it.resolvedSectorKey() == "STUDENT_SCHOOL" }
    val targetOrgId = studentOrg?.id ?: "org_student_school"
    val myStudentMemberships = memberships.filter { it.organizationId == targetOrgId }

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
                    MokText(
                        text = "تشکلهای دانشآموزی موسیقی کرمانشاه",
                        style = MaterialTheme.typography.headlineSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = studentOrg?.description?.ifBlank {
                            "پایگاه ویژه دانش‌آموزان، مدارس، هنرستان‌ها و خانواده‌ها با ۴ مسیر شفاف و امکان عضویت هم‌زمان."
                        } ?: "پایگاه ویژه دانش‌آموزان و هنرستان‌های موسیقی با ۴ مسیر عضویت شفاف.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmWhite.copy(alpha = 0.92f)
                    )
                    MembershipBadgesSummary(memberships = myStudentMemberships, accent = TraditionalJade)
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
                            MokText("پروفایل هوشمند عضویت در تشکل‌های MOK", color = GoldLight, fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }

            item {
                OrganizationIntroVideoCard(
                    category = OrgIntroVideoCategory.STUDENT_SCHOOL,
                    videoUrl = introVideoUrl,
                    coverUrl = introVideoCoverUrl,
                    accent = TraditionalJade,
                    isEditor = isEditor,
                    onOpenInAppUrl = onOpenInAppUrl,
                    onUploadMediaFile = onUploadIntroMedia,
                    onSaveVideoSlot = onSaveIntroVideo
                )
            }

            val otherStudentOrgs = organizations.filter {
                it.active &&
                    it.resolvedSectorKey() == "STUDENT_SCHOOL" &&
                    it.id != "org_student_school" &&
                    !it.name.contains("انجمن موسیقی دانش‌آموزی") &&
                    !it.name.contains("انجمن موسیقی دانشآموزی")
            }
            if (otherStudentOrgs.isNotEmpty()) {
                item {
                    MusicalRhythmDivider(accentColor = TraditionalJade)
                    MokText("تشکل‌های ثبت‌شده در بخش دانش‌آموزی", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                }
                items(otherStudentOrgs, key = { it.id }) { org ->
                    BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenOrganization(org.id) }) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                MokText(org.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                MokText(org.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2)
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = DeepGold)
                        }
                    }
                }
            }

            item {
                OrganizationAtlasAngelsSection(
                    organizationName = "تشکل‌های دانش‌آموزی موسیقی کرمانشاه",
                    notableMembers = notableMembers,
                    currentUserName = session.displayName,
                    canManageCards = session.canManageNotableMemberCards,
                    onUploadPhoto = onUploadMemberPhoto,
                    onRegisterMember = onRegisterOrgMemberInGazette,
                    onSaveMember = onSaveNotableMember,
                    onDeleteMember = onDeleteNotableMember
                )
            }

            item { BackToOrgTracksButton(onBackToOrgTracks = onBackToOrgTracks, accent = TraditionalJade) }
            item { BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact) }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}
