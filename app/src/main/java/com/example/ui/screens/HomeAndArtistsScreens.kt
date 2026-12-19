package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Artist
import com.example.data.model.CategoryNode
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.ExternalLink
import com.example.data.model.MediaItem
import com.example.data.model.PortalAuthSession
import com.example.data.model.SeedData
import com.example.data.model.UnifiedMembershipUserOverview
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoEmptyStateCard
import com.example.ui.components.BetmoLinkActionCard
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.CompactTwoIconMembershipRow
import com.example.ui.components.GlobalAdminAddButton
import com.example.ui.components.GlobalAdminCardActionsRow
import com.example.ui.components.GlobalAdminDeleteConfirmDialog
import com.example.ui.components.LocalPortalSession
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.MusicalRhythmDivider
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.components.instrumentDrawableForKey
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.ContemporaryTeal
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.UrlUtils

@Composable
fun QuickAccessHubScreen(
    contactSettings: ContactSettings,
    onOpenClubs: () -> Unit,
    onOpenBand: () -> Unit,
    onOpenMainSection: (String) -> Unit,
    onOpenPaykarha: () -> Unit,
    onOpenMusicEducation: () -> Unit = {},
    onOpenClinicMusic: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenSuggestions: () -> Unit = {},
    onOpenAboutBtmo: () -> Unit = {},
    onOpenPerformancesTab: (String) -> Unit = { _ -> },
    onOpenActiveEnsembles: () -> Unit = {},
    portalSession: PortalAuthSession = LocalPortalSession.current,
    unifiedMembershipOverview: UnifiedMembershipUserOverview = UnifiedMembershipUserOverview(),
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
    val row1Items = listOf(
        HomeGridIconSpec("home_grid_band", "گروه‌نوازی", Icons.Default.LibraryMusic, DarkBrown, onClick = onOpenBand),
        HomeGridIconSpec("home_grid_stores", "نمایشگاه موسیقی", Icons.Default.Storefront, DeepGold) { onOpenMainSection("stores") },
        HomeGridIconSpec("home_grid_community", "تشکل‌ها", Icons.Default.Groups, TraditionalJade) { onOpenMainSection("community") },
        HomeGridIconSpec("home_grid_paykarha", "پای‌کارها", Icons.Default.VerifiedUser, StageBurgundy, onClick = onOpenPaykarha)
    )
    val row2Items = listOf(
        HomeGridIconSpec("home_grid_programs", "برنامه‌ها", Icons.Default.Event, FestivalAmber) { onOpenMainSection("programs") },
        HomeGridIconSpec("home_grid_clinic_music", "CLINIC MUSIC", Icons.Default.Healing, ContemporaryTeal, onClick = onOpenClinicMusic),
        HomeGridIconSpec("home_grid_arc_music", "ARC MUSIC", Icons.Default.GraphicEq, DeepGold) { onOpenMainSection("arc-music") },
        HomeGridIconSpec("home_grid_suggestions", "انتقادات، پیشنهادات و پشتیبانی", Icons.Default.SupportAgent, ClassicalNavy, onClick = onOpenSuggestions)
    )
    val extraTileItems = listOf(
        HomeGridIconSpec("home_grid_about_btmo", "BTMO", Icons.Default.Hub, MokDeepNavy, "آشنایی با بتمو", onOpenAboutBtmo),
        HomeGridIconSpec("home_grid_club_space", "کلوب", Icons.Default.Groups, ClassicalNavy, "ارتباط هنرمندان") { onOpenPerformancesTab("CLUB") },
        HomeGridIconSpec("home_grid_saraye_space", "سرای نوازنده‌ها", Icons.Default.MusicNote, TraditionalJade, "خانه‌های تخصصی سازها") { onOpenPerformancesTab("HOUSE") },
        HomeGridIconSpec("home_grid_hall_space", "تالار", Icons.Default.Stadium, DeepGold, "مکان‌های اجرای موسیقی") { onOpenPerformancesTab("HALL") }
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(WarmWhite, CreamBg, WarmWhite)))
            .testTag("quick_access_screen"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_clubs_featured_btn"),
                shape = RoundedCornerShape(20.dp),
                containerColor = LuxuryBlack,
                borderStroke = BorderStroke(1.5.dp, MetallicGoldBrush),
                enableShimmer = true,
                onClick = onOpenClubs
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = GoldAccent,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.VideoLibrary,
                                contentDescription = "باشگاه‌ها",
                                tint = LuxuryBlack,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "باشگاه‌ها",
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldLight,
                            fontWeight = FontWeight.Normal
                        )
                        Text(
                            text = "به تولیدات موسیقی کرمانشاه گوش بسپارید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmWhite.copy(alpha = 0.92f)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "ورود به باشگاه‌ها",
                        tint = GoldLight
                    )
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_active_ensembles_featured_btn"),
                shape = RoundedCornerShape(20.dp),
                containerColor = LuxuryBlack,
                borderStroke = BorderStroke(1.5.dp, MetallicGoldBrush),
                enableShimmer = true,
                onClick = onOpenActiveEnsembles
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = GoldAccent,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.LibraryMusic,
                                contentDescription = "گروه‌نوازی‌های فعال",
                                tint = LuxuryBlack,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "گروه‌نوازی‌های فعال",
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldLight,
                            fontWeight = FontWeight.Normal
                        )
                        Text(
                            text = "دسترسی سریع به گروه‌نوازی‌ها و ارکسترهای فعال MOK",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmWhite.copy(alpha = 0.92f)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "ورود به گروه‌نوازی‌های فعال",
                        tint = GoldLight
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            CompactTwoIconMembershipRow(
                entitlementKey = "ENSEMBLE_SUBSCRIPTION",
                sectionTitleFa = "گروه‌نوازی‌ها و ارکسترهای فعال MOK",
                overview = unifiedMembershipOverview,
                portalSession = portalSession,
                onRequireAuth = onRequireAuthForMembership,
                onSubmitRequest = onSubmitEnsembleMembership,
                tagPrefix = "quick_hub_ensemble"
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_main_grid_section"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MusicalRhythmDivider(accentColor = DeepGold)
                Text(
                    text = com.example.ui.cms.mokCmsText("home.section.quick_access_title", "دسترسی سریع بخش‌های MOK"),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                StaggeredLuxuryReveal(index = 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_grid_row_1"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row1Items.forEach { spec ->
                            HomeMenuIconTile(
                                spec = spec,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                StaggeredLuxuryReveal(index = 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_grid_row_2"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row2Items.forEach { spec ->
                            HomeMenuIconTile(
                                spec = spec,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                StaggeredLuxuryReveal(index = 2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_grid_extra_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        extraTileItems.forEach { spec ->
                            HomeMenuIconTile(
                                spec = spec,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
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

private data class HomeGridIconSpec(
    val tag: String,
    val title: String,
    val icon: ImageVector,
    val accentColor: Color,
    val subtitle: String = "",
    val onClick: () -> Unit
)

@Composable
private fun HomeMenuIconTile(
    spec: HomeGridIconSpec,
    modifier: Modifier = Modifier
) {
    BetmoLuxuryGlassCard(
        modifier = modifier
            .height(104.dp)
            .testTag(spec.tag),
        shape = RoundedCornerShape(16.dp),
        containerColor = WarmWhite.copy(alpha = 0.96f),
        borderStroke = BorderStroke(1.dp, spec.accentColor.copy(alpha = 0.30f)),
        shadowElevation = 4.dp,
        onClick = spec.onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(spec.accentColor, spec.accentColor.copy(alpha = 0.78f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = if (spec.subtitle.isNotBlank()) {
                        "${spec.title} - ${spec.subtitle}"
                    } else {
                        spec.title
                    },
                    tint = GoldLight,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = spec.title,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun InstrumentCategoryScreen(
    category: CategoryNode,
    artists: List<Artist>,
    pages: List<CmsPage>,
    mediaItems: List<MediaItem>,
    links: List<ExternalLink>,
    contactSettings: ContactSettings,
    isEditor: Boolean,
    onOpenArtist: (String) -> Unit,
    onOpenMedia: (String) -> Unit,
    onOpenLink: (ExternalLink) -> Unit,
    onOpenContact: () -> Unit,
    onOpenAdmin: () -> Unit,
    portalSession: PortalAuthSession = PortalAuthSession(),
    instrumentCategories: List<CategoryNode> = emptyList(),
    onSaveArtist: ((Artist) -> Unit)? = null,
    onDeleteArtist: ((String) -> Unit)? = null
) {
    val categoryArtists = artists.filter { it.categoryId == category.id }
    val categoryPages = pages.filter { it.categoryId == category.id }
    val categoryMedia = mediaItems.filter { it.categoryId == category.id }
    val categoryLinks = links.filter { it.categoryId == category.id }
    val localPhoto = instrumentDrawableForKey(category.id)
    var editingArtistDialog by remember { mutableStateOf<Pair<Boolean, Artist?>>(false to null) }
    var deletingArtistTarget by remember { mutableStateOf<Artist?>(null) }
    val canManageArtists = portalSession.isAdminSession && portalSession.hasPermission("ARTISTS")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback()),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoSectionHeroCard(
                accentColor = TraditionalJade,
                backgroundImageRes = localPhoto
            ) {
                if (category.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = category.imageUrl,
                        contentDescription = category.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(165.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Image(
                        painter = painterResource(id = localPhoto),
                        contentDescription = category.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(165.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
                BetmoAccentBadge(text = "شاخه تخصصی ساز", accentColor = TraditionalJade)
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldLight,
                    fontWeight = FontWeight.Normal
                )
                Text(
                    text = category.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmWhite.copy(alpha = 0.9f)
                )
            }
        }

        if (categoryPages.isNotEmpty()) {
            items(categoryPages) { page ->
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(page.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                        Text(page.content, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        item {
            MusicalRhythmDivider(accentColor = DeepGold)
            Text(
                text = "هنرمندان این بخش",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Normal
            )
            if (canManageArtists && onSaveArtist != null) {
                Spacer(Modifier.height(8.dp))
                GlobalAdminAddButton(
                    label = "افزودن هنرمند جدید در ${category.title}",
                    onClick = {
                        editingArtistDialog = true to Artist(
                            categoryId = category.id,
                            instrument = category.title
                        )
                    },
                    testTagName = "instrument_admin_add_artist_btn"
                )
            }
        }

        if (categoryArtists.isEmpty()) {
            item {
                BetmoEmptyStateCard(
                    title = "هنوز هنرمندی در دسته ${category.title} ثبت نشده است",
                    subtitle = "پروفایل نوازندگان و خوانندگان این شاخه از طریق پنل مدیریت MOK به‌روزرسانی می‌شود.",
                    isEditor = isEditor,
                    onOpenAdmin = onOpenAdmin,
                    onContactSupport = onOpenContact
                )
            }
        } else {
            items(categoryArtists) { artist ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BetmoLuxuryGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("artist_card_${artist.id}"),
                        shape = RoundedCornerShape(18.dp),
                        onClick = { onOpenArtist(artist.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(GoldLight.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (artist.imageUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = artist.imageUrl,
                                        contentDescription = artist.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = DarkBrown)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(artist.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                                Text(artist.instrument, style = MaterialTheme.typography.labelMedium, color = DeepGold)
                                if (artist.biography.isNotBlank()) {
                                    Text(
                                        text = artist.biography,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (canManageArtists && onSaveArtist != null) {
                        GlobalAdminCardActionsRow(
                            onEdit = { editingArtistDialog = true to artist },
                            onDelete = if (onDeleteArtist != null) { { deletingArtistTarget = artist } } else null,
                            editTag = "instrument_admin_edit_artist_${artist.id}",
                            deleteTag = "instrument_admin_delete_artist_${artist.id}"
                        )
                    }
                }
            }
        }

        if (categoryMedia.isNotEmpty()) {
            item {
                Text("ویدئوها و نمونه‌اجراهای مرتبط", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
            }
            items(categoryMedia) { media ->
                BetmoLuxuryGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    onClick = { onOpenMedia(media.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.PlayCircle, contentDescription = null, tint = DeepGold, modifier = Modifier.size(34.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(media.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                            if (media.description.isNotBlank()) {
                                Text(media.description, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        if (categoryLinks.isNotEmpty()) {
            item {
                Text("لینک‌های ارتباطی و تکمیلی", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
            }
            items(categoryLinks) { link ->
                BetmoLinkActionCard(link = link, onOpenLink = onOpenLink)
            }
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }

    if (canManageArtists && editingArtistDialog.first && onSaveArtist != null) {
        val resolvedCategories = remember(instrumentCategories, category) {
            (instrumentCategories + category)
                .distinctBy { it.id }
                .ifEmpty { SeedData.homeInstrumentCategories }
        }
        ArtistEditDialog(
            initial = editingArtistDialog.second,
            instrumentCategories = resolvedCategories,
            onDismiss = { editingArtistDialog = false to null },
            onSave = { updated ->
                onSaveArtist(updated)
                editingArtistDialog = false to null
            }
        )
    }

    if (canManageArtists && deletingArtistTarget != null && onDeleteArtist != null) {
        GlobalAdminDeleteConfirmDialog(
            itemTitle = deletingArtistTarget?.name.orEmpty(),
            onDismiss = { deletingArtistTarget = null },
            onConfirm = {
                deletingArtistTarget?.let { onDeleteArtist(it.id) }
                deletingArtistTarget = null
            }
        )
    }
}

@Composable
fun ArtistDetailScreen(
    artist: Artist?,
    contactSettings: ContactSettings,
    onOpenInAppUrl: (String, String) -> Unit,
    onOpenContact: () -> Unit
) {
    val context = LocalContext.current
    if (artist == null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("اطلاعات هنرمند یافت نشد.", style = MaterialTheme.typography.titleMedium)
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.mokScreenBackgroundFallback()),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(22.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .clip(CircleShape)
                            .background(GoldLight.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (artist.imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = artist.imageUrl,
                                contentDescription = artist.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Default.Person, contentDescription = null, tint = DarkBrown, modifier = Modifier.size(54.dp))
                        }
                    }
                    Text(artist.name, style = MaterialTheme.typography.headlineSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = GoldLight.copy(alpha = 0.30f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = artist.instrument,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (artist.biography.isNotBlank()) {
            item {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("بیوگرافی", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                        Text(artist.biography, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        if (artist.resume.isNotBlank()) {
            item {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("سوابق هنری و نمونه‌اجراها", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Normal)
                        Text(artist.resume, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        if (artist.aparatLink.isNotBlank()) {
            item {
                LuxuryGoldButton(
                    onClick = { onOpenInAppUrl(artist.name, UrlUtils.toAparatEmbedUrl(artist.aparatLink)) },
                    darkStyle = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = GoldLight)
                    Spacer(Modifier.width(8.dp))
                    Text("مشاهده نمونه اجرای آپارات")
                }
            }
        }

        if (artist.socialLinks.isNotBlank()) {
            item {
                OutlinedButton(
                    onClick = { UrlUtils.openExternalBrowser(context, artist.socialLinks) },
                    border = BorderStroke(1.2.dp, DeepGold),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DarkBrown),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("شبکه‌های اجتماعی هنرمند", fontWeight = FontWeight.Normal)
                }
            }
        }

        if (artist.contactInfo.isNotBlank()) {
            item {
                BetmoLuxuryGlassCard(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("اطلاعات تماس مجاز", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Normal)
                        Text(artist.contactInfo, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }
}
