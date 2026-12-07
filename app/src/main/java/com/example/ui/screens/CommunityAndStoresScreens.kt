package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CategoryNode
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.ExternalLink
import com.example.data.model.MediaItem
import com.example.data.model.OrganizationItem
import com.example.data.model.ProductItem
import com.example.data.model.SeedData
import com.example.data.model.Store
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoBottomAuthCard
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoEmptyStateCard
import com.example.ui.components.BetmoLinkActionCard
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.components.RequestSubmissionDialog
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.UrlUtils

@Composable
fun CommunityScreen(
    categories: List<CategoryNode>,
    contactSettings: ContactSettings,
    onOpenGroup: (String) -> Unit,
    onOpenContact: () -> Unit,
    organizations: List<OrganizationItem> = emptyList(),
    onOpenOrganization: (String) -> Unit = {},
    onOpenAmbassadorPortal: () -> Unit = {},
    onOpenSkillCenterRedirect: () -> Unit = {},
    onOpenOrgTracks: (() -> Unit)? = null,
    onOpenBand: () -> Unit = {},
    onOpenClubs: () -> Unit = {},
    onOpenSaraye: () -> Unit = {},
    onOpenPerformances: () -> Unit = {},
    onOpenStudentSector: () -> Unit = {},
    onOpenUniversitySector: () -> Unit = {},
    onOpenCivicSector: () -> Unit = {},
    onOpenMusiciansSector: () -> Unit = {},
    isAuthenticated: Boolean = false,
    onOpenAuth: (Boolean) -> Unit = {},
    onOpenProfile: () -> Unit = {}
) {
    // Strictly exclude comm_skill_center from general Community groups (belongs under Angels track)
    val groups = categories
        .filter { it.sectionType == "COMMUNITY_GROUP" && it.active && it.id != "comm_skill_center" }
        .ifEmpty { SeedData.communityGroups }
    val activeOrgs = organizations.filter { it.active }

    val unifiedOrganizations = remember(groups, activeOrgs) {
        val matchedOrgIds = mutableSetOf<String>()
        val mergedFromGroups = groups.map { group ->
            val groupSuffix = group.id.removePrefix("comm_")
            val matchedOrg = activeOrgs.firstOrNull { org ->
                org.id == "org_$groupSuffix" || org.name.trim() == group.title.trim()
            }
            if (matchedOrg != null) {
                matchedOrgIds += matchedOrg.id
            }
            Triple(group, matchedOrg, matchedOrg?.id ?: group.id)
        }
        val standaloneOrgs = activeOrgs
            .filter { it.id !in matchedOrgIds }
            .map { org ->
                Triple<CategoryNode?, OrganizationItem?, String>(null, org, org.id)
            }
        mergedFromGroups + standaloneOrgs
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .testTag("community_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = TraditionalJade,
                backgroundImageRes = R.drawable.img_btmo_corridor
            ) {
                BetmoAccentBadge(
                    text = "شبکه زنده تشکل‌های موسیقی",
                    accentColor = TraditionalJade
                )
                Text(
                    text = "تشکل‌های موسیقی کرمانشاه (MOK)",
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "MOK پیونددهنده تشکل‌های مستقل موسیقی کرمانشاه است؛ هر تشکل هویت و اعضای مستقل خود را دارد و در این شبکه با سایر انجمن‌ها و مراکز هم‌افزایی می‌کند.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.92f)
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onOpenAmbassadorPortal,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = LuxuryBlack),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("community_ambassador_btn")
                    ) {
                        Icon(Icons.Default.Badge, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("پورتال سفیران", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenSkillCenterRedirect,
                        border = BorderStroke(1.2.dp, GoldLight),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("community_angels_redirect_btn")
                    ) {
                        Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = GoldLight)
                        Spacer(Modifier.width(4.dp))
                        Text("انجلز و مهارت‌آموزی", color = WarmWhite, maxLines = 1)
                    }
                }
                if (onOpenOrgTracks != null) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onOpenOrgTracks,
                        border = BorderStroke(1.2.dp, GoldAccent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("community_org_tracks_btn")
                    ) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = GoldLight)
                        Spacer(Modifier.width(6.dp))
                        Text("تشکل مناسب خود را انتخاب کنید (۴ بخش اصلی)", color = GoldLight, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("community_production_audience_card"),
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.dp, DeepGold.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "ساختار فعالیت تشکل‌های موسیقی",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "بخش اول — تولید و فعالیت موسیقایی: ۱. گروه‌نوازی  •  ۲. کلوب  •  ۳. سرا",
                        style = MaterialTheme.typography.bodySmall,
                        color = TraditionalJade,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenBand,
                            border = BorderStroke(1.dp, TraditionalJade),
                            modifier = Modifier.weight(1f).height(44.dp).testTag("community_prod_group_btn")
                        ) {
                            Text("گروه‌نوازی", color = DarkBrown, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onOpenClubs,
                            border = BorderStroke(1.dp, TraditionalJade),
                            modifier = Modifier.weight(1f).height(44.dp).testTag("community_prod_club_btn")
                        ) {
                            Text("کلوب", color = DarkBrown, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onOpenSaraye,
                            border = BorderStroke(1.dp, TraditionalJade),
                            modifier = Modifier.weight(1f).height(44.dp).testTag("community_prod_sara_btn")
                        ) {
                            Text("سرا", color = DarkBrown, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Text(
                        text = "بخش دوم — مصرف و مخاطبان موسیقی: ۴. باشگاه",
                        style = MaterialTheme.typography.bodySmall,
                        color = ClassicalNavy,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = onOpenPerformances,
                        border = BorderStroke(1.dp, ClassicalNavy),
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("community_audience_bashgah_btn")
                    ) {
                        Text("ورود به باشگاه مخاطبان و فضاهای اجرا", color = ClassicalNavy, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("community_four_sectors_card"),
                shape = RoundedCornerShape(18.dp),
                borderStroke = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "۴ بخش اصلی تشکل‌های MOK",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "۱. دانش‌آموزان • ۲. دانشجویان • ۳. شهروندان آزاد • ۴. نوازندگان و موزیسین‌ها",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onOpenStudentSector,
                            border = BorderStroke(1.dp, TraditionalJade),
                            modifier = Modifier.weight(1f).height(44.dp).testTag("community_sector_student_btn")
                        ) { Text("دانش‌آموزان", color = DarkBrown, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        OutlinedButton(
                            onClick = onOpenUniversitySector,
                            border = BorderStroke(1.dp, ClassicalNavy),
                            modifier = Modifier.weight(1f).height(44.dp).testTag("community_sector_university_btn")
                        ) { Text("دانشجویان", color = DarkBrown, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onOpenCivicSector,
                            border = BorderStroke(1.dp, DeepGold),
                            modifier = Modifier.weight(1f).height(44.dp).testTag("community_sector_civic_btn")
                        ) { Text("شهروندان آزاد", color = DarkBrown, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        OutlinedButton(
                            onClick = onOpenMusiciansSector,
                            border = BorderStroke(1.dp, StageBurgundy),
                            modifier = Modifier.weight(1f).height(44.dp).testTag("community_sector_musicians_btn")
                        ) { Text("نوازندگان و موزیسین‌ها", color = StageBurgundy, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                }
            }
        }

        item {
            MusicalRhythmDivider(accentColor = DeepGold)
            Text(
                text = "شاخه‌های ارتباطی و زیرمجموعه‌های تشکل‌ها",
                style = MaterialTheme.typography.titleMedium,
                color = DarkBrown,
                fontWeight = FontWeight.Bold
            )
        }

        itemsIndexed(unifiedOrganizations, key = { _, item -> "org_branch_${item.third}" }) { index, (group, matchedOrg, stableId) ->
            val title = matchedOrg?.name ?: group?.title.orEmpty()
            val description = matchedOrg?.description?.takeIf { it.isNotBlank() } ?: group?.description.orEmpty()
            val cardTag = if (matchedOrg != null) "community_org_card_${matchedOrg.id}" else "community_group_card_$stableId"
            StaggeredLuxuryReveal(index = index) {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(cardTag),
                    shape = RoundedCornerShape(18.dp),
                    borderStroke = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.35f)),
                    onClick = {
                        if (matchedOrg != null) {
                            onOpenOrganization(matchedOrg.id)
                        } else if (group != null) {
                            onOpenGroup(group.id)
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(TraditionalJade.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Groups, contentDescription = null, tint = TraditionalJade)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                            if (matchedOrg != null && matchedOrg.categoryType.isNotBlank()) {
                                Text(
                                    text = matchedOrg.categoryType,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (description.isNotBlank()) {
                                Text(
                                    text = description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            if (matchedOrg != null && matchedOrg.services.isNotBlank()) {
                                Text(
                                    text = "خدمات: ${matchedOrg.services}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkBrown.copy(alpha = 0.78f)
                                )
                            }
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = DeepGold)
                    }
                }
            }
        }

        item {
            BetmoBottomAuthCard(
                isAuthenticated = isAuthenticated,
                onOpenAuth = onOpenAuth,
                onOpenProfile = onOpenProfile,
                testTagPrefix = "community"
            )
        }
        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
fun CommunityGroupDetailScreen(
    group: CategoryNode,
    pages: List<CmsPage>,
    mediaItems: List<MediaItem>,
    links: List<ExternalLink>,
    contactSettings: ContactSettings,
    currentUserName: String,
    isEditor: Boolean,
    onOpenMedia: (String) -> Unit,
    onOpenLink: (ExternalLink) -> Unit,
    onSubmitRequest: (userName: String, phone: String, requestType: String, targetTitle: String, description: String) -> Unit,
    onOpenContact: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    val subsections = SeedData.communitySubsections
    var selectedTab by remember { mutableIntStateOf(0) }
    var showMembershipDialog by remember { mutableStateOf(false) }

    val activeSub = subsections[selectedTab]
    val subKey = "${group.id}_${activeSub.first}"
    val matchedPages = pages.filter { it.categoryId == subKey || it.categoryId == group.id }
    val matchedMedia = mediaItems.filter {
        (it.categoryId == subKey || it.categoryId == group.id ||
            (activeSub.first == "barg_rizan" && it.active)) && (it.approved || isEditor)
    }
    val matchedLinks = links.filter { it.categoryId == subKey || it.categoryId == group.id }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
    ) {
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = WarmWhite,
            contentColor = DarkBrown,
            edgePadding = 12.dp,
            indicator = { tabPositions ->
                if (selectedTab in tabPositions.indices) {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = TraditionalJade
                    )
                }
            }
        ) {
            subsections.forEachIndexed { index, (key, label) ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = label,
                            color = if (selectedTab == index) TraditionalJade else TextSecondary,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    modifier = Modifier.testTag("community_sub_tab_$key")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                BetmoSectionHeroCard(
                    accentColor = ClassicalNavy,
                    backgroundImageRes = R.drawable.img_hero_music_world
                ) {
                    BetmoAccentBadge(text = activeSub.second, accentColor = TraditionalJade)
                    Text(
                        text = "${group.title} • ${activeSub.second}",
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = group.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmWhite.copy(alpha = 0.9f)
                    )
                    if (activeSub.first == "membership" || activeSub.first == "angels" || activeSub.first == "atlas") {
                        Spacer(Modifier.height(4.dp))
                        LuxuryGoldButton(
                            onClick = { showMembershipDialog = true },
                            darkStyle = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("community_request_button")
                        ) {
                            Text("ثبت درخواست ${activeSub.second} در ${group.title}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (matchedPages.isEmpty() && matchedMedia.isEmpty() && matchedLinks.isEmpty()) {
                item {
                    BetmoEmptyStateCard(
                        title = "محتوای بخش «${activeSub.second}» آماده تکمیل است",
                        subtitle = "اخبار، اطلاعیه‌ها، فعالیت‌ها، اعضا و لینک‌های مرتبط با ${group.title} از پنل مدیریت در این بخش منتشر می‌شوند.",
                        isEditor = isEditor,
                        onOpenAdmin = onOpenAdmin,
                        onContactSupport = onOpenContact
                    )
                }
            } else {
                items(matchedPages) { page ->
                    BetmoLuxuryGlassCard(shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (page.coverImage.isNotBlank()) {
                                AsyncImage(
                                    model = page.coverImage,
                                    contentDescription = page.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                            Text(page.title, style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                            Text(page.content, style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
                        }
                    }
                }

                if (matchedMedia.isNotEmpty()) {
                    item {
                        MusicalRhythmDivider(accentColor = StageBurgundy)
                        Text(
                            text = if (activeSub.first == "barg_rizan") "آثار و ویدئوهای برگریزان" else "ویدئوهای مرتبط",
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(matchedMedia.take(10)) { media ->
                        BetmoLuxuryGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            onClick = { onOpenMedia(media.id) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.PlayCircle, contentDescription = null, tint = StageBurgundy, modifier = Modifier.size(34.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(media.title, style = MaterialTheme.typography.titleSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                                    if (media.description.isNotBlank()) {
                                        Text(media.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }

                items(matchedLinks) { link ->
                    BetmoLinkActionCard(link = link, onOpenLink = onOpenLink)
                }
            }

            item {
                BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showMembershipDialog) {
        RequestSubmissionDialog(
            title = "درخواست ${activeSub.second}",
            requestType = "MEMBERSHIP",
            targetTitle = "${group.title} - ${activeSub.second}",
            defaultName = currentUserName,
            onDismiss = { showMembershipDialog = false },
            onSubmit = onSubmitRequest
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoresScreen(
    stores: List<Store>,
    contactSettings: ContactSettings,
    isEditor: Boolean,
    onOpenStore: (String) -> Unit,
    onOpenContact: () -> Unit,
    onOpenAdmin: () -> Unit,
    servicesOnlyMode: Boolean = false,
    currentUserName: String = "",
    onSubmitServiceRequest: (userName: String, phone: String, requestType: String, targetTitle: String, description: String) -> Unit = { _, _, _, _, _ -> },
    onOpenArcMusic: () -> Unit = {},
    onOpenClinicMusic: () -> Unit = {},
    isAuthenticated: Boolean = false,
    onOpenAuth: (Boolean) -> Unit = {},
    onOpenProfile: () -> Unit = {}
) {
    var activeServiceTarget by remember { mutableStateOf<String?>(null) }
    val corridors = remember(servicesOnlyMode) {
        if (servicesOnlyMode) {
            listOf("همه", "نقاشی روی ساز", "خدمات خانه‌کاری نوازندگان", "اکسسوری طرح موسیقی", "تعمیرات و استودیو")
        } else {
            listOf("همه", "سازفروشی‌ها", "لوازم و اکسسوری موسیقی", "کتاب و منابع موسیقی", "سایر")
        }
    }
    var selectedCorridor by remember(servicesOnlyMode) { mutableStateOf("همه") }
    val filteredStores = remember(stores, selectedCorridor, servicesOnlyMode) {
        val baseStores = stores.filter { it.active }.let { active ->
            if (servicesOnlyMode) {
                active.filter {
                    val h = "${it.name} ${it.services} ${it.description}"
                    it.services.isNotBlank() || h.contains("تعمیر") || h.contains("صدا") ||
                        h.contains("استودیو") || h.contains("تنظیم") || h.contains("خدمات") ||
                        h.contains("پلاتو") || h.contains("کوک") || h.contains("نقاشی") || h.contains("اکسسوری")
                }
            } else {
                active
            }
        }
        when (selectedCorridor) {
            "سازفروشی‌ها" -> baseStores.filter {
                val haystack = "${it.name} ${it.products} ${it.description} ${it.services}"
                haystack.contains("ساز") || haystack.contains("پیانو") || haystack.contains("گیتار") || haystack.contains("تار") || haystack.contains("ویولن")
            }
            "لوازم و اکسسوری موسیقی" -> baseStores.filter {
                val haystack = "${it.name} ${it.products} ${it.description} ${it.services}"
                haystack.contains("لوازم") || haystack.contains("اکسسوری") || haystack.contains("سیم") || haystack.contains("کیف") || haystack.contains("تجهیزات")
            }
            "کتاب و منابع موسیقی" -> baseStores.filter {
                val haystack = "${it.name} ${it.products} ${it.description} ${it.services}"
                haystack.contains("کتاب") || haystack.contains("نت") || haystack.contains("منابع") || haystack.contains("آموزش")
            }
            "نقاشی روی ساز" -> baseStores.filter {
                "${it.name} ${it.services} ${it.description}".contains("نقاشی")
            }
            "خدمات خانه‌کاری نوازندگان" -> baseStores.filter {
                val h = "${it.name} ${it.services} ${it.description}"
                h.contains("خانه‌کاری") || h.contains("خانه") || h.contains("پلاتو") || h.contains("نوازندگان")
            }
            "اکسسوری طرح موسیقی" -> baseStores.filter {
                "${it.name} ${it.products} ${it.services}".contains("اکسسوری")
            }
            "تعمیرات و استودیو" -> baseStores.filter {
                val h = "${it.name} ${it.services} ${it.description}"
                h.contains("تعمیر") || h.contains("کوک") || h.contains("صدا") || h.contains("استودیو")
            }
            "سایر" -> baseStores.filter {
                val haystack = "${it.name} ${it.products} ${it.description} ${it.services}"
                !haystack.contains("کتاب") && !haystack.contains("اکسسوری") && !haystack.contains("نت")
            }
            else -> baseStores
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .testTag(if (servicesOnlyMode) "music_services_screen" else "stores_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = if (servicesOnlyMode) TraditionalJade else FestivalAmber,
                backgroundImageRes = if (servicesOnlyMode) R.drawable.img_hero_music_world else R.drawable.img_inst_santoor
            ) {
                BetmoAccentBadge(
                    text = if (servicesOnlyMode) "خدمات تخصصی و فنی موسیقی" else "بازار تخصصی ساز و تجهیزات",
                    accentColor = if (servicesOnlyMode) TraditionalJade else FestivalAmber
                )
                Text(
                    text = if (servicesOnlyMode) "مراکز خدمات موسیقی همکار MOK" else "فروشگاه‌های موسیقی همکار MOK",
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (servicesOnlyMode) {
                        "سفارش نقاشی روی ساز، خدمات خانه‌کاری برای نوازندگان، اکسسوری‌های دارای طرح موسیقی و خدمات تخصصی همکار"
                    } else {
                        "معرفی فروشگاه‌های ساز، لوازم و اکسسوری، کتاب‌های موسیقی و تجهیزات هنری"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.92f)
                )
            }
        }

        if (servicesOnlyMode) {
            item {
                val featuredServices = remember {
                    listOf(
                        Triple(
                            "music_service_card_paint",
                            "سفارش نقاشی روی ساز",
                            "طراحی و اجرای نقاشی هنری اختصاصی روی صفحه و بدنه سازهای زهی، کوبه‌ای و چوبی با رنگ‌های محافظ آکوستیک."
                        ) to Icons.Default.Brush,
                        Triple(
                            "music_service_card_khanekari",
                            "خدمات خانه‌کاری برای نوازندگان",
                            "تجهیز فضای اختصاصی تمرین و نگهداری ساز، چیدمان آکوستیک خانگی و هماهنگی خدمات فنی ویژه نوازندگان."
                        ) to Icons.Default.HomeRepairService,
                        Triple(
                            "music_service_card_accessories",
                            "اکسسوری‌های دارای طرح موسیقی",
                            "پیک، بند ساز، قاب، پیکسل، ماگ، پوشاک و اقلام دکوراتیو اختصاصی با نقوش اصیل و مدرن موسیقی."
                        ) to Icons.Default.ShoppingBag
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("music_services_featured_cards"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "خدمات ویژه و سفارشی مراکز موسیقی MOK",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    featuredServices.forEach { (meta, iconVec) ->
                        val (tag, title, desc) = meta
                        BetmoLuxuryGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(tag),
                            shape = RoundedCornerShape(18.dp),
                            borderStroke = BorderStroke(1.2.dp, TraditionalJade.copy(alpha = 0.45f)),
                            onClick = { activeServiceTarget = title }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(TraditionalJade.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(iconVec, contentDescription = null, tint = TraditionalJade)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(title, style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                                        Text(desc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { activeServiceTarget = title },
                                    border = BorderStroke(1.dp, TraditionalJade),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .testTag("${tag}_btn")
                                ) {
                                    Text("ثبت سفارش / درخواست مشاوره", color = TraditionalJade, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                corridors.forEach { corridor ->
                    FilterChip(
                        selected = selectedCorridor == corridor,
                        onClick = { selectedCorridor = corridor },
                        label = { Text(corridor) },
                        modifier = Modifier.testTag("store_corridor_$corridor")
                    )
                }
            }
        }

        if (filteredStores.isEmpty()) {
            item {
                BetmoEmptyStateCard(
                    title = if (servicesOnlyMode) {
                        if (selectedCorridor == "همه") "هنوز مرکز خدمات موسیقی ثبت نشده است" else "مرکزی در بخش «$selectedCorridor» ثبت نشده است"
                    } else {
                        if (selectedCorridor == "همه") "هنوز فروشگاهی ثبت نشده است" else "فروشگاهی در راهرو «$selectedCorridor» ثبت نشده است"
                    },
                    subtitle = "مراکز و فروشگاه‌های معتبر موسیقی پس از ثبت توسط مدیر مجموعه در این بخش نمایش داده می‌شوند.",
                    isEditor = isEditor,
                    onOpenAdmin = onOpenAdmin,
                    onContactSupport = onOpenContact
                )
            }
        } else {
            item {
                MusicalRhythmDivider(accentColor = FestivalAmber)
            }
            itemsIndexed(filteredStores, key = { _, it -> it.id }) { index, store ->
                StaggeredLuxuryReveal(index = index) {
                    BetmoLuxuryGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("store_card_${store.id}"),
                        shape = RoundedCornerShape(18.dp),
                        borderStroke = BorderStroke(1.dp, GoldHairline),
                        onClick = { onOpenStore(store.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(FestivalAmber.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                val img = store.logoUrl.ifBlank { store.imageUrl }
                                if (img.isNotBlank()) {
                                    AsyncImage(
                                        model = img,
                                        contentDescription = store.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Default.Storefront, contentDescription = null, tint = FestivalAmber, modifier = Modifier.size(28.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(store.name, style = MaterialTheme.typography.titleMedium, color = DarkBrown, fontWeight = FontWeight.Bold)
                                if (store.address.isNotBlank()) {
                                    Text(store.address, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (store.products.isNotBlank()) {
                                    Text(store.products, style = MaterialTheme.typography.bodySmall, color = DeepGold, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = DeepGold)
                        }
                    }
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stores_cross_links_card"),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ارتباط فروشگاه‌ها و خدمات با برنامه‌های تخصصی",
                        style = MaterialTheme.typography.titleSmall,
                        color = DarkBrown,
                        fontWeight = FontWeight.Bold
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenArcMusic,
                            border = BorderStroke(1.dp, ClassicalNavy),
                            modifier = Modifier.weight(1f).height(46.dp).testTag("stores_open_arc_btn")
                        ) {
                            Text("ARC MUSIC", color = ClassicalNavy, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenClinicMusic,
                            border = BorderStroke(1.dp, TraditionalJade),
                            modifier = Modifier.weight(1f).height(46.dp).testTag("stores_open_clinic_btn")
                        ) {
                            Text("کلینیک موزیک", color = TraditionalJade, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
        item {
            BetmoBottomAuthCard(
                isAuthenticated = isAuthenticated,
                onOpenAuth = onOpenAuth,
                onOpenProfile = onOpenProfile,
                testTagPrefix = "stores"
            )
        }
        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
        item { Spacer(Modifier.height(72.dp)) }
    }

    activeServiceTarget?.let { targetTitle ->
        RequestSubmissionDialog(
            title = "سفارش خدمت: $targetTitle",
            requestType = "MUSIC_SERVICE",
            targetTitle = targetTitle,
            defaultName = currentUserName,
            onDismiss = { activeServiceTarget = null },
            onSubmit = { userName, phone, reqType, target, desc ->
                onSubmitServiceRequest(userName, phone, reqType, target, desc)
                activeServiceTarget = null
            }
        )
    }
}

@Composable
fun StoreDetailScreen(
    store: Store?,
    contactSettings: ContactSettings,
    onOpenContact: () -> Unit,
    products: List<ProductItem> = emptyList(),
    onOpenProduct: (String) -> Unit = {}
) {
    val context = LocalContext.current
    if (store == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CreamBg)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("اطلاعات فروشگاه یافت نشد.", style = MaterialTheme.typography.titleMedium, color = DarkBrown)
        }
        return
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = FestivalAmber,
                backgroundImageRes = R.drawable.img_inst_tar_setar
            ) {
                BetmoAccentBadge(text = "فروشگاه همکار MOK", accentColor = FestivalAmber)
                Text(store.name, style = MaterialTheme.typography.headlineSmall, color = GoldLight, fontWeight = FontWeight.Bold)
                if (store.address.isNotBlank()) {
                    Text(store.address, style = MaterialTheme.typography.bodySmall, color = WarmWhite.copy(alpha = 0.88f))
                }
            }
        }
        item {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (store.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = store.imageUrl,
                            contentDescription = store.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    if (store.description.isNotBlank()) {
                        Text(store.description, style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
                    }
                    if (store.address.isNotBlank()) {
                        Text("نشانی: ${store.address}", style = MaterialTheme.typography.bodyMedium, color = DarkBrown, fontWeight = FontWeight.SemiBold)
                    }
                    if (store.products.isNotBlank()) {
                        Text("محصولات: ${store.products}", style = MaterialTheme.typography.bodyMedium, color = DeepGold)
                    }
                    if (store.services.isNotBlank()) {
                        Text("خدمات: ${store.services}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (store.phone.isNotBlank()) {
                            LuxuryGoldButton(
                                onClick = { UrlUtils.dialPhone(context, store.phone) },
                                darkStyle = true,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, tint = GoldLight)
                                Spacer(Modifier.width(6.dp))
                                Text("تماس")
                            }
                        }
                        if (store.website.isNotBlank()) {
                            OutlinedButton(
                                onClick = { UrlUtils.openExternalBrowser(context, store.website) },
                                border = BorderStroke(1.dp, DeepGold),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                            ) {
                                Icon(Icons.Default.Language, contentDescription = null, tint = DarkBrown)
                                Spacer(Modifier.width(6.dp))
                                Text("وب‌سایت", color = DarkBrown, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        val storeProducts = products.filter {
            it.active && it.published && it.ownerType.equals("STORE", true) && it.ownerId == store.id
        }
        if (storeProducts.isNotEmpty()) {
            item {
                Text(
                    text = "محصولات و خدمات فروشگاه",
                    style = MaterialTheme.typography.titleMedium,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold
                )
            }
            items(storeProducts, key = { it.id }) { prod ->
                ProductPreviewCard(product = prod, onOpenProduct = onOpenProduct)
            }
        }
        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}
