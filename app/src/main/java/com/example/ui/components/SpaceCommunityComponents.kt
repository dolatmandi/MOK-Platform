package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.Artist
import com.example.data.model.ChatMessage
import com.example.data.model.GenreClub
import com.example.data.model.InstrumentHouse
import com.example.data.model.MediaItem
import com.example.data.model.MokSpaceMappings
import com.example.data.model.SpacePieceProposal
import com.example.data.model.SpaceSubscriptionMember
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.FestivalAmber
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary
import com.example.util.JalaliCalendar
import androidx.compose.foundation.verticalScroll

data class UnifiedSpaceArtistProfile(
    val id: String,
    val sourceArtistId: String = "",
    val name: String,
    val primaryInstrument: String,
    val artisticRole: String,
    val bio: String,
    val photoUrl: String = "",
    val fallbackKey: String = "",
    val houseId: String = "",
    val houseTitle: String = "",
    val clubIds: List<String> = emptyList(),
    val clubTitles: List<String> = emptyList(),
    val resumeSummary: String = "",
    val externalVideoUrl: String = "",
    val recordedPerformances: List<MediaItem> = emptyList()
)

fun buildUnifiedSpaceProfiles(
    artists: List<Artist>,
    activeMembers: List<SpaceSubscriptionMember>,
    houses: List<InstrumentHouse>,
    clubs: List<GenreClub>,
    mediaItems: List<MediaItem>,
    filterHouseId: String? = null,
    filterClubId: String? = null
): List<UnifiedSpaceArtistProfile> {
    val result = mutableListOf<UnifiedSpaceArtistProfile>()
    val seenNames = mutableSetOf<String>()

    fun findHouseForArtist(a: Artist): InstrumentHouse? {
        val catHouseId = MokSpaceMappings.resolveHouseId(a.categoryId)
        val instHouseId = MokSpaceMappings.resolveHouseId(a.instrument)
        return houses.firstOrNull { MokSpaceMappings.matchesSameHouse(it.id, catHouseId) }
            ?: houses.firstOrNull { MokSpaceMappings.matchesSameHouse(it.id, instHouseId) }
            ?: houses.firstOrNull { a.instrument.isNotBlank() && it.instrumentName.contains(a.instrument, ignoreCase = true) }
    }

    fun findClubsForUser(userId: String, artistCatId: String): List<GenreClub> {
        val memberClubIds = activeMembers
            .filter { it.targetType.equals("CLUB", true) && (userId.isNotBlank() && it.userId == userId) }
            .map { MokSpaceMappings.resolveGenreClubId(it.targetId) }
            .toSet()
        return clubs.filter { c ->
            MokSpaceMappings.resolveGenreClubId(c.id) in memberClubIds ||
                MokSpaceMappings.matchesSameClub(c.id, artistCatId)
        }
    }

    artists.filter { it.active }.forEach { artist ->
        val matchedHouse = findHouseForArtist(artist)
        val matchedClubs = findClubsForUser("", artist.categoryId)
        val matchesFilter = when {
            !filterHouseId.isNullOrBlank() ->
                (matchedHouse != null && MokSpaceMappings.matchesSameHouse(matchedHouse.id, filterHouseId)) ||
                    MokSpaceMappings.matchesSameHouse(artist.categoryId, filterHouseId)
            !filterClubId.isNullOrBlank() ->
                matchedClubs.any { MokSpaceMappings.matchesSameClub(it.id, filterClubId) } ||
                    MokSpaceMappings.matchesSameClub(artist.categoryId, filterClubId)
            else -> true
        }
        if (matchesFilter) {
            seenNames += artist.name.trim()
            val perfMedia = mediaItems.filter { m ->
                m.approved && m.active && (
                    m.description.contains(artist.name, ignoreCase = true) ||
                        m.title.contains(artist.name, ignoreCase = true)
                    )
            }
            result += UnifiedSpaceArtistProfile(
                id = artist.id,
                sourceArtistId = artist.id,
                name = artist.name,
                primaryInstrument = artist.instrument.ifBlank { matchedHouse?.instrumentName ?: "موسیقی" },
                artisticRole = "هنرمند رسمی MOK",
                bio = artist.biography.ifBlank { "عضو فعال جامعه هنری MOK در شاخه ${artist.instrument.ifBlank { "موسیقی" }}." },
                photoUrl = artist.imageUrl,
                fallbackKey = artist.instrument.ifBlank { matchedHouse?.id.orEmpty() },
                houseId = matchedHouse?.id.orEmpty(),
                houseTitle = matchedHouse?.name.orEmpty(),
                clubIds = matchedClubs.map { it.id },
                clubTitles = matchedClubs.map { it.name },
                resumeSummary = artist.resume,
                externalVideoUrl = artist.aparatLink,
                recordedPerformances = perfMedia
            )
        }
    }

    activeMembers.filter { m ->
        when {
            !filterHouseId.isNullOrBlank() -> m.targetType.equals("HOUSE", true) && MokSpaceMappings.matchesSameHouse(m.targetId, filterHouseId)
            !filterClubId.isNullOrBlank() -> m.targetType.equals("CLUB", true) && MokSpaceMappings.matchesSameClub(m.targetId, filterClubId)
            else -> false
        }
    }.forEach { member ->
        val cleanName = member.userName.ifBlank { "عضو تاییدشده" }
        if (seenNames.add(cleanName)) {
            val userAllActive = activeMembers.filter { it.userId == member.userId && it.userId.isNotBlank() }
            val userHouseId = userAllActive.firstOrNull { it.targetType.equals("HOUSE", true) }?.targetId
                ?: if (member.targetType.equals("HOUSE", true)) member.targetId else ""
            val userHouse = houses.firstOrNull { MokSpaceMappings.matchesSameHouse(it.id, userHouseId) }
            val userClubs = userAllActive.filter { it.targetType.equals("CLUB", true) }
                .mapNotNull { cm -> clubs.firstOrNull { MokSpaceMappings.matchesSameClub(it.id, cm.targetId) } }
            val perfMedia = mediaItems.filter { m ->
                m.approved && m.active && m.description.contains(cleanName, ignoreCase = true)
            }
            result += UnifiedSpaceArtistProfile(
                id = "mem_${member.id}",
                sourceArtistId = "",
                name = cleanName,
                primaryInstrument = userHouse?.instrumentName ?: if (member.targetType == "HOUSE") member.targetTitle else "عضو کلوب",
                artisticRole = if (member.targetType == "HOUSE") "عضو فعال خانه ساز" else "عضو فعال کلوب",
                bio = member.notes.ifBlank { "عضو تأییدشده در ${member.targetTitle}" },
                fallbackKey = userHouse?.id ?: member.targetId,
                houseId = userHouse?.id ?: userHouseId,
                houseTitle = userHouse?.name ?: "",
                clubIds = userClubs.map { it.id },
                clubTitles = userClubs.map { it.name },
                resumeSummary = "",
                recordedPerformances = perfMedia
            )
        }
    }

    return result
}

