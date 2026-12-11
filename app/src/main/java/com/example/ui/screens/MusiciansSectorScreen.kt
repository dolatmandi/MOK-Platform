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
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite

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
    onOpenSmartMembership: (() -> Unit)? = null
) {
    val musiciansOrg = organizations.firstOrNull { it.active && it.resolvedSectorKey() == "MUSICIANS" }
    val targetOrgId = musiciansOrg?.id ?: "org_musicians"
    val myMemberships = memberships.filter { it.organizationId == targetOrgId }
    val specMembership = myMemberships.firstOrNull { it.trackKey.equals("SPECIALIZED", ignoreCase = true) }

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
                .testTag("musicians_sector_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                BetmoSectionHeroCard(
                    accentColor = StageBurgundy,
                    backgroundImageRes = R.drawable.img_inst_tar_setar
                ) {
                    BetmoAccentBadge(text = "تشکل تخصصی هنرمندان", accentColor = StageBurgundy)
                    Text(
                        text = musiciansOrg?.name ?: "تشکل نوازندگان و موزیسین‌ها",
                        style = MaterialTheme.typography.headlineSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = musiciansOrg?.description?.ifBlank {
                            "خانه تخصصی نوازندگان، خوانندگان و موزیسین‌های کرمانشاه با اتصال مستقیم به گروه‌نوازی، کلوب‌ها و سراهای نوازندگان."
                        } ?: "مسیر حرفه‌ای نوازندگان و موزیسین‌های استان کرمانشاه در شبکه MOK.",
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
                            Text("پروفایل هوشمند عضویت در تشکل‌های MOK", fontWeight = FontWeight.Bold)
                        }
                    }
                }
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
                        Text(
                            text = "مسیرهای متصل به تشکل نوازندگان و موزیسین‌ها",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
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
                            Text("۱. ورود به گروه‌نوازی (و پویش اون با من)", fontWeight = FontWeight.Bold)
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
                            Text("۲. ورود به کلوب‌های موسیقی (۶ سبک مستقل)", color = ClassicalNavy, fontWeight = FontWeight.Bold)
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
                            Text("۳. ورود به سراهای نوازندگان (۹ خانه ساز)", color = TraditionalJade, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                SectorIntroGuideCard(
                    title = "معرفی تشکل نوازندگان و موزیسین‌ها",
                    accent = StageBurgundy,
                    tag = "musicians_sector_intro_card",
                    details = SectorIntroDetails(
                        suitableFor = "نوازندگان، خوانندگان، آهنگسازان، تنظیم‌کنندگان و مدرسان موسیقی استان",
                        whoCanJoin = "تمامی موزیسین‌ها و هنرمندان موسیقی در دو سطح عضویت عمومی و عضویت تخصصی",
                        activities = "تشکیل گروه‌ها در ساختار گروه‌نوازی، هم‌اندیشی در کلوب‌ها و تولید اثر در سراهای نوازندگان",
                        memberBenefits = "دسترسی به ۹ خانه تخصصی ساز، ۶ کلوب سبک‌محور، رویدادهای تالاری و انتشار آثار در برگ\u200Cریزان",
                        difference = "تنها تشکلی است که هر سه مسیر گروه‌نوازی، کلوب و سراهای نوازندگان را یکجا در اختیار موزیسین‌ها می‌گذارد",
                        howToJoin = "از کارت زیر عضویت عمومی یا تخصصی خود را ثبت کنید تا پرونده هنری شما بررسی شود"
                    )
                )
            }

            item {
                BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "عضویت در تشکل نوازندگان و موزیسین‌ها",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            LuxuryGoldButton(
                                onClick = {
                                    if (!session.authenticated) onRequireAuth()
                                    else onRequestMembership(targetOrgId, "PUBLIC", "نوازندگان و موزیسین‌ها")
                                },
                                darkStyle = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("musicians_join_public_btn")
                            ) { Text("عضویت عمومی", fontWeight = FontWeight.Bold) }
                            LuxuryGoldButton(
                                onClick = {
                                    if (!session.authenticated) onRequireAuth()
                                    else onRequestMembership(targetOrgId, "SPECIALIZED", "نوازندگان و موزیسین‌ها")
                                },
                                darkStyle = false,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("musicians_join_spec_btn")
                            ) { Text("عضویت تخصصی", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }

            item {
                SpecializedVerificationCard(
                    title = "احراز عضویت تخصصی نوازندگان و موزیسین‌ها",
                    accent = StageBurgundy,
                    session = session,
                    hasVerifiedSpecializedAccess = hasVerifiedSpecializedAccess,
                    specMembership = specMembership,
                    whoCanEnter = "نوازندگان و موزیسین‌های دارای سابقه عملی، مهارت سازی/آوازی یا فعالیت اجرایی.",
                    howReviewed = "پس از ثبت درخواست تخصصی، پرونده توسط مدیریت و شورای تخصصی تشکل بررسی می‌شود.",
                    availableSpaces = "گفتگوی تخصصی سراهای نوازندگان، پروژه‌های گروهی، اتاق کلوب‌ها و اولویت اجرا در تالارها.",
                    onRequestSpecialized = { onRequestMembership(targetOrgId, "SPECIALIZED", "نوازندگان و موزیسین‌ها") },
                    onRequireAuth = onRequireAuth,
                    onOpenSpecializedSpace = onOpenSaraye,
                    buttonTag = "musicians_spec_verify_btn"
                )
            }

            item {
                CentralCatalogFeedCard(
                    title = "برنامه‌ها، اجراها و فضاهای متصل به نوازندگان",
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

            item {
                CrossSectorLinksCard(
                    accent = StageBurgundy,
                    currentSectorKey = "MUSICIANS",
                    onOpenStudentSector = onOpenStudentSector,
                    onOpenUniversitySector = onOpenUniversitySector,
                    onOpenCivicSector = onOpenCivicSector,
                    onOpenIndependentSector = onOpenIndependentSector,
                    onOpenPosition = onOpenPosition,
                    onOpenAboutBtmo = onOpenAboutBtmo
                )
            }

            item {
                OrganizationAtlasAngelsSection(
                    organizationName = musiciansOrg?.name ?: "تشکل نوازندگان و موزیسین‌ها",
                    notableMembers = notableMembers,
                    currentUserName = session.displayName,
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
