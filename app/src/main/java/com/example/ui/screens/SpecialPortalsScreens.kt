package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AngelsColorGroup
import com.example.data.model.ContactSettings
import com.example.data.model.NotableMember
import com.example.data.model.NotableMemberSector
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.UnifiedMembershipUserOverview
import com.example.data.model.UserPosition
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.OrganizationAtlasAngelsSection
import com.example.ui.components.PositionApplicationDialog
import com.example.ui.components.UnifiedTwoIconMembershipCard
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

@Composable
private fun PortalFamiliarityGateCard(
    question: String,
    familiar: Boolean?,
    onSelectFamiliar: (Boolean) -> Unit,
    yesButtonTag: String,
    noButtonTag: String,
    accent: Color
) {
    BetmoLuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        borderStroke = BorderStroke(1.3.dp, accent.copy(alpha = 0.55f))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = question,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LuxuryGoldButton(
                    onClick = { onSelectFamiliar(true) },
                    darkStyle = familiar == true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(yesButtonTag)
                ) {
                    Text("بله، آشنایی دارم", fontWeight = FontWeight.Normal)
                }
                OutlinedButton(
                    onClick = { onSelectFamiliar(false) },
                    border = BorderStroke(1.2.dp, accent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag(noButtonTag)
                ) {
                    Text("خیر، معرفی را ببینم", color = TextPrimary, fontWeight = FontWeight.Normal)
                }
            }
        }
    }
}

@Composable
private fun PortalVideoAndBtmoIntroCard(
    videoTitle: String,
    introSummary: String,
    videoNote: String,
    onOpenAboutBtmo: () -> Unit,
    testTagPrefix: String
) {
    var showVideoPreview by remember { mutableStateOf(false) }
    BetmoLuxuryGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_intro_section"),
        borderStroke = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.65f))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = videoTitle,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            Text(
                text = introSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = LuxuryBlack,
                border = BorderStroke(1.dp, GoldAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showVideoPreview = !showVideoPreview }
                    .testTag("${testTagPrefix}_video_placeholder")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = GoldLight, modifier = Modifier.size(32.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("جایگاه ویدئوی معرفی رسمی", style = MaterialTheme.typography.labelLarge, color = GoldLight, fontWeight = FontWeight.Normal)
                        Text(videoNote, style = MaterialTheme.typography.bodySmall, color = WarmWhite.copy(alpha = 0.85f))
                    }
                }
            }
            AnimatedVisibility(visible = showVideoPreview) {
                Text(
                    text = "این جایگاه برای پخش مستقیم ویدئوی معرفی از آپارات یا رسانه بارگذاری‌شده توسط مدیریت آماده است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DeepGold
                )
            }
            OutlinedButton(
                onClick = onOpenAboutBtmo,
                border = BorderStroke(1.dp, DeepGold),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("${testTagPrefix}_about_btmo_btn")
            ) {
                Icon(Icons.Default.Info, contentDescription = null, tint = DeepGold)
                Spacer(Modifier.width(8.dp))
                Text("آشنایی با بتمو و مراکز تخصصی همکار", color = TextPrimary, fontWeight = FontWeight.Normal)
            }
        }
    }
}