@Composable
fun ArtistDirectoryAndProfileSection(
    title: String,
    profiles: List<UnifiedSpaceArtistProfile>,
    emptyMessage: String,
    accentColor: Color,
    testTagPrefix: String,
    onOpenFullArtistPage: (String) -> Unit = {},
    onOpenLinkedHouse: (String) -> Unit = {},
    onOpenLinkedClub: (String) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedInstrumentFilter by remember { mutableStateOf("همه") }
    var selectedProfile by remember { mutableStateOf<UnifiedSpaceArtistProfile?>(null) }

    val availableFilters = remember(profiles) {
        listOf("همه") + profiles.map { it.primaryInstrument.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(8)
    }

    val filtered = remember(profiles, searchQuery, selectedInstrumentFilter) {
        profiles.filter { profile ->
            val matchesFilter = selectedInstrumentFilter == "همه" ||
                profile.primaryInstrument.contains(selectedInstrumentFilter, ignoreCase = true) ||
                profile.artisticRole.contains(selectedInstrumentFilter, ignoreCase = true)
            val q = searchQuery.trim()
            val matchesQuery = q.isBlank() ||
                profile.name.contains(q, ignoreCase = true) ||
                profile.primaryInstrument.contains(q, ignoreCase = true) ||
                profile.artisticRole.contains(q, ignoreCase = true) ||
                profile.bio.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    BetmoLuxuryGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_artists_section"),
        borderStroke = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                BetmoAccentBadge(
                    text = JalaliCalendar.toPersianDigits("${profiles.size} عضو"),
                    accentColor = accentColor
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { MokText("جستجو بر اساس نام، ساز یا نقش هنری") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = accentColor) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_artist_search_input")
            )

            if (availableFilters.size > 2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableFilters.forEach { chip ->
                        FilterChip(
                            selected = selectedInstrumentFilter == chip,
                            onClick = { selectedInstrumentFilter = chip },
                            label = { MokText(chip, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ParchmentCream.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_artists_empty")
                ) {
                    MokText(
                        text = if (profiles.isEmpty()) emptyMessage else "هنرمندی با این مشخصات یافت نشد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.85f),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                filtered.forEach { profile ->
                    Surface(
                        onClick = { selectedProfile = profile },
                        shape = RoundedCornerShape(14.dp),
                        color = WarmWhite,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .testTag("${testTagPrefix}_artist_card_${profile.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (profile.photoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = profile.photoUrl,
                                    contentDescription = profile.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = instrumentDrawableForKey(profile.fallbackKey)),
                                    contentDescription = profile.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                MokText(
                                    text = profile.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                MokText(
                                    text = "${profile.primaryInstrument} • ${profile.artisticRole}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accentColor,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                MokText(
                                    text = profile.bio,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown.copy(alpha = 0.78f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BetmoAccentBadge(text = "پروفایل", accentColor = DeepGold)
                        }
                    }
                }
            }
        }
    }

    selectedProfile?.let { profile ->
        BackHandler { selectedProfile = null }
        UnifiedArtistProfileDialog(
            profile = profile,
            accentColor = accentColor,
            onDismiss = { selectedProfile = null },
            onOpenFullArtistPage = {
                selectedProfile = null
                if (profile.sourceArtistId.isNotBlank()) onOpenFullArtistPage(profile.sourceArtistId)
            },
            onOpenLinkedHouse = { hid ->
                selectedProfile = null
                onOpenLinkedHouse(hid)
            },
            onOpenLinkedClub = { cid ->
                selectedProfile = null
                onOpenLinkedClub(cid)
            }
        )
    }
}

@Composable
fun UnifiedArtistProfileDialog(
    profile: UnifiedSpaceArtistProfile,
    accentColor: Color,
    onDismiss: () -> Unit,
    onOpenFullArtistPage: () -> Unit = {},
    onOpenLinkedHouse: (String) -> Unit = {},
    onOpenLinkedClub: (String) -> Unit = {}
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamBg,
        modifier = Modifier.testTag("unified_artist_profile_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (profile.photoUrl.isNotBlank()) {
                    AsyncImage(
                        model = profile.photoUrl,
                        contentDescription = profile.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Image(
                        painter = painterResource(id = instrumentDrawableForKey(profile.fallbackKey)),
                        contentDescription = profile.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                    )
                }
                Column {
                    MokText(profile.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Normal, color = TextPrimary)
                    MokText("${profile.primaryInstrument} — ${profile.artisticRole}", style = MaterialTheme.typography.labelMedium, color = accentColor)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MokText(
                    text = profile.bio,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
                if (profile.houseTitle.isNotBlank()) {
                    Surface(
                        onClick = { if (profile.houseId.isNotBlank()) onOpenLinkedHouse(profile.houseId) },
                        shape = RoundedCornerShape(10.dp),
                        color = ParchmentCream,
                        border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = DeepGold, modifier = Modifier.size(18.dp))
                            MokText(
                                text = "خانه ساز: ${profile.houseTitle}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
                if (profile.clubTitles.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        profile.clubIds.zip(profile.clubTitles).forEach { (cid, cTitle) ->
                            Surface(
                                onClick = { onOpenLinkedClub(cid) },
                                shape = RoundedCornerShape(10.dp),
                                color = ClassicalNavy.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, ClassicalNavy.copy(alpha = 0.3f))
                            ) {
                                MokText(
                                    text = cTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ClassicalNavy,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                if (profile.resumeSummary.isNotBlank() || profile.recordedPerformances.isNotEmpty()) {
                    HorizontalDivider(color = DeepGold.copy(alpha = 0.25f))
                    MokText(
                        text = "سوابق و اجراهای ثبت‌شده",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    if (profile.resumeSummary.isNotBlank()) {
                        MokText(
                            text = profile.resumeSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown.copy(alpha = 0.85f)
                        )
                    }
                    profile.recordedPerformances.take(3).forEach { media ->
                        MokText(
                            text = "• ${media.title}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TraditionalJade,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (profile.sourceArtistId.isNotBlank()) {
                Button(
                    onClick = onOpenFullArtistPage,
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = WarmWhite)
                ) {
                    MokText("صفحه کامل هنرمند")
                }
            } else {
                TextButton(onClick = onDismiss) { MokText("بستن") }
            }
        },
        dismissButton = {
            if (profile.sourceArtistId.isNotBlank()) {
                TextButton(onClick = onDismiss) { MokText("بستن") }
            }
        }
    )
}

@Composable
fun SpaceDiscussionPreviewCard(
    title: String,
    subtitle: String,
    recentMessages: List<ChatMessage>,
    canEnterChat: Boolean,
    lockedReason: String,
    buttonLabel: String,
    accentColor: Color,
    testTagPrefix: String,
    onOpenChat: () -> Unit
) {
    BetmoLuxuryGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_discussion_card"),
        borderStroke = BorderStroke(1.dp, accentColor.copy(alpha = 0.30f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                BetmoAccentBadge(
                    text = JalaliCalendar.toPersianDigits("${recentMessages.size} پیام"),
                    accentColor = accentColor
                )
            }
            MokText(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = DarkBrown.copy(alpha = 0.85f)
            )
            if (recentMessages.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ParchmentCream.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MokText(
                        text = "هنوز پیامی ثبت نشده است؛ در اتاق گفتگو می‌توانید پیام، نت موسیقی یا فایل تمرین ارسال کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.8f),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else {
                recentMessages.takeLast(3).forEach { msg ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = WarmWhite,
                        border = BorderStroke(1.dp, DeepGold.copy(alpha = 0.18f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MokText(
                                    text = msg.senderName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accentColor,
                                    fontWeight = FontWeight.Normal
                                )
                                if (msg.attachmentName.isNotBlank() || msg.attachmentUrl.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.AttachFile, contentDescription = null, tint = DeepGold, modifier = Modifier.size(13.dp))
                                        MokText(
                                            text = msg.attachmentName.ifBlank { "فایل/نت" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeepGold
                                        )
                                    }
                                }
                            }
                            MokText(
                                text = msg.text.ifBlank { msg.sharedWorkTitle },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            if (!canEnterChat && lockedReason.isNotBlank()) {
                MokText(
                    text = lockedReason,
                    style = MaterialTheme.typography.labelMedium,
                    color = FestivalAmber,
                    fontWeight = FontWeight.Normal
                )
            }
            Button(
                onClick = onOpenChat,
                enabled = canEnterChat,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = WarmWhite
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("${testTagPrefix}_enter_discussion_btn")
            ) {
                Icon(Icons.Default.Forum, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                MokText(buttonLabel, fontWeight = FontWeight.Normal)
            }
        }
    }
}

@Composable
fun SpacePieceProposalsSection(
    sectionTitle: String,
    sectionSubtitle: String,
    proposals: List<SpacePieceProposal>,
    currentUserId: String,
    canInteract: Boolean,
    accentColor: Color,
    testTagPrefix: String,
    onOpenProposalDialog: () -> Unit,
    onToggleInterest: (String) -> Unit,
    onFormGroup: (SpacePieceProposal) -> Unit,
    onSubmitGroupPerformance: (SpacePieceProposal) -> Unit,
    onOpenSheetUrl: (String, String) -> Unit = { _, _ -> }
) {
    BetmoLuxuryGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_proposals_section"),
        borderStroke = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MokText(
                    text = sectionTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )
                BetmoAccentBadge(
                    text = JalaliCalendar.toPersianDigits("${proposals.size} مورد"),
                    accentColor = accentColor
                )
            }
            MokText(
                text = sectionSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = DarkBrown.copy(alpha = 0.85f)
            )
            OutlinedButton(
                onClick = onOpenProposalDialog,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, accentColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("${testTagPrefix}_propose_piece_btn")
            ) {
                Icon(Icons.Default.MusicNote, contentDescription = null, tint = accentColor)
                Spacer(Modifier.width(6.dp))
                MokText(
                    text = "پیشنهاد قطعه جدید / فراخوان هم‌نوازی",
                    color = accentColor,
                    fontWeight = FontWeight.Normal
                )
            }

            if (proposals.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ParchmentCream.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_proposals_empty")
                ) {
                    MokText(
                        text = "هنوز قطعه یا فراخوان هم‌نوازی در این فضا ثبت نشده است. اولین پیشنهاد را ثبت کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkBrown.copy(alpha = 0.8f),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                proposals.forEach { prop ->
                    val isInterested = currentUserId.isNotBlank() && currentUserId in prop.interestedUserIds
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WarmWhite,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${testTagPrefix}_proposal_card_${prop.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    MokText(
                                        text = prop.pieceTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                    MokText(
                                        text = "پیشنهاددهنده: ${prop.proposerName} (${prop.proposerInstrument})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DarkBrown.copy(alpha = 0.72f)
                                    )
                                }
                                BetmoAccentBadge(
                                    text = prop.statusTitleFa(),
                                    accentColor = when (prop.status) {
                                        "SUBMITTED_FOR_PERFORMANCE" -> TraditionalJade
                                        "GROUP_FORMED" -> DeepGold
                                        else -> accentColor
                                    }
                                )
                            }
                            if (prop.composerOrStyle.isNotBlank()) {
                                MokText(
                                    text = "سبک / آهنگساز / گروه: ${prop.composerOrStyle}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accentColor
                                )
                            }
                            MokText(
                                text = prop.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown.copy(alpha = 0.88f)
                            )
                            if (prop.neededInstruments.isNotEmpty()) {
                                MokText(
                                    text = "سازهای موردنیاز: ${prop.neededInstruments.joinToString(" • ")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            if (prop.interestedMembersSummary.isNotEmpty()) {
                                MokText(
                                    text = "علاقه‌مندان (${JalaliCalendar.toPersianDigits(prop.interestedMembersSummary.size.toString())}): ${prop.interestedMembersSummary.joinToString("، ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TraditionalJade,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            if (prop.sheetMusicUrl.isNotBlank()) {
                                TextButton(
                                    onClick = { onOpenSheetUrl("نت / فایل قطعه ${prop.pieceTitle}", prop.sheetMusicUrl) },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    MokText("مشاهده نت یا نمونه صوتی", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onToggleInterest(prop.id) },
                                    border = BorderStroke(1.dp, if (isInterested) TraditionalJade else accentColor),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .testTag("${testTagPrefix}_interest_btn_${prop.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isInterested) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = null,
                                        tint = if (isInterested) TraditionalJade else accentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    MokText(
                                        text = if (isInterested) "اعلام آمادگی شد" else "علاقه‌مندم",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isInterested) TraditionalJade else accentColor
                                    )
                                }
                                if (prop.status == "OPEN") {
                                    OutlinedButton(
                                        onClick = { onFormGroup(prop) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 44.dp)
                                            .testTag("${testTagPrefix}_form_group_btn_${prop.id}")
                                    ) {
                                        Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        MokText("تشکیل گروه", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            if (canInteract && prop.status != "SUBMITTED_FOR_PERFORMANCE") {
                                LuxuryGoldButton(
                                    onClick = { onSubmitGroupPerformance(prop) },
                                    darkStyle = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("${testTagPrefix}_convert_request_btn_${prop.id}")
                                ) {
                                    Icon(Icons.Default.TheaterComedy, contentDescription = null, tint = LuxuryBlack, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    MokText(
                                        text = "ثبت درخواست اجرای گروهی در MOK برای این قطعه",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SubmitPieceProposalDialog(
    spaceTitle: String,
    isHouseMode: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        pieceTitle: String,
        composerOrStyle: String,
        neededInstruments: List<String>,
        sheetMusicUrl: String,
        description: String
    ) -> Unit
) {
    var pieceTitle by remember { mutableStateOf("") }
    var composerOrStyle by remember { mutableStateOf("") }
    var neededInstrumentsText by remember { mutableStateOf("") }
    var sheetMusicUrl by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamBg,
        modifier = Modifier.testTag("piece_proposal_dialog"),
        title = {
            MokText(
                text = if (isHouseMode) "فراخوان هم‌نوازی / پیشنهاد قطعه ($spaceTitle)"
                else "پیشنهاد قطعه و تشکیل گروه در $spaceTitle",
                fontWeight = FontWeight.Normal,
                color = TextPrimary
            )
        },
        text = {
            androidx.compose.foundation.layout.Column(
                modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pieceTitle,
                    onValueChange = { pieceTitle = it },
                    label = { MokText("نام قطعه یا پروژه *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("proposal_title_input")
                )
                OutlinedTextField(
                    value = composerOrStyle,
                    onValueChange = { composerOrStyle = it },
                    label = { MokText("آهنگساز / دستگاه / سبک یا نام پیشنهادی گروه") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("proposal_style_input")
                )
                OutlinedTextField(
                    value = neededInstrumentsText,
                    onValueChange = { neededInstrumentsText = it },
                    label = { MokText("سازهای موردنیاز (مثلاً: تار، ویولن، دف، آواز)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("proposal_instruments_input")
                )
                OutlinedTextField(
                    value = sheetMusicUrl,
                    onValueChange = { sheetMusicUrl = it },
                    label = { MokText("لینک نت / فایل راهنما (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("proposal_sheet_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { MokText("توضیحات تمرین، گام/کوک و سطح موردانتظار *") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("proposal_desc_input")
                )
            }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val instruments = neededInstrumentsText
                        .split("،", ",", "؛", "-")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                    onSubmit(pieceTitle, composerOrStyle, instruments, sheetMusicUrl, description)
                },
                enabled = pieceTitle.trim().length >= 2 && description.trim().length >= 3,
                modifier = Modifier.testTag("proposal_submit_btn")
            ) {
                MokText("ثبت پیشنهاد")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { MokText("انصراف") }
        }
    )
}
