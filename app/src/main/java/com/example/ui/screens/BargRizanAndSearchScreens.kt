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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Artist
import com.example.data.model.BargRizanComment
import com.example.data.model.BargRizanEmoji
import com.example.data.model.BargRizanMonthlyEntry
import com.example.data.model.Campaign
import com.example.data.model.CategoryNode
import com.example.data.model.CmsPage
import com.example.data.model.ContactSettings
import com.example.data.model.MediaItem
import com.example.data.model.MusicEvent
import com.example.data.model.ProductItem
import com.example.data.model.SeedData
import com.example.data.model.Store
import com.example.data.model.Venue
import com.example.data.model.Workshop
import com.example.ui.components.BetmoAccentBadge
import com.example.ui.components.BetmoBottomAuthCard
import com.example.ui.components.BetmoContactFooter
import com.example.ui.components.BetmoEmptyStateCard
import com.example.ui.components.BetmoLuxuryGlassCard
import com.example.ui.components.BetmoSectionHeroCard
import com.example.ui.components.LoopingVideoBackground
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.components.SafeWebView
import com.example.ui.components.StaggeredLuxuryReveal
import com.example.ui.theme.ClassicalNavy
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokDeepNavy
import com.example.ui.theme.MokMidnight
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.StageBurgundy
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.util.JalaliCalendar
import com.example.util.UrlUtils

