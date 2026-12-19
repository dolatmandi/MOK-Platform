package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BandAgeGroup
import com.example.data.model.BandCatalog
import com.example.data.model.BandCategoryNode
import com.example.data.model.BandPillarId
import com.example.data.model.BandPillarNode
import com.example.data.model.BandSelectionPath
import com.example.data.model.ContactSettings
import com.example.data.model.CountdownScope
import com.example.data.model.EventCountdownTimer
import com.example.data.model.GenreClub
import com.example.data.model.MediaItem
import com.example.data.model.MusicEvent
import com.example.data.model.OrganizationItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.UnifiedMembershipUserOverview
import com.example.data.model.Venue
import com.example.data.model.Workshop
import com.example.ui.components.BandAgeGroupChipRow
import com.example.ui.components.BandCategoryRowBar
import com.example.ui.components.BandHeaderBanner
import com.example.ui.components.BandPillarAccordionBar
import com.example.ui.components.BandSubCategoryRowBar
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.EventCountdownBanner
import com.example.ui.components.LocalPortalSession
import com.example.ui.components.RequestSubmissionDialog
import com.example.ui.components.UnifiedTwoIconMembershipCard
import com.example.ui.components.bandAgeGroupColor
import com.example.ui.components.bandPaletteFor
import com.example.ui.theme.BandHeaderGray
import com.example.ui.theme.BandInkDark
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

