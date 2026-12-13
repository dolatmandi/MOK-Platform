package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import com.example.data.model.PortalAuthSession
import com.example.data.model.ProductItem
import com.example.data.model.SeedData
import com.example.data.model.SmartMembershipSubmission
import com.example.data.model.Store
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoEmptyStateCard
import com.example.ui.components.BetmoLinkActionCard
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.GlobalAdminAddButton
import com.example.ui.components.GlobalAdminCardActionsRow
import com.example.ui.components.GlobalAdminDeleteConfirmDialog
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.components.RequestSubmissionDialog
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.components.instrumentDrawableForKey
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokMidnight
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
    onOpenIndependentSector: () -> Unit = {},
    isAuthenticated: Boolean = false,
    onOpenAuth: (Boolean) -> Unit = {},
    onOpenProfile: () -> Unit = {},
    smartMembershipProfile: SmartMembershipSubmission? = null,
    onOpenSmartMembership: ((categoryKey: String?, showResults: Boolean) -> Unit)? = null,
    portalSession: PortalAuthSession = PortalAuthSession(),
    onSaveOrganization: ((OrganizationItem) -> Unit)? = null,
    onDeleteOrganization: ((String) -> Unit)? = null,
    canAccessTeamForum: Boolean = false,
    onOpenTeamForum: (() -> Unit)? = null
) {
    var editingOrgDialog by remember { mutableStateOf<Pair<Boolean, OrganizationItem?>>(false to null) }
    var deletingOrgTarget by remember { mutableStateOf<OrganizationItem?>(null) }
    val canManageOrgs = portalSession.isAdminSession && portalSession.hasPermission("PAGES")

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

    val sectorBars = remember(
        onOpenStudentSector,
        onOpenUniversitySector,
        onOpenCivicSector,
        onOpenMusiciansSector
    ) {
        listOf(
            Triple("community_sector_student_btn", "تشکل دانش‌آموزی", Pair(Icons.Default.School, onOpenStudentSector)),
            Triple("community_sector_university_btn", "تشکل‌های دانشجویی", Pair(Icons.Default.AccountBalance, onOpenUniversitySector)),
            Triple("community_sector_civic_btn", "تشکل شهروندان آزاد", Pair(Icons.Default.Groups, onOpenCivicSector)),
            Triple("community_sector_musicians_btn", "تشکل نوازندگان و موزیسین‌های خارج از مجموعه", Pair(Icons.Default.MusicNote, onOpenMusiciansSector))
        )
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
                Text(
                    text = "تشکل‌های موسیقی کرمانشاه MOK",
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "شما می‌توانید به‌صورت هم‌زمان در بیش از یک تشکل عضو باشید و در فعالیت‌ها مشارکت کنید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.94f),
                    modifier = Modifier.testTag("community_banner_text")
                )
            }
        }

        if (onOpenSmartMembership != null) {
            item {
                SmartMembershipEntryCard(
                    savedProfile = smartMembershipProfile,
                    onOpenWizard = { onOpenSmartMembership(null, false) },
                    onOpenResults = { onOpenSmartMembership(null, true) },
                    accent = TraditionalJade,
                    testTagPrefix = "community_smart_membership"
                )
            }
        }

        if (canAccessTeamForum && onOpenTeamForum != null) {
            item(key = "organizations_private_team_forum") {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("organizations_team_forum_card"),
                    shape = RoundedCornerShape(18.dp),
                    borderStroke = BorderStroke(1.4.dp, GoldAccent),
                    onClick = onOpenTeamForum
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        LuxuryBlack.copy(alpha = 0.94f),
                                        StageBurgundy.copy(alpha = 0.88f)
                                    )
                                )
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = GoldAccent.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, GoldAccent),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.WorkspacePremium,
                                        contentDescription = "تالار اختصاصی تیم MOK",
                                        tint = GoldLight,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "تالار هم‌اندیشی و مدیریت MOK",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = GoldLight,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "فضای اختصاصی تعامل، هم‌اندیشی و هماهنگی تیم اجرایی و سفیران MOK",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmWhite.copy(alpha = 0.92f)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BetmoAccentBadge(text = "محرمانه • اعضای مجاز", accentColor = GoldAccent)
                            Button(
                                onClick = onOpenTeamForum,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldAccent,
                                    contentColor = LuxuryBlack
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("open_team_forum_btn")
                            ) {
                                Text("ورود به تالار", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        itemsIndexed(sectorBars, key = { _, row -> row.first }) { idx, (tag, title, iconAndAction) ->
            val (iconVec, action) = iconAndAction
            val barAccent = when (idx) {
                0 -> TraditionalJade
                1 -> ClassicalNavy
                2 -> DeepGold
                else -> StageBurgundy
            }
            StaggeredLuxuryReveal(index = idx) {
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .testTag(tag),
                    shape = RoundedCornerShape(16.dp),
                    borderStroke = BorderStroke(1.2.dp, barAccent.copy(alpha = 0.45f)),
                    onClick = action
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = barAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, barAccent.copy(alpha = 0.4f))
                        ) {
                            Icon(
                                imageVector = iconVec,
                                contentDescription = title,
                                tint = barAccent,
                                modifier = Modifier.padding(8.dp).size(22.dp)
                            )
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "ورود به $title",
                            tint = DeepGold
                        )
                    }
                }
            }
        }

        if (canManageOrgs && onSaveOrganization != null) {
            if (!portalSession.role.isOrgManager) {
                item(key = "community_admin_add_org_banner") {
                    GlobalAdminAddButton(
                        label = "مدیریت سریع تشکل‌های موسیقی",
                        testTagName = "community_admin_add_org_btn",
                        onClick = { editingOrgDialog = true to null }
                    )
                }
            }
            val editableOrgs = if (portalSession.role.isOrgManager && portalSession.managedOrganizationId.isNotBlank()) {
                activeOrgs.filter { it.id.equals(portalSession.managedOrganizationId, ignoreCase = true) }
            } else {
                activeOrgs
            }
            itemsIndexed(editableOrgs, key = { idx, org -> "comm_admin_org_${org.id}_$idx" }) { _, org ->
                BetmoLuxuryGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("community_admin_org_card_${org.id}"),
                    shape = RoundedCornerShape(16.dp),
                    onClick = { onOpenOrganization(org.id) }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = org.shortTitle.ifBlank { org.name },
                            style = MaterialTheme.typography.titleSmall,
                            color = DarkBrown,
                            fontWeight = FontWeight.Bold
                        )
                        if (org.description.isNotBlank()) {
                            Text(
                                text = org.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        GlobalAdminCardActionsRow(
                            onEdit = { editingOrgDialog = true to org },
                            onDelete = if (!portalSession.role.isOrgManager && onDeleteOrganization != null) {
                                { deletingOrgTarget = org }
                            } else null,
                            editTag = "community_admin_edit_org_${org.id}",
                            deleteTag = "community_admin_delete_org_${org.id}"
                        )
                    }
                }
            }
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
        item { Spacer(Modifier.height(72.dp)) }
    }

    if (editingOrgDialog.first && canManageOrgs && onSaveOrganization != null) {
        OrganizationEditDialog(
            initial = editingOrgDialog.second,
            onDismiss = { editingOrgDialog = false to null },
            onSave = { org ->
                onSaveOrganization(org)
                editingOrgDialog = false to null
            }
        )
    }

    deletingOrgTarget?.let { target ->
        if (canManageOrgs && !portalSession.role.isOrgManager && onDeleteOrganization != null) {
            GlobalAdminDeleteConfirmDialog(
                itemTitle = target.shortTitle.ifBlank { target.name },
                confirmTag = "community_admin_confirm_delete_org_btn",
                onConfirm = {
                    onDeleteOrganization(target.id)
                    deletingOrgTarget = null
                },
                onDismiss = { deletingOrgTarget = null }
            )
        }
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
                            text = if (activeSub.first == "barg_rizan") "آثار و ویدئوهای برگ\u200Cریزان" else "ویدئوهای مرتبط",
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
    onOpenProfile: () -> Unit = {},
    portalSession: PortalAuthSession = PortalAuthSession(),
    onSaveStore: ((Store) -> Unit)? = null,
    onDeleteStore: ((String) -> Unit)? = null
) {
    var activeServiceTarget by remember { mutableStateOf<String?>(null) }
    var activeServicesMode by remember(servicesOnlyMode) { mutableStateOf(servicesOnlyMode) }
    var editingStoreDialog by remember { mutableStateOf<Pair<Boolean, Store?>>(false to null) }
    var deletingStoreTarget by remember { mutableStateOf<Store?>(null) }
    val canManageStores = portalSession.isAdminSession && portalSession.hasPermission("VENUES")
    val corridors = remember(activeServicesMode) {
        if (activeServicesMode) {
            listOf("همه", "ناخن‌کاری برای نوازندگان", "سفارش اکسسوری‌های مرتبط", "نقاشی روی سازها")
        } else {
            listOf("همه", "سازفروشی‌ها", "کتاب‌فروشی", "اکسسوری‌های مرتبط با موسیقی", "سایر")
        }
    }
    var selectedCorridor by remember(activeServicesMode) { mutableStateOf("همه") }
    val filteredStores = remember(stores, selectedCorridor, activeServicesMode) {
        val isServiceOnlyEntry: (Store) -> Boolean = { st ->
            val serviceHaystack = "${st.name} ${st.services} ${st.description}"
            val hasServiceKeyword = serviceHaystack.contains("تعمیر") || serviceHaystack.contains("صدا") ||
                serviceHaystack.contains("استودیو") || serviceHaystack.contains("تنظیم") || serviceHaystack.contains("خدمات") ||
                serviceHaystack.contains("پلاتو") || serviceHaystack.contains("کوک") || serviceHaystack.contains("نقاشی") ||
                serviceHaystack.contains("ناخن") || serviceHaystack.contains("خانه‌کاری")
            val hasRetailProduct = st.products.isNotBlank() ||
                "${st.name} ${st.products}".let {
                    it.contains("فروش") || it.contains("کتاب") || it.contains("نت") || it.contains("پیانو") ||
                        it.contains("گیتار") || it.contains("تار") || it.contains("ویولن")
                }
            (st.services.isNotBlank() || hasServiceKeyword) && !hasRetailProduct
        }
        val baseStores = stores.filter { it.active }.let { active ->
            if (activeServicesMode) {
                active.filter {
                    val h = "${it.name} ${it.services} ${it.description}"
                    it.services.isNotBlank() || h.contains("تعمیر") || h.contains("صدا") ||
                        h.contains("استودیو") || h.contains("تنظیم") || h.contains("خدمات") ||
                        h.contains("پلاتو") || h.contains("کوک") || h.contains("نقاشی") ||
                        h.contains("ناخن") || h.contains("خانه‌کاری")
                }
            } else {
                active.filterNot(isServiceOnlyEntry)
            }
        }
        when (selectedCorridor) {
            "سازفروشی‌ها", "سازفروشی" -> baseStores.filter {
                val haystack = "${it.name} ${it.products} ${it.description}"
                haystack.contains("ساز") || haystack.contains("پیانو") || haystack.contains("گیتار") || haystack.contains("تار") || haystack.contains("ویولن")
            }
            "لوازم و اکسسوری موسیقی", "اکسسوری‌های مرتبط با موسیقی" -> baseStores.filter {
                val haystack = "${it.name} ${it.products} ${it.description}"
                haystack.contains("لوازم") || haystack.contains("اکسسوری") || haystack.contains("سیم") || haystack.contains("کیف") || haystack.contains("تجهیزات")
            }
            "کتاب و منابع موسیقی", "کتاب‌فروشی" -> baseStores.filter {
                val haystack = "${it.name} ${it.products} ${it.description}"
                haystack.contains("کتاب") || haystack.contains("نت") || haystack.contains("منابع") || haystack.contains("آموزش")
            }
            "نقاشی روی سازها", "نقاشی روی ساز" -> baseStores.filter {
                "${it.name} ${it.services} ${it.description}".contains("نقاشی")
            }
            "ناخن‌کاری برای نوازندگان", "خدمات خانه‌کاری نوازندگان" -> baseStores.filter {
                val h = "${it.name} ${it.services} ${it.description}"
                h.contains("ناخن") || h.contains("خانه‌کاری") || h.contains("خانه") || h.contains("نوازندگان")
            }
            "سفارش اکسسوری‌های مرتبط", "اکسسوری طرح موسیقی" -> baseStores.filter {
                "${it.name} ${it.products} ${it.services}".contains("اکسسوری")
            }
            "سایر" -> baseStores.filter {
                val haystack = "${it.name} ${it.products} ${it.description}"
                val isInstrument = haystack.contains("ساز") || haystack.contains("پیانو") || haystack.contains("گیتار") || haystack.contains("تار") || haystack.contains("ویولن")
                val isAccessory = haystack.contains("لوازم") || haystack.contains("اکسسوری") || haystack.contains("سیم") || haystack.contains("کیف") || haystack.contains("تجهیزات")
                val isBook = haystack.contains("کتاب") || haystack.contains("نت") || haystack.contains("منابع") || haystack.contains("آموزش")
                !isInstrument && !isAccessory && !isBook
            }
            else -> baseStores
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .testTag(if (activeServicesMode) "music_services_screen" else "stores_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = if (activeServicesMode) TraditionalJade else FestivalAmber,
                backgroundImageRes = if (activeServicesMode) R.drawable.img_hero_music_world else R.drawable.img_inst_santoor
            ) {
                BetmoAccentBadge(
                    text = if (activeServicesMode) "مراکز ارائه خدمات موسیقی" else "فروشگاه موسیقی MOK",
                    accentColor = if (activeServicesMode) TraditionalJade else FestivalAmber
                )
                Text(
                    text = if (activeServicesMode) "مراکز ارائه خدمات" else "فروشگاه موسیقی",
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (activeServicesMode) {
                        "ناخن‌کاری برای نوازندگان، سفارش اکسسوری‌های مرتبط و نقاشی روی سازها"
                    } else {
                        "فروشگاه‌های موسیقی (سازفروشی، کتاب‌فروشی و اکسسوری‌های مرتبط با موسیقی) و مراکز ارائه خدمات"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.92f)
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("music_store_two_main_icons"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BetmoLuxuryGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("music_store_main_stores_icon"),
                        shape = RoundedCornerShape(18.dp),
                        borderStroke = BorderStroke(
                            if (!activeServicesMode) 1.8.dp else 1.dp,
                            if (!activeServicesMode) FestivalAmber else GoldHairline
                        ),
                        onClick = {
                            activeServicesMode = false
                            selectedCorridor = "همه"
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = FestivalAmber.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.5f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Storefront,
                                        contentDescription = "فروشگاه‌های موسیقی",
                                        tint = FestivalAmber,
                                        modifier = Modifier.padding(8.dp).size(22.dp)
                                    )
                                }
                                Text(
                                    text = "فروشگاه‌های موسیقی",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            listOf(
                                "سازفروشی" to "سازفروشی‌ها",
                                "کتاب‌فروشی" to "کتاب‌فروشی",
                                "اکسسوری‌های مرتبط با موسیقی" to "اکسسوری‌های مرتبط با موسیقی"
                            ).forEach { (subLabel, corridorKey) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (!activeServicesMode && selectedCorridor == corridorKey) {
                                        FestivalAmber.copy(alpha = 0.16f)
                                    } else {
                                        WarmWhite
                                    },
                                    border = BorderStroke(1.dp, FestivalAmber.copy(alpha = 0.35f)),
                                    onClick = {
                                        activeServicesMode = false
                                        selectedCorridor = corridorKey
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("music_store_sub_$subLabel")
                                ) {
                                    Text(
                                        text = subLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DarkBrown,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    BetmoLuxuryGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("music_store_main_services_icon"),
                        shape = RoundedCornerShape(18.dp),
                        borderStroke = BorderStroke(
                            if (activeServicesMode) 1.8.dp else 1.dp,
                            if (activeServicesMode) TraditionalJade else GoldHairline
                        ),
                        onClick = {
                            activeServicesMode = true
                            selectedCorridor = "همه"
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = TraditionalJade.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.5f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.HomeRepairService,
                                        contentDescription = "مراکز ارائه خدمات",
                                        tint = TraditionalJade,
                                        modifier = Modifier.padding(8.dp).size(22.dp)
                                    )
                                }
                                Text(
                                    text = "مراکز ارائه خدمات",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            listOf(
                                "ناخن‌کاری برای نوازندگان",
                                "سفارش اکسسوری‌های مرتبط",
                                "نقاشی روی سازها"
                            ).forEach { serviceLabel ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (activeServicesMode && selectedCorridor == serviceLabel) {
                                        TraditionalJade.copy(alpha = 0.16f)
                                    } else {
                                        WarmWhite
                                    },
                                    border = BorderStroke(1.dp, TraditionalJade.copy(alpha = 0.35f)),
                                    onClick = {
                                        activeServicesMode = true
                                        selectedCorridor = serviceLabel
                                        activeServiceTarget = serviceLabel
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("music_service_sub_$serviceLabel")
                                ) {
                                    Text(
                                        text = serviceLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DarkBrown,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (activeServicesMode) {
            item {
                val featuredServices = remember {
                    listOf(
                        Triple(
                            "music_service_card_nails",
                            "ناخن‌کاری برای نوازندگان",
                            "کاشت و ترمیم تخصصی ناخن متناسب با تکنیک نوازندگی سازهای زهی و کوبه‌ای."
                        ) to Icons.Default.HomeRepairService,
                        Triple(
                            "music_service_card_accessories",
                            "سفارش اکسسوری‌های مرتبط",
                            "ثبت سفارش اختصاصی بند ساز، پیک، قاب، استند و اقلام جانبی مرتبط با موسیقی."
                        ) to Icons.Default.ShoppingBag,
                        Triple(
                            "music_service_card_paint",
                            "نقاشی روی سازها",
                            "طراحی و اجرای نقاشی هنری اختصاصی روی صفحه و بدنه سازها با رنگ‌های محافظ آکوستیک."
                        ) to Icons.Default.Brush
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("music_services_featured_cards"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "مراکز ارائه خدمات موسیقی MOK",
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
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    val servicePhotoRes = when (tag) {
                                        "music_service_card_paint" -> R.drawable.img_inst_guitar
                                        "music_service_card_nails" -> R.drawable.img_inst_tar_setar
                                        else -> R.drawable.img_workshop_studio_1796895864516
                                    }
                                    Surface(
                                        modifier = Modifier.size(60.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        color = MokMidnight,
                                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f))
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            Image(
                                                painter = painterResource(id = servicePhotoRes),
                                                contentDescription = title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(Color.Transparent, MokMidnight.copy(alpha = 0.72f))
                                                        )
                                                    )
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = MokMidnight.copy(alpha = 0.88f),
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(4.dp)
                                                    .size(22.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = iconVec,
                                                        contentDescription = null,
                                                        tint = GoldLight,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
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
                                    Text("ثبت سفارش / درخواست خدمت", color = TraditionalJade, fontWeight = FontWeight.Bold)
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

        if (canManageStores && onSaveStore != null) {
            item(key = "stores_admin_add_banner") {
                GlobalAdminAddButton(
                    label = if (activeServicesMode) "مدیریت مراکز خدمات" else "مدیریت سریع فروشگاه‌ها",
                    testTagName = "stores_admin_add_btn",
                    onClick = { editingStoreDialog = true to null }
                )
            }
        }

        if (filteredStores.isEmpty()) {
            item {
                BetmoEmptyStateCard(
                    title = if (activeServicesMode) {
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
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                Surface(
                                    modifier = Modifier.size(62.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MokMidnight,
                                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f))
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        val img = store.logoUrl.ifBlank { store.imageUrl }
                                        if (img.isNotBlank()) {
                                            AsyncImage(
                                                model = img,
                                                contentDescription = store.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Image(
                                                painter = painterResource(
                                                    id = instrumentDrawableForKey(store.name + " " + store.products)
                                                        .let { if (it == R.drawable.img_hero_music_world) R.drawable.img_inst_santoor else it }
                                                ),
                                                contentDescription = store.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(Color.Transparent, MokMidnight.copy(alpha = 0.65f))
                                                        )
                                                    )
                                            )
                                            Icon(
                                                Icons.Default.Storefront,
                                                contentDescription = null,
                                                tint = GoldLight,
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(4.dp)
                                                    .size(16.dp)
                                            )
                                        }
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
                        if (canManageStores && onSaveStore != null) {
                            GlobalAdminCardActionsRow(
                                onEdit = { editingStoreDialog = true to store },
                                onDelete = onDeleteStore?.let { { deletingStoreTarget = store } },
                                editTag = "stores_admin_edit_${store.id}",
                                deleteTag = "stores_admin_delete_${store.id}"
                            )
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

    if (editingStoreDialog.first && canManageStores && onSaveStore != null) {
        StoreEditDialog(
            initial = editingStoreDialog.second,
            onDismiss = { editingStoreDialog = false to null },
            onSave = { st ->
                onSaveStore(st)
                editingStoreDialog = false to null
            }
        )
    }

    deletingStoreTarget?.let { target ->
        if (canManageStores && onDeleteStore != null) {
            GlobalAdminDeleteConfirmDialog(
                itemTitle = target.name,
                confirmTag = "stores_admin_confirm_delete_btn",
                onConfirm = {
                    onDeleteStore(target.id)
                    deletingStoreTarget = null
                },
                onDismiss = { deletingStoreTarget = null }
            )
        }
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