@Composable
fun BargRizanScreen(
    mediaItems: List<MediaItem>,
    categories: List<CategoryNode>,
    contactSettings: ContactSettings,
    isEditor: Boolean,
    onOpenVideo: (String) -> Unit,
    onOpenContact: () -> Unit,
    onOpenAdmin: () -> Unit,
    products: List<ProductItem> = emptyList(),
    onOpenProduct: (String) -> Unit = {},
    monthlyEntries: List<BargRizanMonthlyEntry> = SeedData.defaultBargRizanEntries,
    comments: List<BargRizanComment> = SeedData.defaultBargRizanComments,
    likedEntryIds: Set<String> = emptySet(),
    userReactions: Map<String, Set<String>> = emptyMap(),
    currentUserName: String = "",
    onToggleLike: (String) -> Unit = {},
    onToggleEmoji: (String, BargRizanEmoji) -> Unit = { _, _ -> },
    onAddComment: (entryId: String, body: String) -> Unit = { _, _ -> },
    onSubmitChallenger: (
        performerName: String,
        title: String,
        organizationTitle: String,
        genreOrInstrument: String,
        videoUrl: String,
        note: String
    ) -> Unit = { _, _, _, _, _, _ -> },
    isAuthenticated: Boolean = false,
    onOpenAuth: (Boolean) -> Unit = {},
    onOpenProfile: () -> Unit = {}
) {
    var showChallengerDialog by remember { mutableStateOf(false) }

    val approvedEntries = remember(monthlyEntries, isEditor) {
        monthlyEntries.filter { it.status == "APPROVED" || isEditor }
    }
    val approvedMedia = remember(mediaItems, isEditor) {
        mediaItems.filter { it.approved || isEditor }
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = WarmWhite.copy(alpha = 0.94f),
        labelColor = MokDeepNavy,
        selectedContainerColor = MokDeepNavy,
        selectedLabelColor = GoldLight
    )

    LoopingVideoBackground(
        videoResId = R.raw.bg_autumn_forest_mok,
        fallbackImageRes = R.drawable.bg_autumn_forest_mok_poster,
        contentDescription = "پس‌زمینه جنگل پاییزی برگریزان MOK",
        testTagName = "barg_rizan_forest_video_bg",
        videoAlpha = 0.92f,
        scrimBrush = Brush.verticalGradient(
            listOf(
                MokMidnight.copy(alpha = 0.56f),
                MokDeepNavy.copy(alpha = 0.44f),
                MokMidnight.copy(alpha = 0.72f)
            )
        )
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val columns = if (maxWidth >= 720.dp) 3 else 2

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("barg_rizan_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Monthly Showcase Header + Challenger CTA
                item {
                    BetmoSectionHeroCard(
                        accentColor = StageBurgundy,
                        backgroundImageRes = R.drawable.bg_autumn_forest_mok_poster
                    ) {
                        BetmoAccentBadge(text = "رقابت و ویترین ماهانه MOK", accentColor = StageBurgundy)
                        Text(
                            text = "برگریزان — برگزیدگان ماه",
                            style = MaterialTheme.typography.headlineSmall,
                            color = GoldLight,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "معرفی برترین گروه‌ها و اجراهای ماه در پلتفرم MOK؛ ویدئوهای برگزیده را ببینید، با لایک، ایموجی و نظر حمایت کنید یا گروه خود را به‌عنوان رقیب ماه آینده ثبت نمایید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmWhite.copy(alpha = 0.94f)
                        )
                        LuxuryGoldButton(
                            onClick = { showChallengerDialog = true },
                            darkStyle = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("barg_submit_challenger_btn")
                        ) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = LuxuryBlack)
                            Spacer(Modifier.width(8.dp))
                            Text("ثبت گروه / اجرای رقیب برای ماه آینده", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Winner / Performer Showcase Banners
                if (approvedEntries.isEmpty()) {
                    item {
                        BetmoEmptyStateCard(
                            title = "هنوز برگزیده‌ای برای این ماه ثبت نشده است",
                            subtitle = "برگزیدگان ماه پس از تأیید مدیریت در این بخش منتشر می‌شوند.",
                            isEditor = isEditor,
                            onOpenAdmin = onOpenAdmin,
                            onContactSupport = onOpenContact
                        )
                    }
                } else {
                    itemsIndexed(approvedEntries, key = { _, e -> e.id }) { idx, entry ->
                        val entryComments = remember(comments, entry.id) {
                            comments.filter { it.entryId == entry.id }
                        }
                        val isLiked = entry.id in likedEntryIds
                        val myEmojis = userReactions[entry.id] ?: emptySet()
                        var expandedStory by remember(entry.id) { mutableStateOf(false) }
                        var commentDraft by remember(entry.id) { mutableStateOf("") }

                        StaggeredLuxuryReveal(index = idx) {
                            BetmoLuxuryGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("barg_entry_${entry.id}"),
                                shape = RoundedCornerShape(22.dp),
                                containerColor = WarmWhite.copy(alpha = 0.96f),
                                borderStroke = BorderStroke(1.5.dp, MetallicGoldBrush),
                                enableShimmer = idx == 0
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                    // Top Winner Banner Header
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(StageBurgundy, LuxuryBlack)
                                                )
                                            )
                                            .padding(16.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (entry.status != "APPROVED") {
                                                Surface(shape = RoundedCornerShape(8.dp), color = GoldAccent) {
                                                    Text(
                                                        text = "در انتظار تأیید مدیر",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = LuxuryBlack,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = entry.performerOrGroupName,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = GoldLight,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = entry.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = WarmWhite
                                            )
                                            val meta = listOf(entry.organizationTitle, entry.genreOrInstrument)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" • ")
                                            if (meta.isNotBlank()) {
                                                Text(
                                                    text = meta,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = GoldAccent
                                                )
                                            }
                                        }
                                    }

                                    // Story, Video CTA, Like, Emoji Reactions & Comments
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (entry.intro.isNotBlank()) {
                                            Text(
                                                text = entry.intro,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = DarkBrown,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        if (entry.fullStory.isNotBlank()) {
                                            if (expandedStory) {
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = ParchmentCream,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = entry.fullStory,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = DarkBrown,
                                                        modifier = Modifier.padding(12.dp)
                                                    )
                                                }
                                            }
                                            TextButton(
                                                onClick = { expandedStory = !expandedStory },
                                                modifier = Modifier.align(Alignment.Start)
                                            ) {
                                                Text(
                                                    text = if (expandedStory) "بستن معرفی کامل" else "مطالعه معرفی و داستان اثر",
                                                    color = DeepGold,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        if (entry.mediaId.isNotBlank()) {
                                            LuxuryGoldButton(
                                                onClick = { onOpenVideo(entry.mediaId) },
                                                darkStyle = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("barg_watch_btn_${entry.id}")
                                            ) {
                                                Icon(Icons.Default.PlayCircle, contentDescription = null, tint = GoldLight)
                                                Spacer(Modifier.width(8.dp))
                                                Text("تماشای ویدئوی اجرای برگزیده", fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        // Like & Emoji Reaction Bar
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isLiked) StageBurgundy else ParchmentCream,
                                                border = BorderStroke(1.dp, if (isLiked) StageBurgundy else DeepGold.copy(alpha = 0.4f)),
                                                onClick = { onToggleLike(entry.id) },
                                                modifier = Modifier.testTag("barg_like_${entry.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                        contentDescription = "پسندیدن",
                                                        tint = if (isLiked) WarmWhite else StageBurgundy,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = JalaliCalendar.toPersianDigits(entry.likesCount.toString()),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (isLiked) WarmWhite else DarkBrown,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }

                                            LazyRow(
                                                modifier = Modifier.weight(1f),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                items(BargRizanEmoji.entries) { emoji ->
                                                    val reacted = emoji.symbol in myEmojis
                                                    val count = entry.emojiCounts[emoji.symbol] ?: 0
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = if (reacted) GoldAccent.copy(alpha = 0.28f) else WarmWhite,
                                                        border = BorderStroke(1.dp, if (reacted) DeepGold else DeepGold.copy(alpha = 0.28f)),
                                                        onClick = { onToggleEmoji(entry.id, emoji) },
                                                        modifier = Modifier.testTag("barg_emoji_${entry.id}_${emoji.name}")
                                                    ) {
                                                        Text(
                                                            text = "${emoji.symbol} ${JalaliCalendar.toPersianDigits(count.toString())}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = DarkBrown,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Comments List & Quick Composer
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = ParchmentCream.copy(alpha = 0.72f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "نظرات مخاطبان (${JalaliCalendar.toPersianDigits(entryComments.size.toString())})",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = DarkBrown,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                entryComments.forEach { c ->
                                                    Surface(
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = WarmWhite,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            Text(
                                                                text = "${c.userName} • ${c.createdAtText}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = DeepGold,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            Text(c.body, style = MaterialTheme.typography.bodySmall, color = DarkBrown)
                                                        }
                                                    }
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    OutlinedTextField(
                                                        value = commentDraft,
                                                        onValueChange = { commentDraft = it },
                                                        placeholder = { Text("نظر شما درباره این اجرا...") },
                                                        singleLine = true,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("barg_comment_input_${entry.id}")
                                                    )
                                                    IconButton(
                                                        onClick = {
                                                            if (commentDraft.trim().isNotEmpty()) {
                                                                onAddComment(entry.id, commentDraft.trim())
                                                                commentDraft = ""
                                                            }
                                                        },
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .testTag("barg_comment_send_${entry.id}")
                                                    ) {
                                                        Icon(Icons.Default.Send, contentDescription = "ارسال نظر", tint = StageBurgundy)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact Supporting Archive Grid for extra approved MediaItems
                if (approvedMedia.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MokMidnight.copy(alpha = 0.82f),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = GoldLight)
                                Text(
                                    "ویدئوهای منتخب آرشیو برگریزان",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = GoldLight,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    val rows = approvedMedia.chunked(columns)
                    items(rows.size) { rowIdx ->
                        val rowItems = rows[rowIdx]
                        StaggeredLuxuryReveal(index = rowIdx) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { media ->
                                    VideoCard(
                                        media = media,
                                        onClick = { onOpenVideo(media.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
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
                        testTagPrefix = "barg"
                    )
                }

                item {
                    BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
                }
            }
        }
    }

    if (showChallengerDialog) {
        var performerName by remember { mutableStateOf(currentUserName) }
        var workTitle by remember { mutableStateOf("") }
        var orgTitle by remember { mutableStateOf("") }
        var genreOrInst by remember { mutableStateOf("") }
        var videoUrl by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var validationError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showChallengerDialog = false },
            containerColor = WarmWhite,
            modifier = Modifier.testTag("barg_challenger_dialog"),
            title = {
                Text("ثبت نامزد / رقیب برگریزان ماه آینده", color = DarkBrown, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "پس از بررسی و تأیید مدیر سیستم، اجرای شما در فهرست ماه آینده برگریزان قرار می‌گیرد.",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepGold
                    )
                    OutlinedTextField(
                        value = performerName,
                        onValueChange = { performerName = it; validationError = null },
                        label = { Text("نام گروه یا نوازنده / خواننده") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("barg_challenger_name")
                    )
                    OutlinedTextField(
                        value = workTitle,
                        onValueChange = { workTitle = it; validationError = null },
                        label = { Text("عنوان قطعه یا اجرا") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("barg_challenger_title")
                    )
                    OutlinedTextField(
                        value = orgTitle,
                        onValueChange = { orgTitle = it },
                        label = { Text("تشکل یا کلوب معرف (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = genreOrInst,
                        onValueChange = { genreOrInst = it },
                        label = { Text("ساز و سبک موسیقی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = videoUrl,
                        onValueChange = { videoUrl = it },
                        label = { Text("لینک ویدئوی اجرا (آپارات / نمونه کار)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("توضیحات تکمیلی") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (validationError != null) {
                        Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            performerName.trim().isEmpty() -> validationError = "نام گروه یا هنرمند را وارد کنید."
                            workTitle.trim().isEmpty() -> validationError = "عنوان اجرا را وارد کنید."
                            else -> {
                                onSubmitChallenger(
                                    performerName.trim(),
                                    workTitle.trim(),
                                    orgTitle.trim(),
                                    genreOrInst.trim(),
                                    videoUrl.trim(),
                                    note.trim()
                                )
                                showChallengerDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = GoldLight),
                    modifier = Modifier.testTag("barg_challenger_submit_btn")
                ) { Text("ارسال برای بررسی") }
            },
            dismissButton = {
                TextButton(onClick = { showChallengerDialog = false }) { Text("انصراف", color = DeepGold) }
            }
        )
    }
}

@Composable
private fun VideoCard(
    media: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BetmoLuxuryGlassCard(
        modifier = modifier.testTag("video_card_${media.id}"),
        shape = RoundedCornerShape(18.dp),
        borderStroke = BorderStroke(1.dp, DeepGold.copy(alpha = 0.28f)),
        onClick = onClick
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .background(LuxuryBlack),
                contentAlignment = Alignment.Center
            ) {
                if (media.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = media.thumbnailUrl,
                        contentDescription = media.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_venue_hall_stage),
                        contentDescription = media.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().alpha(0.55f)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = LuxuryBlack.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, GoldLight)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = "پخش",
                        tint = GoldLight,
                        modifier = Modifier.padding(4.dp).size(34.dp)
                    )
                }
                if (media.duration.isNotBlank()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = LuxuryBlack.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = JalaliCalendar.toPersianDigits(media.duration),
                            color = GoldLight,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = media.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = DarkBrown,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOf(media.instrumentTag, media.genreTag).filter { it.isNotBlank() }.joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = TraditionalJade,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (media.description.isNotBlank()) {
                    Text(
                        text = media.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun VideoPlayerScreen(
    media: MediaItem?,
    contactSettings: ContactSettings,
    onOpenContact: () -> Unit
) {
    val context = LocalContext.current
    if (media == null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("ویدئو یافت نشد.", style = MaterialTheme.typography.titleMedium)
        }
        return
    }

    val isAudio = media.mediaType.equals("AUDIO", ignoreCase = true)
    val embedUrl = media.embedUrl.ifBlank { UrlUtils.toAparatEmbedUrl(media.sourceUrl) }
    val watchUrl = media.sourceUrl.ifBlank { embedUrl }
    var embedFailed by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                BetmoLuxuryGlassCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 840.dp),
                    shape = RoundedCornerShape(20.dp),
                    containerColor = LuxuryBlack,
                    borderStroke = BorderStroke(1.4.dp, MetallicGoldBrush)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isAudio) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Icon(Icons.Default.PlayCircle, contentDescription = "فایل صوتی", tint = GoldLight, modifier = Modifier.size(44.dp))
                                Text(
                                    text = if (UrlUtils.isSafeWebUrl(watchUrl)) {
                                        "فایل صوتی معرفی و اجرای باشگاه آماده پخش است."
                                    } else {
                                        "نشانی فایل صوتی پس از بارگذاری رسمی توسط مدیریت فعال می‌شود."
                                    },
                                    color = WarmWhite,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (UrlUtils.isSafeWebUrl(watchUrl)) {
                                    Button(
                                        onClick = { UrlUtils.openExternalBrowser(context, watchUrl) },
                                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = LuxuryBlack)
                                    ) {
                                        Text("شنیدن / باز کردن فایل صوتی")
                                    }
                                }
                            }
                        } else if (UrlUtils.isSafeWebUrl(embedUrl) && !embedFailed) {
                            SafeWebView(
                                url = embedUrl,
                                onPageError = { embedFailed = true },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    text = "پخش داخلی این ویدئو در دسترس نیست یا توسط آپارات محدود شده است.",
                                    color = WarmWhite,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Button(
                                    onClick = { UrlUtils.openExternalBrowser(context, watchUrl) },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = LuxuryBlack)
                                ) {
                                    Text(stringResource(R.string.btmo_watch_aparat))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            BetmoLuxuryGlassCard(shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(media.title, style = MaterialTheme.typography.headlineSmall, color = DarkBrown, fontWeight = FontWeight.Bold)
                    if (media.duration.isNotBlank()) {
                        Text("مدت زمان: ${JalaliCalendar.toPersianDigits(media.duration)}", style = MaterialTheme.typography.labelMedium, color = DeepGold)
                    }
                    if (media.description.isNotBlank()) {
                        Text(media.description, style = MaterialTheme.typography.bodyMedium, color = DarkBrown)
                    }
                    if (UrlUtils.isSafeWebUrl(watchUrl)) {
                        OutlinedButton(
                            onClick = { UrlUtils.openExternalBrowser(context, watchUrl) },
                            border = BorderStroke(1.dp, DeepGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("watch_on_aparat_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = DeepGold)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.btmo_watch_aparat), color = DarkBrown)
                        }
                    }
                }
            }
        }

        item {
            BetmoContactFooter(contactSettings = contactSettings, onOpenContactPage = onOpenContact)
        }
    }
}

@Composable
fun GlobalSearchScreen(
    categories: List<CategoryNode>,
    artists: List<Artist>,
    events: List<MusicEvent>,
    workshops: List<Workshop>,
    mediaItems: List<MediaItem>,
    stores: List<Store>,
    venues: List<Venue>,
    campaigns: List<Campaign>,
    pages: List<CmsPage>,
    onOpenArtist: (String) -> Unit,
    onOpenCategory: (CategoryNode) -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenStore: (String) -> Unit,
    onOpenVenue: (String) -> Unit,
    onOpenCampaign: (String) -> Unit,
    onOpenPrograms: () -> Unit,
    products: List<ProductItem> = emptyList(),
    onOpenProduct: (String) -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    val q = query.trim()

    val matchedCategories = if (q.isBlank()) emptyList() else categories.filter { it.title.contains(q, true) || it.description.contains(q, true) }
    val matchedArtists = if (q.isBlank()) emptyList() else artists.filter { it.name.contains(q, true) || it.instrument.contains(q, true) }
    val matchedEvents = if (q.isBlank()) emptyList() else events.filter { it.title.contains(q, true) || it.description.contains(q, true) }
    val matchedWorkshops = if (q.isBlank()) emptyList() else workshops.filter { it.title.contains(q, true) || it.instructor.contains(q, true) }
    val matchedMedia = if (q.isBlank()) emptyList() else mediaItems.filter { it.approved && (it.title.contains(q, true) || it.description.contains(q, true)) }
    val matchedStores = if (q.isBlank()) emptyList() else stores.filter { it.name.contains(q, true) || it.products.contains(q, true) }
    val matchedVenues = if (q.isBlank()) emptyList() else venues.filter { it.name.contains(q, true) || it.styles.contains(q, true) }
    val matchedCampaigns = if (q.isBlank()) emptyList() else campaigns.filter { it.title.contains(q, true) || it.summary.contains(q, true) }
    val matchedPages = if (q.isBlank()) emptyList() else pages.filter { it.title.contains(q, true) || it.content.contains(q, true) }
    val matchedProducts = if (q.isBlank()) emptyList() else products.filter {
        it.active && it.published && (it.title.contains(q, true) || it.description.contains(q, true) || it.categoryTitle.contains(q, true))
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            BetmoSectionHeroCard(accentColor = ClassicalNavy) {
                Text("جستجوی یکپارچه در جهان موسیقی MOK", style = MaterialTheme.typography.titleMedium, color = GoldLight, fontWeight = FontWeight.Bold)
                Text("جستجو میان هنرمندان، خانه‌ها، کلوب‌ها، برنامه‌ها، تالارها و آثار برگریزان", style = MaterialTheme.typography.bodySmall, color = WarmWhite.copy(alpha = 0.85f))
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = DeepGold) },
                placeholder = { Text("جستجو در هنرمندان، دسته‌بندی‌ها، برنامه‌ها، کارگاه‌ها، ویدئوها، فروشگاه‌ها و تالارها...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input")
            )
        }

        if (q.isBlank()) {
            item {
                Text(
                    text = "عبارت مورد نظر خود را برای جستجوی یکپارچه در تمام بخش‌های MOK وارد کنید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        } else {
            val total = matchedCategories.size + matchedArtists.size + matchedEvents.size +
                matchedWorkshops.size + matchedMedia.size + matchedStores.size +
                matchedVenues.size + matchedCampaigns.size + matchedPages.size + matchedProducts.size
            if (total == 0) {
                item {
                    Text("نتیجه‌ای برای «$q» یافت نشد.", style = MaterialTheme.typography.titleMedium, color = DarkBrown)
                }
            }
            items(matchedProducts) { p ->
                SearchResultItem("محصول / خدمت • ${p.priceText}", p.title) { onOpenProduct(p.id) }
            }
            items(matchedCategories) { c ->
                SearchResultItem("دسته‌بندی", c.title) { onOpenCategory(c) }
            }
            items(matchedArtists) { a ->
                SearchResultItem("هنرمند • ${a.instrument}", a.name) { onOpenArtist(a.id) }
            }
            items(matchedMedia) { m ->
                SearchResultItem("برگریزان / ویدئو", m.title) { onOpenVideo(m.id) }
            }
            items(matchedEvents) { e ->
                SearchResultItem("شب موسیقی / رویداد", e.title) { onOpenPrograms() }
            }
            items(matchedWorkshops) { w ->
                SearchResultItem("کارگاه", w.title) { onOpenPrograms() }
            }
            items(matchedStores) { s ->
                SearchResultItem("فروشگاه", s.name) { onOpenStore(s.id) }
            }
            items(matchedVenues) { v ->
                SearchResultItem("مکان اجرا", v.name) { onOpenVenue(v.id) }
            }
            items(matchedCampaigns) { camp ->
                SearchResultItem("پویش", camp.title) { onOpenCampaign(camp.id) }
            }
            items(matchedPages) { p ->
                SearchResultItem("صفحه", p.title) { }
            }
        }
    }
}

@Composable
private fun SearchResultItem(typeLabel: String, title: String, onClick: () -> Unit) {
    BetmoLuxuryGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        onClick = onClick
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(typeLabel, style = MaterialTheme.typography.labelSmall, color = DeepGold, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.titleMedium, color = DarkBrown)
        }
    }
}