@Composable
fun AtlasPortalScreen(
    portalSession: PortalAuthSession,
    organizations: List<OrganizationItem>,
    contactSettings: ContactSettings,
    onSubmitRequest: (userName: String, phone: String, requestType: String, targetTitle: String, description: String) -> Unit,
    onOpenAboutBtmo: () -> Unit,
    onOpenClubs: () -> Unit,
    onOpenContact: () -> Unit,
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
        onDone: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, onDone -> onDone() },
    onSaveNotableMember: ((NotableMember) -> Unit)? = null,
    onDeleteNotableMember: ((String) -> Unit)? = null,
    unifiedMembershipOverview: UnifiedMembershipUserOverview = UnifiedMembershipUserOverview(),
    isMembershipBusy: Boolean = false,
    onRequireAuthForMembership: () -> Unit = {},
    onSubmitUnifiedMembership: (
        requestKind: String,
        firstName: String,
        lastName: String,
        phone: String,
        note: String,
        nationalId: String,
        confirmOverwrite: Boolean
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onSubmitRequestWithIdentity: ((
        firstName: String,
        lastName: String,
        userName: String,
        phone: String,
        requestType: String,
        targetTitle: String,
        description: String,
        nationalId: String,
        confirmOverwrite: Boolean
    ) -> Unit)? = null
) {
    var familiar by remember { mutableStateOf<Boolean?>(null) }
    var showApplyDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("atlas_portal_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = ClassicalNavy,
                backgroundImageRes = R.drawable.img_btmo_corridor
            ) {
                BetmoAccentBadge(text = "پورتال ویژه هنرجویان خارج از بتمو", accentColor = ClassicalNavy)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Explore, contentDescription = null, tint = GoldLight)
                    Text(
                        text = "پورتال اطلس هنرمندان",
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal
                    )
                }
                Text(
                    text = "اطلس‌ها بستری برای معرفی و مشارکت خوانندگان، موزیسین‌ها و هنرمندانی هستند که خارج از مجموعه موک آموزش دیده‌اند و می‌توانند با تکیه بر مهارت‌ها و تجربیات هنری خود، در فعالیت‌ها و برنامه‌های موسیقی موک حضور داشته باشند.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.92f)
                )
            }
        }

        item {
            UnifiedTwoIconMembershipCard(
                entitlementKey = "ATLAS_PORTAL",
                sectionTitleFa = "عضویت و تمدید پورتال آتلس‌ها (۳۰ روزه)",
                sectionSubtitleFa = "ثبت درخواست عضویت یا تمدید ۳۰ روزه آتلس نیازمند کد ملی ۱۰ رقمی و تأیید کارشناس است. کد ملی با دسترسی محدود نگهداری می‌شود.",
                overview = unifiedMembershipOverview,
                portalSession = portalSession,
                isBusy = isMembershipBusy,
                requiresNationalId = true,
                showBtmoBadge = false,
                onRequireAuth = onRequireAuthForMembership,
                onSubmitRequest = onSubmitUnifiedMembership,
                tagPrefix = "atlas_portal"
            )
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("atlas_independence_notice"),
                shape = RoundedCornerShape(16.dp),
                borderStroke = BorderStroke(1.2.dp, ClassicalNavy.copy(alpha = 0.45f))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "معرفی و استقلال بخش اطلس‌ها",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    Text(
                        text = "اطلس‌ها بستری مستقل برای خوانندگان، موزیسین‌ها و هنرمندانی است که خارج از مجموعه موک آموزش دیده‌اند تا با تکیه بر مهارت‌ها و تجربیات هنری خود در برنامه‌ها، فضاهای اجرا، کلوب‌ها و رویدادهای موسیقی موک حضور و مشارکت داشته باشند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.85f)
                    )
                }
            }
        }

        item {
            PortalFamiliarityGateCard(
                question = "آیا با اطلس هنرمندان آشنایی دارید؟",
                familiar = familiar,
                onSelectFamiliar = { isYes ->
                    familiar = isYes
                    if (isYes) showApplyDialog = true
                },
                yesButtonTag = "atlas_gate_yes",
                noButtonTag = "atlas_gate_no",
                accent = ClassicalNavy
            )
        }

        if (familiar == false) {
            item {
                PortalVideoAndBtmoIntroCard(
                    videoTitle = "معرفی کامل اطلس هنرمندان MOK",
                    introSummary = "هنرجویان جایگاه اطلس هنرمندان دسترسی مشاهده به کلوب‌ها، فضاهای اجرا، سرای نوازندگان و اعضای شاخص تشکل‌ها را دارند و می‌توانند در رویدادها و کارگاه‌ها ثبت‌نام کنند. (توجه: ورود به چت کلوب‌ها مخصوص انجلسهای تأییدشده است.)",
                    videoNote = "مشاهده ساختار اطلس، تفاوت دسترسی با انجلسها و نحوه ثبت‌نام",
                    onOpenAboutBtmo = onOpenAboutBtmo,
                    testTagPrefix = "atlas_portal"
                )
            }
        }

        item {
            BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "ورود و ثبت درخواست در اطلس هنرمندان",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    Text(
                        text = "برای بررسی عضویت اطلس، مشخصات ساز تخصصی، مدت آموزش، محل آموزش و تشکل مقصد خود را تکمیل کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.85f)
                    )
                    LuxuryGoldButton(
                        onClick = { showApplyDialog = true },
                        darkStyle = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("atlas_portal_open_form_btn")
                    ) {
                        Text("تکمیل فرم درخواست اطلس هنرمندان", fontWeight = FontWeight.Normal)
                    }
                    OutlinedButton(
                        onClick = onOpenClubs,
                        border = BorderStroke(1.dp, DeepGold),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("مشاهده کلوب‌ها و فضاهای اجرا", color = TextPrimary, fontWeight = FontWeight.Normal)
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("atlas_notable_members_section"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OrganizationAtlasAngelsSection(
                    organizationName = "اطلس موسیقی MOK",
                    notableMembers = notableMembers,
                    currentUserName = portalSession.displayName,
                    canManageCards = portalSession.canManageNotableMemberCards,
                    onUploadPhoto = onUploadMemberPhoto,
                    onRegisterMember = onRegisterOrgMemberInGazette,
                    onSaveMember = onSaveNotableMember,
                    onDeleteMember = onDeleteNotableMember
                )

                val additionalHonorMembers = remember(notableMembers) {
                    notableMembers.filter {
                        val s = NotableMemberSector.fromKey(it.sector)
                        s != NotableMemberSector.ATLAS && s != NotableMemberSector.GOLDEN_ANGELS
                    }
                }
                if (additionalHonorMembers.isNotEmpty()) {
                    BetmoLuxuryGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderStroke = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "سایر اعضای شاخص و منتخب تشکل‌ها (${additionalHonorMembers.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            additionalHonorMembers.forEach { member ->
                                val sec = NotableMemberSector.fromKey(member.sector)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CreamBg,
                                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("atlas_honor_member_${member.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = member.fullName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Normal
                                            )
                                            Text(
                                                text = listOfNotNull(
                                                    member.instrumentOrSpecialty.takeIf { it.isNotBlank() },
                                                    member.organizationOrGroup.takeIf { it.isNotBlank() }
                                                ).joinToString(" • "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = DeepGold
                                            )
                                        }
                                        BetmoAccentBadge(text = sec.badgeLabel, accentColor = ClassicalNavy)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact) }
        item { Spacer(Modifier.height(72.dp)) }
    }

    if (showApplyDialog) {
        PositionApplicationDialog(
            position = UserPosition.ATLAS,
            targetTitle = "پورتال اطلس هنرمندان",
            organizations = organizations,
            defaultName = portalSession.displayName,
            defaultPhone = portalSession.phone,
            onDismiss = { showApplyDialog = false },
            onSubmit = onSubmitRequest,
            onSubmitWithIdentity = onSubmitRequestWithIdentity
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorfulAssociationsPortalScreen(
    portalSession: PortalAuthSession,
    organizations: List<OrganizationItem>,
    contactSettings: ContactSettings,
    onRequestOrgMembership: (organizationId: String, trackKey: String, subUnit: String) -> Unit,
    onSubmitRequest: (userName: String, phone: String, requestType: String, targetTitle: String, description: String) -> Unit,
    onOpenAboutBtmo: () -> Unit,
    onOpenContact: () -> Unit
) {
    var familiar by remember { mutableStateOf<Boolean?>(null) }
    val activeOrgs = remember(organizations) { organizations.filter { it.active } }
    var selectedOrg by remember(activeOrgs) { mutableStateOf(activeOrgs.firstOrNull()) }
    var orgExpanded by remember { mutableStateOf(false) }
    var selectedColorTrack by remember { mutableStateOf(AngelsColorGroup.GOLD) }
    var userNote by remember { mutableStateOf("") }
    var guestName by remember { mutableStateOf(portalSession.displayName) }
    var guestPhone by remember { mutableStateOf(portalSession.phone) }
    LaunchedEffect(portalSession.userId, portalSession.displayName, portalSession.phone) {
        if (guestName.isBlank() && portalSession.displayName.isNotBlank()) guestName = portalSession.displayName
        if (guestPhone.isBlank() && portalSession.phone.isNotBlank()) guestPhone = portalSession.phone
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("colorful_portal_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = TraditionalJade,
                backgroundImageRes = R.drawable.img_hero_music_world
            ) {
                BetmoAccentBadge(text = "شبکه تشکل‌های رنگی MOK", accentColor = TraditionalJade)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Palette, contentDescription = null, tint = GoldLight)
                    Text(
                        text = "پورتال Golden Angels",
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal
                    )
                }
                Text(
                    text = "این شاخه ویژه افرادی است که به‌صورت حرفه‌ای در حوزه موسیقی فعالیت ندارند، اما می‌توانند در تیم موک و جامعه موسیقی کرمانشاه نقش مؤثری داشته باشند و از طریق توانمندی‌ها، تخصص‌ها و فعالیت‌های خود در پیشبرد اهداف موک مشارکت کنند.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.92f)
                )
            }
        }

        item {
            PortalFamiliarityGateCard(
                question = "آیا با Golden Angels آشنایی دارید؟",
                familiar = familiar,
                onSelectFamiliar = { familiar = it },
                yesButtonTag = "colorful_gate_yes",
                noButtonTag = "colorful_gate_no",
                accent = TraditionalJade
            )
        }

        if (familiar == false) {
            item {
                PortalVideoAndBtmoIntroCard(
                    videoTitle = "معرفی انجمن‌های کالرفول و مسیرهای رنگی",
                    introSummary = "انجمن‌های کالرفول با تقسیم‌بندی مأموریت‌های هنری، اجتماعی و آموزشی در رنگ‌های طلایی (پیشرو)، قرمز (اجرای پرشور)، آبی (همبستگی و گفتگو)، سبز (آموزش و رشد) و تیره (تخصصی و ساختاریافته)، پیوند تشکل‌ها را مدیریت می‌کنند.",
                    videoNote = "ویدئوی آشنایی با ساختار انجمن‌های کالرفول",
                    onOpenAboutBtmo = onOpenAboutBtmo,
                    testTagPrefix = "colorful_portal"
                )
            }
        }

        item {
            BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "انتخاب تشکل و ثبت درخواست پیوند / عضویت کالرفول",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    ExposedDropdownMenuBox(
                        expanded = orgExpanded,
                        onExpandedChange = { orgExpanded = !orgExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedOrg?.name ?: "انتخاب تشکل",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("تشکل مورد نظر") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = orgExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = orgExpanded, onDismissRequest = { orgExpanded = false }) {
                            activeOrgs.forEach { org ->
                                DropdownMenuItem(
                                    text = { Text(org.name) },
                                    onClick = {
                                        selectedOrg = org
                                        orgExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Text("انتخاب شاخه رنگی:", style = MaterialTheme.typography.labelLarge, color = DeepGold, fontWeight = FontWeight.Normal)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AngelsColorGroup.entries.filter { it != AngelsColorGroup.NONE }.forEach { colorGrp ->
                            val selected = selectedColorTrack == colorGrp
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) Color(colorGrp.hexColor).copy(alpha = 0.22f) else CreamBg,
                                border = BorderStroke(
                                    if (selected) 1.8.dp else 1.dp,
                                    Color(colorGrp.hexColor).copy(alpha = if (selected) 1f else 0.45f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedColorTrack = colorGrp }
                                    .testTag("colorful_track_${colorGrp.key}")
                            ) {
                                Text(
                                    text = colorGrp.titleFa,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    fontWeight = if (selected) FontWeight.Normal else FontWeight.Normal,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = guestName,
                        onValueChange = { guestName = it },
                        label = { Text("نام و نام خانوادگی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = guestPhone,
                        onValueChange = { guestPhone = it },
                        label = { Text("شماره تماس") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = userNote,
                        onValueChange = { userNote = it },
                        label = { Text("توضیحات همکاری / پیوند تشکل") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    LuxuryGoldButton(
                        onClick = {
                            val org = selectedOrg
                            if (org != null) {
                                onRequestOrgMembership(org.id, "COLORFUL_${selectedColorTrack.key}", selectedColorTrack.titleFa)
                            }
                            if (guestName.isNotBlank() && guestPhone.length >= 3) {
                                onSubmitRequest(
                                    guestName,
                                    guestPhone,
                                    "COLORFUL_LINK",
                                    "${org?.name ?: "انجمن کالرفول"} — ${selectedColorTrack.titleFa}",
                                    userNote.ifBlank { "درخواست عضویت و اتصال در شاخه ${selectedColorTrack.titleFa}" }
                                )
                            }
                        },
                        darkStyle = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("colorful_submit_btn")
                    ) {
                        Text("ثبت درخواست همکاری در Golden Angels", fontWeight = FontWeight.Normal)
                    }
                }
            }
        }

        item { BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact) }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
fun GoldenAngelsPortalScreen(
    portalSession: PortalAuthSession,
    organizations: List<OrganizationItem>,
    contactSettings: ContactSettings,
    onSubmitRequest: (userName: String, phone: String, requestType: String, targetTitle: String, description: String) -> Unit,
    onOpenAboutBtmo: () -> Unit,
    onOpenAngelsSkillCenter: () -> Unit,
    onOpenContact: () -> Unit,
    unifiedMembershipOverview: UnifiedMembershipUserOverview = UnifiedMembershipUserOverview(),
    isMembershipBusy: Boolean = false,
    onRequireAuthForMembership: () -> Unit = {},
    onSubmitUnifiedMembership: (
        requestKind: String,
        firstName: String,
        lastName: String,
        phone: String,
        note: String,
        nationalId: String,
        confirmOverwrite: Boolean
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onSubmitRequestWithIdentity: ((
        firstName: String,
        lastName: String,
        userName: String,
        phone: String,
        requestType: String,
        targetTitle: String,
        description: String,
        nationalId: String,
        confirmOverwrite: Boolean
    ) -> Unit)? = null
) {
    var familiar by remember { mutableStateOf<Boolean?>(null) }
    var showApplyDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback())
            .testTag("golden_angels_portal_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = StageBurgundy,
                backgroundImageRes = R.drawable.img_inst_piano
            ) {
                BetmoAccentBadge(text = "اعضای طلایی و تأییدشده MOK", accentColor = StageBurgundy)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = GoldLight)
                    Text(
                        text = "پورتال Golden Angels",
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldLight,
                        fontWeight = FontWeight.Normal
                    )
                }
                Text(
                    text = "این شاخه ویژه افرادی است که به‌صورت حرفه‌ای در حوزه موسیقی فعالیت ندارند، اما می‌توانند در تیم موک و جامعه موسیقی کرمانشاه نقش مؤثری داشته باشند و از طریق توانمندی‌ها، تخصص‌ها و فعالیت‌های خود در پیشبرد اهداف موک مشارکت کنند.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.92f)
                )
            }
        }

        item {
            UnifiedTwoIconMembershipCard(
                entitlementKey = "GOLDEN_ANGELS_PORTAL",
                sectionTitleFa = "عضویت و تمدید گلدن آنجلز (۳۰ روزه)",
                sectionSubtitleFa = "عضویت و تمدید ۳۰ روزه در شاخه گلدن آنجلز پس از بررسی و تأیید کارشناس فعال می‌گردد.",
                overview = unifiedMembershipOverview,
                portalSession = portalSession,
                isBusy = isMembershipBusy,
                requiresNationalId = false,
                showBtmoBadge = false,
                onRequireAuth = onRequireAuthForMembership,
                onSubmitRequest = onSubmitUnifiedMembership,
                tagPrefix = "golden_angels_portal"
            )
        }

        item {
            PortalFamiliarityGateCard(
                question = "آیا با Golden Angels و فعالیت‌های آنها آشنایی دارید؟",
                familiar = familiar,
                onSelectFamiliar = { isYes ->
                    familiar = isYes
                    if (isYes && !portalSession.isAngelsApproved) showApplyDialog = true
                },
                yesButtonTag = "golden_gate_yes",
                noButtonTag = "golden_gate_no",
                accent = StageBurgundy
            )
        }

        if (familiar == false) {
            item {
                PortalVideoAndBtmoIntroCard(
                    videoTitle = "معرفی Golden Angels",
                    introSummary = "این شاخه ویژه افرادی است که به‌صورت حرفه‌ای در حوزه موسیقی فعالیت ندارند، اما می‌توانند در تیم موک و جامعه موسیقی کرمانشاه نقش مؤثری داشته باشند و از طریق توانمندی‌ها، تخصص‌ها و فعالیت‌های خود در پیشبرد اهداف موک مشارکت کنند.",
                    videoNote = "ویدئوی معرفی فعالیت‌های Golden Angels و نحوه مشارکت در تیم موک",
                    onOpenAboutBtmo = onOpenAboutBtmo,
                    testTagPrefix = "golden_portal"
                )
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderStroke = BorderStroke(1.3.dp, GoldAccent)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "وضعیت فعلی شما: ${portalSession.angelsStatus.titleFa} • رنگ: ${portalSession.angelsColorGroup.titleFa}",
                        style = MaterialTheme.typography.labelLarge,
                        color = DeepGold,
                        fontWeight = FontWeight.Normal
                    )
                    if (portalSession.isAngelsApproved) {
                        LuxuryGoldButton(
                            onClick = onOpenAngelsSkillCenter,
                            darkStyle = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = GoldAccent)
                            Spacer(Modifier.width(8.dp))
                            Text("ورود به مرکز مهارت‌آموزی Golden Angels", fontWeight = FontWeight.Normal)
                        }
                    } else {
                        LuxuryGoldButton(
                            onClick = { showApplyDialog = true },
                            darkStyle = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("golden_angels_open_form_btn")
                        ) {
                            Text("ثبت درخواست عضویت و بررسی Golden Angels", fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }
        }

        item { BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact) }
        item { Spacer(Modifier.height(72.dp)) }
    }

    if (showApplyDialog) {
        PositionApplicationDialog(
            position = UserPosition.ANGELS,
            targetTitle = "پورتال Golden Angels",
            organizations = organizations,
            defaultName = portalSession.displayName,
            defaultPhone = portalSession.phone,
            onDismiss = { showApplyDialog = false },
            onSubmit = onSubmitRequest,
            onSubmitWithIdentity = onSubmitRequestWithIdentity
        )
    }
}