@Composable
fun BandExplorerScreen(
    selectedPath: BandSelectionPath?,
    contactSettings: ContactSettings,
    onSelectPath: (BandSelectionPath) -> Unit,
    onOpenPathDetail: (BandSelectionPath) -> Unit,
    onOpenContact: () -> Unit,
    eventTimers: List<EventCountdownTimer> = emptyList(),
    onOpenInAppUrl: (String, String) -> Unit = { _, _ -> },
    portalSession: PortalAuthSession = LocalPortalSession.current,
    unifiedMembershipOverview: UnifiedMembershipUserOverview = UnifiedMembershipUserOverview(),
    isMembershipBusy: Boolean = false,
    onRequireAuthForMembership: () -> Unit = {},
    onSubmitEnsembleMembership: (
        requestKind: String,
        firstName: String,
        lastName: String,
        phone: String,
        note: String,
        nationalId: String,
        confirmOverwrite: Boolean
    ) -> Unit = { _, _, _, _, _, _, _ -> }
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    // Single-open pillar accordion state for compact screens (starts with all 4 pillars collapsed)
    var expandedPillarKey by rememberSaveable { mutableStateOf<String?>(null) }
    // Independent wide-column open state (starts collapsed on entry)
    val wideExpandedPillars = remember {
        mutableStateMapOf(
            BandPillarId.WATER.key to false,
            BandPillarId.CRUST.key to false,
            BandPillarId.MANTLE.key to false,
            BandPillarId.CORE.key to false
        )
    }
    val expandedCategories = remember { mutableStateMapOf<String, Boolean>() }
    val expandedSubCategories = remember { mutableStateMapOf<String, Boolean>() }

    val cleanQuery = searchQuery.trim()
    val filteredPillars = remember(cleanQuery) {
        if (cleanQuery.isBlank()) {
            BandCatalog.pillars
        } else {
            BandCatalog.pillars.mapNotNull { pillar ->
                val pillarMatches = pillar.title.contains(cleanQuery, ignoreCase = true) ||
                    pillar.subtitleFa.contains(cleanQuery, ignoreCase = true)
                val matchingCats = pillar.categories.mapNotNull { cat ->
                    val catMatches = cat.title.contains(cleanQuery, ignoreCase = true)
                    val matchingSubs = cat.subCategories.filter { sub ->
                        sub.title.contains(cleanQuery, ignoreCase = true) ||
                            sub.ageGroups.any { it.titleFa.contains(cleanQuery, ignoreCase = true) }
                    }
                    val matchingDirectAges = cat.ageGroups.filter { it.titleFa.contains(cleanQuery, ignoreCase = true) }
                    when {
                        pillarMatches || catMatches -> cat
                        matchingSubs.isNotEmpty() -> cat.copy(subCategories = matchingSubs)
                        matchingDirectAges.isNotEmpty() -> cat.copy(ageGroups = matchingDirectAges)
                        else -> null
                    }
                }
                if (pillarMatches && matchingCats.isEmpty()) pillar
                else if (matchingCats.isNotEmpty()) pillar.copy(categories = matchingCats)
                else null
            }
        }
    }

    val handleSelectAge: (BandPillarNode, BandCategoryNode, String?, String?, BandAgeGroup) -> Unit =
        { pillar, cat, subId, subTitle, age ->
            val path = BandSelectionPath(
                pathId = BandCatalog.buildPathId(pillar.id, cat.id, subId, age),
                pillarId = pillar.id,
                pillarTitle = pillar.title,
                categoryId = cat.id,
                categoryTitle = cat.title,
                subCategoryId = subId,
                subCategoryTitle = subTitle,
                ageGroup = age
            )
            onSelectPath(path)
            onOpenPathDetail(path)
        }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(com.example.ui.theme.mokScreenBackgroundFallback())
        ) {
            val isWideFourColumn = maxWidth >= 840.dp

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("band_explorer_list"),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                item {
                    BandHeaderBanner(
                        selectedPath = selectedPath,
                        onOpenSelectedPath = onOpenPathDetail
                    )
                }

                item(key = "band_explorer_unified_membership") {
                    UnifiedTwoIconMembershipCard(
                        entitlementKey = "ENSEMBLE_SUBSCRIPTION",
                        sectionTitleFa = "عضویت و تمدید گروه‌نوازی (۳۰ روزه)",
                        sectionSubtitleFa = "درخواست عضویت و تمدید اشتراک ارکسترها و گروه‌نوازی‌های MOK با تأیید کارشناس.",
                        overview = unifiedMembershipOverview,
                        portalSession = portalSession,
                        isBusy = isMembershipBusy,
                        onRequireAuth = onRequireAuthForMembership,
                        onSubmitRequest = onSubmitEnsembleMembership,
                        tagPrefix = "band_explorer"
                    )
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "جستجو در ساختار گروه‌نوازی (نام سبک، زیرشاخه یا رده سنی)...",
                                color = TextSecondary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "جستجو",
                                tint = TextSecondary
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            disabledContainerColor = Color.White,
                            focusedTextColor = DarkBrown,
                            unfocusedTextColor = DarkBrown,
                            cursorColor = DeepGold,
                            focusedBorderColor = DeepGold,
                            unfocusedBorderColor = Color(0xFFD0D4DD),
                            focusedLeadingIconColor = DarkBrown,
                            unfocusedLeadingIconColor = TextSecondary,
                            focusedPlaceholderColor = TextSecondary,
                            unfocusedPlaceholderColor = TextSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("band_search_input")
                    )
                }

                if (filteredPillars.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = BandHeaderGray,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "موردی مطابق جستجوی شما در ساختار گروه‌نوازی یافت نشد.",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                OutlinedButton(onClick = { searchQuery = "" }) {
                                    Text("نمایش همه دسته‌بندی‌ها")
                                }
                            }
                        }
                    }
                } else if (isWideFourColumn) {
                    item {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("band_four_column_grid"),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                filteredPillars.forEach { pillar ->
                                    val isExpanded = cleanQuery.isNotBlank() ||
                                        (wideExpandedPillars[pillar.id.key] ?: false)
                                    Box(modifier = Modifier.weight(1f)) {
                                        BandPillarSectionContent(
                                            pillar = pillar,
                                            expanded = isExpanded,
                                            forceExpandChildren = cleanQuery.isNotBlank(),
                                            selectedPathId = selectedPath?.pathId,
                                            expandedCategories = expandedCategories,
                                            expandedSubCategories = expandedSubCategories,
                                            onTogglePillar = {
                                                wideExpandedPillars[pillar.id.key] = !isExpanded
                                            },
                                            onSelectAge = handleSelectAge
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(filteredPillars, key = { it.id.key }) { pillar ->
                        val isExpanded = cleanQuery.isNotBlank() || expandedPillarKey == pillar.id.key
                        BandPillarSectionContent(
                            pillar = pillar,
                            expanded = isExpanded,
                            forceExpandChildren = cleanQuery.isNotBlank(),
                            selectedPathId = selectedPath?.pathId,
                            expandedCategories = expandedCategories,
                            expandedSubCategories = expandedSubCategories,
                            onTogglePillar = {
                                expandedPillarKey =
                                    if (expandedPillarKey == pillar.id.key) null else pillar.id.key
                            },
                            onSelectAge = handleSelectAge
                        )
                    }
                }

                item {
                    BetmoContactFooter(
                        contactSettings = contactSettings,
                        onOpenContactPage = onOpenContact
                    )
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }
}

@Composable
private fun BandPillarSectionContent(
    pillar: BandPillarNode,
    expanded: Boolean,
    forceExpandChildren: Boolean,
    selectedPathId: String?,
    expandedCategories: MutableMap<String, Boolean>,
    expandedSubCategories: MutableMap<String, Boolean>,
    onTogglePillar: () -> Unit,
    onSelectAge: (BandPillarNode, BandCategoryNode, String?, String?, BandAgeGroup) -> Unit
) {
    BandPillarAccordionBar(
        pillarId = pillar.id,
        title = pillar.title,
        subtitleFa = pillar.subtitleFa,
        expanded = expanded,
        onToggle = onTogglePillar
    ) {
        pillar.categories.forEach { category ->
            val catStateKey = "${pillar.id.key}:${category.id}"
            val catExpanded = forceExpandChildren || (expandedCategories[catStateKey] ?: false)
            val badgeText = if (category.subCategories.isNotEmpty()) {
                "${category.subCategories.size} زیرمجموعه"
            } else {
                "${category.ageGroups.size} گروه سنی"
            }
            BandCategoryRowBar(
                pillarId = pillar.id,
                categoryId = category.id,
                title = category.title,
                badgeText = badgeText,
                expanded = catExpanded,
                onToggle = { expandedCategories[catStateKey] = !catExpanded }
            ) {
                if (category.subCategories.isEmpty()) {
                    BandAgeGroupChipRow(
                        pillarId = pillar.id,
                        categoryId = category.id,
                        subCategoryId = null,
                        ageGroups = category.ageGroups,
                        selectedPathId = selectedPathId,
                        onSelectAgeGroup = { age ->
                            onSelectAge(pillar, category, null, null, age)
                        }
                    )
                } else {
                    category.subCategories.forEach { sub ->
                        val subStateKey = "${pillar.id.key}:${category.id}:${sub.id}"
                        val subExpanded = forceExpandChildren || (expandedSubCategories[subStateKey] ?: false)
                        BandSubCategoryRowBar(
                            pillarId = pillar.id,
                            categoryId = category.id,
                            subCategoryId = sub.id,
                            title = sub.title,
                            expanded = subExpanded,
                            onToggle = { expandedSubCategories[subStateKey] = !subExpanded }
                        ) {
                            BandAgeGroupChipRow(
                                pillarId = pillar.id,
                                categoryId = category.id,
                                subCategoryId = sub.id,
                                ageGroups = sub.ageGroups,
                                selectedPathId = selectedPathId,
                                onSelectAgeGroup = { age ->
                                    onSelectAge(pillar, category, sub.id, sub.title, age)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BandPathDetailScreen(
    path: BandSelectionPath,
    contactSettings: ContactSettings,
    organizations: List<OrganizationItem>,
    clubs: List<GenreClub>,
    events: List<MusicEvent>,
    workshops: List<Workshop>,
    mediaItems: List<MediaItem>,
    session: PortalAuthSession,
    onSubmitRequest: (name: String, phone: String, type: String, target: String, desc: String) -> Unit,
    onOpenOrganization: (String) -> Unit,
    onOpenPrograms: () -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenContact: () -> Unit,
    unifiedMembershipOverview: UnifiedMembershipUserOverview = UnifiedMembershipUserOverview(),
    isMembershipBusy: Boolean = false,
    onRequireAuthForMembership: () -> Unit = {},
    onSubmitEnsembleMembership: (
        requestKind: String,
        firstName: String,
        lastName: String,
        phone: String,
        note: String,
        nationalId: String,
        confirmOverwrite: Boolean
    ) -> Unit = { _, _, _, _, _, _, _ -> }
) {
    val palette = bandPaletteFor(path.pillarId)
    val ageColor = bandAgeGroupColor(path.ageGroup)
    var showRequestDialog by remember { mutableStateOf(false) }

    val hint = path.matchingGenreHint
    val matchingClubs = remember(clubs, hint) {
        clubs.filter { it.active && (it.genreName.contains(hint, true) || it.name.contains(hint, true)) }
    }
    val matchingEvents = remember(events, hint) {
        events.filter { it.title.contains(hint, true) || it.description.contains(hint, true) }
    }
    val matchingWorkshops = remember(workshops, hint) {
        workshops.filter { it.active && (it.title.contains(hint, true) || it.description.contains(hint, true)) }
    }
    val matchingMedia = remember(mediaItems, hint) {
        mediaItems.filter { it.approved && it.active && (it.genreTag.contains(hint, true) || it.title.contains(hint, true)) }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(com.example.ui.theme.mokScreenBackgroundFallback()),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .testTag("band_path_detail_screen"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.primary,
                    contentColor = palette.onPrimary,
                    border = BorderStroke(1.4.dp, palette.borderColor),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_rehearsal_ensemble_1796895866399),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                                .alpha(0.24f)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            palette.primary.copy(alpha = 0.80f),
                                            palette.primary.copy(alpha = 0.94f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = palette.onPrimary)
                                Text(
                                    text = "مسیر تخصصی گروه‌نوازی • ${path.pillarTitle}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.onPrimary.copy(alpha = 0.9f),
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            Text(
                                text = path.rtlBreadcrumb,
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.onPrimary,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.testTag("band_detail_breadcrumb")
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ageColor,
                                border = BorderStroke(1.dp, BandInkDark.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = "رده سنی انتخابی: ${path.ageGroup.titleFa}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BandInkDark,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                UnifiedTwoIconMembershipCard(
                    entitlementKey = "ENSEMBLE_SUBSCRIPTION",
                    sectionTitleFa = "عضویت و تمدید گروه‌نوازی (۳۰ روزه)",
                    sectionSubtitleFa = "مسیر: ${path.rtlBreadcrumb}",
                    overview = unifiedMembershipOverview,
                    portalSession = session,
                    isBusy = isMembershipBusy,
                    onRequireAuth = onRequireAuthForMembership,
                    onSubmitRequest = onSubmitEnsembleMembership,
                    tagPrefix = "band_detail"
                )

                BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "معرفی این مسیر در ساختار MOK",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        Text(
                            text = "این مسیر زیرشاخه‌ای از لایه ${path.pillarTitle} در شاخه «${path.categoryTitle}»${if (!path.subCategoryTitle.isNullOrBlank()) " — بخش «${path.subCategoryTitle}»" else ""} برای گروه سنی «${path.ageGroup.titleFa}» است. می‌توانید درخواست حضور، تمرین یا اجرا در این مسیر را مستقیماً ثبت کنید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        Button(
                            onClick = { showRequestDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("band_submit_path_request_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("ثبت درخواست معرفی مسیر در گروه‌نوازی", fontWeight = FontWeight.Normal)
                        }
                    }
                }

                BetmoLuxuryGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "برنامه‌ها، کلوب‌ها و آثار هم‌راستا",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal
                        )
                        if (matchingClubs.isEmpty() && matchingEvents.isEmpty() && matchingWorkshops.isEmpty() && matchingMedia.isEmpty()) {
                            Text(
                                text = "در حال حاضر برنامه یا کلوب اختصاصی با کلیدواژه «$hint» در این بخش ثبت نشده است؛ می‌توانید از بخش برنامه‌ها همه رویدادها را ببینید یا درخواست خود را برای این مسیر ثبت کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        matchingClubs.forEach { club ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.level3Bg,
                                border = BorderStroke(1.dp, palette.borderColor.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Groups, contentDescription = null, tint = palette.inkColor)
                                    Column(Modifier.weight(1f)) {
                                        Text(club.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                        Text(club.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2)
                                    }
                                }
                            }
                        }
                        matchingEvents.take(3).forEach { ev ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.level3Bg,
                                border = BorderStroke(1.dp, palette.borderColor.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = palette.inkColor)
                                    Column(Modifier.weight(1f)) {
                                        Text(ev.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                                        Text("${ev.dateText} • ${ev.location}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                            }
                        }
                        matchingWorkshops.take(3).forEach { ws ->
                            Text(
                                text = "• کارگاه: ${ws.title} (${ws.instructor})",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                        matchingMedia.take(2).forEach { item ->
                            OutlinedButton(
                                onClick = { onOpenVideo(item.id) },
                                border = BorderStroke(1.dp, palette.borderColor),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Default.PlayCircle, contentDescription = null, tint = palette.inkColor)
                                Spacer(Modifier.width(8.dp))
                                Text("مشاهده اثر: ${item.title}", color = TextPrimary)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onOpenPrograms,
                                border = BorderStroke(1.dp, DeepGold),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("همه برنامه‌ها", color = TextPrimary)
                            }
                            organizations.firstOrNull { it.active }?.let { firstOrg ->
                                OutlinedButton(
                                    onClick = { onOpenOrganization(firstOrg.id) },
                                    border = BorderStroke(1.dp, palette.borderColor),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(firstOrg.shortTitle.ifBlank { firstOrg.name }, color = TextPrimary, maxLines = 1)
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = DeepGold)
                                }
                            }
                        }
                    }
                }

                BetmoContactFooter(
                    contactSettings = contactSettings,
                    onOpenContactPage = onOpenContact
                )
                Spacer(Modifier.height(72.dp))
            }
        }
    }

    if (showRequestDialog) {
        RequestSubmissionDialog(
            title = "ثبت درخواست مسیر گروه‌نوازی",
            targetTitle = path.rtlBreadcrumb,
            requestType = "BAND_PATH",
            defaultName = session.displayName.takeIf { session.authenticated }.orEmpty(),
            onDismiss = { showRequestDialog = false },
            onSubmit = { name, phone, type, target, desc ->
                onSubmitRequest(name, phone, type, target, desc)
            }
        )
    }
}
